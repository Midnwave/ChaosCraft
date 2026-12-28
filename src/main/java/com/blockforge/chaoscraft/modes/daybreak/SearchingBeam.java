package com.blockforge.chaoscraft.modes.daybreak;

import com.blockforge.chaoscraft.api.attack.AbstractAttack;
import com.blockforge.chaoscraft.modes.daybreak.SunHeat.Shade;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.BlockDisplay;
import org.bukkit.entity.Player;
import org.bukkit.util.RayTraceResult;
import org.bukkit.util.Vector;

import java.util.concurrent.ThreadLocalRandom;

/** A beam from the sun that sweeps over your shelter from side to side and shines in through every hole. */
final class SearchingBeam extends SunAttack {
    private static final double SWEEP = 13;
    private static final double LONG = 60;
    private static final int GLIDE = 3;

    private BlockDisplay core, glow;
    /** The beam as the sun sees it: across its way, and to the south. */
    private double p, z;
    private double centre;
    private double side;
    private int turn;
    private int passes;

    SearchingBeam(DaybreakMode mode) {
        super(mode, "searching_beam", "It shines in through holes. Close them, or step out of its light as it comes by.", 30);
        hurts(5, 11);
        config.defineOption("passes", 3, 1, 12, "How many times it comes by");
        config.defineOption("speed", 3.6, 0.5, 15, "How fast it sweeps (blocks a second)");
        config.defineOption("width", 2.4, 0.5, 8, "Width of the beam (blocks from its middle)");
        config.defineOption("heat", 14, 0, 100, "Heat for who is in it, twice a second (full at 100)");
        config.defineOption("block-heat", 0.05, 0, 1, "How much of a block's life it burns away each second (1 = all of it)");
    }

    @Override
    public AbstractAttack newInstance() {
        return new SearchingBeam(mode);
    }

    private static double across(Location at, Vector way) {
        return at.getX() * way.getY() - at.getY() * way.getX();
    }

    @Override
    protected void onSpawn(Location center) {
        Player target = getTargetPlayer();
        if (target == null) return;
        turn = ThreadLocalRandom.current().nextBoolean() ? 1 : -1;
        side = -turn * SWEEP;
        centre = middle(target).getZ();
        p = across(middle(target), way());
        z = centre + side;
        play(target.getLocation(), Sound.BLOCK_BEACON_ACTIVATE, 1.6, 0.5);
    }

    @Override
    protected void onTick(int ticks) {
        Player target = target();
        if (target == null) return;
        Vector way = way();
        side += turn * speed(get("speed")) / 20;
        if (Math.abs(side) > SWEEP && Math.signum(side) == turn) {
            turn = -turn;
            play(target.getLocation(), Sound.BLOCK_BEACON_AMBIENT, 1.8, 0.6);
            if (++passes >= whole("passes")) {
                finish();
                return;
            }
        }
        // The middle of the sweep goes along with whoever walks off
        Location middle = middle(target);
        centre += Math.clamp(middle.getZ() - centre, -0.17, 0.17);
        p += Math.clamp(across(middle, way) - p, -0.2, 0.2);
        z = centre + side;

        Location start = place(middle.getY(), way).add(way.clone().multiply(LONG * 0.75));
        if (!start.isChunkLoaded()) return;
        RayTraceResult hit = block(start, way.clone().multiply(-1), LONG * 1.5);
        Location end = hit == null ? place(middle.getY(), way) : hit.getHitPosition().toLocation(world());
        double width = get("width");
        if (core == null) {
            core = show(end, Material.WHITE_STAINED_GLASS, rod(way, 0, LONG, width * 0.55), GLIDE);
            glow = show(end, Material.ORANGE_STAINED_GLASS, rod(way, 0, LONG, width * 1.5), GLIDE);
        } else if (ticks % 2 == 0) {
            core.teleport(end);
            glow.teleport(end);
        }
        if (ticks % 3 == 0) {
            world().spawnParticle(Particle.FLAME, end, 6, width * 0.45, 0.1, width * 0.45, 0.01);
            world().spawnParticle(Particle.LAVA, end, 1, width * 0.3, 0, width * 0.3, 0);
        }
        if (ticks % 20 == 0) play(end, Sound.BLOCK_BEACON_AMBIENT, 1.4, 1.6);
        if (ticks % 10 == 0) shine(width, way, middle.getY());
    }

    /** The place on the beam at a height. */
    private Location place(double y, Vector way) {
        return new Location(world(), (p + y * way.getX()) / Math.max(0.05, way.getY()), y, z);
    }

    private void shine(double width, Vector way, double y) {
        for (Player player : players()) {
            Location at = middle(player);
            if (Math.hypot(across(at, way) - p, at.getZ() - z) > width) continue;
            if (mode.heat().light(at.getX(), at.getY(), at.getZ(), way, 0.6) <= 0) continue;
            hurt(player, "was found by the sun");
            heat(player, get("heat"));
            line(at, at.clone().add(way.clone().multiply(6)), WHITE, 1.2f, 0.5);
        }
        double share = get("block-heat") / 2;
        if (share <= 0) return;
        ThreadLocalRandom random = ThreadLocalRandom.current();
        for (int i = 0; i < 8; i++) {
            double angle = random.nextDouble(2 * Math.PI), out = width * Math.sqrt(random.nextDouble());
            Location at = place(y, way);
            Shade shade = mode.heat().shade(at.getX() + Math.cos(angle) * out, y, z + Math.sin(angle) * out, way);
            if (shade != null) mode.heat().map().heat(shade.x(), shade.y(), shade.z(), share);
        }
    }
}
