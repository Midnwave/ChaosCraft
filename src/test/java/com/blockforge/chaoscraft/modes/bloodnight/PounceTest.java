package com.blockforge.chaoscraft.modes.bloodnight;

import com.blockforge.chaoscraft.api.path.Stance;
import com.blockforge.chaoscraft.api.test.GameBlocks;
import com.blockforge.chaoscraft.modes.bloodnight.Giant.Spot;
import com.blockforge.chaoscraft.modes.bloodnight.GiantMoves.Move;
import com.blockforge.chaoscraft.modes.bloodnight.GiantMoves.Pose;
import org.bukkit.Location;
import org.bukkit.util.Vector;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** What it does while it runs after somebody: it leaps at where they are about to be, strikes at them from right behind, or gets in front of them. Whoever sees that in time has an answer. */
class PounceTest {
    private static final double SPRINTS = 5.6 / 20, TALL = Aim.TALL, USUAL = BloodSetting.GIANT_SIZE.field().fallback();
    /** Everybody is as quick as that, also with a bad connection, and whoever needs so long is too late, in ticks. */
    private static final int QUICK = 8, SLOW = 13;

    /** Some of the attacks it compares need them. */
    @BeforeAll
    static void loadBlocks() {
        GameBlocks.load();
    }

    /** It aims at where they would be. Is somebody hit who goes another way after so many ticks? @param turns by so many degrees @param speed blocks a tick after that */
    private static boolean lands(int late, double turns, double speed) {
        Pounce pounce = new Pounce(null);
        double reach = pounce.getConfig().getOption("reaches-blocks");
        int ticks = (int) Math.round(pounce.getConfig().getOption("lands-after-the-snap-seconds") * 20);
        for (int off = -1; off <= 1; off++) {
            int gone = ticks + off, straight = Math.min(gone, late);
            double way = Math.toRadians(turns), left = gone - straight;
            if (Pounce.gets(Math.sin(way) * left * speed, 0, straight * SPRINTS + Math.cos(way) * left * speed - ticks * SPRINTS, reach, TALL)) return true;
        }
        return false;
    }

    @Test
    void whoeverRunsOnIsHitAndWhoeverTurnsAsideIsNot() {
        assertTrue(lands(1000, 0, SPRINTS), "it does not get somebody who only runs on");
        for (int late = 0; late <= QUICK; late++) {
            for (double turns : new double[] {90, -90, 120, 180}) assertFalse(lands(late, turns, SPRINTS), "it gets somebody who turns by " + turns + " degrees after " + late + " ticks");
        }
        for (double turns : new double[] {0, 90, 180}) assertTrue(lands(SLOW, turns, SPRINTS), "there is no hurry to turn by " + turns + " degrees");
        // A little to the side is not enough, and to stop only helps whoever is quick
        assertTrue(lands(QUICK, 20, SPRINTS));
        assertFalse(lands(4, 0, 0), "it gets somebody who stops at once");
        assertTrue(lands(14, 0, 0));
    }

    /** Whoever has turned just before its jaws snap and turns aside then is safe as well, also when that is the way they came from. */
    @Test
    void itDoesNotMatterWhereSomebodyCameFrom() {
        Pounce pounce = new Pounce(null);
        double reach = pounce.getConfig().getOption("reaches-blocks");
        int ticks = (int) Math.round(pounce.getConfig().getOption("lands-after-the-snap-seconds") * 20);
        for (int before = 0; before <= 10; before++) {
            Strikes.Track track = new Strikes.Track();
            Vector at = new Vector();
            for (int tick = 0; tick < 20 + before; tick++) {
                at.add(tick < 20 ? new Vector(SPRINTS, 0, 0) : new Vector(0, 0, SPRINTS));
                track.follow(at.toLocation(null));
            }
            Vector there = at.clone().add(track.on().multiply(ticks));
            if (before > 0) assertEquals(at.getX(), there.getX(), 1e-9, "it does not count on the way they run now, " + before + " ticks after they have turned");
            for (int late = 0; late <= QUICK; late++) {
                for (int side : new int[] {1, -1}) {
                    Vector now = at.clone().add(new Vector(0, 0, SPRINTS * late)).add(new Vector(SPRINTS * side * (ticks - 1 - late), 0, 0));
                    if (before == 0) now = at.clone().add(new Vector(SPRINTS * late, 0, SPRINTS * side * (ticks - 1 - late)));
                    assertFalse(Pounce.gets(now.getX() - there.getX(), 0, now.getZ() - there.getZ(), reach, TALL), "it gets somebody who has turned " + before + " ticks before and turns aside after " + late);
                }
            }
        }
        // Whoever stands still is not expected anywhere else
        Strikes.Track still = new Strikes.Track();
        for (int tick = 0; tick < 5; tick++) still.follow(new Location(null, 3, 64, 3));
        assertEquals(new Vector(), still.on());
    }

    @Test
    void itsClawsComeDownInFrontOfIt() {
        Location from = new Location(null, 0, 64, 0), there = new Location(null, 0, 66, 6);
        assertEquals(new Vector(0, 66, 4), Pounce.lands(from, there, 2).toVector());
        // Not behind where it is already
        assertEquals(new Vector(0, 66, 0), Pounce.lands(from, there, 20).toVector());
        assertEquals(there.toVector(), Pounce.lands(there, there, 2).toVector());
        assertTrue(Pounce.gets(0, 1.2, 0, 2, TALL) && Pounce.gets(0, -3, 0, 2, TALL), "a jump or a step in the ground is enough to be safe");
        assertFalse(Pounce.gets(0, 6, 0, 2, TALL) || Pounce.gets(0, -9, 0, 2, TALL));
    }

