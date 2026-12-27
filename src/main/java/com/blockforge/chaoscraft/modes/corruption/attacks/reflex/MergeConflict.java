package com.blockforge.chaoscraft.modes.corruption.attacks.reflex;

import com.blockforge.chaoscraft.api.rig.*;

/**
 * Two walls of code cross the yard from opposite sides, each with two slots in it. Only one slot is in
 * the same place on both: find it before they meet, or thread them one after the other.
 */
public class MergeConflict extends Quick {
    private static final float FROM = 8, END = 5.8f;

    private int rounds, length;
    private float pace, notch;
    private int[] start;
    /** The slots of each wall, lowest first: round, side, slot. */
    private float[][][] slots;
    private Bone[][][] pieces;
    private Bone[][][] posts;

    @Override
    protected void build() {
        rounds = Math.round(stage.option("conflicts"));
        notch = stage.option("notch-blocks") * stage.size();
        pace = Math.max(0.16f, Math.min(0.34f, stage.option("wall-speed") * stage.speed()));
        int period = Math.max(50, Math.round(60 / stage.speed()));
        start = new int[rounds];
        slots = new float[rounds][2][2];
        float last = 0;
        for (int r = 0; r < rounds; r++) {
            start[r] = stage.warn() + r * period;
            float shared;
            do shared = (stage.random.nextFloat() - 0.5f) * 5.6f;
            while (Math.abs(shared - last) < 1.8f);
            last = shared;
            float left = other(shared, shared, 2.9f), right = other(shared, left, 2.9f);
            slots[r][0] = new float[]{Math.min(shared, left), Math.max(shared, left)};
            slots[r][1] = new float[]{Math.min(shared, right), Math.max(shared, right)};
            for (int t = start[r]; t < start[r] + travel(); t++) {
                for (int s = 0; s < 2; s++) {
                    float x = x(r, s, t);
                    for (float[] run : solid(r, s)) {
                        plan(t, 1, new Hit.Lane(x, run[0], x, run[1], 0.7f, 0, FULL));
                    }
                }
            }
        }
        length = start[rounds - 1] + travel() + 14;

        pieces = new Bone[rounds][2][3];
        posts = new Bone[rounds][2][4];
        for (int r = 0; r < rounds; r++) {
            for (int s = 0; s < 2; s++) {
                String main = s == 0 ? "lime_concrete" : "red_concrete", light = s == 0 ? "lime_stained_glass" : "red_stained_glass";
                for (int k = 0; k < 3; k++) {
                    pieces[r][s][k] = make(box(light, 0, 1.2f, 0.5f, 0.4f, 2.4f, 1), box(main, 0, 0.15f, 0.5f, 0.55f, 0.3f, 1),
                            box(main, 0, 1.3f, 0.5f, 0.5f, 0.3f, 1), box(main, 0, 2.45f, 0.5f, 0.55f, 0.3f, 1));
                }
                for (int k = 0; k < 4; k++) {
                    posts[r][s][k] = make(box("sea_lantern", 0, 1.35f, 0, 0.6f, 2.7f, 0.16f));
                }
            }
        }
        yard(Fence.box(0, 0, 5, 4));
    }

    /** A second slot well away from the shared one and from the other wall's. */
    private float other(float shared, float avoid, float least) {
        float z = shared > 0 ? shared - 3.4f : shared + 3.4f;
        for (int tries = 0; tries < 60; tries++) {
            float c = (stage.random.nextFloat() - 0.5f) * 7;
            if (Math.abs(c - shared) >= least && (avoid == shared || Math.abs(c - avoid) >= 1.6f)) return c;
        }
        return z;
    }

    /** The stretches of a wall that are there, as {from z, to z} of the lane that hurts. */
    private float[][] solid(int r, int s) {
        float gap = notch / 2 + 0.35f;
        float a = slots[r][s][0], b = slots[r][s][1];
        float[][] all = {{-END, a - gap}, {a + gap, b - gap}, {b + gap, END}};
        return java.util.Arrays.stream(all).filter(run -> run[1] > run[0]).toArray(float[][]::new);
    }

    private int travel() {
        return (int) Math.ceil(FROM * 2 / pace);
    }

    private float x(int r, int s, int t) {
        float way = s == 0 ? 1 : -1;
        return way * (-FROM + pace * (t - start[r]));
    }

    @Override
    public int duration() {
        return length;
    }

    @Override
    protected void paint(int t, Frame f) {
        for (int r = 0; r < rounds; r++) {
            for (int s = 0; s < 2; s++) {
                if (t < start[r] - 14 || t >= start[r] + travel()) {
                    hide(f, pieces[r][s]);
                    hide(f, posts[r][s]);
                    continue;
                }
                float y = -3 * (1 - smooth((t - start[r] + 14) / 12f));
                float x = x(r, s, Math.max(t, start[r]));
                float[][] runs = solid(r, s);
                for (int k = 0; k < 3; k++) {
                    if (k >= runs.length) {
                        f.bone(pieces[r][s][k]).hide();
                        continue;
                    }
                    // The blocks reach a little past the lane, up to the edge of the slot
                    float from = runs[k][0] - (runs[k][0] > -END ? 0.35f : 0);
                    float to = runs[k][1] + (runs[k][1] < END ? 0.35f : 0);
                    pose(f, pieces[r][s][k]).at(x, y, from).scale(1, 1, to - from);
                }
                for (int k = 0; k < 4; k++) {
                    float z = slots[r][s][k / 2] + (k % 2 == 0 ? -notch / 2 : notch / 2);
                    pose(f, posts[r][s][k]).at(x, y, z);
                }
                if (t % 4 == 0 && t >= start[r]) {
                    for (float c : slots[r][s]) f.dust(s == 0 ? 0x40FF90 : 0xFF3050, x, 0.15f, c, 3, 0.3f, 1.3f);
                }
            }
            if (t == start[r]) {
                f.sound("entity.illusioner.mirror_move", 0, 1, 0, 2.5f, 0.6f);
                f.notice("MERGE CONFLICT", 0xFF3050);
            }
            if (t > start[r] && t < start[r] + travel() && t % 10 == 0) {
                f.sound("block.piston.extend", x(r, 0, t), 1, 0, 0.8f, 0.7f);
            }
            if (t == start[r] + travel() / 2) {
                f.sound("block.anvil.land", 0, 1, 0, 1.2f, 0.8f);
                for (int k = 0; k < 8; k++) f.particle("ELECTRIC_SPARK", 0, 1.5f, -3.5f + k, 6, 0.3f);
            }
        }
    }

    @Override
    public int immunityTicks() {
        return 16;
    }
}
