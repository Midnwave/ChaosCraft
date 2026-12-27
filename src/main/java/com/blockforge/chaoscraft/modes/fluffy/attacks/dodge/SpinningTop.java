package com.blockforge.chaoscraft.modes.fluffy.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

/**
 * A toy spinning top leaps onto you and then winds outward in a growing spiral. Its wide brim is at head
 * height, so sneak under it, but keep clear of the sharp point. When it runs down it topples.
 */
public class SpinningTop extends ZoneScript {
    private static final float YARD = 9;
    private static final int LEAP = 30;
    private static final int SETTLE = 8;

    private Bone top, shadow, fence;
    private float[][] landed;
    private int[] starts;
    private float[] phase;
    private int spin, hops;
    private float brim, fallAngle = Float.NaN;
    private float[] fallFrom;

    @Override
    protected void build() {
        hops = Math.round(stage.option("hops"));
        spin = Math.round(stage.option("spin-ticks") / stage.speed());
        brim = 2.5f * stage.size();
        starts = new int[hops];
        landed = new float[hops][];
        phase = new float[hops];
        for (int i = 0; i < hops; i++) {
            starts[i] = stage.warn() + i * (LEAP + spin);
            phase[i] = (float) (stage.random.nextDouble() * Math.PI * 2);
        }
        float s = stage.size();
        top = bone();
        top.add(FluffyShapes.box("iron_block", 0, 0.12f, 0, 0.24f, 0.24f, 0.24f));
        top.add(FluffyShapes.box("iron_block", 0, 0.5f, 0, 0.45f, 0.55f, 0.45f));
        top.add(FluffyShapes.box("red_concrete", 0, 1.15f, 0, 0.75f, 0.8f, 0.75f));
        FluffyShapes.disc(top, "yellow_concrete", 0, 1.75f, 0, brim * 0.9f, 0.3f);
        FluffyShapes.ring(top, "red_concrete", 0, 1.75f, 0, brim * 0.95f, 24, 0.45f, 0.34f);
        FluffyShapes.disc(top, "light_blue_concrete", 0, 2.06f, 0, 1.55f * s, 0.3f);
        FluffyShapes.disc(top, "lime_concrete", 0, 2.36f, 0, 1.0f * s, 0.3f);
        FluffyShapes.disc(top, "magenta_concrete", 0, 2.66f, 0, 0.55f * s, 0.3f);
        top.add(FluffyShapes.box("stripped_oak_log", 0, 3.25f, 0, 0.3f, 0.9f, 0.3f));
        FluffyShapes.ball(top, "red_concrete", 0, 3.75f, 0, 0.28f);
        for (int k = 0; k < 8; k++) {
            double a = Math.PI * 2 * k / 8;
            top.add(FluffyShapes.box("white_concrete", sin(a) * brim * 0.7f, 1.92f, cos(a) * brim * 0.7f, 0.35f,
                    0.06f, 0.35f).rotY(a));
        }
        shadow = bone();
        FluffyShapes.ring(shadow, "black_stained_glass", 0, 0.06f, 0, 0.55f, 14, 0.2f, 0.06f);
        fence = bone();
        FluffyShapes.candyFence(fence, YARD);
    }

    @Override
    public Fence fence(int t) {
        return Fence.circle(0, 0, YARD);
    }

    private int fallAt() {
        return starts[hops - 1] + LEAP + spin;
    }

    @Override
    public int duration() {
        return fallAt() + 50;
    }

    private int hop(int t) {
        int i = 0;
        while (i + 1 < hops && t >= starts[i + 1]) i++;
        return i;
    }

    /** Where the point of the top is while it spins after hop i, or null before that hop is aimed. */
    private float[] point(int i, int t) {
        if (landed[i] == null) return null;
        int into = Math.max(0, Math.min(spin, t - starts[i] - LEAP - SETTLE));
        float out = 4.4f * into / spin;
        float turn = phase[i] + into * Math.min(0.085f, 0.064f * stage.speed());
        return new float[]{landed[i][0] + sin(turn) * out, landed[i][1] + cos(turn) * out};
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        if (t >= fallAt()) {
            if (!Float.isNaN(fallAngle) && t >= fallAt() + 34 && t <= fallAt() + 37) {
                hits.add(new Hit.Lane(fallFrom[0], fallFrom[1], fallFrom[0] + sin(fallAngle) * 5,
                        fallFrom[1] + cos(fallAngle) * 5, brim * 1.2f, 0, 4));
            }
            return hits;
        }
        int i = hop(t);
        if (landed[i] == null) return hits;
        int into = t - starts[i] - LEAP;
        if (into >= -1 && into <= 2) hits.add(new Hit.Circle(landed[i][0], landed[i][1], brim, 0, 4));
        if (into > 2) {
            float[] at = point(i, t);
            hits.add(new Hit.Circle(at[0], at[1], brim, 1.6f, 2.4f));
            hits.add(new Hit.Circle(at[0], at[1], 0.55f, 0, 1.5f));
        }
        return hits;
    }

