package com.blockforge.chaoscraft.api.terrain;

import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.plugin.Plugin;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;
import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** A boss that flies far must not leave a trail of loaded chunks behind it. */
class HeldChunksTest {

    private final Set<String> tickets = new HashSet<>();
    private final Plugin plugin = (Plugin) Proxy.newProxyInstance(getClass().getClassLoader(),
            new Class<?>[]{Plugin.class}, (self, method, args) -> method.getName().equals("isEnabled") ? true : null);
    private final HeldChunks held = new HeldChunks(plugin);

    @Test
    void onlyTheChunksAroundItStayWhileItFlies() {
        World world = world("a");
        for (int step = 0; step <= 4000; step++) {
            held.follow(new Location(world, step * 3.0 - 6000, 120, step * -1.5 + 2000), 3);
            assertEquals(49, tickets.size(), "at step " + step);
        }
        int x = (4000 * 3 - 6000) >> 4;
        int z = (int) (4000 * -1.5 + 2000) >> 4;
        for (int dx = -3; dx <= 3; dx++) {
            for (int dz = -3; dz <= 3; dz++) assertTrue(tickets.contains(name("a", x + dx, z + dz)));
        }
        held.release();
        assertEquals(Set.of(), tickets);
    }

    @Test
    void aJumpFarAwayAndAnotherWorldLeaveNothing() {
        held.follow(new Location(world("a"), 0, 0, 0), 1);
        held.follow(new Location(world("a"), 9000, 0, -9000), 1);
        assertEquals(9, tickets.size());
        held.follow(new Location(world("b"), 9000, 0, -9000), 1);
        assertEquals(9, tickets.size());
        assertTrue(tickets.stream().allMatch(ticket -> ticket.startsWith("b ")));
        held.release();
        held.release();
        assertEquals(Set.of(), tickets);
        held.follow(new Location(world("b"), 9000, 0, -9000), 1);
        assertEquals(9, tickets.size());
    }

    @Test
    void whatSomethingElseHoldsIsNotLetGo() {
        tickets.add(name("a", 0, 0));
        held.follow(new Location(world("a"), 8, 0, 8), 2);
        assertEquals(25, tickets.size());
        held.release();
        assertEquals(Set.of(name("a", 0, 0)), tickets);
    }

    private static String name(String world, int x, int z) {
        return world + " " + x + " " + z;
    }

    /** A world that only knows its tickets; two of the same name are the same world. */
    private World world(String name) {
        return (World) Proxy.newProxyInstance(getClass().getClassLoader(), new Class<?>[]{World.class}, (self, method, args) ->
                switch (method.getName()) {
                    case "addPluginChunkTicket" -> tickets.add(name(name, (int) args[0], (int) args[1]));
                    case "removePluginChunkTicket" -> tickets.remove(name(name, (int) args[0], (int) args[1]));
                    case "equals" -> args[0] instanceof World other && name.equals(other.getName());
                    case "getName", "toString" -> name;
                    case "hashCode" -> name.hashCode();
                    default -> throw new UnsupportedOperationException(method.getName());
                });
    }
}