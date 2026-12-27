package com.blockforge.chaoscraft.modes.corruption.attacks.reflex;

import com.blockforge.chaoscraft.api.rig.*;

/**
 * A rotten heart beats between two rings of teeth. Only the floor between them is safe, and the pair
 * swells and shrinks: ride it in and out.
 */
public class VoltageBand extends Quick {
    private static final float HUB = 5;

    private float band;
    /** The inner ring's radius, tick by tick. */
    private float[] inner;
    private Bone heart;
    private Bone[] in, out;

    @Override
    protected void build() {
        int shifts = Math.round(stage.option("shifts"));
        band = stage.option("band-width") * stage.size();
        float surge = Math.min(0.2f, stage.option("surge-speed") * stage.speed());
        inner = new float[2000];
        float r = 3.9f;
        int t = 0;
        while (t < stage.warn() + 14) inner[t++] = r;
        for (int i = 0; i < shifts; i++) {
            float want = 1;
            if (i > 0) {
                do want = 0.8f + stage.random.nextFloat() * 5.4f;
                while (Math.abs(want - r) < 2);
            }
            float speed = i % 3 == 2 ? Math.min(0.2f, surge * 1.5f) : surge;
            while (Math.abs(want - r) > 1e-3f) {
                r += Math.max(-speed, Math.min(speed, want - r));
                inner[t++] = r;
            }
            for (int k = Math.max(8, ticks(14)); k > 0; k--) inner[t++] = r;
        }
        inner = java.util.Arrays.copyOf(inner, t + 14);
        java.util.Arrays.fill(inner, t, inner.length, r);
        for (int k = stage.warn(); k < t; k++) {
            plan(k, 1, new Hit.Circle(0, HUB, inner[k], 0, FULL), Hit.outside(0, HUB, inner[k] + band, 0, FULL));
        }

        heart = bone();
        for (Part part : Shapes.orb("nether_wart_block", 0.55f)) heart.add(part.ghost());
        heart.add(box("crimson_hyphae", 0.3f, 0.45f, 0, 0.3f, 0.7f, 0.3f).rotZ(-0.5));
        heart.add(box("crimson_hyphae", -0.3f, 0.4f, 0.1f, 0.25f, 0.6f, 0.25f).rotZ(0.6));
        heart.add(box("shroomlight", 0, 0, -0.55f, 0.4f, 0.4f, 0.2f).rotZ(0.78));
        in = makeMany(20, box("purpur_block", 0, 0.2f, 0, 0.55f, 0.4f, 0.35f),
                box("magenta_concrete", 0, 0.65f, 0, 0.24f, 0.55f, 0.24f).rotY(0.78),
                box("end_rod", 0, 1.1f, 0, 0.6f, 0.6f, 0.6f));
        out = makeMany(28, box("warped_wart_block", 0, 0.2f, 0, 0.55f, 0.4f, 0.35f),
                box("cyan_concrete", 0, 0.75f, 0, 0.24f, 0.75f, 0.24f).rotY(0.78),
                box("end_rod", 0, 1.35f, 0, 0.6f, 0.6f, 0.6f));
        yard(Fence.circle(0, HUB, 9.8f));
    }

    @Override
    public int duration() {
        return inner.length;
    }

    private float ring(int t) {
        return inner[Math.max(0, Math.min(inner.length - 1, t))];
    }

    @Override
    protected void paint(int t, Frame f) {
        float y = -2 * (1 - smooth(t / 14f));
        float beat = 1 + Math.max(0, sin(t * 0.35f)) * 0.3f;
        pose(f, heart).at(0, 0.9f + y, HUB).scale(beat);
        float r = ring(t);
        // The teeth stand just outside the floor that is safe
        circle(f, in, 0, HUB, Math.max(0.5f, r - 0.2f), y);
        circle(f, out, 0, HUB, r + band + 0.2f, y);
        if (t % 18 == 0) f.sound("entity.warden.heartbeat", 0, 1, HUB, 2.5f, 1f);
        float ahead = ring(t + 8) - r;
        if (Math.abs(ring(t + 1) - r) < 1e-3f && Math.abs(ring(t + 2) - r) > 1e-3f) {
            f.sound("block.respawn_anchor.charge", 0, 1, HUB, 2.5f, ahead > 0 ? 1.6f : 0.7f);
        }
        if (t % 3 == 0) {
            for (int k = 0; k < 10; k++) {
                float a = TAU * k / 10 + t * 0.05f;
                float[] p = off(0, HUB, a, r);
                float[] q = off(0, HUB, -a, r + band);
                f.particle("ELECTRIC_SPARK", p[0], 0.4f, p[1], 1, 0.1f);
                f.particle("ELECTRIC_SPARK", q[0], 0.4f, q[1], 1, 0.1f);
            }
        }
    }

    @Override
    public Coach coach(int t, Actor me) {
        float far = dist(me.pos.x, me.pos.z, 0, HUB);
        float way = far < 0.1f ? (float) Math.PI : towards(0, HUB, me.pos.x, me.pos.z);
        float[] to = off(0, HUB, way, ring(t + 1) + band / 2);
        return Coach.run(to[0], to[1], "Stay between the rings!");
    }

    @Override
    public int immunityTicks() {
        return 16;
    }
}
