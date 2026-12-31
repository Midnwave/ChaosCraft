package com.blockforge.chaoscraft.modes.bloodnight;

import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Supplier;

/**
 * With a crowd the giant has no time for one after the other, so it runs right through all of them: at the next one as soon as
 * it is past the last one. In between it is after one of them for a while as usual, so that those get their turn as well whom it
 * cannot get like that, because they are deep down or high up.
 */
final class Rampage {
    /** What the settings say at first, from here on: with fewer players than this it is no crowd. */
    static final int CROWD = (int) BloodSetting.CROWD_PLAYERS.field().fallback();
    /** It runs through them for so many ticks. */
    static final int LASTS = usual(BloodSetting.CROWD_LASTS);
    /** When it has missed somebody too often in a row it does not try that again for so many ticks. When it could not even get to them that is at once. */
    static final int LEAVES = usual(BloodSetting.CROWD_LEAVES);
    /** Whoever it never gets like that has been alone for too long after so many ticks, so that it is their turn after each time it does this. */
    static final int NEVER = usual(BloodSetting.CROWD_REACHES);
    /** No more than so many others right next to somebody make them worth more. */
    private static final int MOST_NEAR = 3;

    /**
     * What the settings say, with times in ticks.
     *
     * @param lasts   it runs through them for so long
     * @param misses  when it has missed somebody so often in a row it does not try that again
     * @param leaves  for so long
     * @param near    somebody is worth so much more for each other player right next to them
     * @param wounded and so much more when they are almost dead: whoever is out has no time to get better
     * @param again   it rather takes somebody else than the same one again when that takes no longer than this, in seconds
     */
    record Rules(int lasts, int misses, int leaves, double near, double wounded, double again) {
        /** As it is at first. */
        private static final Rules USUAL = new Rules(LASTS, (int) BloodSetting.CROWD_MISSES.field().fallback(), LEAVES, BloodSetting.CROWD_NEAR.field().fallback(),
                BloodSetting.CROWD_WOUNDED.field().fallback(), BloodSetting.CROWD_AGAIN.field().fallback());

        static Rules of(BloodConfig config) {
            return new Rules(config.ticks(BloodSetting.CROWD_LASTS), config.whole(BloodSetting.CROWD_MISSES), config.ticks(BloodSetting.CROWD_LEAVES), config.number(BloodSetting.CROWD_NEAR),
                    config.number(BloodSetting.CROWD_WOUNDED), config.number(BloodSetting.CROWD_AGAIN));
        }
    }

    /**
     * Somebody it could run at.
     *
     * @param seconds until it can hit them: the way there, or for how long nothing may hit them again
     * @param near    how many others are right next to them
     * @param health  how much of theirs they have left, from 0 to 1
     */
    record Goal(UUID id, double seconds, int near, double health) {}

    private final Supplier<Rules> rules;
    private boolean on;
    private int until;
    private UUID last;
    private final Map<UUID, Integer> misses = new HashMap<>();
    /** Until when it does not try it with them. */
    private final Map<UUID, Integer> left = new HashMap<>();
    /** How often it has run at somebody, how often it has hit them, and how often it could not get to them. */
    private int runs, hits, lost;

    /** As it is at first. */
    Rampage() {
        this(() -> Rules.USUAL);
    }

    Rampage(Supplier<Rules> rules) {
        this.rules = rules;
    }

    private static int usual(BloodSetting setting) {
        return (int) Math.round(setting.field().fallback() * 20);
    }

    void begins(int age) {
        on = true;
        until = age + rules.get().lasts;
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
        Rules rules = this.rules.get();
        return all.stream().filter(one -> !isTooHard(one.id, age)).min(Comparator.comparingDouble(one -> worth(rules, one))).orElse(null);
    }

    private double worth(Rules rules, Goal goal) {
        return (goal.seconds + (goal.id.equals(last) ? rules.again : 0)) / (1 + rules.near * Math.min(MOST_NEAR, goal.near) + rules.wounded * (1 - goal.health));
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
        if (there && misses.merge(who, 1, Integer::sum) < rules.get().misses) return;
        misses.remove(who);
        left.put(who, age + rules.get().leaves);
    }

    /** How that went so far, in a few words. */
    String says() {
        return "it ran at somebody " + runs + " times, " + hits + " of them were hit, and " + lost + " times it did not get to them";
    }
}
