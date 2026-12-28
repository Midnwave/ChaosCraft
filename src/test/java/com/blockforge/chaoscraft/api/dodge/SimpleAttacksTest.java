package com.blockforge.chaoscraft.api.dodge;

import com.blockforge.chaoscraft.api.rig.Aura;
import com.blockforge.chaoscraft.api.rig.DodgeSpec;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/** Old multipliers end up in the attacks' own numbers. */
class SimpleAttacksTest {

    private static final List<DodgeSpec> SPECS = Aura.table(
            new Aura.Theme("block.bell.use", "block.anvil.land", "SMOKE", 0xFF0000, 30, 30, 6), """
                    Big Bell | BELL | DROP | stone iron_block gold_block | 4 1
                    Old Bell | BELL | SPIN | stone iron_block gold_block | 3 1
                    """);

    @TempDir
    Path folder;

    private File write(String name, String text) throws IOException {
        Path file = folder.resolve(name);
        Files.writeString(file, text);
        return file.toFile();
    }

    @Test
    void multipliersMoveIntoEveryAttack() throws IOException {
        File mode = write("mode.yml", """
                # What a round is like
                duration-seconds: 180
                simple:
                  damage-multiplier: 2.5
                  radius-multiplier: 1.0
                  interval-multiplier: 0.2
                  duration-multiplier: 20.0
                  at-once: 4
                """);
        File attacks = write("blockdisplays.yml", """
                big_bell:
                  damage-mode: amount
                  options:
                    # Hurts
                    damage: 30
                    damage-every: 20
                    damage-radius: 4.5
                """);
        assertTrue(SimpleAttacks.settle(mode, Map.of(attacks, SPECS)));

        YamlConfiguration after = YamlConfiguration.loadConfiguration(attacks);
        assertEquals(75, after.getDouble("big_bell.options.damage"));
        assertEquals(4, after.getInt("big_bell.options.damage-every"));
        assertEquals(4.5, after.getDouble("big_bell.options.damage-radius"));
        assertEquals(1200, after.getInt("big_bell.options.lasts"), "held inside what the attack can do");
        assertEquals(2, after.getInt("old_bell.options.damage-every"), "one that was not in the file yet counts too");
        assertTrue(Files.readString(attacks.toPath()).contains("# Hurts"));

        String left = Files.readString(mode.toPath());
        assertFalse(left.contains("multiplier"), left);
        assertTrue(left.contains("at-once: 4") && left.contains("# What a round is like"), left);
        assertFalse(SimpleAttacks.settle(mode, Map.of(attacks, SPECS)), "only once");
    }

    @Test
    void untouchedMultipliersChangeNoAttack() throws IOException {
        File mode = write("mode.yml", "simple:\n  damage-multiplier: 1.0\n  interval-multiplier: 1.0\n");
        String before = "big_bell:\n  options:\n    damage: 33.3\n";
        File attacks = write("blockdisplays.yml", before);
        assertTrue(SimpleAttacks.settle(mode, Map.of(attacks, SPECS)));
        assertEquals(before, Files.readString(attacks.toPath()));
        assertFalse(Files.readString(mode.toPath()).contains("multiplier"));
    }

    @Test
    void aBrokenAttackFileLeavesEverythingAsItWas() throws IOException {
        String text = "simple:\n  damage-multiplier: 2.0\n";
        File mode = write("mode.yml", text);
        File attacks = write("blockdisplays.yml", "big_bell:\n  oops: [\n");
        assertThrows(IOException.class, () -> SimpleAttacks.settle(mode, Map.of(attacks, SPECS)));
        assertEquals(text, Files.readString(mode.toPath()));
    }
}