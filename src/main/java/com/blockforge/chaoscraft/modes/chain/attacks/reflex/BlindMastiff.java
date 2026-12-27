package com.blockforge.chaoscraft.modes.chain.attacks.reflex;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

/**
 * A blind iron mastiff hunts by ear. While its ears are up it hears every step, so stand stock still. When it
 * snarls it has your scent and charges along a line: get off it.
 */
public class BlindMastiff extends Reflex {
    private static final float RING = 8;
    private static final int TELL = 16, RUN = 9;

    private int listen;
    private int[] starts;
    private float[] angle;
    private float[][] path;
    private Bone body, head, jaw, ears, tail, peg;
    private final Bone[] legs = new Bone[4];
    private Bone[] chain;
    private float x, z, facing, scale;

    @Override
    protected void build() {
        int lunges = Math.round(stage.option("lunges"));
        listen = beat(stage.option("listen-ticks"), 14);
        starts = new int[lunges];
        angle = new float[lunges];
        path = new float[lunges][];
        double a = stage.random.nextDouble() * Math.PI * 2;
        for (int i = 0; i < lunges; i++) {
            starts[i] = stage.warn() + i * (listen + 2 + TELL + RUN + 16);
            angle[i] = (float) a;
            a += (stage.random.nextBoolean() ? 1 : -1) * (1.6 + stage.random.nextDouble() * 1.4);
        }
        scale = clampSize(0.8f, 1.2f);
        x = sin(angle[0]) * RING;
        z = cos(angle[0]) * RING;
        facing = angle[0] + (float) Math.PI;

        body = bone();
        Gear.box(body, "polished_blackstone", 0, 1.25f, -0.1f, 1.2f, 1.0f, 1.9f);
        Gear.box(body, "black_wool", 0, 1.35f, 0.55f, 1.4f, 1.2f, 0.8f);
        for (int i = 0; i < 4; i++) Gear.box(body, "iron_block", 0, 1.8f, -0.85f + i * 0.4f, 0.22f, 0.26f, 0.22f);
        // Spiked collar
        Gear.box(body, "iron_block", 0, 1.55f, 1.0f, 1.15f, 1.1f, 0.22f);
        for (int i = 0; i < 6; i++) {
            double k = Math.PI * 2 * i / 6;
            Gear.box(body, "netherite_block", cos(k) * 0.68f, 1.55f + sin(k) * 0.66f, 1.0f, 0.18f, 0.18f, 0.18f)
                    .rotZ(k);
        }
        head = bone();
        Gear.box(head, "polished_blackstone", 0, 0, 0.25f, 0.85f, 0.8f, 0.8f);
        Gear.box(head, "blackstone", 0, 0.02f, 0.85f, 0.55f, 0.4f, 0.55f);
        Gear.box(head, "black_concrete", 0, 0.2f, 1.14f, 0.24f, 0.18f, 0.1f);
        // Blind: its eyes are stitched shut
        for (int s = -1; s <= 1; s += 2) {
            Gear.box(head, "white_concrete", s * 0.22f, 0.18f, 0.67f, 0.24f, 0.05f, 0.04f);
            Gear.box(head, "bone_block", s * 0.2f, -0.2f, 1.08f, 0.07f, 0.16f, 0.07f);
        }
        jaw = bone();
        Gear.box(jaw, "blackstone", 0, 0, 0.45f, 0.5f, 0.18f, 0.9f);
        Gear.box(jaw, "red_concrete", 0, 0.1f, 0.45f, 0.36f, 0.04f, 0.7f);
        ears = bone();
        for (int s = -1; s <= 1; s += 2) {
            Gear.box(ears, "black_wool", s * 0.35f, 0.3f, 0, 0.22f, 0.65f, 0.22f).rotZ(-s * 0.2f);
        }
        tail = bone();
        Gear.box(tail, "polished_blackstone", 0, 0.3f, -0.4f, 0.22f, 0.22f, 0.95f).rotX(0.7);
        for (int i = 0; i < 4; i++) {
            legs[i] = bone();
            Gear.box(legs[i], "polished_blackstone", 0, -0.42f, 0, 0.36f, 0.85f, 0.4f);
            Gear.box(legs[i], "iron_block", 0, -0.82f, 0.08f, 0.42f, 0.16f, 0.55f);
        }
        peg = bone();
        Gear.stake(peg, 0, 0, 1.8f);
        chain = rope(12, 0.4f);
        rail(fence(0));
    }

    @Override
    public Fence fence(int t) {
        return Fence.circle(0, 0, 6);
    }

    @Override
    public int duration() {
        return starts[starts.length - 1] + listen + 2 + TELL + RUN + 14;
    }

    private int lock(int i) {
        return starts[i] + listen + 2;
    }

    private boolean listening(int t) {
        for (int start : starts) {
            if (t >= start && t < start + listen) return true;
        }
        return false;
    }

    private float run(int i, int t) {
        return clamp01((t - lock(i) - TELL) / (float) RUN);
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        if (listening(t)) hits.add(new Hit.Motion(0, 0, 14));
        for (int i = 0; i < starts.length; i++) {
            float[] p = path[i];
            if (p == null || t < lock(i) + TELL || t > lock(i) + TELL + RUN) continue;
            float u = run(i, t);
            hits.add(new Hit.Circle(lerp(p[0], p[2], u), lerp(p[1], p[3], u), 1.1f * scale, 0, 2.2f));
        }
        return hits;
    }

