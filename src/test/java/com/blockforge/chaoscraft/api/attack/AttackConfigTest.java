package com.blockforge.chaoscraft.api.attack;

import com.blockforge.chaoscraft.api.combat.Limit;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** An attack's settings, as its file has them. */
class AttackConfigTest {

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