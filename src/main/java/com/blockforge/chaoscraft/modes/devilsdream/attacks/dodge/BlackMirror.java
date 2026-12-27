package com.blockforge.chaoscraft.modes.devilsdream.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * A tall black mirror shows which squares of the floor will burn, but a mirror has left and right the
 * wrong way round. Once it cracks it has front and back wrong as well. The floor only warns you at the
 * very last moment.
 */
final class BlackMirror extends DreamScript {
    private static final float TILE = 3;
    private static final float MIRROR_Z = 7.2f;

    private final Bone[] tiles = new Bone[9];
    private final Bone[] shown = new Bone[9];
    private final Bone[] flames = new Bone[9];
    private Bone frame, crack;
    private int rounds, first;
    private boolean[][] burns;
    private int[] goal;

    @Override
    protected int lead() {
        return 10;
    }

    @Override
    protected void build() {
        rounds = Math.round(stage.option("rounds"));
        first = stage.warn();
        burns = new boolean[rounds][];
        goal = new int[rounds];
        for (int i = 0; i < 9; i++) {
            tiles[i] = bone();
            Dream.box(tiles[i], (i % 2 == 0) ? "polished_blackstone" : "blackstone", 0, 0.02f, 0, 2.85f, 0.06f, 2.85f);
            shown[i] = bone();
            Dream.box(shown[i], "redstone_block", 0, 0, 0, 1.15f, 1.15f, 0.12f);
            Dream.box(shown[i], "orange_concrete", 0, 0, -0.08f, 0.55f, 0.75f, 0.06f);
            flames[i] = bone();
            for (int k = 0; k < 5; k++) {
                float x = k == 4 ? 0 : (k % 2 == 0 ? -0.8f : 0.8f);
                float z = k == 4 ? 0 : (k / 2 == 0 ? -0.8f : 0.8f);
                flames[i].add(Dream.part("orange_stained_glass", x, 1.0f, z, 0.7f, k == 4 ? 2.2f : 1.6f, 0.7f).rotY(PI / 4));
                Dream.box(flames[i], "shroomlight", x, 0.45f, z, 0.3f, 0.9f, 0.3f);
            }
        }
        frame = bone();
        Dream.box(frame, "black_concrete", 0, 3.3f, 0.3f, 5.0f, 5.0f, 0.2f);
        for (int side = -1; side <= 1; side += 2) {
            Dream.box(frame, "gilded_blackstone", side * 2.75f, 3.3f, 0.2f, 0.5f, 5.6f, 0.5f);
            Dream.box(frame, "gold_block", side * 2.75f, 6.3f, 0.2f, 0.7f, 0.7f, 0.7f);
            Dream.box(frame, "polished_blackstone_bricks", side * 2.4f, 0.35f, 0.2f, 0.6f, 0.7f, 1.2f);
        }
        Dream.box(frame, "gilded_blackstone", 0, 5.95f, 0.2f, 5.6f, 0.4f, 0.5f);
        Dream.box(frame, "gilded_blackstone", 0, 0.65f, 0.2f, 5.6f, 0.4f, 0.5f);
        Dream.skull(frame, 0, 6.7f, 0.1f, 1.0f);
        crack = bone();
        Dream.beam(crack, "white_stained_glass", -2.3f, 5.5f, 0, -0.4f, 3.6f, 0, 0.12f);
        Dream.beam(crack, "white_stained_glass", -0.4f, 3.6f, 0, 0.3f, 3.9f, 0, 0.1f);
        Dream.beam(crack, "white_stained_glass", -0.4f, 3.6f, 0, 0.1f, 2.0f, 0, 0.12f);
        Dream.beam(crack, "white_stained_glass", 0.1f, 2.0f, 0, 2.2f, 1.0f, 0, 0.1f);
        // A shade inside the outer squares, so nobody pressed to the edge is out of their reach
        hold(Fence.box(0, 0, 1.5f * TILE - 0.3f, 1.5f * TILE - 0.3f));
    }

    private int readTicks() {
        return Math.max(32, ticks(40));
    }

    private int startOf(int round) {
        return Math.max(4, first - readTicks()) + round * (readTicks() + 16 + rest());
    }

    private int burnAt(int round) {
        return startOf(round) + readTicks();
    }

    private boolean cracked(int round) {
        return round >= rounds - 2 && round > 0;
    }

    @Override
    public int duration() {
        return startOf(rounds) + 10;
    }

