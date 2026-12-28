package com.blockforge.chaoscraft.modes.corruption.attacks.unique;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.corruption.attacks.display.Nimble;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * A job to get done while the machine fights back. Hazards go in a timetable (or come from
 * {@link #hazardsAt}); the coach does the job and steps round, over or under them.
 */
abstract class SysJob extends TaskScript {
    private static final int LEAD = 30;

    private final Map<Integer, List<Hit>> table = new HashMap<>();
    private final Nimble nimble = new Nimble();

    /** These zones hurt from tick {@code from} for {@code length} ticks. */
    protected final void plan(int from, int length, Hit... hits) {
        for (int t = from; t < from + length; t++) {
            table.computeIfAbsent(t, k -> new ArrayList<>()).addAll(List.of(hits));
        }
    }

    protected final List<Hit> planned(int t) {
        return table.getOrDefault(t, List.of());
    }

    /** What hurts at tick t, the job's own blast aside. */
    protected List<Hit> hazardsAt(int t) {
        return planned(t);
    }

    /** A length of time at the attack's speed. */
    protected final int ticks(float atNormalSpeed) {
        return Math.max(1, Math.round(atNormalSpeed / stage.speed()));
    }

    /** How long before it lands a hazard has to be planned for its outline to be read. */
    protected final int notice() {
        return Math.max(LEAD + 2, Math.min(60, stage.warn()));
    }

    /** Makes this tick's hazards hurt and outlines the coming ones. Call from look(). */
    protected final void hazards(int t, Frame f) {
        if (succeeded() || t >= deadline()) return;
        List<Hit> now = hazardsAt(t);
        for (Hit hit : now) f.hit(hit);
        if (t % 4 != 0) return;
        for (int ahead : new int[]{LEAD, LEAD / 2}) {
            for (Hit hit : hazardsAt(t + ahead)) {
                if (f.warnings.size() < 36 && !now.contains(hit)
                        && f.warnings.stream().noneMatch(w -> w.zone().equals(hit))) {
                    f.warn(hit, Sys.VIRUS);
                }
            }
        }
    }

    /** What the job asks for right now, hazards aside. */
    protected abstract Coach job(int t, Actor me);

    @Override
    public Coach coach(int t, Actor me) {
        Coach go = job(t, me);
        if (succeeded()) return go;
        Coach safe = nimble.advise(t, me, this::hazardsAt, leash(t), go);
        return go.jump() && !safe.sneak() ? safe.andJump() : safe;
    }

    /** Takes a stack of infection off everyone. */
    protected final void cureAll() {
        for (Actor actor : stage.actors) stage.release(actor);
    }
}
