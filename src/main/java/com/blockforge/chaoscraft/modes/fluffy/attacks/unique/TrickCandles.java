package com.blockforge.chaoscraft.modes.fluffy.attacks.unique;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.fluffy.attacks.dodge.FluffyShapes;
import com.blockforge.chaoscraft.modes.fluffy.attacks.kit.FluffyJob;

/**
 * You cannot blow out candles with hiccups, so pinch them out. They are trick candles: each lights itself
 * again after a while, and they all have to be out at once. The cake throws its cherries at you.
 */
final class TrickCandles extends FluffyJob {
    private static final float CAKE = 6;
    private static final float RIM = 3;

    private Bone cake;
    private Bone[] candles, flames;
    private int[] outAt;
    private int count, relight, every, next, cherries, landAt = -100;
    private Bone cherry;
    private float cherryX, cherryZ, turn;
    private final java.util.List<Integer> pinched = new java.util.ArrayList<>();

    @Override
    protected void make() {
        size = stage.size();
        count = Math.round(stage.option("candles"));
        relight = Math.round(stage.option("relight-ticks"));
        every = Math.max(36, beat(stage.option("cherry-every")));
        next = stage.warn() + 8;
        turn = stage.random.nextFloat() * 6.28f;

        cake = bone();
        FluffyShapes.disc(cake, "pink_concrete", 0, 0.45f, 0, 3.1f, 0.9f);
        FluffyShapes.disc(cake, "white_concrete", 0, 0.98f, 0, 3.25f, 0.18f);
        FluffyShapes.disc(cake, "brown_concrete", 0, 1.3f, 0, 1.9f, 0.5f);
        FluffyShapes.ball(cake, "red_concrete", 0, 2.1f, 0, 0.6f);
        for (int side = -1; side <= 1; side += 2) {
            FluffyShapes.add(cake, "black_concrete", side * 0.9f, 0.62f, -2.75f, 0.3f, 0.36f, 0.2f);
        }
        FluffyShapes.add(cake, "black_concrete", 0, 0.28f, -2.75f, 1.0f, 0.16f, 0.2f);

        candles = new Bone[count];
        flames = new Bone[count];
        outAt = new int[count];
        for (int i = 0; i < count; i++) {
            outAt[i] = -10000;
            candles[i] = bone();
            for (int n = 0; n < 4; n++) {
                FluffyShapes.add(candles[i], n % 2 == 0 ? "light_blue_concrete" : "white_concrete", 0,
                        0.2f + n * 0.35f, 0, 0.36f, 0.35f, 0.36f);
            }
            flames[i] = bone();
            FluffyShapes.add(flames[i], "shroomlight", 0, 0, 0, 0.32f, 0.45f, 0.32f);
            FluffyShapes.add(flames[i], "orange_stained_glass", 0, 0.08f, 0, 0.46f, 0.62f, 0.46f);
        }
        cherry = bone();
        FluffyShapes.ball(cherry, "red_concrete", 0, 0.6f, 0, 0.65f);
        FluffyShapes.add(cherry, "green_concrete", 0, 1.4f, 0, 0.12f, 0.6f, 0.12f);
    }

    private float[] candle(int i) {
        float[] at = around(i, count, RIM, turn);
        at[1] += CAKE;
        return at;
    }

    @Override
    protected float yardRadius() {
        return 10;
    }

    @Override
    protected int window() {
        return Math.round((relight * 2 + 160) * stage.speed());
    }

    @Override
    protected String task() {
        return "Get every candle out at the same time";
    }

    private boolean lit(int i, int t) {
        return t - outAt[i] >= relight;
    }

    @Override
    public void onStrike(String id, Actor by) {
        pinched.add(Integer.parseInt(id.substring(6)));
    }

    @Override
    protected void work(int t, Frame f) {
        for (int i : pinched) {
            if (!lit(i, t)) continue;
            outAt[i] = t;
            float[] at = candle(i);
            f.sound("block.candle.extinguish", at[0], 2, at[1], 3f, 1f);
            f.particle("LARGE_SMOKE", at[0], 2.6f, at[1], 8, 0.2f);
        }
        pinched.clear();
        for (int i = 0; i < count; i++) {
            if (t - outAt[i] != relight) continue;
            float[] at = candle(i);
            f.sound("item.flintandsteel.use", at[0], 2, at[1], 3f, 1.3f);
            f.particle("FLAME", at[0], 2.4f, at[1], 8, 0.2f);
        }
    }

