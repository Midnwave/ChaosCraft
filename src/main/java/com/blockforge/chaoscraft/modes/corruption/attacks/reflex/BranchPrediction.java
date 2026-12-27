package com.blockforge.chaoscraft.modes.corruption.attacks.reflex;

import com.blockforge.chaoscraft.api.rig.*;

/**
 * A processor on a mast guesses where you will be and drops a data spike there: carry on as you are and
 * you walk into it. Turn or stop once the mark is down. Every third time it also marks where you stand.
 */
public class BranchPrediction extends Quick {
    private static final float YARD = 7.5f;
    private static final int POOL = 8;

    private int guesses, marks;
    private float radius;
    private int[] when;
    private final float[][] spot = new float[32][];
    private final int[] due = new int[32];
    private final float[][] path = new float[4][2];
    private Bone tower;
    private Bone[] reticles, spikes;

    @Override
    protected void build() {
        guesses = Math.round(stage.option("guesses"));
        radius = stage.option("radius") * stage.size();
        int gap = Math.round(stage.option("gap-ticks"));
        when = new int[guesses];
        int at = Math.max(2, stage.warn() - notice()) + 6;
        for (int i = 0; i < guesses; i++) {
            when[i] = at;
            at += Math.max(16, Math.round(lerp(gap, gap * 0.7f, i / (float) guesses) / stage.speed()));
        }
        tower = bone();
        for (int i = 0; i < 4; i++) {
            tower.add(box(i % 2 == 0 ? "polished_blackstone" : "crying_obsidian", 0, 0.6f + i * 1.1f, 0, 0.7f, 1.1f, 0.7f)
                    .rotY(i * 0.4));
        }
        tower.add(box("lime_terracotta", 0, 5.2f, 0, 2.4f, 1.8f, 0.4f));
        tower.add(box("black_concrete", 0, 5.2f, -0.24f, 1.3f, 1.0f, 0.12f));
        tower.add(box("sea_lantern", 0, 5.2f, -0.33f, 0.4f, 0.4f, 0.08f));
        for (int i = 0; i < 5; i++) {
            float x = -0.9f + i * 0.45f;
            tower.add(box("gold_block", x, 6.25f, 0, 0.14f, 0.4f, 0.14f));
            tower.add(box("gold_block", x, 4.15f, 0, 0.14f, 0.4f, 0.14f));
        }
        reticles = new Bone[POOL];
        spikes = new Bone[POOL];
        for (int i = 0; i < POOL; i++) {
            reticles[i] = bone();
            for (int k = 0; k < 8; k++) {
                float a = TAU * k / 8;
                reticles[i].add(box("lime_concrete", sin(a), 0.06f, cos(a), 0.8f, 0.08f, 0.12f).rotY(a));
                if (k % 2 == 0) reticles[i].add(box("lime_concrete", sin(a) * 0.75f, 0.06f, cos(a) * 0.75f, 0.1f, 0.08f, 0.5f).rotY(a));
            }
            spikes[i] = make(box("amethyst_block", 0, 0.9f, 0, 0.5f, 1.8f, 0.5f).rotY(0.78),
                    box("sea_lantern", 0, 2.0f, 0, 0.7f, 0.4f, 0.7f),
                    box("purple_stained_glass", 0, 3.2f, 0, 0.24f, 2.0f, 0.24f));
        }
        yard(Fence.circle(0, 0, YARD));
    }

    @Override
    public int duration() {
        return when[guesses - 1] + notice() + 18;
    }

    private void mark(int t, float x, float z) {
        float far = (float) Math.hypot(x, z);
        if (far > YARD) {
            x *= YARD / far;
            z *= YARD / far;
        }
        spot[marks] = new float[]{x, z};
        due[marks] = t + notice();
        marks++;
        plan(t + notice(), 4, new Hit.Circle(x, z, radius, 0, FULL));
    }

    @Override
    protected void paint(int t, Frame f) {
        // How you have moved over the last few ticks is all it has to go on
        float[] old = path[t % 4];
        float vx = t < 4 ? 0 : (px() - old[0]) / 4, vz = t < 4 ? 0 : (pz() - old[1]) / 4;
        old[0] = px();
        old[1] = pz();
        for (int i = 0; i < guesses; i++) {
            if (t != when[i]) continue;
            float x = px() + vx * notice(), z = pz() + vz * notice();
            mark(t, x, z);
            if (i % 3 == 2) mark(t, px(), pz());
            f.sound("block.note_block.pling", x, 1, z, 1.6f, 1.6f);
            for (int k = 1; k < 8; k++) {
                f.dust(0x40FF90, lerp(px(), x, k / 8f), 0.3f, lerp(pz(), z, k / 8f), 1, 0, 1.3f);
            }
        }
        float rise = smooth(t / 14f);
        pose(f, tower).at(0, -6.5f * (1 - rise), YARD + 1.5f);
        f.prop("eye", "item:ender_eye", 0, 7.1f - 6.5f * (1 - rise), YARD + 1.5f, 180, 1.6f);
        for (int i = 0; i < POOL; i++) hide(f, reticles[i], spikes[i]);
        for (int m = 0; m < marks; m++) {
            if (t >= due[m] + 6) continue;
            float x = spot[m][0], z = spot[m][1];
            float s = radius * (t < due[m] ? 1 + Math.max(0, due[m] - t - 6) * 0.01f : 1);
            pose(f, reticles[m % POOL]).at(x, 0, z).rotY(t * 0.08f).scale(s, 1, s);
            int left = due[m] - t;
            if (left <= 10) {
                float y = left <= 0 ? 0 : left * 0.9f;
                pose(f, spikes[m % POOL]).at(x, y, z);
            }
            if (left == 0) {
                f.sound("item.trident.throw", x, 1, z, 1.5f, 0.6f);
                f.sound("entity.generic.explode", x, 0.5f, z, 1f, 1.4f);
                f.particle("EXPLOSION", x, 0.6f, z, 2, 0.4f);
                f.particle("REVERSE_PORTAL", x, 0.5f, z, 30, radius * 0.5f);
            }
        }
    }

    @Override
    public int immunityTicks() {
        return 12;
    }
}
