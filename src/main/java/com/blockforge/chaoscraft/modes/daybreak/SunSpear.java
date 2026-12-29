package com.blockforge.chaoscraft.modes.daybreak;

import com.blockforge.chaoscraft.api.attack.AbstractAttack;
import com.blockforge.chaoscraft.modes.daybreak.SunHeat.Shade;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.BlockDisplay;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Interaction;
import org.bukkit.entity.Player;
import org.bukkit.util.RayTraceResult;
import org.bukkit.util.Vector;

import java.util.ArrayList;
import java.util.List;

/**
 * A spear of light that sticks in your roof. It burns its way down block by block, until somebody goes
 * out and pulls it free. When it comes through it bursts inside.
 */
final class SunSpear extends SunAttack {
    private static final double FAR = 48;
    /** Ticks between two pulls that count. */
    private static final int PULL = 8;

    private final List<BlockDisplay> parts = new ArrayList<>();
    private Vector way;
    private Location goal, tip;
    private double flown;
    private boolean stuck;
    private int stuckAt;
    private int pulled;
    private int lastPull = -PULL;
    private Interaction handle;

    SunSpear(DaybreakMode mode) {
        super(mode, "sun_spear", "It sticks in the roof and burns through. Go out and pull it free: click it a few times.", 45);
        hurts(16, 35);
        config.defineOption("pulls", 4, 1, 40, "Pulls to get it out");
        config.defineOption("seconds", 30, 5, 200, "It burns out by itself after (seconds)");
        config.defineOption("warning-ticks", 25, 0, 200, "Ticks before it is thrown");
        config.defineOption("block-heat", 0.11, 0.01, 1, "How much of a block's life it burns away each second (1 = all of it)");
        config.defineOption("blast", 4, 0.5, 12, "Width of its burst inside (blocks from its middle)");
        config.defineOption("pull-heat", 7, 0, 100, "Heat for who pulls at it, each time (full at 100)");
    }

    @Override
    public AbstractAttack newInstance() {
        return new SunSpear(mode);
    }

    @Override
    protected void onSpawn(Location center) {
        Player target = getTargetPlayer();
        if (target == null) return;
        way = way();
        Location middle = middle(target);
        Shade shade = mode.heat().shade(middle.getX(), middle.getY(), middle.getZ(), way);
        if (shade != null) {
            goal = middle.clone().add(way.clone().multiply(shade.far()));
        } else {
            // Nothing over them: it goes into the ground where they stand
            RayTraceResult hit = block(middle, way.clone().multiply(-1), 12);
            goal = hit == null ? target.getLocation() : hit.getHitPosition().toLocation(world());
        }
        play(goal, Sound.ITEM_TRIDENT_RETURN, 2, 0.5);
    }

    @Override
    protected void onTick(int ticks) {
        if (goal == null) {
            finish();
            return;
        }
        int from = warning(get("warning-ticks"));
        if (ticks < from) {
            if (ticks % 3 == 0) line(goal, goal.clone().add(way.clone().multiply(18)), GOLD, 0.8f, 0.9);
            return;
        }
        if (parts.isEmpty()) throwIt();
        if (!stuck) fly(ticks);
        else burn(ticks);
    }

    private void throwIt() {
        tip = sunward(goal, FAR);
        flown = 0;
        parts.add(show(tip, Material.SHROOMLIGHT, rod(way, -0.35, 1.1, 0.34), 2));
        parts.add(show(tip, Material.GOLD_BLOCK, rod(way, 0.7, 4.2, 0.17), 2));
        parts.add(show(tip, Material.RAW_COPPER_BLOCK, rod(way, 0.65, 0.22, 0.5), 2));
        parts.add(show(tip, Material.RAW_GOLD_BLOCK, rod(way, 3.0, 0.16, 0.36), 2));
        parts.add(show(tip, Material.ORANGE_STAINED_GLASS, rod(way, -0.5, 5.6, 0.62), 2));
        play(goal, Sound.ITEM_TRIDENT_THUNDER, 1.4, 1.4);
    }