    @Override
    protected void show(int t, Frame f) {
        blank(f);
        int i = 0;
        while (i < starts.length - 1 && t >= starts[i + 1]) i++;
        if (t == lock(i)) {
            float[] to = ahead(TELL + RUN / 2);
            float dx = to[0] - x, dz = to[1] - z;
            float far = Math.max(1, (float) Math.hypot(dx, dz));
            path[i] = new float[]{x, z, to[0] + dx / far * 5, to[1] + dz / far * 5};
            replan();
            f.sound("entity.wolf.growl", x, 1.5f, z, 3f, 0.5f);
            f.sound("entity.ravager.roar", x, 1.5f, z, 1.5f, 1.4f);
        }
        boolean hears = listening(t);
        boolean snarl = path[i] != null && t >= lock(i) && t < lock(i) + TELL;
        boolean charging = path[i] != null && t >= lock(i) + TELL && t <= lock(i) + TELL + RUN;
        float[] p = path[i];
        if (snarl) {
            facing = (float) Math.atan2(p[2] - p[0], p[3] - p[1]);
            mark(f, t, new Hit.Lane(p[0], p[1], p[2], p[3], 2.2f * scale, 0, 2.2f), 0xFF3020);
            if (t % 3 == 0) f.particle("DUST_PLUME", x, 0.2f, z, 6, 0.6f);
        } else if (charging) {
            float u = run(i, t);
            x = lerp(p[0], p[2], u);
            z = lerp(p[1], p[3], u);
            f.particle("CLOUD", x, 0.3f, z, 5, 0.4f);
            if (t % 2 == 0) f.sound("entity.ravager.step", x, 0.5f, z, 2.5f, 1.2f);
        } else {
            // Prowl round to where the next charge starts from
            int next = path[i] != null && t > lock(i) + TELL + RUN ? Math.min(i + 1, starts.length - 1) : i;
            float wx = sin(angle[next]) * RING, wz = cos(angle[next]) * RING;
            float dx = wx - x, dz = wz - z;
            float far = (float) Math.hypot(dx, dz);
            if (far > 0.05f && !hears) {
                float step = Math.min(1.1f, far) / far;
                x += dx * step;
                z += dz * step;
                facing = (float) Math.atan2(dx, dz);
            } else {
                facing = (float) Math.atan2(stage.target.pos.x - x, stage.target.pos.z - z);
            }
        }
        if (hears) {
            mark(f, t, new Hit.Motion(0, 0, 6), 0xFFCC30);
            if (t % 5 == 0) f.dust(0xFFCC30, x, 3.0f * scale, z, 8, 0.4f, 1.2f);
        }
        for (int k = 0; k < starts.length; k++) {
            if (t == starts[k]) {
                f.sound("entity.wolf.whine", x, 1.5f, z, 3f, 0.5f);
                f.notice("Its ears are up: STAND STILL", 0xFFCC30);
            }
        }
        pose(t, f, hears, snarl, charging);
    }

    private void pose(int t, Frame f, boolean hears, boolean snarl, boolean charging) {
        float s = scale * smooth(t / 16f);
        float crouch = snarl ? 0.3f : 0;
        float bound = charging ? 0.35f * Math.abs(sin(t * 0.9)) : 0;
        float y = (bound - crouch) * s;
        put(f, body, x, y, z).rotY(facing).scale(s);
        float fx = sin(facing), fz = cos(facing);
        float hy = y + (hears ? 2.1f : 1.75f) * s;
        float hx = x + fx * 1.15f * s, hz = z + fz * 1.15f * s;
        double cock = hears ? 0.28 * sin(t * 0.18) : 0;
        put(f, head, hx, hy, hz).rotY(facing).rotZ(cock).scale(s);
        double gape = snarl || charging ? 0.55 + 0.12 * sin(t * 1.7) : 0.08;
        put(f, jaw, hx + fx * 0.25f * s, hy - 0.3f * s, hz + fz * 0.25f * s).rotY(facing).rotX(gape).scale(s);
        float perk = hears ? 1 : 0.35f;
        put(f, ears, hx, hy + 0.2f * s, hz).rotY(facing).rotX(hears ? 0 : -1.1).scale(s, s * perk * 1.3f, s);
        put(f, tail, x - fx * 1.0f * s, y + 1.4f * s, z - fz * 1.0f * s).rotY(facing)
                .rotZ(charging ? 0 : 0.2 * sin(t * 0.2)).scale(s);
        for (int k = 0; k < 4; k++) {
            float side = k % 2 == 0 ? -0.45f : 0.45f;
            float front = k < 2 ? 0.65f : -0.8f;
            float lx = x + (fz * side + fx * front) * s, lz = z + (-fx * side + fz * front) * s;
            double swing = charging ? 0.7 * sin(t * 0.9 + (k < 2 ? 0 : Math.PI)) : 0;
            put(f, legs[k], lx, y + 0.9f * s, lz).rotY(facing).rotX(swing).scale(s, s * (1 - crouch * 0.5f), s);
        }
        put(f, peg, 0, 0, 9.5f);
        stretch(f, chain, 0, 0.6f, 9.5f, x + fx * s, y + 1.3f * s, z + fz * s);
    }

    @Override
    public int immunityTicks() {
        return 20;
    }

    @Override
    public Coach coach(int t, Actor me) {
        for (int k = 0; k <= 2; k++) {
            if (listening(t + k)) return new Coach(null, null, false, false, false, "Stand still");
        }
        for (int i = 0; i < starts.length; i++) {
            float[] p = path[i];
            if (p == null || t > lock(i) + TELL + RUN) continue;
            float clear = 1.1f * scale + 0.65f;
            if (fromLine(me.pos.x, me.pos.z, p[0], p[1], p[2], p[3]) >= clear - 0.1f) continue;
            float[] spot = nearest(me, (x, z) -> fromLine(x, z, p[0], p[1], p[2], p[3]) >= clear
                    && Math.hypot(x, z) < 5.8f, 5);
            if (spot != null) return Coach.run(spot[0], spot[1], "Off its line");
        }
        return Coach.NONE;
    }
}
