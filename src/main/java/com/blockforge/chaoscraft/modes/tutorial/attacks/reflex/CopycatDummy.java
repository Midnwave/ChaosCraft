package com.blockforge.chaoscraft.modes.tutorial.attacks.reflex;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

/**
 * Straw dummies on springs copy your every step a moment late, and bonk whatever is where you just
 * were. Never stop, and do not double back onto your own trail.
 */
class CopycatDummy extends DodgeScript {
    private static final float LOOP = 3.4f;
    private static final String[] SHIRTS = {"red_wool", "blue_wool", "lime_wool"};

    private final List<float[]> trail = new ArrayList<>();
    private Bone[] dummies;
    private Bone mat;
    private int[] lags;
    private int chase;
    private float size;

    @Override
    protected void build() {
        chase = Math.round(stage.option("chase-ticks"));
        size = stage.size();
        int lag = Math.max(18, Math.min(55, Kit.beat(stage, stage.option("lag-ticks"), 18)));
        int count = Math.round(stage.option("copies"));
        lags = new int[count];
        dummies = new Bone[count];
        for (int k = 0; k < count; k++) {
            lags[k] = Math.min(58, lag + k * 12);
            float s = 0.75f * size;
            Bone bone = bone();
            for (int i = 0; i < 4; i++) {
                bone.add(Kit.box("iron_block", 0, (0.08f + i * 0.14f) * s, 0, 0.5f * s, 0.06f * s, 0.5f * s)
                        .rotY(i * 0.7));
            }
            bone.add(Kit.box("hay_block", 0, 1.05f * s, 0, 0.8f * s, 0.9f * s, 0.55f * s));
            bone.add(Kit.box(SHIRTS[k], 0, 0.95f * s, 0.01f * s, 0.86f * s, 0.45f * s, 0.6f * s));
            bone.add(Kit.box("stripped_oak_log[axis=x]", 0, 1.35f * s, 0, 1.8f * s, 0.18f * s, 0.18f * s));
            bone.add(Kit.box("carved_pumpkin[facing=south]", 0, 1.9f * s, 0, 0.66f * s, 0.66f * s, 0.66f * s));
            bone.add(Kit.box(SHIRTS[k], 0, 2.3f * s, 0, 0.5f * s, 0.18f * s, 0.5f * s));
            dummies[k] = bone;
        }
        mat = bone();
        mat.add(Kit.box("light_blue_concrete", 0, 0.015f, 0, 3.4f, 0.03f, 3.4f));
        mat.add(Kit.box("light_blue_concrete", 0, 0.016f, 0, 3.4f, 0.03f, 3.4f).rotY(Math.PI / 4));
        mat.add(Kit.box("white_concrete", 0, 0.035f, 0, 1.6f, 0.02f, 0.3f));
        mat.add(Kit.box("white_concrete", 0, 0.035f, 0, 0.3f, 0.02f, 1.6f));
        rail(fence(0));
    }

    @Override
    public Fence fence(int t) {
        return Fence.circle(0, 0, 5.5f);
    }

    @Override
    public int duration() {
        return stage.warn() + chase + 24;
    }

    @Override
    protected void frame(int t, Frame f) {
        Kit.countIn(stage, t, f);
        trail.add(new float[]{stage.target.pos.x, stage.target.pos.z});
        float sink = 6 * (1 - smooth(t / 18f)) + 7 * smooth((t - duration() + 18) / 16f);
        f.bone(mat).at(0, -sink, 0);
        if (t == stage.warn() - 30) f.notice("It copies you. Keep moving!", 0xFFD040);
        for (int k = 0; k < dummies.length; k++) {
            int then = t - lags[k];
            Frame.State state = f.bone(dummies[k]);
            if (then < 8) {
                state.hide();
                continue;
            }
            float[] at = trail.get(then);
            float[] before = trail.get(then - 3);
            float[] soon = trail.get(Math.min(t, then + 6));
            float dx = at[0] - before[0], dz = at[1] - before[1];
            float yaw = dx * dx + dz * dz < 0.01f
                    ? (float) Math.atan2(stage.target.pos.x - at[0], stage.target.pos.z - at[1])
                    : (float) Math.atan2(dx, dz);
            float hop = Math.abs(sin((t + k * 3) * Math.PI / 8));
            state.at(at[0], hop * 0.35f - sink, at[1]).rotY(yaw).scale(1, 0.85f + 0.15f * hop, 1);
            if ((t + k * 3) % 8 == 0 && t < stage.warn() + chase) {
                f.sound("block.slime_block.fall", at[0], 0, at[1], 1.2f, 0.7f + k * 0.2f);
                f.particle("POOF", at[0], 0.1f, at[1], 3, 0.3f);
            }
            if (t % 3 == 0) f.dust(0xFF8030, soon[0], 0.15f, soon[1], 2, 0.1f, 1.3f);
            if (t >= stage.warn() && t < stage.warn() + chase) {
                f.hit(new Hit.Circle(at[0], at[1], 0.65f * Math.min(1.3f, size), 0, 2.2f));
            }
        }
        if (t == stage.warn()) f.sound("block.note_block.banjo", 0, 1, 0, 2f, 0.8f);
        Kit.cheer(t, duration(), f);
    }

    @Override
    public Coach coach(int t, Actor me) {
        double mine = Math.atan2(me.pos.x, me.pos.z);
        // Out to a wide loop first, then round and round it
        double next = me.distanceXZ(0, 0) < 2.2f ? mine : mine + 0.55;
        return Coach.run(sin(next) * LOOP, cos(next) * LOOP, "Keep running round");
    }
}