    /** It swings its claws while it is in the air, so they are down when it lands. */
    @Test
    void itLandsWhenItsClawsAreDown() {
        Blow blow = GiantMoves.read().get(Pose.SWIPE).blows().getFirst();
        double lands = (Pounce.AIR - Pounce.SWINGS) / 20.0;
        assertTrue(lands >= blow.from() && lands <= blow.to() + 0.05, "its claws are down from " + blow.from() + " to " + blow.to() + ", and it lands after " + lands);
    }

    @Test
    void itOnlyDoesThatToWhoeverRuns() {
        for (boolean runs : new boolean[] {true, false}) assertEquals(runs, new Pounce(null).isOnTheRun() && new CutOff(null).isOnTheRun() && runs);
        for (GiantAttack attack : Strikes.all(null)) assertEquals(attack instanceof Pounce || attack instanceof RunningClaw || attack instanceof CutOff || attack instanceof Charge, attack.isOnTheRun(), attack.getId());
    }

    /** Its claws go from one side to the other, and get whoever it stays right behind, also when they are a little to its side. */
    @Test
    void itsClawsGetWhoeverItIsBehind() {
        Map<Pose, Move> moves = GiantMoves.read();
        Blow blow = moves.get(Pose.RAKE).blows().getFirst();
        for (double size : new double[] {0.25, USUAL, 1, 1.5}) {
            double far = Math.min(BloodSetting.HEELS.field().fallback(), RunningClaw.BEHIND * size) / size;
            for (int aside = -60; aside <= 60; aside += 10) {
                double way = Math.toRadians(aside);
                assertTrue(blow.hits(blow.from() - 0.05, blow.to(), Math.sin(way) * far, 0, Math.cos(way) * far, GiantAttack.WIDE / size, TALL / size),
                        "it misses somebody who is " + aside + " degrees to its side when its size is " + size);
            }
        }
        assertEquals(2 * moves.get(Pose.RUN).length(), moves.get(Pose.RAKE).length(), 1e-6, "its legs do not go on as they did before");
    }

    /** Players do not want it to run in front of them. Staff can turn that on. */
    @Test
    void itOnlyGetsInFrontOfSomebodyWhenStaffWantThat() {
        assertFalse(new CutOff(null).getConfig().isEnabled());
        assertTrue(new Pounce(null).getConfig().isEnabled() && new RunningClaw(null).getConfig().isEnabled());
        assertEquals(0, BloodSetting.GUESSES.field().fallback(), "it runs to where they would be, and not after them");
    }

    // ---- In front of somebody ----

    /** Where it is, seen from somebody who runs to where z is more, after it has run past them. */
    private static Vector runsPast(double size, double fast) {
        Vector way = new Vector(0, 0, 1), off = new Vector(0.5, 0, -BloodSetting.HEELS.field().fallback());
        CutOff cut = new CutOff(null);
        double aside = cut.getConfig().getOption("passes-at-blocks"), ahead = CutOff.ahead(cut.getConfig().getOption("stops-ahead-of-them-blocks"), size), closest = Double.MAX_VALUE;
        for (int tick = 0; tick < 60; tick++) {
            if (CutOff.isThere(off, way, ahead)) {
                assertTrue(closest > 2, "it runs right through them: " + closest);
                return off;
            }
            Vector to = CutOff.heads(off, way, 1, aside, ahead).subtract(off);
            off.add(to.normalize().multiply(fast / 20)).subtract(way.clone().multiply(SPRINTS));
            closest = Math.min(closest, off.length());
        }
        throw new AssertionError("it never gets in front of them, it is at " + off);
    }

    /** Its claws, when it stands in front of somebody who runs towards it. @param late after so many ticks they turn back */
    private static boolean strikes(double size, double far, int late) {
        int draws = (int) Math.round(new CutOff(null).getConfig().getOption("draws-itself-up-for-seconds") * 20);
        Blow blow = GiantMoves.read().get(Pose.SWIPE).blows().getFirst();
        for (int tick = draws; tick < draws + 20; tick++) {
            double now = (tick - draws) / 20.0, left = far - Math.min(tick, late) * SPRINTS + Math.max(0, tick - late) * SPRINTS;
            Spot at = new Spot(0, 0, left / size);
            if (now >= blow.from() && now - 0.05 <= blow.to() && blow.hits(now - 0.05, now, at.right(), at.up(), at.ahead(), GiantAttack.WIDE / size, TALL / size)) return true;
        }
        return false;
    }

    @Test
    void whoeverTurnsBackWhenItIsInFrontOfThemIsNotHit() {
        for (double size : new double[] {USUAL, 0.75, 1, 1.5}) {
            double far = runsPast(size, BloodSetting.RUNS.field().fallback()).length();
            assertTrue(strikes(size, far, 1000), "it does not get somebody who runs right into it when its size is " + size);
            for (int late = 0; late <= QUICK; late++) assertFalse(strikes(size, far, late), "it gets somebody who turns back after " + late + " ticks when its size is " + size);
            assertTrue(strikes(size, far, SLOW), "there is no hurry to turn back when its size is " + size);
        }
    }

    @Test
    void itOnlyNeedsRoomOnOneSide() {
        Aim runs = new Aim(new Spot(0, 0, 7), Stance.UPRIGHT, true, true, true, true, true, false, USUAL, 5.6, true);
        assertTrue(runs.flees() && runs.clear().flees() && runs.clear().pace() == runs.pace());
        assertEquals(1, CutOff.ahead(0, 0.25), 1e-9, "it never stops right on top of them");
    }
}