package com.blockforge.chaoscraft.api.rig;

import org.joml.Vector3f;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

/** How attacks keep up with players who walk out of them. */
class KeepUpTest {
    private static final List<Fence> YARDS = List.of(Fence.circle(1, -2, 8), Fence.box(-1, 3, 4, 11),
            Fence.ring(0, 0, 4, 9), Fence.circle(0, 0, 1.2f));

    private static Stream<DodgeSpec> chasingModes() {
        return Catalogs.all().entrySet().stream().filter(mode -> !mode.getKey().equals("bluemoon"))
                .flatMap(mode -> mode.getValue().stream());
    }

    @Test
    void comesUpAheadOfWhoeverWalkedOut() {
        for (Fence yard : YARDS) {
            for (int i = 0; i < 16; i++) {
                float ux = (float) Math.sin(Math.PI * i / 8);
                float uz = (float) Math.cos(Math.PI * i / 8);
                Vector3f spot = yard.entry(ux * 0.3f, uz * 0.3f, CutOff.MARGIN);
                assertTrue(yard.contains(spot.x, spot.z, 0.001f), yard + " puts them outside at " + spot);
                float ahead = (yard.x() - spot.x) * ux + (yard.z() - spot.z) * uz;
                assertTrue(ahead > 0.5f, yard + " is not ahead of someone going " + ux + "," + uz);
            }
        }
    }

    @Test
    void headsWhereTheyAreGoingOrStraightOnWhenTheyStop() {
        Fence yard = Fence.circle(0, 0, 8);
        // Out through +z, then running along +x: it comes up on the +x side
        Vector3f turned = CutOff.landing(yard, new Vector3f(0, 0, 10), new Vector3f(2, 0, 10));
        assertEquals(-7, turned.x, 0.01);
        assertEquals(0, turned.z, 0.01);
        Vector3f stopped = CutOff.landing(yard, new Vector3f(0, 0, 10), new Vector3f(0, 0, 10));
        assertEquals(-7, stopped.z, 0.01);
    }

    @Test
    void standingJustOutsideIsNoWayOutEither() {
        Fence yard = Fence.circle(0, 0, 8);
        assertFalse(CutOff.due(yard, new Vector3f(0, 0, 9), 1));
        assertTrue(CutOff.due(yard, new Vector3f(0, 0, 9), CutOff.LINGER));
        assertTrue(CutOff.due(yard, new Vector3f(0, 0, 9.6f), 1));
    }

    @Test
    void creaturesKeepUpWithASprint() {
        List<DodgeSpec> creatures = chasingModes().filter(s -> s.kind() == DodgeSpec.Kind.MODEL && !s.harmless()).toList();
        assertTrue(creatures.size() > 90, "only " + creatures.size());
        for (DodgeSpec spec : creatures) {
            assertEquals(DodgeSpec.COMES_ALONG, spec.defaults().get("keep-up"), spec.id());
            double perTick = spec.defaults().get("keep-up-speed") / 20;
            assertTrue(perTick > Sim.SPRINT, spec.id());
        }
    }

    @Test
    void someSlideAndSomeCutOff() {
        long slide = chasingModes().filter(s -> s.kind() != DodgeSpec.Kind.MODEL
                && s.defaults().getOrDefault("keep-up", 0.0) == DodgeSpec.COMES_ALONG).count();
        long cut = chasingModes().filter(s -> s.defaults().getOrDefault("keep-up", 0.0) == DodgeSpec.CUTS_OFF).count();
        assertTrue(slide > 300, "slide " + slide);
        assertTrue(cut > 300, "cut off " + cut);
    }

    @Test
    void nothingInBlueMoonComesAfterYou() {
        for (DodgeSpec spec : Catalogs.all().get("bluemoon")) {
            assertEquals(0, spec.defaults().getOrDefault("keep-up", 0.0), spec.id());
            assertEquals(0, spec.defaults().getOrDefault(Aura.CHASE, 0.0), spec.id());
        }
    }

    /** Where an attack aims at a player after a while of running along a path. */
    private static Vector3f aimedAt(double ahead, java.util.function.IntFunction<Vector3f> path) {
        Actor runner = new Sim(1).actor;
        Stage stage = new Stage(new java.util.Random(1), runner, java.util.Map.of("aim-ahead", ahead));
        for (int t = 0; t <= 100; t++) {
            runner.pos.set(path.apply(t));
            stage.aim(null);
        }
        return stage.target.pos;
    }

    @Test
    void aimsWhereARunnerIsGoingToBe() {
        java.util.function.IntFunction<Vector3f> straight = t -> new Vector3f(t * Sim.SPRINT, 0, 0);
        assertEquals(0, aimedAt(20, straight).distance(straight.apply(120)), 0.2);
        assertEquals(0, aimedAt(0, straight).distance(straight.apply(100)), 1e-4, "not unless it is asked to");

        // Round and round: along the bend, not off on a tangent
        java.util.function.IntFunction<Vector3f> round = t -> new Vector3f(
                (float) Math.sin(t * Sim.SPRINT / 6) * 6, 0, (float) Math.cos(t * Sim.SPRINT / 6) * 6);
        assertEquals(0, aimedAt(20, round).distance(round.apply(120)), 0.8);
    }

    @Test
    void standingStillIsAimedAtAsItIs() {
        Vector3f here = new Vector3f(2, 0, 3);
        assertEquals(0, aimedAt(30, t -> here).distance(here), 1e-4);
    }
}