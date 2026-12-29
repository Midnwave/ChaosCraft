package com.blockforge.chaoscraft.modes.daybreak;

import com.blockforge.chaoscraft.api.attack.AbstractAttack;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.BlockDisplay;
import org.bukkit.entity.Player;
import org.bukkit.util.Transformation;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/** A wave of magma from the side of the sun. It eats every block in its way, and each one takes some of its strength. */
final class MagmaWave extends FireAttack {
    /** So wide is each piece of the wave, which goes its own way over the land. */
    private static final int LANE = 2;

    private static final class Lane {
        private BlockDisplay crest;
        private int z, y;
        private double strength;
    }

    private final List<Lane> lanes = new ArrayList<>();
    private final Set<UUID> hit = new HashSet<>();
    private double from, side;
    private int done;

    MagmaWave(DaybreakMode mode) {
        super(mode, "magma_wave", "A wave of magma eats everything in its way and gets weaker with each block. Get something thick between it and you.", 60);
        hurts(28, 50);
        config.defineOption("width", 26, 4, 60, "How wide it is (blocks)");
        config.defineOption("height", 3, 1, 8, "How high it is (blocks)");
        config.defineOption("begins", 28, 6, 60, "How far away it begins (blocks)");
        config.defineOption("speed", 6, 1, 30, "How fast it comes (blocks a second)");
        config.defineOption("strength", 130, 1, 5000, "What each part of it can eat, in seconds of full sun (stone costs 15 a block, obsidian 75)");
        config.defineOption("heat", 40, 0, 100, "Heat for who is in it (full at 100)");
    }

    @Override
    public AbstractAttack newInstance() {
        return new MagmaWave(mode);
    }

    @Override
    protected void onSpawn(Location center) {
        side = way().getX() >= 0 ? 1 : -1;
        from = center.getX() + side * get("begins");
        int count = Math.max(1, whole("width") / LANE);
        for (int i = 0; i < count; i++) {
            Lane lane = new Lane();
            lane.z = center.getBlockZ() + (i - count / 2) * LANE;
            Location on = ground(from, lane.z + LANE / 2.0);
            if (on == null) continue;
            lane.y = on.getBlockY();
            lane.strength = get("strength");
            lane.crest = show(at(lane, 0), Material.MAGMA_BLOCK, crest(0.2), 3);
            lanes.add(lane);
        }
        play(center, Sound.ENTITY_ELDER_GUARDIAN_CURSE, 1.6, 0.5);
    }

    private Location at(Lane lane, double gone) {
        return new Location(world(), from - side * gone, lane.y, lane.z + LANE / 2.0);
    }

    private Transformation crest(double share) {
        float high = (float) (get("height") * share);
        return new Transformation(new Vector3f(-0.8f, 0, -LANE / 2f), new Quaternionf(), new Vector3f(1.6f, high, LANE), new Quaternionf());
    }

    @Override
    protected void run(int ticks) {
        Player target = target();
        if (target == null) return;
        int waits = warning(36);
        if (ticks == 2) for (Lane lane : lanes) reshape(lane.crest, crest(1), waits);
        double step = speed(get("speed")) / 20, gone = Math.max(0, ticks - waits) * step;
        for (; done < gone; done++) {
            int x = (int) Math.floor(from - side * (done + 1));
            lanes.removeIf(lane -> !eat(lane, x));
        }
        for (Iterator<Lane> all = lanes.iterator(); all.hasNext(); ) {
            Lane lane = all.next();
            Location now = at(lane, gone);
            if (ticks % 2 == 0) lane.crest.teleport(now);
            if (ticks % 8 == 0 && ticks > waits + 8) reshape(lane.crest, crest(0.35 + 0.65 * lane.strength / get("strength") + random(0, 0.15)), 8);
            Location top = now.clone().add(0, get("height") * 0.9, 0);
            world().spawnParticle(Particle.FLAME, top, 2, 0.4, 0.2, 0.8, 0.02);
            if (ticks % 6 == 0) world().spawnParticle(Particle.LAVA, top, 1, 0.3, 0.1, 0.8, 0);
        }
        if (ticks % 10 == 0 && !lanes.isEmpty()) play(at(lanes.get(lanes.size() / 2), gone), Sound.BLOCK_LAVA_AMBIENT, 3, 0.5);
        catchPlayers(target, gone, step);
        if (!lanes.isEmpty() && gone < 2 * get("begins")) return;
        lanes.forEach(lane -> drop(lane.crest));
        lanes.clear();
        over();
    }

    /** Eats its way into the next slice of the land. @return whether anything is left of this part */
    private boolean eat(Lane lane, int x) {
        Land land = mode.land();
        int high = whole("height");
        for (int z = lane.z; z < lane.z + LANE; z++) {
            // A step of one block it just rolls over
            boolean step = land.at(x, lane.y, z) != null && land.at(x, lane.y + 1, z) == null && land.at(x, lane.y + 2, z) == null;
            if (step) {
                lane.y++;
                continue;
            }
            for (int up = 0; up < high; up++) {
                var stuff = land.at(x, lane.y + up, z);
                if (stuff == null) continue;
                lane.strength -= Math.min(1e6, stuff.seconds());
                if (lane.strength <= 0) {
                    Location at = new Location(world(), x + 0.5, lane.y + 0.5, z + 0.5);
                    world().spawnParticle(Particle.LARGE_SMOKE, at, 12, 0.4, 0.8, 0.8, 0.02);
                    play(at, Sound.BLOCK_LAVA_EXTINGUISH, 1, 0.6);
                    drop(lane.crest);
                    return false;
                }
                melt(x, lane.y + up, z, 1e6);
            }
        }
        for (int fall = 0; fall < 3 && land.at(x, lane.y - 1, lane.z) == null && land.at(x, lane.y - 1, lane.z + LANE - 1) == null; fall++) lane.y--;
        // The top of the land goes with it
        melt(x, lane.y - 1, lane.z + (int) random(0, LANE), 12);
        return true;
    }

    private void catchPlayers(Player target, double gone, double step) {
        for (Player player : near(target)) {
            Location feet = player.getLocation();
            for (Lane lane : lanes) {
                if (feet.getZ() < lane.z - 0.3 || feet.getZ() > lane.z + LANE + 0.3 || Math.abs(feet.getX() - (from - side * gone)) > 1.1 + step
                        || feet.getY() < lane.y - 1.5 || feet.getY() > lane.y + get("height")
                        // From a little behind its front, where it has eaten everything
                        || !reaches(at(lane, gone - 0.6).add(0, Math.clamp(feet.getY() + 1 - lane.y, 0.5, get("height")), 0), middle(player))
                        || !hit.add(player.getUniqueId())) continue;
                hurt(player, "was swallowed by a wave of magma");
                heat(player, get("heat"));
                break;
            }
        }
    }
}
