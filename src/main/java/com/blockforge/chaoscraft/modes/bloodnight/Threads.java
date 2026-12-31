package com.blockforge.chaoscraft.modes.bloodnight;

import com.blockforge.chaoscraft.api.terrain.Terrain;
import com.blockforge.chaoscraft.modes.bloodnight.BloodConfig.Text;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.entity.BlockDisplay;
import org.bukkit.entity.Display;
import org.bukkit.util.Transformation;
import org.joml.AxisAngle4f;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.UUID;

/**
 * Red threads across doors and narrow ways, just above the ground. Whoever walks into one lets the giant feel where they
 * are. They can be jumped over.
 */
final class Threads {
    private static final String TAG = "chaoscraft_thread";
    private static final int MOST = 24;
    /** Ticks until the next one can come for the same player, and until one is gone by itself. */
    private static final int AGAIN = 90, LASTS = 1600;
    /** Each time it looks for a narrow place so often. */
    private static final int TRIES = 24;
    /** So far from somebody, in blocks, so far apart, and they belong to whoever is no further away than this. */
    private static final double FROM = 4, TO = 14, APART = 5, AROUND = 20;
    /** How wide the way is at most, and how high the thread is over the ground, in blocks. */
    private static final int WIDEST = 4;
    private static final double HIGH = 0.32, THIN = 0.03;
    /** Half as wide as a player. */
    private static final double BODY = 0.3;
    /** How sure it is about whoever has touched one. */
    private static final double TELLS = 0.85;

    /**
     * One of them, from one wall to the other.
     *
     * @param alongX it goes to the east, and otherwise to the south
     * @param x      where it begins, on the ground
     * @param until  when it is gone
     */
    private record Thread(boolean alongX, double x, double y, double z, int length, BlockDisplay shown, int until) {
        Location middle() {
            return shown.getLocation().add(alongX ? length / 2.0 : 0, 0, alongX ? 0 : length / 2.0);
        }

        /** Do somebody's feet touch it? */
        boolean isTouched(Location feet) {
            double along = alongX ? feet.getX() - x : feet.getZ() - z, across = alongX ? feet.getZ() - z : feet.getX() - x, over = feet.getY() - y;
            return along > -BODY && along < length + BODY && Math.abs(across) <= BODY && over < HIGH && over > -1.8;
        }
    }

    private final Stealth stealth;
    private final BloodNightMode mode;
    private final List<Thread> threads = new ArrayList<>();
    private final Map<UUID, Integer> next = new HashMap<>();

    Threads(Stealth stealth) {
        this.stealth = stealth;
        this.mode = stealth.mode();
    }

    void tick() {
        int age = stealth.age();
        for (Hider hider : stealth.hiders()) {
            if (hider.safe) continue;
            if (next.getOrDefault(hider.id, 0) <= age) {
                next.put(hider.id, age + AGAIN);
                put(hider);
            }
            touch(hider);
        }
        threads.removeIf(thread -> {
            if (age < thread.until && thread.shown.isValid()) return false;
            thread.shown.remove();
            return true;
        });
    }

    // ---- Where they are ----

    private void put(Hider hider) {
        long near = threads.stream().filter(thread -> hider.distance(thread.middle()) <= AROUND).count();
        if (near >= mode.config().whole(BloodSetting.THREADS_NEAR) || threads.size() >= MOST || stealth.senses().range(Sense.THREADS) <= 0) return;
        Random random = stealth.random();
        for (int i = 0; i < TRIES; i++) {
            double angle = random.nextDouble() * 2 * Math.PI, far = FROM + random.nextDouble() * (TO - FROM);
            int x = (int) Math.floor(hider.at.getX() + Math.cos(angle) * far), z = (int) Math.floor(hider.at.getZ() + Math.sin(angle) * far);
            for (int up : new int[]{0, 1, -1, 2, -2}) {
                if (across(hider, x, hider.at.getBlockY() + up, z, random.nextBoolean())) return;
            }
        }
    }

    /** Puts one there when it is a narrow way. */
    private boolean across(Hider hider, int x, int y, int z, boolean alongX) {
        if (!isFree(x, y, z)) return false;
        int stepX = alongX ? 1 : 0, stepZ = alongX ? 0 : 1, back = 0, ahead = 0;
        while (back < WIDEST && isFree(x - stepX * (back + 1), y, z - stepZ * (back + 1))) back++;
        while (ahead < WIDEST && isFree(x + stepX * (ahead + 1), y, z + stepZ * (ahead + 1))) ahead++;
        int length = back + 1 + ahead, fromX = x - stepX * back, fromZ = z - stepZ * back;
        if (length > WIDEST || !isWall(fromX - stepX, y, fromZ - stepZ) || !isWall(fromX + stepX * length, y, fromZ + stepZ * length)) return false;
        // Somebody has to be able to walk through there
        if (!isFree(x + stepZ, y, z + stepX) || !isFree(x - stepZ, y, z - stepX)) return false;
        double startX = fromX + (alongX ? 0 : 0.5), startZ = fromZ + (alongX ? 0.5 : 0);
        Location at = new Location(mode.world(), startX, y + HIGH, startZ);
        if (hider.distance(at) < FROM || threads.stream().anyMatch(thread -> thread.middle().distance(at) < APART)) return false;
        BlockDisplay shown = mode.world().spawn(at, BlockDisplay.class, thread -> {
            thread.setBlock(Material.RED_CONCRETE.createBlockData());
            thread.setTransformation(new Transformation(new Vector3f(alongX ? 0 : (float) -THIN / 2, 0, alongX ? (float) -THIN / 2 : 0), new AxisAngle4f(),
                    new Vector3f(alongX ? length : (float) THIN, (float) THIN, alongX ? (float) THIN : length), new AxisAngle4f()));
            thread.setBrightness(new Display.Brightness(10, 10));
            thread.setPersistent(false);
            thread.addScoreboardTag(TAG);
        });
        threads.add(new Thread(alongX, startX, y, startZ, length, shown, stealth.age() + LASTS));
        return true;
    }

    /** Is there ground, and room for somebody on it? */
    private boolean isFree(int x, int y, int z) {
        return isEmpty(x, y, z) && isEmpty(x, y + 1, z) && isWall(x, y - 1, z);
    }

    private boolean isEmpty(int x, int y, int z) {
        BlockState state = stealth.land().state(x, y, z);
        return state != null && !state.blocksMotion() && !state.liquid();
    }

    private boolean isWall(int x, int y, int z) {
        Terrain land = stealth.land();
        BlockState state = land.state(x, y, z);
        return state != null && state.isCollisionShapeFullBlock(land.level, new BlockPos(x, y, z));
    }

    // ---- Who walks into them ----

    private void touch(Hider hider) {
        Location feet = hider.player.getLocation();
        for (Thread thread : threads) {
            if (!thread.isTouched(feet)) continue;
            Location middle = thread.middle();
            thread.shown.remove();
            threads.remove(thread);
            mode.noise(Text.THREAD, middle, 0);
            if (!mode.isFast()) mode.world().spawnParticle(Particle.BLOCK, middle, 12, 0.4, 0.05, 0.4, 0, Material.RED_CONCRETE.createBlockData());
            stealth.call(hider, Sense.THREADS, stealth.senses().range(Sense.THREADS), TELLS);
            mode.tip(hider.player, "A red thread. It has felt that. You can jump over them.");
            return;
        }
    }

    void clear() {
        threads.forEach(thread -> thread.shown.remove());
        threads.clear();
    }

    /** The middle of each of them. */
    List<Location> places() {
        return threads.stream().map(Thread::middle).toList();
    }
}
