package com.blockforge.chaoscraft.modes.bloodnight;

import com.blockforge.chaoscraft.api.path.Physique.Room;
import com.blockforge.chaoscraft.api.path.Toughness;
import com.blockforge.chaoscraft.api.terrain.Terrain;
import net.minecraft.world.level.block.state.BlockState;
import org.bukkit.Location;

import java.util.Collection;
import java.util.List;
import java.util.Random;
import java.util.function.Predicate;

/** Finds places out in the open where the giant has room. */
final class Footholds {
    private static final int TRIES = 60;
    /** What makes a place worse: water, each block the ground is higher or lower to its sides, and each block it is closer to somebody than it should be. */
    private static final double WET = 60, STEEP = 3, CLOSE = 10;
    /** And a block of stone in its way. */
    private static final double BLOCKED = 1;

    private final Terrain land;
    private final Toughness toughness;
    private final Random random;

    Footholds(Terrain land, Toughness toughness, Random random) {
        this.land = land;
        this.toughness = toughness;
        this.random = random;
    }

    /**
     * Looks for the best place it can find in a ring.
     *
     * @param room  the room it needs there
     * @param least how many blocks it is at least from the middle, and from all the others
     * @return where its feet are, or null when none of the land there is loaded
     */
    Location find(Room room, Location middle, double least, double most, Collection<Location> others) {
        return find(room, middle, least, most, others, at -> true);
    }

    /** @param fits only looks at places like that. Then there may be none */
    Location find(Room room, Location middle, double least, double most, Collection<Location> others, Predicate<Location> fits) {
        Location best = null;
        double worst = Double.MAX_VALUE;
        for (int i = 0; i < TRIES && worst > 0; i++) {
            double angle = random.nextDouble() * 2 * Math.PI, far = least + random.nextDouble() * (most - least);
            int x = (int) Math.floor(middle.getX() + Math.cos(angle) * far), z = (int) Math.floor(middle.getZ() + Math.sin(angle) * far);
            int y = land.ground(x, z) + 1;
            if (y <= land.level.getMinY() + 1) continue;
            Location at = new Location(land.world, x + 0.5, y, z + 0.5);
            double bad = bad(room, x, y, z);
            for (Location other : others) bad += CLOSE * Math.max(0, least - other.distance(at));
            if (bad >= worst || !fits.test(at)) continue;
            worst = bad;
            best = at;
        }
        return best;
    }

    /** Where nobody would see it come out of the ground, if there is such a place. @param heads where everybody's eyes are, and which way they look */
    Location findUnseen(Room room, Location middle, double least, double most, List<Location> heads) {
        Location at = find(room, middle, least, most, heads, there -> heads.stream().noneMatch(head -> Sight.sees(land, head, there)));
        return at == null ? find(room, middle, least, most, heads) : at;
    }

    /** How bad a place it is, 0 when nothing is wrong with it. */
    private double bad(Room room, int x, int y, int z) {
        BlockState floor = land.state(x, y - 1, z);
        double bad = floor == null || floor.liquid() ? WET : 0;
        int side = room.width() / 2;
        for (int dx = -side; dx <= side; dx += side) {
            for (int dz = -side; dz <= side; dz += side) bad += STEEP * Math.max(0, Math.abs(land.ground(x + dx, z + dz) + 1 - y) - 1);
        }
        int work = 0;
        for (int cx = room.low(x); cx <= room.high(x); cx++) {
            for (int cz = room.low(z); cz <= room.high(z); cz++) {
                for (int cy = y + room.clear(); cy < y + room.height(); cy++) work += Toughness.work(toughness.of(land.state(cx, cy, cz)));
            }
        }
        return bad + BLOCKED * work / Toughness.STONE;
    }
}
