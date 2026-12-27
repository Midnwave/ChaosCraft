package com.blockforge.chaoscraft.modes.chain.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

/**
 * Two spiked balls are whirled in a figure of eight that slowly turns. Stand in the eyes of the eight,
 * drifting round with them, and hop each chain as it drags across the floor.
 */
public class FigureEightFlail extends ZoneScript {
    private final Bone[] balls = new Bone[2];
    private final Bone[] chains = new Bone[2];
    private Bone post, track;
    private float wide, deep, ball, phase, turned;
    private int way;

    @Override
    protected void build() {
        float size = stage.size();
        wide = 6.2f * size;
        deep = 5.2f * size;
        ball = 1.05f * size;
        way = stage.random.nextBoolean() ? 1 : -1;
        turned = stage.random.nextFloat() * 6.283f;
        phase = (float) Math.PI / 2;

        post = bone();
        IronWorks.box(post, "netherite_block", 0, 0.2f, 0, 0.8f, 0.4f, 0.8f);
        IronWorks.box(post, "iron_block", 0, 1.1f, 0, 0.35f, 1.6f, 0.35f);
        IronWorks.ring(post, "gold_block", 0.55f, 10, 0.18f, 0.3f, 1.9f);
        IronWorks.orb(post, "polished_blackstone", 0, 2.2f, 0, 0.35f);

        // The eight itself, drawn on the floor
        track = bone();
        int pieces = 48;
        for (int i = 0; i < pieces; i++) {
            float[] a = local((float) (Math.PI * 2 * i / pieces));
            float[] b = local((float) (Math.PI * 2 * (i + 1) / pieces));
            IronWorks.beam(track, "polished_blackstone", a[0], 0.04f, a[1], b[0], 0.04f, b[1], 0.14f);
        }
        for (int i = 0; i < 2; i++) {
            balls[i] = bone();
            IronWorks.spikedBall(balls[i], 0, 0, 0, ball);
            IronWorks.ring(balls[i], "iron_block", ball * 0.9f, 12, 0.14f, 0.2f, 0);
            chains[i] = bone();
            for (int k = 0; k < 8; k++) {
                IronWorks.box(chains[i], "iron_chain[axis=z]", 0, 0, (k + 0.5f) / 8, 0.5f, 0.5f, 0.127f);
            }
        }
        rail(fence(0));
    }

    private float[] local(float s) {
        return new float[]{wide * sin(s), deep / 2 * sin(2 * s)};
    }

    /** Where ball i is on the floor on a tick. */
    private float[] at(int i, int t) {
        int since = Math.max(0, t - stage.warn());
        float s = phase + (float) Math.PI * i
                + (float) (Math.PI * 2 / stage.option("loop-ticks")) * stage.speed() * since;
        float[] p = local(s);
        double turn = heading(t);
        return new float[]{p[0] * cos(turn) + p[1] * sin(turn), -p[0] * sin(turn) + p[1] * cos(turn)};
    }

    private double heading(int t) {
        return turned + way * stage.option("turn-speed") * stage.speed() * Math.max(0, t - stage.warn());
    }

    @Override
    public Fence fence(int t) {
        return Fence.circle(0, 0, wide - 0.1f);
    }

    @Override
    public int duration() {
        return stage.warn() + Math.round(stage.option("active-ticks")) + 10;
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        if (t >= duration() - 10) return hits;
        for (int i = 0; i < 2; i++) {
            float[] p = at(i, t);
            hits.add(new Hit.Circle(p[0], p[1], ball, 0, ball * 2));
            hits.add(new Hit.Lane(0, 0, p[0], p[1], 0.3f, 0, 0.55f));
        }
        return hits;
    }

    @Override
    protected void show(int t, Frame f) {
        int warn = stage.warn();
        float drop = clamp01(t / (warn * 0.6f));
        float lift = 12 * (1 - drop * drop) + 14 * smooth((t - duration() + 10) / 10f);
        boolean live = t >= warn && t < duration() - 10;
        f.bone(post).at(0, -2.6f * (1 - smooth(t / 12f)), 0).rotY(live ? t * 0.1 : 0);
        f.bone(track).at(0, 0, 0).rotY(heading(t));
        for (int i = 0; i < 2; i++) {
            float[] p = at(i, t);
            float length = (float) Math.hypot(p[0], p[1]);
            f.bone(balls[i]).at(p[0], ball + lift, p[1]).rotY(t * 0.2 * (i == 0 ? 1 : -1));
            f.bone(chains[i]).at(0, 0.3f + lift, 0).rotY(Math.atan2(p[0], p[1])).scale(1, 1, Math.max(0.05f, length));
            if (live && t % 3 == 0) f.particle("CRIT", p[0], 0.2f, p[1], 6, ball * 0.5f);
            if (live && (t + i * 4) % 9 == 0) f.sound("block.chain.step", p[0], 1, p[1], 2.5f, 0.6f);
            if (live && length < 0.9f) f.sound("entity.player.attack.sweep", 0, 1, 0, 2f, 0.5f);
        }
        if (t == 0) f.sound("block.chain.place", 0, 3, 0, 3f, 0.5f);
        if (t == (int) (warn * 0.6f)) f.sound("block.anvil.land", 0, 0, 0, 3f, 0.6f);
        if (t == warn - 14) f.notice("Ride the eyes of the eight and hop the chains", 0xFFA030);
    }

    @Override
    public int immunityTicks() {
        return 14;
    }
}
