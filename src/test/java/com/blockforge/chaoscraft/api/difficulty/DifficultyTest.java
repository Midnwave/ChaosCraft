package com.blockforge.chaoscraft.api.difficulty;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.*;

class DifficultyTest {
    private static final Logger LOG = Logger.getLogger("test");

    @AfterEach
    void forget() {
        Difficulty.clear();
    }

    @Test
    void thereAreTwentyFourDifferentPresets() {
        List<Preset> presets = Preset.builtIns();
        assertEquals(24, presets.size());
        Set<String> ids = new HashSet<>();
        Set<Profile> profiles = new HashSet<>();
        for (Preset preset : presets) {
            assertTrue(ids.add(preset.id()), preset.id());
            assertTrue(profiles.add(preset.profile()), preset.id() + " matches another preset");
            assertFalse(preset.description().isBlank(), preset.id());
        }
    }

    @Test
    void normalChangesNothing() {
        assertTrue(preset("normal").profile().isNeutral());
        assertEquals(1, Difficulty.damage("bluemoon"));
        assertEquals(50, Difficulty.interval("bluemoon", 50));
        assertEquals(5, Difficulty.atOnce("bluemoon", 5));
    }

    @Test
    void harmlessPresetsTakeNoHealth() {
        Difficulty.put("chain", preset("practice").profile());
        assertEquals(0, Difficulty.damage("chain"));
        assertEquals(0, Difficulty.flatDamage("chain"));
        assertEquals(1, Difficulty.damage("doom"), "other modes are left alone");
    }

    @Test
    void paceAndCrowdScaleTheModesOwnNumbers() {
        Difficulty.put("seer", new Profile().set(Knob.PACE, 2).set(Knob.AT_ONCE, 0.25));
        assertEquals(30, Difficulty.interval("seer", 60));
        assertEquals(1, Difficulty.atOnce("seer", 3), "never below one");
    }

    @Test
    void knobsStayInsideTheirLimits() {
        Profile profile = new Profile().set(Knob.DAMAGE, 99).set(Knob.SIZE, 0).set(Knob.MAX_TIER, 1.7)
                .set(Knob.SPEED, Double.NaN);
        assertEquals(99, profile.get(Knob.DAMAGE), "damage has no limit");
        assertEquals(0.6, profile.get(Knob.SIZE));
        assertEquals(2, profile.get(Knob.MAX_TIER));
        assertEquals(1, profile.get(Knob.SPEED));
    }

    @Test
    void aTypeWithNoShareIsNeverPicked() {
        Difficulty.put("chain", new Profile().set(Knob.MIX_ENVIRONMENT, 0));
        Random random = new Random(5);
        for (int i = 0; i < 500; i++) {
            assertNotEquals(1, Difficulty.pickType("chain", 1, 1, 1, random));
        }
        assertEquals(-1, Difficulty.pickType("chain", 0, 1, 0, random));
    }

    @Test
    void choicesAndOwnPresetsSurviveARestart(@TempDir Path folder) {
        DifficultyService service = new DifficultyService(folder.toFile(), LOG);
        assertTrue(service.apply("chain", "hard"));
        service.set("chain", Knob.DAMAGE, 0.5);
        assertEquals(DifficultyService.CUSTOM, service.active("chain"));
        String id = service.saveAs("chain", "My Round!", "gentle but quick");
        assertEquals("my_round", id);
        assertNull(service.saveAs("chain", "Hard", "no"), "ready-made names are taken");
        Profile saved = new Profile(Difficulty.of("chain"));

        Difficulty.clear();
        DifficultyService again = new DifficultyService(folder.toFile(), LOG);
        assertEquals("my_round", again.active("chain"));
        assertEquals(saved, Difficulty.of("chain"));
        assertEquals(saved, again.preset("my_round").profile());
        assertTrue(again.delete("my_round"));
        assertFalse(again.delete("hard"));
    }

    @Test
    void aFileWithATypoIsKeptAside(@TempDir Path folder) throws IOException {
        Files.writeString(folder.resolve("difficulty.yml"), "modes: [not: closed\n");
        DifficultyService service = new DifficultyService(folder.toFile(), LOG);
        assertEquals(DifficultyService.NORMAL, service.active("chain"));
        service.apply("chain", "easy");
        assertTrue(Files.exists(folder.resolve("difficulty.yml.broken")));
    }

    private static Preset preset(String id) {
        return Preset.builtIns().stream().filter(p -> p.id().equals(id)).findFirst().orElseThrow();
    }
}
