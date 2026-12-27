package com.blockforge.chaoscraft.modes.corruption.attacks.reflex;

import com.blockforge.chaoscraft.api.rig.*;

/**
 * A cooling fan as wide as a house, lying round you: run round with the gap between two blades as it
 * spins up, and turn with it when it brakes and runs backwards.
 */
public class Overclock extends Quick {
    private static final float HUB = 4, OUTER = 6.6f;

    private int blades, run;
    private float wide, step;
    /** Where the first blade starts, tick by tick. */
    private float[] turn;
    private boolean[] braking;
    private Bone hub;
    private Bone[] fan;

    @Override
    protected void build() {
        blades = Math.round(stage.option("blades"));
        run = Math.round(stage.option("run-ticks"));
        int reversals = Math.round(stage.option("reversals"));
        float top = Math.min(0.06f, stage.option("top-speed") * stage.speed());
        step = TAU / blades;
        wide = (float) Math.min(Math.toRadians(40), step - Math.toRadians(60));
        int length = stage.warn() + run + 16;
        turn = new float[length + 8];
        braking = new boolean[length + 8];
        float dir = stage.random.nextBoolean() ? 1 : -1;
        int every = run / (reversals + 1);
        float mine = towards(0, HUB, stage.target.pos.x, stage.target.pos.z);
        // The nearest blade starts a little behind the player
        float a = dir > 0 ? mine - 0.55f - wide : mine + 0.55f;
        float speed = dir * 0.022f;
        for (int t = 0; t < turn.length; t++) {
            int into = t - stage.warn();
            if (into >= 0) {
                float want = dir * Math.min(top, lerp(0.022f, top, into / (run * 0.6f)));
                if (every > 0 && into % every == 0 && into > 0 && into / every <= reversals) dir = -dir;
                speed += Math.max(-0.0024f, Math.min(0.0024f, want - speed));
                braking[t] = Math.abs(want - speed) > 0.006f && into > 20;
                a += speed;
            }
            turn[t] = a;
        }
        for (int t = stage.warn(); t < stage.warn() + run; t++) {
            for (int k = 0; k < blades; k++) {
                float from = turn[t] + k * step;
                plan(t, 1, new Hit.Sector(0, HUB, 1.3f, OUTER, from, from + wide, 0, FULL));
            }
        }

        hub = bone();
        for (int i = 0; i < 3; i++) {
            hub.add(box(i == 1 ? "sea_lantern" : "waxed_copper_block", 0, 0.35f + i * 0.7f, 0, 2.0f - i * 0.5f, 0.7f, 2.0f - i * 0.5f)
                    .rotY(i * 0.78));
        }
        for (int i = 0; i < 24; i++) {
            float b = TAU * i / 24;
            hub.add(box("black_concrete", sin(b) * 7.2f, 0.2f, cos(b) * 7.2f, 1.9f, 0.4f, 0.4f).rotY(b));
            if (i % 6 == 3) hub.add(box("iron_block", sin(b) * 7.2f, 0.7f, cos(b) * 7.2f, 0.5f, 1.4f, 0.5f).rotY(b));
        }
        fan = new Bone[blades];
        for (int k = 0; k < blades; k++) {
            fan[k] = bone();
            for (int i = 0; i < 6; i++) {
                float r = 1.7f + i * 0.9f;
                float across = 2 * r * (float) Math.tan(wide / 2);
                fan[k].add(box(i % 2 == 0 ? "gray_concrete" : "light_gray_concrete", 0, 0.85f, r, across, 0.4f, 0.9f).rotZ(0.3));
                fan[k].add(box("magenta_concrete", 0, 1.5f, r, across * 0.9f, 0.12f, 0.2f).rotZ(0.3));
                if (i % 2 == 0) fan[k].add(box("iron_bars", 0, 0.55f, r, across * 0.8f, 1.1f, 0.1f));
            }
        }
        yard(Fence.ring(0, HUB, 1.6f, 6));
    }

    @Override
    public int duration() {
        return stage.warn() + run + 16;
    }

    @Override
    protected void paint(int t, Frame f) {
        float rise = smooth(t / 16f);
        float a = turn[Math.min(turn.length - 1, t)];
        boolean brake = braking[Math.min(turn.length - 1, t)];
        pose(f, hub).at(0, -2.5f * (1 - rise), HUB);
        for (int k = 0; k < blades; k++) {
            pose(f, fan[k]).at(0, -2.5f * (1 - rise), HUB).rotY(a + k * step + wide / 2);
            if (t % 4 == 0) {
                float[] tip = off(0, HUB, a + k * step + wide / 2, 5.5f);
                f.particle(brake ? "FLAME" : "CLOUD", tip[0], 0.8f, tip[1], 3, 0.3f);
            }
        }
        if (brake && !braking[Math.max(0, t - 1)]) {
            f.sound("block.grindstone.use", 0, 1, HUB, 3f, 0.5f);
            f.notice("THERMAL REVERSE", 0xFF8030);
        }
        if (t % 12 == 0) f.sound("block.beacon.ambient", 0, 1, HUB, 2f, 1.4f + Math.min(0.5f, t / 500f));
        if (brake && t % 3 == 0) f.particle("ELECTRIC_SPARK", 0, 2.2f, HUB, 8, 0.5f);
    }

    @Override
    public Coach coach(int t, Actor me) {
        float now = turn[Math.min(turn.length - 1, t)], soon = turn[Math.min(turn.length - 1, t + 4)];
        float mine = towards(0, HUB, me.pos.x, me.pos.z);
        float gap = step - wide;
        // Which gap you are in, or are nearest to
        int which = Math.round(wrap(mine - now - wide - gap / 2) / step);
        float[] to = off(0, HUB, soon + wide + gap / 2 + which * step, 3.2f);
        return Coach.run(to[0], to[1], "Run with the gap!");
    }

    @Override
    public int immunityTicks() {
        return 18;
    }
}
