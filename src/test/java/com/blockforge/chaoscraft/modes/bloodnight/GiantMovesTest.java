package com.blockforge.chaoscraft.modes.bloodnight;

import com.blockforge.chaoscraft.modes.bloodnight.GiantMoves.Cue;
import com.blockforge.chaoscraft.modes.bloodnight.GiantMoves.Move;
import com.blockforge.chaoscraft.modes.bloodnight.GiantMoves.Pose;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The giant's animations, and what the plugin knows about them. */
class GiantMovesTest {
    private static final Set<Pose> ONCE = Set.of(Pose.SPAWN, Pose.EMERGE, Pose.ROAR, Pose.TAP, Pose.REACH, Pose.DEATH,
            Pose.SWIPE, Pose.STOMP, Pose.SWAT, Pose.SNATCH, Pose.SNAP, Pose.SLAM, Pose.LUNGE, Pose.THROW, Pose.DROP, Pose.RAKE);
    /** Something in them that is only seen. */
    private static final Set<String> UNHEARD = Set.of("eyes", "carry", "throw");

    @Test
    void everyPoseIsAnAnimation() {
        Map<Pose, Move> moves = GiantMoves.read();
        for (Pose pose : Pose.values()) assertEquals(!ONCE.contains(pose), moves.get(pose).loops(), pose + " goes on and on or it does not");
        // What it screams at the end of the silence has to be in it
        assertTrue(moves.get(Pose.ROAR).when("scream") > 0.5);
        assertTrue(moves.get(Pose.SPAWN).when("scream") > 0.5);
        // It feels for somebody when its claws are in the hole, and is heard below when it knocks
        assertTrue(moves.get(Pose.REACH).when("swipe") > 0.5);
        assertTrue(moves.get(Pose.TAP).when("tap") > 0.5);
    }

    @Test
    void whatIsInThemCanBeHeard() {
        GiantMoves.readAll().forEach((name, move) -> {
            for (Cue cue : move.cues()) {
                assertTrue(Giant.SOUNDS.containsKey(cue.name()) || Giant.SCREAMS.contains(cue.name()) || UNHEARD.contains(cue.name()), name + ": nobody knows what " + cue.name() + " is");
                assertTrue(cue.at() >= 0 && cue.at() < move.length(), name + ": " + cue.name() + " comes after its end");
            }
        });
    }

    /** ModelEngine only knows what is in the model, and that has to be as long as the plugin thinks. */
    @Test
    void theModelHasAllOfThem() throws IOException {
        Map<String, Double> lengths = new HashMap<>();
        try (Reader in = new InputStreamReader(getClass().getResourceAsStream("/models/bloodnight/" + GiantMoves.MODEL + ".bbmodel"), StandardCharsets.UTF_8)) {
            for (JsonElement each : JsonParser.parseReader(in).getAsJsonObject().getAsJsonArray("animations")) {
                JsonObject animation = each.getAsJsonObject();
                lengths.put(animation.get("name").getAsString(), animation.get("length").getAsDouble());
            }
        }
        GiantMoves.readAll().forEach((name, move) -> {
            assertNotNull(lengths.get(name), "the model has no " + name);
            assertEquals(lengths.get(name), move.length(), 1e-6, name);
        });
        assertEquals(GiantMoves.readAll().keySet(), lengths.keySet());
    }

    /** Its feet must not slide, so its legs have to keep up with how fast it usually is, as big as it usually is. */
    @Test
    void itsLegsKeepUp() {
        Map<Pose, Move> moves = GiantMoves.read();
        Map<Pose, BloodSetting> speeds = Map.of(Pose.WALK, BloodSetting.WALKS, Pose.RUN, BloodSetting.RUNS, Pose.HUNT, BloodSetting.PROWLS, Pose.FLAT, BloodSetting.CRAWLS,
                Pose.CLIMB, BloodSetting.CLIMBS);
        double size = BloodSetting.GIANT_SIZE.field().fallback();
        speeds.forEach((pose, setting) -> {
            double tempo = setting.field().fallback() / size / moves.get(pose).speed(), fastest = Giant.fastest(moves.get(pose));
            assertTrue(tempo >= 0.95 && tempo <= fastest + 0.01, pose + " would have to be " + tempo + " times as fast as it was made, and it can only be " + fastest);
        });
        assertEquals(0, moves.get(Pose.IDLE).speed());
    }

    @Test
    void everythingIsHeardOnceEachTime() {
        for (Move move : GiantMoves.readAll().values()) {
            for (double tempo : new double[] {0.25, 0.7, 1, 1.8}) {
                List<String> heard = new ArrayList<>();
                double at = 0;
                int rounds = move.loops() ? 0 : 1;
                // As the giant does it
                while (move.loops() ? rounds < 5 : at < move.length()) {
                    double before = at;
                    at += tempo / 20;
                    for (Cue cue : move.between(before, at)) heard.add(cue.name());
                    if (move.loops() && at >= move.length()) {
                        at -= move.length();
                        rounds++;
                    }
                }
                int extra = heard.size() - rounds * move.cues().size();
                // The first ones of the next round may be there already
                assertTrue(extra >= 0 && extra <= (move.loops() ? move.cues().size() : 0), move.name() + " at " + tempo + ": " + heard.size() + " times in " + rounds + " rounds");
            }
        }
    }

    @Test
    void aLoopGoesOnAtItsStart() {
        List<Cue> cues = List.of(new Cue(0.02, "first", 0, 0, 0), new Cue(0.98, "last", 0, 0, 0));
        assertEquals(List.of("first", "last"), new Move("on", 1, true, 0, cues).between(0.95, 1.05).stream().map(Cue::name).toList());
        assertEquals(List.of("last"), new Move("once", 1, false, 0, cues).between(0.95, 1.05).stream().map(Cue::name).toList());
        assertEquals(0.98, new Move("on", 1, true, 0, cues).when("last"));
        assertEquals(0, new Move("on", 1, true, 0, cues).when("nothing"));
    }
}
