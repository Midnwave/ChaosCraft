package com.blockforge.chaoscraft.modes.freezingice.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

import static com.blockforge.chaoscraft.modes.freezingice.attacks.dodge.FrostKit.*;

/**
 * A frozen fairground carousel still turns. Its reindeer ride high (duck under) or low (walk round
 * them), and a bar of icicles skims the floor (jump it). Now and then the whole thing reverses.
 */
public class FrozenCarousel extends ZoneScript {
    private static final float CZ = 5, YARD = 8.4f;
    private static final float[] RINGS = {3.6f, 7.0f};
    /** The stretches where the bar skims the floor; in between it arches up over the riders. */
    private static final float[][] BAR = {{1.2f, 2.5f}, {4.75f, 5.85f}, {8.15f, YARD}};
    private static final int PER = 4;

    private float[] offsets;
    private boolean[] up;
    private float[] turned;
    private float barSpin, barStart;
    private Bone top, sweeper, rim;
    private final Bone[] deer = new Bone[RINGS.length * PER];

    @Override
    protected void build() {
        offsets = new float[]{(float) (stage.random.nextDouble() * Math.PI), (float) (stage.random.nextDouble() * Math.PI)};
        up = new boolean[deer.length];
        for (int i = 0; i < up.length; i++) up[i] = i % 2 == 0;
        // The floor bar keeps going round on its own, whatever the reindeer do
        barSpin = (stage.random.nextBoolean() ? 1 : -1) * 0.032f * clamp(stage.speed(), 0.7f, 1.3f);
        barStart = (float) (stage.random.nextDouble() * Math.PI * 2);

        // Spin, built tick by tick so the carousel can ease to a stop and go the other way
        int length = stage.warn() + Math.round(stage.option("active-ticks")) + 20;
        turned = new float[length];
        float rate = 0.021f * clamp(stage.speed(), 0.7f, 1.4f);
        int reverse = Math.max(80, Math.round(stage.option("reverse-ticks")));
        float way = stage.random.nextBoolean() ? 1 : -1;
        for (int t = 1; t < length; t++) {
            int since = t - stage.warn();
            float ease = since < 0 ? 0 : Math.min(1, since / 24f);
            if (since > 0) {
                int phase = since % reverse;
                if (phase == 0) way = -way;
                ease *= Math.min(1, Math.min(phase, reverse - phase) / 16f);
            }
            turned[t] = turned[t - 1] + way * rate * ease;
        }

        for (int i = 0; i < deer.length; i++) {
            Bone d = deer[i] = bone();
            // Facing +z; the legs reach the floor when it rides low
            box(d, "brown_terracotta", 0, 1.1f, 0, 0.6f, 0.6f, 1.4f);
            box(d, "brown_terracotta", 0, 1.6f, 0.7f, 0.35f, 0.8f, 0.35f).rotX(0.45);
            box(d, "brown_terracotta", 0, 2.0f, 1.0f, 0.42f, 0.42f, 0.6f);
            box(d, "red_concrete", 0, 1.95f, 1.34f, 0.16f, 0.16f, 0.1f).glow(0xFF3030);
            for (int side = -1; side <= 1; side += 2) {
                beam(d, "stripped_oak_log", side * 0.15f, 2.2f, 0.9f, side * 0.55f, 2.75f, 0.65f, 0.08f);
                beam(d, "stripped_oak_log", side * 0.35f, 2.45f, 0.78f, side * 0.35f, 2.8f, 0.95f, 0.06f);
                for (int end = -1; end <= 1; end += 2) {
                    box(d, "dark_oak_planks", side * 0.22f, 0.42f, end * 0.55f, 0.17f, 0.85f, 0.17f).rotX(end * 0.15);
                }
            }
            box(d, "snow_block", 0, 1.43f, -0.15f, 0.64f, 0.1f, 0.9f);
            box(d, "red_wool", 0, 1.5f, -0.15f, 0.7f, 0.08f, 0.5f);
            box(d, "gold_block", 0, 3.2f, 0, 0.14f, 3.4f, 0.14f);
        }
        top = bone();
        box(top, "packed_ice", 0, 3, 0, 1.0f, 6, 1.0f);
        box(top, "blue_ice", 0, 3, 0, 1.0f, 6, 1.0f).rotY(Math.PI / 4);
        for (int i = 0; i < 16; i++) {
            double a = Math.PI * 2 * i / 16;
            beam(top, i % 2 == 0 ? "red_wool" : "white_wool", sin(a) * 0.3f, 6.6f, cos(a) * 0.3f,
                    sin(a) * 7.9f, 5.0f, cos(a) * 7.9f, 0.55f);
            icicle(top, sin(a) * 7.9f, 4.85f, cos(a) * 7.9f, 0.6f, 0.2f);
        }
        orb(top, "gold_block", 0, 6.9f, 0, 0.4f);
        sweeper = bone();
        for (int i = 0; i < BAR.length; i++) {
            float from = BAR[i][0], to = BAR[i][1];
            box(sweeper, "iron_block", 0, 0.42f, (from + to) / 2, 0.14f, 0.14f, to - from);
            for (float r = from + 0.1f; r <= to; r += 0.55f) spike(sweeper, 0, 0, r, 0.45f, 0.22f);
            if (i + 1 < BAR.length) {
                float next = BAR[i + 1][0], middle = (to + next) / 2;
                beam(sweeper, "iron_block", 0, 0.42f, to, 0, 4.4f, middle, 0.08f);
                beam(sweeper, "iron_block", 0, 4.4f, middle, 0, 0.42f, next, 0.08f);
            }
        }
        rim = bone();
        FrostKit.rim(rim, YARD + 0.4f);
        for (var part : rim.parts) part.center.z += CZ;
    }

