package com.blockforge.chaoscraft.modes.tutorial.attacks.reflex;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.tutorial.attacks.display.Toy;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

/**
 * A runaway spinning top. It wobbles, picks its line and charges, and each take-off leaves a ripple
 * in the floor: step off the line first, then hop the ripple.
 */
class WobblyTop extends Drill {
    private static final float EDGE = 5.8f, FIRST = 1.2f, LAST = 9;

    private Bone top, ripple;
    private final Bone[] waves = new Bone[2];
    private int charges, wobble, cycle;
    private float speed, wave, wide;
    private Vector3f[] from, to;

    @Override
    protected void build() {
        charges = Math.round(stage.option("charges"));
        wobble = beat(stage.option("wobble-ticks"), 18);
        speed = Math.max(0.22f, Math.min(0.45f, stage.option("top-speed") * stage.speed()));
        wave = Math.max(0.2f, Math.min(0.34f, 0.22f * stage.speed()));
        wide = 0.85f * Math.max(0.8f, Math.min(1.3f, stage.size()));
        cycle = wobble + (int) Math.ceil(2 * EDGE / speed) + 8;
        from = new Vector3f[charges + 1];
        to = new Vector3f[charges];
        double a = stage.random.nextDouble() * 1.6 - 0.8;
        from[0] = new Vector3f(sin(a) * EDGE, 0, cos(a) * EDGE);

        float s = wide / 0.85f;
        top = bone();
        top.add(Kit.box("iron_block", 0, 0.12f * s, 0, 0.16f * s, 0.24f * s, 0.16f * s));
        Toy.disc(top, "blue_concrete", 0, 0.34f * s, 0, 0.45f * s, 0.22f * s);
        Toy.disc(top, "red_concrete", 0, 0.62f * s, 0, 0.9f * s, 0.34f * s);
        Toy.disc(top, "yellow_concrete", 0, 0.94f * s, 0, 0.72f * s, 0.3f * s);
        Toy.disc(top, "lime_concrete", 0, 1.2f * s, 0, 0.45f * s, 0.22f * s);
        top.add(Kit.box("stripped_oak_log", 0, 1.62f * s, 0, 0.18f * s, 0.65f * s, 0.18f * s));
        top.add(Kit.box("red_concrete", 0, 2.02f * s, 0, 0.34f * s, 0.2f * s, 0.34f * s));
        for (int k = 0; k < waves.length; k++) {
            Bone ring = bone();
            for (int i = 0; i < 30; i++) {
                double r = Math.PI * 2 * i / 30;
                ring.add(Kit.box(i % 2 == 0 ? "orange_concrete" : "yellow_concrete", sin(r), 0.18f, cos(r), 0.215f,
                        0.3f, 0.12f).rotY(r));
            }
            waves[k] = ring;
        }
        ripple = bone();
        for (Part part : Shapes.ring("white_concrete", EDGE + 0.4f, 36, 0.14f, 0.03f, 0.03f)) ripple.add(part.ghost());
        yard(Fence.circle(0, 0, 6.5f));
    }

    private int begins(int i) {
        return stage.warn() + i * cycle;
    }

    private int goes(int i) {
        return begins(i) + wobble;
    }

    @Override
    public int duration() {
        return begins(charges) + 30;
    }

    /** Where the top is: waiting at the end of its last charge, or part way along this one. */
    private Vector3f where(int t) {
        int i = Math.max(0, Math.min(charges - 1, (t - stage.warn()) / cycle));
        if (to[i] == null) return from[i];
        float length = from[i].distance(to[i]);
        float u = clamp01((t - goes(i)) * speed / Math.max(0.01f, length));
        return new Vector3f(from[i]).lerp(to[i], u);
    }

    private float radius(int i, int t) {
        return FIRST + (t - goes(i)) * wave;
    }

    private boolean rippling(int i, int t) {
        return to[i] != null && t >= goes(i) && radius(i, t) <= LAST;
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        if (t < begins(charges)) {
            Vector3f at = where(t);
            hits.add(new Hit.Circle(at.x, at.z, wide, 0, 2.2f));
        }
        for (int i = 0; i < charges; i++) {
            if (rippling(i, t)) hits.add(new Hit.Ring(from[i].x, from[i].z, radius(i, t), 0.4f, 0, 0.5f));
        }
        return hits;
    }

    /** The end of a charge from a point through another, stopping at the edge of the floor. */
    private Vector3f charge(Vector3f start, Vector3f through) {
        Vector3f way = new Vector3f(through).sub(start);
        way.y = 0;
        if (way.lengthSquared() < 0.3f) way.set(-start.x, 0, -start.z);
        if (way.lengthSquared() < 0.3f) way.set(0, 0, -1);
        way.normalize();
        float along = start.x * way.x + start.z * way.z;
        float length = -along + (float) Math.sqrt(Math.max(0, along * along + EDGE * EDGE - start.lengthSquared()));
        return way.mul(Math.max(0, Math.min(2 * EDGE, length))).add(start);
    }

    @Override
    protected void show(int t, Frame f) {
        countIn(t, f);
        float sink = sunk(t);
        f.bone(ripple).at(0, -sink, 0);
        int i = Math.max(0, Math.min(charges - 1, (t - stage.warn()) / cycle));
        if (t >= stage.warn() && t == begins(i) && from[i] != null) {
            Vector3f aim = new Vector3f(stage.target.pos);
            for (int k = 0; k < 3; k++) aim = heading(wobble + Math.round(aim.distance(from[i]) / speed));
            to[i] = charge(from[i], aim);
            from[i + 1] = to[i];
            replan();
            f.sound("block.note_block.bit", from[i].x, 1, from[i].z, 3f, 0.6f);
        }
        Vector3f at = where(t);
        boolean shaking = t >= begins(i) && t < goes(i);
        float tilt = shaking ? 0.3f * sin(t * 0.9) : 0.09f * sin(t * 0.3);
        float tumble = smooth((t - begins(charges)) / 16f) * 1.4f;
        f.bone(top).at(at.x, -sink, at.z).rotZ(tilt + tumble).rotY(t * 0.9);
        if (to[i] != null && t < goes(i)) {
            if (t % 3 == 0) Kit.line(f, 0xFF4030, from[i].x, from[i].z, to[i].x, to[i].z, 0.2f, 14);
            mark(f, t, new Hit.Lane(from[i].x, from[i].z, to[i].x, to[i].z, wide * 2, 0, 2));
        }
        if (to[i] != null && t == goes(i)) {
            f.sound("entity.wind_charge.wind_burst", at.x, 1, at.z, 2f, 0.8f);
            f.particle("CLOUD", at.x, 0.2f, at.z, 24, 0.6f);
        }
        if (to[i] != null && t > goes(i) && at.distance(to[i]) > 0.1f && t % 3 == 0) {
            f.particle("CRIT", at.x, 0.2f, at.z, 6, 0.5f);
            f.sound("block.note_block.hat", at.x, 0, at.z, 1.5f, 1.6f);
        }
        int used = 0;
        for (int k = 0; k < charges && used < waves.length; k++) {
            if (!rippling(k, t)) continue;
            float r = radius(k, t);
            f.bone(waves[used++]).at(from[k].x, -sink, from[k].z).scale(r, 1, r);
        }
        while (used < waves.length) hide(f, waves[used++]);
        if (t == stage.warn() - 30) f.notice("Step off its line, then hop the ripple", 0xFFD040);
        cheer(t, f);
    }

    @Override
    public int immunityTicks() {
        return 12;
    }
}
