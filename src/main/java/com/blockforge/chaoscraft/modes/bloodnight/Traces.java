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
        DOOR(BloodSetting.TRACE_DOOR), CHEST(BloodSetting.TRACE_CHEST), BLOCK(BloodSetting.TRACE_BLOCK);

        /** For so long it can be found. */
        private final BloodSetting lasts;

        Kind(BloodSetting lasts) {
            this.lasts = lasts;
        }
    }

    private static final int MOST = 200;
    /** Closer to each other than this, in blocks, two of the same kind are only one. */
    private static final double SAME = 2;
    /** How much of it has to be in sight. */
    private static final double SEEN = 0.3;
    /** A second one makes it only so much surer than the first one. */
    private static final double SECOND = 0.2;

    private record Trace(Hider by, Kind kind, Location at, int until) {}

    private final Terrain land;
    private final BloodConfig config;
    private final Deque<Trace> traces = new ArrayDeque<>();

    Traces(Terrain land, BloodConfig config) {
        this.land = land;
        this.config = config;
    }

    /** @param at the middle of the block */
    void leave(Hider by, Kind kind, Location at, int age) {
        traces.removeIf(trace -> trace.by == by && trace.kind == kind && trace.at.distance(at) < SAME);
        int lasts = config.ticks(kind.lasts);
        if (lasts <= 0) return;
        traces.add(new Trace(by, kind, at, age + lasts));
        if (traces.size() > MOST) traces.poll();
    }

    /** It looks around for one. @return whom it has found out about, or null */
    Hider find(Giant giant, Senses senses, Attention attention, int age) {
        double range = senses.range(Sense.TRACES), tells = config.number(BloodSetting.TRACE_TELLS);
        Location eyes = giant.eyes();
        for (Iterator<Trace> all = traces.iterator(); all.hasNext(); ) {
            Trace trace = all.next();
            if (age > trace.until || trace.kind == Kind.DOOR && !isOpen(trace.at)) {
                all.remove();
                continue;
            }
            if (trace.by.safe || giant.distance(trace.at) > range || senses.through(eyes, trace.at.getX(), trace.at.getY(), trace.at.getZ()) < SEEN) continue;
            all.remove();
            Location there = way(trace.at, trace.by.at, config.number(BloodSetting.TRACE_FOLLOWS));
            attention.notice(trace.by.id, Sense.TRACES, there.getX(), there.getY(), there.getZ(), tells, Math.min(1, tells + SECOND));
            return trace.by;
        }
        return null;
    }

    private boolean isOpen(Location at) {
        BlockState state = land.state(at.getBlockX(), at.getBlockY(), at.getBlockZ());
        return state != null && state.hasProperty(BlockStateProperties.OPEN) && state.getValue(BlockStateProperties.OPEN);
    }

    /** Some of the way from there to where they are now, so many blocks at most. */
    private static Location way(Location from, Location to, double most) {
        double far = from.distance(to);
        return far <= most ? to : from.clone().add(to.toVector().subtract(from.toVector()).multiply(most / far));
    }
}
