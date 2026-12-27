package com.blockforge.chaoscraft.modes.fluffy.attacks.unique;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.fluffy.attacks.dodge.FluffyShapes;

import java.util.List;

/**
 * A baby bunny sleeps under a ceiling of bells. Hop the marbles that roll at you, but when you feel a
 * hiccup coming, hold your breath: a hic that goes off throws you straight up into the bells.
 */
final class HushMobile extends DodgeScript {
    private static final float YARD = 10;
    private static final float BELLS = 3.35f;
    private static final float ROLL = 0.45f;
    private static final int MARBLES = 4;

    private Bone bunny, mobile;
    private final Bone[] marbles = new Bone[MARBLES];
    private final float[][] rolling = new float[MARBLES][];
    private int hics, sent, hicAt, gap, base, thrown;

    @Override
    protected void build() {
        rail(Fence.circle(0, 0, YARD));
        hics = Math.round(stage.option("hics"));
        base = Math.max(30, Math.round(stage.option("hic-every") / stage.speed()));
        gap = base;
        hicAt = stage.warn() + 30;

        mobile = bone();
        for (float r : new float[]{3, 6, 9}) {
            FluffyShapes.ring(mobile, "stripped_cherry_log", 0, 4.6f, 0, r, (int) (r * 4), 0.18f, 0.18f);
            for (int i = 0; i < (int) (r * 2); i++) {
                double a = Math.PI * 2 * i / (int) (r * 2) + r;
                float x = sin(a) * r, z = cos(a) * r;
                FluffyShapes.add(mobile, "white_wool", x, 4.25f, z, 0.05f, 0.7f, 0.05f);
                FluffyShapes.add(mobile, "gold_block", x, 3.75f, z, 0.45f, 0.45f, 0.45f);
            }
        }
        bunny = bone();
        FluffyShapes.bunny(bunny, 1.9f, "white_wool");
        for (int i = 0; i < MARBLES; i++) {
            marbles[i] = bone();
            FluffyShapes.ball(marbles[i], i % 2 == 0 ? "light_blue_stained_glass" : "lime_stained_glass", 0, 0, 0, 0.6f);
            FluffyShapes.add(marbles[i], i % 2 == 0 ? "blue_concrete" : "green_concrete", 0, 0, 0, 0.3f, 0.3f, 0.3f);
        }
    }

    @Override
    public int duration() {
        return stage.warn() + 30 + hics * base + 24;
    }

    @Override
    public Fence fence(int t) {
        return Fence.circle(0, 0, YARD);
    }

    /** A marble aimed to reach someone on a tick, well clear of any hiccup. */
    private void roll(int arrive) {
        Actor who = stage.actors.get(sent % stage.actors.size());
        double a = stage.random.nextDouble() * Math.PI * 2;
        rolling[sent++ % MARBLES] = new float[]{who.pos.x, who.pos.z, sin(a), cos(a), arrive};
    }

    private Hit marble(float[] m, int t) {
        float gone = (t - m[4]) * ROLL;
        if (gone > 2 * YARD) return null;
        return new Hit.Circle(m[0] + m[2] * gone, m[1] + m[3] * gone, 0.55f * stage.size() + 0.1f, 0, 0.7f);
    }

    @Override
    protected void frame(int t, Frame f) {
        float rise = smooth(t / 20f);
        boolean live = t >= stage.warn() && thrown < hics;
        if (t == stage.warn() - 8) roll(stage.warn() + 16);
        if (live || t >= stage.warn() && t < hicAt + 20) {
            f.hit(new Hit.Circle(0, 0, YARD + 1, BELLS, 5));
        }
        if (thrown < hics && t == hicAt - 18) {
            f.sound("entity.fox.sniff", 0, 2, 0, 3f, 1.5f);
            f.notice("hic... hold your breath! (sneak)", 0xFF9AD5);
        }
        if (thrown < hics && t == hicAt) {
            thrown++;
            Hics.hic(f, 0, 2, 0);
            f.sound("block.slime_block.place", 0, 1, 0, 3f, 1.8f);
            for (Actor actor : stage.actors) {
                // Holding your breath stops it, and doing so shakes one off
                if (!actor.sneaking) f.push(actor.pos.x, actor.pos.z, 0.1f, 0, 0.62f, 0);
                else if (thrown % 2 == 0) stage.release(actor);
            }
            if (thrown < hics) {
                // The fuller someone is, the sooner the next one comes
                gap = Math.max(30, base - 3 * stage.stacks(Hics.fullest(stage)));
                hicAt = t + gap;
                roll(t + gap / 2 + 1);
            }
        }

        f.bone(mobile).at(0, 5 * (1 - rise), 0).rotY(sin(t * 0.02) * 0.05);
        boolean startled = thrown > 0 && t - (hicAt - gap) < 8;
        f.bone(bunny).at(0, -3 * (1 - rise) + (startled ? 0.2f : 0), YARD + 1.5f).rotY(Math.PI)
                .scale(1, 1 + sin(t * 0.08) * 0.05f, 1);
        if (t % 24 == 0) f.particle("CLOUD", 1, 3, YARD + 0.5f, 2, 0.2f);
        if (t % 20 == 0 && t >= stage.warn()) f.sound("block.note_block.bell", 0, 4, 0, 1f, 1.8f);
        if (t % 8 == 0) {
            for (int i = 0; i < 24; i++) {
                double a = Math.PI * 2 * i / 24 + t * 0.01;
                f.dust(0xFFD23F, sin(a) * 6, 3.6f, cos(a) * 6, 1, 0, 0.9f);
            }
        }

        for (int i = 0; i < MARBLES; i++) {
            float[] m = rolling[i];
            Frame.State ball = f.bone(marbles[i]);
            Hit hit = m == null ? null : marble(m, t);
            if (hit == null) {
                ball.hide();
                continue;
            }
            Hit.Circle c = (Hit.Circle) hit;
            if (Math.hypot(c.x(), c.z()) > YARD + 3) {
                ball.hide();
                continue;
            }
            ball.at(c.x(), c.radius(), c.z()).rotX(t * 0.3 * m[3]).rotZ(-t * 0.3 * m[2]).scale(c.radius() / 0.6f);
            if (t >= stage.warn()) f.hit(c);
            if (t < m[4] && t % 4 == 0) {
                f.warn(new Hit.Lane(c.x(), c.z(), m[0] + m[2] * 3, m[1] + m[3] * 3, c.radius() * 2, 0, 0.7f), 0x40C0FF);
            }
            if (t % 5 == 0) f.sound("block.bamboo_wood.hit", c.x(), 0, c.z(), 1.2f, 1.6f);
        }
    }

    @Override
    public Coach coach(int t, Actor me) {
        if (thrown < hics && t >= hicAt - 3 && t <= hicAt) {
            return new Coach(null, null, false, true, false, "Hold it...");
        }
        if (me.air <= 0.001f) {
            for (float[] m : rolling) {
                if (m == null) continue;
                Hit hit = marble(m, t + 1);
                if (hit != null && t + 1 >= stage.warn() && HitMath.touches(hit, null, me, List.of())) {
                    return Coach.jumpNow();
                }
            }
        }
        return Coach.NONE;
    }
}
