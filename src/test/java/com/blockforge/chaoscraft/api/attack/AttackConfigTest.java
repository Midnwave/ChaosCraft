package com.blockforge.chaoscraft.api.attack;

import com.blockforge.chaoscraft.api.combat.Limit;
import com.blockforge.chaoscraft.api.mode.Notes;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** An attack's settings, as its file has them. */
class AttackConfigTest {

    @Test
    void everyNumberAnAttackCanHaveIsExplained() {
        AttackConfig config = new AttackConfig("test", AttackType.BLOCK_DISPLAY, 1, "modes/test");
        config.setHitDamage("slash", 4);
        config.defineOption("throws", 3, 1, 9, "Throws");
        config.defineOption("rest-ticks", 20, 1, 90, "How long it rests");
        YamlConfiguration file = new YamlConfiguration();
        config.saveTo(file.createSection("test"));
        config.applyAttackComments(file, "test");
        for (String key : file.getConfigurationSection("test").getKeys(false)) {
            if (!key.equals("options")) assertTrue(Notes.has(file, "test." + key), key + " has no comment");
        }
        assertEquals(List.of("Throws (1 to 9). How many there are in one attack."), file.getComments("test.options.throws"));
        assertEquals("20 ticks = 1 second.", config.getOptions().get("rest-ticks").help());
    }

    /** A server that has its files already gets today's comments. Its numbers and what staff wrote stay. */
    @Test
    void anOlderFileIsExplainedWithoutChangingIt() throws Exception {
        YamlConfiguration file = new YamlConfiguration();
        file.loadFromString("""
                test:
                  # Shortest time before this attack comes again. 20 ticks = 1 second.
                  cooldown-ticks: 70
                  # Ours: not more than this
                  chance: 2.5
                  enabled: false
                  options:
                    # Damage (0 to 50)
                    damage: 12
                    # Asked for by the builders
                    edge: 1
                    gone: 5
                """);
        assertTrue(attack().describe(file, "test"));
        assertFalse(attack().describe(file, "test"), "there is nothing left to do");
        assertEquals(List.of(AttackNotes.of("cooldown-ticks")), file.getComments("test.cooldown-ticks"));
        assertEquals(List.of(AttackNotes.of("enabled")), file.getComments("test.enabled"));
        assertEquals(List.of("Damage (0 to 1000)"), file.getComments("test.options.damage"));
        assertEquals(List.of("Ours: not more than this"), file.getComments("test.chance"));
        assertEquals(List.of("Asked for by the builders"), file.getComments("test.options.edge"));
        assertEquals(70, file.getInt("test.cooldown-ticks"));
        assertEquals(2.5, file.getDouble("test.chance"));
        assertFalse(file.getBoolean("test.enabled"));
        assertEquals(12, file.getInt("test.options.damage"));
        assertEquals(5, file.getInt("test.options.gone"));
    }

    private static AttackConfig attack() {
        AttackConfig config = new AttackConfig("test", AttackType.BLOCK_DISPLAY, 1, "modes/test");
        config.setOptionsOnly(true);
        config.defineOption("damage", 30, 0, 1000, "Damage");
        config.defineOption("edge", 0, 0, 1, "Edge", List.of("off", "on"));
        return config;
    }

    private static YamlConfiguration file(double damage) {
        YamlConfiguration file = new YamlConfiguration();
        file.set("chance", 2.5);
        file.set("options.damage", damage);
        file.set("options.edge", 1);
        return file;
    }

    @Test
    void readsItsOptionsWithinTheirLimits() {
        AttackConfig config = attack();
        config.loadFrom(file(5000));
        assertEquals(1000, config.getOption("damage"));
        assertEquals(1, config.getOption("edge"));
        assertEquals(List.of("off", "on"), config.getOptions().get("edge").words());
    }

    @Test
    void hugeDamageComesBackFromTheFileAsItWasSet() throws Exception {
        AttackConfig config = new AttackConfig("test", AttackType.BLOCK_DISPLAY, 1, "modes/test");
        config.setOptionsOnly(true);
        config.defineOption("damage", 30, 0, Limit.NONE, "Damage");
        YamlConfiguration saved = new YamlConfiguration();
        saved.loadFromString(file(4.5e9).saveToString());
        config.loadFrom(saved);
        assertEquals(4.5e9, config.getOption("damage"));
    }

    @Test
    void leavesOldNumbersBehindWhenTheyMeantSomethingElse() {
        AttackConfig config = attack();
        config.setOptionsSince(8);
        config.loadFrom(file(100), 7);
        assertEquals(30, config.getOption("damage"), "from before they changed");
        assertEquals(2.5, config.getChance(), "how often it comes still counts");
        config.loadFrom(file(100), 8);
        assertEquals(100, config.getOption("damage"));
    }
}