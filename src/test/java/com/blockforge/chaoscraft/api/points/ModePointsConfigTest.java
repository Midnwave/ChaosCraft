package com.blockforge.chaoscraft.api.points;

import com.blockforge.chaoscraft.api.mode.Notes;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ModePointsConfigTest {

    @Test
    void everySettingIsDescribed() {
        YamlConfiguration file = ModePointsConfig.defaults();
        for (String path : file.getKeys(true)) {
            // The rewards are a table with one comment above it
            if (file.isConfigurationSection(path) || path.startsWith("rewards.")) continue;
            assertTrue(Notes.has(file, path), path + " has no description");
        }
        assertTrue(Notes.has(file, "rewards"));
    }

    @Test
    void whatWasNotTrueGoesFromAFileThatIsThere() {
        YamlConfiguration file = ModePointsConfig.defaults();
        file.set("settings.chain-wave-size", 12);
        file.setComments("settings.chain-wave-size", List.of("Chain Mode: How many chain attacks a player must survive",
                "Points are awarded per completed wave. 10 = every 10 attacks", "Ours"));
        assertTrue(ModePointsConfig.describe(file));
        assertEquals(List.of("Does nothing: no mode gives points for waves.", "Ours"),
                file.getComments("settings.chain-wave-size"));
        assertEquals(12, file.getInt("settings.chain-wave-size"));
        assertFalse(ModePointsConfig.describe(file), "nothing is left to do");
    }
}
