package com.blockforge.chaoscraft.modes.bloodnight;

import com.blockforge.chaoscraft.modes.bloodnight.Rampage.Goal;
import com.blockforge.chaoscraft.modes.bloodnight.Targets.Choice;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

/** Staff can change nearly every number. Whatever they set, also two ends of something the wrong way round, does no harm. */
class ChangedSettingsTest {
    private static final UUID ONE = new UUID(0, 1), TWO = new UUID(0, 2);
    /** What belongs together: from here to there. */
    private static final Map<BloodSetting, BloodSetting> PAIRS = Map.of(BloodSetting.FLASH_LEAST, BloodSetting.FLASH_MOST, BloodSetting.ARRIVES_FROM, BloodSetting.ARRIVES_TO,
            BloodSetting.TELEPORT_ELSE_FROM, BloodSetting.TELEPORT_ELSE_TO, BloodSetting.TELEPORT_LEAST, BloodSetting.TELEPORT_MOST, BloodSetting.TURN_LEAST, BloodSetting.TURN_MOST,
            BloodSetting.HAND_VEINS, BloodSetting.HAND_COMES, BloodSetting.STATIC_NEAR, BloodSetting.STATIC_FROM, BloodSetting.NOISE_CLOSE, BloodSetting.NOISE_FROM);

    @Test
    void atFirstTheyAreTheRightWayRound() {
        PAIRS.forEach((from, to) -> assertTrue(from.field().fallback() < to.field().fallback(), from.path() + " and " + to.path()));
    }

    /** Longer and longer until the warning is over, but no longer than that, and never for less than the least. */
    @Test
    void theStaticFlashesForAsLongAsItMay() {
        Random random = new Random(1);
        for (int least : new int[]{1, 3, 100}) {
            for (int most : new int[]{1, 12, 100}) {
                for (int i = 0; i <= 1000; i++) {
                    int ticks = Omens.lasts(least, most, i / 1000.0, random);
                    assertTrue(ticks >= least && ticks <= Math.max(least, least + (most - least) * i / 1000), ticks + " ticks from " + least + " to " + most);
                }
            }
        }
    }

    @Test
    void theFarScreamIsAsLoudAsItIsSet() {
        assertEquals(6, Omens.volume(60, BloodSetting.FAR_SCREAM_LOUD.field().fallback()), 1e-5, "as it was before that could be changed");
        for (double away : new double[]{1, 8, 16, 60, 500}) {
            for (int i = 1; i <= 20; i++) {
                double loud = i / 20.0, volume = Omens.volume(away, loud);
                // The game makes it quieter on the way, until nothing is left of it where it ends
                double heard = Math.min(1, volume) * (1 - away / (Noise.REACH * Math.max(1, volume)));
                assertEquals(Math.min(0.98, loud), heard, 1e-5, away + " blocks away");
            }
        }
    }

    @Test
    void howeverShortTheTimerIsThereIsAChase() {
        NightTimes night = new NightTimes(300, 3000, 40, 5000);
        for (double least : new double[]{BloodSetting.CHASE_LEAST.field().min(), 0.3, BloodSetting.CHASE_LEAST.field().max()}) {
            for (int length : new int[]{200, 1000, 8040, 20_000}) {
                NightTimes other = night.lasting(length, least);
                assertEquals(length, other.length());
                assertTrue(other.stealth() >= 0 && other.silence() >= 0 && other.chase() >= (int) (length * least), other + " for " + least);
            }
        }
    }

    /** At least for ten minutes, but for no more than five seconds: the shorter one counts. */
    @Test
    void itNeverStaysWithSomebodyForGood() {
        Targets targets = new Targets();
        Targets.Rules rules = new Targets.Rules(100, 200, 0, 12_000, 12_000, 0, 0.3, 0.9);
        List<Choice> all = List.of(new Choice(ONE, 5, 3), new Choice(TWO, 40, 0));
        int turns = 0;
        UUID last = null;
        for (int age = 0; age < 2000; age++) {
            UUID now = targets.pick(rules, all, age);
            if (!now.equals(last)) turns++;
            last = now;
        }
        assertTrue(turns >= 19, "it only had " + turns + " turns");
    }

    @Test
    void nobodySeemsToBeNowhereToIt() {
        assertTrue(1 - BloodSetting.GRIP_CLOSER.field().max() * BloodSetting.GRIP_MOST.field().max() > 0, "whoever got away from it often enough would look closer than right in front of it");
        assertTrue(1 - BloodSetting.TURN_LONELY.field().max() > 0);
    }

    @Test
    void itRunsThroughACrowdAsItIsSet() {
        Rampage rampage = new Rampage(() -> new Rampage.Rules(50, 1, 20, 0, 0, 10));
        rampage.begins(100);
        assertFalse(rampage.isOver(149));
        assertTrue(rampage.isOver(150));
        List<Goal> all = List.of(new Goal(ONE, 1, 3, 0.1), new Goal(TWO, 0.9, 0, 1));
        assertEquals(TWO, rampage.next(all, 0).id(), "it still goes by who is wounded and by groups");
        rampage.ran(TWO, true, true, 0);
        assertEquals(ONE, rampage.next(all, 1).id());
        rampage.ran(ONE, false, true, 1);
        assertTrue(rampage.isTooHard(ONE, 20), "one miss is enough now");
        assertFalse(rampage.isTooHard(ONE, 21));
    }

    @Test
    void itRemembersWhoGotAwayAsItIsSet() {
        Grip grip = new Grip();
        Grip.Rules rules = new Grip.Rules(3, 60, 200, 5, 10, 0);
        for (int age = 0; age < 20; age++) assertFalse(grip.follow(rules, ONE, 10, false, age));
        assertFalse(grip.leave(rules, 20), "it never had them");
        for (int age = 20; age < 25; age++) grip.follow(rules, ONE, 4, false, age);
        assertFalse(grip.leave(rules, 25), "it was not after them for long enough");
        for (int age = 25; age < 40; age++) grip.follow(rules, ONE, 4, false, age);
        assertTrue(grip.leave(rules, 40));
        for (int age = 40; age < 55; age++) grip.follow(rules, ONE, 4, false, age);
        assertTrue(grip.leave(rules, 55), "nobody has to wait for that any more");
    }

    @Test
    void theHeartsNeverTakeAwayAllOfThePauses() {
        assertEquals(1, Pauses.Rules.left(0.5, 0.04, 0));
        assertEquals(0.8, Pauses.Rules.left(0.5, 0.04, 5), 1e-9);
        assertEquals(0.5, Pauses.Rules.left(0.5, 0.04, 30));
        assertTrue(BloodSetting.TELEPORT_SHORTEST.field().min() > 0, "it would teleport all the time");
    }
}