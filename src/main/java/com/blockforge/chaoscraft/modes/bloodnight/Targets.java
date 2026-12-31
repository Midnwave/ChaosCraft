package com.blockforge.chaoscraft.modes.bloodnight;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Whom the giant is after during the chase. Nobody has it for too long, and nobody is left alone for so long that they could
 * just stand there and watch.
 */
final class Targets {
    /** It stays with somebody for so many ticks at least, and as long as there are enough others for their turn no longer than this has to be. */
    static final int LEAST = 100, SHORTEST = 160;
    /** Whoever is so close to it is not left alone, in blocks. */
    static final double WITH = 30;
    /** Somebody else has to be so much closer to make it leave before that. */
    private static final double CLOSER = 0.5;
    /** How much closer somebody looks to it for each time they got away from it, and when they have been alone for as long as they may. */
    private static final double GRIP = 0.15, ALONE = 0.5;

    /**
     * What the settings say, in ticks.
     *
     * @param longest it is after the same player for no longer than that
     * @param alone   and leaves nobody alone for longer than that
     * @param rests   it does not come back to somebody for so long
     */
    record Rules(int longest, int alone, int rests) {
        static Rules of(BloodConfig config) {
            return new Rules(config.ticks(BloodSetting.TURN_MOST), config.ticks(BloodSetting.TURN_ALONE), config.ticks(BloodSetting.TURN_RESTS));
        }

        /** How long it stays with somebody when there are so many of them, so that it can get around to everybody. */
        int turn(int players) {
            return players < 2 ? Integer.MAX_VALUE : Math.max(LEAST, Math.min(longest, Math.max(SHORTEST, alone / (players - 1))));
        }
    }

    /** Somebody it could be after. @param grip how often they got away from it */
    record Choice(UUID id, double distance, int grip) {}

    /** Whom it is after, or null, and since when. */
    private UUID now;
    private int since;
    /** It came for them because they had been left alone. */
    private boolean lonely;
    /** When it was last after somebody or close to them, and until when it does not come back to somebody it has left. */
    private final Map<UUID, Integer> with = new HashMap<>(), rests = new HashMap<>();

    /**
     * Makes up its mind.
     *
     * @param all everybody it could be after
     * @param age ticks since the chase began
     * @return whom it is after now, or null when there is nobody
     */
    UUID pick(Rules rules, List<Choice> all, int age) {
        Set<UUID> here = new HashSet<>();
        for (Choice one : all) {
            here.add(one.id);
            if (one.distance <= WITH || one.id.equals(now)) with.put(one.id, age);
            else with.putIfAbsent(one.id, age);
        }
        with.keySet().retainAll(here);
        rests.keySet().retainAll(here);
        rests.values().removeIf(until -> until <= age);
        if (!here.contains(now)) now = null;
        if (all.isEmpty() || now != null && all.size() == 1) return now;
        Choice left = all.stream().filter(one -> age - with.get(one.id) >= rules.alone).max(Comparator.comparingInt(one -> age - with.get(one.id))).orElse(null);
        if (now != null) {
            if (age - since < LEAST) return now;
            if (left != null) return take(left, rules, age, true);
            double far = all.stream().filter(one -> one.id.equals(now)).mapToDouble(Choice::distance).min().orElse(0);
            boolean over = age - since >= rules.turn(all.size());
            if (!over && all.stream().noneMatch(one -> isFree(one) && one.distance < far * CLOSER)) return now;
        } else if (left != null) {
            return take(left, rules, age, true);
        }
        List<Choice> free = new ArrayList<>(all.stream().filter(this::isFree).toList());
        // They all have their rest, so it takes whoever is not the one it is leaving
        if (free.isEmpty()) free.addAll(all.stream().filter(one -> !one.id.equals(now)).toList());
        return take(free.stream().min(Comparator.comparingDouble(one -> looks(rules, one, age))).orElseThrow(), rules, age, false);
    }

    private boolean isFree(Choice one) {
        return !one.id.equals(now) && !rests.containsKey(one.id);
    }

    /** How far away somebody looks to it. */
    private double looks(Rules rules, Choice one, int age) {
        return one.distance * (1 - GRIP * one.grip) * (1 - ALONE * Math.min(1, (double) (age - with.get(one.id)) / rules.alone));
    }

    private UUID take(Choice one, Rules rules, int age, boolean lonely) {
        if (now != null) rests.put(now, age + rules.rests);
        now = one.id;
        since = age;
        this.lonely = lonely;
        with.put(now, age);
        rests.remove(now);
        return now;
    }

    /** Did it come for whoever it is after because they had been left alone for too long? */
    boolean wasAlone() {
        return lonely;
    }
}
