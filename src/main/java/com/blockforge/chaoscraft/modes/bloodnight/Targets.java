package com.blockforge.chaoscraft.modes.bloodnight;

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
    /** What the settings say at first: it stays with somebody for so many ticks at least, and as long as there are enough others for their turn no longer than this has to be. */
    static final int LEAST = usual(BloodSetting.TURN_LEAST), SHORTEST = usual(BloodSetting.TURN_SHORTEST);
    /** It has got to somebody when it is so close to them, in blocks. */
    static final double THERE = 10;
    /** Whoever is so close to it is not left alone, in blocks. But while it is after somebody else, so much of that time counts as if they were: the safest place would be right behind it otherwise. */
    static final double WITH = 30;
    private static final double BEHIND = 0.5;

    /**
     * What the settings say, in ticks.
     *
     * @param longest  it is after the same player for no longer than that
     * @param alone    and leaves nobody alone for longer than that
     * @param rests    it does not come back to somebody for so long
     * @param least    it stays with somebody for so long at least
     * @param shortest and as long as there are enough others for their turn no longer than this has to be. The way to them does not count, or nobody could be reached who is deep down or far up
     * @param closer   somebody else has to be so much closer to make it leave before that
     * @param grip     how much closer somebody looks to it for each time they got away from it
     * @param lonely   and when they have been alone for as long as they may
     */
    record Rules(int longest, int alone, int rests, int least, int shortest, double closer, double grip, double lonely) {
        /** The rest of it is as it is at first. */
        Rules(int longest, int alone, int rests) {
            this(longest, alone, rests, LEAST, SHORTEST, BloodSetting.TURN_CLOSER.field().fallback(), BloodSetting.GRIP_CLOSER.field().fallback(), BloodSetting.TURN_LONELY.field().fallback());
        }

        static Rules of(BloodConfig config) {
            return new Rules(config.ticks(BloodSetting.TURN_MOST), config.ticks(BloodSetting.TURN_ALONE), config.ticks(BloodSetting.TURN_RESTS), config.ticks(BloodSetting.TURN_LEAST),
                    config.ticks(BloodSetting.TURN_SHORTEST), config.number(BloodSetting.TURN_CLOSER), config.number(BloodSetting.GRIP_CLOSER), config.number(BloodSetting.TURN_LONELY));
        }

        /** How long it stays with somebody when there are so many of them, so that it can get around to everybody. */
        int turn(int players) {
            return players < 2 ? Integer.MAX_VALUE : Math.max(least, Math.min(longest, Math.max(shortest, alone / (players - 1))));
        }
    }

    /**
     * Somebody it could be after.
     *
     * @param grip  how often they got away from it
     * @param easy  it gets them anyway when it runs through everybody, so the others come first
     * @param ahead they have been alone for too long so many ticks sooner than anybody else, but not while it leaves them alone on purpose
     */
    record Choice(UUID id, double distance, int grip, boolean easy, int ahead) {
        Choice(UUID id, double distance, int grip) {
            this(id, distance, grip, false, 0);
        }
    }

    /** Whom it is after, or null, since when, and when it got to them, or -1. */
    private UUID now;
    private int since, there = -1;
    /** It came for them because they had been left alone. */
    private boolean lonely;
    /** When it has looked at them last, and for how many ticks each of them has been alone. */
    private int looked;
    private final Map<UUID, Double> alone = new HashMap<>();
    /** Until when it does not come back to somebody it has left. */
    private final Map<UUID, Integer> rests = new HashMap<>();

    private static int usual(BloodSetting setting) {
        return (int) Math.round(setting.field().fallback() * 20);
    }

    /**
     * Makes up its mind.
     *
     * @param all everybody it could be after
     * @param age ticks since the chase began
     * @return whom it is after now, or null when there is nobody
     */
    UUID pick(Rules rules, List<Choice> all, int age) {
        Choice next = next(rules, all, age);
        if (next != null) take(next, rules, age, isLonely(rules, next));
        return now;
    }

    /** Has whoever it was after had their turn, or are they out? It does not take anybody else by that, so nobody loses the time they have waited for. */
    boolean isDone(Rules rules, List<Choice> all, int age) {
        return next(rules, all, age) != null || now == null;
    }

    /** Whom it would take now, or null when it goes on with the one it is after, or when there is nobody. */
    private Choice next(Rules rules, List<Choice> all, int age) {
        passes(all, age);
        if (now != null && there < 0 && far(all) <= THERE) there = age;
        if (all.isEmpty() || now != null && all.size() == 1) return null;
        List<Choice> others = all.stream().filter(one -> !one.id.equals(now)).toList();
        List<Choice> left = first(others.stream().filter(one -> isLonely(rules, one)).toList());
        List<Choice> next = left.isEmpty() ? first(others.stream().filter(one -> !rests.containsKey(one.id)).toList()) : left;
        if (now != null && stays(rules, all, next, !left.isEmpty(), age)) return null;
        // When they all have their rest it takes whoever is not the one it is leaving
        return (next.isEmpty() ? others : next).stream().min(Comparator.comparingDouble(one -> looks(rules, one))).orElseThrow();
    }

    /** Have they been alone for too long? */
    private boolean isLonely(Rules rules, Choice one) {
        double waited = alone.get(one.id);
        return waited >= rules.alone || waited + one.ahead >= rules.alone && !rests.containsKey(one.id);
    }

    /** Time has passed for everybody. */
    void passes(List<Choice> all, int age) {
        double passed = age - looked;
        looked = age;
        Set<UUID> here = new HashSet<>();
        for (Choice one : all) {
            here.add(one.id);
            if (one.id.equals(now)) alone.put(one.id, 0.0);
            else alone.merge(one.id, one.distance <= WITH ? passed * BEHIND : passed, Double::sum);
        }
        alone.keySet().retainAll(here);
        rests.keySet().retainAll(here);
        rests.values().removeIf(until -> until <= age);
        if (!here.contains(now)) now = null;
    }

    /** It has got to whoever it is after, also when it is past them already the next time it makes up its mind. */
    void arrives(int age) {
        if (now != null && there < 0) there = age;
    }

    /** It has got somebody, whether it was after them or not. */
    void got(UUID who) {
        alone.replace(who, 0.0);
    }

    /** Those it does not get in any other way, when there are any. */
    private static List<Choice> first(List<Choice> all) {
        List<Choice> hard = all.stream().filter(one -> !one.easy).toList();
        return hard.isEmpty() ? all : hard;
    }

    /**
     * Does it go on with the one it is after?
     *
     * @param next whom it could take instead
     * @param left have those been alone for too long?
     */
    private boolean stays(Rules rules, List<Choice> all, List<Choice> next, boolean left, int age) {
        double far = far(all);
        int with = there < 0 ? 0 : age - there;
        if (age - since >= rules.longest || with >= rules.turn(all.size())) return false;
        if (age - since < rules.least) return true;
        if (left && with >= rules.least) return false;
        // It has set out for somebody who was alone, so it gets there first
        if (lonely && there < 0) return true;
        return next.stream().noneMatch(one -> one.distance < far * rules.closer);
    }

    /** How far away the one it is after is. */
    private double far(List<Choice> all) {
        return all.stream().filter(one -> one.id.equals(now)).mapToDouble(Choice::distance).min().orElse(0);
    }

    /** How far away somebody looks to it. When several have been alone for too long the closest one is next, but nobody has to wait forever because of that. */
    private double looks(Rules rules, Choice one) {
        double waited = (alone.get(one.id) + one.ahead) / rules.alone;
        return one.distance * (1 - rules.grip * one.grip) * (waited < 1 ? 1 - rules.lonely * waited : (1 - rules.lonely) / (waited * waited * waited));
    }

    private void take(Choice one, Rules rules, int age, boolean lonely) {
        if (now != null) rests.put(now, age + rules.rests);
        now = one.id;
        since = age;
        there = -1;
        this.lonely = lonely;
        alone.put(now, 0.0);
        rests.remove(now);
    }


    /** It leaves everybody alone for a while, and makes up its mind anew after that. @param back when it comes back */
    void rests(Rules rules, int back) {
        if (now != null) rests.put(now, back + rules.rests);
        now = null;
        lonely = false;
    }

    /** Did it come for whoever it is after because they had been left alone for too long? */
    boolean wasAlone() {
        return lonely;
    }

    /** For how many ticks nobody has been after somebody. */
    double alone(UUID who) {
        return alone.getOrDefault(who, 0.0);
    }

    /** For how many ticks it has been after the same one. */
    int with(int age) {
        return now == null ? 0 : age - since;
    }
}
