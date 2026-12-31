package com.blockforge.chaoscraft.modes.bloodnight;

import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * With a crowd the giant has no time for one after the other, so it runs right through all of them: at the next one as soon as
 * it is past the last one. In between it is after one of them for a while as usual, so that those get their turn as well whom it
 * cannot get like that, because they are deep down or high up.
 */
final class Rampage {
    /** With fewer players than this it is no crowd. */
    static final int CROWD = 4;
    /** It runs through them for so many ticks. */
    static final int LASTS = 400;
    /** When it has missed somebody so often in a row it does not try that again for so many ticks. When it could not even get to them that is at once. */
    static final int MISSES = 2, LEAVES = 300;
    /** Whoever it never gets like that has been alone for too long after so many ticks, so that it is their turn after each time it does this. */
    static final int NEVER = 150;
    /** Somebody is worth so much more for each other player right next to them, up to so many of those. */
    private static final double EACH_NEAR = 0.3;
    private static final int MOST_NEAR = 3;
    /** And so much more when they are almost dead: whoever is out has no time to get better. */
    private static final double WOUNDED = 1;
    /** It rather takes somebody else than the same one again when that takes no longer than this, in seconds. */
    private static final double AGAIN = 0.4;

    /**
     * Somebody it could run at.
     *
     * @param seconds until it can hit them: the way there, or for how long nothing may hit them again
     * @param near    how many others are right next to them
     * @param health  how much of theirs they have left, from 0 to 1
     */
    record Goal(UUID id, double seconds, int near, double health) {}

    private boolean on;
    private int until;
    private UUID last;
    private final Map<UUID, Integer> misses = new HashMap<>();
    /** Until when it does not try it with them. */
    private final Map<UUID, Integer> left = new HashMap<>();
    /** How often it has run at somebody, how often it has hit them, and how often it could not get to them. */
    private int runs, hits, lost;

    void begins(int age) {
        on = true;
        until = age + LASTS;
    }

    void ends() {
        on = false;
    }

    boolean isOn() {
        return on;
    }

    /** Has it done that for long enough? */
    boolean isOver(int age) {
        return on && age >= until;
    }

    /** Whom it runs at next, or null when there is nobody it could get like that. */
    Goal next(List<Goal> all, int age) {
        return all.stream().filter(one -> !isTooHard(one.id, age)).min(Comparator.comparingDouble(this::worth)).orElse(null);
    }

    private double worth(Goal goal) {
        return (goal.seconds + (goal.id.equals(last) ? AGAIN : 0)) / (1 + EACH_NEAR * Math.min(MOST_NEAR, goal.near) + WOUNDED * (1 - goal.health));
    }

    /** Has it tried in vain to run at them? Then it has to get them in another way. */
    boolean isTooHard(UUID who, int age) {
        return left.getOrDefault(who, 0) > age;
    }

    /** It has run at somebody. @param hit it got them @param there it got to them at least */
    void ran(UUID who, boolean hit, boolean there, int age) {
        last = who;
        runs++;
        if (hit) hits++;
        else if (!there) lost++;
        if (hit) {
            misses.remove(who);
            return;
        }
        if (there && misses.merge(who, 1, Integer::sum) < MISSES) return;
        misses.remove(who);
        left.put(who, age + LEAVES);
    }

    /** How that went so far, in a few words. */
    String says() {
        return "it ran at somebody " + runs + " times, " + hits + " of them were hit, and " + lost + " times it did not get to them";
    }
}
