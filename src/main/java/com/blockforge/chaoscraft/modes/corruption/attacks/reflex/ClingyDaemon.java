package com.blockforge.chaoscraft.modes.corruption.attacks.reflex;

import com.blockforge.chaoscraft.api.rig.*;

/**
 * A little daemon drifts about. When it glows blue it wants company: be inside its ring as the pulse
 * lands. When it turns red it is about to burst: be well outside.
 */
public class ClingyDaemon extends Quick {
    private int pulses;
    private int[] when;
    private boolean[] burst;
    private float near, far, rateX, rateZ, atX, atZ;
    private Bone hug, flee, pulseBlue, pulseRed, crownBlue, crownRed;

    @Override
    protected void build() {
        pulses = Math.round(stage.option("pulses"));
        near = stage.option("cling-radius") * stage.size();
        far = stage.option("burst-radius") * stage.size();
        float rate = 0.026f * Math.min(1.25f, stage.speed());
        rateX = rate * (stage.random.nextBoolean() ? 1 : -1);
        rateZ = rate * (1.2f + stage.random.nextFloat() * 0.3f) * (stage.random.nextBoolean() ? 1 : -1);
        atX = stage.random.nextFloat() * TAU;
        atZ = stage.random.nextFloat() * TAU;
        when = new int[pulses];
        burst = new boolean[pulses];
        int first = stage.random.nextInt(2);
        int at = stage.warn() + 18;
        for (int i = 0; i < pulses; i++) {
            when[i] = at;
            burst[i] = i < 2 ? (i == 0) == (first == 0) : stage.random.nextBoolean();
            for (int t = at; t < at + 4; t++) {
                float[] d = where(t);
                plan(t, 1, burst[i] ? new Hit.Circle(d[0], d[1], far, 0, FULL) : Hit.outside(d[0], d[1], near, 0, FULL));
            }
            at += Math.max(32, Math.round(lerp(46, 34, i / (float) pulses) / stage.speed()));
        }
        hug = hoop("light_blue_stained_glass", "sea_lantern");
        flee = hoop("red_stained_glass", "redstone_block");
        pulseBlue = hoop("light_blue_concrete", "light_blue_concrete");
        pulseRed = hoop("red_concrete", "red_concrete");
        crownBlue = make(box("sea_lantern", 0, 0, 0, 0.45f, 0.45f, 0.45f).rotY(0.78).rotX(0.6),
                box("cyan_concrete", 0, 0, 0, 1.1f, 0.12f, 0.12f), box("cyan_concrete", 0, 0, 0, 0.12f, 0.12f, 1.1f));
        crownRed = make(box("redstone_block", 0, 0, 0, 0.5f, 0.5f, 0.5f).rotY(0.78).rotX(0.6),
                box("red_concrete", 0, 0, 0, 1.3f, 0.12f, 0.12f).rotY(0.78), box("red_concrete", 0, 0, 0, 0.12f, 0.12f, 1.3f).rotY(0.78));
        yard(Fence.circle(0, 0, 6.5f));
    }

    /** A ring of radius one, to be scaled up. */
    private Bone hoop(String block, String stud) {
        Bone hoop = bone();
        for (int i = 0; i < 20; i++) {
            float a = TAU * i / 20;
            hoop.add(box(i % 5 == 0 ? stud : block, sin(a), 0.08f, cos(a), 0.34f, 0.12f, 0.07f).rotY(a));
        }
        return hoop;
    }

    private float[] where(int t) {
        return new float[]{2.3f * sin(atX + rateX * t), 2.3f * sin(atZ + rateZ * t)};
    }

    @Override
    public int duration() {
        return when[pulses - 1] + 18;
    }

    private int next(int t) {
        for (int i = 0; i < pulses; i++) if (t < when[i] + 4) return i;
        return -1;
    }

    @Override
    protected void paint(int t, Frame f) {
        float[] d = where(t);
        float y = 1.3f + sin(t * 0.18f) * 0.2f + (1 - smooth(t / 14f)) * 5;
        int i = next(t);
        for (Bone bone : new Bone[]{hug, flee, pulseBlue, pulseRed, crownBlue, crownRed}) f.bone(bone).hide();
        f.prop("daemon", "mob:vex", d[0], y, d[1], towards(d[0], d[1], px(), pz()) * -57.3f, 1.6f);
        if (t % 3 == 0) f.particle("SCULK_SOUL", d[0], y, d[1], 2, 0.3f);
        if (i < 0) return;
        boolean red = burst[i];
        float radius = red ? far : near;
        pose(f, red ? flee : hug).at(d[0], 0, d[1]).rotY(t * (red ? 0.09f : -0.05f)).scale(radius, 1, radius);
        pose(f, red ? crownRed : crownBlue).at(d[0], y + 1.1f, d[1]).rotY(t * 0.2f);
        int left = when[i] - t;
        if (left > 0 && left <= 20) {
            // The pulse ring meets the ring on the floor just as it goes off
            float s = red ? far * (1 - left / 20f) + 0.1f : near + left * 0.22f;
            pose(f, red ? pulseRed : pulseBlue).at(d[0], 0.12f, d[1]).scale(s, 1, s);
        }
        if (left == 20) f.sound(red ? "entity.vex.charge" : "block.amethyst_block.chime", d[0], y, d[1], 2.5f, red ? 0.7f : 1.4f);
        if (left > 0 && left <= 20 && left % 5 == 0) {
            f.sound("block.note_block.hat", d[0], y, d[1], 1.6f, red ? 0.7f : 1.7f);
        }
        if (left == 0) {
            if (red) {
                f.sound("entity.generic.explode", d[0], 1, d[1], 1.4f, 1.1f);
                f.particle("EXPLOSION", d[0], 1, d[1], 4, far * 0.4f);
                for (int k = 0; k < 16; k++) {
                    float[] p = off(d[0], d[1], TAU * k / 16, far * 0.7f);
                    f.particle("FLAME", p[0], 0.5f, p[1], 3, 0.3f);
                }
            } else {
                f.sound("block.sculk_shrieker.shriek", d[0], 1, d[1], 0.9f, 1.8f);
                for (int k = 0; k < 20; k++) {
                    float[] p = off(d[0], d[1], TAU * k / 20, near + 1.2f);
                    f.particle("REVERSE_PORTAL", p[0], 0.8f, p[1], 8, 0.4f);
                }
            }
        }
    }

    @Override
    public Coach coach(int t, Actor me) {
        int i = next(t);
        if (i < 0) return Coach.NONE;
        float[] d = where(when[i] + 2);
        float way = towards(d[0], d[1], me.pos.x, me.pos.z);
        float[] to;
        if (burst[i]) {
            to = off(d[0], d[1], way, far + 0.9f);
            // Pinned against the edge of the yard: go out through the middle instead
            if (Math.hypot(to[0], to[1]) > 6.1f) to = off(d[0], d[1], towards(d[0], d[1], 0, 0), far + 0.9f);
        } else {
            if (dist(me.pos.x, me.pos.z, d[0], d[1]) < near - 0.8f) return Coach.NONE;
            to = off(d[0], d[1], way, Math.max(0, near - 1.1f));
        }
        return Coach.run(to[0], to[1], burst[i] ? "Get away from it!" : "Stay with it!");
    }

    @Override
    public int immunityTicks() {
        return 14;
    }
}
