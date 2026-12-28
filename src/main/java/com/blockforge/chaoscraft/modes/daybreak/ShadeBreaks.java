package com.blockforge.chaoscraft.modes.daybreak;

/**
 * When thick clouds hide the sun: a few times, spread evenly from sunrise to the last minute.
 *
 * @param count how many
 * @param ticks how long each one is
 * @param until when the last minute begins, in ticks after sunrise
 */
record ShadeBreaks(int count, double ticks, double until) {
    /** Between two of them there is always at least as much sun as this share of the time. */
    private static final double SUN = 0.3;

    ShadeBreaks {
        count = Math.max(0, count);
        ticks = Math.min(ticks, until / (count + 1) * (1 - SUN));
    }

    static ShadeBreaks of(DaybreakConfig config, SunTimes times) {
        return new ShadeBreaks(config.whole(SunSetting.BREAKS), config.ticks(SunSetting.BREAK_SECONDS), times.lastMinute());
    }

    double start(int index) {
        return until * (index + 1) / (count + 1) - ticks / 2;
    }

    /** Which one it is this long after sunrise, or -1 while the sun is out. */
    int at(double elapsed) {
        if (count == 0 || ticks <= 0) return -1;
        int nearest = (int) Math.round(elapsed * (count + 1) / until) - 1;
        if (nearest < 0 || nearest >= count) return -1;
        double into = elapsed - start(nearest);
        return into >= 0 && into < ticks ? nearest : -1;
    }

    /** Ticks until the sun is back, or 0 when it is out. */
    double left(double elapsed) {
        int now = at(elapsed);
        return now < 0 ? 0 : start(now) + ticks - elapsed;
    }
}
