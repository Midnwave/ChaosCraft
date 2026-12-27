package com.blockforge.chaoscraft.modes.bluemoon.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

/**
 * A ringed planet sheds its rings, and each sweeps the floor tilted: low on one side, high on the other,
 * chest height between. Get round to a side you can deal with, then jump it or duck it.
 */
final class SaturnWaves extends ZoneScript {
    private static final float YARD = 8.5f, FAR = 13;
    private static final int PIECES = 36;
    private static final int LOW = 0, MID = 1, HIGH = 2;

    private Bone planet, halo;
    private final Bone[][] rings = new Bone[3][PIECES];
    private int waves, every;
    private float speed;
    private float[] lowSide;
    private float planetZ;

    @Override
    protected void build() {
        waves = Math.round(stage.option("rings"));
        every = Math.max(40, Math.round(stage.option("ring-ticks") / stage.speed()));
        speed = 0.36f * Math.min(1.4f, Math.max(0.8f, stage.speed()));
        planetZ = FAR;
        lowSide = new float[waves];
        for (int i = 0; i < waves; i++) {
            // Which way round from straight ahead the low side of the ring lies
            lowSide[i] = (stage.random.nextBoolean() ? 1 : -1) * (0.3f + stage.random.nextFloat() * 0.3f);
        }
        planet = bone();
        Lunar.orb(planet, "orange_terracotta", 2.4f, 0, 0, 0);
        Lunar.orb(planet, "yellow_terracotta", 2.0f, 0, 1f, 0);
        Lunar.orb(planet, "brown_terracotta", 2.0f, 0, -1f, 0);
        halo = bone();
        Lunar.ghosts(halo, Shapes.ring("end_stone_bricks", 3.8f, 28, 0.5f, 0.12f, 0));
        Lunar.ghosts(halo, Shapes.ring("calcite", 4.4f, 30, 0.35f, 0.12f, 0));
        String[] blocks = {"light_blue_stained_glass", "purple_stained_glass", "cyan_stained_glass"};
        for (int w = 0; w < 3; w++) {
            for (int i = 0; i < PIECES; i++) {
                rings[w][i] = Lunar.link(bone(), blocks[w], 0.36f);
                rings[w][i].add(Lunar.box("calcite", 0, 0, 0.5f, 0.14f, 0.5f, 0.3f));
            }
        }
        rail(fence(0));
    }

    @Override
    public Fence fence(int t) {
        return Fence.circle(0, 0, YARD);
    }

    private int leaves(int i) {
        return stage.warn() + i * every;
    }

    private float radius(int i, int t) {
        return 3 + (t - leaves(i)) * speed;
    }

    private boolean alive(int i, int t) {
        float r = radius(i, t);
        return t >= leaves(i) && r < FAR + YARD + 1;
    }

    @Override
    public int duration() {
        return leaves(waves - 1) + Math.round((FAR + YARD - 2) / speed) + 20;
    }

    /** Headings from the planet to the floor: {@code PI} points back at the arena. */
    private float middle(int i, int band) {
        return switch (band) {
            case LOW -> Lunar.PI + lowSide[i];
            case HIGH -> Lunar.PI - lowSide[i];
            default -> Lunar.PI;
        };
    }

    private Hit sector(int i, int t, int band) {
        float r = radius(i, t);
        float half = Math.abs(lowSide[i]);
        float from, to;
        float side = Math.signum(lowSide[i]);
        // Low runs from the middle outward on one side, high on the other, with chest height between
        float a = Lunar.PI + side * half * 0.45f, b = Lunar.PI + side * 1.6f;
        float c = Lunar.PI - side * half * 0.45f, d = Lunar.PI - side * 1.6f;
        if (band == LOW) {
            from = Math.min(a, b);
            to = Math.max(a, b);
        } else if (band == HIGH) {
            from = Math.min(c, d);
            to = Math.max(c, d);
        } else {
            from = Math.min(a, c);
            to = Math.max(a, c);
        }
        float yMin = band == HIGH ? 1.55f : 0, yMax = band == LOW ? 0.6f : band == HIGH ? 3 : 2.4f;
        return new Hit.Sector(0, planetZ, r - 0.45f, r + 0.45f, from, to, yMin, yMax);
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        for (int i = 0; i < waves; i++) {
            if (!alive(i, t)) continue;
            for (int band = 0; band < 3; band++) hits.add(sector(i, t, band));
        }
        return hits;
    }

