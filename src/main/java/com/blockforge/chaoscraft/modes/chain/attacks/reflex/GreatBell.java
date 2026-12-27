package com.blockforge.chaoscraft.modes.chain.attacks.reflex;

import com.blockforge.chaoscraft.api.rig.*;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

/**
 * The great bell swings round the yard and tolls. Have a stone pillar between you and it when it does. Each
 * toll cracks the pillar you hid behind, so the next one has to be somewhere else.
 */
public class GreatBell extends Reflex {
    private static final int PILLARS = 5, SWING = 12;
    private static final float RING = 4, AWAY = 9.5f, EYE = 3.8f;

    private int gap;
    private float base;
    private int[] toll;
    private float[] angle;
    private int broken = -1, brokenAt;
    private final Bone[] pillars = new Bone[PILLARS], rubble = new Bone[PILLARS];
    private Bone bell, clapper;
    private Bone[] chain;

    @Override
    protected void build() {
        int tolls = Math.round(stage.option("tolls"));
        gap = beat(stage.option("toll-ticks"), 38);
        base = (float) (stage.random.nextDouble() * Math.PI * 2);
        toll = new int[tolls];
        angle = new float[tolls];
        int last = -1;
        for (int i = 0; i < tolls; i++) {
            toll[i] = stage.warn() + gap * (i + 1) - 10;
            int pick = stage.random.nextInt(last < 0 ? PILLARS : PILLARS - 1);
            if (last >= 0 && pick >= last) pick++;
            last = pick;
            // Midway between two pillars, so the middle of the yard is never sheltered
            angle[i] = (float) (base + Math.PI * 2 * pick / PILLARS + Math.PI / PILLARS);
        }
        float s = clampSize(0.85f, 1.2f);
        for (int i = 0; i < PILLARS; i++) {
            pillars[i] = bone();
            Gear.box(pillars[i], "stone_bricks", 0, 1.7f, 0, 1.3f, 3.4f, 1.3f);
            Gear.box(pillars[i], "deepslate_tiles", 0, 0.2f, 0, 1.6f, 0.4f, 1.6f);
            Gear.box(pillars[i], "deepslate_tiles", 0, 3.5f, 0, 1.55f, 0.3f, 1.55f);
            rubble[i] = bone();
            for (int k = 0; k < 6; k++) {
                double a = Math.PI * 2 * k / 6;
                Gear.box(rubble[i], "cobblestone", cos(a) * 0.6f, 0.18f, sin(a) * 0.6f, 0.5f, 0.36f, 0.45f)
                        .rotY(a * 2.3);
            }
        }
        bell = bone();
        float[][] tiers = {{2.6f, 0.4f, -1.5f}, {2.2f, 0.6f, -1.0f}, {1.8f, 0.8f, -0.3f}, {1.5f, 0.6f, 0.4f},
                {1.0f, 0.35f, 0.85f}};
        for (float[] tier : tiers) {
            Gear.box(bell, "waxed_copper_block", 0, tier[2] * s, 0, tier[0] * s, tier[1] * s, tier[0] * s);
            Gear.box(bell, "cut_copper", 0, tier[2] * s - 0.01f, 0, tier[0] * s, tier[1] * s * 0.9f, tier[0] * s)
                    .rotY(Math.PI / 4);
        }
        Gear.box(bell, "gold_block", 0, -1.72f * s, 0, 2.75f * s, 0.14f, 2.75f * s);
        Gear.box(bell, "dark_oak_log", 0, 1.35f * s, 0, 2.2f * s, 0.45f, 0.45f);
        clapper = bone();
        Gear.box(clapper, "iron_block", 0, -0.9f, 0, 0.16f, 1.8f, 0.16f);
        Gear.orb(clapper, "netherite_block", 0, -1.8f, 0, 0.35f);
        chain = rope(8, 0.5f);
        rail(fence(0));
    }

    private float[] pillar(int i) {
        double a = base + Math.PI * 2 * i / PILLARS;
        return new float[]{sin(a) * RING, cos(a) * RING};
    }

    @Override
    public Fence fence(int t) {
        return Fence.circle(0, 0, 7);
    }

    @Override
    public boolean givesCover(Bone bone) {
        for (Bone pillar : pillars) {
            if (pillar == bone) return true;
        }
        return false;
    }

    @Override
    public int duration() {
        return toll[toll.length - 1] + 20;
    }

    private Vector3f eye(int i) {
        return new Vector3f(sin(angle[i]) * AWAY, EYE, cos(angle[i]) * AWAY);
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        for (int i = 0; i < toll.length; i++) {
            if (t >= toll[i] && t < toll[i] + 3) hits.add(new Hit.Gaze(eye(i), 0, 0, 16));
        }
        return hits;
    }

