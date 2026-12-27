package com.blockforge.chaoscraft.modes.freezingice.attacks.reflex;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

import static com.blockforge.chaoscraft.modes.freezingice.attacks.display.IceShapes.*;

/**
 * Bats pour out of an ice cave at head height. Every flock that passes shakes an icicle loose over
 * wherever you ducked, so you cannot stay down.
 */
final class IceCaveBats extends Reflex {
    private static final float Z = 9.5f;
    private static final int SHAKE = 4;

    private int flight, fall, gap;
    private float wide, small;
    private float[][] aim, mark;
    private Bone cave;
    private Bone[] icicles;

    @Override
    protected float yard() {
        return 7;
    }

    @Override
    protected void make() {
        int n = count("flocks");
        aim = new float[n][];
        mark = new float[n][];
        flight = paced(20, 14);
        fall = paced(22, 18);
        gap = Math.max(paced(stage.option("gap"), 36), fall + 14);
        wide = clamp(2.1f * stage.size(), 1.6f, 3);
        small = clamp(stage.option("icicle") * stage.size(), 1.2f, 2.6f);

        cave = bone();
        for (int i = 0; i <= 8; i++) {
            double a = Math.PI * i / 8;
            float x = cos(a) * 3.6f, y = sin(a) * 4.4f;
            box(cave, i % 2 == 0 ? "stone" : "andesite", x, y + 0.4f, 0, 1.8f, 1.8f, 1.6f).rotZ(a);
            box(cave, "snow_block", x * 1.12f, y * 1.12f + 0.9f, 0, 1.2f, 0.5f, 1.8f).rotZ(a - Math.PI / 2);
            if (i > 1 && i < 7) icicle(cave, x * 0.8f, y * 0.9f, -0.5f, 1.0f + (i % 3) * 0.4f, 0.4f);
        }
        box(cave, "black_concrete", 0, 1.8f, 0.6f, 5.6f, 3.6f, 0.4f);
        icicles = new Bone[n];
        for (int i = 0; i < n; i++) {
            icicles[i] = bone();
            icicle(icicles[i], 0, 3.4f, 0, 3.0f, 1.0f);
            icicle(icicles[i], 0.55f, 3.6f, 0.3f, 1.8f, 0.5f);
            icicle(icicles[i], -0.5f, 3.5f, -0.35f, 1.5f, 0.45f);
        }
    }

    private int launch(int i) {
        return stage.warn() + i * gap;
    }

    private int arrive(int i) {
        return launch(i) + flight;
    }

    private int lands(int i) {
        return arrive(i) + SHAKE + fall;
    }

    @Override
    public int duration() {
        return lands(aim.length - 1) + 20;
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        for (int i = 0; i < aim.length; i++) {
            if (aim[i] != null && t >= arrive(i) && t < arrive(i) + 4) {
                hits.add(new Hit.Circle(aim[i][0], aim[i][1], wide, 1.55f, 2.8f));
            }
            if (mark[i] != null && t >= lands(i) && t < lands(i) + 3) {
                hits.add(new Hit.Circle(mark[i][0], mark[i][1], small, 0, 3));
            }
        }
        return hits;
    }

    @Override
    protected void pose(int t, Frame f) {
        f.bone(cave).at(0, -6 * (1 - smooth(t / 22f)), Z);
        int prop = 0;
        for (int i = 0; i < aim.length; i++) {
            int u = t - launch(i);
            if (u == 0) {
                aim[i] = new float[]{stage.target.pos.x, stage.target.pos.z};
                replan();
                f.sound("entity.bat.takeoff", 0, 2, Z, 4f, 0.5f);
                f.sound("entity.bat.ambient", 0, 2, Z, 4f, 0.7f);
            }
            if (aim[i] != null && u >= 0 && u < flight * 2) {
                float k = u / (float) flight;
                float x = aim[i][0] * k, z = Z + (aim[i][1] - Z) * k;
                float y = k < 1 ? lerp(2.8f, 1.9f, k) : 1.9f + (k - 1) * 4;
                for (int b = 0; b < 6 && prop < 24; b++, prop++) {
                    double a = b * 2.3 + t * 0.4;
                    float bx = x + sin(a) * wide * 0.7f, bz = z + cos(a * 0.7 + b) * 0.9f;
                    float by = y + 0.3f * sin(t * 0.9 + b * 2);
                    f.prop("bat" + i + "_" + b, "mob:bat", bx, by, bz, heading(aim[i][0], aim[i][1] - Z), 1.5f);
                }
                f.particle("SMOKE", x, y, z, 8, wide * 0.5f);
                f.dust(0x223355, x, y, z, 8, wide * 0.6f, 1.8f);
            }
            if (aim[i] != null && t == arrive(i)) {
                f.sound("entity.bat.ambient", aim[i][0], 2, aim[i][1], 4f, 1.6f);
                f.sound("entity.player.attack.sweep", aim[i][0], 2, aim[i][1], 2f, 1.5f);
            }
            if (t == arrive(i) + SHAKE) {
                mark[i] = new float[]{stage.target.pos.x, stage.target.pos.z};
                replan();
                f.sound("block.glass.break", mark[i][0], 4, mark[i][1], 3f, 1.6f);
            }
            Frame.State state = f.bone(icicles[i]);
            if (mark[i] == null || t > lands(i) + 14) {
                state.hide();
                continue;
            }
            float drop = clamp01((t - lands(i) + 6) / 6f);
            float shake = t < lands(i) - 6 ? 0.07f * sin(t * 2.3) : 0;
            state.at(mark[i][0] + shake, lerp(3.4f, -0.1f, drop * drop), mark[i][1]);
            if (t == lands(i)) {
                thud(f, mark[i][0], mark[i][1]);
                chill(f, 3, mark[i][0], mark[i][1], small);
            } else if (t < lands(i) && t % 3 == 0) {
                f.particle("SNOWFLAKE", mark[i][0], 3, mark[i][1], 4, 0.5f);
            }
        }
    }
}
