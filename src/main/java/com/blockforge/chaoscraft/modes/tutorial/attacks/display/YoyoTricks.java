package com.blockforge.chaoscraft.modes.tutorial.attacks.display;

import com.blockforge.chaoscraft.api.rig.*;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

/**
 * A giant gloved hand does yo-yo tricks, calling each one: Plunge (get out from under), Walk the Dog
 * (step off its line) and Around the World (jump the string).
 */
class YoyoTricks extends ToyZone {
    private static final float PEN = 9f;
    private static final float HAND_Z = 5f;
    private static final String[] NAMES = {"Plunge!", "Walk the Dog!", "Around the World!"};

    private Bone glove, yoyo, cord;
    private int tricks, laps;
    private float drop, dogSpeed, turn;
    private int[] kind, start, length;
    private final Vector3f[] aim = new Vector3f[9];
    private float[] sweepFrom, sweepRadius;

    @Override
    protected void build() {
        tricks = Math.round(stage.option("tricks"));
        laps = Math.round(stage.option("laps"));
        drop = stage.option("drop-size") * stage.size();
        dogSpeed = Math.max(0.25f, stage.option("dog-speed") * stage.speed());
        turn = 0.075f * Math.max(0.8f, stage.speed());
        kind = new int[tricks];
        start = new int[tricks];
        length = new int[tricks];
        sweepFrom = new float[tricks];
        sweepRadius = new float[tricks];
        int t = Math.max(8, stage.warn() - 20);
        int first = stage.random.nextInt(3);
        for (int i = 0; i < tricks; i++) {
            kind[i] = (first + i) % 3;
            if (i >= 3 && stage.random.nextBoolean()) kind[i] = stage.random.nextInt(3);
            start[i] = t;
            length[i] = switch (kind[i]) {
                case 0 -> 2 * (beat(30, 24) + 10) + 4;
                case 1 -> beat(32, 26) + (int) Math.ceil(30 / dogSpeed) + 4;
                default -> beat(30, 24) + (int) Math.ceil(laps * Math.PI * 2 / turn) + 8;
            };
            t += length[i] + beat(14, 10);
        }

        glove = bone();
        glove.add(Toy.box("white_wool", 0, 0, 0, 2.0f, 0.9f, 1.6f));
        for (int i = 0; i < 4; i++) {
            glove.add(Toy.box("white_wool", -0.75f + i * 0.5f, -0.45f, -0.95f, 0.42f, 0.6f, 0.7f));
        }
        glove.add(Toy.box("white_wool", 1.3f, -0.2f, -0.3f, 0.7f, 0.5f, 0.5f));
        for (int k = -1; k <= 1; k++) {
            glove.add(Toy.box("black_concrete", k * 0.5f, 0.47f, 0.15f, 0.1f, 0.05f, 1.0f));
        }
        glove.add(Toy.box("red_concrete", 0, 0, 1.15f, 1.7f, 1.0f, 0.6f));
        glove.add(Toy.box("light_blue_concrete", 0, 0, 1.9f, 1.4f, 0.85f, 0.9f));
        // The yo-yo rolls along +z of its bone
        yoyo = bone();
        for (int k = -1; k <= 1; k += 2) {
            for (int i = 0; i < 4; i++) {
                yoyo.add(Toy.box("red_concrete", k * 0.34f, 0, 0, 0.36f + i * 0.004f, 1.35f, 1.35f).rotX(Math.PI / 8 * i));
            }
            yoyo.add(Toy.box("white_concrete", k * 0.55f, 0, 0, 0.1f, 0.9f, 0.22f));
            yoyo.add(Toy.box("white_concrete", k * 0.55f, 0, 0, 0.099f, 0.22f, 0.9f));
            yoyo.add(Toy.box("gold_block", k * 0.6f, 0, 0, 0.12f, 0.3f, 0.3f));
        }
        yoyo.add(Toy.box("iron_block", 0, 0, 0, 0.4f, 0.3f, 0.3f));
        // A string one block long, stretched to fit
        cord = bone().add(Toy.box("white_wool", 0, 0, 0.5f, 0.1f, 0.1f, 1));
    }

