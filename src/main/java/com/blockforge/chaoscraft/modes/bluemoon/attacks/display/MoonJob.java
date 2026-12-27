package com.blockforge.chaoscraft.modes.bluemoon.attacks.display;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * A job with something trying to stop it: {@link #hazards} are zones that hurt while the job runs, and
 * the coach walks to wherever {@link #goal} says while staying out of them.
 */
public abstract class MoonJob extends TaskScript {
    private final Map<Integer, List<Hit>> cache = new HashMap<>();

    /** Zones that hurt during tick {@code t}. Depends only on t and on things committed so far. */
    protected List<Hit> hazards(int t) {
        return List.of();
    }

    /** Places the coach keeps out of although they do no harm by themselves. */
    protected List<Hit> shun(int t) {
        return List.of();
    }

    protected abstract void pose(int t, Frame f);

    /** Where the job wants the player now, and what to punch. */
    protected abstract Coach goal(int t, Actor me);

    protected int warningColour() {
        return MoonKit.FROST;
    }

    /** Call after committing to a new hazard. */
    protected final void replan() {
        cache.clear();
    }

    /** A time given in ticks at normal speed, at this speed. */
    protected final int ticks(float normal, int least) {
        return Math.max(least, Math.round(normal / stage.speed()));
    }

    protected final List<Hit> hurting(int t) {
        if (t < stage.warn() || t >= deadline()) return List.of();
        return cache.computeIfAbsent(t, this::hazards);
    }

    @Override
    protected final void look(int t, Frame f) {
        pose(t, f);
        if (succeeded() || t >= deadline()) return;
        List<Hit> now = hurting(t);
        for (Hit hit : now) f.hit(hit);
        if (t % 4 != 0) return;
        for (int ahead : new int[]{24, 12}) {
            for (Hit hit : hurting(t + ahead)) {
                if (f.warnings.size() < 36 && !now.contains(hit)
                        && f.warnings.stream().noneMatch(w -> w.zone().equals(hit))) {
                    f.warn(hit, warningColour());
                }
            }
        }
    }

    @Override
    public Coach coach(int t, Actor me) {
        if (succeeded() || t >= deadline()) return Coach.NONE;
        Coach wish = goal(t, me);
        float x = wish.x() == null ? me.pos.x : wish.x();
        float z = wish.z() == null ? me.pos.z : wish.z();
        Coach way = MoonKit.plan(k -> {
            List<Hit> all = shun(k);
            if (all.isEmpty()) return hurting(k);
            List<Hit> both = new ArrayList<>(hurting(k));
            both.addAll(all);
            return both;
        }, t, me, fence(t), x, z, wish.tip());
        if (wish.look() != null) way = way.lookingAt(wish.look()[0], wish.look()[1]);
        if (wish.strike() != null) way = way.striking(wish.strike());
        return way;
    }
}
