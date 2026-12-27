package com.blockforge.chaoscraft.api.rig;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * An attack whose whole danger is a list of zones per tick. Say what hurts when ({@link #danger}) and
 * how it looks ({@link #show}); warnings are drawn ahead of time and the dodge is worked out from the
 * zones, so what players are shown, what hurts them and how it is beaten always agree.
 *
 * <p>Blocks are looks only here: never mark a bone {@code danger()}, put every hit in {@code danger}.
 */
public abstract class ZoneScript extends DodgeScript {
    private final Map<Integer, List<Hit>> zones = new HashMap<>();
    private Dodger dodger;

    /**
     * What hurts during tick {@code t}. Must depend only on {@code t} and on choices made in
     * {@link #build()} (and on anything punched), so it can be asked about the future.
     */
    protected abstract List<Hit> danger(int t);

    /** Poses the blocks, plays sounds and particles for tick {@code t}. */
    protected abstract void show(int t, Frame f);

    /** How long before a zone hurts its outline appears on the floor. */
    protected int lead() {
        return Math.max(20, Math.min(40, stage.warn()));
    }

    protected int warningColour() {
        return 0xFF4030;
    }

    /** Forget what was worked out about the future, after something changes it (a punched target). */
    protected final void replan() {
        zones.clear();
    }

    /** {@link #danger}, with nothing before the warning is over or after the end. */
    protected final List<Hit> at(int t) {
        if (t < stage.warn() || t >= duration()) return List.of();
        return zones.computeIfAbsent(t, this::danger);
    }

    @Override
    protected final void frame(int t, Frame f) {
        show(t, f);
        for (Hit hit : at(t)) f.hit(hit);
        if (t % 4 == 0) {
            List<Hit> now = at(t);
            for (int ahead : new int[]{lead(), lead() / 2}) {
                for (Hit hit : at(t + ahead)) {
                    if (!now.contains(hit) && f.warnings.stream().noneMatch(w -> w.zone().equals(hit))) {
                        f.warn(hit, warningColour());
                    }
                }
            }
        }
    }

    @Override
    public Coach coach(int t, Actor me) {
        if (dodger == null) dodger = new Dodger(this::at, lead());
        return dodger.coach(t, me, fence(t));
    }
}
