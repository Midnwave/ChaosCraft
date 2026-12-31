package com.blockforge.chaoscraft.modes.bloodnight;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** When it may teleport again. It never does that all the time: not to anybody, and even less to the same player. */
final class Pauses {

    /**
     * What the settings say, in ticks.
     *
     * @param any  between two teleports, whoever they are to
     * @param same until it can go to the same player again, by how often they got away from it
     */
    record Rules(int any, int... same) {
        /** @param hearts how many blood hearts still beat when the chase began */
        static Rules of(BloodConfig config, int hearts) {
            double left = left(config.number(BloodSetting.TELEPORT_SHORTEST), config.number(BloodSetting.HEART_TELEPORTS), hearts);
            return new Rules(ticks(config, BloodSetting.TELEPORT_PAUSE, left), ticks(config, BloodSetting.TELEPORT_SAME, left), ticks(config, BloodSetting.TELEPORT_GRIP_1, left),
                    ticks(config, BloodSetting.TELEPORT_GRIP_2, left), ticks(config, BloodSetting.TELEPORT_GRIP_3, left));
        }

        /** How much of the pauses is left. @param least so much of them always is @param each how much shorter each heart makes them */
        static double left(double least, double each, int hearts) {
            return Math.max(least, 1 - each * hearts);
        }

        private static int ticks(BloodConfig config, BloodSetting setting, double left) {
            return (int) Math.round(config.ticks(setting) * left);
        }

        int same(int grip) {
            return same[Math.clamp(grip, 0, same.length - 1)];
        }

        /** Whoever got away from it often enough does not even have the pause that everybody has. */
        int any(int grip) {
            return grip > 0 ? Math.min(any, same(grip)) : any;
        }
    }

    private final Map<UUID, Integer> to = new HashMap<>();
    private Integer last;

    /** Ticks until it may go to somebody again, 0 when it may right now. */
    int left(Rules rules, UUID who, int grip, int age) {
        int any = last == null ? 0 : last + rules.any(grip) - age, same = to.containsKey(who) ? to.get(who) + rules.same(grip) - age : 0;
        return Math.max(0, Math.max(any, same));
    }

    /** It goes to somebody. */
    void went(UUID who, int age) {
        last = age;
        to.put(who, age);
    }
}
