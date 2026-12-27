package com.blockforge.chaoscraft.modes.devilsdream.attacks.reflex;

import com.blockforge.chaoscraft.api.rig.*;

import static com.blockforge.chaoscraft.modes.devilsdream.attacks.display.Toys.*;

/**
 * A man on legs as tall as a steeple paces up and down the hallway you are chained in. Walk between his
 * feet as they come down, and sneak when he stoops to feel for you.
 */
final class LongMan extends ReflexHunt {
    private static final int FEET = 13;
    private static final float STEP = 1.35f, HALF = 3.4f, DEEP = 7;

    private Bone body, hand, arm;
    private Bone[] shoes, legs;
    private float[][] centre, along;
    private float[] heading;
    private final int[] footSide = new int[8];
    private int[][] stoops;
    private float[][] stoopAt;
    private int passes, stride, first, pass;
    private float gait, reach;

    @Override
    protected void build() {
        passes = count("passes");
        stride = span(stage.option("stride-ticks"), 7);
        first = stage.warn();
        pass = FEET * stride + span(18, 14);
        gait = stage.option("gait");
        reach = 1.4f * Math.min(1.05f, big());
        centre = new float[passes][FEET];
        along = new float[passes][FEET];
        heading = new float[passes];
        stoops = new int[passes][2];
        stoopAt = new float[passes][2];
        for (int p = 0; p < passes; p++) {
            stoops[p][0] = 2 + stage.random.nextInt(3);
            stoops[p][1] = 8 + stage.random.nextInt(3);
            heading[p] = p % 2 == 0 ? 1 : -1;
        }

        body = bone();
        box(body, "black_concrete", 0, 1.6f, 0, 1.7f, 3.0f, 0.9f);
        box(body, "gray_concrete", 0, 2.2f, -0.47f, 0.5f, 1.6f, 0.06f);
        box(body, "red_concrete", 0, 2.6f, -0.52f, 0.22f, 1.0f, 0.05f);
        box(body, "smooth_quartz", 0, 3.9f, 0, 1.1f, 1.4f, 0.9f);
        box(body, "black_concrete", 0, 4.75f, 0, 2.1f, 0.2f, 1.7f);
        box(body, "black_concrete", 0, 5.8f, 0, 1.1f, 1.9f, 1.0f);
        for (int side = -1; side <= 1; side += 2) {
            box(body, "black_concrete", side * 0.27f, 4.1f, -0.47f, 0.3f, 0.3f, 0.05f);
            box(body, "shroomlight", side * 0.27f, 4.1f, -0.5f, 0.1f, 0.1f, 0.04f);
        }
        box(body, "black_concrete", 0, 3.6f, -0.47f, 0.7f, 0.1f, 0.05f);
        hand = bone();
        Sculpt.palm(hand, "smooth_quartz", "black_concrete", 1.3f);
        arm = bone();
        box(arm, "black_concrete", 0, 0, 0, 0.45f, 0.45f, 1);
        shoes = bones(2);
        legs = bones(2);
        for (int i = 0; i < 2; i++) {
            box(shoes[i], "polished_blackstone", 0, 0.3f, 0, reach * 1.25f, 0.6f, reach * 1.7f);
            box(shoes[i], "black_concrete", 0, 0.85f, -0.2f, reach * 0.9f, 0.6f, reach);
            box(shoes[i], "gold_block", 0, 1.0f, reach * 0.34f, 0.5f, 0.3f, 0.2f);
            box(legs[i], "black_concrete", 0, 0, 0, 0.55f, 0.55f, 1);
        }
        hold(Fence.box(0, 0, HALF, DEEP));
    }

    @Override
    public int duration() {
        return first + passes * pass + 14;
    }

    private int lands(int p, int k) {
        return first + p * pass + k * stride;
    }

    /** Lays out one pass: the line he walks, with a foot set down where you are heading. */
    private void plan(int p, int t) {
        Actor prey = victim(p);
        float cx = Math.max(-2.2f, Math.min(2.2f, prey.pos.x + prey.velocity.x * 10));
        float cz = Math.max(-5, Math.min(5, prey.pos.z + prey.velocity.z * 10));
        int side = cx > 0.2f ? 1 : cx < -0.2f ? -1 : stage.random.nextBoolean() ? 1 : -1;
        centre[p][6] = Math.max(-1.6f, Math.min(1.6f, cx - side * gait));
        for (int way = -1; way <= 1; way += 2) {
            for (int k = 6 + way; k >= 0 && k < FEET; k += way) {
                centre[p][k] = Math.max(-1.6f, Math.min(1.6f, centre[p][k - way] + roll(-0.9f, 0.9f)));
            }
        }
        for (int k = 0; k < FEET; k++) {
            along[p][k] = cz + heading[p] * (k - 6) * STEP;
            // Which foot it is sets the side, so that the sixth lands where it was meant to
            float foot = (k % 2 == 0 ? side : -side) * gait;
            Hit.Circle sole = new Hit.Circle(centre[p][k] + foot, along[p][k], reach, -1, 3);
            threats.add(sole, lands(p, k), 3);
        }
        footSide[p] = side;
    }

