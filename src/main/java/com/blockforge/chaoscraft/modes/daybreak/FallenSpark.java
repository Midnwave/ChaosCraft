package com.blockforge.chaoscraft.modes.daybreak;

import com.blockforge.chaoscraft.api.attack.AbstractAttack;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.BlockDisplay;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Interaction;
import org.bukkit.entity.Player;
import org.bukkit.util.Vector;
import org.joml.Quaternionf;

import java.util.concurrent.ThreadLocalRandom;

/**
 * A piece falls off the sun and rolls after you, over the ground and up onto your roof. Whoever is within
 * its ring is burned again and again, and so is what it lies on. Every hit knocks it away and makes it smaller.
 */
final class FallenSpark extends SunAttack {
    private static final int FALLS = 24, GLIDE = 3;
    /** How much of a push is left after each tick. */
    private static final double SLOWS = 0.82;

    private BlockDisplay core, shell;
    private Interaction handle;
    private Location from, lands, at;
    private Vector push = new Vector();
    private double rolled;
    private int hits;

    FallenSpark(DaybreakMode mode) {
        super(mode, "fallen_spark", "A piece of the sun rolls after you and burns all within its ring. Hit it to knock it away until it is out.", 50);
        hurts(3, 7);
        config.defineOption("radius", 4.5, 1, 16, "It burns within this many blocks");
        config.defineOption("every-ticks", 10, 1, 200, "It burns every so many ticks (20 = once a second)");
        config.defineOption("seconds", 26, 5, 110, "It goes out by itself after (seconds)");
        config.defineOption("speed", 2, 0, 10, "How fast it rolls (blocks a second; players walk 4.3)");
        config.defineOption("hits", 6, 1, 60, "Hits to put it out");
        config.defineOption("knock", 5, 0, 20, "How far one hit knocks it away (blocks)");
        config.defineOption("heat", 10, 0, 100, "Heat for who is within its ring, each time (full at 100)");
        config.defineOption("block-heat", 0.1, 0, 2, "How much of the life of the blocks under it burns away each second (1 = all of it)");
    }

    @Override
    public AbstractAttack newInstance() {
        return new FallenSpark(mode);
    }

    @Override
    boolean possible(Player target) {
        return lands(target) != null;
    }

    private Location lands(Player target) {
        Location near = target.getLocation();
        double first = ThreadLocalRandom.current().nextDouble(2 * Math.PI);
        for (int i = 0; i < 8; i++) {
            double angle = first + i * Math.PI / 4;
            Location spot = ground(near.getX() + Math.cos(angle) * 8, near.getZ() + Math.sin(angle) * 8);
            if (spot != null && Math.abs(spot.getY() - near.getY()) < 12) return spot;
        }
        return null;
    }

    private double size() {
        return 1.1 * (1 - 0.55 * hits / Math.max(1, whole("hits")));
    }

    @Override
    protected void onSpawn(Location center) {
        Player target = getTargetPlayer();
        lands = target == null ? null : lands(target);
        if (lands == null) {
            finish();
            return;
        }
        lands.add(0, 0.55, 0);
        from = sunward(lands, 34);
        at = from.clone();
        core = show(at, Material.SHROOMLIGHT, cube(1.1, new Quaternionf()), GLIDE);
        shell = show(at, Material.ORANGE_STAINED_GLASS, cube(1.4, new Quaternionf()), GLIDE);
        play(lands, Sound.ENTITY_BLAZE_SHOOT, 1.6, 0.5);
    }

