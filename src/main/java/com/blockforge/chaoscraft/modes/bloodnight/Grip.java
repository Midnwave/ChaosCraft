package com.blockforge.chaoscraft.modes.bloodnight;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Whoever gets away from the giant is remembered until the night is over. Each time it is quicker to turn up again. */
final class Grip {
    /** It has had somebody when it was so close to them, in blocks. */
    static final double CLOSE = 30;
    /** When it leaves somebody for another player, that only counts after so many ticks. */
    static final int HAD = 100;
    /** They cannot get away from it more often than this, in ticks. */
    static final int AGAIN = 300;

    /**
     * What the settings say.
     *
     * @param most   it remembers nobody more often than this
     * @param away   so many blocks away they are out of its reach
     * @param unseen or when it has not seen them for so many ticks
     */
    record Rules(int most, double away, int unseen) {
        static Rules of(BloodConfig config) {
            return new Rules(config.whole(BloodSetting.GRIP_MOST), config.number(BloodSetting.GRIP_AWAY), config.ticks(BloodSetting.GRIP_UNSEEN));
        }
    }

    private final Map<UUID, Integer> levels = new HashMap<>(), last = new HashMap<>();
    /** Whom it is after, or null, since when, and when it last saw them. */
    private UUID after;
    private int since, seen;
    /** It was close to them or had them in sight since they last got away. */
    private boolean had;

    /** How often somebody got away from it. */
    int level(UUID who) {
        return levels.getOrDefault(who, 0);
    }

    /** It remembers somebody from the start. */
    void begin(Rules rules, UUID who) {
        if (rules.most > 0) levels.putIfAbsent(who, 1);
    }

    /**
     * One tick in which it is after somebody.
     *
     * @param sees it has them in sight
     * @return whether they have just got away from it and it remembers that
     */
    boolean follow(Rules rules, UUID who, double distance, boolean sees, int age) {
        if (!who.equals(after)) {
            after = who;
            since = seen = age;
            had = false;
        }
        if (distance <= CLOSE || sees && distance < rules.away) had = true;
        if (sees || !had) seen = age;
        if (!had || distance < rules.away && age - seen < rules.unseen) return false;
        had = false;
        return raise(rules, who, age);
    }

    /** It leaves whoever it is after for somebody else. @return whether they got away from it with that */
    boolean leave(Rules rules, int age) {
        UUID who = after;
        after = null;
        return who != null && had && age - since >= HAD && raise(rules, who, age);
    }

    /** It goes away from them by itself for a while, so that is not how they get away from it. */
    void rests() {
        after = null;
    }

    private boolean raise(Rules rules, UUID who, int age) {
        if (level(who) >= rules.most || last.containsKey(who) && age - last.get(who) < AGAIN) return false;
        levels.merge(who, 1, Integer::sum);
        last.put(who, age);
        return true;
    }
}
