package com.blockforge.chaoscraft.modes.freezingice.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;

import static com.blockforge.chaoscraft.modes.freezingice.attacks.dodge.FrostKit.*;

/**
 * An ice storm is building over the pass. Ringing both warning bells breaks it up: punch one and then
 * the other while the first still hums, sharing them out if you have company, and hop the gusts.
 */
public class WarningBells extends DodgeScript {
    private static final float APART = 6.5f, YARD = 9.5f;

    private int storms, gap, hum;
    private final int[] rung = {-999, -999};
    private boolean calmed;
    private final Bone[] frames = new Bone[2], bells = new Bone[2];
    private Bone cloud, gust, rim;

    @Override
    protected void build() {
        storms = Math.round(stage.option("storms"));
        gap = Math.max(130, Math.round(stage.option("storm-gap") / stage.speed()));
        hum = Math.round(stage.option("hum-ticks"));
        for (int i = 0; i < 2; i++) {
            Bone frame = frames[i] = bone();
            for (int side = -1; side <= 1; side += 2) {
                box(frame, "stone_bricks", 0, 2.1f, side * 1.3f, 0.7f, 4.2f, 0.7f);
                box(frame, "snow_block", 0, 4.3f, side * 1.3f, 0.8f, 0.2f, 0.8f);
                beam(frame, "spruce_log", 0, 4.2f, side * 1.3f, 0, 5.4f, 0, 0.35f);
            }
            box(frame, "spruce_log", 0, 4.0f, 0, 0.35f, 0.35f, 2.6f);
            icicle(frame, 0, 3.8f, 0.85f, 0.7f, 0.2f);
            icicle(frame, 0, 3.8f, -0.9f, 0.9f, 0.22f);
            Bone bell = bells[i] = bone();
            box(bell, "iron_block", 0, -0.25f, 0, 0.18f, 0.5f, 0.18f);
            box(bell, "gold_block", 0, -0.75f, 0, 0.85f, 0.6f, 0.85f);
            box(bell, "gold_block", 0, -1.3f, 0, 1.15f, 0.5f, 1.15f);
            box(bell, "raw_gold_block", 0, -1.65f, 0, 1.35f, 0.22f, 1.35f);
            box(bell, "iron_block", 0, -1.95f, 0, 0.3f, 0.45f, 0.3f);
        }
        cloud = bone();
        for (int i = 0; i < 30; i++) {
            double a = i * 2.4;
            float r = 0.5f + i % 10 * 0.75f;
            box(cloud, i % 4 == 0 ? "gray_stained_glass" : "light_gray_stained_glass", sin(a) * r, (i % 3) * 0.45f,
                    cos(a) * r, 2.4f - i % 3 * 0.4f, 0.8f, 2.0f).rotY(a);
            if (i % 3 == 0) icicle(cloud, sin(a) * r, -0.3f, cos(a) * r, 1.2f, 0.35f);
        }
        gust = bone();
        ring(gust, "white_stained_glass", 1, 40, 0.06f, 0.45f, 0.25f);
        rim = bone();
        FrostKit.rim(rim, YARD + 0.4f);
    }

    private float x(int i) {
        return i == 0 ? -APART : APART;
    }

    private int stormAt(int i) {
        return stage.warn() + gap * (i + 1);
    }

    @Override
    public int duration() {
        return stormAt(storms - 1) + 30;
    }

    private int storm(int t) {
        for (int i = 0; i < storms; i++) {
            if (t < stormAt(i) + 6) return i;
        }
        return -1;
    }

    @Override
    public Fence fence(int t) {
        return Fence.circle(0, 0, YARD);
    }

    @Override
    public void onStrike(String id, Actor by) {
        rung[id.endsWith("0") ? 0 : 1] = -1;
    }

    /** How far out the current gust ring has got, or -1. Gusts come from the middle. */
    private float gustAt(int t) {
        int since = t - stage.warn() - 30;
        if (since < 0 || t > duration() - 30) return -1;
        int phase = since % 52;
        if (phase == 0) return -1;
        float r = 0.5f + phase * 0.28f * Math.max(1, stage.speed());
        return r < YARD + 1 ? r : -1;
    }

