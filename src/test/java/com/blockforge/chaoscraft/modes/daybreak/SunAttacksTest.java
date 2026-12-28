package com.blockforge.chaoscraft.modes.daybreak;

import com.blockforge.chaoscraft.api.attack.AttackConfig;
import com.blockforge.chaoscraft.api.attack.AttackType;
import org.bukkit.Material;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.util.Vector;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

/** The twenty things the sun can do. */
class SunAttacksTest {
    private final List<SunAttack> all = SunDirector.all(null);

    @Test
    void thereAreTwentyAndEachSaysWhatToDo() {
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
        assertEquals(20, ids.size());
        assertTrue(ids.containsAll(SunDirector.OUTSIDE), "the ones that are no use against someone in a cave");
        assertEquals(20, all.stream().map(attack -> attack.getConfig().getDesignType()).distinct().count(), "each has an answer of its own");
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
    void theSecondSunIsOnTheOtherSideAndNeverRightAbove() {
        for (int degrees = -85; degrees <= 85; degrees += 5) {
            Vector sun = SunLine.toSun(degrees), other = SecondSun.opposite(sun);
            assertEquals(1, other.length(), 1e-9);
            assertEquals(0, other.getZ(), 1e-9);
            assertTrue(other.getY() > 0.3, "over the horizon at " + degrees);
            assertTrue(other.getX() * sun.getX() <= 0, "on the other side at " + degrees);
            assertTrue(Math.toDegrees(other.angle(sun)) > 30, "far from the first at " + degrees);
        }
    }

    @Test
    void whoTurnsTheirBackIsNotBlinded() {
        Vector morning = SunLine.toSun(-80);
        assertTrue(morning.getX() > 0, "the sun comes up in the east");
        assertTrue(WhiteFlash.looks(new Vector(1, 0, 0), morning, 75));
        assertFalse(WhiteFlash.looks(new Vector(-1, 0, 0), morning, 75));
        assertFalse(WhiteFlash.looks(new Vector(0, 0, 1), morning, 75), "the side is far enough");
        // At noon it is enough not to look up
        assertFalse(WhiteFlash.looks(new Vector(1, 0, 0), SunLine.toSun(0), 75));
        assertTrue(WhiteFlash.looks(new Vector(0.2, 1, 0), SunLine.toSun(0), 75));
    }

    @Test
    void onlyMetalGlowsInTheStorm() {
        for (Material metal : List.of(Material.IRON_CHESTPLATE, Material.GOLDEN_SWORD, Material.CHAINMAIL_BOOTS, Material.NETHERITE_HELMET,
                Material.COPPER_BLOCK, Material.WATER_BUCKET, Material.GOLD_INGOT)) assertTrue(MagneticStorm.isMetal(metal), metal.name());
        for (Material other : List.of(Material.DIAMOND_CHESTPLATE, Material.LEATHER_BOOTS, Material.STONE_PICKAXE, Material.BOW,
                Material.GOLDEN_APPLE, Material.BRICKS)) assertFalse(MagneticStorm.isMetal(other), other.name());
    }

    /** A box of 5 by 4 by 5 places with a wall around it, and a hole when it is asked for. */
    private static HotAir.Space box(int size, int... hole) {
        return new HotAir.Space() {
            private boolean inside(int x, int y, int z) {
                return x >= 0 && x < size && z >= 0 && z < size && y >= 0 && y < 4;
            }

            @Override
            public boolean free(int x, int y, int z) {
                boolean wall = !inside(x, y, z) && x >= -1 && x <= size && z >= -1 && z <= size && y >= -1 && y <= 4;
                return !wall || hole.length == 3 && x == hole[0] && y == hole[1] && z == hole[2];
            }

            @Override
            public boolean sky(int x, int y, int z) {
                return x < -1 || x > size || z < -1 || z > size || y > 4;
            }
        };
    }

    @Test
    void hotAirOnlyStaysInAClosedRoom() {
        HotAir.Room room = HotAir.room(box(5), 2, 1, 2);
        assertNotNull(room);
        assertEquals(5 * 5 * 4, room.cells().size());
        assertEquals(3, room.top());
        assertNull(HotAir.room(box(5, -1, 0, 2), 2, 1, 2), "an open door lets it out");
        assertNull(HotAir.room(box(5, 2, 4, 2), 2, 1, 2), "and so does a hole in the roof");
        assertNull(HotAir.room(box(40), 2, 1, 2), "a hall is too big for it");
        assertNull(HotAir.room(box(5), -1, 1, 2), "inside a wall is no room");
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
