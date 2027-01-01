package com.blockforge.chaoscraft.api.mode;

import com.blockforge.chaoscraft.api.mode.ModeFog.Fog;
import com.blockforge.chaoscraft.api.mode.ModeFog.Movement;
import com.google.gson.JsonArray;
import com.google.gson.JsonParser;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/** How a mode's fog moves, and the look every mode starts out with. */
class ModeFogTest {
    private static final String[] MODES = {"bluemoon", "doom", "corruption", "freezingice", "devilsdream",
            "fluffy", "chain", "seer", "tutorial", "daybreak", "bloodnight", "oblivion"};
    /** Modes that are darker than usual under the open sky. */
    private static final Map<String, Integer> DARKER = Map.of("bloodnight", 1, "oblivion", 5);

    @Test
    void steadyFogStaysPut() {
        Fog fog = new Fog(Movement.STEADY, 96, 48, false);
        for (int age = 0; age < 2000; age += 130) assertEquals(96, fog.distance(age / 2000.0, age));
    }

    @Test
    void closingFogComesCloserAllThroughTheRound() {
        Fog fog = new Fog(Movement.CLOSING, 128, 48, false);
        assertEquals(128, fog.distance(0, 0));
        assertEquals(88, fog.distance(0.5, 999), 0.001);
        assertEquals(48, fog.distance(1, 5000), 0.001);
        assertEquals(48, fog.distance(1.2, 5000), 0.001, "never nearer than set");
    }

    @Test
    void breathingFogReachesBothEnds() {
        Fog fog = new Fog(Movement.BREATHING, 80, 36, false);
        double least = 1000;
        double most = 0;
        for (int age = 0; age <= 640; age += 10) {
            double now = fog.distance(0, age);
            least = Math.min(least, now);
            most = Math.max(most, now);
        }
        assertEquals(36, least, 0.001);
        assertEquals(80, most, 0.001);
    }

    @Test
    void theDatapackPutsFogWhereTheClockSays() throws IOException {
        String file = Files.readString(Path.of("datapacks/chaoscraft_biomes/data/chaoscraft/timeline/fog.json"));
        JsonArray frames = JsonParser.parseString(file).getAsJsonObject().getAsJsonObject("tracks")
                .getAsJsonObject("minecraft:visual/fog_end_distance").getAsJsonArray("keyframes");
        for (int blocks : new int[]{ModeConfig.NEAREST_FOG, ModeConfig.FURTHEST_FOG}) {
            double clock = ModeFog.clock(1.0 / blocks);
            assertTrue(frames.asList().stream().map(f -> f.getAsJsonObject())
                    .anyMatch(f -> Math.abs(f.get("ticks").getAsDouble() - clock) < 0.001
                            && f.get("value").getAsDouble() == blocks), blocks + " blocks is at " + clock);
        }
        assertEquals(ModeFog.clock(1.0 / ModeConfig.FURTHEST_FOG), ModeFog.clock(0), "no thickness is the furthest");
        assertEquals(ModeFog.clock(1.0 / ModeConfig.NEAREST_FOG), ModeFog.clock(1), "never nearer than allowed");
    }

    @Test
    void anUnknownMovementStandsStill() {
        assertEquals(Movement.STEADY, Movement.of(null));
        assertEquals(Movement.STEADY, Movement.of("sideways"));
        assertEquals(Movement.BREATHING, Movement.of("Breathing"));
    }

    @Test
    void everyModeStartsWithALookThatWorks() {
        for (String mode : MODES) {
            YamlConfiguration file = new YamlConfiguration();
            ModeConfig.addLook(mode, file);
            assertTrue(ModeConfig.FOG_MOVEMENTS.contains(file.getString("fog.movement")), mode);
            for (String path : new String[]{"fog.distance", "fog.closest"}) {
                int blocks = file.getInt(path);
                assertTrue(blocks >= ModeConfig.NEAREST_FOG && blocks <= ModeConfig.FURTHEST_FOG, mode + " " + path);
            }
            assertTrue(file.getInt("fog.closest") < file.getInt("fog.distance"), mode);
            for (ModeTint tint : new ModeTint[]{ModeTint.FOG, ModeTint.SUNSET}) {
                assertTrue(ModeTint.isColor(file.getString(tint.colorPath())), mode + " " + tint);
            }
            int stars = file.getInt("stars.brightness");
            assertTrue(stars >= 0 && stars <= 100, mode);
            ModeConfig.addSkyLight(mode, file);
            assertEquals(DARKER.containsKey(mode), file.getBoolean("sky-light.enabled"), mode);
            assertEquals(DARKER.getOrDefault(mode, 8), file.getInt("sky-light.level"), mode);
        }
        YamlConfiguration tutorial = new YamlConfiguration();
        ModeConfig.addLook("tutorial", tutorial);
        assertNull(ModeConfig.fog(tutorial), "the tutorial keeps its usual look");
        YamlConfiguration ice = new YamlConfiguration();
        ModeConfig.addLook("freezingice", ice);
        assertEquals(new Fog(Movement.STEADY, 56, 32, true), ModeConfig.fog(ice));
    }
}