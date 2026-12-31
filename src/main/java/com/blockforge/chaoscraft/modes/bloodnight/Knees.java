package com.blockforge.chaoscraft.modes.bloodnight;

/** Nobody can sneak around forever: after a while their knees crack, again and again, until they have had a short rest. */
final class Knees {
    enum Sound {
        NONE,
        /** They are about to. */
        SOON,
        CRACK
    }

    /** So long before that it can be heard, in ticks. */
    static final int WARNS = 80;
    /** For how long somebody has been sneaking around since they last had a rest, and for how long they have been resting. */
    private int crept, rested;

    /**
     * Some time goes by, in ticks like everything here.
     *
     * @param creeps are they sneaking around right now? Whoever stands still or walks upright rests
     * @param after  after so long they crack
     * @param again  and then every so often
     * @param rest   until they have rested for so long without a break
     */
    Sound tick(boolean creeps, int ticks, int after, int again, int rest) {
        if (!creeps) {
            rested += ticks;
            if (rested >= rest) crept = 0;
            return Sound.NONE;
        }
        rested = 0;
        int before = crept;
        crept += ticks;
        if (crept < after) return before < after - WARNS && crept >= after - WARNS ? Sound.SOON : Sound.NONE;
        int every = Math.max(ticks, again);
        return before < after || (crept - after) / every > (before - after) / every ? Sound.CRACK : Sound.NONE;
    }

    /** For how long they have been sneaking around without a rest. */
    int crept() {
        return crept;
    }
}
