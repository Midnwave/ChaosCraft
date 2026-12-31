package com.blockforge.chaoscraft.modes.bloodnight;

import com.blockforge.chaoscraft.modes.bloodnight.Beat.Squeeze;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** The rhythm of a blood heart: two beats, a rest, and only in the rest it can be squeezed. */
class BeatTest {
    private static final double EVERY = 32, CLOSE = 4;

    private static Beat beaten(double every) {
        Beat beat = new Beat(every, CLOSE);
        while (!beat.tick()) {}
        return beat;
    }

    private static void wait(Beat beat, int ticks) {
        for (int i = 0; i < ticks; i++) beat.tick();
    }

    @Test
    void itBeatsEvenly() {
        Beat beat = new Beat(EVERY, CLOSE);
        int beats = 0;
        for (int i = 0; i < EVERY * 10; i++) if (beat.tick()) beats++;
        assertEquals(10, beats);
    }

    @Test
    void onlyInTheRestItCanBeSqueezed() {
        for (int since = 0; since < EVERY; since++) {
            Beat beat = beaten(EVERY);
            wait(beat, since);
            boolean rests = since >= Beat.SECOND + CLOSE && EVERY - since >= CLOSE;
            assertEquals(rests ? Squeeze.RIGHT : Squeeze.WRONG, beat.squeeze(0), since + " ticks after the first beat");
        }
    }

    @Test
    void onlyOnceInEachRest() {
        Beat beat = beaten(EVERY);
        wait(beat, 15);
        assertEquals(Squeeze.RIGHT, beat.squeeze(0));
        wait(beat, 3);
        assertEquals(Squeeze.AGAIN, beat.squeeze(0));
        wait(beat, (int) EVERY);
        assertEquals(Squeeze.RIGHT, beat.squeeze(0));
    }

    /** What somebody with a bad connection does comes late, but they did it at the right moment. */
    @Test
    void aBadConnectionIsNoDisadvantage() {
        Beat beat = beaten(EVERY);
        wait(beat, (int) EVERY + 1);
        assertEquals(Squeeze.WRONG, beat.squeeze(0), "it has just beaten");
        assertEquals(Squeeze.RIGHT, beat.squeeze(6), "for them it was still before that");
        wait(beat, 12);
        assertEquals(Squeeze.WRONG, beat.squeeze(6), "for them it was still beating");
    }

    @Test
    void itAlwaysLeavesEnoughTime() {
        Beat beat = beaten(EVERY);
        for (int i = 0; i < 100; i++) beat.faster(0.1);
        assertTrue(beat.every() >= Beat.SECOND + 2 * CLOSE + 5);
        assertTrue(new Beat(1, CLOSE).every() >= Beat.SECOND + 2 * CLOSE + 5);
        wait(beat, (int) EVERY * 2);
        while (!beat.tick()) {}
        wait(beat, (int) (Beat.SECOND + CLOSE) + 1);
        assertEquals(Squeeze.RIGHT, beat.squeeze(0));
    }

    @Test
    void eachSqueezeMakesItFaster() {
        Beat beat = beaten(EVERY);
        beat.faster(0.1);
        assertEquals(EVERY * 0.9, beat.every(), 1e-9);
    }
}