    private int coming(int t) {
        for (int i = 0; i < toll.length; i++) {
            if (t < toll[i] + 3) return i;
        }
        return -1;
    }

    @Override
    protected void show(int t, Frame f) {
        blank(f);
        // The pillar that sheltered you cracks once the toll has passed
        for (int i = 0; i < toll.length - 1; i++) {
            if (t == toll[i] + 4) {
                int near = -1;
                float best = Float.MAX_VALUE;
                for (int p = 0; p < PILLARS; p++) {
                    float d = stage.target.distanceXZ(pillar(p)[0], pillar(p)[1]);
                    if (p != broken && d < best) {
                        best = d;
                        near = p;
                    }
                }
                broken = near;
                brokenAt = t;
                float[] p = pillar(near);
                f.sound("block.stone.break", p[0], 2, p[1], 3f, 0.5f);
                f.particle("POOF", p[0], 1.5f, p[1], 40, 0.9f);
                f.particle("LARGE_SMOKE", p[0], 2.5f, p[1], 15, 0.6f);
            }
        }
        float rise = smooth(t / 18f);
        for (int p = 0; p < PILLARS; p++) {
            float[] at = pillar(p);
            if (p == broken && t >= brokenAt) put(f, rubble[p], at[0], 0, at[1]);
            else put(f, pillars[p], at[0], -3.8f * (1 - rise), at[1]);
        }
        int i = coming(t);
        float a = angle[toll.length - 1];
        float swing = 0;
        if (i >= 0) {
            float from = i == 0 ? angle[0] + 1.5f : angle[i - 1];
            int moved = i == 0 ? 4 : toll[i - 1] + 5;
            a = from + wrap(angle[i] - from) * smooth((t - moved) / (float) SWING);
            int left = toll[i] - t;
            swing = left < 20 && left > 0 ? (float) (0.5 * Math.sin(left * 0.33)) : 0;
            if (t == toll[i] - 24) {
                f.sound("block.chain.hit", sin(angle[i]) * AWAY, 5, cos(angle[i]) * AWAY, 3f, 0.5f);
                f.notice("It is about to toll: get behind a pillar", 0xFFD060);
            }
            if (left > 0 && left < 24 && t % 3 == 0) {
                Vector3f eye = eye(i);
                for (int k = 3; k <= 7; k++) {
                    float u = k / 8f;
                    f.dust(0xFFD060, lerp(eye.x, stage.target.pos.x, u), lerp(eye.y, 1.2f, u),
                            lerp(eye.z, stage.target.pos.z, u), 1, 0.1f, 1.2f);
                }
            }
        }
        for (int k = 0; k < toll.length; k++) {
            if (t == toll[k]) {
                Vector3f eye = eye(k);
                f.sound("block.bell.use", eye.x, eye.y, eye.z, 4f, 0.5f);
                f.sound("block.bell.resonate", eye.x, eye.y, eye.z, 4f, 0.7f);
                for (int r = 1; r <= 3; r++) {
                    f.particle("SONIC_BOOM", eye.x * (1 - r * 0.22f), 2.2f, eye.z * (1 - r * 0.22f), 1, 0);
                }
            }
        }
        float x = sin(a) * AWAY, z = cos(a) * AWAY;
        float y = EYE + 6 * (1 - rise);
        put(f, bell, x, y, z).rotY(a).rotX(swing);
        put(f, clapper, x, y, z).rotY(a).rotX(-swing * 1.6);
        stretch(f, chain, x, y + 1.5f, z, x, 11, z);
    }

    @Override
    public int immunityTicks() {
        return 20;
    }

    @Override
    public Coach coach(int t, Actor me) {
        int i = coming(t);
        if (i < 0) return Coach.NONE;
        Vector3f eye = eye(i);
        float[] best = null;
        float nearest = Float.MAX_VALUE;
        for (int p = 0; p < PILLARS; p++) {
            if (p == broken) continue;
            float[] at = pillar(p);
            float dx = at[0] - eye.x, dz = at[1] - eye.z;
            float far = (float) Math.hypot(dx, dz);
            float x = at[0] + dx / far * 1.1f, z = at[1] + dz / far * 1.1f;
            float d = me.distanceXZ(x, z);
            if (d < nearest) {
                nearest = d;
                best = new float[]{x, z};
            }
        }
        return Coach.run(best[0], best[1], "Behind a pillar");
    }
}
