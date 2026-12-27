package com.blockforge.chaoscraft.modes.devilsdream.attacks.unique;

import com.blockforge.chaoscraft.api.rig.*;

import static com.blockforge.chaoscraft.modes.devilsdream.attacks.display.Toys.*;

/**
 * The dream where you are on stage and do not know the act. Dance and never stop while the spotlights
 * hunt you, duck the roses, and when the critic stands up, do not dare look anywhere else.
 */
final class StageFright extends Omen {
    private static final float HALF = 6;
    private static final float LIGHT = 1.4f;
    private static final int GRACE = 14;

    private final float[][] lights = new float[4][2];
    private Bone[] spots, roses, crowd;
    private Bone boards, curtain, critic;
    private int acts, dance, throwing, staring, act, gap, start, hunting;
    private float[] judge = {0, 6};
    private float chase;

    @Override
    protected void build() {
        acts = count("acts");
        gap = timed(stage.option("rose-gap"), 12);
        dance = timed(80, 60);
        throwing = timed(70, 56);
        staring = timed(50, 40);
        act = dance + throwing + staring;
        start = Math.max(stage.warn(), 20);
        hunting = Math.min(4, count("spotlights") + (fear().worst() >= 3 ? 1 : 0));
        chase = 0.085f * pace();
        hold(Fence.box(0, 0, HALF, HALF));

        boards = bone();
        for (int i = -3; i <= 3; i++) {
            box(boards, Math.floorMod(i, 2) == 0 ? "spruce_planks" : "dark_oak_planks", i * 1.72f, 0.02f, 0, 1.68f,
                    0.04f, HALF * 2);
        }
        curtain = bone();
        for (int i = -7; i <= 7; i++) {
            box(curtain, "red_wool", i * 1.0f, 3.2f, i % 2 == 0 ? 0 : 0.3f, 0.96f, 6.4f, 0.4f);
        }
        box(curtain, "gold_block", 0, 6.6f, 0.15f, 15.4f, 0.5f, 0.8f);
        crowd = bones(9);
        for (int i = 0; i < crowd.length; i++) {
            box(crowd[i], "black_concrete", 0, 0.7f, 0, 0.8f, 1.4f, 0.6f);
            box(crowd[i], "black_concrete", 0, 1.7f, 0, 0.55f, 0.55f, 0.55f);
            box(crowd[i], "white_concrete", -0.13f, 1.75f, 0.29f, 0.12f, 0.08f, 0.03f);
            box(crowd[i], "white_concrete", 0.13f, 1.75f, 0.29f, 0.12f, 0.08f, 0.03f);
        }
        critic = bone();
        Decor.person(critic, "bone_block", "gray_wool", "black_wool", 1.7f);
        box(critic, "black_concrete", 0, 3.75f, 0, 0.9f, 0.9f, 0.9f);
        ring(critic, "gold_block", 0.22f, 8, 0.05f, 0.05f, 0);
        spots = bones(4);
        for (Bone spot : spots) {
            disc(spot, "sea_lantern", LIGHT, 0.05f, 0.07f, 4);
            box(spot, "white_stained_glass", 0, 4.2f, 0, 0.5f, 8, 0.5f);
        }
        roses = bones(8);
        for (Bone rose : roses) {
            beam(rose, "oak_leaves", 0, 0, -0.45f, 0, 0, 0.3f, 0.1f);
            box(rose, "red_concrete", 0, 0, 0.45f, 0.34f, 0.34f, 0.3f);
            box(rose, "red_wool", 0, 0, 0.62f, 0.2f, 0.2f, 0.14f);
        }
    }

    @Override
    public int duration() {
        return start + acts * act + 30;
    }

    /** 0 dancing, 1 roses, 2 the critic; -1 outside the show. */
    private int part(int t) {
        if (t < start || t >= start + acts * act) return -1;
        int in = (t - start) % act;
        return in < dance ? 0 : in < dance + throwing ? 1 : 2;
    }

    private int into(int t) {
        int in = (t - start) % act;
        return in < dance ? in : in < dance + throwing ? in - dance : in - dance - throwing;
    }

    @Override
    protected void step(int t, Frame f) {
        int part = part(t);
        if (t == start - 12) f.notice("Dance, and don't stop", 0xFFD84A);
        if (part == 0) {
            if (into(t) == 0) {
                if (t > start) f.notice("Dance!", 0xFFD84A);
                // They come up behind, so whoever starts to move is leaving them
                for (int i = 0; i < hunting; i++) {
                    Actor mark = victim(i);
                    float a = (float) Math.atan2(mark.pos.x, mark.pos.z) - 2.1f - 0.55f * i;
                    lights[i][0] = sin(a) * 5;
                    lights[i][1] = cos(a) * 5;
                }
            }
            if (into(t) >= GRACE) {
                f.hit(new Hit.Idle(0, 0, 10));
                for (int i = 0; i < hunting; i++) {
                    Actor mark = victim(i);
                    float dx = mark.pos.x - lights[i][0];
                    float dz = mark.pos.z - lights[i][1];
                    float far = (float) Math.hypot(dx, dz);
                    if (far > 0.05f) {
                        lights[i][0] += dx / far * Math.min(chase, far);
                        lights[i][1] += dz / far * Math.min(chase, far);
                    }
                    f.hit(new Hit.Circle(lights[i][0], lights[i][1], LIGHT, 0, 3));
                }
            } else if (t % 3 == 0) {
                for (int i = 0; i < hunting; i++) f.warn(new Hit.Circle(lights[i][0], lights[i][1], LIGHT, 0, 3), 0xFFF0A0);
            }
            if (t % 10 == 0) f.sound("block.note_block.banjo", 0, 2, 0, 3f, t % 20 == 0 ? 1f : 1.3f);
        }
        if (part == 1) {
            if (into(t) == 0) {
                f.notice("Roses! Duck", 0xFF6080);
                // A volley at a time over the whole stage, at the height of your head
                for (int at = t + 22; at < t + throwing - 4; at += gap) {
                    threats.addUnmarked(new Hit.Rect(0, 0, HALF + 1, HALF + 1, 0, NECK, 2.4f), at, 3);
                }
            }
        }
        if (part == 2) {
            if (into(t) == 0) {
                float a = roll(0, TAU);
                judge = new float[]{sin(a) * 7.6f, cos(a) * 7.6f};
                f.notice("The critic! Look at them", 0xC0C0FF);
                f.sound("entity.villager.no", judge[0], 2, judge[1], 4f, 0.5f);
            }
            if (into(t) >= 18) f.hit(new Hit.Unseen(judge[0], judge[1], 0, 0, 10));
        }
        if (t == start + acts * act) {
            fear().sootheAll();
            f.notice("A standing ovation", 0x80FF80);
            f.sound("entity.player.levelup", 0, 2, 0, 3f, 1.2f);
        }
        scene(t, f, part);
    }

