package com.blockforge.chaoscraft.modes.bluemoon.attacks.reflex;

import com.blockforge.chaoscraft.api.rig.*;

import static com.blockforge.chaoscraft.modes.bluemoon.attacks.display.MoonKit.*;

/**
 * A rope of moonlight swung between two frozen posts with you in the middle. Hop it every time it comes
 * under your feet. It quickens, and now and then it hangs at the top and comes back the way it went.
 */
final class MoonSkipping extends Snap {
    private static final float REACH = 3.6f, AXIS = 1.9f;
    private static final int LINKS = 16;

    private int[] passes;
    private boolean[] stalls;
    private final Bone[] rope = new Bone[LINKS];
    private Bone posts, crank;

    @Override
    protected void build() {
        int count = Math.round(stage.option("passes"));
        int feints = Math.min(Math.round(stage.option("stalls")), count - 2);
        passes = new int[count];
        stalls = new boolean[count];
        for (int placed = 0; placed < feints; ) {
            int i = 2 + stage.random.nextInt(count - 2);
            if (stalls[i]) continue;
            stalls[i] = true;
            placed++;
        }
        float period = stage.option("first-ticks") / stage.speed();
        int t = stage.warn();
        for (int i = 0; i < count; i++) {
            int step = Math.max(15, Math.round(period));
            if (stalls[i]) step = Math.max(30, step + 14);
            t += i == 0 ? Math.max(18, step) : step;
            passes[i] = t;
            blow(t - 10, t - 1, 3, new Hit.Lane(-REACH, 0, REACH, 0, 1.0f, 0, 0.55f));
            period *= 0.93f;
        }
        for (int i = 0; i < LINKS; i++) rope[i] = link(bone(), i % 2 == 0 ? "sea_lantern" : "light_blue_stained_glass", 0.14f);
        posts = bone();
        for (int side = -1; side <= 1; side += 2) {
            float x = side * REACH;
            posts.add(box("stone_bricks", x, 0.2f, 0, 1, 0.4f, 1));
            posts.add(box("packed_ice", x, 1.1f, 0, 0.55f, 1.5f, 0.55f));
            posts.add(box("blue_ice", x, 1.9f, 0, 0.75f, 0.3f, 0.75f));
            posts.add(box("sea_lantern", x, 2.3f, 0, 0.45f, 0.45f, 0.45f));
            posts.add(box("quartz_block", x, 2.62f, 0, 0.2f, 0.25f, 0.2f));
        }
        crank = bone();
        crank.add(box("gold_block", 0, 0, 0, 0.16f, 0.75f, 0.16f));
        crank.add(box("gold_block", 0.22f, 0.36f, 0, 0.5f, 0.14f, 0.14f));
        rail(fence(0));
    }

    @Override
    public Fence fence(int t) {
        return Fence.box(0, 0, 2.2f, 0.5f);
    }

    @Override
    public int duration() {
        return passes[passes.length - 1] + 20;
    }

    /** The rope's turn: 0 and every full circle are under your feet. */
    private float angle(int t) {
        if (t < stage.warn()) return PI;
        int from = stage.warn();
        for (int i = 0; i < passes.length; i++) {
            if (t <= passes[i]) {
                float u = (t - from) / (float) (passes[i] - from);
                if (i == 0) return PI + PI * u;
                if (!stalls[i]) return TAU * u;
                // Up to the top, a long hang, and back down the way it came
                if (u < 0.3f) return PI * smooth(u / 0.3f);
                if (u < 0.65f) return PI + sin(u * 40) * 0.08f;
                return PI * (1 - (u - 0.65f) / 0.35f);
            }
            from = passes[i];
        }
        return smooth((t - from) / 16f) * PI;
    }

    @Override
    protected void play(int t, Frame f) {
        float a = angle(t), rise = smooth(t / 14f);
        float px = -REACH, py = AXIS, pz = 0;
        for (int i = 0; i < LINKS; i++) {
            float x = -REACH + 2 * REACH * (i + 1) / LINKS;
            float deep = AXIS * (1 - (float) Math.pow(x / REACH, 6));
            float y = AXIS - cos(a) * deep, z = sin(a) * deep;
            if (rise > 0.3f) stretch(f.bone(rope[i]), px, py * rise, pz, x, y * rise, z);
            px = x;
            py = y;
            pz = z;
        }
        on(f, posts).at(0, -3 * (1 - rise), 0);
        on(f, crank).at(REACH + 0.5f, AXIS * rise, 0).rotX(a);
        if (t >= stage.warn() && t % 2 == 0) f.dust(FROST, 0, AXIS - cos(a) * AXIS, sin(a) * AXIS, 2, 0.4f, 1.2f);
        for (int i = 0; i < passes.length; i++) {
            if (t == passes[i]) {
                f.sound("entity.player.attack.sweep", 0, 0.3f, 0, 1.4f, 0.8f + i * 0.05f);
                f.particle("SNOWFLAKE", 0, 0.15f, 0, 16, 1.6f);
            }
            if (t == passes[i] - 7) f.sound("block.note_block.hat", 0, 1.5f, 0, 1.2f, 1.2f);
            if (stalls[i] && i > 0 && t == passes[i - 1] + Math.round((passes[i] - passes[i - 1]) * 0.3f)) {
                f.sound("block.chain.place", 0, 3, 0, 1.6f, 0.6f);
            }
        }
    }
}
