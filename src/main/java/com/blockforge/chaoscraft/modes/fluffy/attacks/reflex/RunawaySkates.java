package com.blockforge.chaoscraft.modes.fluffy.attacks.reflex;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.fluffy.attacks.dodge.FluffyShapes;

/**
 * A pair of giant roller skates charges across the yard, too wide to dodge: hop them as they reach you.
 * Sometimes they skid to a stop just short, wait, and go again, so jump at the skates and not the clock.
 */
final class RunawaySkates extends Reflex {
    private static final float FROM = -8.5f, TO = 8.5f, BRAKE = -3.2f;

    private Bone left, right;
    private Bone[] wheels;
    private int charges, rev, brake;
    private float speed, half, deep;
    private float[][] lanes;
    private int[] starts;
    private boolean[] fake;
    private int next, known;

    @Override
    protected float yard() {
        return sized(6);
    }

    @Override
    protected void make() {
        charges = Math.round(stage.option("charges"));
        speed = Math.max(0.42f, stage.option("roll") * stage.speed());
        rev = Math.max(12, beat(14));
        brake = 12;
        half = 2.7f * size;
        deep = Math.max(0.3f, Math.min(1.0f, (4.6f * speed - 0.6f) / 2));
        lanes = new float[charges][];
        starts = new int[charges];
        fake = new boolean[charges];
        float share = stage.option("fakes") / 100;
        int crossing = (int) Math.ceil((TO - FROM) / speed);
        int at = stage.warn();
        for (int k = 0; k < charges; k++) {
            fake[k] = k > 0 && stage.random.nextFloat() < share;
            starts[k] = at;
            at += rev + crossing + (fake[k] ? brake : 0) + 12;
        }
        end = at + 8;

        left = skate("pink_concrete", "white_wool");
        right = skate("light_blue_concrete", "white_wool");
        wheels = new Bone[4];
        for (int i = 0; i < 4; i++) {
            wheels[i] = bone();
            String colour = i < 2 ? "yellow_concrete" : "lime_concrete";
            FluffyShapes.at(wheels[i], FluffyShapes.turnX(Shapes.disc(colour, 0.34f, 0.3f, -0.15f, 3), Math.PI / 2),
                    0, 0, 0);
            FluffyShapes.add(wheels[i], "white_concrete", 0.12f, 0.12f, 0, 0.12f, 0.12f, 0.36f);
        }
    }

    private Bone skate(String body, String lace) {
        Bone skate = bone();
        float w = 1.7f;
        FluffyShapes.add(skate, "iron_block", 0, -0.05f, 0, w * 0.7f, 0.12f, 1.5f);
        FluffyShapes.add(skate, body, 0, 0.3f, 0.1f, w, 0.55f, 1.7f);
        FluffyShapes.add(skate, body, 0, 0.95f, -0.4f, w * 0.85f, 0.9f, 0.85f);
        FluffyShapes.add(skate, "white_concrete", 0, 1.45f, -0.4f, w * 0.95f, 0.22f, 0.95f);
        for (int i = 0; i < 3; i++) FluffyShapes.add(skate, lace, 0, 0.62f + i * 0.28f, 0.12f - i * 0.04f, w * 0.6f, 0.08f, 0.2f);
        FluffyShapes.add(skate, "red_concrete", 0, 0.35f, 1.05f, w * 0.5f, 0.3f, 0.25f);
        return skate;
    }

    /** How far along its line the pair is, this many ticks into charge k. */
    private float along(int k, int s) {
        int go = s - rev;
        if (go < 0) return FROM;
        if (!fake[k]) return FROM + go * speed;
        int until = (int) Math.ceil((BRAKE - FROM) / speed);
        if (go < until) return FROM + go * speed;
        if (go < until + brake) return FROM + until * speed;
        return FROM + (go - brake) * speed;
    }

