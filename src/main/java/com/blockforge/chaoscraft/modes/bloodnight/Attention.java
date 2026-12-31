package com.blockforge.chaoscraft.modes.bloodnight;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** What it has noticed: about players, and about things that lie around or make a noise. It forgets all of that after a while. */
final class Attention {
    /** So sure it has to be to go and look, to hurry there, and to know for certain. The last one is a little less than all there is, as it makes up its mind a moment later. */
    static final double LOOKS = 0.3, HURRIES = 0.6, SURE = 0.98;
    /** How much less sure it is after each second without anything new. */
    private static final double FADES = 0.02;
    /** For each block that something is further away it is worth so much less. */
    private static final double FAR = 1 / 150.0;
    /** It does not drop what it is doing for something that is only a little better. */
    private static final double SETTLED = 0.15;
    private static final int MOST_THINGS = 8;
    /** The first time something fools it, the second time only half as much, and then not any more. */
    private static final int FOOLED = 2;

    /** Something it has noticed. */
    static final class Clue {
        /** Whom it is about, or null when it is only a thing. */
        final UUID who;
        Sense why;
        double x, y, z;
        /** From 0 to 1. */
        double sure;
        /** How often there was something new about it. */
        int news;

        private Clue(UUID who) {
            this.who = who;
        }

        double distance(double toX, double toY, double toZ) {
            return Math.sqrt((x - toX) * (x - toX) + (y - toY) * (y - toY) + (z - toZ) * (z - toZ));
        }
    }

    private final Map<UUID, Clue> people = new HashMap<>();
    private final List<Clue> things = new ArrayList<>();
    /** How often each player has tried to fool it with each kind of thing. */
    private final Map<UUID, Map<String, Integer>> tricks = new HashMap<>();

    /**
     * It notices somebody. Where they are now is always worth more than where they were before.
     *
     * @param more how much surer it is now
     * @param most and how sure that can make it, from 0 to 1. When it is surer already it stays that
     * @return what it knows about them now
     */
    Clue notice(UUID who, Sense why, double x, double y, double z, double more, double most) {
        Clue clue = people.computeIfAbsent(who, Clue::new);
        put(clue, x, y, z);
        double sure = Math.min(most, clue.sure + more);
        if (clue.why != null && sure <= clue.sure) return clue;
        clue.sure = sure;
        clue.why = why;
        return clue;
    }

    /** It notices something that is worth a look. */
    Clue notice(Sense why, double x, double y, double z, double sure) {
        Clue clue = new Clue(null);
        clue.why = why;
        clue.sure = sure;
        put(clue, x, y, z);
        things.add(clue);
        if (things.size() > MOST_THINGS) things.removeFirst();
        return clue;
    }

    private static void put(Clue clue, double x, double y, double z) {
        clue.x = x;
        clue.y = y;
        clue.z = z;
        clue.news++;
    }

    /** What it knows about somebody, or null. */
    Clue about(UUID who) {
        return people.get(who);
    }

    /** Is there anything at all it has noticed in this way? */
    boolean has(Sense why) {
        return things.stream().anyMatch(clue -> clue.why == why) || people.values().stream().anyMatch(clue -> clue.why == why);
    }

    /** Some time goes by. @param keeps what it is busy with right now does not get any less */
    void fade(int ticks, Clue keeps) {
        double less = FADES * ticks / 20;
        for (Clue clue : people.values()) if (clue != keeps) clue.sure -= less;
        for (Clue clue : things) if (clue != keeps) clue.sure -= less;
        people.values().removeIf(clue -> clue.sure <= 0);
        things.removeIf(clue -> clue.sure <= 0);
    }

    /**
     * What is worth the most to it from where it is, or null when there is nothing.
     *
     * @param least so sure it has to be about it
     * @param now   what it is busy with, or null
     */
    Clue best(double x, double y, double z, double least, Clue now) {
        Clue best = null;
        double most = Double.NEGATIVE_INFINITY;
        List<Clue> all = new ArrayList<>(people.values());
        all.addAll(things);
        for (Clue clue : all) {
            if (clue.sure < least) continue;
            double worth = clue.sure - clue.distance(x, y, z) * FAR + (clue == now ? SETTLED : 0);
            if (worth <= most) continue;
            most = worth;
            best = clue;
        }
        return best;
    }

    /** It has looked and there was nothing. */
    void forget(Clue clue) {
        if (clue == null) return;
        if (clue.who != null) people.remove(clue.who, clue);
        else things.remove(clue);
    }

    void forget(UUID who) {
        people.remove(who);
    }

    /**
     * How well somebody could fool it with some kind of thing: 1 the first time, less when it has fallen for that before, and
     * 0 when it knows by now who does it.
     */
    double works(UUID by, String with) {
        int before = tricks.getOrDefault(by, Map.of()).getOrDefault(with, 0);
        return before >= FOOLED ? 0 : Math.pow(0.5, before);
    }

    /** It has fallen for that once more. */
    void fooled(UUID by, String with) {
        tricks.computeIfAbsent(by, id -> new HashMap<>()).merge(with, 1, Integer::sum);
    }
}