    @Override
    public Fence fence(int t) {
        return Fence.circle(0, 0, PEN);
    }

    @Override
    public int duration() {
        return start[tricks - 1] + length[tricks - 1] + 20;
    }

    private int current(int t) {
        int i = 0;
        while (i < tricks - 1 && t >= start[i + 1]) i++;
        return i;
    }

    /** Where the yo-yo is during a trick: {x, y, z, hurting 0 or 1, hit radius, hit top}. */
    private float[] place(int i, int t) {
        int u = t - start[i];
        float handY = 5.2f;
        if (kind[i] == 0) {
            int hang = beat(30, 24);
            int part = hang + 10;
            int which = Math.min(1, u / part);
            int into = u - which * part;
            Vector3f at = which == 0 ? aim[i] : aim[i] == null ? null : second(i);
            if (at == null) return new float[]{0, 3.6f, HAND_Z, 0, 0, 0};
            float fallen = into < hang - 6 ? 0 : into < hang ? (into - hang + 6) / 6f : into < hang + 4 ? 1 : 1 - (into - hang - 4) / 6f;
            float y = lerp(4f, 0.75f, clamp01(fallen));
            boolean hurts = into >= hang && into < hang + 3;
            return new float[]{at.x, y, at.z, hurts ? 1 : 0, drop, 3f};
        }
        if (aim[i] == null) return new float[]{0, 0.75f, HAND_Z, 0, 0, 0};
        if (kind[i] == 1) {
            int go = beat(32, 26);
            float dx = aim[i].x;
            float dz = aim[i].z - HAND_Z;
            float length = Math.max(0.1f, (float) Math.hypot(dx, dz));
            float out = Math.max(0, u - go) * dogSpeed;
            float d = out <= 15 ? out : Math.max(0, 30 - out);
            return new float[]{dx / length * d, 0.75f, HAND_Z + dz / length * d, u >= go && d > 0.3f ? 1 : 0, 0.75f, 2.2f};
        }
        int go = beat(30, 24);
        float a = sweepFrom[i] + Math.max(0, u - go) * turn;
        float r = sweepRadius[i];
        boolean hurts = u >= go && u < length[i] - 8;
        return new float[]{sin(a) * r, 0.45f, HAND_Z + cos(a) * r, hurts ? 1 : 0, 0.5f, 0.75f};
    }

    private final Vector3f[] again = new Vector3f[9];

    private Vector3f second(int i) {
        return again[i] != null ? again[i] : aim[i];
    }

    private float handHeight(int i) {
        return kind[i] == 2 ? 2.6f : 5.2f;
    }

    @Override
    protected List<Hit> danger(int t) {
        int i = current(t);
        if (t < start[i] || t >= start[i] + length[i]) return List.of();
        float[] p = place(i, t);
        if (p[3] == 0) return List.of();
        List<Hit> hits = new ArrayList<>();
        hits.add(new Hit.Circle(p[0], p[2], p[4], 0, p[5]));
        if (kind[i] == 2) hits.add(new Hit.Lane(0, HAND_Z, p[0], p[2], 0.3f, 0, 0.55f));
        return hits;
    }

