package com.blockforge.chaoscraft.services.mobspawn.custom;

import com.blockforge.chaoscraft.services.mobspawn.MobStat;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/** Reading your own mobs, and the hit checks of their abilities. Gear needs a running server. */
class CustomMobTest {

    @Test
    void aMobSurvivesBeingSavedAndReadAgain() {
        CustomMob mob = CustomMob.parse("iron_jailer", Map.of(
                "name", "&cIron Jailer", "creature", "zombie", "health", 2500, "damage", 30,
                "abilities", List.of("pounce", "ground_slam"), "chain-attack", Map.of("effect", "slam", "damage", 20)));
        CustomMob again = CustomMob.parse(mob.id(), mob.toMap());
        assertEquals(mob, again);
        assertEquals(2500, again.health());
        assertEquals(60, again.abilityDamage(), "twice the melee damage unless set");
        assertEquals("SLAM", again.chain().effect());
        assertTrue(again.abilities().contains(MobAbility.SLAM));
    }

    @Test
    void nonsenseIsRefused() {
        assertThrows(IllegalArgumentException.class, () -> CustomMob.parse("Bad Id", Map.of()));
        assertThrows(IllegalArgumentException.class, () -> CustomMob.parse("a", Map.of("creature", "CHICKEN")));
        assertThrows(IllegalArgumentException.class, () -> CustomMob.parse("a", Map.of("health", 0)));
        assertThrows(IllegalArgumentException.class, () -> CustomMob.parse("a", Map.of("health", "lots")));
        assertThrows(IllegalArgumentException.class,
                () -> CustomMob.parse("a", Map.of("abilities", List.of("run_command"))));
    }

    @Test
    void everyNumberAndAbilityIsDescribed() {
        for (MobStat stat : MobStat.values()) assertFalse(stat.help().isBlank(), stat.id() + " has no description");
        for (MobAbility ability : MobAbility.values()) assertFalse(ability.help().isBlank(), ability.id() + " has no description");
    }

    @Test
    void idsComeFromNames() {
        assertEquals("iron_jailer", CustomMob.idFor("&cIron Jailer!"));
        assertEquals("", CustomMob.idFor("&c***"));
    }

    @Test
    void theSlamRingCanBeJumped() {
        assertTrue(AbilityMath.ringHits(4, 4.2, 0), "standing as it passes");
        assertFalse(AbilityMath.ringHits(4, 4.2, 0.9), "in the air over it");
        assertFalse(AbilityMath.ringHits(7, 4, 0), "not there yet");
        // The ring cannot step over someone standing still
        for (double distance = 1; distance <= AbilityMath.SLAM_REACH; distance += 0.1) {
            boolean caught = false;
            for (double radius = 1; radius <= AbilityMath.SLAM_REACH + 0.5; radius += AbilityMath.SLAM_SPEED) {
                caught |= AbilityMath.ringHits(distance, radius, 0);
            }
            assertTrue(caught, "at " + distance);
        }
    }

    @Test
    void steppingOffTheLineMissesTheHook() {
        assertTrue(AbilityMath.fromSegment(5, 0, 0.5, 0, 0, 0, 10, 0, 0) <= 0.95);
        assertFalse(AbilityMath.fromSegment(5, 0, 2, 0, 0, 0, 10, 0, 0) <= 0.95);
        assertEquals(5, AbilityMath.fromSegment(15, 0, 0, 0, 0, 0, 10, 0, 0), 1e-9);
    }

    @Test
    void longerPouncesAreFasterButNeverWild() {
        assertTrue(AbilityMath.leapSpeed(10) > AbilityMath.leapSpeed(5));
        assertTrue(AbilityMath.leapSpeed(100) <= 1.8);
    }
}
