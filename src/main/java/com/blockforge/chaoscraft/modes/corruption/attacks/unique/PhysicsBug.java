package com.blockforge.chaoscraft.modes.corruption.attacks.unique;

import com.blockforge.chaoscraft.api.rig.*;

/**
 * Collision breaks: the floor flings everyone into the air, and only some squares load before they come
 * down. Steer onto a loaded one in mid air. A square that glows green is patched and cures a stack.
 */
public class PhysicsBug extends DodgeScript {
    private static final int N = 5;
    private static final float CELL = 2.6f;
    private static final float HALF = N * CELL / 2;
    private static final int AIR = 22;

    private int bounces, loaded, rest;
    private int[] tile = new int[N * N];
    private boolean dealt, cured;
    private Bone[] solid, gone, patched;

    @Override
    protected void build() {
        bounces = Math.round(stage.option("bounces"));
        loaded = Math.round(stage.option("loaded-squares"));
        rest = Math.max(14, Math.round(stage.option("rest-ticks") / stage.speed()));
        solid = new Bone[N * N];
        gone = new Bone[N * N];
        patched = new Bone[N * N];
        for (int i = 0; i < N * N; i++) {
            float x = x(i), z = z(i);
            solid[i] = bone();
            solid[i].add(Sys.box("grass_block", x, 0.02f, z, CELL - 0.2f, 0.12f, CELL - 0.2f));
            gone[i] = bone();
            float h = (CELL - 0.2f) / 2;
            for (int k = 0; k < 4; k++) {
                int a = k & 1, b = k >> 1;
                gone[i].add(Sys.box((a + b) % 2 == 0 ? "magenta_concrete" : "black_concrete",
                        x + (a * 2 - 1) * h / 2, 0.02f, z + (b * 2 - 1) * h / 2, h, 0.08f, h));
            }
            patched[i] = bone();
            patched[i].add(Sys.box("emerald_block", x, 0.03f, z, CELL - 0.2f, 0.14f, CELL - 0.2f));
            patched[i].add(Sys.box("sea_lantern", x, 0.12f, z, 0.4f, 0.06f, 0.4f));
            tile[i] = 1;
        }
        Bone border = bone();
        Sys.border(border, Fence.box(0, 0, HALF, HALF));
        boundary(border);
    }

    private static float x(int i) {
        return (i % N - (N - 1) / 2f) * CELL;
    }

    private static float z(int i) {
        return (i / N - (N - 1) / 2f) * CELL;
    }

    private static int cell(float x, float z) {
        int cx = Math.max(0, Math.min(N - 1, (int) Math.floor((x + HALF) / CELL)));
        int cz = Math.max(0, Math.min(N - 1, (int) Math.floor((z + HALF) / CELL)));
        return cx + cz * N;
    }

    private int period() {
        return AIR + rest + 8;
    }

    private int launch(int k) {
        return stage.warn() + k * period();
    }

    @Override
    public int duration() {
        return launch(bounces) + 8;
    }

    @Override
    public Fence fence(int t) {
        // Inside the squares' own reach, so there is no dry strip round the edge
        return Fence.box(0, 0, HALF - 0.6f, HALF - 0.6f);
    }

    /** Which squares will load: never the one you leave from, always one beside it. */
    private void deal() {
        int under = cell(stage.target.pos.x, stage.target.pos.z);
        int ux = under % N, uz = under / N;
        java.util.List<Integer> beside = new java.util.ArrayList<>();
        for (int s = 0; s < 4; s++) {
            int x = ux + (s == 0 ? 1 : s == 1 ? -1 : 0), z = uz + (s == 2 ? 1 : s == 3 ? -1 : 0);
            if (x >= 0 && x < N && z >= 0 && z < N) beside.add(x + z * N);
        }
        java.util.Arrays.fill(tile, 0);
        tile[beside.get(stage.random.nextInt(beside.size()))] = 1;
        for (int n = 1, tries = 0; n < loaded && tries < 200; tries++) {
            int i = stage.random.nextInt(N * N);
            if (i != under && tile[i] == 0) {
                tile[i] = 1;
                n++;
            }
        }
        for (int tries = 0; tries < 60; tries++) {
            int i = stage.random.nextInt(N * N);
            if (i != under && tile[i] == 1 && !beside.contains(i)) {
                tile[i] = 2;
                break;
            }
        }
    }

    @Override
    protected void frame(int t, Frame f) {
        int k = t < stage.warn() - 1 ? -1 : (t - stage.warn() + 1) / period();
        int into = k < 0 ? -1 : t - launch(k);
        if (k >= 0 && k < bounces) {
            if (into == -1) {
                deal();
                dealt = true;
                cured = false;
            }
            if (into == 0) {
                f.push(0, 0, 30, 0, 0.8f, 0);
                f.sound("block.slime_block.fall", 0, 0, 0, 4f, 0.5f);
                f.sound("block.piston.extend", 0, 0, 0, 3f, 0.6f);
                f.particle("POOF", 0, 0.4f, 0, 60, 4f);
                f.notice("COLLISION ERROR: land on a loaded square", Sys.VIRUS);
            }
            if (into >= 12 && into < AIR + rest) {
                for (int i = 0; i < N * N; i++) {
                    if (tile[i] == 0) f.hit(new Hit.Rect(x(i), z(i), CELL / 2 - 0.3f, CELL / 2 - 0.3f, 0, -1, 0.3f));
                }
            }
            if (into == AIR && !cured) {
                for (Actor actor : stage.actors) {
                    if (actor.distanceXZ(0, 0) < HALF * 1.5f && tile[cell(actor.pos.x, actor.pos.z)] == 2) {
                        stage.release(actor);
                        Sys.ding(f, actor.pos.x, 1, actor.pos.z);
                        cured = true;
                    }
                }
            }
        }
        boolean broken = dealt && k >= 0 && k < bounces && into >= 0 && into < AIR + rest;
        float up = smooth(t / 12f);
        for (int i = 0; i < N * N; i++) {
            int now = broken ? tile[i] : 1;
            Bone shown = now == 0 ? gone[i] : now == 2 ? patched[i] : solid[i];
            Sys.hide(f, solid[i], gone[i], patched[i]);
            float lift = broken && now == 0 ? -0.06f : 0;
            if (k >= 0 && into >= -10 && into < 0 && k < bounces) lift = 0.08f * sin(t * 2 + i);
            Sys.pose(f, shown).at(0, lift - 0.4f * (1 - up), 0);
            if (broken && now == 0 && t % 10 == i % 10) f.particle("REVERSE_PORTAL", x(i), 0.3f, z(i), 3, 0.8f);
        }
        if (k >= 0 && k < bounces && into == -10) f.sound("block.note_block.bit", 0, 1, 0, 3f, 0.5f);
        if (t == 2) f.sound("block.beacon.ambient", 0, 1, 0, 3f, 0.6f);
    }

    @Override
    public Coach coach(int t, Actor me) {
        if (t < stage.warn()) return Coach.NONE;
        int k = (t - stage.warn()) / period();
        int into = t - launch(k);
        if (k >= bounces || into >= AIR + rest) return Coach.NONE;
        float best = 1000;
        int pick = -1;
        for (int i = 0; i < N * N; i++) {
            if (tile[i] == 0) continue;
            float d = me.distanceXZ(x(i), z(i));
            if (d < best) {
                best = d;
                pick = i;
            }
        }
        return pick < 0 ? Coach.NONE : Coach.run(x(pick), z(pick), "Onto a loaded square");
    }
}
