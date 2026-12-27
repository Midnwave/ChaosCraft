package com.blockforge.chaoscraft.modes.freezingice.attacks.reflex;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

import static com.blockforge.chaoscraft.modes.freezingice.attacks.display.IceShapes.*;

/**
 * A frost giant's arm throws a snowflake as wide as a cart. It flies out at head height, loops round
 * behind you and comes skimming back along the floor, through the same place both times.
 */
final class BoomerangFlake extends Reflex {
    private static final float Z = 9.5f, LENGTH = 17, TURN = 10;

    private float speed, radius, out, back;
    private int rest;
    private float[][] aim;
    private int[] side;
    private Bone flake, arm, shoulder;

    @Override
    protected float yard() {
        return 7;
    }

    @Override
    protected void make() {
        int n = count("throws");
        aim = new float[n][];
        side = new int[n];
        for (int i = 0; i < n; i++) side[i] = sign();
        speed = fast(0.5f, 0.36f, 0.75f);
        rest = paced(stage.option("rest"), 6);
        radius = clamp(stage.option("span") * stage.size(), 0.8f, 1.7f);
        out = radius;
        // The low pass must be short enough to jump
        back = clamp(speed * 2.6f - 0.3f, 0.6f, radius);

        flake = bone();
        for (int i = 0; i < 6; i++) {
            double a = Math.PI * i / 3;
            float tx = sin(a) * radius, tz = cos(a) * radius;
            beam(flake, "packed_ice", 0, 0, 0, tx, 0, tz, 0.2f);
            for (int k = -1; k <= 1; k += 2) {
                beam(flake, "light_blue_stained_glass", tx * 0.6f, 0, tz * 0.6f,
                        tx * 0.6f + sin(a + k * 0.9) * radius * 0.35f, 0,
                        tz * 0.6f + cos(a + k * 0.9) * radius * 0.35f, 0.14f);
            }
        }
        orb(flake, "blue_ice", 0, 0, 0, 0.3f);
        shoulder = bone();
        box(shoulder, "packed_ice", 0, 1.5f, 0.6f, 1.4f, 3.0f, 1.2f);
        box(shoulder, "blue_ice", 0, 3.3f, 0.6f, 1.9f, 0.8f, 1.5f);
        for (int k = -1; k <= 1; k++) spike(shoulder, k * 0.7f, 3.6f, 0.8f, 1.1f, 0.4f);
        arm = bone();
        beam(arm, "packed_ice", 0, 0, 0, 0, 0, -2.2f, 0.6f);
        box(arm, "snow_block", 0, 0, -2.5f, 0.9f, 0.4f, 0.8f);
        for (int k = -1; k <= 1; k++) beam(arm, "ice", k * 0.3f, 0, -2.8f, k * 0.45f, 0, -3.5f, 0.18f);
    }

    private int flight() {
        return (int) Math.ceil(LENGTH / speed);
    }

    private int cycle() {
        return flight() * 2 + (int) TURN + rest;
    }

    private int start(int i) {
        return stage.warn() + i * cycle();
    }

    @Override
    public int duration() {
        return start(aim.length) + 8;
    }

    /** Where the flake is u blocks down its throw; leg is +1 going out, -1 coming home. */
    private float[] at(int i, float u, float leg) {
        float dx = aim[i][0], dz = aim[i][1] - Z;
        float length = (float) Math.hypot(dx, dz);
        if (length < 2) {
            dx = 0;
            dz = -2;
            length = 2;
        }
        float bulge = 2.4f * side[i] * leg * sin(Math.PI * Math.min(u, length * 1.5f) / length);
        dx /= length;
        dz /= length;
        return new float[]{dx * u + dz * bulge, Z + dz * u - dx * bulge};
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        for (int i = 0; i < aim.length; i++) {
            if (aim[i] == null) continue;
            float u = t - start(i);
            if (u < 0) continue;
            if (u < flight()) {
                float[] p = at(i, u * speed, 1);
                hits.add(new Hit.Circle(p[0], p[1], out, 1.55f, 2.6f));
            } else if (u >= flight() + TURN && u < flight() * 2 + TURN) {
                float[] p = at(i, LENGTH - (u - flight() - TURN) * speed, -1);
                if (p[1] < Z - 1) hits.add(new Hit.Circle(p[0], p[1], back, 0, 0.6f));
            }
        }
        return hits;
    }

    @Override
    protected void pose(int t, Frame f) {
        float up = smooth(t / 20f);
        f.bone(shoulder).at(0, -5 * (1 - up), Z + 0.6f);
        float swing = 0.9f;
        Frame.State state = f.bone(flake);
        boolean flying = false;
        for (int i = 0; i < aim.length; i++) {
            int u = t - start(i);
            if (u == -12) f.sound("item.trident.riptide_1", 0, 3, Z, 2f, 1.4f);
            if (u == 0) {
                aim[i] = new float[]{stage.target.pos.x, stage.target.pos.z};
                replan();
                f.sound("item.trident.throw", 0, 2, Z, 4f, 0.7f);
            }
            if (u >= -16 && u < 0) swing = lerp(0.9f, 1.5f, smooth((u + 16) / 12f));
            if (u >= 0 && u < 6) swing = lerp(1.5f, -0.3f, u / 6f);
            if (aim[i] == null || u >= flight() * 2 + TURN) continue;
            float[] p;
            float y;
            if (u < flight()) {
                p = at(i, u * speed, 1);
                y = 2.05f;
            } else if (u < flight() + TURN) {
                float k = smooth((u - flight()) / TURN);
                float[] a = at(i, LENGTH, 1), b = at(i, LENGTH, -1);
                p = new float[]{lerp(a[0], b[0], k), lerp(a[1], b[1], k)};
                y = lerp(2.05f, 0.35f, k);
                if (u == flight()) f.sound("item.trident.return", p[0], y, p[1], 4f, 0.8f);
            } else {
                p = at(i, LENGTH - (u - flight() - TURN) * speed, -1);
                y = 0.35f;
            }
            flying = true;
            state.at(p[0], y, p[1]).rotY(t * 0.55f);
            f.particle("SNOWFLAKE", p[0], y, p[1], 6, radius * 0.6f);
            if (t % 5 == 0) f.sound("block.amethyst_block.chime", p[0], y, p[1], 3f, y > 1 ? 1.6f : 0.8f);
        }
        if (!flying) state.at(0, 2.5f - 4 * (1 - up), Z - 2.4f).rotY(t * 0.1f);
        f.bone(arm).at(0, 2.6f - 5 * (1 - up), Z).rotX(swing);
    }
}
