package com.blockforge.chaoscraft.modes.tutorial.attacks.display;

import com.blockforge.chaoscraft.api.rig.*;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

/**
 * A wind-up cymbal monkey. It throws its two great cymbals out either side of you and claps them
 * together, then stamps a ripple out across the floor. Leave the strip, then jump.
 */
class CymbalMonkey extends ToyZone {
    private static final float PEN = 9f;
    private static final float APART = 6f;
    private static final int CLAP = 8;

    private Bone monkey, fez, mat;
    private final Bone[] arms = new Bone[2];
    private final Bone[] cymbals = new Bone[2];
    private int claps, warn, cycle, first, waveAt;
    private float half, wave;
    private final Vector3f[] centre = new Vector3f[9];
    private final float[] yaw = new float[9];

    @Override
    protected void build() {
        claps = Math.round(stage.option("claps"));
        warn = beat(stage.option("warn-ticks"), 22);
        half = stage.option("cymbal-size") * stage.size() * 0.5f + 0.9f;
        wave = Math.max(0.22f, stage.option("wave-speed") * stage.speed());
        waveAt = warn + CLAP + beat(18, 14);
        cycle = waveAt + (int) Math.ceil(12 / wave) - beat(10, 8);
        first = Math.max(8, stage.warn() - warn / 2);

        monkey = bone();
        monkey.add(Toy.box("red_concrete", 0, 0.45f, 0, 2.2f, 0.9f, 1.6f));
        monkey.add(Toy.box("gold_block", 0, 0.92f, 0, 2.3f, 0.1f, 1.7f));
        monkey.add(Toy.box("brown_wool", 0, 1.7f, 0, 1.2f, 1.4f, 0.9f));
        monkey.add(Toy.box("white_terracotta", 0, 1.65f, 0.46f, 0.75f, 0.95f, 0.06f));
        monkey.add(Toy.box("brown_wool", 0, 2.9f, 0, 1.25f, 1.05f, 1.0f));
        monkey.add(Toy.box("white_terracotta", 0, 2.75f, 0.52f, 0.9f, 0.6f, 0.1f));
        monkey.add(Toy.box("black_concrete", 0, 2.62f, 0.58f, 0.5f, 0.12f, 0.06f));
        for (int k = -1; k <= 1; k += 2) {
            monkey.add(Toy.box("white_concrete", k * 0.25f, 3.1f, 0.52f, 0.3f, 0.34f, 0.06f));
            monkey.add(Toy.box("black_concrete", k * 0.25f, 3.08f, 0.56f, 0.14f, 0.18f, 0.05f));
            Toy.wheel(monkey, "brown_wool", k * 0.8f, 3.05f, 0, 0.3f, 0.2f);
            Toy.wheel(monkey, "pink_terracotta", k * 0.8f, 3.05f, 0.07f, 0.17f, 0.1f);
            monkey.add(Toy.box("brown_wool", k * 0.45f, 1.05f, 0.65f, 0.4f, 0.35f, 0.9f));
        }
        fez = bone();
        Toy.round(fez, "red_wool", 0, 0, 0, 0.36f, 0.5f);
        fez.add(Toy.beam("gold_block", 0, 0.5f, 0, 0.5f, 0.2f, 0, 0.08f));
        for (int s = 0; s < 2; s++) {
            // Each arm reaches along +z of its bone from the shoulder
            arms[s] = bone();
            arms[s].add(Toy.beam("brown_wool", 0, 0, 0, 0, 0, 1.2f, 0.34f));
            Toy.round(arms[s], "gold_block", 0, -0.08f, 1.35f, 0.55f, 0.14f);
            // The thrown cymbals face along x of their bone
            Bone cymbal = bone();
            float r = half - 0.9f;
            for (int i = 0; i < 4; i++) {
                cymbal.add(Toy.box("gold_block", 0, r + 0.2f, 0, 0.24f + i * 0.004f, r * 1.75f, r * 1.75f).rotX(Math.PI / 8 * i));
            }
            cymbal.add(Toy.box("iron_block", s == 0 ? -0.2f : 0.2f, r + 0.2f, 0, 0.25f, 0.5f, 0.5f));
            cymbals[s] = cymbal;
        }
        mat = bone();
        Toy.ring(mat, "yellow_concrete", 0, 0.04f, 0, PEN - 0.3f, 40, 0.3f, 0.05f);
    }

    @Override
    public Fence fence(int t) {
        return Fence.circle(0, 0, PEN);
    }

    @Override
    public int duration() {
        return first + claps * cycle + 24;
    }

    private int current(int t) {
        return Math.max(0, Math.min(claps - 1, (t - first) / cycle));
    }

    /** A spot in clap i's own frame: across the strip, then along it. */
    private float[] at(int i, float across, float along) {
        float c = cos(yaw[i]);
        float s = sin(yaw[i]);
        return new float[]{centre[i].x + across * c + along * s, centre[i].z - across * s + along * c};
    }

