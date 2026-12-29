package com.blockforge.chaoscraft.api.terrain;

import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.plugin.Plugin;

import java.util.HashSet;
import java.util.Iterator;
import java.util.Set;

/**
 * Keeps the chunks around something that moves loaded, such as a flying boss, and lets go of the ones it
 * has left behind.
 *
 * Uses the plugin's own chunk tickets and not {@link World#setChunkForceLoaded}: the world saves forced
 * chunks and loads them again at every start, so one that is forgotten costs memory for good. Tickets are
 * gone with the plugin.
 */
public final class HeldChunks {

    private final Plugin plugin;
    private final Set<Long> held = new HashSet<>();
    private World world;
    private int atX;
    private int atZ;
    private int around = -1;

    public HeldChunks(Plugin plugin) {
        this.plugin = plugin;
    }

    /** Holds the chunks up to {@code radius} chunks from this place, and no others. Cheap when nothing changed. */
    public void follow(Location place, int radius) {
        if (place == null || place.getWorld() == null || !plugin.isEnabled()) return;
        int x = place.getBlockX() >> 4;
        int z = place.getBlockZ() >> 4;
        boolean sameWorld = place.getWorld().equals(world);
        if (sameWorld && x == atX && z == atZ && radius == around) return;
        if (!sameWorld) release();

        world = place.getWorld();
        atX = x;
        atZ = z;
        around = radius;
        for (int cx = x - radius; cx <= x + radius; cx++) {
            for (int cz = z - radius; cz <= z + radius; cz++) {
                // False when something else in the plugin holds it already: then it is not ours to let go
                if (!held.contains(key(cx, cz)) && world.addPluginChunkTicket(cx, cz, plugin)) held.add(key(cx, cz));
            }
        }
        for (Iterator<Long> all = held.iterator(); all.hasNext(); ) {
            long key = all.next();
            if (Math.abs(x(key) - x) <= radius && Math.abs(z(key) - z) <= radius) continue;
            world.removePluginChunkTicket(x(key), z(key), plugin);
            all.remove();
        }
    }

    /** Lets go of everything. */
    public void release() {
        for (long key : held) world.removePluginChunkTicket(x(key), z(key), plugin);
        held.clear();
        world = null;
        around = -1;
    }

    private static long key(int x, int z) {
        return (long) x << 32 | z & 0xFFFFFFFFL;
    }

    private static int x(long key) {
        return (int) (key >> 32);
    }

    private static int z(long key) {
        return (int) key;
    }
}
