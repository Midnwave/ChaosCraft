package com.blockforge.chaoscraft.modes.corruption.attacks.display;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * A zone attack whose hits are written into a timetable, while it is built or as it goes (always far
 * enough ahead to be read), inside a yard ringed with dead roots.
 */
public abstract class Blight extends ZoneScript {
    private final Map<Integer, List<Hit>> table = new HashMap<>();
    private Fence yard;
    private Bone border;

    protected final void yard(Fence shape) {
        yard = shape;
        border = bone();
        Rot.border(border, shape);
        boundary(border);
    }

    /** These zones hurt from tick {@code from} for {@code length} ticks. */
    protected final void plan(int from, int length, Hit... hits) {
        for (int t = from; t < from + length; t++) {
            table.computeIfAbsent(t, k -> new ArrayList<>()).addAll(List.of(hits));
        }
        replan();
    }

    protected final List<Hit> planned(int t) {
        return table.getOrDefault(t, List.of());
    }

    @Override
    protected List<Hit> danger(int t) {
        return planned(t);
    }

    @Override
    public Fence fence(int t) {
        return yard;
    }

    @Override
    protected final void show(int t, Frame f) {
        if (border != null) Rot.pose(f, border).at(0, -1.6f * (1 - smooth(t / 10f)), 0);
        paint(t, f);
    }

    protected abstract void paint(int t, Frame f);

    @Override
    protected int warningColour() {
        return Rot.PURPLE;
    }

    /** A length of time at the attack's speed. */
    protected final int ticks(float atNormalSpeed) {
        return Math.max(1, Math.round(atNormalSpeed / stage.speed()));
    }

    /** How long before it lands a strike has to be planned for its outline to be read. */
    protected final int notice() {
        return Math.max(lead() + 2, Math.min(60, stage.warn()));
    }
}
