package com.blockforge.chaoscraft.modes.bloodnight;

import com.blockforge.chaoscraft.api.test.GameBlocks;
import com.blockforge.chaoscraft.modes.bloodnight.Attention.Clue;
import com.blockforge.chaoscraft.modes.bloodnight.Attention.Rules;
import com.blockforge.chaoscraft.modes.bloodnight.Senses.Hearing;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.Map;
import java.util.UUID;
import java.util.function.ToDoubleFunction;

import static com.blockforge.chaoscraft.modes.bloodnight.BloodSetting.*;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** For how long somebody can be careless before it notices, in the seconds that the settings are in. */
class NoticeTest {
    private static final UUID WHO = new UUID(0, 1);
    private static final double SAME = 1e-9;
    /** One look in seconds. */
    private static final double LOOK = Senses.EVERY / 20.0;

    /** What makes a noise is only known together with the rest of the game. */
    @BeforeAll
    static void game() {
        GameBlocks.load();
    }

    private static double usual(BloodSetting setting) {
        return setting.field().fallback();
    }

    private static ToDoubleFunction<BloodSetting> with(Map<BloodSetting, Double> other) {
        return setting -> other.getOrDefault(setting, usual(setting));
    }

    /** How much each look and each noise is worth, for every distance. */
    @Test
    void theUsualSettingsAddUpToThis() {
        Hearing hearing = Hearing.of(NoticeTest::usual);
        for (double near = 0; near <= 1; near += 0.05) {
            double speed = 0.2 + 0.8 * near, most = 0.35 + 0.9 * near;
            assertEquals(0.2 * speed, LOOK / usual(NOTICES_RUNNING) * hearing.speed(near), SAME);
            assertEquals(0.2 * speed, LOOK / usual(NOTICES_WALKING) * hearing.speed(near), SAME);
            assertEquals(most, hearing.most(near), SAME);
            assertEquals(0.12 * speed, usual(TIRED_SURER) * LOOK * hearing.speed(near), SAME);
            assertEquals(0.06 * speed, usual(GROUP_SURER) * LOOK * hearing.speed(near), SAME);
            double once = Senses.part(usual(NOISES_FAR), near);
            assertEquals(0.35 + 0.65 * near, once, SAME);
            assertEquals(0.45 + 0.7 * near, Senses.again(once, near), SAME);
            assertEquals(0.02 + 0.06 * near, usual(BLOOD_SURER) * LOOK * Senses.part(Senses.BLOOD_FAR, near), SAME);
            assertEquals(0.45 + 0.45 * near, usual(BLOOD_MOST) * Senses.part(Senses.BLOOD_FAR_MOST, near), SAME);
            assertEquals(0.04 + 0.06 * near, usual(SHINE_SURER) * LOOK * Senses.part(Senses.SHINE_FAR, near), SAME);
            assertEquals(0.5 + 0.4 * near, usual(SHINE_MOST) * Senses.part(Senses.SHINE_FAR_MOST, near), SAME);
            assertEquals(0.4 + 1.4 * near, Senses.looks(usual(SIGHT_CLOSE_SECONDS), usual(SIGHT_FAR_SECONDS), near), SAME);
            double deep = usual(LANDING_DEEP) - usual(LANDING_FROM);
            assertEquals(1 + near, NightEars.landing(near * deep, deep, usual(LANDING_TIMES)), SAME);
        }
        assertEquals(0.025, usual(LIGHT_SURER) * LOOK, SAME);
        assertEquals(new Rules(0.3, 0.6, 0.98, 1 / 70.0, 0.1 / 15, 0.15, 2, 0.5), Rules.USUAL);
    }

    /** For how many seconds somebody has to make a noise until it is so sure, or -1 when that never happens. */
    private static double until(ToDoubleFunction<BloodSetting> says, BloodSetting seconds, double near, boolean comes) {
        Rules rules = Rules.of(says);
        Hearing hearing = Hearing.of(says);
        Attention attention = new Attention(() -> rules);
        Clue busy = null;
        for (int look = 1; look < 1000; look++) {
            attention.fade(Senses.EVERY, busy);
            attention.notice(WHO, Sense.STEPS, 0, 0, 0, LOOK / says.applyAsDouble(seconds) * hearing.speed(near), Math.min(1, hearing.most(near)));
            busy = attention.best(0, 0, 0, rules.looks(), busy);
            if ((comes ? attention.sure(0, 0, 0, busy) : busy) != null) return look * LOOK;
        }
        return -1;
    }

    @Test
    void runningNextToItIsNoticedAfterOneSecond() {
        for (BloodSetting seconds : new BloodSetting[]{NOTICES_RUNNING, NOTICES_WALKING}) {
            assertEquals(1.25, until(NoticeTest::usual, seconds, 1, true));
            // It hears somebody run from 35 blocks, and this is 10 blocks away
            assertEquals(1.75, until(NoticeTest::usual, seconds, Senses.near(10, usual(HEARS_STEPS)), true));
            // From further away it is only curious
            assertEquals(-1, until(NoticeTest::usual, seconds, Senses.near(11, usual(HEARS_STEPS)), true));
            assertEquals(0.75, until(NoticeTest::usual, seconds, 0.5, false));
            assertEquals(2.25, until(NoticeTest::usual, seconds, 0, false));
        }
    }

    @Test
    void somebodyWhisperingIsNoticed() {
        for (String typed : new String[]{"/msg Somebody hi", "/r hi", "/Tell Somebody hi", "/minecraft:msg Somebody hi", " /w  Somebody hi"}) assertTrue(NightEars.isWhisper(typed), typed);
        for (String typed : new String[]{"/help msg", "/r", "/cc msg a", "msg Somebody hi", "/", ""}) assertFalse(NightEars.isWhisper(typed), typed);
    }

    /** Whoever changes the seconds gets them. */
    @Test
    void itTakesAsLongAsTheSettingSays() {
        for (double seconds : new double[]{0.25, 1, 3, 6}) {
            assertEquals(seconds, until(with(Map.of(NOTICES_RUNNING, seconds)), NOTICES_RUNNING, 1, true), 0.3);
        }
        // Everywhere it hears them, and not only close by
        ToDoubleFunction<BloodSetting> everywhere = with(Map.of(NOTICES_WITHIN, 1.0));
        assertEquals(1.25 * usual(NOTICES_SLOWER), until(everywhere, NOTICES_RUNNING, 0.01, true), 1.5);
        assertTrue(until(with(Map.of(SURE_COMES, 0.5)), NOTICES_RUNNING, 1, true) < 1, "it does not have to be as sure");
        assertEquals(0, Rules.of(with(Map.of(SURE_FORGETS, 0.0))).fades(), "it never forgets");
    }
}
