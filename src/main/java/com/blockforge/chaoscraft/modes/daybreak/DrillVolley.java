package com.blockforge.chaoscraft.modes.daybreak;

import com.blockforge.chaoscraft.api.attack.AbstractAttack;
import com.blockforge.chaoscraft.modes.daybreak.SunHeat.Shade;
import org.bukkit.FireworkEffect;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.Firework;
import org.bukkit.entity.Player;
import org.bukkit.util.Vector;

import java.util.ArrayDeque;

/**
 * Rocket after rocket into the one block that keeps the sun off you. Repair it from inside in time, or
 * they come in through the hole.
 */
final class DrillVolley extends SunAttack {
    private static final double FAR = 40;

    private record Shot(Firework firework, int arrives) {}

    private final ArrayDeque<Shot> shots = new ArrayDeque<>();
    private Shade aim;
    /** The spot behind it they are aimed at. */
    private Location goal;
    private int fired;

    DrillVolley(DaybreakMode mode) {
        super(mode, "drill_volley", "Every rocket hits the same block. Repair it from inside: right-click it with the same kind of block.", 40);
        hurts(9, 20);
        config.defineOption("rockets", 16, 2, 80, "How many rockets");
        config.defineOption("gap-ticks", 9, 2, 100, "Ticks between two rockets");
        config.defineOption("warning-ticks", 30, 0, 200, "Ticks the block glows before the first");
        config.defineOption("block-heat", 0.12, 0.01, 1, "How much of the block's life one rocket burns away (1 = all of it)");
    }

    @Override
    public AbstractAttack newInstance() {
        return new DrillVolley(mode);
    }

    private Shade cover(Player player) {
        Location at = middle(player);
        return mode.heat().shade(at.getX(), at.getY(), at.getZ(), way());
    }

    @Override
    boolean possible(Player target) {
        Shade cover = cover(target);
        return cover != null && !cover.stuff().keeps() && cover.stuff().seconds() < Double.POSITIVE_INFINITY;
    }

    @Override
    protected void onSpawn(Location center) {
        Player target = getTargetPlayer();
        if (target == null || !possible(target)) {
            finish();
            return;
        }
        aim(cover(target), middle(target));
        play(face(), Sound.BLOCK_BEACON_POWER_SELECT, 1.2, 1.4);
    }

    private void aim(Shade cover, Location behind) {
        aim = cover;
        goal = behind;
    }

    /** Where on the sunny side of the block they hit. */
    private Location face() {
        return goal.clone().add(way().multiply(aim.far() + 0.15));
    }

    @Override
    protected void onTick(int ticks) {
        Player target = target();
        if (target == null || aim == null) return;
        int from = warning(get("warning-ticks"));
        if (ticks % 4 == 0 && fired < whole("rockets")) {
            Location face = face();
            world().spawnParticle(Particle.FLAME, face, 3, 0.25, 0.25, 0.25, 0.01);
            line(face, face.clone().add(way().multiply(5)), FIRE, 0.9f, 0.7);
        }
        if (ticks < from) return;
        if (fired < whole("rockets") && (ticks - from) % Math.max(2, whole("gap-ticks")) == 0) fire(ticks);
        while (!shots.isEmpty() && shots.peek().arrives <= ticks) arrive(shots.poll());
        if (fired >= whole("rockets") && shots.isEmpty()) finish();
    }

    private void fire(int now) {
        fired++;
        Location face = face(), from = sunward(face, FAR);
        double speed = speed(2.4), far = from.distance(face);
        Vector way = face.toVector().subtract(from.toVector()).normalize().multiply(speed);
        shots.add(new Shot(firework(from, way, FireworkEffect.Type.BURST), now + (int) Math.ceil(far / speed)));
        // Each a little higher than the last: it sounds like it is about to give way
        play(face, Sound.ENTITY_FIREWORK_ROCKET_SHOOT, 1.2, 0.6 + 0.8 * fired / whole("rockets"));
    }

    private void arrive(Shot shot) {
        Location face = face();
        if (shot.firework.isValid()) {
            shot.firework.teleport(face);
            shot.firework.detonate();
        }
        // A chest never breaks, but once it is hot enough the sun goes through it
        boolean there = mode.land().at(aim.x(), aim.y(), aim.z()) != null && !mode.heat().map().through(aim.x(), aim.y(), aim.z());
        if (there) {
            mode.heat().map().heat(aim.x(), aim.y(), aim.z(), get("block-heat"));
            play(face, Sound.BLOCK_ANVIL_LAND, 0.35, 1.6);
            return;
        }
        // The hole is there: on to the next layer behind it, or in
        Shade next = mode.heat().shade(goal.getX(), goal.getY(), goal.getZ(), way());
        if (next != null) {
            aim(next, goal);
            return;
        }
        play(goal, Sound.ENTITY_FIREWORK_ROCKET_BLAST, 1.4, 0.7);
        world().spawnParticle(Particle.EXPLOSION, goal, 2, 0.3, 0.3, 0.3, 0);
        for (Player player : players()) {
            if (middle(player).distance(goal) > 2.6) continue;
            hurt(player, "sat behind the wrong block");
            heat(player, 15);
        }
    }
}
