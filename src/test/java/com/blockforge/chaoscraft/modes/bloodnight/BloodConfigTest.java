package com.blockforge.chaoscraft.modes.bloodnight;

import com.blockforge.chaoscraft.api.path.Toughness;
import com.blockforge.chaoscraft.api.test.GameBlocks;
import com.blockforge.chaoscraft.modes.bloodnight.BloodConfig.Text;
import com.blockforge.chaoscraft.modes.bloodnight.BloodConfig.Words;
import com.blockforge.chaoscraft.web.BossFields;
import com.blockforge.chaoscraft.web.BossFields.Kind;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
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
