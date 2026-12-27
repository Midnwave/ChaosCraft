package com.blockforge.chaoscraft.modes.bluemoon.attacks.reflex;

import com.blockforge.chaoscraft.api.rig.*;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

import static com.blockforge.chaoscraft.modes.bluemoon.attacks.display.MoonKit.*;

/**
 * A searing little moon circles a single obelisk, and whatever it can see it burns. Keep the stone
 * between you and it: creep round as it goes, turn when it turns, and sprint when it winks across.
 */
final class ObeliskShadow extends Snap {
    private static final float OZ = 2.2f, ORBIT = 9, HIGH = 4.6f, KEEP = 1.7f;
    /** How long it goes dark before shining from somewhere else. */
    private static final int DARK = 24;

    private float[] angle;
    private boolean[] dark;
    private float[] ghost;
    private Bone stone, moon, rays, spot, promise;
    private Bone shaft;

    @Override
    protected void build() {
        int active = beat(stage.option("active-ticks"), 100);
        float rate = clamp(stage.option("turn-speed") * (float) Math.sqrt(stage.speed()), 0.025f, 0.085f);
        int winks = Math.round(stage.option("winks"));
        int end = stage.warn() + active;
        angle = new float[end + 40];
        dark = new boolean[end + 40];
        ghost = new float[end + 40];
        List<Integer> at = new ArrayList<>();
        for (int i = 1; i <= winks; i++) at.add(stage.warn() + active * i / (winks + 1));
        float way = stage.random.nextBoolean() ? 1 : -1;
        // It rises to one side of you
        float a = PI + way * -1.4f, next = 0;
        int darkTill = 0, turn = stage.warn() + 40 + stage.random.nextInt(30);
        for (int t = 0; t < angle.length; t++) {
            if (at.contains(t)) {
                darkTill = t + DARK;
                next = a + (stage.random.nextBoolean() ? 1 : -1) * (1.8f + stage.random.nextFloat());
            }
            dark[t] = t < darkTill;
            ghost[t] = next;
            if (dark[t]) {
                if (t == darkTill - 1) {
                    a = next;
                    way = -way;
                }
            } else if (t >= stage.warn()) {
                if (t >= turn) {
                    way = -way;
                    turn = t + 34 + stage.random.nextInt(40);
                }
                a += way * rate;
            }
            angle[t] = a;
        }
        for (int t = stage.warn(); t < end; t++) {
            if (dark[t]) continue;
            int tick = t;
            sweep(tick + 1, tick, 1, null, u -> new Hit.Gaze(eye(tick), 0, OZ, 6));
        }
        float s = Math.max(0.8f, stage.size());
        shaft = bone();
        for (int k = 0; k < 5; k++) {
            shaft.add(box(k % 2 == 0 ? "polished_deepslate" : "deepslate_tiles", 0, 0.5f + k, 0, 1.3f * s, 1, 1.3f * s));
        }
        stone = bone();
        stone.add(box("blackstone", 0, 0.12f, 0, 1.9f * s, 0.24f, 1.9f * s));
        stone.add(box("gold_block", 0, 5.1f, 0, 1.45f * s, 0.2f, 1.45f * s));
        stone.add(box("polished_deepslate", 0, 5.45f, 0, 0.9f * s, 0.5f, 0.9f * s).rotY(PI / 4));
        stone.add(box("sea_lantern", 0, 5.9f, 0, 0.34f, 0.5f, 0.34f).rotY(PI / 4));
        for (int k = 0; k < 4; k++) {
            float b = k * PI / 2;
            stone.add(box("lapis_block", sin(b) * 0.66f * s, 2.2f, cos(b) * 0.66f * s, 0.18f, 1.4f, 0.1f).rotY(b));
        }
        moon = moon(bone(), "shroomlight", "sea_lantern", 0.8f, 0, 0, 0);
        rays = bone();
        for (int k = 0; k < 8; k++) {
            float b = TAU * k / 8;
            rays.add(box("white_stained_glass", sin(b) * 1.35f, cos(b) * 1.35f, 0, 0.14f, 0.7f, 0.1f).rotZ(-b));
        }
        spot = bone();
        ring(spot, "light_blue_stained_glass", 0.6f, 12, 0.12f, 0.04f, 0.04f);
        promise = orb(bone(), "gray_stained_glass", 0.7f, 0, 0, 0);
        rail(fence(0));
    }

    private Vector3f eye(int t) {
        float a = angle[Math.max(0, Math.min(angle.length - 1, t))];
        return new Vector3f(sin(a) * ORBIT, HIGH, OZ + cos(a) * ORBIT);
    }

    @Override
    public Fence fence(int t) {
        return Fence.ring(0, OZ, 1.0f, 4.2f);
    }

    @Override
    public boolean givesCover(Bone bone) {
        return bone == shaft;
    }

    @Override
    public int duration() {
        return angle.length - 30;
    }

    @Override
    public Coach coach(int t, Actor me) {
        int look = Math.max(0, Math.min(angle.length - 1, t + 2));
        float from = dark[look] ? ghost[look] : angle[look];
        float mine = heading(me.pos.x, me.pos.z - OZ);
        float to = mine + clamp(wrap(from + PI - mine), -0.5f, 0.5f);
        return Coach.run(sin(to) * KEEP, OZ + cos(to) * KEEP, "Into the shadow!");
    }

    @Override
    protected void play(int t, Frame f) {
        float up = smooth(t / 16f);
        float sink = -6 * (1 - up);
        on(f, shaft).at(0, sink, OZ);
        on(f, stone).at(0, sink, OZ);
        int at = Math.min(angle.length - 1, t);
        float a = angle[at];
        Vector3f eye = eye(at);
        boolean lit = t >= stage.warn() && !dark[at] && t < duration() - 10;
        if (!dark[at]) {
            on(f, moon).at(eye.x, eye.y + 4 * (1 - up), eye.z).rotY(a + PI);
            if (lit) on(f, rays).at(eye.x, eye.y, eye.z).rotY(a + PI).rotZ(t * 0.1);
        } else {
            on(f, promise).at(sin(ghost[at]) * ORBIT, HIGH, OZ + cos(ghost[at]) * ORBIT).scale(1 + sin(t * 0.9) * 0.15f);
            if (t % 3 == 0) {
                dustLine(f, SILVER, sin(ghost[at]) * 8, 3.8f, OZ + cos(ghost[at]) * 8, sin(ghost[at]) * 4, 1.6f, OZ + cos(ghost[at]) * 4, 10);
            }
        }
        if (t > 0 && dark[at] && !dark[at - 1]) f.sound("block.beacon.deactivate", eye.x, 3, eye.z, 4, 1.4f);
        if (t > 0 && !dark[at] && dark[at - 1]) f.sound("block.beacon.activate", eye.x, 3, eye.z, 4, 1.6f);
        // The shadow to stand in, marked on the floor
        float shade = (dark[at] ? ghost[at] : a) + PI;
        on(f, spot).at(sin(shade) * KEEP, 0, OZ + cos(shade) * KEEP);
        if (lit && t % 2 == 0) {
            for (int k = -2; k <= 2; k++) {
                float b = a + k * 0.14f;
                dustLine(f, GOLD, sin(a) * (ORBIT - 1), HIGH - 0.4f, OZ + cos(a) * (ORBIT - 1), sin(b) * 2.4f, 0.2f, OZ + cos(b) * 2.4f, 6);
            }
        }
        if (lit && t % 11 == 0) f.sound("block.conduit.ambient", eye.x * 0.4f, 2, eye.z * 0.4f, 2.5f, 1.6f);
    }
}
