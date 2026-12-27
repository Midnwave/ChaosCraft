package com.blockforge.chaoscraft.modes.freezingice.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;
import org.joml.Vector3f;

import static com.blockforge.chaoscraft.modes.freezingice.attacks.dodge.FrostKit.*;

/**
 * You are on a plate of glacier balanced on a point, with frozen boulders dropped on it. You are the
 * counterweight: stand where the plate comes level before it decides to flip.
 */
public class GlacierBalance extends DodgeScript {
    private static final float HALF = 7;

    private static final class Round {
        int start, strike;
        float[][] rocks;
        float x, z;
    }

    private Round[] rounds;
    private Bone plate, pivot, marker;
    private Bone[] small, big;

    @Override
    protected void build() {
        rounds = new Round[Math.round(stage.option("rounds"))];
        int at = stage.warn();
        float lastX = 0, lastZ = 0;
        for (int i = 0; i < rounds.length; i++) {
            Round r = rounds[i] = new Round();
            float x = 0, z = 0;
            for (int tries = 0; tries < 200; tries++) {
                r.rocks = new float[i == 0 ? 1 : 2][];
                x = 0;
                z = 0;
                for (int k = 0; k < r.rocks.length; k++) {
                    double a = stage.random.nextDouble() * Math.PI * 2;
                    float d = 2 + stage.random.nextFloat() * 3.5f;
                    float weight = k == 1 && stage.random.nextBoolean() ? 2 : 1;
                    r.rocks[k] = new float[]{sin(a) * d, cos(a) * d, weight};
                    x -= sin(a) * d * weight;
                    z -= cos(a) * d * weight;
                }
                float far = length(x, z);
                if (far >= 2.6f && far <= 5.5f && length(x - lastX, z - lastZ) >= 3) break;
            }
            float far = length(x, z);
            if (far > 5.5f || far < 2.6f) {
                float scale = far < 0.1f ? 0 : 4 / far;
                // Fall back to a single boulder mirroring the spot
                x = far < 0.1f ? 4 : x * scale;
                z = far < 0.1f ? 0 : z * scale;
                r.rocks = new float[][]{{-x, -z, 1}};
            }
            r.x = x;
            r.z = z;
            r.start = at;
            float run = i == 0 ? 10 : length(x - lastX, z - lastZ);
            r.strike = at + Math.max((int) Math.ceil(run / 0.24f) + 22, Math.round(76 / stage.speed()));
            lastX = x;
            lastZ = z;
            at = r.strike + 22;
        }

        plate = bone();
        box(plate, "packed_ice", 0, -0.14f, 0, HALF * 2, 0.3f, HALF * 2);
        for (int i = -2; i <= 2; i++) {
            box(plate, "blue_ice", i * 2.8f, 0.03f, 0, 0.12f, 0.05f, HALF * 2);
            box(plate, "blue_ice", 0, 0.031f, i * 2.8f, HALF * 2, 0.05f, 0.12f);
        }
        for (int side = -1; side <= 1; side += 2) {
            box(plate, "snow_block", side * (HALF - 0.25f), 0.12f, 0, 0.5f, 0.24f, HALF * 2);
            box(plate, "snow_block", 0, 0.12f, side * (HALF - 0.25f), HALF * 2 - 1, 0.24f, 0.5f);
            for (int i = -3; i <= 3; i++) {
                icicle(plate, side * HALF, -0.2f, i * 2, 1.2f, 0.4f);
                icicle(plate, i * 2, -0.2f, side * HALF, 0.9f, 0.35f);
            }
        }
        orb(plate, "sea_lantern", 0, 0, 0, 0.3f);
        pivot = bone();
        box(pivot, "blue_ice", 0, -1.4f, 0, 1.2f, 2.4f, 1.2f).rotY(Math.PI / 4);
        box(pivot, "packed_ice", 0, -2.2f, 0, 3, 1, 3);
        small = new Bone[2];
        big = new Bone[2];
        for (int k = 0; k < 2; k++) {
            small[k] = bone();
            boulder(small[k], 0, 0, 0.6f, 1.2f);
            big[k] = bone();
            boulder(big[k], 0, 0, 1.0f, 2.2f);
            box(big[k], "gold_block", 0, 2.35f, 0, 0.5f, 0.2f, 0.5f);
        }
        marker = bone();
        ring(marker, "sea_lantern", 1.6f, 20, 0.14f, 0.08f, 0.1f);
    }

