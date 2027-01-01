package com.blockforge.chaoscraft.modes.bloodnight;

import com.blockforge.chaoscraft.api.path.Toughness;
import com.blockforge.chaoscraft.api.test.GameBlocks;
import com.blockforge.chaoscraft.modes.bloodnight.BloodConfig.Text;
import com.blockforge.chaoscraft.modes.bloodnight.BloodConfig.Words;
import com.blockforge.chaoscraft.web.BossFields;
import com.blockforge.chaoscraft.web.BossFields.Kind;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

/** bloodnight.yml: everything in it is explained and can only be what makes sense. */
class BloodConfigTest {

    private static YamlConfiguration fresh() {
        YamlConfiguration yaml = new YamlConfiguration();
        assertTrue(BloodConfig.complete(yaml));
        return yaml;
    }

    @Test
    void everySettingIsInTheFileWithAComment() {
        YamlConfiguration yaml = fresh();
        Set<String> paths = new HashSet<>();
        for (BloodSetting setting : BloodSetting.values()) {
            BossFields.Field field = setting.field();
            assertTrue(paths.add(setting.path()), setting.path() + " is there twice");
            assertEquals(field.fallback(), setting.read(yaml), setting.path());
            assertFalse(yaml.getComments(setting.path()).isEmpty(), setting.path());
            assertFalse(field.label().isBlank(), setting.path());
            assertFalse(field.help().isBlank(), setting.path() + " does not say what it does");
            if (field.kind() != Kind.SWITCH) assertTrue(field.min() < field.max(), setting.path());
        }
        for (Text text : Text.values()) {
            assertTrue(paths.add(text.path), text.path + " is there twice");
            assertEquals(text.usual, yaml.getString(text.path));
            assertFalse(yaml.getComments(text.path).isEmpty(), text.path);
        }
        for (Words words : Words.values()) {
            assertTrue(paths.add(words.path()), words.path() + " is there twice");
            assertTrue(yaml.getStringList(words.path()).size() >= 10, words.path());
            assertFalse(yaml.getComments(words.path()).isEmpty(), words.path());
        }
        assertFalse(BloodConfig.complete(yaml), "nothing is added twice");
    }

    /** The panel cannot change what runs commands, so nothing else may be called like that. */
    @Test
    void noSettingLooksLikeOneThatRunsCommands() {
        for (BloodSetting setting : BloodSetting.values()) {
            for (String word : List.of("command", "script", "actions")) assertFalse(setting.path().contains(word), setting.path());
        }
    }

    @Test
    void whatSomebodyHasPickedStays() {
        YamlConfiguration yaml = new YamlConfiguration();
        yaml.set(BloodSetting.SILENCE.path(), 5);
        yaml.set(BloodSetting.FULL_MOON.path(), false);
        yaml.set(BloodSetting.HEAL_TIME.path(), 100_000);
        yaml.set(Text.CHASE_SONG.path, "minecraft:something");
        yaml.set(Words.BAR.path(), List.of("NOTHING ELSE"));
        BloodConfig.complete(yaml);
        assertEquals(5, BloodSetting.SILENCE.read(yaml));
        assertEquals(0, BloodSetting.FULL_MOON.read(yaml));
        assertEquals(200, BloodSetting.HEAL_TIME.read(yaml), "held inside its range");
        assertEquals("minecraft:something", yaml.getString(Text.CHASE_SONG.path));
        assertEquals(List.of("NOTHING ELSE"), yaml.getStringList(Words.BAR.path()));
    }

