package com.blockforge.chaoscraft.modes.chain.attacks.reflex;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

/**
 * You are leashed to a runaway ball and chain. Stray past the end of the leash and it yanks you; crowd the
 * ball and it rolls over you. It swerves without warning, and every few seconds it stamps a ring to hop.
 */
public class ShortLeash extends Reflex {
    private static final float CRUSH = 0.9f;

    private float leash;
    private float[][] path;
    private int[] stamps;
    private Bone ball, edge, arrow;
    private Bone[] chain;
    private final Bone[][] waves = new Bone[2][20];

    @Override
    protected void build() {
        int active = Math.round(stage.option("active-ticks"));
        leash = stage.option("leash") * clampSize(0.9f, 1.2f);
        float pace = Math.min(0.17f, 0.125f * stage.speed());
        path = new float[stage.warn() + active + 12][];
        int gap = beat(58, 42);
        stamps = new int[Math.max(1, (active - 30) / gap)];
        for (int i = 0; i < stamps.length; i++) stamps[i] = stage.warn() + 40 + i * gap;
        double a = stage.random.nextDouble() * Math.PI * 2;
        float x = sin(a) * 1.8f, z = cos(a) * 1.8f;
        double way = a;
        int turn = 24;
        for (int t = 0; t < path.length; t++) {
            // It stands still to stamp, and while the ring runs out from it
            boolean stamping = false;
            for (int stamp : stamps) stamping |= t > stamp - 14 && t <= stamp + 12;
            if (t > stage.warn() + 10 && !stamping) {
                if (--turn <= 0) {
                    turn = 14 + stage.random.nextInt(18);
                    way += (stage.random.nextBoolean() ? 1 : -1) * (1.1 + stage.random.nextDouble() * 1.6);
                }
                float nx = x + sin(way) * pace, nz = z + cos(way) * pace;
                if (Math.hypot(nx, nz) > 5) {
                    way = Math.atan2(-x, -z) + (stage.random.nextDouble() - 0.5);
                    nx = x + sin(way) * pace;
                    nz = z + cos(way) * pace;
                }
                x = nx;
                z = nz;
            }
            path[t] = new float[]{x, z};
        }

        ball = bone();
        Gear.spikedBall(ball, 0.85f);
        edge = bone();
        for (int i = 0; i < 28; i++) {
            double k = Math.PI * 2 * i / 28;
            Gear.box(edge, i % 2 == 0 ? "iron_block" : "polished_blackstone", cos(k) * leash, 0.1f,
                    sin(k) * leash, 0.18f, 0.16f, (float) (Math.PI * 2 * leash / 28) * 1.05f).rotY(-k);
        }
        arrow = bone();
        Gear.box(arrow, "red_concrete", 0, 0, 0.2f, 0.22f, 0.1f, 0.9f).glow(0xFF3020);
        for (int s = -1; s <= 1; s += 2) {
            Gear.box(arrow, "red_concrete", s * 0.22f, 0, 0.5f, 0.18f, 0.1f, 0.55f).rotY(-s * 0.7f);
        }
        for (Bone[] wave : waves) {
            for (int i = 0; i < wave.length; i++) {
                wave[i] = bone();
                Gear.box(wave[i], "orange_concrete", 0, 0, 0, 0.3f, 0.34f, 1);
            }
        }
        chain = rope(10, 0.36f);
    }

    @Override
    public int duration() {
        return path.length;
    }

    private float ring(int i, int t) {
        return CRUSH + (t - stamps[i]) * 0.3f * Math.min(1.3f, stage.speed());
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        float x = path[t][0], z = path[t][1];
        if (t >= stage.warn() + 8 && t < path.length - 8) {
            hits.add(new Hit.Sector(x, z, leash, leash + 12, (float) -Math.PI, (float) Math.PI, 0, 3));
        }
        hits.add(new Hit.Circle(x, z, CRUSH, 0, 2.2f));
        for (int i = 0; i < stamps.length; i++) {
            float r = ring(i, t);
            if (t >= stamps[i] && r < leash + 2) {
                float[] from = path[stamps[i]];
                hits.add(new Hit.Ring(from[0], from[1], r, 0.4f, 0, 0.45f));
            }
        }
        return hits;
    }

