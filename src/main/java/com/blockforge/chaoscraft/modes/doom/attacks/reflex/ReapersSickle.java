package com.blockforge.chaoscraft.modes.doom.attacks.reflex;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

import static com.blockforge.chaoscraft.modes.doom.attacks.display.DoomParts.*;

/**
 * The reaper throws a sickle that comes back. Going out it skims the floor straight at you, so step
 * aside; coming home it curves round at your neck, so duck.
 */
class ReapersSickle extends Dart {
    private static final float Z = 10;

    private Bone reaper, sickle;
    private int[] begin;
    private float[][] aim, end, bend;
    private boolean[] thrown, turned;

    @Override
    protected void build() {
        int n = count("throws");
        begin = new int[n];
        aim = new float[n][];
        end = new float[n][];
        bend = new float[n][];
        thrown = new boolean[n];
        turned = new boolean[n];
        int t = stage.warn();
        for (int i = 0; i < n; i++) {
            begin[i] = t;
            t = home(i) + ticks(10, 8);
        }
        reaper = bone();
        for (int k = 0; k < 4; k++) {
            float w = 2.4f - k * 0.42f;
            reaper.add(block("black_concrete", 0, 0.55f + k * 1.0f, 0, w, 1.05f, w * 0.7f));
        }
        reaper.add(block("black_wool", 0, 4.75f, 0.1f, 1.3f, 1.2f, 1.2f));
        reaper.add(block("bone_block", 0, 4.65f, -0.45f, 0.75f, 0.8f, 0.25f));
        for (float side : new float[]{-1, 1}) {
            reaper.add(block("soul_lantern", side * 0.18f, 4.75f, -0.62f, 0.2f, 0.2f, 0.1f).glow(0x44DDFF));
            reaper.add(block("black_wool", side * 1.15f, 3.2f, -0.2f, 0.45f, 1.6f, 0.5f).rotZ(side * 0.45));
            reaper.add(block("bone_block", side * 1.5f, 2.35f, -0.3f, 0.3f, 0.45f, 0.3f));
        }
        sickle = bone();
        sickle.add(block("stripped_dark_oak_log[axis=z]", 0, 0, -0.75f, 0.22f, 0.22f, 1.3f));
        for (int k = 0; k < 6; k++) {
            double a = -0.4 + k * 0.55;
            sickle.add(block(k < 4 ? "iron_block" : "light_gray_concrete", sin(a) * 0.95f, 0, cos(a) * 0.95f - 0.15f,
                    0.62f - k * 0.07f, 0.14f, 0.3f).rotY(a));
        }
        sickle.add(block("gold_block", 0, 0, -0.1f, 0.34f, 0.3f, 0.34f));
        rail(fence(0));
    }

    private int throwAt(int i) {
        return begin[i] + ticks(14, 10);
    }

    private int turn(int i) {
        return throwAt(i) + ticks(stage.option("out-ticks"), 16);
    }

    private int home(int i) {
        return turn(i) + ticks(stage.option("back-ticks"), 22);
    }

    @Override
    public int duration() {
        return home(begin.length - 1) + 24;
    }

    private float[] out(int i, int t) {
        float u = clamp01((t - throwAt(i)) / (float) (turn(i) - throwAt(i)));
        return new float[]{lerp(0, end[i][0], u), lerp(Z - 1, end[i][1], u)};
    }

    private float[] back(int i, int t) {
        float u = clamp01((t - turn(i)) / (float) (home(i) - turn(i))), v = 1 - u;
        return new float[]{v * v * end[i][0] + 2 * u * v * bend[i][0],
                v * v * end[i][1] + 2 * u * v * bend[i][1] + u * u * (Z - 1)};
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        for (int i = 0; i < begin.length; i++) {
            if (thrown[i] && t >= throwAt(i) && t <= turn(i)) {
                float[] p = out(i, t);
                hits.add(new Hit.Circle(p[0], p[1], 0.85f * stage.size(), 0, 3));
            }
            if (turned[i] && t > turn(i) && t <= home(i)) {
                float[] p = back(i, t);
                hits.add(new Hit.Circle(p[0], p[1], 1.0f * stage.size(), HIGH, 2.4f));
            }
        }
        return hits;
    }

    @Override
    protected void draw(int t, Frame f) {
        float rise = smooth(t / 22f);
        f.bone(reaper).at(0, -6 * (1 - rise) + 0.15f * sin(t * 0.08), Z);
        float x = 1.5f, y = 2.4f - 6 * (1 - rise), z = Z - 0.3f;
        for (int i = 0; i < begin.length; i++) {
            if (t == begin[i]) {
                aim[i] = headed(8, throwAt(i) - begin[i] + (turn(i) - throwAt(i)) * 0.7f);
                float dx = aim[i][0], dz = aim[i][1] - (Z - 1);
                float d = Math.max(0.1f, (float) Math.hypot(dx, dz));
                end[i] = new float[]{aim[i][0] + dx / d * 4, aim[i][1] + dz / d * 4};
                thrown[i] = true;
                replan();
                f.sound("item.trident.riptide_1", 0, 3, Z, 2.5f, 0.6f);
            }
            if (t == turn(i)) {
                float[] mid = spot(8);
                bend[i] = new float[]{2 * mid[0] - end[i][0] / 2, 2 * mid[1] - (end[i][1] + Z - 1) / 2};
                turned[i] = true;
                replan();
                f.sound("item.trident.return", end[i][0], 2, end[i][1], 3f, 0.6f);
                f.notice("It comes back high!", 0x66DDFF);
            }
            if (thrown[i] && t >= throwAt(i) && t <= turn(i)) {
                float[] p = out(i, t);
                x = p[0];
                z = p[1];
                y = 0.9f;
                if (t % 2 == 0) f.particle("CRIT", x, 0.5f, z, 5, 0.4f);
            } else if (turned[i] && t > turn(i) && t <= home(i)) {
                float[] p = back(i, t);
                x = p[0];
                z = p[1];
                y = 1.95f;
                if (t % 2 == 0) f.particle("SOUL_FIRE_FLAME", x, 1.9f, z, 3, 0.3f);
            }
            if (thrown[i] && t > begin[i] && t < throwAt(i) && t % 3 == 0) {
                for (float d = 0.2f; d < 1; d += 0.12f) {
                    f.dust(0xDDDDDD, aim[i][0] * d, 0.12f, Z - 1 + (aim[i][1] - Z + 1) * d, 1, 0.05f, 1);
                }
            }
        }
        f.bone(sickle).at(x, y, z).rotY(t * 0.9);
        if (t % 6 == 0) f.sound("entity.player.attack.sweep", x, y, z, 1.2f, 1.6f);
    }
}
