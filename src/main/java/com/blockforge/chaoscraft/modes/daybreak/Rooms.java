package com.blockforge.chaoscraft.modes.daybreak;

import org.bukkit.Location;
import org.bukkit.entity.Player;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Knows what kind of room each player is in, and looks again now and then, as walls come and go. */
final class Rooms implements Room.Cells {
    /** Ticks until it looks again, and until it does when they have left the room it knows. */
    private static final int LASTS = 20, LEFT = 5;
    /** No house has more room than this. */
    private static final int MOST = 3000;

    private record Known(Room room, int since) {}

    private final Land land;
    private final Map<UUID, Known> known = new HashMap<>();

    Rooms(Land land) {
        this.land = land;
    }

    Room of(Player player) {
        Location eye = player.getEyeLocation();
        int x = eye.getBlockX(), y = eye.getBlockY(), z = eye.getBlockZ();
        Known last = known.get(player.getUniqueId());
        int age = land.age();
        if (last != null && age - last.since < (last.room.holds(x, y, z) ? LASTS : LEFT)) return last.room;
        // Someone who crawls or stands in a doorway may have their head in a block
        if (!free(x, y, z) && free(x, y - 1, z)) y--;
        Room room = new Room(this, x, y, z, MOST);
        known.put(player.getUniqueId(), new Known(room, age));
        return room;
    }

    @Override
    public boolean free(int x, int y, int z) {
        return land.passes(x, y, z);
    }

    @Override
    public boolean open(int x, int y, int z) {
        return land.open(x, y, z);
    }

    @Override
    public boolean built(int x, int y, int z) {
        return land.built(x, y, z);
    }
}
