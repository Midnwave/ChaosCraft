package com.blockforge.chaoscraft.modes.bluemoon.attacks.unique;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.bluemoon.attacks.display.MoonKit;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * A dodge whose blows are settled as it goes, often aimed at where someone is standing: {@link #work}
 * commits them, {@link #hazards} says where they are, and warnings and the way out follow from that.
 */
abstract class MoonDodge extends DodgeScript {
    private final Map<Integer, List<Hit>> cache = new HashMap<>();

    /** Zones that hurt during tick {@code t}, from t and whatever has been committed. */
    protected abstract List<Hit> hazards(int t);

    /** Commits new blows. Every tick, before anything is drawn. */
    protected void work(int t, Frame f) {}

    /** Poses everything. */
    protected abstract void pose(int t, Frame f);

    /** Call after committing to a new blow. */
    protected final void replan() {
        cache.clear();
    }

    /** A time given in ticks at normal speed, at this speed. */
    protected final int ticks(float normal, int least) {
        return Math.max(least, Math.round(normal / stage.speed()));
    }

    protected final List<Hit> at(int t) {
        if (t < stage.warn() || t >= duration()) return List.of();
        return cache.computeIfAbsent(t, this::hazards);
    }

    /** How far ahead the outlines on the floor run. */
    protected int lead() {
        return 26;
    }

    protected int colour() {
        return MoonKit.FROST;
    }

    @Override
    protected final void frame(int t, Frame f) {
        work(t, f);
        pose(t, f);
        List<Hit> now = at(t);
        for (Hit hit : now) f.hit(hit);
        if (t % 4 != 0 || lead() <= 0) return;
        for (int ahead : new int[]{lead(), lead() / 2}) {
            for (Hit hit : at(t + ahead)) {
                if (f.warnings.size() < 36 && !now.contains(hit)
                        && f.warnings.stream().noneMatch(w -> w.zone().equals(hit))) {
                    f.warn(hit, colour());
                }
            }
        }
    }

    @Override
    public Coach coach(int t, Actor me) {
        return MoonKit.plan(this::at, t, me, fence(t), me.pos.x, me.pos.z, "Get clear!");
    }
}
