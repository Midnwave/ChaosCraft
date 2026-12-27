package com.blockforge.chaoscraft.modes.devilsdream.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

/**
 * Three flights of stairs tumble end over end across the room, each with its own stride. Wherever one
 * comes down it crushes; between footfalls there is just room to stand.
 */
final class SlinkyStairs extends DreamScript {
    private static final float[] LANES = {-3.3f, 0, 3.3f};
    private static final float HALF_Z = 8;

    private final Bone[] flights = new Bone[3];
    private int waves, first;
    private float[][] stride, origin;
    private int[][] delay;

    @Override
    protected void build() {
        waves = Math.round(stage.option("flights"));
        first = stage.warn();
        stride = new float[waves][3];
        origin = new float[waves][];
        delay = new int[waves][3];
        for (int w = 0; w < waves; w++) {
            for (int lane = 0; lane < 3; lane++) {
                stride[w][lane] = roll(3.4f, 4.6f);
                delay[w][lane] = lane == 1 ? 0 : stage.random.nextInt(ticks(14) + 1);
            }
        }
        float s = Math.min(1.15f, stage.size());
        for (int i = 0; i < 3; i++) {
            flights[i] = bone();
            for (int step = 0; step < 4; step++) {
                float z = -0.6f + step * 0.4f;
                float y = -0.6f + step * 0.4f;
                Dream.box(flights[i], "dark_oak_planks", 0, y, z, 3.0f * s, 0.2f, 0.5f);
                Dream.box(flights[i], "crimson_planks", 0, y - 0.22f, z + 0.18f, 3.0f * s, 0.26f, 0.12f);
                Dream.box(flights[i], "red_carpet", 0, y + 0.12f, z, 1.0f, 0.05f, 0.5f);
            }
            for (int side = -1; side <= 1; side += 2) {
                Dream.beam(flights[i], "dark_oak_log", side * 1.55f * s, -0.1f, -0.8f, side * 1.55f * s, 1.15f, 0.55f, 0.18f);
                Dream.box(flights[i], "dark_oak_log", side * 1.55f * s, -0.25f, -0.75f, 0.24f, 0.8f, 0.24f);
                Dream.box(flights[i], "dark_oak_log", side * 1.55f * s, 0.8f, 0.55f, 0.24f, 0.8f, 0.24f);
            }
        }
        hold(Fence.box(0, 0, 4.8f, 6.5f));
    }

    private int stepTicks() {
        return Math.max(10, ticks(15));
    }

    private int waveLength() {
        return stepTicks() * 5 + ticks(14) + 14 + rest();
    }

    private int waveStart(int w) {
        return Math.max(6, first - lead()) + w * waveLength();
    }

    /** Which way a wave tumbles: from +z first, then back and forth. */
    private static int way(int w) {
        return w % 2 == 0 ? 1 : -1;
    }

    private int footfall(int w, int lane, int k) {
        return waveStart(w) + lead() + delay[w][lane] + k * stepTicks();
    }

    private float landing(int w, int lane, int k) {
        return origin[w][lane] - way(w) * k * stride[w][lane];
    }

    @Override
    public int duration() {
        return waveStart(waves) + lead() + 16;
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>(3);
        for (int w = 0; w < waves; w++) {
            if (origin[w] == null) continue;
            for (int lane = 0; lane < 3; lane++) {
                for (int k = 0; k < 5; k++) {
                    int into = t - footfall(w, lane, k);
                    float z = landing(w, lane, k);
                    if (into >= 0 && into < 3 && Math.abs(z) <= HALF_Z) {
                        hits.add(new Hit.Rect(LANES[lane], z, 1.6f, 0.75f, 0, 0, 2.2f));
                    }
                }
            }
        }
        return hits;
    }

    @Override
    protected void show(int t, Frame f) {
        for (int w = 0; w < waves; w++) {
            if (t != waveStart(w)) continue;
            origin[w] = new float[3];
            // The flight in your lane is the one that picks on you
            int chosen = 1;
            for (int lane = 0; lane < 3; lane++) {
                if (Math.abs(stage.target.pos.x - LANES[lane]) < Math.abs(stage.target.pos.x - LANES[chosen])) {
                    chosen = lane;
                }
            }
            for (int lane = 0; lane < 3; lane++) {
                // Its third footfall is meant for wherever you are standing now
                origin[w][lane] = lane == chosen ? stage.target.pos.z + way(w) * 2 * stride[w][lane]
                        : way(w) * roll(4.5f, 7.5f);
            }
            replan();
            f.sound("block.wooden_door.open", 0, 2, way(w) * 7, 3, 0.5f);
            f.notice("The stairs are coming down", 0xC9824A);
        }
        hide(f, flights);
        for (int w = 0; w < waves; w++) {
            if (origin[w] == null || t < waveStart(w)) continue;
            for (int lane = 0; lane < 3; lane++) {
                float since = (t - footfall(w, lane, 0)) / (float) stepTicks();
                int k = (int) Math.floor(since);
                float part = since - k;
                float z0 = landing(w, lane, 0);
                float z = z0 - way(w) * since * stride[w][lane];
                if (k >= 5 || z * way(w) < -HALF_Z - 1) continue;
                // Before its first footfall the flight drops in from above
                float y = since < 0 ? 0.8f + Math.min(8, -since * 3.5f) : 0.8f + sin(part * PI) * 2.4f;
                if (since < 0) z = z0;
                float turn = since < 0 ? 0 : -way(w) * (k + smooth(part)) * PI;
                Frame.State state = put(f, flights[lane], LANES[lane], y, z);
                state.visible = true;
                state.rotX(turn);
                for (int n = 0; n < 5; n++) {
                    if (t != footfall(w, lane, n) || Math.abs(landing(w, lane, n)) > HALF_Z) continue;
                    float lz = landing(w, lane, n);
                    f.sound("block.wood.break", LANES[lane], 0.3f, lz, 3, 0.5f);
                    f.sound("entity.zombie.attack_wooden_door", LANES[lane], 0.3f, lz, 1.5f, 0.6f);
                    f.particle("CLOUD", LANES[lane], 0.2f, lz, 14, 0.8f);
                }
            }
        }
        if (t == 0) f.sound("ambient.cave", 0, 2, 0, 2, 0.8f);
    }

    @Override
    public int immunityTicks() {
        return 14;
    }
}
