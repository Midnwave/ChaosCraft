package com.blockforge.chaoscraft.modes.daybreak;

import com.blockforge.chaoscraft.api.attack.AbstractAttack;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.BlockDisplay;
import org.bukkit.entity.Player;
import org.bukkit.util.Vector;
import org.joml.Quaternionf;

/**
 * A piece of the sun settles over your head and goes off after a while. Under a roof it tears that roof
 * apart and comes back at you; under the open sky it just goes up. So carry it out, away from the others.
 */
final class SunMark extends SunAttack {
    /** A roof this high still throws it back. */
    private static final double ROOF = 9;

    private BlockDisplay ember;

    SunMark(DaybreakMode mode) {
        super(mode, "sun_mark", "You carry a piece of the sun and it goes off. Take it out under the open sky, away from everyone.", 50);
        hurts(14, 30);
        config.defineOption("fuse-seconds", 9, 2, 60, "Until it goes off (seconds)");
        config.defineOption("blast", 4.5, 1, 12, "Width of the blast (blocks from its middle)");
        config.defineOption("block-heat", 0.6, 0, 1, "How much of the life of the blocks around it burns away (1 = all of it)");
        config.defineOption("heat", 30, 0, 100, "Heat for who is hit (full at 100)");
    }

    @Override
    public AbstractAttack newInstance() {
        return new SunMark(mode);
    }

    @Override
    protected void onSpawn(Location center) {
        Player target = getTargetPlayer();
        if (target == null) return;
        Location over = over(target);
        ember = show(over, Material.SHROOMLIGHT, cube(0.4, new Quaternionf()), 2);
        line(over, over.clone().add(way().multiply(8)), GOLD, 1.2f, 0.4);
        play(over, Sound.ITEM_FIRECHARGE_USE, 1.4, 0.6);
        play(over, Sound.ENTITY_TNT_PRIMED, 1.2, 0.7);
    }

    private static Location over(Player player) {
        return player.getLocation().add(0, player.getHeight() + 0.65, 0);
    }

    private boolean underRoof(Player player) {
        return block(middle(player), new Vector(0, 1, 0), ROOF) != null;
    }

    @Override
    protected void onTick(int ticks) {
        Player target = target();
        if (target == null || ember == null) return;
        int fuse = Math.max(20, warning(get("fuse-seconds") * 20)), left = fuse - ticks;
        Location over = over(target);
        ember.teleport(over);
        if (ticks % 5 == 0) {
            double share = (double) ticks / fuse;
            reshape(ember, cube(0.35 + 0.5 * share + (ticks % 10 == 0 ? 0.12 : 0), new Quaternionf().rotationY(ticks * 0.15f)), 5);
            // Red where it would do harm, white where it can do none
            ring(target.getLocation(), get("blast"), underRoof(target) ? FIRE : WHITE, 1);
        }
        // Faster and faster
        int beat = left > 100 ? 20 : left > 40 ? 10 : 4;
        if (left % beat == 0) play(over, Sound.BLOCK_NOTE_BLOCK_HAT, 1.2, left > 40 ? 1 : 1.7);
        if (ticks % 3 == 0) world().spawnParticle(Particle.SMALL_FLAME, over, 1, 0.12, 0.12, 0.12, 0.01);
        if (left > 0) return;
        burst(target);
        finish();
    }

    private void burst(Player target) {
        Location at = middle(target);
        double wide = get("blast");
        boolean inside = underRoof(target);
        play(at, Sound.ENTITY_GENERIC_EXPLODE, 1.6, inside ? 0.8 : 1.3);
        world().spawnParticle(Particle.FLASH, over(target), 1, 0, 0, 0, 0, WHITE);
        if (inside) {
            world().spawnParticle(Particle.FLAME, at, 90, wide * 0.35, 1, wide * 0.35, 0.05);
            singe(at, wide);
            hurt(target, "brought a piece of the sun inside");
            heat(target, get("heat"));
        } else {
            for (int i = 0; i < 40; i++) world().spawnParticle(Particle.FLAME, over(target), 0, Math.random() * 0.1 - 0.05, 0.4 + Math.random() * 0.5, Math.random() * 0.1 - 0.05, 1);
        }
        for (Player player : near(target)) {
            double far = middle(player).distance(at);
            if (player.equals(target) || far > wide || !clear(at, middle(player))) continue;
            hurt(player, 1 - 0.4 * far / wide, "stood next to a piece of the sun");
            heat(player, get("heat"));
        }
    }

    /** What is around and above it cracks, less the further off. The floor is spared. */
    private void singe(Location at, double wide) {
        double share = get("block-heat");
        if (share <= 0) return;
        int reach = (int) Math.ceil(wide), floor = (int) Math.floor(at.getY() - 0.9);
        for (int dx = -reach; dx <= reach; dx++) {
            for (int dz = -reach; dz <= reach; dz++) {
                for (int y = floor + 1; y <= floor + reach + 1; y++) {
                    double far = Math.sqrt(dx * dx + dz * dz + (y - at.getY()) * (y - at.getY()));
                    int x = at.getBlockX() + dx, z = at.getBlockZ() + dz;
                    if (far <= wide && canCrack(x, y, z)) mode.heat().map().heat(x, y, z, share * (1 - 0.5 * far / wide));
                }
            }
        }
    }
}
