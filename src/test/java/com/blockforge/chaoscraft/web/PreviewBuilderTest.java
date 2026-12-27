package com.blockforge.chaoscraft.web;

import com.blockforge.chaoscraft.api.rig.Catalogs;
import com.blockforge.chaoscraft.api.rig.DodgeScript;
import com.blockforge.chaoscraft.api.rig.DodgeSpec;
import com.blockforge.chaoscraft.api.rig.Frame;
import com.blockforge.chaoscraft.api.rig.Sim;
import com.blockforge.chaoscraft.api.rig.Stage;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import org.junit.jupiter.api.DynamicTest;
import org.junit.jupiter.api.TestFactory;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Random;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.*;

/** The panel's 3D view: every attack records a complete film, and its stand-in gets through. */
class PreviewBuilderTest {
    /** "Another layout" counts up from 1, so these are the ones people see first. */
    private static final int LAYOUTS = 4;

    @TestFactory
    List<DynamicTest> everyAttackRecords() {
        return Catalogs.all().entrySet().stream().map(mode -> DynamicTest.dynamicTest(mode.getKey(), () -> {
            List<String> problems = mode.getValue().parallelStream().map(PreviewBuilderTest::record)
                    .filter(Objects::nonNull).toList();
            assertTrue(problems.isEmpty(), () -> String.join("\n", problems));
        })).toList();
    }

    /** What is wrong with one attack's film, or null. */
    private static String record(DodgeSpec spec) {
        for (int seed = 1; seed <= LAYOUTS; seed++) {
            JsonObject film = PreviewBuilder.build(spec, spec.defaults(), seed, true);
            if (!film.getAsJsonArray("hitTicks").isEmpty()) return spec.id() + ": stand-in caught on layout " + seed;
            int every = film.get("every").getAsInt();
            int frames = film.getAsJsonArray("frames").size();
            if (frames != (film.get("ticks").getAsInt() + every - 1) / every) return spec.id() + ": frames missing";
            int bones = film.getAsJsonArray("bones").size();
            for (JsonElement frame : film.getAsJsonArray("frames")) {
                if (frame.getAsJsonObject().getAsJsonArray("b").size() != bones) return spec.id() + ": bones differ";
            }
            String odd = uncoloured(film);
            if (odd != null) return spec.id() + ": the panel has no colour for " + odd;
            int size = film.toString().length();
            if (size >= 1_500_000) return spec.id() + ": too much to send to a browser (" + size / 1000 + " KB)";
        }
        if (!spec.harmless()
                && PreviewBuilder.build(spec, spec.defaults(), 1, false).getAsJsonArray("hitTicks").isEmpty()) {
            return spec.id() + ": ignoring it should show a hit";
        }
        return null;
    }

    private static final Set<String> COLOURED = colouredBlocks();

    private static Set<String> colouredBlocks() {
        try (InputStream in = PreviewBuilderTest.class.getResourceAsStream("/web/preview.js")) {
            String js = new String(Objects.requireNonNull(in).readAllBytes(), StandardCharsets.UTF_8);
            int from = js.indexOf("const COLOURS = {");
            Matcher entry = Pattern.compile("([a-z0-9_]+): 0x").matcher(js.substring(from, js.indexOf("};", from)));
            Set<String> names = new HashSet<>();
            while (entry.find()) names.add(entry.group(1));
            return names;
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /** A block in this film that the panel would show in a made-up colour, or null. */
    private static String uncoloured(JsonObject film) {
        List<String> used = new ArrayList<>();
        for (JsonElement bone : film.getAsJsonArray("bones")) {
            for (JsonElement part : bone.getAsJsonArray()) used.add(part.getAsJsonObject().get("b").getAsString());
        }
        for (JsonElement frame : film.getAsJsonArray("frames")) {
            JsonElement floor = frame.getAsJsonObject().get("g");
            if (floor == null) continue;
            for (JsonElement one : floor.getAsJsonArray()) used.add(one.getAsJsonArray().get(2).getAsString());
        }
        // Model cubes carry their own colour; a block's state is not part of its name
        return used.stream().filter(id -> !id.startsWith("#") && !id.startsWith("*"))
                .map(id -> id.split("\\[")[0]).filter(name -> !COLOURED.contains(name))
                .findFirst().orElse(null);
    }

    /** A wrong animation name would only show in game, as a boss that never moves. */
    @TestFactory
    List<DynamicTest> bossesWearModelsThatCanDoWhatTheyAsk() {
        return Catalogs.all().values().stream().flatMap(List::stream)
                .filter(spec -> spec.kind() == DodgeSpec.Kind.MODEL)
                .map(spec -> DynamicTest.dynamicTest(spec.id(), () -> {
                    ModelFilm model = ModelFilm.of(spec.script().get().model());
                    if (model == null) return; // not one of the plugin's own models
                    Sim sim = new Sim();
                    DodgeScript script = spec.script().get();
                    script.init(new Stage(new Random(1), sim.actor, spec.defaults()));
                    for (int t = 0; t < script.duration(); t++) {
                        Frame.Figure figure = script.frame(t).figure;
                        if (figure != null) {
                            assertTrue(model.has(figure.animation()), "no animation called " + figure.animation());
                        }
                    }
                })).toList();
    }
}