    @Override
    protected void show(int t, Frame f) {
        blank(f);
        float x = path[t][0], z = path[t][1];
        float drop = 8 * (1 - smooth(t / (float) stage.warn()));
        float hop = 0;
        for (int stamp : stamps) {
            if (t >= stamp - 14 && t < stamp) hop = 1.6f * sin(Math.PI * (t - stamp + 14) / 14f);
            if (t == stamp - 14) f.sound("block.chain.break", x, 1, z, 3f, 0.6f);
        }
        put(f, ball, x, 0.95f + drop + hop, z).rotX(t * 0.15).rotY(t * 0.04);
        put(f, edge, x, 0, z);
        stretch(f, chain, x, 0.7f, z, stage.target.pos.x, 0.5f, stage.target.pos.z);
        int soon = Math.min(path.length - 1, t + 8);
        float dx = path[soon][0] - x, dz = path[soon][1] - z;
        if (Math.hypot(dx, dz) > 0.2) {
            double way = Math.atan2(dx, dz);
            put(f, arrow, x + sin(way) * 1.3f, 0.15f, z + cos(way) * 1.3f).rotY(way);
        }
        for (int i = 0; i < stamps.length; i++) {
            float r = ring(i, t);
            if (t < stamps[i] || r >= leash + 2) continue;
            float[] from = path[stamps[i]];
            Bone[] wave = waves[i % waves.length];
            float length = (float) (Math.PI * 2 * r / wave.length) * 1.05f;
            for (int k = 0; k < wave.length; k++) {
                double a = Math.PI * 2 * k / wave.length;
                put(f, wave[k], from[0] + cos(a) * r, 0.2f, from[1] + sin(a) * r).rotY(-a).scale(1, 1, length);
            }
            if (t == stamps[i]) {
                f.sound("item.mace.smash_ground", from[0], 0.3f, from[1], 3f, 0.8f);
                f.particle("EXPLOSION", from[0], 0.3f, from[1], 3, 0.6f);
            }
        }
        if (t % 6 == 0) f.sound("block.chain.step", x, 0.5f, z, 1.8f, 0.6f);
        if (t % 4 == 0 && t >= stage.warn()) {
            float far = stage.target.distanceXZ(x, z);
            if (far > leash - 0.8f || far < CRUSH + 0.6f) {
                f.dust(0xFF2020, stage.target.pos.x, 1, stage.target.pos.z, 6, 0.3f, 1.2f);
                f.sound("block.note_block.hat", stage.target.pos.x, 1, stage.target.pos.z, 1.5f, 1.6f);
            }
        }
        if (t == stage.warn() / 2) f.notice("Stay on the leash: inside the iron ring, off the ball", 0xFFB030);
    }

    @Override
    public int immunityTicks() {
        return 16;
    }

    @Override
    public Coach coach(int t, Actor me) {
        int soon = Math.min(path.length - 1, t + 1);
        float x = path[soon][0], z = path[soon][1];
        float dx = me.pos.x - x, dz = me.pos.z - z;
        float far = (float) Math.max(0.1, Math.hypot(dx, dz));
        float stand = (CRUSH + leash) / 2;
        Coach go = Coach.run(x + dx / far * stand, z + dz / far * stand, "Keep your distance from the ball");
        if (me.air > 0.001f) return go;
        for (int i = 0; i < stamps.length; i++) {
            float[] from = path[stamps[i]];
            float d = me.distanceXZ(from[0], from[1]);
            // Take off a tick or two before the ring arrives
            for (int k = 2; k <= 3; k++) {
                if (t + k >= stamps[i] && Math.abs(d - ring(i, t + k)) < 0.55f) return go.andJump();
            }
        }
        return go;
    }
}
