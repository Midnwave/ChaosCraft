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

/**
 * A lens hangs in the sky and draws the light of the sun together in one small spot, which creeps after
 * you. It bores through the roof wherever you stand still; keep walking and it only singes many blocks.
 */
final class BurningLens extends SunAttack {
    private static final double HIGH = 13, WIDE = 3.4;
    private static final int GLIDE = 3;

    private BlockDisplay glass, rim;
    private double x, z;

    BurningLens(DaybreakMode mode) {
        super(mode, "burning_lens", "Its hot spot creeps after you and bores in where you stand still. Keep walking, also inside.", 40);
        hurts(4, 9);
        config.defineOption("seconds", 15, 3, 110, "How long it hangs there (seconds)");
        config.defineOption("warning-ticks", 30, 0, 200, "Ticks until it is hot");
        config.defineOption("speed", 2.4, 0.3, 12, "How fast the hot spot follows (blocks a second; players walk 4.3)");
        config.defineOption("width", 1.2, 0.3, 6, "Width of the hot spot (blocks from its middle)");
        config.defineOption("block-heat", 0.4, 0.01, 3, "How much of a block's life it burns away each second (1 = all of it)");
        config.defineOption("heat", 12, 0, 100, "Heat for who is in it, twice a second (full at 100)");
    }

    @Override
    public AbstractAttack newInstance() {
        return new BurningLens(mode);
    }

    @Override
    protected void onSpawn(Location center) {
        Player target = getTargetPlayer();
        if (target == null) return;
        // It has to find them first
        double angle = Math.random() * 2 * Math.PI;
        x = target.getLocation().getX() + Math.cos(angle) * 4;
        z = target.getLocation().getZ() + Math.sin(angle) * 4;
        play(target.getLocation(), Sound.ITEM_SPYGLASS_USE, 2, 0.5);
        play(target.getLocation(), Sound.BLOCK_AMETHYST_BLOCK_RESONATE, 1.4, 0.5);
    }

    @Override
    protected void onTick(int ticks) {
        Player target = target();
        if (target == null) return;
        int from = warning(get("warning-ticks"));
        if (ticks >= from + get("seconds") * 20) {
            play(target.getLocation(), Sound.BLOCK_GLASS_BREAK, 1, 0.7);
            finish();
            return;
        }
        Location middle = middle(target);
        Vector to = new Vector(middle.getX() - x, 0, middle.getZ() - z);
        double step = speed(get("speed")) / 20;
        if (to.length() > step) to.normalize().multiply(step);
        x += to.getX();
        z += to.getZ();

        Vector way = way();
        Location focus = new Location(world(), x, middle.getY(), z);
        if (!focus.isChunkLoaded()) return;
        Shade shade = mode.heat().shade(x, focus.getY(), z, way);
        Location end = shade == null ? floor(focus, way) : focus.clone().add(way.clone().multiply(shade.far()));
        Location lens = end.clone().add(way.clone().multiply(HIGH));
        if (!lens.isChunkLoaded()) return;
        if (glass == null) {
            glass = show(lens, Material.LIGHT_BLUE_STAINED_GLASS, rod(way, 0, 0.2, WIDE), GLIDE);
            rim = show(lens, Material.GOLD_BLOCK, rod(way, 0.06, 0.08, WIDE + 0.3), GLIDE);
        } else if (ticks % 2 == 0) {
            glass.teleport(lens);
            rim.teleport(lens);
        }
        boolean hot = ticks >= from;
        if (ticks % 4 == 0) cone(lens, end, way, ticks, hot);
        if (!hot) return;
        if (ticks % 3 == 0) world().spawnParticle(Particle.FLAME, end, 3, 0.15, 0.05, 0.15, 0.02);
        if (ticks % 12 == 0) play(end, Sound.BLOCK_FURNACE_FIRE_CRACKLE, 1.2, 1.6);
        if (ticks % 10 != 0) return;
        if (shade != null) {
            mode.heat().map().heat(shade.x(), shade.y(), shade.z(), get("block-heat") / 2);
            return;
        }
        for (Player player : near(target)) {
            if (middle(player).distance(focus) > get("width")) continue;
            hurt(player, "stood still under a burning lens");
            heat(player, get("heat"));
        }
    }

    /** Where the light ends when there is no roof. */
    private Location floor(Location focus, Vector way) {
        RayTraceResult hit = block(focus, way.clone().multiply(-1), 6);
        return hit == null ? focus : hit.getHitPosition().toLocation(world());
    }

    /** Two edges of the light at a time, from the rim down to one point. */
    private void cone(Location lens, Location end, Vector way, int ticks, boolean hot) {
        Vector side = new Vector(0, 0, 1), other = way.clone().crossProduct(side).normalize();
        double angle = ticks * 0.11;
        Vector out = side.multiply(Math.cos(angle) * WIDE / 2).add(other.multiply(Math.sin(angle) * WIDE / 2));
        line(lens.clone().add(out), end, hot ? GOLD : WHITE, hot ? 1.1f : 0.7f, 0.9);
        line(lens.clone().subtract(out), end, hot ? GOLD : WHITE, hot ? 1.1f : 0.7f, 0.9);
    }
}
