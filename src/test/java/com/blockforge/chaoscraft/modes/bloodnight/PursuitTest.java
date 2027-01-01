package com.blockforge.chaoscraft.modes.bloodnight;

import com.blockforge.chaoscraft.api.path.Ground;
import com.blockforge.chaoscraft.api.path.Physique;
import com.blockforge.chaoscraft.api.path.Stance;
import com.blockforge.chaoscraft.api.path.Toughness;
import com.blockforge.chaoscraft.api.path.Walker;
import com.blockforge.chaoscraft.api.test.GameBlocks;
import net.minecraft.world.level.block.Blocks;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.Map;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** It stays right behind somebody who runs, wherever they turn, and its legs only take it ahead. */
class PursuitTest {
    private static final double SPRINTS = 5.6, HEELS = BloodSetting.HEELS.field().fallback(), CATCHES_UP = BloodSetting.CATCHES_UP.field().fallback(), RUNS = BloodSetting.RUNS.field().fallback();
    private static final int FLOOR = 64;
    /** No further to its side than this in one tick, in blocks. */
    private static final double SIDEWAYS = 0.5;
    private static Toughness toughness;

    private static final Ground OPEN = new Ground() {
        @Override
        public long cell(int x, int y, int z) {
            return toughness.of((y < FLOOR ? Blocks.STONE : Blocks.AIR).defaultBlockState());
        }

        @Override
        public boolean tear(int x, int y, int z) {
            return true;
        }
    };

    @BeforeAll
    static void load() {
        GameBlocks.load();
        toughness = new Toughness(Map.of());
    }

    @Test
    void itIsAsFastAsItHasToBe() {
        assertEquals(SPRINTS, Pursuit.pace(SPRINTS, HEELS, HEELS, CATCHES_UP), 1e-9);
        assertTrue(Pursuit.pace(SPRINTS, HEELS + 1, HEELS, CATCHES_UP) > SPRINTS + 1);
        assertTrue(Pursuit.pace(SPRINTS, HEELS - 1, HEELS, CATCHES_UP) < SPRINTS - 1);
        assertEquals(0, Pursuit.pace(0, 1, HEELS, CATCHES_UP), 1e-9, "it runs into whoever stands still");
        assertEquals(0, Pursuit.pace(-SPRINTS, HEELS, HEELS, CATCHES_UP), 1e-9, "it goes backwards when somebody comes towards it");
        assertTrue(Pursuit.pace(SPRINTS, 40, HEELS, CATCHES_UP) > RUNS, "it does not run as fast as it can from far away");
    }

    /** It gets there fast, and never runs past them. */
    @Test
    void itCatchesUpAndStaysThere() {
        double far = 40;
        int took = -1;
        for (int tick = 0; tick < 400; tick++) {
            far += (SPRINTS - Math.min(RUNS, Pursuit.pace(SPRINTS, far, HEELS, CATCHES_UP))) / 20;
            assertTrue(far > HEELS - 0.5, "it runs past them");
            if (took < 0 && far < HEELS + 1) took = tick;
        }
        assertTrue(took > 0 && took < 6 * 20, "it takes " + took + " ticks to catch up from 40 blocks away");
        assertEquals(HEELS, far, 0.1);
    }

    /** The same as in the game, but on nothing but a floor: it steers at somebody who turns again and again, as sharply as they like. */
    private static double furthest(long number, int least, int most, double turns) {
        Random random = new Random(number);
        Physique body = Gait.HUNT.physique(setting -> setting.field().fallback());
        Walker walker = new Walker(OPEN, body, 120);
        walker.place(0.5, FLOOR, 0.5, 0, Stance.UPRIGHT);
        double x = 0.5, z = 0.5 + HEELS, way = 0, wayX = 0, wayZ = 0, furthest = 0;
        int until = 40;
        for (int tick = 0; tick < 1200; tick++) {
            if (tick >= until) {
                until = tick + least + random.nextInt(most - least);
                way += Math.toRadians(turns * (0.25 + 0.75 * random.nextDouble()) * (random.nextBoolean() ? 1 : -1));
            }
            double stepX = -Math.sin(way) * SPRINTS / 20, stepZ = Math.cos(way) * SPRINTS / 20;
            x += stepX;
            z += stepZ;
            wayX = wayX * 0.7 + stepX * 0.3;
            wayZ = wayZ * 0.7 + stepZ * 0.3;
            double far = Math.hypot(x - walker.x(), z - walker.z()), ahead = Math.clamp((far - HEELS) / RUNS * 20, 0, BloodSetting.GUESSES.field().fallback() * 20);
            if (tick % 2 == 0) walker.follow(walker.straight(x + wayX * ahead, FLOOR, z + wayZ * ahead));
            double flees = ((x - walker.x()) * wayX + (z - walker.z()) * wayZ) * 20 / Math.max(0.01, far);
            walker.pace(Pursuit.pace(flees, far, HEELS, CATCHES_UP));
            double beforeX = walker.x(), beforeZ = walker.z(), was = Math.toRadians(walker.yaw());
            walker.tick();
            double dx = walker.x() - beforeX, dz = walker.z() - beforeZ, now = Math.toRadians(walker.yaw());
            double aside = Math.min(Math.abs(dx * Math.cos(was) + dz * Math.sin(was)), Math.abs(dx * Math.cos(now) + dz * Math.sin(now)));
            int at = tick;
            assertTrue(aside <= SIDEWAYS, () -> "it goes " + aside + " blocks sideways in tick " + at + " of " + number);
            furthest = Math.max(furthest, Math.hypot(x - walker.x(), z - walker.z()));
        }
        return furthest;
    }

    @Test
    void itNeverLosesSomebodyWhoTurnsAllTheTime() {
        for (long number = 0; number < 20; number++) {
            double slowly = furthest(number, 15, 50, 90), quickly = furthest(number, 5, 25, 180);
            assertTrue(slowly < 7, number + ": it was " + slowly + " blocks away from somebody who turns now and then");
            assertTrue(quickly < 9, number + ": it was " + quickly + " blocks away from somebody who turns all the time");
        }
    }
}