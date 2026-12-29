package com.blockforge.chaoscraft.modes.daybreak;

import com.blockforge.chaoscraft.api.attack.AbstractAttack;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.BlockDisplay;
import org.bukkit.entity.Player;
import org.bukkit.util.Vector;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.PriorityQueue;
import java.util.Set;

/** The sun is poured out over one place. The melt eats through what it falls on and runs down wherever it can. */
final class SunPour extends FireAttack {
    private record Cell(BlockPos at, int far) {}

    private static final Vector UP = new Vector(0, 1, 0);

    /** Deep places fill up first, then those near to the middle. */
    private final PriorityQueue<Cell> edge = new PriorityQueue<>(Comparator.<Cell>comparingInt(cell -> cell.at.getY()).thenComparingInt(cell -> cell.far));
    private final Set<BlockPos> seen = new HashSet<>();
    private final List<BlockPos> filled = new ArrayList<>();
    private Location below;
    /** The height it comes from, and how deep it falls now. */
    private double top, bottom;
    private BlockDisplay outer, inner;

    SunPour(DaybreakMode mode) {
        super(mode, "sun_pour", "Molten sun pours down, eats its way in and runs downhill. Get away, and hold it back with a wall or a pit.", 60);
        hurts(9, 16);
        config.defineOption("every-ticks", 8, 1, 100, "Who is under it is hurt every so many ticks");
        config.defineOption("width", 2.2, 0.5, 8, "How wide it is (blocks from its middle)");
        config.defineOption("seconds", 11, 2, 60, "How long it pours (seconds)");
        config.defineOption("lava", 90, 0, 600, "How many blocks of lava run out of it");
        config.defineOption("power", 9, 0, 500, "What it does to the blocks it falls on, in seconds of full sun, twice a second");
        config.defineOption("heat", 12, 0, 100, "Heat for who is under it, each time (full at 100)");
    }

    @Override
    public AbstractAttack newInstance() {
        return new SunPour(mode);
    }

    @Override
    protected void onSpawn(Location center) {
        Player target = getTargetPlayer();
        below = target == null ? null : around(target, 0, 5);
        if (below == null) {
            finish();
            return;
        }
        top = sky(below, 58).getY();
        play(below, Sound.ITEM_BUCKET_EMPTY_LAVA, 2.5, 0.5);
    }

    @Override
    protected void run(int ticks) {
        Player target = target();
        if (target == null || below == null) return;
        int from = warning(40);
        if (ticks < from) {
            if (ticks % 4 == 0) ring(below, get("width"), FIRE, 1.4f);
            Location high = below.clone();
            high.setY(top);
            Location tip = high.clone();
            tip.setY(top - (top - below.getY()) * ticks / from);
            line(tip, high, GOLD, 2, 3);
            return;
        }
        Location now = surface();
        reach(now);
        if (ticks % 2 == 0) world().spawnParticle(Particle.LAVA, now, 3, 0.7, 0.2, 0.7, 0);
        world().spawnParticle(Particle.FLAME, now, 6, 0.9, 0.3, 0.9, 0.05);
        if (ticks % 14 == 0) play(now, Sound.BLOCK_LAVA_AMBIENT, 2, 0.6);
        if (ticks % 10 == 0) dig(now, get("width") * 0.8, get("power"));
        if (ticks % Math.max(1, whole("every-ticks")) == 0) burn(target, now);
        BlockPos start = new BlockPos(now.getBlockX(), now.getBlockY(), now.getBlockZ());
        if (ticks % 5 == 0) look(start, 0);
        for (int i = 0; i < 2 && filled.size() < whole("lava"); i++) flow();
        if (ticks > from + get("seconds") * 20) over();
    }

    /** Where it falls now: deeper and deeper, as it eats its way down. */
    private Location surface() {
        Location at = below.clone().add(0, 1, 0);
        for (int down = 0; down < 24; down++) {
            if (mode.land().at(at.getBlockX(), at.getBlockY() - 1, at.getBlockZ()) != null) break;
            at.subtract(0, 1, 0);
        }
        return at;
    }

    /** Lets the picture end where it falls on something, and not on the other side of it. */
    private void reach(Location now) {
        if (outer != null && now.getY() == bottom) return;
        bottom = now.getY();
        double high = top - bottom, wide = get("width");
        if (outer == null) {
            outer = show(now, Material.MAGMA_BLOCK, rod(UP, 0, high, wide * 1.1), 0);
            inner = show(now, Material.SHROOMLIGHT, rod(UP, 0, high, wide * 0.7), 0);
            return;
        }
        for (BlockDisplay part : List.of(outer, inner)) part.teleport(now);
        reshape(outer, rod(UP, 0, high, wide * 1.1), 0);
        reshape(inner, rod(UP, 0, high, wide * 0.7), 0);
    }

    private void burn(Player target, Location now) {
        for (Player player : near(target)) {
            Location at = player.getLocation();
            if (Math.hypot(at.getX() - now.getX(), at.getZ() - now.getZ()) > get("width") + 0.3 || at.getY() < now.getY() - 1.5
                    || at.getY() > now.getY() + 20) continue;
            // From the stream to them, so a roof or a wall that still stands keeps it off
            Location body = middle(player), stream = now.clone();
            stream.setY(Math.max(body.getY(), now.getY() + 0.3));
            if (!reaches(stream, body)) continue;
            hurt(player, "had the sun poured over them");
            heat(player, get("heat"));
        }
    }

    private void look(BlockPos at, int far) {
        if (seen.add(at)) edge.add(new Cell(at, far));
    }

    private void flow() {
        while (!edge.isEmpty()) {
            Cell cell = edge.poll();
            BlockState there = mode.land().state(cell.at.getX(), cell.at.getY(), cell.at.getZ());
            if (there == null || !there.isAir() || !mode.land().set(cell.at, Blocks.LAVA.defaultBlockState(), Land.Tell.BLOCK)) {
                // It may be free later, when the melt has eaten it
                seen.remove(cell.at);
                continue;
            }
            filled.add(cell.at);
            BlockPos under = cell.at.below();
            BlockState deeper = mode.land().state(under.getX(), under.getY(), under.getZ());
            look(under, cell.far);
            // It only spreads where it cannot fall
            if (deeper == null || !deeper.isAir()) {
                for (Direction side : Direction.Plane.HORIZONTAL) look(cell.at.relative(side), cell.far + 1);
            }
            return;
        }
    }

    /** It cools to rock that glows here and there, and does not stay to flood the place. */
    @Override
    protected void onCleanup() {
        for (BlockPos at : filled) {
            BlockState there = mode.land().state(at.getX(), at.getY(), at.getZ());
            if (there != null && there.is(Blocks.LAVA)) mode.land().set(at, Land.AIR, Land.Tell.CHUNK);
        }
        filled.clear();
    }
}
