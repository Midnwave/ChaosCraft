package com.blockforge.chaoscraft.modes.chain.attacks.reflex;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

/**
 * Two halves of a giant pillory clap together at neck height from a new side each time. Duck as they meet.
 * Between claps a crate of nails drops on you, and someone still crouching cannot get out from under it.
 */
public class ClappingPillory extends Reflex {
    private static final float OUT = 5.5f, MEET = 0.3f, LONG = 4.5f;

    private int slam, fall;
    private int[] starts, wind, crateAt;
    private float[] angle;
    private float[][] at, crate;
    private Bone near, far, box;

    @Override
    protected void build() {
        int claps = Math.round(stage.option("claps"));
        boolean crates = stage.option("crates") >= 0.5f;
        slam = beat(8, 7);
        fall = beat(18, 16);
        starts = new int[claps];
        wind = new int[claps];
        crateAt = new int[claps];
        angle = new float[claps];
        at = new float[claps][];
        crate = new float[claps][];
        int when = stage.warn();
        for (int i = 0; i < claps; i++) {
            starts[i] = when;
            wind[i] = beat(12 + stage.random.nextInt(13), 10);
            angle[i] = (float) (stage.random.nextDouble() * Math.PI);
            int closed = when + wind[i] + slam;
            boolean drop = crates && i < claps - 1;
            crateAt[i] = drop ? closed + 6 : -1;
            when = drop ? closed + 6 + fall + 6 : closed + beat(10, 9);
        }
        near = board(1);
        far = board(-1);
        box = bone();
        Gear.box(box, "spruce_planks", 0, 0.75f, 0, 1.5f, 1.1f, 1.5f);
        Gear.box(box, "iron_block", 0, 1.35f, 0, 1.6f, 0.14f, 1.6f);
        Gear.box(box, "iron_block", 0, 0.75f, 0, 1.56f, 0.14f, 1.56f);
        for (int i = -1; i <= 1; i++) {
            for (int k = -1; k <= 1; k++) Gear.stake(box, i * 0.5f, k * 0.5f, 0.2f);
        }
    }

    /** One half of the pillory: planks with three half-holes, iron straps and a padlock. */
    private Bone board(int side) {
        Bone board = bone();
        float inward = -side * 0.24f;
        Gear.box(board, "dark_oak_planks", 0, 1.98f, 0, LONG * 2, 0.85f, 0.45f);
        for (int i = -1; i <= 1; i++) {
            Gear.box(board, "black_concrete", i * 1.7f, 1.68f, inward, 0.55f, 0.3f, 0.06f);
            Gear.box(board, "black_concrete", i * 1.7f, 1.68f, inward, 0.4f, 0.4f, 0.07f).rotZ(Math.PI / 4);
        }
        for (float s : new float[]{-LONG + 0.3f, -0.85f, 0.85f, LONG - 0.3f}) {
            Gear.box(board, "iron_block", s, 1.98f, 0, 0.16f, 0.95f, 0.52f);
        }
        Gear.box(board, "gold_block", LONG + 0.1f, 1.8f, 0, 0.35f, 0.4f, 0.25f);
        for (float s : new float[]{-LONG + 0.5f, LONG - 0.5f}) Gear.chain(board, s, 2.4f, 0, s, 5.5f, 0, 0.16f);
        return board;
    }

    @Override
    public int duration() {
        int last = starts.length - 1;
        return starts[last] + wind[last] + slam + 16;
    }

    private float gap(int i, int t) {
        int go = starts[i] + wind[i];
        if (t < go) return OUT;
        float u = clamp01((t - go) / (float) slam);
        return lerp(OUT, MEET, u * u);
    }

    private Hit lane(int i, int side, float d, float width) {
        float nx = sin(angle[i]) * d * side, nz = cos(angle[i]) * d * side;
        float px = cos(angle[i]) * LONG, pz = -sin(angle[i]) * LONG;
        float cx = at[i][0] + nx, cz = at[i][1] + nz;
        return new Hit.Lane(cx - px, cz - pz, cx + px, cz + pz, width, 1.55f, 2.4f);
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        for (int i = 0; i < starts.length; i++) {
            int go = starts[i] + wind[i];
            if (at[i] != null && t >= go && t < go + slam + 3) {
                hits.add(lane(i, 1, gap(i, t), 0.5f));
                hits.add(lane(i, -1, gap(i, t), 0.5f));
            }
            if (crate[i] != null && t >= crateAt[i] + fall && t < crateAt[i] + fall + 3) {
                hits.add(new Hit.Circle(crate[i][0], crate[i][1], 1.1f, 0, 2.6f));
            }
        }
        return hits;
    }

    @Override
    protected void show(int t, Frame f) {
        blank(f);
        for (int i = 0; i < starts.length; i++) {
            int go = starts[i] + wind[i];
            if (t == starts[i]) {
                at[i] = ahead(wind[i] + slam + 1);
                replan();
                f.sound("block.wooden_door.open", at[i][0], 2, at[i][1], 3f, 0.5f);
            }
            if (i < crateAt.length && t == crateAt[i]) {
                crate[i] = ahead(fall + 1);
                replan();
                f.sound("block.chain.break", crate[i][0], 5, crate[i][1], 2.5f, 0.8f);
            }
            if (at[i] != null && t >= starts[i] && t < go + slam + 6) boards(t, f, i, go);
            if (crate[i] != null && t >= crateAt[i] && t < crateAt[i] + fall + 5) {
                float u = clamp01((t - crateAt[i]) / (float) fall);
                put(f, box, crate[i][0], 9 * (1 - u * u), crate[i][1]).rotY(t * 0.05);
                mark(f, t, new Hit.Circle(crate[i][0], crate[i][1], 1.1f, 0, 2.6f), 0xFF3020);
                if (t == crateAt[i] + fall) {
                    f.sound("block.anvil.land", crate[i][0], 0.3f, crate[i][1], 2.5f, 0.7f);
                    f.particle("POOF", crate[i][0], 0.3f, crate[i][1], 20, 0.7f);
                }
            }
        }
    }

    private void boards(int t, Frame f, int i, int go) {
        // Once shut they hang a moment, then swing back up and away
        float open = smooth((t - go - slam - 3) / 3f);
        float d = gap(i, t) + open * 2;
        float shake = t < go ? 0.07f * sin(t * 2.2) : 0;
        float nx = sin(angle[i]), nz = cos(angle[i]);
        put(f, near, at[i][0] + nx * (d + shake), open * 3, at[i][1] + nz * (d + shake)).rotY(angle[i]);
        put(f, far, at[i][0] - nx * (d + shake), open * 3, at[i][1] - nz * (d + shake)).rotY(angle[i]);
        if (t < go + slam) {
            mark(f, t, lane(i, 1, MEET, 0.5f), 0xAA44FF);
            if (t % 3 == 0) f.dust(0xAA44FF, at[i][0], 1.95f, at[i][1], 6, 0.6f, 1.1f);
        }
        if (t < go && t % 4 == 0) f.sound("block.chain.step", at[i][0], 3, at[i][1], 2f, 0.6f);
        if (t == go) f.sound("entity.player.attack.sweep", at[i][0], 2, at[i][1], 3f, 0.5f);
        if (t == go + slam) {
            f.sound("block.wooden_door.close", at[i][0], 2, at[i][1], 3f, 0.4f);
            f.sound("item.shield.block", at[i][0], 2, at[i][1], 3f, 0.6f);
            f.particle("CRIT", at[i][0], 2, at[i][1], 30, 1.2f);
        }
    }

    @Override
    public int immunityTicks() {
        return 10;
    }
}
