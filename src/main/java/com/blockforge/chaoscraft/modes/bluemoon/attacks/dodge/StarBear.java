package com.blockforge.chaoscraft.modes.bluemoon.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

/**
 * The Great Bear steps out of the sky: a beast of stars and light that walks over you, each paw
 * stamping a crater. It turns for another pass, and ends by rearing up and bringing both paws down.
 */
final class StarBear extends ZoneScript {
    private static final float STRIDE = 1.6f, SIDE = 1.25f, YARD = 8.5f;
    private static final int LANDS_ON = 4;
    /** Which leg takes each step: front left, back right, front right, back left. */
    private static final int[] ORDER = {0, 3, 1, 2};
    private static final float[][] HIPS = {{1f, 2.7f, 1.3f}, {-1f, 2.7f, 1.3f}, {1f, 2.6f, -1.3f}, {-1f, 2.6f, -1.3f}};

    private Bone body, slamRing;
    private final Bone[] legs = new Bone[4];
    private final Bone[] paws = new Bone[4];
    private final List<Bone> wave = new ArrayList<>();
    private int passes, step, cycle, steps;
    private float[] angle;
    private float[][] base;
    private boolean[] aimed;
    private float slamX, slamZ;
    private boolean slamAimed;

    @Override
    protected void build() {
        passes = Math.round(stage.option("passes"));
        steps = Math.round(stage.option("steps"));
        step = Math.max(7, Math.round(10 / stage.speed()));
        cycle = stage.warn() + steps * step + 8;
        angle = new float[passes];
        base = new float[passes][2];
        aimed = new boolean[passes];
        for (int i = 0; i < passes; i++) angle[i] = Lunar.PI + (stage.random.nextFloat() - 0.5f) * 3.6f;

        body = bone();
        float[][] stars = {{0, 3.9f, 2.9f}, {0, 3.5f, 1.9f}, {0.9f, 2.9f, 1.3f}, {-0.9f, 2.9f, 1.3f},
                {0, 3.6f, 0.2f}, {0.9f, 2.8f, -1.3f}, {-0.9f, 2.8f, -1.3f}, {0, 3.3f, -2.1f}, {0, 3.7f, -2.8f},
                {0.45f, 4.4f, 2.8f}, {-0.45f, 4.4f, 2.8f}, {0, 3.4f, 3.7f}};
        for (float[] s : stars) Lunar.star(body, "sea_lantern", s[0], s[1], s[2], 0.38f);
        int[][] lines = {{0, 1}, {0, 9}, {0, 10}, {0, 11}, {1, 2}, {1, 3}, {1, 4}, {2, 4}, {3, 4}, {4, 5},
                {4, 6}, {5, 7}, {6, 7}, {7, 8}, {2, 5}, {3, 6}};
        for (int[] l : lines) {
            body.add(Shapes.beam("light_blue_stained_glass", vec(stars[l[0]]), vec(stars[l[1]]), 0.2f).ghost());
        }
        for (int side = -1; side <= 1; side += 2) {
            body.add(Lunar.box("pearlescent_froglight", side * 0.22f, 3.95f, 3.25f, 0.18f, 0.14f, 0.1f));
        }
        for (int i = 0; i < 4; i++) {
            legs[i] = bone().add(Lunar.box("white_stained_glass", 0, 0, 0.5f, 0.24f, 0.24f, 1));
            paws[i] = bone();
            Lunar.star(paws[i], "sea_lantern", 0, 0.5f, 0, 0.8f);
            Lunar.ghosts(paws[i], Shapes.ring("light_blue_concrete", 1.1f * stage.size(), 12, 0.3f, 0.14f, 0.1f));
            for (int k = -1; k <= 1; k++) paws[i].add(Lunar.box("calcite", k * 0.45f, 0.18f, 0.9f, 0.24f, 0.3f, 0.6f));
        }
        slamRing = bone();
        Lunar.floorRing(slamRing, "blue_concrete", 3f * stage.size(), 30);
        for (int i = 0; i < 24; i++) wave.add(Lunar.link(bone(), "light_blue_concrete", 0.3f));
        rail(fence(0));
    }

    private static Vector3f vec(float[] p) {
        return new Vector3f(p[0], p[1], p[2]);
    }

    @Override
    public Fence fence(int t) {
        return Fence.circle(0, 0, YARD);
    }

    private int slamLock() {
        return passes * cycle;
    }

    private int slam() {
        return slamLock() + stage.warn();
    }

    @Override
    public int duration() {
        return slam() + 40;
    }

    private int lands(int pass, int k) {
        return pass * cycle + stage.warn() + k * step;
    }

    private float[] foot(int pass, int k) {
        float dx = sin(angle[pass]), dz = cos(angle[pass]);
        float side = (ORDER[Math.floorMod(k, 4)] % 2 == 0 ? 1 : -1) * SIDE;
        return new float[]{base[pass][0] + dx * k * STRIDE + dz * side, base[pass][1] + dz * k * STRIDE - dx * side};
    }

    private Hit.Ring shock(int t) {
        float r = 2f + (t - slam() - 6) * 0.32f;
        if (!slamAimed || t < slam() + 6 || r > 11) return new Hit.Ring(0, -1000, 0, 0, 0, 0);
        return new Hit.Ring(slamX, slamZ, r, 0.45f, 0, 0.55f);
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        hits.add(shock(t));
        for (int p = 0; p < passes; p++) {
            if (!aimed[p]) continue;
            for (int k = 0; k < steps; k++) {
                if (t < lands(p, k) || t > lands(p, k) + 3) continue;
                float[] at = foot(p, k);
                hits.add(new Hit.Circle(at[0], at[1], 1.35f * stage.size(), 0, 2.8f));
            }
        }
        if (slamAimed && t >= slam() && t <= slam() + 3) {
            hits.add(new Hit.Circle(slamX, slamZ, 3f * stage.size(), 0, 3));
        }
        return hits;
    }

