package com.blockforge.chaoscraft.modes.daybreak;

import com.blockforge.chaoscraft.api.attack.AbstractAttack;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.Player;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/** A wall of fire that comes from the side of the sun, rolls over everything and takes the top off the land. */
final class ScorchedFront extends FireAttack {
    private final Set<UUID> burned = new HashSet<>();
    private double x, z, side;
    private int done;

    ScorchedFront(DaybreakMode mode) {
        super(mode, "scorched_front", "A wall of fire sweeps over the land and takes the top off it. Be under a roof or a piece of land that is thicker than what it takes.", 60);
        hurts(26, 46);
        config.defineOption("width", 40, 6, 90, "How wide it is (blocks)");
        config.defineOption("reach", 32, 6, 60, "It begins this far away, and goes as far on the other side (blocks)");
        config.defineOption("speed", 9, 1, 40, "How fast it comes (blocks a second)");
        config.defineOption("depth", 2, 0, 12, "How many layers it takes off");
        config.defineOption("power", 28, 0, 2000, "What it does to blocks, in seconds of full sun at once (the block table says how many each lasts)");
        config.defineOption("warning-ticks", 50, 0, 300, "Ticks it stands there before it comes");
        config.defineOption("heat", 40, 0, 100, "Heat for who is in it (full at 100)");
    }

    @Override
    public AbstractAttack newInstance() {
        return new ScorchedFront(mode);
    }

    @Override
    protected void onSpawn(Location center) {
        side = way().getX() >= 0 ? 1 : -1;
        x = center.getX() + side * get("reach");
        z = center.getZ();
        play(center, Sound.ENTITY_ENDER_DRAGON_GROWL, 1.6, 0.5);
        play(center.clone().add(side * 16, 0, 0), Sound.ITEM_FIRECHARGE_USE, 3, 0.5);
    }

    @Override
    protected void run(int ticks) {
        Player target = target();
        if (target == null) return;
        int from = warning(get("warning-ticks"));
        double step = speed(get("speed")) / 20, reach = get("reach");
        double gone = Math.max(0, ticks - from) * step;
        if (ticks % 2 == 0) flames(x - side * gone);
        if (ticks % 6 == 0) play(new Location(world(), x - side * gone, target.getLocation().getY(), target.getLocation().getZ()), Sound.BLOCK_FIRE_AMBIENT, 3, 0.5);
        if (ticks <= from) return;
        for (; done <= gone; done++) take((int) Math.floor(x - side * done));
        for (Player player : near(target)) {
            Location at = player.getLocation();
            if (Math.abs(at.getX() - (x - side * gone)) > step + 0.6 || Math.abs(at.getZ() - z) > get("width") / 2 || burned.contains(player.getUniqueId())) continue;
            // It has already taken off what it can here, so what is still over them has held
            Location top = ground(at.getX(), at.getZ());
            if (top == null || top.getY() > at.getY() + (wallsHold() ? 1 : get("depth") + 0.9)) continue;
            burned.add(player.getUniqueId());
            hurt(player, "was under the wall of fire");
            heat(player, get("heat"));
        }
        if (gone > 2 * reach) over();
    }

    private void flames(double at) {
        double half = get("width") / 2;
        for (double dz = -half; dz <= half; dz += 2) {
            Location top = ground(at, z + dz);
            if (top == null) continue;
            world().spawnParticle(Particle.FLAME, top.add(0, 1.4, 0), 5, 0.3, 1.2, 0.9, 0.03, null, true);
            if (Math.random() < 0.3) world().spawnParticle(Particle.LAVA, top, 1, 0.3, 1, 0.9, 0);
            if (Math.random() < 0.3) world().spawnParticle(Particle.LARGE_SMOKE, top.add(0, 1.6, 0), 1, 0.3, 0.5, 0.9, 0.02);
        }
    }

    private void take(int bx) {
        int half = (int) (get("width") / 2), layers = whole("depth");
        for (int bz = (int) z - half; bz <= z + half; bz++) {
            Location top = ground(bx, bz);
            if (top == null) continue;
            for (int down = 1; down <= layers; down++) {
                int y = top.getBlockY() - down;
                if (Math.random() < 0.92) melt(bx, y, bz, get("power"));
                // Whatever holds keeps it off all that is below
                if (wallsHold() && mode.land().at(bx, y, bz) != null) break;
            }
        }
    }
}