    private void scene(int t, Frame f, int part) {
        float rise = smooth(t / 20f);
        put(f, boards, 0, -0.2f * (1 - rise), 0);
        put(f, curtain, 0, -6.5f * (1 - rise), HALF + 1.2f);
        boolean clapping = t >= start + acts * act;
        for (int i = 0; i < crowd.length; i++) {
            float x = (i - 4) * 1.6f;
            float hop = clapping || part == 1 ? Math.abs(sin(t * 0.3f + i)) * 0.3f : 0;
            put(f, crowd[i], x, -2.2f * (1 - rise) + hop, -HALF - 1.8f - (i % 2) * 0.8f);
        }
        if (part == 2) {
            put(f, critic, judge[0], -4.2f * (1 - smooth(into(t) / 14f)), judge[1])
                    .rotY((float) Math.atan2(judge[0], judge[1]));
        } else {
            hide(f, critic);
        }
        for (int i = 0; i < spots.length; i++) {
            Frame.State spot = put(f, spots[i], lights[i][0], 0, lights[i][1]);
            if (part != 0 || i >= hunting) spot.hide();
        }
        Hit volley = null;
        int due = 0;
        for (int k = -4; k <= 9 && volley == null; k++) {
            for (Hit hit : threats.at(t + k)) {
                volley = hit;
                due = k;
                break;
            }
        }
        for (int i = 0; i < roses.length; i++) {
            float x = (i - 3.5f) * 1.45f;
            float z = -due * 1.1f + (i % 3 - 1) * 0.7f;
            Frame.State rose = put(f, roses[i], x, 2.0f + (i % 2) * 0.2f, z);
            if (volley == null || Math.abs(z) > 9) rose.hide();
        }
        if (volley != null && due == 8) f.sound("entity.egg.throw", 0, 2, -HALF, 3f, 0.8f);
    }

    @Override
    public Coach coach(int t, Actor me) {
        if (t >= start + acts * act) return Coach.NONE;
        int part = part(t);
        if (part == 1) {
            boolean coming = !threats.at(t).isEmpty() || !threats.at(t + 1).isEmpty();
            return coming ? Coach.duck() : Coach.NONE;
        }
        if (part == 2) return Coach.NONE.saying("Look at the critic").lookingAt(judge[0], judge[1]);
        float a = (float) Math.atan2(me.pos.x, me.pos.z);
        float out = (float) Math.hypot(me.pos.x, me.pos.z);
        // Round and round the stage
        float wantX = cos(a) - sin(a) * (out - 3.8f) * 0.7f;
        float wantZ = -sin(a) - cos(a) * (out - 3.8f) * 0.7f;
        float wanted = (float) Math.atan2(wantX, wantZ);
        float bestX = me.pos.x, bestZ = me.pos.z, best = -1e9f;
        for (int i = 0; i < 24; i++) {
            float dir = wanted + TAU * i / 24;
            float score = cos(dir - wanted) * 0.5f + (part == 0 ? room(me, dir) : 0);
            float x = me.pos.x + sin(dir) * 1.4f;
            float z = me.pos.z + cos(dir) * 1.4f;
            if (Math.abs(x) > HALF - 0.2f || Math.abs(z) > HALF - 0.2f) score -= 1.5f;
            if (score > best) {
                best = score;
                bestX = x;
                bestZ = z;
            }
        }
        return Coach.go(bestX, bestZ, "Keep dancing, out of the light");
    }

    /** How near the lights come over the next while if you keep heading one way, and then curve with the wall. */
    private float room(Actor me, float dir) {
        float x = me.pos.x;
        float z = me.pos.z;
        float[][] at = new float[hunting][];
        for (int n = 0; n < hunting; n++) at[n] = lights[n].clone();
        float nearest = 3.4f;
        float total = 0;
        for (int k = 1; k <= 30; k++) {
            x = Math.max(-HALF + 0.2f, Math.min(HALF - 0.2f, x + sin(dir) * Sim.WALK));
            z = Math.max(-HALF + 0.2f, Math.min(HALF - 0.2f, z + cos(dir) * Sim.WALK));
            float close = 3.4f;
            for (float[] light : at) {
                float dx = x - light[0];
                float dz = z - light[1];
                float far = (float) Math.hypot(dx, dz);
                if (far > 0.05f) {
                    light[0] += dx / far * Math.min(chase, far);
                    light[1] += dz / far * Math.min(chase, far);
                }
                close = Math.min(close, far);
            }
            if (k <= 14) nearest = Math.min(nearest, close);
            total += close;
        }
        return nearest * 3 + total / 30;
    }
}
