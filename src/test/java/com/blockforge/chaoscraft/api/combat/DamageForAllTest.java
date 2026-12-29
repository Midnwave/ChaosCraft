package com.blockforge.chaoscraft.api.combat;

import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** One range of damage for every attack of a mode. */
class DamageForAllTest {

    private final YamlConfiguration file = new YamlConfiguration();

    @AfterEach
    void off() {
        DamageForAll.read("test", new YamlConfiguration());
    }

    @Test
    void isOffUntilStaffTurnItOn() {
        DamageForAll.addTo(file);
        DamageForAll.read("test", file);
        assertNull(DamageForAll.of("test", false));
        assertEquals(42, DamageForAll.of("test", false, 42).pick());
    }

    @Test
    void picksWithinTheRangeOfTheKindOfDamageTheAttackIsOn() {
        DamageForAll.addTo(file);
        file.set(DamageForAll.ENABLED, true);
        file.set("damage-for-all.amount-min", 1000);
        file.set("damage-for-all.amount-max", 5000);
        file.set("damage-for-all.percent-min", 150.0);
        file.set("damage-for-all.percent-max", 150.0);
        DamageForAll.read("test", file);
        double least = Double.MAX_VALUE, most = 0;
        for (int i = 0; i < 2000; i++) {
            double hit = DamageForAll.of("test", false, 42).pick();
            assertTrue(hit >= 1000 && hit <= 5000);
            least = Math.min(least, hit);
            most = Math.max(most, hit);
        }
        assertTrue(least < 1200 && most > 4800, "the whole range is used");
        assertEquals(150, DamageForAll.of("test", true, 42).pick());
        assertEquals(42, DamageForAll.of("other", false, 42).pick(), "other modes are left alone");
        assertEquals(0, DamageForAll.of("test", false, 0).pick(), "what never hurts still does not");
    }

    @Test
    void theWrongWayRoundCountsAsWell() {
        file.set(DamageForAll.ENABLED, true);
        file.set("damage-for-all.amount-min", 80);
        file.set("damage-for-all.amount-max", 20);
        DamageForAll.read("test", file);
        assertEquals(new DamageForAll.Range(20, 80), DamageForAll.of("test", false));
        assertEquals(new DamageForAll.Range(40, 160), DamageForAll.of("test", false).times(2));
    }
}