package com.blockforge.chaoscraft.modes.bloodnight;

import com.blockforge.chaoscraft.modes.bloodnight.GiantMoves.Pose;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** Where and when something of the giant hits. */
class BlowTest {
    private static final double WIDE = 0.3, TALL = 1.8, TICK = 0.05;

    private static boolean hits(Blow blow, double before, double now, double right, double up, double ahead) {
        return blow.hits(before, now, right, up, ahead, WIDE, TALL);
    }

    @Test
    void onlyWhileItLasts() {
        Blow blow = new Blow(1, 1.2, 0, 4, Blow.circle(0, 5, 2));
        assertFalse(hits(blow, 0.9, 0.95, 0, 0, 5));
        assertTrue(hits(blow, 0.95, 1, 0, 0, 5));
        assertTrue(hits(blow, 1.18, 1.23, 0, 0, 5));
        assertFalse(hits(blow, 1.23, 1.28, 0, 0, 5));
    }

    @Test
    void onlyAsHighAsItIs() {
        Blow blow = new Blow(1, 1.2, 0, 4, Blow.circle(0, 5, 2));
        assertTrue(hits(blow, 1, 1.05, 0, -1.7, 5), "its lowest part goes over their head");
        assertFalse(hits(blow, 1, 1.05, 0, -1.9, 5));
        assertTrue(hits(blow, 1, 1.05, 0, 3.9, 5));
        assertFalse(hits(blow, 1, 1.05, 0, 4.1, 5));
    }

    @Test
    void aCircleIsRoundAndALaneIsStraight() {
        Blow circle = new Blow(0, 1, 0, 4, Blow.circle(1, 5, 2)), lane = new Blow(0, 1, 0, 4, Blow.lane(0, -1, 10, 3));
        assertTrue(hits(circle, 0, 0.1, 3.2, 0, 5));
        assertFalse(hits(circle, 0, 0.1, 3.4, 0, 5));
        assertFalse(hits(circle, 0, 0.1, 2.9, 0, 6.9), "in the corner of a square, but not in the circle");
        assertTrue(hits(lane, 0, 0.1, 1.7, 0, 9.2));
        assertFalse(hits(lane, 0, 0.1, 1.9, 0, 5));
        assertFalse(hits(lane, 0, 0.1, 0, 0, 9.4));
        assertFalse(hits(lane, 0, 0.1, 0, 0, -1.4));
    }

    /** Its claws go from one side to the other, and nobody they go past is left out. */
    @Test
    void claws() {
        Blow sweep = new Blow(0.3, 0.45, 0, 4, Blow.sector(0, 0, 2, 9, 80, -80, true));
        for (int aside = -78; aside <= 78; aside += 2) {
            double right = 6 * Math.sin(Math.toRadians(aside)), ahead = 6 * Math.cos(Math.toRadians(aside));
            for (double first = 0; first < TICK; first += 0.01) {
                List<Double> when = new ArrayList<>();
                for (double now = first; now < 1; now += TICK) if (hits(sweep, now - TICK, now, right, 0, ahead)) when.add(now);
                assertFalse(when.isEmpty(), "it goes right past somebody at " + aside + " degrees");
                // Whoever is on its right is hit before whoever is on its left
                double passes = 0.3 + 0.15 * (80 - aside) / 160;
                assertEquals(passes, when.getFirst(), TICK + 0.02, "at " + aside + " degrees");
            }
        }
        assertFalse(hits(sweep, 0, 1, 0, 0, 1.5), "too close");
        assertFalse(hits(sweep, 0, 1, 0, 0, 9.5), "too far away");
        assertFalse(hits(sweep, 0, 1, 0, 0, -6), "behind it");
        assertTrue(hits(new Blow(0, 1, 0, 4, Blow.sector(0, 0, 2, 9, 80, -80, false)), 0, 0.1, 0, 0, 6), "all of it at once");
    }

    /** What it does to players hits somewhere, and only the moves that are meant to. */
    @Test
    void theModelKnowsWhereItHits() {
        List<Pose> harmless = List.of(Pose.REACH, Pose.THROW, Pose.ROAR);
        GiantMoves.read().forEach((pose, move) -> {
            boolean strikes = Melee.KINDS.stream().anyMatch(kind -> kind.pose() == pose) || pose == Pose.SLAM || pose == Pose.DROP || pose == Pose.RAKE;
            assertEquals(strikes, !move.blows().isEmpty(), pose + " hits or it does not");
            if (harmless.contains(pose)) assertTrue(move.blows().isEmpty(), pose + " has something else that hits");
            for (Blow blow : move.blows()) {
                assertTrue(blow.from() < blow.to() && blow.to() < move.length() && blow.low() < blow.high(), pose + " hits at a strange time or place");
                // A whole tick of the server has to fit in, or somebody could be left out
                assertTrue(blow.to() - blow.from() >= TICK, pose + " is over too soon");
            }
        });
        assertTrue(GiantMoves.read().get(Pose.THROW).when("throw") > GiantMoves.read().get(Pose.THROW).when("rip"));
    }
}
