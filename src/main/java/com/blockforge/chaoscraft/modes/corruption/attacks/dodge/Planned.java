package com.blockforge.chaoscraft.modes.corruption.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * A zone attack whose hits are written into a timetable, either while it is built or as it goes
 * (always far enough ahead to be read), inside a yard marked by void shards.
 */
abstract class Planned extends ZoneScript {
    private final Map<Integer, List<Hit>> table = new HashMap<>();
    protected Fence yard;
    private Bone border;

    protected final void yard(Fence shape) {
        yard = shape;
        border = bone();
        Glitch.border(border, shape);
        boundary(border);
    }

    /** These zones hurt from tick {@code from} for {@code length} ticks. */
    protected final void plan(int from, int length, Hit... hits) {
        for (int t = from; t < from + length; t++) {
            table.computeIfAbsent(t, k -> new ArrayList<>()).addAll(List.of(hits));
        }
        replan();
    }

    /** Takes a zone back out, after whatever was going to cause it has been destroyed. */
    protected final void cancel(Hit hit) {
        table.values().forEach(list -> list.removeIf(hit::equals));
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
        if (border != null) {
            Fence now = fence(t);
            if (now == null) f.bone(border).hide();
            else Glitch.pose(f, border).at(now.x(), -1.6f * (1 - smooth(t / 10f)), now.z());
        }
        paint(t, f);
    }

    protected abstract void paint(int t, Frame f);

    @Override
    protected int warningColour() {
        return Glitch.PURPLE;
    }

    /** A length of time at the attack's speed. */
    protected final int ticks(float atNormalSpeed) {
        return Math.max(1, Math.round(atNormalSpeed / stage.speed()));
    }

    /** A ring of pieces that can be posed at any radius. */
    protected final Bone[] wave(String block, int pieces, float height) {
        Bone[] wave = new Bone[pieces];
        for (int i = 0; i < pieces; i++) {
            wave[i] = bone();
            wave[i].add(Glitch.box(block, 0, height / 2, 0, 1, height, 0.4f));
            wave[i].add(Glitch.box("sculk", 0, height * 0.2f, 0, 0.6f, height * 0.4f, 0.7f));
        }
        return wave;
    }

    protected static void poseWave(Frame f, Bone[] wave, float x, float z, float radius, float y) {
        float length = (float) (2 * Math.PI * radius / wave.length) * 1.08f;
        for (int i = 0; i < wave.length; i++) {
            double a = 2 * Math.PI * i / wave.length;
            if (radius < 0.2f) f.bone(wave[i]).hide();
            else Glitch.pose(f, wave[i]).at(x + sin(a) * radius, y, z + cos(a) * radius).rotY(a).scale(length, 1, 1);
        }
    }

    /** Keeps a spot a little inside a square of the given half width. */
    protected static float clampTo(float v, float half) {
        return Math.max(-half, Math.min(half, v));
    }
}
