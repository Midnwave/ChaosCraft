package com.blockforge.chaoscraft.web;

import com.blockforge.chaoscraft.services.mobspawn.MobSpawnConfig;
import com.blockforge.chaoscraft.services.mobspawn.MobSpawnEntry;
import com.blockforge.chaoscraft.services.mobspawn.MobStat;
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

/** Editing a mode's mob list from the panel. */
class MobFilesTest {
    private static final String YAML = """
            mob-spawning:
              enabled: true
              spawn-interval-ticks: 200
              # The mobs of this mode
              mobs:
              - id: ChainBrute
                type: mythicmobs
                weight: 10
                min-count: 1
                max-count: 1
                health-multiplier: 1.0
                damage-multiplier: 1.0
                chain-attack:
                  effect: PULL
                  reach-radius: 12.0
            """;

    @TempDir
    Path folder;

    private File file() throws IOException {
        Path file = folder.resolve("chain.yml");
        Files.writeString(file, YAML);
        return file.toFile();
    }

    private static List<MobSpawnEntry> read(File file) {
        return new MobSpawnConfig(YamlConfiguration.loadConfiguration(file)).getMobs();
    }

    @Test
    void healthAndLimitsAreSaved() throws IOException {
        File file = file();
        assertNull(MobFiles.change(file, 0, "ChainBrute", "health", 3000.0));
        assertNull(MobFiles.change(file, 0, "ChainBrute", "max-alive", 2.0));
        assertNull(MobFiles.change(file, 0, "ChainBrute", "cooldown-seconds", 30.0));
        assertNull(MobFiles.change(file, 0, "ChainBrute", "enabled", false));
        assertNull(MobFiles.change(file, 0, "ChainBrute", "chain.damage", 40.0));

        MobSpawnEntry mob = read(file).get(0);
        assertEquals(3000, mob.rules().stats().get(MobStat.HEALTH));
        assertEquals(2, mob.rules().maxAlive());
        assertEquals(30, mob.rules().cooldownSeconds());
        assertFalse(mob.rules().enabled());
        assertEquals(40, ((Number) mob.getChainAttack().get("damage")).intValue());
        // What was there stays, comments included
        assertEquals("PULL", mob.getChainAttack().get("effect"));
        assertTrue(Files.readString(file.toPath()).contains("# The mobs of this mode"));
    }

    /** A zombie-like mob, as MythicMobs would have made it. */
    private static final Map<MobStat, Double> OWN = Map.of(MobStat.HEALTH, 80.0, MobStat.DAMAGE, 16.0,
            MobStat.SPEED, 0.22, MobStat.TRACKING, 20.0);

    @Test
    void whatIsSetCountsInsteadOfTheMobsOwn() throws IOException {
        File file = file();
        assertTrue(read(file).get(0).numbers(OWN).isEmpty(), "nothing set, so all of it is its own");

        assertNull(MobFiles.change(file, 0, "ChainBrute", "speed", 0.31));
        assertNull(MobFiles.change(file, 0, "ChainBrute", "follow-range", 60.0));
        assertNull(MobFiles.change(file, 0, "ChainBrute", "knockback-resistance", 0.0));
        assertEquals(Map.of(MobStat.SPEED, 0.31, MobStat.TRACKING, 60.0, MobStat.KNOCKBACK_RESISTANCE, 0.0),
                read(file).get(0).numbers(OWN));

        assertNull(MobFiles.change(file, 0, "ChainBrute", "own", "speed"));
        assertNull(read(file).get(0).numbers(OWN).get(MobStat.SPEED));
        assertEquals(60, read(file).get(0).numbers(OWN).get(MobStat.TRACKING));
    }

    @Test
    void aMultiplierCountsUntilTheNumberItselfIsSet() throws IOException {
        File file = file();
        Files.writeString(file.toPath(), Files.readString(file.toPath())
                .replace("health-multiplier: 1.0", "health-multiplier: 2.5"));
        assertEquals(200, read(file).get(0).numbers(OWN).get(MobStat.HEALTH));
        assertNull(MobFiles.change(file, 0, "ChainBrute", "health", 90.0));
        assertEquals(90, read(file).get(0).numbers(OWN).get(MobStat.HEALTH));
        // Its own is what MythicMobs says, not that times something
        assertNull(MobFiles.change(file, 0, "ChainBrute", "own", "health"));
        assertTrue(read(file).get(0).numbers(OWN).isEmpty());
    }

