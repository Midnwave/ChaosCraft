package com.blockforge.chaoscraft.modes.bloodnight;

import com.blockforge.chaoscraft.api.terrain.Terrain;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import org.bukkit.Location;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Iterator;

/** What players leave behind: open doors, used chests and fresh blocks. When it finds one it knows which way somebody went. */
final class Traces {
    enum Kind {
        DOOR(120), CHEST(45), BLOCK(60);

        /** For so many ticks it can be found. */
        private final int lasts;

        Kind(int seconds) {
            this.lasts = seconds * 20;
        }
    }

    private static final int MOST = 200;
    /** Closer to each other than this, in blocks, two of the same kind are only one. */
    private static final double SAME = 2;
    /** So far it follows one, in blocks. */
    private static final double FOLLOWS = 14;
    /** How much of it has to be in sight. */
    private static final double SEEN = 0.3;

    private record Trace(Hider by, Kind kind, Location at, int until) {}

    private final Terrain land;
    private final Deque<Trace> traces = new ArrayDeque<>();

    Traces(Terrain land) {
        this.land = land;
    }

    /** @param at the middle of the block */
    void leave(Hider by, Kind kind, Location at, int age) {
        traces.removeIf(trace -> trace.by == by && trace.kind == kind && trace.at.distance(at) < SAME);
        traces.add(new Trace(by, kind, at, age + kind.lasts));
        if (traces.size() > MOST) traces.poll();
    }

    /** It looks around for one. @return whom it has found out about, or null */
    Hider find(Giant giant, Senses senses, Attention attention, int age) {
        double range = senses.range(Sense.TRACES);
        Location eyes = giant.eyes();
        for (Iterator<Trace> all = traces.iterator(); all.hasNext(); ) {
            Trace trace = all.next();
            if (age > trace.until || trace.kind == Kind.DOOR && !isOpen(trace.at)) {
                all.remove();
                continue;
            }
            if (trace.by.safe || giant.distance(trace.at) > range || senses.through(eyes, trace.at.getX(), trace.at.getY(), trace.at.getZ()) < SEEN) continue;
            all.remove();
            Location there = way(trace.at, trace.by.at);
            attention.notice(trace.by.id, Sense.TRACES, there.getX(), there.getY(), there.getZ(), 0.5, 0.7);
            return trace.by;
        }
        return null;
    }

    private boolean isOpen(Location at) {
        BlockState state = land.state(at.getBlockX(), at.getBlockY(), at.getBlockZ());
        return state != null && state.hasProperty(BlockStateProperties.OPEN) && state.getValue(BlockStateProperties.OPEN);
    }

    /** Some of the way from there to where they are now. */
    private static Location way(Location from, Location to) {
        double far = from.distance(to);
        return far <= FOLLOWS ? to : from.clone().add(to.toVector().subtract(from.toVector()).multiply(FOLLOWS / far));
    }
}
