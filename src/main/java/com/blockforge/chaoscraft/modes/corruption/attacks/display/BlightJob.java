package com.blockforge.chaoscraft.modes.corruption.attacks.display;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * A job to get done while the place fights back. Hazards go in a timetable; the coach follows the job
 * while the way is clear and steps round, over or under the hazards when it is not.
 */
public abstract class BlightJob extends TaskScript {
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

    /** Forgets every hazard still to come. */
    protected final void calm(int from) {
        table.keySet().removeIf(t -> t >= from);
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
        List<Hit> now = planned(t);
        for (Hit hit : now) f.hit(hit);
        if (t % 4 != 0) return;
        for (int ahead : new int[]{LEAD, LEAD / 2}) {
            for (Hit hit : planned(t + ahead)) {
                if (f.warnings.size() < 36 && !now.contains(hit)
                        && f.warnings.stream().noneMatch(w -> w.zone().equals(hit))) {
                    f.warn(hit, Rot.PURPLE);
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
        return nimble.advise(t, me, this::planned, leash(t), go);
    }
}
