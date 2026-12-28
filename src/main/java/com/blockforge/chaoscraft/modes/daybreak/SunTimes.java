package com.blockforge.chaoscraft.modes.daybreak;

/**
 * When everything in a round happens, in ticks, and where the world's clock should stand.
 *
 * @param prepare how long players have to prepare
 * @param intro   how long the song plays before the sun is up
 * @param length  from sunrise to sunset
 * @param last    how long the last minute is, 0 for none
 * @param dawn    world time at sunrise
 * @param dusk    world time at sunset, on the day after
 */
record SunTimes(int prepare, int intro, int length, int last, int dawn, int dusk) {
    static final int DAY = 24000;
    /** The darkest the wait begins, a while after midnight. */
    private static final int NIGHT = 18700;
    /** The last of the night: the sky is about to turn, the sun is not there yet. */
    private static final int BEFORE_DAWN = 200;
    /** The night never passes faster than this, so a short wait begins later instead. */
    private static final double FASTEST = 2;

    static SunTimes of(DaybreakConfig config) {
        int prepare = config.ticks(SunSetting.PREPARE);
        int length = config.ticks(SunSetting.LENGTH);
        int last = config.on(SunSetting.LAST) ? Math.min(length / 2, config.ticks(SunSetting.LAST_SECONDS)) : 0;
        return new SunTimes(prepare, Math.min(prepare, config.ticks(SunSetting.INTRO)), length, last,
                config.whole(SunSetting.DAWN), config.whole(SunSetting.DUSK));
    }

    /** The same round with another length, for a timer that was started with one of its own. */
    SunTimes lasting(int length) {
        return new SunTimes(prepare, intro, length, Math.min(length / 2, last), dawn, dusk);
    }

    /** When the last minute begins, in ticks after sunrise. */
    int lastMinute() {
        return length - last;
    }

    /** How much of the last minute is over, less than 0 before it. */
    double lastShare(double elapsed) {
        return last <= 0 ? -1 : (elapsed - lastMinute()) / last;
    }

    /** The song's intro has to begin now for it to be over at sunrise. */
    boolean songBy(int left) {
        return left <= intro;
    }

    /** How far the world's clock goes in one tick of preparing. */
    double nightSpeed() {
        return Math.min(FASTEST, (double) (dawn - BEFORE_DAWN - NIGHT) / prepare);
    }

    /** The world's time with this much left to prepare. */
    double nightTime(int left) {
        return dawn - BEFORE_DAWN - left * nightSpeed();
    }

    /** How far the world's clock goes in one tick of the day. */
    double daySpeed() {
        return (double) (DAY + dusk - dawn) / length;
    }

    /** The world's time this long after sunrise; past 24000 it is the next day's. */
    double dayTime(double elapsed) {
        return dawn + Math.max(0, Math.min(length, elapsed)) * daySpeed();
    }

    /** The world's time in the middle of a night that is not real. */
    double falseNight() {
        return DAY + dusk + 1100;
    }

    /** "3:20" for what is left, counting a second that has begun as a whole one. */
    static String clock(long ticks) {
        long seconds = (Math.max(0, ticks) + 19) / 20;
        return seconds / 60 + ":" + (seconds % 60 < 10 ? "0" : "") + seconds % 60;
    }
}
