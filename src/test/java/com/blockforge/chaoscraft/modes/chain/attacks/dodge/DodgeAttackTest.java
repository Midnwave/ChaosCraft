package com.blockforge.chaoscraft.modes.chain.attacks.dodge;

import com.blockforge.chaoscraft.api.difficulty.Knob;
import com.blockforge.chaoscraft.api.difficulty.Preset;
import com.blockforge.chaoscraft.api.difficulty.Profile;
import com.blockforge.chaoscraft.api.rig.*;
import org.junit.jupiter.api.DynamicTest;
import org.junit.jupiter.api.TestFactory;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.*;

/**
 * The promise every attack makes: stand still and it gets you; do the right thing, after a moment
 * to notice it, and it does not. Each is checked with many random layouts.
 */
class DodgeAttackTest {
    private static final int SEEDS = 40;
    /** Ticks before the stand-in player reacts (0.4 seconds). */
    private static final int REACTION = 8;

    private static DodgeScript start(DodgeSpec spec, Sim sim, long seed) {
        DodgeScript script = spec.script().get();
        script.init(new Stage(new Random(seed), sim.actor, spec.defaults()));
        return script;
    }

    @TestFactory
    List<DynamicTest> standingStillGetsHit() {
        List<DynamicTest> tests = new ArrayList<>();
        for (DodgeSpec spec : DodgeCatalog.ALL) {
            if (spec.harmless()) continue;
            tests.add(DynamicTest.dynamicTest(spec.id(), () -> {
                List<Long> missed = new ArrayList<>();
                for (long seed = 0; seed < SEEDS; seed++) {
                    Sim sim = new Sim();
                    if (Sim.run(start(spec, sim, seed), sim, false, 0).hits() == 0) missed.add(seed);
                }
                assertTrue(missed.isEmpty(), "never touched a player standing still, seeds " + missed);
            }));
        }
        return tests;
    }

    @TestFactory
    List<DynamicTest> theDodgeWorks() {
        List<DynamicTest> tests = new ArrayList<>();
        for (DodgeSpec spec : DodgeCatalog.ALL) {
            if (spec.harmless()) continue;
            tests.add(DynamicTest.dynamicTest(spec.id(), () -> {
                List<String> caught = new ArrayList<>();
                for (long seed = 0; seed < SEEDS; seed++) {
                    Sim sim = new Sim();
                    Sim.Result result = Sim.run(start(spec, sim, seed), sim, true, REACTION);
                    if (result.hits() > 0) caught.add("seed " + seed + " at tick " + result.firstHitTick());
                }
                assertTrue(caught.isEmpty(), caught.size() + " of " + SEEDS + " layouts caught the dodger: "
                        + caught.subList(0, Math.min(6, caught.size())));
            }));
        }
        return tests;
    }

    /** Nobody stands exactly where the attack was aimed, so the dodge must work from nearby spots too. */
    @TestFactory
    List<DynamicTest> theDodgeWorksFromNearbySpots() {
        float[][] spots = {{2, 0}, {-2, 0}, {0, 2}, {0, -2}, {3, 3}, {-3, -3}, {4, -1}, {-4, 1}};
        List<DynamicTest> tests = new ArrayList<>();
        for (DodgeSpec spec : DodgeCatalog.ALL) {
            if (spec.harmless()) continue;
            tests.add(DynamicTest.dynamicTest(spec.id(), () -> {
                List<String> caught = new ArrayList<>();
                for (float[] spot : spots) {
                    for (long seed = 0; seed < SEEDS; seed++) {
                        Sim sim = new Sim();
                        DodgeScript script = start(spec, sim, seed);
                        // Step away after the attack has picked its layout
                        sim.actor.pos.set(spot[0], 0, spot[1]);
                        Sim.Result result = Sim.run(script, sim, true, REACTION);
                        if (result.hits() > 0) {
                            caught.add("from " + spot[0] + "," + spot[1] + " seed " + seed + " at tick "
                                    + result.firstHitTick());
                        }
                    }
                }
                assertTrue(caught.isEmpty(), "caught the dodger " + caught.size() + " times: "
                        + caught.subList(0, Math.min(6, caught.size())));
            }));
        }
        return tests;
    }

