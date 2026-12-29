package com.blockforge.chaoscraft.modes.daybreak;

import com.blockforge.chaoscraft.api.attack.AbstractAttack;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.Player;

/** The ground under you melts away, layer by layer, and you go down with it. At the bottom there is lava. */
final class SinkingGround extends FireAttack {
    private int x, y, z, layers;

    SinkingGround(DaybreakMode mode) {
        super(mode, "sinking_ground", "The ground under you melts away layer by layer. Get out of the circle at once; a hard floor holds longer.", 50);
        hurts(20, 36);
        config.defineOption("radius", 5, 1.5, 14, "How wide the circle is (blocks from its middle)");
        config.defineOption("layers", 13, 1, 60, "How many layers melt away");
        config.defineOption("gap-ticks", 11, 2, 100, "Ticks between two layers");
        config.defineOption("power", 40, 0, 2000, "What it does to blocks, in seconds of full sun at once (stone lasts 15, obsidian 75)");
        config.defineOption("lava", 1, 0, 1, "Lava at the bottom (1 = yes, 0 = no)");
        config.defineOption("heat", 20, 0, 100, "Heat for who is still in it at the end (full at 100)");
    }

    @Override
    public AbstractAttack newInstance() {
        return new SinkingGround(mode);
    }

    @Override
    boolean findsCaves() {
        return true;
    }

    @Override
    protected void onSpawn(Location center) {
        x = center.getBlockX();
        z = center.getBlockZ();
        y = center.getBlockY() - 1;
        play(center, Sound.ENTITY_WARDEN_DIG, 2, 0.5);
    }

    @Override
    protected void run(int ticks) {
        Player target = target();
        if (target == null) return;
        double radius = get("radius");
        Location rim = new Location(world(), x + 0.5, y + 1.1, z + 0.5);
        if (ticks % 5 == 0) ring(rim, radius, FIRE, 1.6f);
        int from = warning(26);
        if (ticks < from || (ticks - from) % Math.max(2, whole("gap-ticks")) != 0) return;
        int down = y - layers;
        if (layers++ >= whole("layers") || down <= world().getMinHeight() + 6) {
            bottom(down, target);
            return;
        }
        each((bx, bz) -> melt(bx, down, bz, get("power")));
        Location floor = new Location(world(), x + 0.5, down + 1, z + 0.5);
        world().spawnParticle(Particle.LAVA, floor, 14, radius * 0.6, 0.1, radius * 0.6, 0);
        world().spawnParticle(Particle.LARGE_SMOKE, floor, 10, radius * 0.6, 0.1, radius * 0.6, 0.02);
        play(floor, Sound.BLOCK_LAVA_EXTINGUISH, 1.4, 0.5);
        play(floor, Sound.BLOCK_GRAVEL_BREAK, 2, 0.5);
    }

    private interface Column {
        void at(int x, int z);
    }

    private void each(Column what) {
        double radius = get("radius");
        int wide = (int) Math.ceil(radius);
        for (int dx = -wide; dx <= wide; dx++) {
            for (int dz = -wide; dz <= wide; dz++) if (Math.hypot(dx, dz) <= radius) what.at(x + dx, z + dz);
        }
    }

    private void bottom(int down, Player target) {
        if (whole("lava") == 1) {
            each((bx, bz) -> {
                BlockState there = mode.land().state(bx, down + 1, bz);
                if (there != null && there.isAir()) mode.land().set(new BlockPos(bx, down + 1, bz), Blocks.LAVA.defaultBlockState(), Land.Tell.BLOCK);
            });
        }
        Location floor = new Location(world(), x + 0.5, down + 2, z + 0.5);
        burst(floor, get("radius"));
        for (Player player : near(target)) {
            Location at = player.getLocation();
            if (flat(at, floor) > get("radius") || Math.abs(at.getY() - floor.getY()) > 4) continue;
            hurt(player, "went down with the ground");
            heat(player, get("heat"));
        }
        over();
    }
}