    /** Tile 0..8 by column (x) and row (z). */
    private static float[] centre(int tile) {
        return new float[]{(tile % 3 - 1) * TILE, (tile / 3 - 1) * TILE};
    }

    private static int tileAt(float x, float z) {
        int column = Math.max(0, Math.min(2, Math.round(x / TILE) + 1));
        int row = Math.max(0, Math.min(2, Math.round(z / TILE) + 1));
        return row * 3 + column;
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>(6);
        for (int i = 0; i < rounds; i++) {
            int into = t - burnAt(i);
            if (burns[i] == null || into < 0 || into >= 5) continue;
            for (int tile = 0; tile < 9; tile++) {
                if (!burns[i][tile]) continue;
                float[] c = centre(tile);
                hits.add(new Hit.Rect(c[0], c[1], 1.45f, 1.45f, 0, 0, 2.4f));
            }
        }
        return hits;
    }

    /** Your own square always burns; a square beside it never does. */
    private void deal(int round) {
        int mine = tileAt(stage.target.pos.x, stage.target.pos.z);
        List<Integer> beside = new ArrayList<>();
        for (int tile = 0; tile < 9; tile++) {
            if (Math.abs(tile % 3 - mine % 3) + Math.abs(tile / 3 - mine / 3) == 1) beside.add(tile);
        }
        int safe = beside.get(stage.random.nextInt(beside.size()));
        List<Integer> rest = new ArrayList<>();
        for (int tile = 0; tile < 9; tile++) if (tile != mine && tile != safe) rest.add(tile);
        Collections.shuffle(rest, stage.random);
        burns[round] = new boolean[9];
        burns[round][mine] = true;
        for (int i = 0; i < 5; i++) burns[round][rest.get(i)] = true;
        goal[round] = safe;
        replan();
    }

    @Override
    protected void show(int t, Frame f) {
        int round = 0;
        while (round + 1 < rounds && t >= startOf(round + 1)) round++;
        if (t == startOf(round)) deal(round);
        float rise = smooth(t / 14f);
        put(f, frame, 0, -7 * (1 - rise), MIRROR_Z);
        Frame.State split = put(f, crack, 0, 0, MIRROR_Z - 0.05f);
        if (!cracked(round) || t < startOf(round)) split.hide();
        int into = t - burnAt(round);
        boolean dealt = burns[round] != null && t >= startOf(round);
        for (int tile = 0; tile < 9; tile++) {
            float[] c = centre(tile);
            put(f, tiles[tile], c[0], -0.1f * (1 - rise), c[1]);
            boolean burning = dealt && burns[round][tile] && into >= 0 && into < 9;
            Frame.State flame = put(f, flames[tile], c[0], 0, c[1]).scale(1, burning ? smooth((into + 1) / 3f) : 1, 1);
            if (!burning) flame.hide();
            else if (into == 0) f.particle("FLAME", c[0], 0.6f, c[1], 40, 1.0f);

            // The mirror's picture: far squares high up, columns the wrong way round
            int column = 2 - tile % 3;
            int row = cracked(round) ? 2 - tile / 3 : tile / 3;
            Frame.State spot = put(f, shown[tile], (column - 1) * 1.45f, 1.85f + row * 1.45f, MIRROR_Z);
            if (!dealt || !burns[round][tile] || into >= 0) spot.hide();
        }
        if (t == startOf(round)) {
            f.sound("block.glass.place", 0, 3, MIRROR_Z, 3, 0.5f);
            f.notice(cracked(round) ? "The mirror is cracked: left/right AND front/back are wrong"
                    : "The mirror shows it left-right wrong", 0xC9A0FF);
        }
        if (cracked(round) && t == startOf(round) + 2) f.sound("block.glass.break", 0, 3, MIRROR_Z, 3, 0.6f);
        if (dealt && into < 0 && into > -18 && t % 6 == 0) f.sound("block.note_block.hat", 0, 2, 0, 3, 1.4f);
        if (into == 0) {
            f.sound("entity.blaze.shoot", 0, 1, 0, 3, 0.5f);
            f.sound("block.glass.hit", 0, 3, MIRROR_Z, 3, 0.5f);
        }
    }

    @Override
    public Coach coach(int t, Actor me) {
        int round = 0;
        while (round + 1 < rounds && t >= startOf(round + 1)) round++;
        if (burns[round] == null || t >= burnAt(round) + 5) return Coach.NONE;
        float[] safe = centre(goal[round]);
        return Coach.run(safe[0], safe[1], "Read the mirror backwards");
    }
}
