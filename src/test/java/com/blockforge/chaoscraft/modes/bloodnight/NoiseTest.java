package com.blockforge.chaoscraft.modes.bloodnight;

import com.blockforge.chaoscraft.api.test.GameBlocks;
import com.blockforge.chaoscraft.modes.bloodnight.BloodConfig.Text;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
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

    /** Every sound of its body that is there from the start is one of the game. */
    @Test
    void theUsualOnesAreInTheGame() {
        GameBlocks.load();
        for (Text text : new HashSet<>(Giant.SOUNDS.values())) {
            List<Noise> noises = Noise.of(text.usual);
            assertFalse(noises.isEmpty(), text + " cannot be heard");
            for (Noise noise : noises) assertTrue(BuiltInRegistries.SOUND_EVENT.containsKey(Identifier.tryParse(noise.sound())), text + ": there is no sound called " + noise.sound());
        }
    }
}
