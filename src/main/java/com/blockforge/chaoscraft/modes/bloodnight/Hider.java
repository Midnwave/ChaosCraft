package com.blockforge.chaoscraft.modes.bloodnight;

import com.blockforge.chaoscraft.api.terrain.Terrain;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.SugarCaneBlock;
import net.minecraft.world.level.block.VegetationBlock;
import net.minecraft.world.level.block.VineBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.bukkit.Location;
import org.bukkit.entity.Player;

import java.util.UUID;

/** What the first song keeps about one player: how they move, what is around them, and how much it has seen of them. */
final class Hider {
    /** Slower than this nobody hears them, and faster than this they run, in blocks a second. */
    private static final double STILL = 0.9, RUNS = 5;
    /** Nobody gets on by so many blocks in a tick, so somebody else has moved them. */
    private static final double MOVED = 2;
    /** Walking is heard from this share of the distance that running is heard from. */
    private static final double WALKING = 0.42;
    /** Seconds of running until a heart is as loud as it gets, and until it has calmed down again. */
    private static final double TIRES = 4, RESTS = 8;
    /** With so many blocks between their head and the surface they are in a cave and not just in a house. */
    private static final int CAVE = 5;
    /** What is lower than this does not hide anybody, in blocks, and so many blocks of leaves around a head do. */
    private static final double HIGH = 0.78;
    private static final int LEAVES = 2;

    final Player player;
    final UUID id;
    /** Where they were when it last looked, how fast they were on the way there, in blocks a second, and which way that was. */
    Location at;
    double speed, wayX, wayZ;
    boolean sneaks, runs;
    /** Is there something over their head, and is that a lot? */
    boolean roofed, under;
    /** They sneak in tall grass, a bush or leaves. */
    boolean hidden;
    /** Nothing may happen to them yet. */
    boolean safe;
    /** How loud their heart is because they were running, from 0 to 1. */
    double tired;
    /** How much it has seen of them, from 0 to 1: then it knows who they are. When it last saw and when it last noticed anything of them at all. */
    double seen;
    int seenAt = -1000, noticedAt = -1000;

    Hider(Player player) {
        this.player = player;
        this.id = player.getUniqueId();
        this.at = player.getLocation();
    }

    /** Some ticks later: how have they moved, and where are they now? */
    void follow(Terrain land, int ticks) {
        Location now = player.getLocation();
        double dx = now.getX() - at.getX(), dz = now.getZ() - at.getZ(), gone = Math.hypot(dx, dz);
        speed = gone > MOVED * ticks ? 0 : gone * 20 / ticks;
        if (speed > STILL) {
            wayX = dx / gone;
            wayZ = dz / gone;
        }
        at = now;
        sneaks = player.isSneaking();
        runs = speed > STILL && !sneaks && (speed > RUNS || player.isSprinting());
        tired = Math.clamp(tired + (runs ? ticks / (TIRES * 20) : -ticks / (RESTS * 20)), 0, 1);
        int x = at.getBlockX(), z = at.getBlockZ(), eyes = player.getEyeLocation().getBlockY(), ground = land.ground(x, z);
        roofed = ground > eyes;
        under = ground - eyes >= CAVE;
        hidden = sneaks && isHidden(land, x, at.getBlockY(), z, eyes);
    }

    private static boolean isHidden(Terrain land, int x, int feet, int z, int eyes) {
        if (hides(land, x, feet, z) || eyes != feet && hides(land, x, eyes, z)) return true;
        int leaves = 0;
        for (Direction side : Direction.Plane.HORIZONTAL) {
            BlockState state = land.state(x + side.getStepX(), eyes, z + side.getStepZ());
            if (state != null && state.getBlock() instanceof LeavesBlock) leaves++;
        }
        return leaves >= LEAVES;
    }

    /** Is there a plant that is high enough for somebody who sneaks? */
    private static boolean hides(Terrain land, int x, int y, int z) {
        BlockState state = land.state(x, y, z);
        if (state == null || !(state.getBlock() instanceof VegetationBlock || state.getBlock() instanceof SugarCaneBlock
                || state.getBlock() instanceof VineBlock || state.getBlock() instanceof LeavesBlock)) return false;
        var shape = state.getShape(land.level, new BlockPos(x, y, z));
        return !shape.isEmpty() && shape.max(Direction.Axis.Y) >= HIGH;
    }

    /** How loud they move: 1 when they run, 0 when nobody can hear it. */
    double loud() {
        if (!isGoing() || sneaks) return 0;
        return runs || player.isInsideVehicle() ? 1 : WALKING;
    }

    boolean isGoing() {
        return speed > STILL;
    }

    /** Where their eyes are right now, and which way they look. */
    Location head() {
        return player.getEyeLocation();
    }

    double distance(Location to) {
        return at.distance(to);
    }
}