    private static final float SEAT_Z = 8f;

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        int i = current(t);
        if (centre[i] == null || t < first) return hits;
        int u = t - first - i * cycle;
        if (u >= warn && u <= warn + CLAP) {
            float off = APART * (1 - (u - warn) / (float) CLAP);
            for (int k = -1; k <= 1; k += 2) {
                float[] p = at(i, k * off, 0);
                hits.add(new Hit.Rect(p[0], p[1], 0.45f, half, yaw[i], 0, 2.6f));
            }
        }
        if (u >= waveAt) {
            float radius = 0.8f + (u - waveAt) * wave;
            if (radius <= 14) hits.add(new Hit.Ring(0, SEAT_Z - 1.5f, radius, 0.45f, 0, 0.5f));
        }
        return hits;
    }

    @Override
    protected void show(int t, Frame f) {
        int i = current(t);
        int u = t - first - i * cycle;
        Actor p = stage.target;
        if (u == 0 && t >= first) {
            centre[i] = ahead(p, warn / 3, fence(t));
            // The strip runs roughly toward the monkey, turned a little each time
            yaw[i] = (float) Math.atan2(centre[i].x, centre[i].z - SEAT_Z) + (stage.random.nextFloat() - 0.5f) * 1.2f;
            replan();
            f.sound("block.note_block.bit", 0, 3, SEAT_Z, 3f, 1.5f);
        }
        float down = sunk(t);
        boolean live = t >= first && centre[i] != null && t < first + claps * cycle;
        float raise = live ? (u < warn ? smooth(u / 12f) : u < warn + CLAP ? 1 - (u - warn) / (float) CLAP : 0) : 0;
        float stamp = live && u >= waveAt - 6 && u < waveAt + 4 ? (u < waveAt ? (u - waveAt + 6) / 6f : 0) : 0;
        float hop = stamp * 0.8f + (live && u < warn ? Math.abs(sin(u * 0.35)) * 0.15f : 0);
        float y = hop - down;
        f.bone(mat).at(0, -down * 0.2f, 0);
        f.bone(monkey).at(0, y, SEAT_Z).rotY(Math.PI);
        f.bone(fez).at(0, y + 3.4f, SEAT_Z).rotY(Math.PI + sin(t * 0.2) * 0.3);
        for (int s = 0; s < 2; s++) {
            float side = s == 0 ? -1 : 1;
            f.bone(arms[s]).at(side * 0.65f, y + 2.1f, SEAT_Z).rotY(Math.PI - side * (0.1f + raise * 0.9f)).rotX(-raise * 0.6f);
        }
        if (!live || u > warn + CLAP + 10) {
            hide(f, cymbals[0], cymbals[1]);
        } else {
            float off = u < warn ? APART : u <= warn + CLAP ? APART * (1 - (u - warn) / (float) CLAP) : 0;
            float come = smooth(u / 14f);
            for (int s = 0; s < 2; s++) {
                float side = s == 0 ? -1 : 1;
                float[] spot = at(i, side * (off + 0.2f), 0);
                f.bone(cymbals[s]).at(lerp(side, spot[0], come), lerp(2, 0, come) - down, lerp(SEAT_Z, spot[1], come)).rotY(yaw[i]);
            }
            float[] c = {centre[i].x, centre[i].z};
            if (u < warn) {
                if (t % 4 == 0) f.warn(new Hit.Rect(c[0], c[1], APART, half, yaw[i], 0, 2.6f), 0xFF4030);
                if (u == warn - 12) f.notice("Out of the middle!", 0xFFD040);
            }
            if (u == warn + CLAP) {
                f.sound("block.anvil.land", c[0], 1.5f, c[1], 3f, 1.8f);
                f.sound("block.bell.use", c[0], 2, c[1], 2f, 2f);
                f.particle("ELECTRIC_SPARK", c[0], 1.5f, c[1], 60, 1f);
                f.particle("FIREWORK", c[0], 2, c[1], 30, 0.5f);
            }
        }
        if (live && u == waveAt) {
            f.sound("block.note_block.basedrum", 0, 0, SEAT_Z - 1.5f, 3f, 0.6f);
            f.particle("CLOUD", 0, 0.3f, SEAT_Z - 1.5f, 25, 1.2f);
            f.notice("Jump!", 0xFF8050);
        }
        if (live && u > waveAt && t % 3 == 0) {
            float radius = 0.8f + (u - waveAt) * wave;
            for (int k = 0; k < 20 && radius <= 14; k++) {
                double a = Math.PI * 0.5 + Math.PI * k / 19;
                f.dust(0xFFC030, sin(a) * radius, 0.2f, SEAT_Z - 1.5f + cos(a) * radius, 1, 0, 1.5f);
            }
        }
        cheer(t, f);
    }

    @Override
    public int immunityTicks() {
        return 16;
    }
}
