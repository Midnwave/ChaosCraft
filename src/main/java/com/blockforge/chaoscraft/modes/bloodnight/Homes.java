package com.blockforge.chaoscraft.modes.bloodnight;

import com.blockforge.chaoscraft.api.terrain.Place;
import com.blockforge.chaoscraft.api.terrain.Terrain;
import net.minecraft.world.level.block.AbstractFurnaceBlock;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import org.bukkit.Location;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/** Where players live: the beds around them, and the fires whose smoke it can see. */
final class Homes {
    /** Looks around each player after so many ticks, so far to each side and so far up and down. */
    private static final int EVERY = 100, REACH = 24, UP = 8;
    /** Two beds that are closer than this belong together, in blocks. */
    private static final double TOGETHER = 10;
    private static final int MOST = 40;
    /** So high above a fire the smoke can be seen, in blocks, and how much of that it has to see. */
    private static final double HIGH = 4, SEEN = 0.3;

    private final Terrain land;
    private final BloodConfig config;
    /** Beds, and from when on it looks at them. */
    private final Map<Location, Integer> beds = new HashMap<>();
    /** Fires it has noticed, and until when it does not care about them any more. */
    private final Map<Long, Integer> smoke = new HashMap<>();

    Homes(Terrain land, BloodConfig config) {
        this.land = land;
        this.config = config;
    }

    /** @param turn which of the players it is, so that it does not look around all of them at once */
    void tick(Hider hider, int turn, Giant giant, Senses senses, Attention attention, int age) {
        if ((age / Senses.EVERY + turn) % (EVERY / Senses.EVERY) != 0) return;
        double range = senses.range(Sense.SMOKE);
        boolean checks = senses.range(Sense.BEDS) > 0;
        if (range <= 0 && !checks) return;
        Nearby.look(land.level, hider.at.getBlockX(), hider.at.getBlockY(), hider.at.getBlockZ(), REACH, UP, state -> isBed(state) || isFire(state), (x, y, z, state) -> {
            Location at = new Location(land.world, x + 0.5, y, z + 0.5);
            if (isBed(state)) {
                if (checks && beds.size() < MOST && beds.keySet().stream().noneMatch(bed -> bed.distance(at) < TOGETHER)) beds.put(at, 0);
            } else if (!hider.safe) {
                smoke(at, range, giant, senses, attention, age);
            }
            return true;
        });
    }

    private static boolean isBed(BlockState state) {
        return state.getBlock() instanceof BedBlock && state.getValue(BlockStateProperties.BED_PART) == BedPart.HEAD;
    }

    private static boolean isFire(BlockState state) {
        return (state.getBlock() instanceof AbstractFurnaceBlock || state.getBlock() instanceof CampfireBlock) && state.getValue(BlockStateProperties.LIT);
    }

    private void smoke(Location at, double range, Giant giant, Senses senses, Attention attention, int age) {
        long place = Place.pack(at.getBlockX(), at.getBlockY(), at.getBlockZ());
        if (!giant.isUp() || giant.distance(at) > range || smoke.getOrDefault(place, 0) > age) return;
        // It has to come out somewhere
        if (senses.through(giant.eyes(), at.getX(), at.getY() + HIGH, at.getZ()) < SEEN) return;
        smoke.put(place, age + config.ticks(BloodSetting.SMOKE_AGAIN));
        attention.notice(Sense.SMOKE, at.getX(), at.getY(), at.getZ(), config.number(BloodSetting.SMOKE_TELLS));
    }

    /** One of the beds that are not too far away from it, or null. It does not go to the same one again for a while. */
    Location bed(Giant giant, double most, Random random, int age) {
        beds.keySet().removeIf(bed -> {
            BlockState state = land.state(bed.getBlockX(), bed.getBlockY(), bed.getBlockZ());
            return state != null && !isBed(state);
        });
        List<Location> close = new ArrayList<>();
        beds.forEach((bed, from) -> {
            if (from <= age && giant.distance(bed) <= most) close.add(bed);
        });
        if (close.isEmpty()) return null;
        Location bed = close.get(random.nextInt(close.size()));
        beds.put(bed, age + config.ticks(BloodSetting.BED_SAME));
        return bed;
    }
}
