package com.blockforge.chaoscraft.modes.freezingice.attacks.display;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.*;

/**
 * A job done while the cold tries to stop you. {@link #hazards} says what hurts meanwhile; warnings are
 * drawn ahead of it, and the coach goes about the job while keeping out of it.
 */
public abstract class FrostJob extends TaskScript {
    private final Map<Integer, List<Hit>> zones = new HashMap<>();
    private Route route;

    /** What hurts during tick {@code t}. Must depend only on {@code t} and on things already decided. */
    protected List<Hit> hazards(int t) {
        return List.of();
    }

    /** Draws everything, every tick. */
    protected abstract void pose(int t, Frame f);

    /** Where the job wants a player and what to punch, ignoring the hazards. */
    protected abstract Coach wish(int t, Actor me);

    /** How long before a hazard bites its outline shows: long, as the floor is slippery. */
    protected int lead() {
        return Math.max(26, Math.min(36, stage.warn()));
    }

    /** Call after deciding something that changes what will hurt. */
    protected final void replan() {
        zones.clear();
    }

    protected final List<Hit> at(int t) {
        if (t < stage.warn() || t >= deadline() || succeeded()) return List.of();
        return zones.computeIfAbsent(t, this::hazards);
    }

    @Override
    protected final void look(int t, Frame f) {
        pose(t, f);
        if (succeeded()) return;
        List<Hit> live = at(t);
        for (Hit hit : live) f.hit(hit);
        if (t % 4 == 0) {
            for (int ahead : new int[]{lead(), lead() / 2}) {
                for (Hit hit : at(t + ahead)) {
                    if (f.warnings.size() < 36 && !live.contains(hit)
                            && f.warnings.stream().noneMatch(w -> w.zone().equals(hit))) {
                        f.warn(hit, 0xFF4030);
                    }
                }
            }
        }
    }

    @Override
    public Coach coach(int t, Actor me) {
        if (succeeded() || t >= deadline()) return Coach.NONE;
        if (route == null) route = new Route(this::at);
        return route.steer(t, me, fence(t), wish(t, me));
    }
}