    @Override
    protected boolean done() {
        for (int i = 0; i < count; i++) {
            if (lit(i, now)) return false;
        }
        return true;
    }

    @Override
    protected void succeed(Frame f) {
        super.succeed(f);
        Hics.cure(stage);
        FluffyShapes.confetti(f, 0, 3.5f, CAKE, 2.5f, 30);
    }

    @Override
    protected void pose(int t, Frame f) {
        float rise = smooth(t / 16f);
        if (!succeeded() && t >= next && t < deadline() - 30) {
            next = t + every;
            cherries++;
            float[] spot = aim(stage.target, 0.6f);
            cherryX = spot[0];
            cherryZ = spot[1];
            landAt = t + Math.max(18, beat(30));
            dangers.add(landAt, landAt + 3, new Hit.Circle(cherryX, cherryZ, 1.35f * size, 0, 3));
            f.sound("entity.snowball.throw", 0, 3, CAKE, 3f, 0.6f);
            if (cherries % 3 == 0) {
                // The cake hiccups and a ring of icing slides off it
                Hics.hic(f, 0, 2.5f, CAKE);
                int start = landAt + 10;
                float grow = Hics.ripple(0.3f, stage.speed());
                dangers.add(start, start + (int) (13 / grow),
                        tick -> new Hit.Ring(0, CAKE, 3.2f + (tick - start) * grow, 0.6f, 0, 0.7f));
            }
        }
        f.bone(cake).at(0, -3 * (1 - rise), CAKE);
        for (int i = 0; i < count; i++) {
            float[] at = candle(i);
            boolean burning = lit(i, t) && !succeeded();
            f.bone(candles[i]).at(at[0], 1.0f - 4 * (1 - rise), at[1]);
            Frame.State flame = f.bone(flames[i]).at(at[0], 2.7f - 4 * (1 - rise), at[1])
                    .scale(1 + sin(t * 0.7 + i) * 0.15f);
            if (!burning) {
                flame.hide();
                // A glowing wick warns that this one is about to catch again
                if (!succeeded() && relight - (t - outAt[i]) < 30 && t % 3 == 0) {
                    f.dust(0xFF7A00, at[0], 2.6f, at[1], 2, 0.1f, 1.2f);
                }
            } else if (t >= stage.warn()) {
                f.target("candle" + i, at[0], 1.8f, at[1], 0.7f);
            }
        }
        int left = landAt - t;
        Frame.State fruit = f.bone(cherry);
        if (left < -5 || left > beat(31) || succeeded()) fruit.hide();
        else {
            float u = clamp01(1 - left / (float) Math.max(1, Math.max(18, beat(30))));
            fruit.at(lerp(0, cherryX, u), lerp(2, 0, u) + sin(Math.PI * u) * 6, lerp(CAKE, cherryZ, u)).scale(size);
            if (left == 0) {
                f.sound("entity.slime.squish", cherryX, 0, cherryZ, 3f, 1.2f);
                f.dust(0xD0103A, cherryX, 0.4f, cherryZ, 30, 1.2f, 1.6f);
            }
        }
        if (t % 2 == 0) {
            for (Hit hit : hazards(t)) {
                if (!(hit instanceof Hit.Ring wave)) continue;
                for (int i = 0; i < 40; i++) {
                    double a = Math.PI * 2 * i / 40;
                    float x = wave.x() + sin(a) * wave.radius(), z = wave.z() + cos(a) * wave.radius();
                    if (Math.hypot(x, z) <= yardRadius()) f.dust(0xFFF0F5, x, 0.25f, z, 1, 0, 1.8f);
                }
            }
        }
    }

    @Override
    protected Coach job(int t, Actor me) {
        int best = -1;
        float[] near = null;
        for (int i = 0; i < count; i++) {
            if (!lit(i, t)) continue;
            float[] at = candle(i);
            if (near == null || me.distanceXZ(at[0], at[1]) < me.distanceXZ(near[0], near[1])) {
                best = i;
                near = at;
            }
        }
        if (near == null) return Coach.NONE;
        // Stand just outside the cake, beside the candle
        Coach go = Coach.run(near[0] * 1.45f, CAKE + (near[1] - CAKE) * 1.45f, "Pinch that one")
                .lookingAt(near[0], near[1]);
        return me.distanceXZ(near[0], near[1]) <= 3.4f ? go.striking("candle" + best) : go;
    }
}