    @Override
    protected void frame(int t, Frame f) {
        float rise = smooth(t / 20f);
        f.bone(rim).at(0, -1.2f * (1 - rise), 0);
        int storm = storm(t);
        for (int i = 0; i < 2; i++) {
            if (rung[i] == -1) {
                rung[i] = t;
                f.sound("block.bell.use", x(i), 3, 0, 4f, i == 0 ? 0.8f : 1.1f);
                f.particle("NOTE", x(i), 4.6f, 0, 6, 0.8f);
            }
            boolean humming = t - rung[i] < hum;
            float swing = humming ? sin((t - rung[i]) * 0.5) * 0.7f * (1 - (t - rung[i]) / (float) hum) : 0;
            f.bone(frames[i]).at(x(i), -6 * (1 - rise), 0);
            f.bone(bells[i]).at(x(i), 3.9f - 6 * (1 - rise), 0).rotZ(swing).scale(1);
            if (humming && t % 5 == 0) f.dust(0xFFD040, x(i), 2.6f, 0, 10, 1, 1.4f);
            if (humming && t % 10 == 0) f.sound("block.bell.resonate", x(i), 3, 0, 1f, i == 0 ? 0.8f : 1.1f);
            if (!humming && storm >= 0 && !calmed && t >= stage.warn()) f.target("bell_" + i, x(i), 2.4f, 0, 1.0f);
        }
        if (storm >= 0 && !calmed && t - rung[0] < hum && t - rung[1] < hum) {
            calmed = true;
            f.sound("block.beacon.deactivate", 0, 5, 0, 4f, 1.4f);
            f.sound("block.bell.resonate", 0, 3, 0, 4f, 1.4f);
            f.notice("The storm breaks up!", 0x66FF99);
        }
        if (storm >= 0) {
            int left = stormAt(storm) - t;
            float build = clamp01(1 - left / (float) gap);
            Frame.State sky = f.bone(cloud).at(0, 7.5f - 1.5f * build, 0).rotY(t * 0.03).scale(0.4f + 0.7f * build);
            if (calmed) sky.hide();
            if (!calmed && t >= stage.warn()) {
                if (left == 60) f.notice("The storm is about to break: ring both bells!", 0xFFD060);
                if (left > 0 && left <= 60 && left % 12 == 0) f.sound("entity.lightning_bolt.thunder", 0, 8, 0, 1.5f, 1.6f);
                if (left == 0) {
                    f.lightning(0, 0, 0);
                    f.sound("block.glass.break", 0, 1, 0, 4f, 0.5f);
                    for (int i = 0; i < 30; i++) {
                        double a = i * 2.4;
                        shatter(f, sin(a) * (i % 8), 0.5f, cos(a) * (i % 8));
                    }
                }
                if (left <= 0 && left > -3) {
                    f.hit(new Hit.Circle(0, 0, YARD + 1, 0, 5));
                    chill(f, 8, 0, 0, YARD + 1);
                }
            }
            if (left == -5) {
                calmed = false;
                rung[0] = rung[1] = -999;
            }
        } else {
            f.bone(cloud).hide();
        }
        float r = gustAt(t);
        Frame.State ring = f.bone(gust);
        if (r > 0) {
            ring.at(0, 0, 0).scale(r, 1, r);
            f.hit(new Hit.Ring(0, 0, r, 0.45f, 0, 0.55f));
            if (t % 3 == 0) {
                for (int i = 0; i < 20; i++) {
                    double a = Math.PI * 2 * i / 20 + t;
                    frost(f, sin(a) * r, 0.3f, cos(a) * r, 2, 0.2f);
                }
            }
            if (Math.floorMod(t - stage.warn() - 31, 52) == 0) f.sound("entity.breeze.shoot", 0, 1, 0, 4f, 0.6f);
        } else {
            ring.hide();
        }
        if (t == 4) f.notice("Ring one bell, then the other while it still hums", 0x9FE8FF);
    }

    @Override
    public Coach coach(int t, Actor me) {
        int storm = storm(t);
        Coach coach = Coach.NONE;
        if (storm >= 0 && !calmed) {
            // Alone: left then right. With company: one each.
            int mine = stage.actors.indexOf(me) % 2;
            boolean alone = stage.actors.size() < 2;
            if (alone) mine = t - rung[0] < hum ? 1 : 0;
            float bx = x(mine);
            coach = me.distanceXZ(bx, 0) > 2.6f ? Coach.run(bx - Math.signum(bx) * 2, 0, "Get to your bell")
                    : new Coach(null, null, false, false, false, "Ring it!");
            boolean wait = !alone && stormAt(storm) - t > 90;
            if (!wait && t - rung[mine] >= hum && me.distanceXZ(bx, 0) <= 3.5f) coach = coach.striking("bell_" + mine);
        }
        float r = gustAt(t + 1);
        float ahead = me.distanceXZ(0, 0) - r;
        if (r > 0 && ahead > -0.3f && ahead <= 0.9f && me.air <= 0.001f) coach = coach.andJump();
        return coach;
    }
}