    @Override
    public int duration() {
        return rounds[rounds.length - 1].strike + 24;
    }

    @Override
    public Fence fence(int t) {
        return Fence.box(0, 0, HALF - 0.4f, HALF - 0.4f);
    }

    private Round current(int t) {
        for (Round r : rounds) {
            if (t < r.strike + 16) return r;
        }
        return rounds[rounds.length - 1];
    }

    @Override
    protected void frame(int t, Frame f) {
        Round r = current(t);
        float rise = smooth(t / 20f);
        f.bone(pivot).at(0, 0, 0).scale(rise);
        // The plate leans toward whatever is heavy, the player included, so it shows how close you are
        float fallen = smooth((t - r.start) / 12f);
        float tx = clamp((-r.x * fallen) + stage.target.pos.x, -6, 6);
        float tz = clamp((-r.z * fallen) + stage.target.pos.z, -6, 6);
        float lean = Math.min(0.16f, length(tx, tz) * 0.026f) * rise;
        if (t >= r.strike && t < r.strike + 10) {
            float off = length(stage.target.pos.x - r.x, stage.target.pos.z - r.z);
            if (off > 1.6f) lean = 0.3f * (1 - smooth((t - r.strike) / 10f));
        }
        Vector3f axis = length(tx, tz) < 0.05f ? new Vector3f(1, 0, 0) : new Vector3f(tz, 0, -tx).normalize();
        Frame.State floor = f.bone(plate).at(0, 0.05f - 0.5f * (1 - rise), 0);
        floor.rot.rotationAxis(lean * 0.6f, axis);

        for (int k = 0; k < 2; k++) {
            Frame.State a = f.bone(small[k]), b = f.bone(big[k]);
            a.hide();
            b.hide();
            if (k >= r.rocks.length || t < r.start - 8) continue;
            float[] rock = r.rocks[k];
            float drop = clamp01((t - r.start + 8) / 12f);
            Frame.State state = rock[2] > 1.5f ? b : a;
            state.visible = true;
            float tilt = -(rock[0] * axis.z - rock[1] * axis.x) * (float) Math.sin(lean * 0.6f);
            state.at(rock[0], 9 * (1 - drop * drop) - tilt, rock[1]);
            if (t == r.start + 4) {
                thud(f, rock[0], rock[1]);
                f.sound("block.anvil.land", rock[0], 0, rock[1], rock[2] > 1.5f ? 2f : 1f, 0.5f);
            }
        }
        if (t == r.start) {
            f.notice(r.rocks.length == 1 ? "Balance the boulder" : "Balance them all: gold ones weigh double", 0x9FE8FF);
            f.sound("block.wool.break", 0, 3, 0, 2f, 0.5f);
        }
        if (t > r.start && t < r.strike && t % 10 == 0) {
            float left = (r.strike - t) / (float) (r.strike - r.start);
            f.sound("block.stone.hit", 0, 0, 0, 3f, 0.5f + (1 - left));
            f.particle("CLOUD", 0, -0.5f, 0, 4, 1.5f);
        }
        if (t == r.strike - 14) f.sound("block.deepslate.break", 0, -1, 0, 4f, 0.5f);
        Frame.State ringState = f.bone(marker);
        if (t >= r.strike && t < r.strike + 14) ringState.at(r.x, 0.05f, r.z);
        else ringState.hide();
        if (t == r.strike) {
            f.sound("block.glass.break", 0, 0, 0, 4f, 0.5f);
            f.sound("entity.iron_golem.death", 0, 0, 0, 2f, 0.5f);
            for (int i = 0; i < 10; i++) {
                double a = Math.PI * 2 * i / 10;
                shatter(f, sin(a) * 6, 0.5f, cos(a) * 6);
            }
        }
        if (t >= r.strike && t < r.strike + 3) f.hit(Hit.outside(r.x, r.z, 1.6f, 0, 5));
    }

    @Override
    public Coach coach(int t, Actor me) {
        Round r = current(t);
        if (t < r.start + 4) return Coach.NONE;
        return Coach.run(r.x, r.z, "Stand opposite the weight");
    }
}
