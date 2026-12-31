package com.blockforge.chaoscraft.modes.bloodnight;

import com.blockforge.chaoscraft.modes.bloodnight.Giant.Spot;
import com.blockforge.chaoscraft.modes.bloodnight.Rampage.Goal;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

/** Whom it runs at when it runs right through a crowd, and that whoever turns aside in time is not run over. */
class RampageTest {
    private static final UUID ONE = new UUID(0, 1), TWO = new UUID(0, 2), THREE = new UUID(0, 3);
    /** How fast it is and how fast players are, in blocks a tick. */
    private static final double RUNS = BloodSetting.RUNS.field().fallback() / 20, SPRINTS = 5.6 / 20;
    private static final double TALL = 1.8;

    private final Rampage rampage = new Rampage();

    /** Somebody who has not been hit yet. */
    private static Goal goal(UUID id, double seconds, int near) {
        return new Goal(id, seconds, near, 1);
    }

    private UUID next(int age, Goal... all) {
        Goal next = rampage.next(List.of(all), age);
        return next == null ? null : next.id();
    }

    @Test
    void itRunsAtWhoeverItCanHitFirst() {
        assertNull(next(0));
        assertEquals(TWO, next(0, goal(ONE, 2, 0), goal(TWO, 1, 0)));
        // Two who stand together are worth a longer way
        assertEquals(ONE, next(0, goal(ONE, 1.2, 1), goal(TWO, 1, 0)));
    }

    /** Otherwise everybody would be hit once or twice, and get better again. */
    @Test
    void itFinishesOffWhoeverIsAlmostDead() {
        assertEquals(ONE, next(0, new Goal(ONE, 1.7, 0, 0.25), goal(TWO, 1, 0)));
        assertEquals(ONE, next(0, new Goal(ONE, 1, 0, 0.5), new Goal(TWO, 1, 0, 0.75)));
        // But it does not run past everybody else for that
        assertEquals(TWO, next(0, new Goal(ONE, 3, 0, 0.25), goal(TWO, 1, 0)));
    }

    @Test
    void itRatherTakesSomebodyElseThanTheSameOneAgain() {
        rampage.ran(ONE, true, true, 0);
        assertEquals(TWO, next(1, goal(ONE, 1, 0), goal(TWO, 1.3, 0)));
        assertEquals(ONE, next(1, goal(ONE, 1, 0), goal(TWO, 3, 0)));
        assertEquals(ONE, next(1, goal(ONE, 1, 0)));
    }

    /** Whoever it cannot get like that has to be got in another way, or it would run past them until the night is over. */
    @Test
    void itDoesNotTryForever() {
        Goal one = goal(ONE, 1, 0), two = goal(TWO, 5, 0);
        rampage.ran(ONE, false, true, 0);
        assertEquals(ONE, next(1, one, two), "one miss is not enough to give up");
        rampage.ran(ONE, false, true, 1);
        assertTrue(rampage.isTooHard(ONE, 2));
        assertEquals(TWO, next(2, one, two));
        assertNull(next(2, one));
        assertEquals(ONE, next(1 + Rampage.LEAVES, one, two));
        // Whoever it does not even get to is left alone at once, and a hit makes up for a miss
        rampage.ran(TWO, false, false, 0);
        assertTrue(rampage.isTooHard(TWO, 1));
        for (int i = 0; i < 5; i++) {
            rampage.ran(THREE, false, true, i);
            rampage.ran(THREE, true, true, i);
        }
        assertFalse(rampage.isTooHard(THREE, 6));
    }

    @Test
    void itStopsAfterAWhile() {
        assertFalse(rampage.isOn());
        assertFalse(rampage.isOver(10_000));
        rampage.begins(100);
        assertTrue(rampage.isOn());
        assertFalse(rampage.isOver(99 + Rampage.LASTS));
        assertTrue(rampage.isOver(100 + Rampage.LASTS));
        rampage.ends();
        assertFalse(rampage.isOn());
    }

    /**
     * Does it run over somebody who goes another way? They run past in front of it, and it runs to where they would be when it gets there.
     *
     * @param runs  how fast it is, in blocks a tick
     * @param still for how many ticks it still stands there without turning
     * @param ticks how long its way is after that
     * @param late  how many ticks they need to see that it does not turn any more
     * @param was   how fast they were going until then, and how fast after that, in blocks a tick
     */
    private static boolean isRunOver(double runs, int still, double ticks, double reach, int late, double was, double then) {
        double meets = (still + ticks) * was;
        for (int tick = 0; tick <= still + ticks + 5; tick++) {
            double aside = Math.min(tick, late) * was + Math.max(0, tick - late) * then - meets;
            if (Charge.gets(new Spot(aside, 0, (ticks - Math.max(0, tick - still)) * runs), 1, reach, TALL)) return true;
        }
        return false;
    }

