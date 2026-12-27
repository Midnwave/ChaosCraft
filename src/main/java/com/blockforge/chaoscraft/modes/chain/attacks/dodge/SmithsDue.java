package com.blockforge.chaoscraft.modes.chain.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

/**
 * The great forge hammer comes for your head, again and again. Every blow leaves a molten crater that
 * stays, so lead it round the yard with care or you will run out of floor. Some blows ring the ground.
 */
public class SmithsDue extends ZoneScript {
    private static final float ARM = 7;
    private static final float HEAD = 0.9f;
    private static final int FALL = 5, STAY = 9, LIFT = 8;
    private static final float SHOCK = 0.38f;

    private int count;
    private float blast, crater;
    private float[][] at;
    private Bone[] craters;
    private Bone hammer;
    private int[] starts, warnings;

    @Override
    protected void build() {
        count = Math.round(stage.option("slams"));
        blast = 2.3f * stage.size();
        crater = stage.option("crater-radius") * stage.size();
        at = new float[count][];
        craters = new Bone[count];
        starts = new int[count];
        warnings = new int[count];
        int start = 0;
        for (int i = 0; i < count; i++) {
            warnings[i] = Math.max(26, Math.round(stage.warn() * (i == 0 ? 1f : 0.9f)));
            starts[i] = start;
            start += warnings[i] + FALL + STAY + LIFT;
            craters[i] = bone();
            IronWorks.disc(craters[i], "magma_block", crater, 0.12f, 0.06f);
            for (int k = 0; k < 10; k++) {
                double a = Math.PI * 2 * k / 10 + i;
                IronWorks.box(craters[i], k % 2 == 0 ? "blackstone" : "polished_blackstone", sin(a) * crater, 0.22f,
                        cos(a) * crater, 0.55f, 0.45f, 0.4f).rotY(a).rotZ((k % 3 - 1) * 0.3);
            }
            IronWorks.box(craters[i], "shroomlight", 0, 0.1f, 0, crater * 0.6f, 0.16f, crater * 0.6f).rotY(Math.PI / 4);
        }

        // Pivot at the bone's origin, the head out along -z
        hammer = bone();
        IronWorks.box(hammer, "stripped_dark_oak_log[axis=z]", 0, 0, -ARM / 2, 0.55f, 0.55f, ARM);
        IronWorks.box(hammer, "netherite_block", 0, 0, -ARM, 3.4f, 1.8f, 2.6f);
        for (int side = -1; side <= 1; side += 2) {
            IronWorks.box(hammer, "iron_block", side * 1.85f, 0, -ARM, 0.5f, 2.0f, 2.9f);
            IronWorks.box(hammer, "iron_block", 0, side * 0.98f, -ARM, 1.0f, 0.24f, 2.9f);
        }
        IronWorks.box(hammer, "gold_block", 0, 0, -ARM, 0.6f, 2.1f, 0.6f).rotY(Math.PI / 4);
        IronWorks.box(hammer, "iron_block", 0, 0, 0, 0.9f, 0.9f, 0.9f);
        IronWorks.box(hammer, "polished_blackstone", 0, 0, -ARM * 0.45f, 0.75f, 0.75f, 0.5f);
        rail(fence(0));
    }

    private boolean rings(int i) {
        return stage.option("shock-rings") >= 1 && i % 2 == 1;
    }

    private int lands(int i) {
        return starts[i] + warnings[i] + FALL;
    }

    @Override
    public Fence fence(int t) {
        return Fence.circle(0, 0, 7.8f);
    }

    @Override
    public int duration() {
        return lands(count - 1) + STAY + 20;
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            if (at[i] == null) continue;
            int since = t - lands(i);
            if (since >= -1 && since < 3) hits.add(new Hit.Circle(at[i][0], at[i][1], blast, 0, 3));
            if (since >= 3) hits.add(new Hit.Circle(at[i][0], at[i][1], crater, 0, 2));
            if (rings(i) && since >= 0 && since < 26) {
                hits.add(new Hit.Ring(at[i][0], at[i][1], blast + since * SHOCK, 0.4f, 0, 0.5f));
            }
        }
        return hits;
    }

    @Override
    protected void show(int t, Frame f) {
        int i = 0;
        while (i + 1 < count && t >= starts[i + 1]) i++;
        if (t == starts[i] && at[i] == null) {
            at[i] = new float[]{stage.target.pos.x, stage.target.pos.z};
            replan();
        }
        int tick = t - starts[i];
        float x = at[i][0];
        float z = at[i][1];

        // Where it swung from last, so it travels rather than jumps
        float ease = smooth(tick / 10f);
        float fromX = i == 0 ? x : at[i - 1][0];
        float fromZ = i == 0 ? z : at[i - 1][1];
        float px = lerp(fromX, x, ease);
        float pz = lerp(fromZ, z, ease);
        float raise;
        if (tick < warnings[i]) raise = 1.55f + 0.35f * smooth(tick / (float) warnings[i]);
        else if (tick < warnings[i] + FALL) {
            float s = (tick - warnings[i] + 1f) / FALL;
            raise = 1.9f * (1 - s * s);
        } else if (tick < warnings[i] + FALL + STAY) raise = 0;
        else raise = 1.55f * smooth((tick - warnings[i] - FALL - STAY) / (float) LIFT);
        float come = i == 0 ? 10 * (1 - smooth(t / 14f)) : 0;
        Frame.State state = f.bone(hammer).at(px, HEAD + come, pz + ARM).rotX(raise);
        if (t > lands(count - 1) + STAY + 6) state.hide();

        for (int k = 0; k < count; k++) {
            Frame.State mark = f.bone(craters[k]);
            if (at[k] == null || t < lands(k) || t >= duration() - 4) {
                mark.hide();
                continue;
            }
            mark.at(at[k][0], 0, at[k][1]);
            if ((t + k * 3) % 8 == 0) f.particle("FLAME", at[k][0], 0.6f, at[k][1], 6, crater * 0.45f);
            if (rings(k) && t - lands(k) >= 0 && t - lands(k) < 26 && t % 2 == 0) {
                float r = blast + (t - lands(k)) * SHOCK;
                for (int n = 0; n < 16; n++) {
                    double a = Math.PI * 2 * n / 16 + t * 0.1;
                    f.particle("CRIT", at[k][0] + sin(a) * r, 0.2f, at[k][1] + cos(a) * r, 2, 0.15f);
                }
            }
        }

        if (tick == 0) f.sound("entity.iron_golem.step", x, 3, z, 3f, 0.5f);
        if (tick == warnings[i] - 8) f.sound("block.grindstone.use", x, 6, z, 3f, 0.6f);
        if (tick == warnings[i] + FALL) {
            f.sound("item.mace.smash_ground_heavy", x, 0, z, 3f, 0.5f);
            f.sound("block.anvil.land", x, 0, z, 3f, 0.6f);
            f.particle("EXPLOSION", x, 0.5f, z, 6, blast * 0.5f);
            f.particle("LAVA", x, 0.5f, z, 30, blast * 0.5f);
        }
    }
}
