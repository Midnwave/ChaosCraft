package com.blockforge.chaoscraft.modes.freezingice.attacks.reflex;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

import static com.blockforge.chaoscraft.modes.freezingice.attacks.display.IceShapes.*;

/**
 * Something swims under the floor. A black crack races through the ice at you, narwhal tusks punch up
 * along it one after another, and the beast breaches where it ends.
 */
final class NarwhalLances extends Reflex {
    private static final int TUSKS = 12, POOLS = 3;
    private static final float STEP = 1.5f, BACK = 8.5f;

    private float[] way;
    private float[][] through;
    private int gap, crack, step;
    private float radius;
    private final Bone[][] tusks = new Bone[POOLS][TUSKS];
    private final Bone[] cracks = new Bone[POOLS];
    private final Bone[] heads = new Bone[POOLS];

    @Override
    protected void make() {
        int n = count("lances");
        way = new float[n];
        through = new float[n][];
        for (int i = 0; i < n; i++) way[i] = random(0, (float) (Math.PI * 2));
        gap = paced(stage.option("gap"), 24);
        crack = paced(stage.option("crack-ticks"), 18);
        step = Math.round(clamp(2 / stage.speed(), 1, 3));
        radius = clamp(0.85f * stage.size(), 0.65f, 1.35f);
        for (int p = 0; p < POOLS; p++) {
            for (int k = 0; k < TUSKS; k++) {
                Bone tusk = tusks[p][k] = bone();
                box(tusk, "bone_block", 0, 0.5f, 0, 0.55f, 1.0f, 0.55f);
                box(tusk, "quartz_block", 0, 1.3f, 0, 0.36f, 0.9f, 0.36f).rotY(0.7);
                box(tusk, "smooth_quartz", 0, 2.1f, 0, 0.18f, 0.9f, 0.18f).rotY(1.4);
                box(tusk, "ice", 0.4f, 0.15f, 0.2f, 0.5f, 0.3f, 0.5f).rotY(0.5).rotZ(0.4);
                box(tusk, "packed_ice", -0.35f, 0.12f, -0.3f, 0.4f, 0.24f, 0.4f).rotY(1.1).rotZ(-0.5);
            }
            cracks[p] = bone();
            bar(cracks[p], "blue_ice", 0.14f);
            Bone head = heads[p] = bone();
            orb(head, "light_gray_concrete", 0, 0, 0, 1.0f);
            orb(head, "gray_concrete", 0, -0.2f, -1.2f, 0.8f);
            box(head, "black_concrete", -0.95f, 0.2f, 0.3f, 0.12f, 0.24f, 0.24f);
            box(head, "black_concrete", 0.95f, 0.2f, 0.3f, 0.12f, 0.24f, 0.24f);
            beam(head, "quartz_block", 0, 0.2f, 0.8f, 0, 0.5f, 3.4f, 0.2f);
        }
    }

    private int start(int i) {
        return stage.warn() + i * gap;
    }

    private int burst(int i, int k) {
        return start(i) + crack + k * step;
    }

    @Override
    public int duration() {
        return burst(way.length - 1, TUSKS) + 16;
    }

    /** A point s blocks along lance i, zero being where the player stood when it set off. */
    private float[] at(int i, float s) {
        return new float[]{through[i][0] + sin(way[i]) * s, through[i][1] + cos(way[i]) * s};
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        for (int i = 0; i < way.length; i++) {
            if (through[i] == null) continue;
            for (int k = 0; k < TUSKS; k++) {
                if (t < burst(i, k) || t >= burst(i, k) + 3) continue;
                float[] p = at(i, k * STEP - BACK);
                hits.add(new Hit.Circle(p[0], p[1], radius, 0, 2.5f));
            }
        }
        return hits;
    }

    @Override
    protected void pose(int t, Frame f) {
        boolean[] used = new boolean[POOLS];
        for (int i = 0; i < way.length; i++) {
            int u = t - start(i);
            if (u == 0) {
                through[i] = new float[]{stage.target.pos.x, stage.target.pos.z};
                replan();
                f.sound("block.deepslate.break", at(i, -BACK)[0], 0, at(i, -BACK)[1], 4f, 0.5f);
                f.sound("entity.dolphin.play", through[i][0], 0, through[i][1], 3f, 0.5f);
            }
            int end = crack + TUSKS * step + 14;
            if (through[i] == null || u >= end) continue;
            int p = i % POOLS;
            used[p] = true;
            float run = Math.min(1, u / (float) crack * 1.6f);
            float[] a = at(i, -BACK), b = at(i, -BACK + run * (TUSKS - 1) * STEP + 0.1f);
            stretch(f, cracks[p], a[0], 0.06f, a[1], b[0], 0.06f, b[1]);
            if (u < crack && t % 2 == 0) f.particle("BUBBLE_POP", b[0], 0.2f, b[1], 8, 0.4f);
            for (int k = 0; k < TUSKS; k++) {
                float[] q = at(i, k * STEP - BACK);
                int v = t - burst(i, k);
                Frame.State tusk = f.bone(tusks[p][k]);
                if (v < -2 || v > 10) {
                    tusk.hide();
                    continue;
                }
                float high = v < 0 ? (v + 2) / 2f * 0.6f : v < 6 ? 1 : 1 - (v - 6) / 4f;
                tusk.at(q[0], -2.6f * (1 - high), q[1]).rotY(way[i] + k).rotZ((k % 2 == 0 ? 0.14f : -0.14f));
                if (v == 0) {
                    f.particle("ITEM_SNOWBALL", q[0], 0.4f, q[1], 8, 0.5f);
                    if (k % 2 == 0) f.sound("block.glass.break", q[0], 1, q[1], 2.5f, 0.7f + k * 0.04f);
                    if (k % 3 == 0) chill(f, 2, q[0], q[1], radius);
                }
            }
            Frame.State head = f.bone(heads[p]);
            int v = t - burst(i, TUSKS - 1);
            if (v < 0 || v > 14) {
                head.hide();
            } else {
                float[] q = at(i, (TUSKS - 1) * STEP - BACK + 1 + v * 0.12f);
                head.at(q[0], -1.5f + 3.2f * sin(Math.PI * v / 14f), q[1]).rotY(way[i]).rotX(-0.7f + v * 0.1f);
                if (v == 0) {
                    f.sound("entity.dolphin.splash", q[0], 1, q[1], 4f, 0.5f);
                    f.particle("SPLASH", q[0], 0.5f, q[1], 40, 1.2f);
                }
            }
        }
        for (int p = 0; p < POOLS; p++) {
            if (used[p]) continue;
            f.bone(cracks[p]).hide();
            f.bone(heads[p]).hide();
            for (Bone tusk : tusks[p]) f.bone(tusk).hide();
        }
    }
}
