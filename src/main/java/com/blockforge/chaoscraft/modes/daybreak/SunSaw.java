package com.blockforge.chaoscraft.modes.daybreak;

import com.blockforge.chaoscraft.api.attack.AbstractAttack;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.BlockDisplay;
import org.bukkit.entity.Player;
import org.bukkit.util.Transformation;
import org.bukkit.util.Vector;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/**
 * A burning disc that cuts through houses and hills at the height of your chest, there and back again. It only goes on
 * when what is in its way has given in, and too much of it wears the saw out.
 */
final class SunSaw extends FireAttack {
    private static final double THICK = 0.35;
    /** So near to its edge a block does not hold it up any more. */
    private static final double EDGE = 0.6;

    private final Set<UUID> cut = new HashSet<>();
    private BlockDisplay disc, rim;
    private Location at;
    private Vector way;
    private int pass, flown, waits = 1, held;
    private double gone;

    SunSaw(DaybreakMode mode) {
        super(mode, "sun_saw", "A burning saw cuts through everything at the height of your chest, and hard walls hold it up. Get into a hole one block deep, or up on something.", 50);
        hurts(20, 36);
        config.defineOption("passes", 3, 1, 12, "How often it comes past");
        config.defineOption("width", 3, 0.5, 10, "How wide it is (blocks from its middle)");
        config.defineOption("speed", 0.85, 0.1, 4, "How fast it flies (blocks a tick)");
        config.defineOption("reach", 28, 6, 60, "How far off it begins and ends (blocks)");
        config.defineOption("power", 60, 0, 2000, "What it does to blocks, in seconds of full sun at once (stone lasts 15, obsidian 75)");
        config.defineOption("warning-ticks", 34, 0, 200, "Ticks its line is shown before it comes");
        config.defineOption("holds-ticks", 50, 1, 600, "It goes out when walls have held it up for so many ticks in one pass");
        config.defineOption("heat", 15, 0, 100, "Heat for who is hit (full at 100)");
    }

    @Override
    public AbstractAttack newInstance() {
        return new SunSaw(mode);
    }

    @Override
    protected void onSpawn(Location center) {
        // It is aimed with every pass
    }

    @Override
    protected void run(int ticks) {
        Player target = target();
        if (target == null) return;
        if (way == null) {
            if (ticks < waits) return;
            aim(target);
        }
        double far = 2 * get("reach"), speed = speed(get("speed"));
        int from = warning(get("warning-ticks"));
        if (flown++ < from) {
            if (flown % 5 == 1) line(at, at.clone().add(way.clone().multiply(far)), FIRE, 1.4f, 1.2);
            return;
        }
        boolean stuck = cut(target, speed);
        if (stuck) {
            held++;
            if (ticks % 3 == 0) world().spawnParticle(Particle.CRIT, at.clone().add(way.clone().multiply(get("width"))), 14, 0.6, 0.2, 0.6, 0.3);
        } else {
            at.add(way.clone().multiply(speed));
            gone += speed;
        }
        turn(ticks);
        if (gone < far && at.isChunkLoaded() && held < get("holds-ticks")) return;
        if (gone < far) {
            burst(at, 1.5);
            play(at, Sound.ENTITY_ITEM_BREAK, 2, 0.5);
        }
        way = null;
        waits = ticks + 12;
        if (++pass < whole("passes")) return;
        drop(disc);
        drop(rim);
        over();
    }

    /** The first comes from the sun, the next from the side where the last one went. */
    private void aim(Player target) {
        double angle = pass == 0 ? (way().getX() >= 0 ? Math.PI : 0) + random(-0.5, 0.5) : random(0, 2 * Math.PI);
        way = new Vector(Math.cos(angle), 0, Math.sin(angle));
        Location feet = target.getLocation();
        at = feet.clone().subtract(way.clone().multiply(get("reach")));
        at.setY(feet.getBlockY() + 1.15);
        flown = held = 0;
        gone = 0;
        cut.clear();
        play(feet, Sound.ITEM_TRIDENT_RIPTIDE_3, 1.8, 0.5);
        if (disc == null) {
            disc = show(at, Material.MAGMA_BLOCK, plate(0), 2);
            rim = show(at, Material.SHROOMLIGHT, plate(0.8), 2);
        }
        disc.teleport(at);
        rim.teleport(at);
    }

    private Transformation plate(double turned) {
        float wide = (float) (get("width") * 1.5), high = (float) THICK;
        Quaternionf turn = new Quaternionf().rotationY((float) turned);
        return new Transformation(turn.transform(new Vector3f(-wide / 2, -high / 2, -wide / 2)), turn, new Vector3f(wide, high, wide), new Quaternionf());
    }

    private void turn(int ticks) {
        disc.teleport(at);
        rim.teleport(at);
        if (ticks % 2 == 0) {
            reshape(disc, plate(ticks * 0.45), 2);
            reshape(rim, plate(ticks * 0.45 + 0.8), 2);
        }
        double wide = get("width");
        world().spawnParticle(Particle.FLAME, at, 8, wide * 0.6, 0.05, wide * 0.6, 0.04);
        if (ticks % 3 == 0) world().spawnParticle(Particle.LAVA, at, 2, wide * 0.5, 0, wide * 0.5, 0);
        if (ticks % 5 == 0) play(at, Sound.UI_STONECUTTER_TAKE_RESULT, 2.5, 0.5);
    }

    /** @return whether something still stands in its way */
    private boolean cut(Player target, double speed) {
        double wide = get("width");
        boolean stuck = false;
        int y = at.getBlockY(), out = (int) Math.ceil(wide);
        for (int x = at.getBlockX() - out; x <= at.getBlockX() + out; x++) {
            for (int z = at.getBlockZ() - out; z <= at.getBlockZ() + out; z++) {
                double far = Math.hypot(x + 0.5 - at.getX(), z + 0.5 - at.getZ());
                if (far > wide) continue;
                melt(x, y, z, get("power") * speed / (2 * wide));
                // A chest never breaks, but it glows and lets it through in the end
                stuck |= wallsHold() && far < wide - EDGE && mode.land().at(x, y, z) != null && !mode.heat().map().through(x, y, z);
            }
        }
        for (Player player : near(target)) {
            Location feet = player.getLocation();
            if (flat(feet, at) > wide + 0.3 || feet.getY() > at.getY() + 0.2 || feet.getY() + player.getHeight() < at.getY() - 0.2
                    || !reaches(at, middle(player)) || !cut.add(player.getUniqueId())) continue;
            hurt(player, "was sawn in half by the sun");
            heat(player, get("heat"));
        }
        return stuck;
    }
}
