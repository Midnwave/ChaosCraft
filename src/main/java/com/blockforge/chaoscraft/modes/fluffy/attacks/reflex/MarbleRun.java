package com.blockforge.chaoscraft.modes.fluffy.attacks.reflex;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.fluffy.attacks.dodge.FluffyShapes;

import java.util.ArrayList;
import java.util.List;

/**
 * Marbles fired into the yard that ricochet off its edge. Big ones you get out of the way of, little ones
 * you hop, and each one comes back.
 */
final class MarbleRun extends Reflex {
    private static final String[] GLASS = {"light_blue_stained_glass", "red_stained_glass", "lime_stained_glass",
            "yellow_stained_glass", "magenta_stained_glass"};
    private static final String[] CORE = {"blue_concrete", "red_concrete", "lime_concrete", "yellow_concrete",
            "magenta_concrete"};

    private Bone[] big, little;
    private int marbles, gap, lead, bounces;
    private float roll;
    private float[][][] paths;
    private int[] locked;

    @Override
    protected float yard() {
        return sized(6);
    }

    @Override
    protected void make() {
        marbles = Math.round(stage.option("marbles"));
        gap = Math.max(20, beat(stage.option("every")));
        lead = Math.max(14, beat(16));
        bounces = Math.round(stage.option("bounces"));
        roll = Math.max(0.24f, Math.min(0.6f, stage.option("roll") * stage.speed()));
        paths = new float[marbles][][];
        locked = new int[marbles];
        int longest = (int) ((bounces + 1) * (2 * yard() + 1) / roll) + 4;
        end = stage.warn() + (marbles - 1) * gap + lead + Math.min(longest, 140) + 8;
        big = new Bone[marbles];
        little = new Bone[marbles];
        for (int i = 0; i < marbles; i++) {
            boolean small = i % 2 == 1;
            float r = radius(i);
            Bone marble = bone();
            FluffyShapes.ball(marble, GLASS[i % GLASS.length], 0, 0, 0, r);
            FluffyShapes.add(marble, CORE[i % CORE.length], 0, 0, 0, r * 0.9f, r * 0.3f, r * 0.3f);
            FluffyShapes.add(marble, "white_concrete", 0, 0, 0, r * 0.3f, r * 0.9f, r * 0.3f);
            if (small) little[i] = marble;
            else big[i] = marble;
        }
    }

    private float radius(int i) {
        return (i % 2 == 1 ? 0.55f : 1.0f) * Math.min(1.3f, size);
    }

    /** Where it rolls, tick by tick, bouncing off the edge until it runs out of bounces and drops off. */
    private float[][] route(float x, float z, float way, float r) {
        List<float[]> route = new ArrayList<>();
        float vx = sin(way) * roll, vz = cos(way) * roll, wall = yard() - r;
        int left = bounces;
        for (int s = 0; s < 140; s++) {
            x += vx;
            z += vz;
            float out = (float) Math.hypot(x, z);
            if (out > wall && vx * x + vz * z > 0) {
                if (left > 0) {
                    float nx = x / out, nz = z / out, dot = vx * nx + vz * nz;
                    vx -= 2 * dot * nx;
                    vz -= 2 * dot * nz;
                    left--;
                } else if (out > yard() + 1) {
                    break;
                }
            }
            route.add(new float[]{x, z});
        }
        return route.toArray(float[][]::new);
    }

    private void lock(int i) {
        float r = radius(i);
        float[] prey = leading(stage.target, lead, 0.3f);
        float[] start = null;
        for (int tries = 0; tries < 12 && start == null; tries++) {
            float a = stage.random.nextFloat() * (float) Math.PI * 2;
            float x = sin(a) * (yard() - r), z = cos(a) * (yard() - r);
            if (Math.hypot(x - prey[0], z - prey[1]) >= 4) start = new float[]{x, z};
        }
        if (start == null) start = new float[]{-prey[0], -prey[1] - 0.1f};
        float[][] route = route(start[0], start[1], heading(prey[0] - start[0], prey[1] - start[1]), r);
        float[][] path = new float[route.length + 1][];
        path[0] = start;
        System.arraycopy(route, 0, path, 1, route.length);
        paths[i] = path;
        locked[i] = stage.warn() + i * gap;
        int go = locked[i] + lead;
        float top = i % 2 == 1 ? 0.55f : 2.6f;
        plan(go, go + path.length - 1, t -> {
            float[] p = path[Math.min(path.length - 1, t - go + 1)];
            return Math.hypot(p[0], p[1]) > yard() + 0.3f ? null : new Hit.Circle(p[0], p[1], r, 0, top);
        });
    }

    @Override
    protected void play(int t, Frame f) {
        if (t == 4) f.notice("Marbles! Dodge the big ones, hop the little ones. They bounce!", 0x66D0FF);
        for (int i = 0; i < marbles; i++) {
            if (t == stage.warn() + i * gap) lock(i);
            Bone marble = i % 2 == 1 ? little[i] : big[i];
            Frame.State state = f.bone(marble).hide();
            float[][] path = paths[i];
            if (path == null) continue;
            int s = t - locked[i] - lead;
            float r = radius(i);
            if (s >= path.length + 8) continue;
            state.visible = true;
            int at = Math.max(0, Math.min(path.length - 1, s + 1));
            float x = path[at][0], z = path[at][1];
            float way = at + 1 < path.length ? heading(path[at + 1][0] - x, path[at + 1][1] - z)
                    : heading(x - path[at - 1][0], z - path[at - 1][1]);
            float drop = s >= path.length - 1 ? (s - path.length + 2) * 0.5f : 0;
            float shake = s < 0 ? sin(t * 2.3) * 0.1f : 0;
            state.at(x + shake, r - drop, z).rotY(way).rotX(Math.max(0, s) * roll / r);
            int tint = i % 2 == 1 ? 0xFF5050 : 0x40A0FF;
            if (s < 0) {
                if (s == -lead) {
                    f.sound("block.amethyst_block.hit", x, 1, z, 4f, i % 2 == 1 ? 1.8f : 0.8f);
                    f.notice(i % 2 == 1 ? "Little one: HOP" : "Big one: MOVE", tint);
                }
                if (t % 3 == 0) {
                    for (int n = 1; n < path.length && n * roll < yard() * 2.2f; n += 2) {
                        f.dust(tint, path[n][0], 0.15f, path[n][1], 1, 0, i % 2 == 1 ? 1.1f : 2.0f);
                    }
                }
                continue;
            }
            if (s % 5 == 0 && s < path.length) f.sound("block.glass.step", x, 0.5f, z, 2.5f, i % 2 == 1 ? 1.7f : 0.7f);
            if (s > 0 && at + 1 < path.length && at > 1) {
                float before = heading(x - path[at - 1][0], z - path[at - 1][1]);
                if (Math.abs(wrap(way - before)) > 0.3) {
                    f.sound("block.amethyst_block.chime", x, 1, z, 4f, 1.5f);
                    f.particle("CRIT", x, r, z, 14, 0.4f);
                }
            }
        }
    }

    @Override
    public Coach coach(int t, Actor me) {
        return rehearse(t, me);
    }
}