    @Override
    protected void show(int t, Frame f) {
        float rise = smooth(t / Math.max(10f, stage.warn()));
        f.bone(planet).at(0, 5.5f * rise - 2.6f * (1 - rise), planetZ).rotY(t * 0.03);
        f.bone(halo).at(0, 5.5f * rise, planetZ).rotZ(0.35 * sin(t * 0.05)).rotY(-t * 0.05).scale(Math.max(0.01f, rise));
        for (Bone[] ring : rings) {
            for (Bone piece : ring) f.bone(piece).hide();
        }
        for (int i = 0; i < waves; i++) {
            if (t == leaves(i) - 8) f.sound("block.beacon.power_select", 0, 4, planetZ, 3f, 0.6f);
            if (t == leaves(i)) f.sound("entity.breeze.wind_burst", 0, 2, planetZ, 4f, 0.5f);
            if (!alive(i, t)) continue;
            float r = radius(i, t);
            float side = Math.signum(lowSide[i]), inner = Math.abs(lowSide[i]) * 0.45f;
            for (int k = 0; k < PIECES; k++) {
                float a = Lunar.PI - 1.6f + 3.2f * k / PIECES, b = Lunar.PI - 1.6f + 3.2f * (k + 1) / PIECES;
                float x1 = sin(a) * r, z1 = planetZ + cos(a) * r, x2 = sin(b) * r, z2 = planetZ + cos(b) * r;
                if (Math.hypot(x1, z1) > YARD + 1.5) continue;
                Lunar.stretch(f.bone(rings[i % 3][k]), x1, height(a, side, inner), z1, x2, height(b, side, inner), z2);
            }
            if (t % 5 == 0) {
                float a = Lunar.PI + (stage.random.nextFloat() - 0.5f) * 3.2f;
                f.particle("END_ROD", sin(a) * r, height(a, side, inner), planetZ + cos(a) * r, 3, 0.2f);
            }
        }
        if (t == 2) f.notice("Low side: jump. High side: sneak. Never chest height.", Lunar.FROST);
    }

    /** The tilt of a ring at a heading: ankle high on the low side, head high on the other. */
    private float height(float a, float side, float inner) {
        float off = wrap(a - Lunar.PI) * side;
        if (off > inner) return 0.3f;
        if (off < -inner) return 1.9f;
        return lerp(1.9f, 0.3f, (off + inner) / (inner * 2));
    }

    @Override
    public Coach coach(int t, Actor me) {
        if (t >= duration()) return Coach.NONE;
        // Get round onto whichever side of the next ring is nearer
        int next = -1;
        for (int i = 0; i < waves; i++) {
            if (radius(i, t) - 0.8f < Math.hypot(me.pos.x, me.pos.z - planetZ)) {
                next = i;
                break;
            }
        }
        if (next < 0) return Coach.NONE;
        float best = Float.MAX_VALUE;
        float wx = me.pos.x, wz = me.pos.z;
        float distance = Math.max(8, Math.min(FAR + 3, (float) Math.hypot(me.pos.x, me.pos.z - planetZ)));
        for (int band : new int[]{LOW, HIGH}) {
            float side = Math.signum(lowSide[next]) * (band == LOW ? 1 : -1);
            float a = Lunar.PI + side * (Math.abs(lowSide[next]) * 0.45f + 0.18f);
            float x = sin(a) * distance, z = planetZ + cos(a) * distance;
            float off = wrap(Lunar.heading(me.pos.x, me.pos.z - planetZ) - Lunar.PI) * side;
            if (off > Math.abs(lowSide[next]) * 0.45f + 0.08f) {
                x = me.pos.x;
                z = me.pos.z;
            }
            float d = me.distanceXZ(x, z);
            if (d < best) {
                best = d;
                wx = x;
                wz = z;
            }
        }
        boolean jump = false, duck = false;
        for (int band = 0; band < 3; band++) {
            Actor probe = new Actor(me.id);
            for (int k = 0; k <= 2; k++) {
                probe.pos.set(me.pos.x + me.velocity.x * k, 0, me.pos.z + me.velocity.z * k);
                for (int i = 0; i < waves; i++) {
                    if (!alive(i, t + k) || t + k < stage.warn()) continue;
                    if (!HitMath.touches(sector(i, t + k, band), null, probe, List.of())) continue;
                    if (band == LOW && k == 1 && me.air <= 0.001f) jump = true;
                    if (band == HIGH) duck = true;
                }
            }
        }
        return new Coach(wx, wz, jump, duck, true, jump ? "Jump!" : duck ? "Duck!" : "Round to the low or high side");
    }

    @Override
    protected int warningColour() {
        return Lunar.VIOLET;
    }
}