    @Override
    public int duration() {
        return turned.length - 8;
    }

    @Override
    public Fence fence(int t) {
        return Fence.circle(0, CZ, YARD);
    }

    private float bar(int t) {
        return barStart + Math.max(0, t - stage.warn()) * barSpin;
    }

    private float turn(int t) {
        return turned[Math.max(0, Math.min(turned.length - 1, t))];
    }

    private float angle(int i, int t) {
        int ring = i / PER;
        return offsets[ring] + (i % PER) * (float) (Math.PI * 2 / PER) + turn(t) * (ring == 0 ? 1.3f : -0.75f);
    }

    /** 0 riding low, 1 riding high; each one changes over every few seconds. */
    private float height(int i, int t) {
        int since = Math.max(0, t - stage.warn());
        int cycle = (since + i * 37) / 90;
        float u = smooth(((since + i * 37) % 90 - 72) / 18f);
        boolean high = up[i] ^ (cycle % 2 == 1);
        return high ? 1 - u : u;
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        if (t >= duration() - 12) return hits;
        for (int i = 0; i < deer.length; i++) {
            float a = angle(i, t), h = height(i, t), r = RINGS[i / PER];
            float x = sin(a) * r, z = CZ + cos(a) * r;
            float tx = cos(a), tz = -sin(a);
            float lift = h * 1.2f;
            hits.add(new Hit.Lane(x - tx * 0.7f, z - tz * 0.7f, x + tx * 0.7f, z + tz * 0.7f, 0.65f,
                    lift > 0.7f ? 1.55f : 0, lift + 2.2f));
        }
        float a = bar(t);
        for (float[] low : BAR) {
            hits.add(new Hit.Lane(sin(a) * low[0], CZ + cos(a) * low[0], sin(a) * low[1], CZ + cos(a) * low[1],
                    0.3f, 0, 0.55f));
        }
        hits.add(new Hit.Circle(0, CZ, 0.8f, 0, 6));
        return hits;
    }

    @Override
    protected void show(int t, Frame f) {
        float rise = smooth(t / 24f);
        f.bone(rim).at(0, -1.2f * (1 - rise), 0);
        f.bone(top).at(0, -8 * (1 - rise), CZ).rotY(turn(t) * 0.4f);
        f.bone(sweeper).at(0, -1.0f * (1 - rise), CZ).rotY(bar(t));
        for (int i = 0; i < deer.length; i++) {
            float a = angle(i, t), r = RINGS[i / PER];
            float x = sin(a) * r, z = CZ + cos(a) * r;
            float lift = height(i, t) * 1.2f;
            float way = turn(t + 2) - turn(t) >= 0 ? 1 : -1;
            if (i / PER == 1) way = -way;
            f.bone(deer[i]).at(x, lift - 6 * (1 - rise), z).rotY(a + way * Math.PI / 2)
                    .rotX(0.08 * sin(t * 0.2 + i));
            if (t % 9 == i) frost(f, x, 0.3f + lift, z, 3, 0.5f);
        }
        if (t == 4) f.notice("Duck the high riders, skirt the low ones, jump the floor bar", 0x9FE8FF);
        // A thin, broken music box
        int[] tune = {0, 4, 7, 4, 9, 7, 4, 2};
        if (t > 10 && t % 8 == 0) {
            float pitch = (float) Math.pow(2, (tune[(t / 8) % tune.length] - 5) / 12.0);
            f.sound("block.note_block.chime", 0, 4, CZ, 2.5f, pitch);
        }
        if (t >= stage.warn() && Math.abs(turn(t + 1) - turn(t)) < 0.002f && t % 6 == 0) {
            f.sound("block.chain.place", 0, 3, CZ, 3f, 0.5f);
        }
        if (t % 30 == 0 && t >= stage.warn()) chill(f, 1, 0, CZ, YARD);
    }
}
