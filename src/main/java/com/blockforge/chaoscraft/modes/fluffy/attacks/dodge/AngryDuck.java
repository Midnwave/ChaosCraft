package com.blockforge.chaoscraft.modes.fluffy.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

/**
 * A rubber duck the size of a cottage turns on the spot, hosing a stream of bubbles round the yard. Run
 * round with it, hop the ripples, and watch out: it turns back, and later it blows bubbles from both ends.
 */
public class AngryDuck extends DodgeScript {
    private static final float HUB_Z = 5;
    private static final float NEAR = 2.2f, FAR = 7.8f;
    private static final float REACH = 9.5f;
    private static final float HALF = 0.46f;
    private static final int PAUSE = 18;

    private Bone duck, fence;
    private final Bone[] streams = new Bone[2];
    private final Bone[][] ripples = new Bone[4][22];
    private final List<Integer> turns = new ArrayList<>();
    private float[] angle;
    private boolean[] resting;
    private int second, every, end;

    @Override
    protected void build() {
        int active = Math.round(stage.option("active-ticks"));
        int warn = stage.warn();
        end = warn + active;
        second = warn + Math.round(active * 0.6f);
        every = Math.max(32, Math.round(stage.option("ripple-every") / stage.speed()));

        int reversals = Math.round(stage.option("reversals"));
        for (int i = 1; i <= reversals; i++) {
            turns.add(warn + active * i / (reversals + 1) + stage.random.nextInt(9) - 4);
        }
        float direction = stage.random.nextBoolean() ? 1 : -1;
        float step = Math.min(0.052f, 0.04f * stage.speed());
        double toTarget = Math.atan2(stage.target.pos.x, stage.target.pos.z - HUB_Z);
        float current = (float) toTarget - direction * 1.7f;
        angle = new float[end + 20];
        resting = new boolean[angle.length];
        int rest = 0;
        for (int t = 0; t < angle.length; t++) {
            if (turns.contains(t)) {
                direction = -direction;
                rest = PAUSE;
            }
            angle[t] = current;
            resting[t] = rest > 0;
            if (rest > 0) rest--;
            else if (t >= warn) current += direction * step;
        }

        float s = 1.9f * stage.size();
        duck = bone();
        FluffyShapes.duck(duck, s);
        for (int b = 0; b < 2; b++) {
            streams[b] = bone();
            for (float r = 2.6f; r < REACH; r += 1.25f) {
                for (int k = -1; k <= 1; k++) {
                    float wide = k * HALF * 0.72f;
                    float big = 0.25f + r * 0.055f + (stage.random.nextFloat() * 0.15f);
                    String bubble = k == 0 ? "white_stained_glass" : "light_blue_stained_glass";
                    streams[b].add(FluffyShapes.box(bubble, sin(wide) * r, 1.0f + stage.random.nextFloat() * 0.8f,
                            cos(wide) * r, big, big, big).rotY(stage.random.nextDouble()));
                }
            }
        }
        for (Bone[] ripple : ripples) {
            for (int i = 0; i < ripple.length; i++) {
                ripple[i] = bone().add(FluffyShapes.box("cyan_wool", 0, 0, 0, 0.3f, 0.45f, 1));
            }
        }
        fence = bone();
        FluffyShapes.candyFence(fence, FAR);
    }

    @Override
    public Fence fence(int t) {
        return Fence.ring(0, HUB_Z, NEAR, FAR);
    }

    @Override
    public int duration() {
        return end + 12;
    }

    private float ripplePace() {
        return 0.3f * Math.max(1, stage.speed());
    }

    private float angleAt(int t) {
        return angle[Math.max(0, Math.min(angle.length - 1, t))];
    }

    private boolean spraying(int t) {
        return t >= stage.warn() && t < end && !resting[t];
    }

    private Hit.Sector stream(int t, int which) {
        if (!spraying(t) || which == 1 && t < second) return null;
        float now = angleAt(t), before = angleAt(t - 1);
        float turned = wrap(now - before);
        float base = now + which * (float) Math.PI;
        return new Hit.Sector(0, HUB_Z, 1.4f, REACH, base - Math.max(0, turned) - HALF,
                base - Math.min(0, turned) + HALF, 0, 3);
    }

    /** The radius of ripple number i at tick t, or a negative number when there is none. */
    private float ripple(int i, int t) {
        int born = stage.warn() + 24 + i * every;
        if (born >= end - 20 || t < born) return -1;
        float r = 1.6f + (t - born) * ripplePace();
        return r > REACH ? -1 : r;
    }

