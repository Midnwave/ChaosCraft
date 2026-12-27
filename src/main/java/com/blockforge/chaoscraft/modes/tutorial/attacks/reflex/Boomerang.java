package com.blockforge.chaoscraft.modes.tutorial.attacks.reflex;

import com.blockforge.chaoscraft.api.rig.*;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

/**
 * Sports practice: a boomerang is thrown at you, loops round behind and comes back. High means duck,
 * low means jump, and it rarely comes home at the height it left.
 */
class Boomerang extends Drill {
    private static final float HX = 0.7f, HZ = 8.6f;
    private static final int WIND = 14, LOOP = 20, HOME = 16;

    private Bone thrower, arm, blade;
    private int flight, cycle;
    private float speed, size;
    private boolean[] highOut;
    private final List<Vector3f[]> paths = new ArrayList<>();

    @Override
    protected void build() {
        size = stage.size();
        speed = Math.max(0.34f, Math.min(0.75f, stage.option("boomerang-speed") * stage.speed()));
        flight = (int) Math.ceil(15.5f / speed);
        int count = Math.round(stage.option("throws"));
        cycle = WIND + flight * 2 + LOOP + HOME + beat(stage.option("gap-ticks"), 12);
        highOut = new boolean[count];
        for (int i = 0; i < count; i++) {
            highOut[i] = i == 0 || stage.random.nextBoolean();
            paths.add(new Vector3f[4]);
        }
        thrower = Kit.buddy(bone(), 1f, "orange_wool", "green_wool");
        arm = bone();
        arm.add(Kit.box("orange_wool", 0, 0.5f, 0, 0.26f, 1.0f, 0.3f));
        arm.add(Kit.box("stripped_birch_wood", 0, 1.08f, 0, 0.24f, 0.22f, 0.26f));
        float s = Math.min(1.4f, size);
        blade = bone();
        blade.add(Kit.box("stripped_oak_wood", 0.45f * s, 0, 0, 1.2f * s, 0.14f, 0.36f * s));
        blade.add(Kit.box("stripped_oak_wood", 0, 0.001f, 0.45f * s, 0.36f * s, 0.14f, 1.2f * s));
        blade.add(Kit.box("red_concrete", 0.85f * s, 0, 0, 0.18f * s, 0.17f, 0.4f * s));
        blade.add(Kit.box("red_concrete", 0, 0, 0.85f * s, 0.4f * s, 0.17f, 0.18f * s));
        blade.add(Kit.box("blue_concrete", 0.05f, 0, 0.05f, 0.42f * s, 0.18f, 0.42f * s));
        yard(Fence.circle(0, 0, 6));
    }

    private int thrown(int i) {
        return stage.warn() - WIND + i * cycle + WIND;
    }

    @Override
    public int duration() {
        return thrown(highOut.length - 1) + flight * 2 + LOOP + HOME + 16;
    }

    /** A straight pass of fixed length from a point through another. */
    private Vector3f past(Vector3f from, Vector3f through) {
        Vector3f way = new Vector3f(through).sub(from);
        way.y = 0;
        if (way.lengthSquared() < 0.2f) way.set(0, 0, -1);
        return way.normalize().mul(flight * speed).add(from);
    }

    /** The pass under way at tick t: 0 out, 1 back, or -1 between them. */
    private int pass(int i, int t) {
        int u = t - thrown(i);
        if (u >= 0 && u <= flight) return 0;
        if (u >= flight + LOOP && u <= flight * 2 + LOOP) return 1;
        return -1;
    }

    /** Where it is along a pass, or null before that pass is aimed. */
    private Vector3f at(int i, int pass, int t) {
        Vector3f[] p = paths.get(i);
        Vector3f from = p[pass * 2], to = p[pass * 2 + 1];
        if (from == null || to == null) return null;
        float u = (t - thrown(i) - pass * (flight + LOOP)) / (float) flight;
        return new Vector3f(from).lerp(to, clamp01(u));
    }

    private boolean high(int i, int pass) {
        return highOut[i] == (pass == 0);
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        for (int i = 0; i < highOut.length; i++) {
            int pass = pass(i, t);
            if (pass < 0) continue;
            Vector3f at = at(i, pass, t);
            // Just out of the hand it is still finding its height
            if (at == null || t - thrown(i) - pass * (flight + LOOP) < 5) continue;
            float wide = 0.55f * Math.max(0.8f, Math.min(1.3f, size));
            hits.add(high(i, pass) ? new Hit.Circle(at.x, at.z, wide, 1.55f, 2.6f)
                    : new Hit.Circle(at.x, at.z, wide, 0, 0.5f));
        }
        return hits;
    }

