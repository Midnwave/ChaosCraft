package com.blockforge.chaoscraft.modes.daybreak;

import com.blockforge.chaoscraft.api.attack.AbstractAttack;
import com.blockforge.chaoscraft.modes.daybreak.SunHeat.Shade;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.BlockDisplay;
import org.bukkit.entity.Player;
import org.bukkit.util.Vector;
import org.joml.Quaternionf;

import java.util.concurrent.ThreadLocalRandom;

/** A second, smaller sun comes up on the other side. Shade against one of them is no shade against both. */
final class SecondSun extends SunAttack {
    private static final double FAR = 26;
    private static final int GLIDE = 3;

    private BlockDisplay core, glow;
    /** The way to it. Like that of the real one it never has a z. */
    private Vector other;

    SecondSun(DaybreakMode mode) {
        super(mode, "second_sun", "A second sun burns from the other side. Get something solid on that side too, or change places.", 60);
        hurts(3, 7);
        config.defineOption("seconds", 14, 3, 110, "How long it shines (seconds)");
        config.defineOption("warning-ticks", 50, 0, 200, "Ticks it takes to come up");
        config.defineOption("heat", 30, 0, 200, "Heat for who is in its light, each second (full at 100)");
        config.defineOption("block-heat", 0.07, 0, 1, "How much of a block's life it burns away each second (1 = all of it)");
        config.defineOption("size", 3.2, 0.5, 10, "How big it is (blocks)");
    }

    @Override
    public AbstractAttack newInstance() {
        return new SecondSun(mode);
    }

    /** The other side from the sun, never right above: at noon it stands to one side. */
    static Vector opposite(Vector sun) {
        double side = sun.getX() > 0 ? -1 : 1;
        return new Vector(side * Math.max(0.65, Math.abs(sun.getX())), Math.max(0.4, sun.getY()), 0).normalize();
    }

    @Override
    protected void onSpawn(Location center) {
        Player target = getTargetPlayer();
        if (target == null) return;
        other = opposite(way());
        play(target.getLocation(), Sound.BLOCK_BEACON_ACTIVATE, 1.4, 1.4);
        play(target.getLocation(), Sound.ENTITY_BLAZE_AMBIENT, 1.2, 0.6);
    }

    @Override
    protected void onTick(int ticks) {
        Player target = target();
        if (target == null || other == null) return;
        int from = warning(get("warning-ticks"));
        if (ticks >= from + get("seconds") * 20) {
            play(target.getLocation(), Sound.BLOCK_BEACON_DEACTIVATE, 1.4, 1.4);
            finish();
            return;
        }
        hang(target, ticks, Math.min(1, (ticks + 1.0) / Math.max(1, from)));
        if (ticks < from || ticks % 10 != 0) return;
        for (Player player : near(target)) {
            Location at = middle(player);
            double light = mode.heat().light(at.getX(), at.getY(), at.getZ(), other, 0.6);
            if (light <= 0) continue;
            line(at, at.clone().add(other.clone().multiply(5)), GOLD, 1.1f, 0.5);
            heat(player, get("heat") / 2 * light);
            if (ticks % 20 == 0) hurt(player, light, "forgot about the second sun");
        }
        double share = get("block-heat") / 2;
        if (share <= 0) return;
        Location at = middle(target);
        ThreadLocalRandom random = ThreadLocalRandom.current();
        for (int i = 0; i < 12; i++) {
            Shade shade = mode.heat().shade(at.getX() + random.nextDouble(-5, 5), at.getY() + random.nextDouble(-1, 2),
                    at.getZ() + random.nextDouble(-5, 5), other);
            if (shade != null) mode.heat().map().heat(shade.x(), shade.y(), shade.z(), share);
        }
    }

    /** Keeps it in its place in the sky, from under the horizon up. */
    private void hang(Player target, int ticks, double risen) {
        Location at = middle(target).add(other.clone().multiply(FAR)).subtract(0, (1 - risen) * 10, 0);
        if (!at.isChunkLoaded()) return;
        double size = get("size") * (0.4 + 0.6 * risen);
        if (core == null) {
            core = show(at, Material.SHROOMLIGHT, cube(size, turn(ticks, 1)), GLIDE);
            glow = show(at, Material.ORANGE_STAINED_GLASS, cube(size * 1.4, turn(ticks, -1)), GLIDE);
        } else if (ticks % 2 == 0) {
            core.teleport(at);
            glow.teleport(at);
        }
        if (ticks % 10 == 0) {
            reshape(core, cube(size, turn(ticks + 10, 1)), 10);
            reshape(glow, cube(size * 1.4, turn(ticks + 10, -1)), 10);
        }
        if (ticks % 4 == 0) world().spawnParticle(Particle.FLAME, at, 4, size / 2, size / 2, size / 2, 0.03);
    }

    private static Quaternionf turn(int ticks, int side) {
        return new Quaternionf().rotationYXZ(side * ticks * 0.03f, 0.6f, side * ticks * 0.02f);
    }
}