    /** A file from an older version hears what everything is by now. What somebody has picked in it stays. */
    @Test
    void anOlderFileIsBroughtUpToDate() throws InvalidConfigurationException {
        YamlConfiguration now = new YamlConfiguration(), old = new YamlConfiguration();
        for (YamlConfiguration yaml : List.of(now, old)) {
            BloodConfig.fill(yaml);
            BloodConfig.complete(yaml);
        }
        old.set(BloodSetting.RUNS.path(), 12);
        old.setComments(BloodSetting.RUNS.path(), List.of("What it was called before."));
        old.setComments(Text.CHASE_SONG.path, null);
        old.set(Words.TELEPORT.path(), List.of("MINE"));
        old.setComments(Words.TELEPORT.path(), null);
        old.set(BloodConfig.STARTS, BloodConfig.OLD_START);
        old.set(BloodConfig.WELCOMES, BloodConfig.OLD_READY);
        assertTrue(BloodConfig.complete(old));
        for (String path : List.of(BloodSetting.RUNS.path(), Text.CHASE_SONG.path, Words.TELEPORT.path(), BloodConfig.STARTS, BloodConfig.WELCOMES)) {
            assertFalse(now.getComments(path).isEmpty(), path);
            assertEquals(now.getComments(path), old.getComments(path), path);
        }
        assertEquals(12, BloodSetting.RUNS.read(old));
        assertEquals(List.of("MINE"), old.getStringList(Words.TELEPORT.path()));
        for (String path : List.of(BloodConfig.STARTS, BloodConfig.WELCOMES)) assertEquals(now.getStringList(path), old.getStringList(path), path);

        // Read again from the disk nothing in it is new
        YamlConfiguration again = new YamlConfiguration();
        again.loadFromString(old.saveToString());
        assertFalse(BloodConfig.complete(again));
        // And commands of their own stay
        again.set(BloodConfig.STARTS, List.of("say hello"));
        assertFalse(BloodConfig.complete(again));
        assertEquals(List.of("say hello"), again.getStringList(BloodConfig.STARTS));
    }

    @Test
    void aNewFileHasTheRulesOfAGodlyMode() {
        YamlConfiguration yaml = new YamlConfiguration();
        BloodConfig.fill(yaml);
        assertEquals(50_000_000, yaml.getInt("rewards.survived.money"));
        assertEquals(50_000, yaml.getInt("rewards.survived.kills"));
        assertEquals(50, yaml.getInt("rewards.survived.s-kills"));
        assertFalse(yaml.getBoolean("restrictions.allow-respawn", true));
        assertFalse(yaml.getBoolean("restrictions.allow-travel", true));
        assertTrue(yaml.getBoolean("restrictions.watch-players-only"));
        assertEquals(List.of("msg", "tell", "r", "help", "cc flashing"), yaml.getStringList("restrictions.allowed-commands"));
        List<String> start = yaml.getStringList("on-start-commands");
        assertTrue(start.indexOf("done") > start.indexOf("wait %chaoscraft_blood_warning_ticks%"), "the warning comes first");
        for (String path : List.of(BloodConfig.STARTS, BloodConfig.WELCOMES)) {
            assertEquals("wait %chaoscraft_blood_colors_ticks%", yaml.getStringList(path).getFirst(), "nothing turns red before it is time for that");
        }
    }

    @Test
    void blocksCanBeHarderOrSofter() {
        GameBlocks.load();
        List<String> unknown = new ArrayList<>();
        Map<Block, Double> hardness = BloodConfig.hardness(List.of("obsidian 12", "minecraft:dirt: 3", " minecraft:stone=2.5", "GLASS -1", "nonsense 3", "dirt", "minecraft:dirt", "sand hard", ""), unknown::add);
        assertEquals(Map.of(Blocks.OBSIDIAN, 12.0, Blocks.DIRT, 3.0, Blocks.STONE, 2.5, Blocks.GLASS, -1.0), hardness);
        assertEquals(List.of("nonsense 3", "dirt", "minecraft:dirt", "sand hard", ""), unknown);
        Toughness toughness = new Toughness(hardness);
        assertEquals(120, Toughness.work(toughness.of(Blocks.OBSIDIAN.defaultBlockState())));
        assertTrue(Toughness.blocked(toughness.of(Blocks.GLASS.defaultBlockState())));

        // The list that is there at first
        unknown.clear();
        assertEquals(5, BloodConfig.hardness(fresh().getStringList("giant.hardness"), unknown::add).size());
        assertEquals(List.of(), unknown);
    }

    @Test
    void theFileOfASoundIsFoundByItsName() {
        assertEquals("bnscream", BloodPack.file("minecraft:chaoscraft.bnscream"));
        assertEquals("bnscream", BloodPack.file("chaoscraft.bnscream"));
        assertNull(BloodPack.file("minecraft:entity.ghast.scream"));
        assertNull(BloodPack.file(""));
    }
}
