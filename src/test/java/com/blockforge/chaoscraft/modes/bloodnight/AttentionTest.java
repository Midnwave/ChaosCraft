package com.blockforge.chaoscraft.modes.bloodnight;

import com.blockforge.chaoscraft.modes.bloodnight.Attention.Clue;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

/** What the giant has noticed, and what of that it cares about. */
class AttentionTest {
    private static final UUID ONE = new UUID(0, 1), TWO = new UUID(0, 2);

    private final Attention attention = new Attention();

    @Test
    void itGetsSurerTheMoreItNotices() {
        for (int i = 1; i <= 3; i++) assertEquals(0.2 * i, attention.notice(ONE, Sense.STEPS, i, 0, 0, 0.2, 1).sure, 1e-9);
        // Something that says little cannot make it surer than that says
        assertEquals(0.6, attention.notice(ONE, Sense.LIGHTS, 9, 0, 0, 0.5, 0.5).sure, 1e-9);
        assertEquals(Sense.STEPS, attention.about(ONE).why, "it still knows that from the steps");
        assertEquals(9, attention.about(ONE).x, "but where they are now counts");
        assertEquals(4, attention.about(ONE).news);
        assertEquals(1, attention.notice(ONE, Sense.SIGHT, 0, 0, 0, 1, 1).sure);
        assertEquals(Sense.SIGHT, attention.about(ONE).why);
        assertNull(attention.about(TWO));
    }

    @Test
    void itForgetsWhatItIsNotBusyWith() {
        Clue busy = attention.notice(ONE, Sense.STEPS, 0, 0, 0, 0.5, 1), other = attention.notice(TWO, Sense.STEPS, 0, 0, 0, 0.5, 1);
        attention.notice(Sense.SMOKE, 0, 0, 0, 0.1);
        attention.fade(20 * 10, busy);
        assertEquals(0.5, busy.sure);
        assertTrue(other.sure < 0.5 && other.sure > 0);
        assertFalse(attention.has(Sense.SMOKE), "it has forgotten that by now");
        attention.fade(20 * 60, null);
        assertNull(attention.about(ONE));
        assertNull(attention.about(TWO));
    }

    /** It makes up its mind a moment after it has noticed something, and must not doubt that again until then. */
    @Test
    void itStaysSureUntilItHasMadeUpItsMind() {
        Clue sure = attention.notice(ONE, Sense.PAIN, 0, 0, 0, 1, 1);
        for (int i = 0; i < 2; i++) attention.fade(Senses.EVERY, null);
        assertSame(sure, attention.best(0, 0, 0, Attention.SURE, null));
        attention.fade(20 * 5, null);
        assertNull(attention.best(0, 0, 0, Attention.SURE, null), "that was a while ago");
    }

    @Test
    void itGoesWhereItIsWorthTheMost() {
        assertNull(attention.best(0, 0, 0, 0, null));
        Clue far = attention.notice(ONE, Sense.STEPS, 90, 0, 0, 0.8, 1), close = attention.notice(TWO, Sense.STEPS, 5, 0, 0, 0.5, 1);
        assertSame(close, attention.best(0, 0, 0, Attention.LOOKS, null), "somebody close by is worth more");
        assertSame(far, attention.best(0, 0, 0, Attention.HURRIES, null), "it is not sure enough about that one");
        assertNull(attention.best(0, 0, 0, Attention.SURE, null));
        // It does not turn back and forth between two that are worth about the same
        Clue same = attention.notice(Sense.SMOKE, -5, 0, 0, 0.55);
        assertSame(same, attention.best(0, 0, 0, Attention.LOOKS, null));
        assertSame(close, attention.best(0, 0, 0, Attention.LOOKS, close));
        attention.forget(same);
        assertFalse(attention.has(Sense.SMOKE));
        attention.forget(close);
        assertNull(attention.about(TWO));
        attention.forget((Clue) null);
    }

    @Test
    void itOnlyComesForPlayers() {
        attention.notice(Sense.SQUEEZE, 0, 0, 0, 1);
        assertNull(attention.sure(0, 0, 0, null), "a thing cannot be hunted, however sure it is about that");
        Clue somebody = attention.notice(ONE, Sense.PAIN, 90, 0, 0, 1, 1);
        assertSame(somebody, attention.sure(0, 0, 0, null), "however much closer the thing is");
    }

    /** Forgetting what it once knew must not take away what it has found out since. */
    @Test
    void oldNewsDoNotTakeNewOnesAway() {
        Clue old = attention.notice(ONE, Sense.STEPS, 0, 0, 0, 1, 1);
        attention.forget(ONE);
        Clue fresh = attention.notice(ONE, Sense.CHAT, 0, 0, 0, 1, 1);
        attention.forget(old);
        assertSame(fresh, attention.about(ONE));
    }

    @Test
    void itLearnsTheTricksOfEachPlayer() {
        assertEquals(1, attention.works(ONE, "bell"));
        attention.fooled(ONE, "bell");
        assertEquals(0.5, attention.works(ONE, "bell"));
        attention.fooled(ONE, "bell");
        assertEquals(0, attention.works(ONE, "bell"));
        assertEquals(1, attention.works(ONE, "music"), "that is another trick");
        assertEquals(1, attention.works(TWO, "bell"), "it was not them");
    }

    @Test
    void aLotOfNoiseDoesNotFillItsHead() {
        for (int i = 0; i < 100; i++) attention.notice(Sense.LURE, i, 0, 0, 0.9);
        Clue best = attention.best(0, 0, 0, 0, null);
        assertTrue(best.x >= 90, "only the last few are left");
    }
}
