package com.blockforge.chaoscraft.modes.daybreak;

import com.blockforge.chaoscraft.api.attack.AttackConfig;
import com.blockforge.chaoscraft.api.attack.AttackType;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

/** The forty things the sun can do. */
class SunAttacksTest {
    private final List<SunAttack> all = SunDirector.all(null);

    @Test
    void thereAreFortyAndEachSaysWhatToDo() {
        Set<String> ids = new HashSet<>();
        for (SunAttack attack : all) {
            AttackConfig config = attack.getConfig();
            assertTrue(ids.add(attack.getId()), attack.getId() + " is there twice");
            assertTrue(attack.getId().matches("[a-z_]+"));
            assertEquals(AttackType.ENVIRONMENTAL, attack.getType());
            assertEquals(DaybreakMode.NAME, config.getModeName());
            assertTrue(config.getDesignType().length() > 30 && config.getDesignType().endsWith("."), attack.getId());
            assertTrue(config.getCooldownTicks() > 0 && config.isEnabled() && config.getChance() > 0);
        }
        assertEquals(40, ids.size());
        assertEquals(40, all.stream().map(attack -> attack.getConfig().getDesignType()).distinct().count(), "each has an answer of its own");
    }

    @Test
    void thirtyThrowFireAndTearTheLandOpen() {
        assertEquals(30, all.stream().filter(attack -> attack instanceof FireAttack).count());
        assertTrue(all.stream().anyMatch(attack -> attack.getId().equals("steam_vents")));
    }

    /** What comes for who never leaves their shelter. */
    @Test
    void thoseThatBreakWallsAreAllThere() {
        for (String id : SunDirector.BREAKERS) assertTrue(all.stream().anyMatch(attack -> attack.getId().equals(id)), "there is no " + id);
    }

    @Test
    void someFindWhoeverHidesInACaveAndTheOthersNeedTheOpen() {
        List<String> caves = all.stream().filter(SunAttack::findsCaves).map(SunAttack::getId).toList();
        assertTrue(caves.containsAll(List.of("steam_vents", "burrowing_charge", "echo_blasts", "living_bomb")), caves.toString());
        assertTrue(caves.size() >= 6 && caves.size() < all.size() / 2, caves.toString());
        assertFalse(caves.contains("sun_rockets"));
    }

    @Test
    void theirSettingsAreInRangeAndNamedForThePanel() {
        for (SunAttack attack : all) {
            var options = attack.getConfig().getOptions();
            // The panel shows one of the two, by how staff want damage to count
            assertTrue(options.containsKey("damage") && options.containsKey("damage-percent"), attack.getId());
            options.forEach((name, option) -> {
                String where = attack.getId() + " " + name;
                assertTrue(name.matches("[a-z-]+"), where);
                assertFalse(option.label().isBlank(), where);
                assertTrue(option.min() < option.max(), where);
                assertTrue(option.value() >= option.min() && option.value() <= option.max(), where);
            });
        }
    }

    @Test
    void aCopyHasWhatTheFileSays() {
        for (SunAttack attack : all) {
            YamlConfiguration file = new YamlConfiguration();
            attack.getConfig().saveTo(file.createSection(attack.getId()));
            file.set(attack.getId() + ".options.damage", 33);
            attack.getConfig().loadFrom(file.getConfigurationSection(attack.getId()));
            SunAttack copy = (SunAttack) attack.newInstance();
            copy.getConfig().copyFrom(attack.getConfig());
            assertSame(attack.getClass(), copy.getClass());
            assertEquals(33, copy.getConfig().getOption("damage"), attack.getId());
            assertFalse(file.contains(attack.getId() + ".damage-radius"), "the older attacks' circle has no use here");
        }
    }
}
