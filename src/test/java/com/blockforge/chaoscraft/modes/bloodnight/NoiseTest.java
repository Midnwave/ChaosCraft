package com.blockforge.chaoscraft.modes.bloodnight;

import com.blockforge.chaoscraft.api.test.GameBlocks;
import com.blockforge.chaoscraft.modes.bloodnight.BloodConfig.Text;
import com.blockforge.chaoscraft.packs.OggSound;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStream;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Sounds as staff write them down. */
class NoiseTest {

    @Test
    void isReadFromAFewWords() {
        assertEquals(List.of(new Noise("minecraft:entity.warden.step", 4, 0.5f), new Noise("minecraft:block.stone.hit", 2, 1)),
                Noise.of("minecraft:entity.warden.step 64 0.5, minecraft:block.stone.hit"));
        assertEquals(List.of(new Noise("one", 1, 1)), Noise.of("  one   16 , ,"));
        assertTrue(Noise.of("").isEmpty());
        assertTrue(Noise.of(" , ").isEmpty());
    }

    @Test
    void makesTheBestOfWhatMakesNoSense() {
        assertEquals(List.of(new Noise("one", 2, 1)), Noise.of("one loud low"));
        assertEquals(List.of(new Noise("one", 32, 2)), Noise.of("one 100000 9"));
        assertEquals(List.of(new Noise("one", 1 / 16f, 0.5f)), Noise.of("one -5 0"));
    }

    /** Every sound that is there from the start is one of the game, or in our pack. */
    @Test
    void theUsualOnesAreThere() {
        GameBlocks.load();
        Set<String> files = new HashSet<>(BloodPack.OURS);
        files.addAll(List.of(BloodPack.STEALTH_SONG, BloodPack.CHASE_SONG, BloodPack.WARNING, BloodPack.BIG_SCREAM, BloodPack.NATURAL_SCREAM, BloodPack.TELEPORT, BloodPack.LAUGH));
        for (Text text : Text.values()) {
            if (!text.path.startsWith("sounds.")) continue;
            for (Noise noise : Noise.of(text.usual)) {
                String file = BloodPack.file(noise.sound());
                assertTrue(file == null ? BuiltInRegistries.SOUND_EVENT.containsKey(Identifier.tryParse(noise.sound())) : files.contains(file), text + ": there is no sound called " + noise.sound());
            }
        }
        for (Text text : Giant.SOUNDS.values()) assertFalse(Noise.of(text.usual).isEmpty(), text + " cannot be heard");
    }

    /** The game can only play a sound from somewhere when it has one channel. */
    @Test
    void oursComeWithThePlugin() throws IOException {
        for (String name : BloodPack.OURS) {
            assertEquals(1, ours(name).channels(), name + " is not mono");
        }
    }

    /** What it comes from is only there for so long, and the sound is gone with it. */
    @Test
    void theBreathIsOverInTime() throws IOException {
        assertTrue(ours(BloodPack.BREATH).seconds() * 20 <= Scares.BREATH);
    }

    private static OggSound ours(String name) throws IOException {
        try (InputStream in = NoiseTest.class.getResourceAsStream("/bloodnight/sounds/" + name + ".ogg")) {
            assertNotNull(in, "there is no file for " + name);
            return OggSound.of(in.readAllBytes());
        }
    }
}