    @Override
    protected void show(int t, Frame f) {
        countIn(t, f);
        float y = -sunk(t);
        f.bone(thrower).at(0, y, 9).rotY(Math.PI);
        hide(f, blade);
        float swing = 0.4f;
        if (t == stage.warn() - 30) f.notice("High: duck. Low: jump. It comes back!", 0xFFD040);
        for (int i = 0; i < highOut.length; i++) {
            int u = t - thrown(i);
            Vector3f[] p = paths.get(i);
            if (u >= -WIND && u < 0) swing = -0.6f - 0.8f * smooth((u + WIND) / (float) WIND);
            else if (u >= 0 && u < 6) swing = -1.4f + u * 0.5f;
            if (u == -WIND) f.sound("block.note_block.cow_bell", HX, 2, HZ, 2.5f, 1.4f);
            if (u == 0) {
                Vector3f hand = new Vector3f(HX, 0, HZ);
                Vector3f aim = new Vector3f(stage.target.pos);
                for (int k = 0; k < 3; k++) aim = heading(Math.round(aim.distance(hand) / speed));
                p[0] = hand;
                p[1] = past(hand, aim);
                replan();
                f.sound("entity.wind_charge.throw", HX, 2, HZ, 2f, 1.3f);
            }
            if (u == flight && p[1] != null) {
                Vector3f aim = new Vector3f(stage.target.pos);
                for (int k = 0; k < 3; k++) aim = heading(LOOP + Math.round(aim.distance(p[1]) / speed));
                p[2] = new Vector3f(p[1]);
                p[3] = past(p[1], aim);
                replan();
                f.sound("block.note_block.chime", p[1].x, 2, p[1].z, 3f, high(i, 1) ? 1.8f : 0.7f);
            }
            if (u < -WIND || u > flight * 2 + LOOP + HOME) continue;
            int pass = pass(i, t);
            float x, z, h;
            if (u < 0) {
                x = HX;
                z = HZ;
                h = 2.6f + swing * -0.2f;
            } else if (pass >= 0 && p[pass * 2] != null) {
                Vector3f at = at(i, pass, t);
                x = at.x;
                z = at.z;
                int gone = u - pass * (flight + LOOP);
                h = lerp(2.2f, high(i, pass) ? 2.0f : 0.3f, smooth(gone / 6f));
                if (t % 4 == 0 && gone < flight * 0.7f) {
                    Vector3f end = p[pass * 2 + 1];
                    Kit.line(f, high(i, pass) ? 0x40E0FF : 0xFF9020, x, z, end.x, end.z, 0.15f, 12);
                }
            } else if (u < flight + LOOP && p[2] != null) {
                // The turn: a wide swoop out to one side
                float k = (u - flight) / (float) LOOP;
                Vector3f side = new Vector3f(p[1]).sub(p[0]).normalize();
                float out = sin(k * Math.PI) * 2.6f;
                x = p[1].x + side.z * out + side.x * out * 0.6f;
                z = p[1].z - side.x * out + side.z * out * 0.6f;
                h = lerp(high(i, 0) ? 2.0f : 0.3f, high(i, 1) ? 2.0f : 0.3f, smooth(k)) + out * 0.3f;
            } else if (p[3] != null) {
                float k = smooth((u - flight * 2 - LOOP) / (float) HOME);
                x = lerp(p[3].x, HX, k);
                z = lerp(p[3].z, HZ, k);
                h = lerp(high(i, 1) ? 2.0f : 0.3f, 2.4f, k) + sin(k * Math.PI) * 3;
            } else {
                continue;
            }
            reveal(f, blade).at(x, h, z).rotY(t * 0.9);
            if (u > 0 && u % 4 == 0) f.sound("entity.player.attack.sweep", x, h, z, 0.5f, 1.8f);
            if (u > 0 && t % 2 == 0) f.particle("CRIT", x, h, z, 2, 0.2f);
        }
        f.bone(arm).at(-0.6f, y + 1.8f, 9).rotX(-swing);
        cheer(t, f);
    }

    @Override
    public int immunityTicks() {
        return 12;
    }
}