    /** Presets change warning, speed and size. Each attack must stay beatable under all but the last. */
    @TestFactory
    List<DynamicTest> theDodgeStillWorksUnderPresets() {
        List<DynamicTest> tests = new ArrayList<>();
        for (Preset preset : Preset.builtIns()) {
            Profile knobs = preset.profile();
            boolean sameShape = knobs.get(Knob.WARNING) == 1 && knobs.get(Knob.SPEED) == 1 && knobs.get(Knob.SIZE) == 1;
            if (sameShape || knobs.on(Knob.HARMLESS) || preset.id().equals("impossible")) continue;
            tests.add(DynamicTest.dynamicTest(preset.id(), () -> {
                List<String> caught = new ArrayList<>();
                for (DodgeSpec spec : DodgeCatalog.ALL) {
                    if (spec.harmless()) continue;
                    Map<String, Double> options = new HashMap<>(spec.defaults());
                    options.computeIfPresent("warning-ticks", (k, v) -> v * knobs.get(Knob.WARNING));
                    options.computeIfPresent("speed", (k, v) -> v * knobs.get(Knob.SPEED));
                    options.computeIfPresent("size", (k, v) -> v * knobs.get(Knob.SIZE));
                    int failed = 0;
                    for (long seed = 0; seed < SEEDS; seed++) {
                        Sim sim = new Sim();
                        DodgeScript script = spec.script().get();
                        script.init(new Stage(new Random(seed), sim.actor, options));
                        if (Sim.run(script, sim, true, REACTION).hits() > 0) failed++;
                    }
                    if (failed > 0) caught.add(spec.id() + " in " + failed + " of " + SEEDS);
                }
                assertTrue(caught.isEmpty(), "caught the dodger: " + caught);
            }));
        }
        return tests;
    }

    /** Sprinting off in one direction, without reading anything, must not be a way out. */
    @TestFactory
    List<DynamicTest> runningAwayDoesNotWork() {
        List<DynamicTest> tests = new ArrayList<>();
        for (DodgeSpec spec : DodgeCatalog.ALL) {
            if (spec.harmless()) continue;
            tests.add(DynamicTest.dynamicTest(spec.id(), () -> {
                List<String> escapes = new ArrayList<>();
                for (int direction = 0; direction < 8; direction++) {
                    double angle = Math.PI * 2 * direction / 8;
                    int caught = 0;
                    for (long seed = 0; seed < SEEDS; seed++) {
                        Sim sim = new Sim();
                        if (runsOff(start(spec, sim, seed), sim, angle)) caught++;
                    }
                    if (caught < SEEDS * 3 / 4) escapes.add("direction " + direction + " caught only " + caught);
                }
                assertTrue(escapes.isEmpty(), "can be beaten by running: " + escapes);
            }));
        }
        return tests;
    }

    private static boolean runsOff(DodgeScript script, Sim sim, double angle) {
        Play play = new Play(script, script.immunityTicks());
        for (int t = 0; t < script.duration(); t++) {
            sim.apply(t < REACTION ? Coach.NONE : Coach.run((float) (Math.sin(angle) * 60),
                    (float) (Math.cos(angle) * 60), ""));
            if (!play.step(t, List.of(sim.actor)).touched().isEmpty()) return true;
            sim.hold(script.fence(t));
        }
        return false;
    }

    @TestFactory
    List<DynamicTest> helpersRunCleanly() {
        List<DynamicTest> tests = new ArrayList<>();
        for (DodgeSpec spec : DodgeCatalog.ALL) {
            tests.add(DynamicTest.dynamicTest(spec.id(), () -> {
                Sim sim = new Sim();
                DodgeScript script = start(spec, sim, 1);
                Sim.run(script, sim, true, 0);
                int parts = script.bones().stream().mapToInt(b -> b.parts.size()).sum();
                assertTrue(parts > 0 && parts <= 700, "block count " + parts);
                assertTrue(script.duration() > 40 && script.duration() < 2500, "duration " + script.duration());
            }));
        }
        return tests;
    }

    @TestFactory
    List<DynamicTest> twoPlayersOnTheChain() {
        return List.of(DynamicTest.dynamicTest("both partners can dodge", () -> {
            DodgeSpec spec = DodgeCatalog.ALL.stream().filter(s -> s.id().equals("chain_gang")).findFirst().orElseThrow();
            for (long seed = 0; seed < SEEDS; seed++) {
                Sim first = new Sim();
                Sim second = new Sim();
                second.actor.pos.set(6, 0, 0);
                Actor partner = new Actor(new java.util.UUID(0, 2));
                partner.pos.set(second.actor.pos);

                DodgeScript script = spec.script().get();
                Stage stage = new Stage(new Random(seed), first.actor, spec.defaults());
                stage.actors.add(second.actor);
                script.init(stage);

                Play play = new Play(script, script.immunityTicks());
                for (int t = 0; t < script.duration(); t++) {
                    first.apply(t >= REACTION ? script.coach(t, first.actor) : Coach.NONE);
                    second.apply(t >= REACTION ? script.coach(t, second.actor) : Coach.NONE);
                    assertTrue(play.step(t, List.of(first.actor, second.actor)).touched().isEmpty(),
                            "seed " + seed + " tick " + t);
                }
            }
        }));
    }
}