    @Override
    protected void show(int t, Frame f) {
        int i = current(t);
        int u = t - start[i];
        Actor p = stage.target;
        if (u == 0 && t >= start[i]) {
            aim[i] = ahead(p, kind[i] == 0 ? 8 : 0, fence(t));
            float dx = p.pos.x;
            float dz = p.pos.z - HAND_Z;
            float away = (float) Math.hypot(dx, dz);
            sweepRadius[i] = Math.max(3.5f, Math.min(PEN + 1, away + 1.5f));
            sweepFrom[i] = (float) Math.atan2(dx, dz) + (float) Math.PI;
            replan();
            f.notice(NAMES[kind[i]], 0xFFD040);
            f.sound("block.note_block.flute", 0, 5, HAND_Z, 3f, 0.9f + kind[i] * 0.3f);
        }
        if (kind[i] == 0 && u == beat(30, 24) + 10) {
            again[i] = ahead(p, 8, fence(t));
            replan();
        }
        float[] at = place(i, t);
        float down = sunk(t);
        boolean here = t >= start[i];
        float y = at[1] - down;
        float hx = here && kind[i] == 0 ? at[0] : 0;
        float hz = here && kind[i] == 0 ? at[2] : HAND_Z;
        float hy = handHeight(i) - down + sin(t * 0.1) * 0.12f;
        float yaw = kind[i] == 2 && here ? (float) Math.atan2(at[0], at[2] - HAND_Z) : (float) Math.atan2(at[0] - hx, at[2] - hz + 0.001f);
        if (kind[i] == 1 && here && aim[i] != null) yaw = (float) Math.atan2(aim[i].x, aim[i].z - HAND_Z);
        f.bone(glove).at(hx, hy, hz + (kind[i] == 0 ? 0.6f : 0));
        float roll = kind[i] == 1 ? (float) Math.hypot(at[0], at[2] - HAND_Z) / 0.7f : t * 0.5f;
        f.bone(yoyo).at(at[0], y, at[2]).rotY(yaw).rotX(roll);
        Vector3f from = new Vector3f(hx, hy - 0.4f, hz);
        Vector3f to = new Vector3f(at[0], y, at[2]);
        if (kind[i] == 2) from.set(0, 0.45f - down, HAND_Z);
        Vector3f line = new Vector3f(to).sub(from);
        float length = line.length();
        Frame.State string = f.bone(cord).at(from.x, from.y, from.z).scale(1, 1, Math.max(0.05f, length));
        if (length > 0.05f) string.rot.rotationTo(new Vector3f(0, 0, 1), line.normalize());

        if (!here) return;
        if (kind[i] == 0) {
            int part = beat(30, 24) + 10;
            int into = u % part;
            Vector3f spot = u < part ? aim[i] : second(i);
            if (spot != null && u < part * 2) {
                if (into < beat(30, 24)) mark(f, t, new Hit.Circle(spot.x, spot.z, drop, 0, 3));
                if (into == beat(30, 24)) {
                    f.sound("block.wood.hit", spot.x, 0, spot.z, 3f, 0.6f);
                    f.particle("POOF", spot.x, 0.3f, spot.z, 30, drop * 0.7f);
                }
            }
        } else if (kind[i] == 1 && aim[i] != null) {
            if (u < beat(32, 26)) {
                float dx = aim[i].x;
                float dz = aim[i].z - HAND_Z;
                float l = Math.max(0.1f, (float) Math.hypot(dx, dz));
                if (t % 4 == 0) f.warn(new Hit.Lane(0, HAND_Z, dx / l * 15, HAND_Z + dz / l * 15, 1.5f, 0, 2), MARK);
                f.particle("CRIT", at[0], 0.2f, at[2], 3, 0.4f);
            } else if (at[3] > 0) {
                if (u % 6 == 0) f.sound("block.wood.step", at[0], 0, at[2], 3f, 0.7f);
                f.particle("CLOUD", at[0], 0.2f, at[2], 2, 0.3f);
            }
        } else if (kind[i] == 2 && at[3] > 0) {
            if (u % 8 == 0) f.sound("entity.phantom.swoop", at[0], 1, at[2], 1f, 1.8f);
            f.dust(0xFF4040, at[0], 0.6f, at[2], 3, 0.3f, 1.2f);
        }
        cheer(t, f);
    }

    @Override
    public int immunityTicks() {
        return 16;
    }
}
