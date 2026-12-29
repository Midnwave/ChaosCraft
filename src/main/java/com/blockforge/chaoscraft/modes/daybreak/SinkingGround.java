package com.blockforge.chaoscraft.modes.daybreak;

import com.blockforge.chaoscraft.api.attack.AbstractAttack;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;

/**
 * The ground under you melts away, layer by layer, and you go down with it. At the bottom there is lava. Nothing melts
 * before what is over it, so a floor that holds keeps you up.
 */
final class SinkingGround extends FireAttack {
    /** One block of the circle, seen from above. */
    private static final class Column {
        private final int x, z;
        /** The highest block that is still there. */
        private int y;

        private Column(int x, int y, int z) {
            this.x = x;
            this.y = y;
            this.z = z;
        }
    }

    private final List<Column> columns = new ArrayList<>();
    private int x, y, z, layers;

    SinkingGround(DaybreakMode mode) {
        super(mode, "sinking_ground", "The ground under you melts away layer by layer. Get out of the circle at once; a hard floor holds longer.", 50);
        hurts(20, 36);
        config.defineOption("radius", 5, 1.5, 14, "How wide the circle is (blocks from its middle)");
        config.defineOption("layers", 13, 1, 60, "How many layers melt away");
        config.defineOption("gap-ticks", 11, 2, 100, "Ticks between two layers");
        config.defineOption("power", 40, 0, 2000, "What it does to the top layer each time, in seconds of full sun at once (stone lasts 15, obsidian 75)");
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
        double radius = get("radius");
        int wide = (int) Math.ceil(radius);
        for (int dx = -wide; dx <= wide; dx++) {
            for (int dz = -wide; dz <= wide; dz++) {
                // Under a wall the ground stays, as the wall is still on it
                if (Math.hypot(dx, dz) <= radius && (!wallsHold() || mode.land().at(x + dx, y + 1, z + dz) == null)) columns.add(new Column(x + dx, y, z + dz));
            }
        }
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
        if (layers++ >= whole("layers") || y - layers <= world().getMinHeight() + 6) {
            bottom(target);
            return;
        }
        for (Column column : columns) {
            if (mode.land().at(column.x, column.y, column.z) != null) melt(column.x, column.y, column.z, get("power"));
            if (!wallsHold() || mode.land().at(column.x, column.y, column.z) == null) column.y--;
        }
        Location floor = new Location(world(), x + 0.5, deepest() + 1, z + 0.5);
        world().spawnParticle(Particle.LAVA, floor, 14, radius * 0.6, 0.1, radius * 0.6, 0);
        world().spawnParticle(Particle.LARGE_SMOKE, floor, 10, radius * 0.6, 0.1, radius * 0.6, 0.02);
        play(floor, Sound.BLOCK_LAVA_EXTINGUISH, 1.4, 0.5);
        play(floor, Sound.BLOCK_GRAVEL_BREAK, 2, 0.5);
    }

    /** The highest block that is left where it has got furthest. */
    private int deepest() {
        return columns.stream().mapToInt(column -> column.y).min().orElse(y);
    }

    private void bottom(Player target) {
        int down = deepest();
        if (down < y && whole("lava") == 1) {
            for (Column column : columns) {
                if (column.y > down + 1) continue;
                BlockPos at = new BlockPos(column.x, column.y + 1, column.z);
                BlockState there = mode.land().state(at.getX(), at.getY(), at.getZ());
                if (there != null && there.isAir()) mode.land().set(at, Blocks.LAVA.defaultBlockState(), Land.Tell.BLOCK);
            }
        }
        Location floor = new Location(world(), x + 0.5, down + 2, z + 0.5);
        burst(floor, get("radius"));
        for (Player player : near(target)) {
            Location at = player.getLocation();
            // Only who has gone down with it, and not who still stands on what has held
            if (flat(at, floor) > get("radius") || wallsHold() && at.getY() > y + 0.5 || Math.abs(at.getY() - floor.getY()) > 4) continue;
            hurt(player, "went down with the ground");
            heat(player, get("heat"));
        }
        over();
    }
}