    @Override
    protected void onTick(int ticks) {
        Player target = target();
        if (target == null || lands == null) return;
        if (ticks <= FALLS) {
            at = from.clone().add(lands.toVector().subtract(from.toVector()).multiply((double) ticks / FALLS));
            world().spawnParticle(Particle.FLAME, at, 4, 0.2, 0.2, 0.2, 0.02);
            if (ticks % 4 == 0) ring(lands.clone().subtract(0, 0.5, 0), get("radius"), FIRE, 1);
            if (ticks == FALLS) land();
        } else {
            roll(target);
        }
        if (ticks % 2 == 0) {
            core.teleport(at);
            shell.teleport(at);
            if (handle != null) handle.teleport(at.clone().subtract(0, 0.75, 0));
        }
        if (ticks % 4 == 0) {
            Quaternionf turn = new Quaternionf().rotationXYZ((float) rolled, (float) (rolled * 0.4), (float) (rolled * 0.7));
            reshape(core, cube(size(), turn), 4);
            reshape(shell, cube(size() * 1.3, turn), 4);
        }
        if (ticks <= FALLS) return;
        if (ticks > FALLS + get("seconds") * 20) {
            goesOut();
            return;
        }
        burn(target, ticks);
    }

    private void land() {
        handle = handle(at.clone().subtract(0, 0.75, 0), 1.7, 1.7);
        play(at, Sound.ENTITY_GENERIC_EXPLODE, 1, 1.3);
        world().spawnParticle(Particle.LAVA, at, 16, 0.4, 0.2, 0.4, 0);
    }

    private void roll(Player target) {
        Vector move = push.clone();
        push.multiply(SLOWS);
        if (move.length() < 0.08) {
            Vector to = target.getLocation().toVector().subtract(at.toVector()).setY(0);
            double step = Math.min(to.length(), speed(get("speed")) / 20);
            move = to.lengthSquared() < 0.01 ? new Vector() : to.normalize().multiply(step);
        }
        Location next = ground(at.getX() + move.getX(), at.getZ() + move.getZ());
        if (next == null) return;
        double y = next.getY() + size() / 2;
        at.add(move.getX(), Math.clamp(y - at.getY(), -0.5, 0.5), move.getZ());
        rolled += move.length() * 1.6 + 0.02;
    }

    private void burn(Player target, int ticks) {
        double radius = get("radius");
        if (ticks % 3 == 0) world().spawnParticle(Particle.FLAME, at, 2, 0.3, 0.3, 0.3, 0.02);
        if (ticks % 8 == 0) ring(at.clone().subtract(0, 0.45, 0), radius, FIRE, 1);
        if (ticks % 25 == 0) play(at, Sound.BLOCK_FIRE_AMBIENT, 1.6, 0.7);
        double share = get("block-heat") / 2;
        if (share > 0 && ticks % 10 == 0) {
            int x = at.getBlockX(), y = (int) Math.floor(at.getY() - size() / 2 - 0.3), z = at.getBlockZ();
            for (int[] spot : new int[][]{{0, 0}, {1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
                mode.heat().map().heat(x + spot[0], y, z + spot[1], spot[0] == 0 && spot[1] == 0 ? share : share * 0.6);
            }
        }
        if (ticks % Math.max(1, whole("every-ticks")) != 0) return;
        for (Player player : near(target)) {
            Location body = middle(player);
            if (body.distance(at) > radius || !clear(at.clone().add(0, 0.3, 0), body)) continue;
            hurt(player, "was burned by a piece of the sun");
            heat(player, get("heat"));
        }
    }

    @Override
    boolean touched(Player player, Entity entity) {
        if (handle == null || !entity.equals(handle)) return false;
        hits++;
        play(at, Sound.BLOCK_BASALT_BREAK, 1.4, 0.7);
        play(at, Sound.ENTITY_BLAZE_HURT, 0.7, 1.5);
        world().spawnParticle(Particle.LAVA, at, 6, 0.3, 0.3, 0.3, 0);
        Vector away = at.toVector().subtract(player.getLocation().toVector()).setY(0);
        if (away.lengthSquared() < 0.01) away = new Vector(1, 0, 0);
        // All the steps it still makes add up to this
        push = away.normalize().multiply(get("knock") * (1 - SLOWS));
        if (hits >= whole("hits")) goesOut();
        return true;
    }

    private void goesOut() {
        play(at, Sound.BLOCK_FIRE_EXTINGUISH, 1.2, 0.7);
        world().spawnParticle(Particle.LARGE_SMOKE, at, 20, 0.3, 0.3, 0.3, 0.02);
        finish();
    }
}