    private Hit.Ring ring(int i, int t) {
        float r = ripple(i, t);
        return r < 0 ? null : new Hit.Ring(0, HUB_Z + i * 0.002f, r, 0.3f, 0, 0.55f);
    }

    @Override
    protected void frame(int t, Frame f) {
        int warn = stage.warn();
        float a = angleAt(t);
        float rise = smooth(t / 14f);
        float quack = 1 + (resting[Math.min(t, resting.length - 1)] ? 0.1f * sin(t * 0.9) : 0.02f * sin(t * 0.5));
        f.bone(duck).at(0, -5 * (1 - rise) + 0.1f * sin(t * 0.2), HUB_Z).rotY(a).scale(quack);

        for (int b = 0; b < 2; b++) {
            Frame.State stream = f.bone(streams[b]).at(0, 0.08f * sin(t * 0.7 + b), HUB_Z).rotY(a + b * Math.PI);
            Hit.Sector hit = stream(t, b);
            if (hit == null) stream.hide();
            else {
                f.hit(hit);
                if (t % 3 == 0) {
                    float dir = a + b * (float) Math.PI;
                    f.particle("BUBBLE_POP", sin(dir) * 5.5f, 1.2f, HUB_Z + cos(dir) * 5.5f, 8, 1.6f);
                }
            }
        }
        if (t >= second - 34 && t < second && t % 4 == 0) {
            f.warn(new Hit.Sector(0, HUB_Z, 1.4f, REACH, a + (float) Math.PI - HALF, a + (float) Math.PI + HALF,
                    0, 3), 0x66CCFF);
        }
        for (int i = 0; i < ripples.length; i++) {
            float r = ripple(i, t);
            for (int k = 0; k < ripples[i].length; k++) {
                Frame.State piece = f.bone(ripples[i][k]);
                if (r < 0) {
                    piece.hide();
                    continue;
                }
                double at = Math.PI * 2 * k / ripples[i].length;
                float length = (float) (Math.PI * 2 * r / ripples[i].length) * 1.06f;
                piece.at(sin(at) * r, 0.24f, HUB_Z + cos(at) * r).rotY(at + Math.PI / 2).scale(1, 1, length);
            }
            Hit.Ring hit = ring(i, t);
            if (hit != null) f.hit(hit);
            if (ripple(i, t + 1) >= 0 && ripple(i, t) < 0) f.sound("entity.generic.splash", 0, 1, HUB_Z, 2f, 1.4f);
        }

        if (t == 1) f.sound("entity.chicken.ambient", 0, 4, HUB_Z, 3f, 0.5f);
        if (t == warn) {
            f.sound("entity.puffer_fish.blow_up", 0, 3, HUB_Z, 3f, 0.6f);
            f.notice("QUACK! Keep running round it", 0xFFDD33);
        }
        for (int turn : turns) {
            if (t == turn) {
                f.sound("entity.chicken.hurt", 0, 4, HUB_Z, 3f, 0.5f);
                f.notice("It's turning back!", 0xFFDD33);
            }
        }
        if (t == second - 34) f.notice("Both ends are about to blow", 0x66CCFF);
        if (spraying(t) && t % 6 == 0) f.sound("block.bubble_column.upwards_ambient", sin(a) * 4, 1,
                HUB_Z + cos(a) * 4, 3f, 1.6f);
        f.bone(fence).at(0, -1.4f * (1 - rise), HUB_Z);
    }

    @Override
    public int immunityTicks() {
        return 16;
    }

    @Override
    public Coach coach(int t, Actor me) {
        float mine = (float) Math.atan2(me.pos.x, me.pos.z - HUB_Z);
        float a = angleAt(t + 3);
        float wanted;
        if (t >= second - 34) {
            float left = a + (float) Math.PI / 2, right = a - (float) Math.PI / 2;
            wanted = Math.abs(wrap(left - mine)) < Math.abs(wrap(right - mine)) ? left : right;
        } else {
            wanted = a + (float) Math.PI;
        }
        float step = Math.max(-0.5f, Math.min(0.5f, wrap(wanted - mine)));
        float next = mine + step;
        float x = sin(next) * 3.8f, z = HUB_Z + cos(next) * 3.8f;
        boolean jump = false;
        float distance = me.distanceXZ(0, HUB_Z);
        for (int i = 0; i < ripples.length; i++) {
            float r = ripple(i, t);
            if (r < 0) continue;
            float ticks = (distance - r - 0.45f) / ripplePace();
            if (ticks <= 2.4f && distance - r > -0.3f) jump = me.air <= 0.001f;
        }
        return new Coach(x, z, jump, false, true, jump ? "Hop the ripple!" : "Stay behind the duck");
    }
}
