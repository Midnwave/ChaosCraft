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
    /** Nobody gets on by so many blocks in a tick, so somebody else has moved them. */
    private static final double MOVED = 2;
    /** Walking is heard from this share of the distance that running is heard from, as long as nobody has changed that. */
    static final double WALKING = BloodSetting.WALKING_HEARD.field().fallback();
    /** What is lower than this does not hide anybody, in blocks. */
    private static final double HIGH = 0.78;

    final Player player;
    final UUID id;
    /** Where they were when it last looked, how fast they were on the way there, in blocks a second, and which way that was. */
    Location at;
    double speed, wayX, wayZ;
    boolean goes, sneaks, runs;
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
    void follow(Terrain land, BloodConfig config, int ticks) {
        Location now = player.getLocation();
        double dx = now.getX() - at.getX(), dz = now.getZ() - at.getZ(), gone = Math.hypot(dx, dz);
        speed = gone > MOVED * ticks ? 0 : gone * 20 / ticks;
        goes = speed > config.number(BloodSetting.MOVING_FROM);
        if (goes) {
            wayX = dx / gone;
            wayZ = dz / gone;
        }
        at = now;
        sneaks = player.isSneaking();
        runs = goes && !sneaks && (speed > config.number(BloodSetting.RUNNING_FROM) || player.isSprinting());
        tired = Math.clamp(tired + (runs ? ticks / (config.number(BloodSetting.TIRED_AFTER) * 20) : -ticks / (config.number(BloodSetting.TIRED_RESTS) * 20)), 0, 1);
        int x = at.getBlockX(), z = at.getBlockZ(), eyes = player.getEyeLocation().getBlockY(), ground = land.ground(x, z);
        roofed = ground > eyes;
        under = ground - eyes >= config.whole(BloodSetting.CAVES_FROM);
        hidden = sneaks && isHidden(land, x, at.getBlockY(), z, eyes, config.whole(BloodSetting.SIGHT_LEAVES));
    }

    /** @param many so many blocks of leaves around a head hide it */
    private static boolean isHidden(Terrain land, int x, int feet, int z, int eyes, int many) {
        if (hides(land, x, feet, z) || eyes != feet && hides(land, x, eyes, z)) return true;
        int leaves = 0;
        for (Direction side : Direction.Plane.HORIZONTAL) {
            BlockState state = land.state(x + side.getStepX(), eyes, z + side.getStepZ());
            if (state != null && state.getBlock() instanceof LeavesBlock) leaves++;
        }
        return leaves >= many;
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
    double loud(BloodConfig config) {
        if (!goes) return 0;
        return sneaks ? config.number(BloodSetting.SNEAKING_HEARD) : rushes() ? 1 : config.number(BloodSetting.WALKING_HEARD);
    }

    /** Do they run, or does something carry them? */
    boolean rushes() {
        return runs || player.isInsideVehicle();
    }

    boolean isGoing() {
        return goes;
    }

    /** Where their eyes are right now, and which way they look. */
    Location head() {
        return player.getEyeLocation();
    }

    double distance(Location to) {
        return at.distance(to);
    }
}
