package com.blockforge.chaoscraft.modes.bloodnight;

/**
 * When a blood heart beats, and whether somebody squeezes it at the right moment. It beats twice in quick succession, then
 * it rests, and that is when it can be squeezed. All times are in ticks.
 */
final class Beat {
    /** The second beat comes so long after the first one. */
    static final double SECOND = 6;
    /** However often it is squeezed, there is always so much time in between, as long as nobody has changed that. */
    private static final double LEAST_REST = BloodSetting.HEART_REST.field().fallback() * 20;

    enum Squeeze {
        RIGHT, WRONG,
        /** Once more between the same two beats. That does nothing. */
        AGAIN
    }

    private final double close, rest;
    private double every;
    private double age, last, before = Double.NEGATIVE_INFINITY;
    /** When the rest began in which it was squeezed last. */
    private double squeezed = Double.NEGATIVE_INFINITY;

    Beat(double every, double close) {
        this(every, close, LEAST_REST);
    }

    /** @param close so close to a beat a squeeze is wrong @param rest there is always so much time for one in between */
    Beat(double every, double close, double rest) {
        this.close = close;
        this.rest = rest;
        this.every = Math.max(every, least());
    }

    private double least() {
        return SECOND + 2 * close + rest;
    }

    /** @return whether it beats right now */
    boolean tick() {
        age++;
        if (age < last + every) return false;
        before = last;
        last += every;
        return true;
    }

    /** Somebody squeezes it. @param late how long ago that was for them, as they see and hear everything a little later */
    Squeeze squeeze(double late) {
        double at = age - late, began = at >= last ? last : before;
        double since = at - began, left = (began == last ? every : last - before) - since;
        if (since < SECOND + close || left < close) return Squeeze.WRONG;
        if (squeezed == began) return Squeeze.AGAIN;
        squeezed = began;
        return Squeeze.RIGHT;
    }

    /** From now on it beats faster. @param share by how much of what it is now */
    void faster(double share) {
        every = Math.max(least(), every * (1 - share));
    }

    double every() {
        return every;
    }
}
