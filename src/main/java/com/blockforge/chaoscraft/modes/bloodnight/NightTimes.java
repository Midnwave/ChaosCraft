package com.blockforge.chaoscraft.modes.bloodnight;

/**
 * How long each part of a night is, in ticks. The timer shows what is left of the three parts after the warning
 * together, so it does not tell when the chase begins.
 */
record NightTimes(int warning, int stealth, int silence, int chase) {
    private static final int SECOND = 20;
    /** However short the timer is set, this much of it is a chase. */
    private static final double LEAST_CHASE = 0.3;

    static NightTimes of(BloodConfig config) {
        return new NightTimes(config.ticks(BloodSetting.WARNING), config.length(BloodSetting.STEALTH, BloodConfig.Text.STEALTH_SONG),
                config.ticks(BloodSetting.SILENCE), config.length(BloodSetting.CHASE, BloodConfig.Text.CHASE_SONG)).whole();
    }

    /** The timer only knows whole seconds, so the chase gets what is missing to the next one. */
    NightTimes whole() {
        return new NightTimes(warning, stealth, silence, chase + Math.floorMod(-length(), SECOND));
    }

    /** From the beginning of the first song to the end of the second. */
    int length() {
        return stealth + silence + chase;
    }

    /** The same night when the timer was set to another time: the chase is what changes, as long as there is enough of it. */
    NightTimes lasting(int length) {
        int most = (int) (length * (1 - LEAST_CHASE)), before = stealth + silence;
        if (before <= most) return new NightTimes(warning, stealth, silence, length - before);
        int hush = Math.min(silence, most);
        return new NightTimes(warning, most - hush, hush, length - most);
    }

    /** @param elapsed ticks since the first song began */
    Phase at(double elapsed) {
        if (elapsed < stealth) return Phase.STEALTH;
        if (elapsed < stealth + silence) return Phase.SILENCE;
        return elapsed < length() ? Phase.CHASE : Phase.OVER;
    }

    /** Ticks since the first song when a part begins. */
    int start(Phase phase) {
        return switch (phase) {
            case WARNING, STEALTH -> 0;
            case SILENCE -> stealth;
            case CHASE -> stealth + silence;
            case OVER -> length();
        };
    }

    /** "3:20" for what is left, counting a second that has begun as a whole one. */
    static String clock(long ticks) {
        long seconds = (Math.max(0, ticks) + SECOND - 1) / SECOND;
        return seconds / 60 + ":" + (seconds % 60 < 10 ? "0" : "") + seconds % 60;
    }
}