    @Override
    protected void show(int t, Frame f) {
        int pass = Math.min(passes - 1, t / cycle);
        if (t == pass * cycle && !aimed[pass]) {
            aimed[pass] = true;
            base[pass][0] = base[pass][1] = 0;
            float[] through = foot(pass, LANDS_ON);
            base[pass][0] = stage.target.pos.x - through[0];
            base[pass][1] = stage.target.pos.z - through[1];
            replan();
            float[] first = foot(pass, 0);
            f.sound("entity.ravager.roar", first[0], 4, first[1], 3f, 1.3f);
        }
        if (t == slamLock()) {
            slamX = stage.target.pos.x;
            slamZ = stage.target.pos.z;
            slamAimed = true;
            replan();
            f.sound("entity.ravager.roar", slamX, 4, slamZ, 3f, 0.7f);
        }
        boolean rearing = t >= slamLock();
        float dx = sin(angle[pass]), dz = cos(angle[pass]);
        float u = Math.max(-1.2f, Math.min(steps + 0.5f, (t - lands(pass, 0)) / (float) step));
        float bx = base[pass][0] + dx * u * STRIDE, bz = base[pass][1] + dz * u * STRIDE;
        float face = angle[pass];
        float lift = 0;
        float up = 0;
        float grow = smooth((t - pass * cycle) / 12f);
        if (rearing) {
            float away = angle[passes - 1];
            face = away;
            bx = slamX - sin(away) * 2.4f;
            bz = slamZ - cos(away) * 2.4f;
            up = t < slam() ? smooth((t - slamLock()) / 14f) * (1 - smooth((t - slam() + 6) / 6f)) : 0;
            lift = up * 1.6f;
            grow = t > slam() + 24 ? 1 - smooth((t - slam() - 24) / 14f) : 1;
        }
        Frame.State trunk = f.bone(body).at(bx, lift + 0.12f * sin(t * 0.4), bz).rotY(face).rotX(-up * 0.6);
        trunk.scale(Math.max(0.01f, grow));

        for (int leg = 0; leg < 4; leg++) {
            float[] spot;
            float y;
            if (rearing) {
                float forward = HIPS[leg][2], side = HIPS[leg][0] * 1.3f;
                spot = new float[]{bx + sin(face) * forward + cos(face) * side, bz + cos(face) * forward - sin(face) * side};
                y = leg < 2 ? up * 3.2f : 0;
                if (leg < 2 && t >= slam()) spot = new float[]{slamX + cos(face) * side, slamZ - sin(face) * side};
            } else {
                int last = -100, next = -100;
                for (int k = -4; k < steps + 4; k++) {
                    if (ORDER[Math.floorMod(k, 4)] != leg) continue;
                    if (lands(pass, k) <= t) last = k;
                    else {
                        next = k;
                        break;
                    }
                }
                if (next == -100) next = last;
                float[] a = foot(pass, last == -100 ? next : last), b = foot(pass, next);
                float s = last == next ? 1 : clamp01((t - (lands(pass, next) - step * 2f)) / (step * 2f));
                spot = new float[]{lerp(a[0], b[0], smooth(s)), lerp(a[1], b[1], smooth(s))};
                y = 1.8f * sin(Math.PI * s);
            }
            float[] hip = HIPS[leg];
            float hx = bx + sin(face) * hip[2] + cos(face) * hip[0], hz = bz + cos(face) * hip[2] - sin(face) * hip[0];
            Frame.State line = f.bone(legs[leg]);
            Frame.State paw = f.bone(paws[leg]);
            if (grow < 0.3f) {
                line.hide();
                paw.hide();
                continue;
            }
            Lunar.stretch(line, hx, lift + hip[1] + (leg < 2 ? up * 1.2f : 0), hz, spot[0], y + 0.5f, spot[1]);
            paw.at(spot[0], y, spot[1]).rotY(face);
        }
        for (int k = 0; k < steps; k++) {
            if (aimed[pass] && t == lands(pass, k)) {
                float[] at = foot(pass, k);
                f.sound("item.mace.smash_ground", at[0], 0, at[1], 2.5f, 0.6f);
                f.particle("CLOUD", at[0], 0.2f, at[1], 14, 0.9f);
                f.particle("END_ROD", at[0], 0.3f, at[1], 10, 0.6f);
            }
        }
        Frame.State mark = f.bone(slamRing);
        if (rearing && t < slam()) mark.at(slamX, 0, slamZ);
        else mark.hide();
        if (t == slam()) Lunar.impact(f, slamX, slamZ, 3f);

        Hit.Ring ring = shock(t);
        for (int i = 0; i < wave.size(); i++) {
            Frame.State state = f.bone(wave.get(i));
            if (ring.width() == 0) {
                state.hide();
                continue;
            }
            float a = Lunar.TAU * i / wave.size(), b = Lunar.TAU * (i + 1) / wave.size();
            Lunar.stretch(state, ring.x() + sin(a) * ring.radius(), 0.25f, ring.z() + cos(a) * ring.radius(),
                    ring.x() + sin(b) * ring.radius(), 0.25f, ring.z() + cos(b) * ring.radius());
        }
    }

    @Override
    protected int warningColour() {
        return Lunar.FROST;
    }
}
