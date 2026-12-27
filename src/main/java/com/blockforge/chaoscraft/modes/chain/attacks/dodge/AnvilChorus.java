package com.blockforge.chaoscraft.modes.chain.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

/**
 * Anvils rain on the yard to a smith's tune, three to a beat and one of them always meant for you.
 * Keep to the beat and keep moving out of the shadows.
 */
public class AnvilChorus extends ZoneScript {
    private static final int POOL = 6; // beats whose anvils can be in view at once
    private static final float[] TUNE = {0.8f, 1.0f, 1.2f, 0.9f, 1.1f, 1.33f, 1.5f, 1.2f};

    private int beats, fuse;
    private int[] land;
    private float[][] spot;
    private Bone[] anvils, shadows;
    private Bone smiths;
    private float radius;

    @Override
    protected void build() {
        beats = Math.round(stage.option("beats"));
        radius = stage.option("anvil-radius") * stage.size();
        // A bigger shadow takes longer to walk out of, so its anvil hangs longer
        fuse = Math.max(20, Math.round((26 + Math.max(0, radius - 1.6f) * 8) / stage.speed()));
        land = new int[beats];
        spot = new float[beats * 3][];
        anvils = new Bone[POOL * 3];
        shadows = new Bone[POOL * 3];
        int at = Math.max(stage.warn() + 6, fuse);
        for (int b = 0; b < beats; b++) {
            land[b] = at;
            // Two quick beats and a rest
            at += Math.round((b % 3 == 2 ? 20 : 11) / stage.speed());
        }
        for (int i = 0; i < POOL * 3; i++) {
            anvils[i] = bone();
            IronWorks.box(anvils[i], "netherite_block", 0, 0.2f, 0, 1.1f, 0.4f, 0.9f);
            IronWorks.box(anvils[i], "iron_block", 0, 0.65f, 0, 0.55f, 0.55f, 0.5f);
            IronWorks.box(anvils[i], "iron_block", 0, 1.15f, 0, 1.7f, 0.5f, 0.85f);
            IronWorks.box(anvils[i], "iron_block", 1.05f, 1.2f, 0, 0.55f, 0.28f, 0.5f);
            shadows[i] = bone();
            IronWorks.ring(shadows[i], "black_concrete", radius, 14, 0.18f, 0.05f, 0.04f);
            IronWorks.disc(shadows[i], "gray_stained_glass", radius * 0.75f, 0.03f, 0.03f);
        }
        smiths = bone();
        for (int s = 0; s < 4; s++) {
            double a = Math.PI / 2 * s + Math.PI / 4;
            float x = sin(a) * 10.5f;
            float z = cos(a) * 10.5f;
            IronWorks.box(smiths, "polished_blackstone", x, 0.5f, z, 1.6f, 1.0f, 1.2f);
            IronWorks.box(smiths, "iron_block", x, 1.2f, z, 1.9f, 0.4f, 1.0f);
            IronWorks.box(smiths, "blast_furnace", x * 1.15f, 0.75f, z * 1.15f, 1.5f, 1.5f, 1.5f).rotY(a);
            IronWorks.box(smiths, "iron_bars", x * 1.15f, 2.4f, z * 1.15f, 0.8f, 1.8f, 0.8f);
        }
        rail(fence(0));
    }

    @Override
    public Fence fence(int t) {
        return Fence.circle(0, 0, 8);
    }

    @Override
    public int duration() {
        return land[beats - 1] + 20;
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        for (int b = 0; b < beats; b++) {
            if (t < land[b] || t >= land[b] + 3) continue;
            for (int k = 0; k < 3; k++) {
                float[] p = spot[b * 3 + k];
                if (p != null) hits.add(new Hit.Circle(p[0], p[1], radius, 0, 2.5f));
            }
        }
        return hits;
    }

    private void aim(int b) {
        float px = stage.target.pos.x;
        float pz = stage.target.pos.z;
        spot[b * 3] = new float[]{px, pz};
        double a = stage.random.nextDouble() * Math.PI * 2;
        for (int k = 1; k < 3; k++) {
            double turn = a + k * 2.6;
            float away = 2.8f + stage.random.nextFloat() * 2.4f;
            spot[b * 3 + k] = new float[]{px + sin(turn) * away, pz + cos(turn) * away};
        }
        replan();
    }

    @Override
    protected void show(int t, Frame f) {
        f.bone(smiths).at(0, -3.4f * (1 - smooth(t / 20f)), 0);
        boolean[] used = new boolean[POOL * 3];
        for (int b = 0; b < beats; b++) {
            if (t == land[b] - fuse) {
                aim(b);
                f.sound("block.note_block.iron_xylophone", spot[b * 3][0], 4, spot[b * 3][1], 3f, TUNE[b % TUNE.length]);
            }
            int since = t - land[b];
            for (int k = 0; k < 3; k++) {
                float[] p = spot[b * 3 + k];
                if (p == null || since > 10) continue;
                int i = (b % POOL) * 3 + k;
                used[i] = true;
                float left = clamp01(-since / (float) fuse);
                f.bone(anvils[i]).at(p[0], 13 * (1 - (1 - left) * (1 - left)) - 2 * smooth((since - 4) / 6f), p[1])
                        .rotY(i * 1.3);
                f.bone(shadows[i]).at(p[0], 0, p[1]).scale(1 - 0.5f * left, 1, 1 - 0.5f * left);
                if (since == 0) {
                    f.sound("block.anvil.land", p[0], 0, p[1], 2f, TUNE[(b + k) % TUNE.length]);
                    f.particle("CRIT", p[0], 0.3f, p[1], 25, radius * 0.6f);
                    f.particle("LAVA", p[0], 0.3f, p[1], 5, 0.5f);
                }
            }
        }
        for (int i = 0; i < POOL * 3; i++) {
            if (!used[i]) {
                f.bone(anvils[i]).hide();
                f.bone(shadows[i]).hide();
            }
        }
        if (t == 0) f.sound("block.anvil.use", 0, 2, 0, 3f, 0.6f);
        if (t == Math.max(1, land[0] - fuse - 8)) f.notice("The anvil chorus: move on every beat", 0xFFA030);
    }

    @Override
    public int immunityTicks() {
        return 12;
    }
}