    @Test
    void oneNumberForEveryMob() throws IOException {
        File file = file();
        assertNull(MobFiles.add(file, "ZOMBIE", "vanilla"));
        assertNull(MobFiles.changeAll(file, "damage", 12.0));
        assertTrue(read(file).stream().allMatch(mob -> mob.rules().stats().equals(Map.of(MobStat.DAMAGE, 12.0))));
        assertEquals("PULL", read(file).get(0).getChainAttack().get("effect"));

        assertNotNull(MobFiles.changeAll(file, "damage", 0.0));
        assertNull(MobFiles.changeAll(file, "damage", 3e9), "damage has no limit");
        assertTrue(read(file).stream().allMatch(mob -> mob.rules().stats().equals(Map.of(MobStat.DAMAGE, 3e9))));
        assertNull(MobFiles.changeAll(file, "damage", 12.0));
        assertNotNull(MobFiles.changeAll(file, "weight", 5.0), "only their numbers");
        assertNotNull(MobFiles.changeAll(file, "own", "weight"));

        assertNull(MobFiles.changeAll(file, "own", "damage"));
        assertTrue(read(file).stream().allMatch(mob -> mob.rules().stats().isEmpty()));
    }

    @Test
    void outOfRangeAndUnknownAreRefused() throws IOException {
        File file = file();
        assertNotNull(MobFiles.change(file, 0, "ChainBrute", "speed", 3.0));
        assertNotNull(MobFiles.change(file, 0, "ChainBrute", "own", "run-command"));
        assertNotNull(MobFiles.change(file, 0, "ChainBrute", "health", -1.0));
        assertNotNull(MobFiles.change(file, 0, "ChainBrute", "weight", 2.5));
        assertNotNull(MobFiles.change(file, 0, "ChainBrute", "run-command", 1.0));
        assertNotNull(MobFiles.change(file, 0, "ChainBrute", "chain.on-hit-command", "say hi"));
        assertNotNull(MobFiles.change(file, 0, "SomethingElse", "health", 5.0));
        assertNotNull(MobFiles.change(file, 3, "ChainBrute", "health", 5.0));
        assertNotNull(MobFiles.spawning(file, "on-start-commands", "say hi"));
        assertNotNull(MobFiles.spawning(file, "spawn-interval-ticks", 1.0));
    }

    @Test
    void countsStayTheRightWayRound() throws IOException {
        File file = file();
        assertNull(MobFiles.change(file, 0, "ChainBrute", "min-count", 4.0));
        assertEquals(4, read(file).get(0).getMaxCount());
        assertNull(MobFiles.change(file, 0, "ChainBrute", "max-count", 2.0));
        assertEquals(2, read(file).get(0).getMinCount());
    }

    @Test
    void addingAndRemoving() throws IOException {
        File file = file();
        assertNull(MobFiles.add(file, "iron_jailer", "custom"));
        assertNotNull(MobFiles.add(file, "iron_jailer", "custom"), "not twice");
        assertEquals(MobSpawnEntry.MobType.CUSTOM, read(file).get(1).getType());

        assertTrue(MobFiles.removeCustom(file, "iron_jailer"));
        assertFalse(MobFiles.removeCustom(file, "ChainBrute"), "only your own mobs");
        assertNull(MobFiles.remove(file, 0, "ChainBrute"));
        assertTrue(read(file).isEmpty());
    }

    @Test
    void limitsAboveTheList() throws IOException {
        File file = file();
        assertNull(MobFiles.spawning(file, "spawn-interval-ticks", 100.0));
        assertNull(MobFiles.spawning(file, "max-total-mobs", 40.0));
        assertNull(MobFiles.spawning(file, "enabled", false));
        MobSpawnConfig config = new MobSpawnConfig(YamlConfiguration.loadConfiguration(file));
        assertEquals(100, config.getSpawnIntervalTicks());
        assertEquals(40, config.getMaxTotalMobs());
        assertFalse(config.isEnabled());
    }

    @Test
    void anEntrysOwnChainSettingsWinOverItsMobs() {
        MobSpawnEntry entry = new MobSpawnEntry("x", MobSpawnEntry.MobType.CUSTOM, 1, 1, 1, 1, 1,
                Map.of("damage", 99), MobSpawnEntry.Rules.NONE);
        MobSpawnEntry merged = entry.withChainDefaults(Map.of("damage", 15, "effect", "SLAM"));
        assertEquals(99, merged.getChainAttack().get("damage"));
        assertEquals("SLAM", merged.getChainAttack().get("effect"));
    }
}
