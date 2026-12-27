package com.blockforge.chaoscraft.modes.freezingice.attacks.reflex;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

import static com.blockforge.chaoscraft.modes.freezingice.attacks.display.IceShapes.*;

/**
 * Great balls of ice hang on chains from one high gantry, each swinging to its own time. At the top of a
 * swing a ball turns to find you before it comes down through the middle again.
 */
final class IcePendulums extends Reflex {
    private static final float PIVOT = 13, CHAIN = 12, SWING = (float) Math.asin(7.0 / 12);

    private int[] first, half, known;
    private float[] plane, turning;
    private float radius;
    private int length;
    private Bone gantry;
    private Bone[] balls, chains;

    @Override
    protected float yard() {
        return 5.5f;
    }

    @Override
    protected void make() {
        int n = count("balls");
        int period = paced(stage.option("period"), 46);
        radius = clamp(1.1f * stage.size(), 0.8f, 1.5f);
        first = new int[n];
        half = new int[n];
        known = new int[n];
        plane = new float[n];
        turning = new float[n];
        for (int i = 0; i < n; i++) {
            half[i] = Math.round(period * (1 + 0.17f * i) / 2);
            first[i] = stage.warn() + i * half[0] / n;
            plane[i] = turning[i] = random(0, (float) (Math.PI * 2));
        }
        length = stage.warn() + Math.round(stage.option("seconds") * 20);

        gantry = bone();
        for (int s = -1; s <= 1; s += 2) {
            box(gantry, "spruce_log", s * 8.2f, PIVOT / 2, 0, 0.7f, PIVOT, 0.7f);
            beam(gantry, "spruce_log", s * 8.2f, PIVOT - 3, 0, s * 5.2f, PIVOT, 0, 0.45f);
        }
        beam(gantry, "spruce_log", -8.6f, PIVOT + 0.2f, 0, 8.6f, PIVOT + 0.2f, 0, 0.6f);
        box(gantry, "snow_block", 0, PIVOT + 0.6f, 0, 17, 0.24f, 0.8f);
        box(gantry, "iron_block", 0, PIVOT - 0.2f, 0, 1.0f, 0.4f, 1.0f);
        balls = new Bone[n];
        chains = new Bone[n];
        String[] skin = {"packed_ice", "blue_ice", "snow_block", "ice"};
        for (int i = 0; i < n; i++) {
            balls[i] = bone();
            orb(balls[i], skin[i], 0, 0, 0, 1.0f);
            for (int k = 0; k < 6; k++) {
                float x = k == 0 ? 1 : k == 1 ? -1 : 0, y = k == 2 ? 1 : k == 3 ? -1 : 0, z = k == 4 ? 1 : k == 5 ? -1 : 0;
                beam(balls[i], "light_blue_stained_glass", x * 0.8f, y * 0.8f, z * 0.8f, x * 1.35f, y * 1.35f,
                        z * 1.35f, 0.22f);
            }
            chains[i] = bone();
            bar(chains[i], "iron_block", 0.16f);
        }
    }

    @Override
    public int duration() {
        return length + 16;
    }

    /** How far along its plane ball i hangs, at tick t: out to seven blocks each way. */
    private float along(int i, int t) {
        float u = Math.max(0, t - first[i]) / (float) half[i];
        return CHAIN * sin(SWING * cos(Math.PI * u));
    }

    private float high(float along) {
        return PIVOT - (float) Math.sqrt(CHAIN * CHAIN - along * along);
    }

    /** The last top of swing at or before t, after which the plane is settled until the next. */
    private int top(int i, int t) {
        return first[i] + Math.floorDiv(t - first[i], half[i]) * half[i];
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        for (int i = 0; i < balls.length; i++) {
            // Beyond the next top of its swing nobody knows yet which way it will face
            if (t < first[i] || t > length || top(i, t) > known[i]) continue;
            float along = along(i, t), y = high(along);
            if (y - radius > 1.8f) continue;
            hits.add(new Hit.Circle(sin(turning[i]) * along, cos(turning[i]) * along, radius * 0.9f,
                    Math.max(0, y - radius), y + radius));
        }
        return hits;
    }

    @Override
    protected void pose(int t, Frame f) {
        float rise = smooth(t / 24f);
        f.bone(gantry).at(0, -15 * (1 - rise), 0);
        for (int i = 0; i < balls.length; i++) {
            int u = t - first[i];
            if (u >= 0 && u % half[i] == 0 && t < length) {
                // At the top: turn so that the way down leads through where you are
                Actor prey = stage.actors.get(i % stage.actors.size());
                float want = Math.hypot(prey.pos.x, prey.pos.z) < 0.4 ? turning[i] : heading(prey.pos.x, prey.pos.z);
                boolean hangsAhead = u / half[i] % 2 == 0;
                turning[i] = hangsAhead ? wrap(want + Math.PI) : want;
                known[i] = t;
                replan();
                f.sound("block.chain.place", 0, 6, 0, 4f, 0.5f + i * 0.2f);
            }
            // It swings round to its new line while still too high to hurt anyone
            float swing = wrap(turning[i] - plane[i]);
            plane[i] = u >= 0 && u % half[i] < 3 ? wrap(plane[i] + swing * 0.55f) : turning[i];
            float along = along(i, t), y = high(along);
            float x = sin(plane[i]) * along, z = cos(plane[i]) * along;
            float up = 10 * (1 - rise);
            f.bone(balls[i]).at(x, y + up, z).rotY(t * 0.05f + i).scale(radius);
            stretch(f, chains[i], 0, PIVOT - 0.3f + up, 0, x, y + up + radius * 0.9f, z);
            if (y < 2.6f && t % 2 == 0) f.particle("SNOWFLAKE", x, y, z, 6, radius * 0.6f);
            if (u >= 0 && u % half[i] == half[i] / 2 && t < length) {
                f.sound("entity.player.attack.sweep", 0, 2, 0, 3f, 0.5f + i * 0.15f);
                chill(f, 1, x, z, radius);
            }
            if (u >= 0 && u % half[i] < half[i] / 2 && t % 4 == 0 && t < length) {
                for (int k = -2; k <= 3; k++) {
                    float r = k * 1.6f * (u / half[i] % 2 == 0 ? -1 : 1);
                    f.dust(0x66CCFF, sin(turning[i]) * r, 0.1f, cos(turning[i]) * r, 1, 0.1f, 1.2f);
                }
            }
        }
    }
}
