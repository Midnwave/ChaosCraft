package com.blockforge.chaoscraft.web;

import com.blockforge.chaoscraft.api.rig.DodgeScript;
import com.blockforge.chaoscraft.api.rig.DodgeSpec;
import com.blockforge.chaoscraft.api.rig.Frame;
import com.blockforge.chaoscraft.api.rig.Sim;
import com.blockforge.chaoscraft.api.rig.Stage;
import com.blockforge.chaoscraft.modes.chain.attacks.dodge.DodgeCatalog;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import org.junit.jupiter.api.DynamicTest;
import org.junit.jupiter.api.TestFactory;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.*;

/** The panel's 3D view: every attack records a complete film, and its stand-in gets through. */
class PreviewBuilderTest {
    /** "Another layout" counts up from 1, so these are the ones people see first. */
    private static final int LAYOUTS = 12;

    @TestFactory
    List<DynamicTest> everyAttackRecords() {
        List<DynamicTest> tests = new ArrayList<>();
        for (DodgeSpec spec : DodgeCatalog.ALL) {
            tests.add(DynamicTest.dynamicTest(spec.id(), () -> {
                for (int seed = 1; seed <= LAYOUTS; seed++) {
                    JsonObject film = PreviewBuilder.build(spec, spec.defaults(), seed, true);
                    assertEquals(0, film.getAsJsonArray("hitTicks").size(), "stand-in caught on layout " + seed);
                    int every = film.get("every").getAsInt();
                    assertEquals((film.get("ticks").getAsInt() + every - 1) / every,
                            film.getAsJsonArray("frames").size());
                    int bones = film.getAsJsonArray("bones").size();
                    assertTrue(bones > 0);
                    for (JsonElement frame : film.getAsJsonArray("frames")) {
                        assertEquals(bones, frame.getAsJsonObject().getAsJsonArray("b").size());
                    }
                    assertTrue(film.toString().length() < 1_000_000, "too much to send to a browser");
                }
                if (!spec.harmless()) {
                    JsonObject still = PreviewBuilder.build(spec, spec.defaults(), 1, false);
                    assertFalse(still.getAsJsonArray("hitTicks").isEmpty(), "standing still should show a hit");
                }
            }));
        }
        return tests;
    }

    /** A wrong model or animation name would only show in game, as a boss that never moves. */
    @TestFactory
    List<DynamicTest> bossesWearModelsThatCanDoWhatTheyAsk() {
        List<DynamicTest> tests = new ArrayList<>();
        for (DodgeSpec spec : DodgeCatalog.ALL) {
            if (spec.kind() != DodgeSpec.Kind.MODEL) continue;
            tests.add(DynamicTest.dynamicTest(spec.id(), () -> {
                for (long seed = 1; seed <= LAYOUTS; seed++) {
                    Sim sim = new Sim();
                    DodgeScript script = spec.script().get();
                    script.init(new Stage(new Random(seed), sim.actor, spec.defaults()));
                    ModelFilm model = ModelFilm.of(script.model());
                    assertNotNull(model, "no model file for " + script.model());
                    for (int t = 0; t < script.duration(); t++) {
                        Frame.Figure figure = script.frame(t).figure;
                        assertNotNull(figure, "no figure at tick " + t);
                        assertTrue(model.has(figure.animation()), "no animation called " + figure.animation());
                    }
                }
                JsonObject film = PreviewBuilder.build(spec, spec.defaults(), 1, true);
                int modelBones = ModelFilm.of(spec.script().get().model()).bones().size();
                assertTrue(modelBones > 20);
                int first = film.getAsJsonArray("bones").size() - modelBones;
                assertTrue(film.getAsJsonArray("frames").asList().stream().anyMatch(frame ->
                        frame.getAsJsonObject().getAsJsonArray("b").get(first).isJsonArray()), "the boss never appears");
            }));
        }
        return tests;
    }
}