    private void lock(int k, Frame f) {
        float[] prey = leading(stage.target, rev + Math.round(-FROM / speed) / 2, 0.4f);
        float way = stage.random.nextFloat() * (float) Math.PI * 2;
        lanes[k] = new float[]{prey[0], prey[1], way};
        float[] l = lanes[k];
        for (int s = rev; ; s++) {
            float at = along(k, s);
            if (at > TO) break;
            boolean stopped = fake[k] && s > rev && along(k, s - 1) == at;
            if (stopped) continue;
            float[] p = turned(l[0], l[1], l[2], 0, at);
            Hit under = new Hit.Rect(p[0], p[1], half, deep, l[2], 0, 0.55f);
            // Only just ahead: outlines further on would give away a skid before it happens
            plan(starts[k] + s, starts[k] + s + 1, tick -> tick <= known ? under : null);
        }
        float[] horn = turned(l[0], l[1], l[2], 0, FROM);
        f.sound("block.note_block.didgeridoo", horn[0], 1, horn[1], 4f, 1.6f);
    }

    @Override
    protected void play(int t, Frame f) {
        known = t + 4;
        replan();
        if (t == 4) f.notice("Runaway skates! JUMP as they reach you", 0xFF7AC8);
        if (next < charges && t == starts[next]) lock(next++, f);
        int k = next - 1;
        if (k < 0) {
            float wait = yard() + 2;
            float rise = -3 * (1 - smooth(t / 14f));
            place(f, 0, wait, (float) Math.PI, rise, 0, t);
            return;
        }
        float[] l = lanes[k];
        int s = t - starts[k];
        float at = along(k, s);
        boolean rolling = s >= rev && at <= TO && !(fake[k] && at == along(k, s - 1));
        float shake = s < rev ? sin(t * 2.4) * 0.12f : 0;
        float[] p = turned(l[0], l[1], l[2], shake, Math.min(TO + 1.5f, at));
        float tip = s < rev ? -0.18f * smooth(s / 6f) : rolling ? 0.05f : -0.3f;
        place(f, p[0], p[1], l[2], at > TO + 1 ? -(at - TO - 1) * 0.8f : 0, tip, at * 3);
        if (s < rev) {
            float[] from = turned(l[0], l[1], l[2], 0, FROM);
            float[] to = turned(l[0], l[1], l[2], 0, TO);
            if (t % 3 == 0) {
                for (int side = -1; side <= 1; side += 2) {
                    float[] a = turned(from[0], from[1], l[2], side * half, 0), b = turned(to[0], to[1], l[2], side * half, 0);
                    for (int i = 0; i <= 14; i++) {
                        f.dust(0xFF4FA0, lerp(a[0], b[0], i / 14f), 0.15f, lerp(a[1], b[1], i / 14f), 1, 0, 1.6f);
                    }
                }
            }
            if (s % 4 == 0) f.sound("block.note_block.hat", p[0], 1, p[1], 4f, 0.8f + s / (float) rev);
        } else if (rolling) {
            if (t % 2 == 0) {
                f.sound("entity.minecart.riding", p[0], 0.5f, p[1], 2.5f, 1.8f);
                float[] tail = turned(p[0], p[1], l[2], 0, -1);
                f.particle("CLOUD", tail[0], 0.2f, tail[1], 6, half * 0.6f);
            }
        } else if (fake[k] && at < 0) {
            if (along(k, s - 2) != at && along(k, s - 1) == at) {
                f.sound("block.grindstone.use", p[0], 0.5f, p[1], 4f, 1.7f);
                f.notice("SCREEECH...", 0xFFE66D);
            }
            f.particle("CRIT", p[0], 0.2f, p[1], 6, half * 0.6f);
        }
    }

    private void place(Frame f, float x, float z, float way, float y, float tip, float roll) {
        float apart = half - 0.9f;
        for (int side = -1; side <= 1; side += 2) {
            float[] p = turned(x, z, way, side * apart, 0);
            f.bone(side < 0 ? left : right).at(p[0], y + 0.42f, p[1]).rotY(way).rotX(tip)
                    .scale(half / 2.7f, 1, 1);
            for (int end2 = 0; end2 < 2; end2++) {
                float[] w = turned(p[0], p[1], way, 0, end2 == 0 ? 0.55f : -0.55f);
                Frame.State wheel = f.bone(wheels[(side < 0 ? 0 : 2) + end2]);
                wheel.at(w[0], y + 0.3f, w[1]).rotY(way + Math.PI / 2).rotZ(-roll);
            }
        }
    }

    @Override
    public Coach coach(int t, Actor me) {
        return timed(t, me, Coach.NONE);
    }
}