    /** However fast it is by then: with all the hearts left and with too little time for everybody. */
    @Test
    void whoeverTurnsAsideInTimeIsNotRunOver() {
        Charge charge = new Charge(null);
        double reach = charge.getConfig().getOption("reaches-blocks"), straight = charge.getConfig().getOption("straight-on-for-seconds") * 20;
        for (double faster : new double[]{1, 1 + BloodSetting.HURRY_SPEED.field().fallback(), (1 + BloodSetting.HURRY_SPEED.field().fallback()) * 1.4}) {
            double runs = RUNS * faster;
            assertTrue(isRunOver(runs, 0, straight, reach, 1000, 0, 0), "it does not even get somebody who only stands there");
            assertTrue(isRunOver(runs, 0, straight, reach, 1000, SPRINTS, SPRINTS), "it does not get somebody who only runs on");
            // Half a second is enough for everybody, also with a bad connection
            for (int late = 0; late <= 9; late++) assertFalse(isRunOver(runs, 0, straight, reach, late, 0, SPRINTS), "somebody who needs " + late + " ticks is run over");
            assertTrue(isRunOver(runs, 0, straight, reach, 14, 0, SPRINTS), "there is no hurry to get out of its way");
        }
    }

    /** However close it is when it draws itself up, there is as much time to get out of its way as from far away. */
    @Test
    void whoeverTurnsBackInTimeIsNotRunOverFromCloseBy() {
        Charge charge = new Charge(null);
        double reach = charge.getConfig().getOption("reaches-blocks"), straight = charge.getConfig().getOption("straight-on-for-seconds") * 20;
        for (double way = Charge.FROM * 20; way <= straight; way++) {
            int still = Charge.still(way, straight);
            String from = " from " + way + " ticks away";
            assertTrue(still + way >= straight - 0.5, "it is there too soon" + from);
            for (int late = 0; late <= 9; late++) {
                assertFalse(isRunOver(RUNS, still, way, reach, late, SPRINTS, -SPRINTS), "somebody who turns back after " + late + " ticks is run over" + from);
                assertFalse(isRunOver(RUNS, still, way, reach, late, SPRINTS, 0), "somebody who stops after " + late + " ticks is run over" + from);
            }
            assertTrue(isRunOver(RUNS, still, way, reach, 1000, SPRINTS, SPRINTS), "it does not get somebody who only runs on" + from);
            assertTrue(isRunOver(RUNS, still, way, reach, 1000, 0, 0), "it does not get somebody who only stands there" + from);
        }
        assertEquals(Charge.STILL, Charge.still(2 * straight, straight), "it stands there for longer than it has to");
    }

    /** While it is after one of many the others have a rest, so there it is harder to get away. But whoever is quick still does. */
    @Test
    void withOthersThereIsLessTimeToGetOutOfItsWay() {
        Charge charge = new Charge(null);
        double reach = charge.getConfig().getOption("reaches-blocks"), alone = charge.getConfig().getOption("straight-on-for-seconds") * 20;
        double others = charge.getConfig().getOption("straight-on-with-others-for-seconds") * 20;
        assertTrue(others < alone);
        for (double way = Charge.FROM * 20; way <= others; way++) {
            int still = Charge.still(way, others);
            for (int late = 0; late <= 8; late++) assertFalse(isRunOver(RUNS, still, way, reach, late, SPRINTS, -SPRINTS), "somebody who turns back after " + late + " ticks is run over from " + way + " ticks away");
            assertFalse(isRunOver(RUNS, Charge.still(way, alone), way, reach, 14, SPRINTS, -SPRINTS), "somebody alone who turns back after 14 ticks is run over from " + way + " ticks away");
            // It never stands there for less than a moment, so from a little further away there is a little more time
            if (still > Charge.STILL) assertTrue(isRunOver(RUNS, still, way, reach, 14, SPRINTS, -SPRINTS), "it is no harder with others from " + way + " ticks away");
        }
    }

    @Test
    void whoeverIsFarAboveOrBelowItIsNotRunOver() {
        assertTrue(Charge.gets(new Spot(0, 0, 3), 1, 3.5, TALL));
        assertTrue(Charge.gets(new Spot(-3, 2, 0), 1, 3.5, TALL));
        assertFalse(Charge.gets(new Spot(0, 6, 1), 1, 3.5, TALL));
        assertFalse(Charge.gets(new Spot(0, -6, 1), 1, 3.5, TALL));
        assertFalse(Charge.gets(new Spot(3, 0, 3), 1, 3.5, TALL));
        // Something half as big gets just as far, but everything is twice as far away for it
        assertTrue(Charge.gets(new Spot(-6, 4, 0), 0.5, 3.5, TALL));
        assertFalse(Charge.gets(new Spot(0, 12, 2), 0.5, 3.5, TALL));
    }
}