    private void fly(int ticks) {
        double speed = speed(2.6), left = tip.distance(goal);
        boolean there = left <= speed || flown > FAR * 2;
        tip = there ? goal.clone() : tip.subtract(way.clone().multiply(speed));
        flown += speed;
        move();
        world().spawnParticle(Particle.FLAME, tip, 4, 0.1, 0.1, 0.1, 0.02);
        if (!there) return;
        stuck = true;
        stuckAt = ticks;
        handle = handle(grip(), 1.5, 2);
        play(tip, Sound.ITEM_TRIDENT_HIT_GROUND, 2, 0.6);
        play(tip, Sound.BLOCK_ANVIL_LAND, 0.8, 0.6);
        world().spawnParticle(Particle.LAVA, tip, 14, 0.3, 0.3, 0.3, 0);
        for (Player player : players()) {
            if (middle(player).distance(tip) < 1.6 && reaches(tip.clone().add(way.clone().multiply(0.3)), middle(player))) hurt(player, "was pinned down by the sun");
        }
    }

    private void move() {
        for (BlockDisplay part : parts) part.teleport(tip);
        if (handle != null) handle.teleport(grip());
    }

    /** Where players take hold of it. */
    private Location grip() {
        return tip.clone().add(way.clone().multiply(2.4)).subtract(0, 1, 0);
    }

    private void burn(int ticks) {
        if (ticks - stuckAt > get("seconds") * 20) {
            play(tip, Sound.BLOCK_FIRE_EXTINGUISH, 1.2, 0.7);
            world().spawnParticle(Particle.LARGE_SMOKE, tip, 20, 0.3, 0.5, 0.3, 0.02);
            finish();
            return;
        }
        if (ticks % 5 == 0) {
            world().spawnParticle(Particle.SMALL_FLAME, tip.clone().add(way.clone().multiply(1.5)), 5, 0.3, 0.6, 0.3, 0.01);
        }
        if (ticks % 40 == 0) play(tip, Sound.BLOCK_FURNACE_FIRE_CRACKLE, 1.6, 0.6);
        if (ticks % 10 != 0) return;
        double share = get("block-heat") / 2;
        // The block the point is in, and a little less for those around it. What is behind it has its turn when it is gone
        Location in = tip.clone().subtract(way.clone().multiply(0.3));
        int x = in.getBlockX(), y = in.getBlockY(), z = in.getBlockZ();
        boolean solid = !in.getBlock().isPassable();
        if (solid) {
            for (int dx = -1; dx <= 1; dx++) {
                for (int dy = -1; dy <= 1; dy++) {
                    for (int dz = -1; dz <= 1; dz++) {
                        int steps = Math.abs(dx) + Math.abs(dy) + Math.abs(dz);
                        if (steps < 2 && dx * way.getX() + dy * way.getY() + dz * way.getZ() > -0.5) mode.heat().map().heat(x + dx, y + dy, z + dz, steps == 0 ? share : share * 0.45);
                    }
                }
            }
            return;
        }
        RayTraceResult below = block(in, way.clone().multiply(-1), 24);
        double gap = below == null ? 24 : below.getHitPosition().distance(in.toVector());
        tip = below == null ? in : below.getHitPosition().toLocation(world());
        move();
        if (gap < 1.2) {
            play(tip, Sound.BLOCK_ANVIL_LAND, 0.6, 0.5);
        } else {
            burst();
        }
    }

    private void burst() {
        double wide = get("blast");
        play(tip, Sound.ENTITY_GENERIC_EXPLODE, 1.6, 0.8);
        world().spawnParticle(Particle.FLASH, tip, 1, 0, 0, 0, 0, WHITE);
        world().spawnParticle(Particle.FLAME, tip, 80, wide * 0.4, 0.8, wide * 0.4, 0.05);
        Location from = tip.clone().add(0, 0.6, 0);
        for (Player player : players()) {
            double far = middle(player).distance(from);
            if (far > wide || !clear(from, middle(player))) continue;
            hurt(player, 1 - 0.5 * far / wide, "left a spear of light in the roof");
            heat(player, 30);
        }
        finish();
    }

    @Override
    boolean touched(Player player, Entity entity) {
        if (handle == null || !entity.equals(handle)) return false;
        if (getTicksAlive() - lastPull < PULL) return true;
        lastPull = getTicksAlive();
        pulled++;
        heat(player, get("pull-heat"));
        tip.add(way.clone().multiply(0.3));
        move();
        play(tip, Sound.ITEM_TRIDENT_HIT, 1.2, 0.6 + 0.5 * pulled / whole("pulls"));
        world().spawnParticle(Particle.CRIT, tip, 12, 0.3, 0.3, 0.3, 0.2);
        if (pulled < whole("pulls")) return true;
        play(tip, Sound.ITEM_TRIDENT_RETURN, 2, 1.2);
        world().spawnParticle(Particle.END_ROD, tip.clone().add(way.clone().multiply(2)), 30, 0.3, 1, 0.3, 0.1);
        finish();
        return true;
    }
}