    private float[] foot(int p, int k) {
        float side = (k % 2 == 0 ? footSide[p] : -footSide[p]) * gait;
        return new float[]{centre[p][k] + side, along[p][k]};
    }

    private int passAt(int t) {
        return Math.max(0, Math.min(passes - 1, (t - first + 20) / pass));
    }

    @Override
    protected void step(int t, Frame f) {
        int p = passAt(t);
        if (t == Math.max(1, first + p * pass - 20)) plan(p, t);
        boolean planned = footSide[p] != 0;
        float rise = smooth(t / 16f);
        if (!planned) {
            hide(f, body, hand, arm, shoes[0], shoes[1], legs[0], legs[1]);
            return;
        }
        float hips = 8.5f;
        float walked = clamp01((t - lands(p, 0)) / (float) ((FEET - 1) * stride));
        float z = lerp(along[p][0], along[p][FEET - 1], walked);
        float kf = walked * (FEET - 1);
        int k0 = Math.min(FEET - 2, (int) kf);
        float x = lerp(centre[p][k0], centre[p][k0 + 1], kf - k0);
        float y = -14 * (1 - rise) + hips + Math.abs(sin((t - first) * PI / stride)) * 0.35f;
        float yaw = heading[p] > 0 ? 0 : PI;
        put(f, body, x, y, z).rotY(yaw + PI).rotZ(sin((t - first) * PI / stride) * 0.04f);

        for (int i = 0; i < 2; i++) {
            // Each foot waits where it landed, then swings on to its next place two steps along
            int since = t - lands(p, i);
            int down = since < 0 ? -1 : since / (2 * stride);
            int from = Math.min(i + Math.max(0, down) * 2, i + (FEET - 1 - i) / 2 * 2);
            int to = Math.min(from + 2, i + (FEET - 1 - i) / 2 * 2);
            float[] a = foot(p, from), b = foot(p, to);
            float go = since < 0 || to == from ? 0 : clamp01((since - down * 2 * stride - 4) / (float) (2 * stride - 4));
            float fx = lerp(a[0], b[0], go), fz = lerp(a[1], b[1], go);
            float lift = sin(go * PI) * 3.6f;
            if (since < 0) {
                fx = a[0];
                fz = a[1];
                lift = Math.min(5, -since * 0.6f);
            }
            put(f, shoes[i], fx, lift - 8 * (1 - rise), fz).rotY(yaw);
            stretch(f, legs[i], fx, lift + 1 - 8 * (1 - rise), fz, x + (i == 0 ? 0.55f : -0.55f), y, z);
        }
        for (int k = 0; k < FEET; k++) {
            if (t == lands(p, k)) {
                float[] at = foot(p, k);
                f.sound("entity.iron_golem.step", at[0], 0, at[1], 4, 0.5f);
                f.sound("block.wood.place", at[0], 0, at[1], 3, 0.6f);
                f.particle("LARGE_SMOKE", at[0], 0.2f, at[1], 14, reach * 0.8f);
                f.particle("CRIT", at[0], 0.2f, at[1], 12, reach);
            }
        }

        // Twice each pass he stoops and sweeps an arm through the hallway at head height
        float handX = x + 1.6f, handY = y + 0.5f, handZ = z;
        for (int n = 0; n < 2; n++) {
            int at = lands(p, stoops[p][n]) + stride / 2;
            if (t == at - 18) {
                stoopAt[p][n] = Math.max(-DEEP, Math.min(DEEP, victim(p).pos.z));
                threats.add(new Hit.Rect(0, stoopAt[p][n], HALF + 0.4f, 1.5f, 0, NECK, 2.8f), at, 3);
                f.sound("entity.enderman.stare", 0, 2, stoopAt[p][n], 3, 1.6f);
            }
            if (t >= at - 14 && t < at + 10) {
                float drop = smooth((t - at + 14) / 10f) * (1 - smooth((t - at - 4) / 6f));
                float sweep = lerp(-4.6f, 4.6f, clamp01((t - at + 6) / 14f));
                handX = lerp(handX, sweep, drop);
                handY = lerp(handY, 2.2f, drop);
                handZ = lerp(handZ, stoopAt[p][n], drop);
                if (t == at - 2) f.sound("entity.player.attack.sweep", 0, 2, handZ, 4, 0.6f);
                if (t >= at - 2 && t <= at + 3) f.particle("SWEEP_ATTACK", handX, 2.1f, handZ, 3, 0.6f);
            }
        }
        put(f, hand, handX, handY, handZ).rotX(PI / 2);
        stretch(f, arm, x + 0.9f, y + 2.6f, z, handX, handY, handZ);
        if (t == 4) f.notice("Walk between his feet. Sneak when he stoops", 0xC0C0C0);
    }

    @Override
    protected Coach wish(int t, Actor me) {
        int p = passAt(t);
        if (footSide[p] == 0) return Coach.NONE;
        int k = Math.max(0, Math.min(FEET - 1, (int) Math.round((me.pos.z - along[p][6]) / (heading[p] * STEP)) + 6));
        return runTo(me, centre[p][k], me.pos.z, "Stay between the legs");
    }

    @Override
    public int immunityTicks() {
        return 14;
    }
}