    private float[] clamped() {
        float x = stage.target.pos.x, z = stage.target.pos.z;
        float out = (float) Math.hypot(x, z);
        if (out > YARD - 0.5f) {
            x *= (YARD - 0.5f) / out;
            z *= (YARD - 0.5f) / out;
        }
        return new float[]{x, z};
    }

    @Override
    protected void show(int t, Frame f) {
        for (int i = 0; i < hops; i++) {
            if (t == starts[i]) {
                landed[i] = clamped();
                replan();
                f.sound("item.trident.riptide_2", landed[i][0], 2, landed[i][1], 2f, 1.5f);
                f.sound("block.note_block.flute", landed[i][0], 2, landed[i][1], 3f, 0.8f);
            }
        }
        if (t == fallAt() + 2) {
            fallFrom = point(hops - 1, t);
            float[] aim = clamped();
            float dx = aim[0] - fallFrom[0], dz = aim[1] - fallFrom[1];
            fallAngle = dx * dx + dz * dz < 0.1f ? phase[0] : (float) Math.atan2(dx, dz);
            replan();
            f.sound("block.grindstone.use", fallFrom[0], 2, fallFrom[1], 3f, 0.6f);
            f.notice("It's toppling!", 0xFFCC33);
        }

        int i = hop(t);
        Frame.State state = f.bone(top);
        Frame.State under = f.bone(shadow);
        double turning = t * 0.55;
        if (t >= fallAt()) {
            float[] from = point(hops - 1, t);
            int into = t - fallAt();
            float wobble = 0.3f * sin(into * 0.8) * clamp01(into / 20f);
            float over = smooth((into - 26) / 9f) * 1.45f;
            float heading = Float.isNaN(fallAngle) ? 0 : fallAngle;
            state.at(from[0], 0, from[1]).rotY(heading).rotX(over + wobble * (1 - over)).rotY(turning * (1 - over));
            under.hide();
            if (into == 35) {
                f.sound("item.mace.smash_ground", from[0] + sin(heading) * 3, 0, from[1] + cos(heading) * 3, 3f, 1f);
                FluffyShapes.confetti(f, from[0] + sin(heading) * 3, 0.5f, from[1] + cos(heading) * 3, 2f, 14);
            }
            if (into > 46) state.hide();
            if (into >= 4 && into < 34) {
                f.warn(new Hit.Lane(from[0], from[1], from[0] + sin(heading) * 5, from[1] + cos(heading) * 5,
                        brim * 1.2f, 0, 4), 0xFF3355);
            }
        } else if (landed[i] == null) {
            state.hide();
            under.hide();
        } else {
            int into = t - starts[i];
            float[] at = point(i, t);
            float x = at[0], z = at[1], y = 0;
            if (into < LEAP) {
                float p = into / (float) LEAP;
                float[] from = i == 0 ? new float[]{0, 10} : point(i - 1, t);
                x = lerp(from[0], at[0], p);
                z = lerp(from[1], at[1], p);
                y = sin(p * Math.PI) * 5 + (i == 0 ? (1 - p) * 2 : 0);
            }
            state.at(x, y, z).rotY(turning).rotZ(0.06 * sin(t * 0.3));
            under.at(at[0], 0, at[1]);
            if (into == LEAP) {
                f.sound("block.anvil.land", x, 0, z, 1.5f, 1.3f);
                f.particle("CLOUD", x, 0.3f, z, 40, 2f);
                if (i == 0) f.notice("Sneak under the brim, stay off the point", 0xFFCC33);
            }
            if (into > LEAP && into % 8 == 0) f.sound("entity.breeze.whirl", x, 2, z, 1.5f, 1.4f);
            if (into > LEAP && t % 2 == 0) f.particle("CRIT", x, 0.1f, z, 3, 0.1f);
        }
        f.bone(fence).at(0, -1.4f * (1 - smooth(t / 10f)), 0);
    }

    @Override
    public int immunityTicks() {
        return 16;
    }
}
