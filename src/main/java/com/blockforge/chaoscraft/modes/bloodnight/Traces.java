package com.blockforge.chaoscraft.modes.bloodnight;

import com.blockforge.chaoscraft.api.terrain.Terrain;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import org.bukkit.Location;
import org.bukkit.entity.Item;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Iterator;

/** What players leave behind: open doors, used chests, fresh blocks, and what they throw away. When it finds one it knows which way somebody went. */
final class Traces {
    enum Kind {
        DOOR(BloodSetting.TRACE_DOOR, Sense.TRACES), CHEST(BloodSetting.TRACE_CHEST, Sense.TRACES), BLOCK(BloodSetting.TRACE_BLOCK, Sense.TRACES),
        ITEM(BloodSetting.TRACE_ITEM, Sense.DROPPED);

        /** For so long it can be found. */
        private final BloodSetting lasts;
        private final Sense why;

        Kind(BloodSetting lasts, Sense why) {
            this.lasts = lasts;
            this.why = why;
        }
    }

    private static final int MOST = 200;
    /** Closer to each other than this, in blocks, two of the same kind are only one, and two things that were thrown away. */
    private static final double SAME = 2, HEAP = 5;
    /** So far around something that is gone there can be another one it lay with, in blocks. */
    private static final double BESIDE = 2;
    /** How much of it has to be in sight. */
    private static final double SEEN = 0.3;
    /** A second one makes it only so much surer than the first one. */
    private static final double SECOND = 0.2;

    private static final class Trace {
        final Hider by;
        final Kind kind;
        final int until;
        Location at;
        /** What lies there, or null when it is about a block. */
        Item item;

        Trace(Hider by, Kind kind, Location at, Item item, int until) {
            this.by = by;
            this.kind = kind;
            this.at = at;
            this.item = item;
            this.until = until;
        }
    }

    private final Terrain land;
    private final BloodConfig config;
    private final Deque<Trace> traces = new ArrayDeque<>();

    Traces(Terrain land, BloodConfig config) {
        this.land = land;
        this.config = config;
    }

    /** @param at the middle of the block */
    void leave(Hider by, Kind kind, Location at, int age) {
        leave(by, kind, at, null, age);
    }

    /** Somebody has thrown something away. */
    void leave(Hider by, Item item, int age) {
        leave(by, Kind.ITEM, middle(item), item, age);
    }

    private void leave(Hider by, Kind kind, Location at, Item item, int age) {
        double same = kind == Kind.ITEM ? HEAP : SAME;
        traces.removeIf(trace -> trace.by == by && trace.kind == kind && trace.at.distance(at) < same);
        int lasts = config.ticks(kind.lasts);
        if (lasts <= 0) return;
        traces.add(new Trace(by, kind, at, item, age + lasts));
        if (traces.size() > MOST) traces.poll();
    }

    private static Location middle(Item item) {
        return item.getLocation().add(0, item.getHeight() / 2, 0);
    }

    /** It looks around for one. @return whom it has found out about, or null */
    Hider find(Giant giant, Senses senses, Attention attention, int age) {
        double tells = config.number(BloodSetting.TRACE_TELLS);
        Location eyes = giant.eyes();
        for (Iterator<Trace> all = traces.iterator(); all.hasNext(); ) {
            Trace trace = all.next();
            if (age > trace.until || !isThere(trace)) {
                all.remove();
                continue;
            }
            if (trace.by.safe || giant.distance(trace.at) > senses.range(trace.kind.why) || senses.through(eyes, trace.at.getX(), trace.at.getY(), trace.at.getZ()) < SEEN) continue;
            all.remove();
            Location there = way(trace.at, trace.by.at, config.number(BloodSetting.TRACE_FOLLOWS));
            attention.notice(trace.by.id, trace.kind.why, there.getX(), there.getY(), there.getZ(), tells, Math.min(1, tells + SECOND));
            return trace.by;
        }
        return null;
    }

    /** Has nobody closed the door or picked it up in the meantime? */
    private boolean isThere(Trace trace) {
        if (trace.kind == Kind.DOOR) return isOpen(trace.at);
        if (trace.item == null) return true;
        // When two of the same lie next to each other one of them is gone, but not what they were
        if (!trace.item.isValid()) trace.item = trace.at.getNearbyEntitiesByType(Item.class, BESIDE).stream().filter(Item::isValid).findAny().orElse(null);
        if (trace.item != null) trace.at = middle(trace.item);
        return trace.item != null;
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
