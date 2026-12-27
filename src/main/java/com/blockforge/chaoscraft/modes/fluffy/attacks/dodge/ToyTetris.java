package com.blockforge.chaoscraft.modes.fluffy.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

/**
 * The toy box floor is a falling block puzzle and you are standing in it. Every piece is aimed to
 * cover you, and a row that gets filled right across pops a moment later.
 */
public class ToyTetris extends ZoneScript {
    private static final int SIDE = 8;
    private static final float CELL = 1.5f;
    private static final float HALF = SIDE * CELL / 2;
    private static final int[][][] SHAPES = {
            {{0, 0}, {1, 0}, {2, 0}, {3, 0}}, {{0, 0}, {1, 0}, {0, 1}, {1, 1}}, {{0, 0}, {1, 0}, {2, 0}, {1, 1}},
            {{0, 0}, {0, 1}, {0, 2}, {1, 0}}, {{0, 0}, {1, 0}, {1, 1}, {2, 1}}, {{0, 0}, {1, 0}, {1, 1}, {1, 2}},
            {{0, 1}, {1, 1}, {1, 0}, {2, 0}}};
    private static final String[] WOOL = {"cyan", "yellow", "purple", "orange", "lime", "blue", "red"};

    private static final class Piece {
        int shape, from, land, clear = -1;
        int[][] cells;
        final boolean[] popped = new boolean[4];
        final int[] popAt = {-1, -1, -1, -1};
    }

    private record Row(int z, int at) {}

    private final List<Piece> pieces = new ArrayList<>();
    private final List<Row> rows = new ArrayList<>();
    private final int[] filled = new int[SIDE * SIDE];
    private Bone[][] cubes;
    private Bone[] shadows, flashes;
    private Bone board, fence;
    private int total, next;

    @Override
    protected void build() {
        total = Math.round(stage.option("pieces"));
        next = Math.max(1, stage.warn() - 18);
        cubes = new Bone[total][4];
        for (int i = 0; i < total; i++) {
            int shape = stage.random.nextInt(SHAPES.length);
            Piece piece = new Piece();
            piece.shape = shape;
            pieces.add(piece);
            for (int c = 0; c < 4; c++) {
                cubes[i][c] = bone();
                FluffyShapes.add(cubes[i][c], WOOL[shape] + "_wool", 0, 0.6f, 0, 1.4f, 1.2f, 1.4f);
                FluffyShapes.add(cubes[i][c], WOOL[shape] + "_concrete", 0, 1.22f, 0, 0.8f, 0.14f, 0.8f);
            }
        }
        board = bone();
        for (int x = 0; x < SIDE; x++) {
            for (int z = 0; z < SIDE; z++) {
                if ((x + z) % 2 == 0) {
                    FluffyShapes.add(board, "white_terracotta", centre(x), 0.01f, centre(z), CELL - 0.06f, 0.02f, CELL - 0.06f);
                }
            }
        }
        for (int side = -1; side <= 1; side += 2) {
            FluffyShapes.add(board, "stripped_birch_wood", 0, 0.4f, side * (HALF + 0.3f), HALF * 2 + 1.2f, 0.8f, 0.5f);
            FluffyShapes.add(board, "stripped_birch_wood", side * (HALF + 0.3f), 0.4f, 0, 0.5f, 0.8f, HALF * 2 + 1.2f);
        }
        shadows = new Bone[12];
        for (int i = 0; i < shadows.length; i++) {
            shadows[i] = bone().add(FluffyShapes.box("gray_stained_glass", 0, 0.05f, 0, 1.45f, 0.04f, 1.45f));
        }
        flashes = new Bone[3];
        for (int i = 0; i < flashes.length; i++) {
            flashes[i] = bone().add(FluffyShapes.box("red_stained_glass", 0, 0.45f, 0, HALF * 2, 0.7f, CELL - 0.2f));
        }
        fence = bone();
        FluffyShapes.candyFenceBox(fence, HALF + 0.5f, HALF + 0.5f);
    }

    private static float centre(int i) {
        return -HALF + (i + 0.5f) * CELL;
    }

    @Override
    public Fence fence(int t) {
        return Fence.box(0, 0, HALF - 0.1f, HALF - 0.1f);
    }

    private int gap() {
        return Math.max(18, Math.round(24 / stage.speed()));
    }

    @Override
    public int duration() {
        return stage.warn() + total * gap() + 90;
    }

    private static int cell(float v) {
        return Math.max(0, Math.min(SIDE - 1, (int) Math.floor((v + HALF) / CELL)));
    }

    /** Fits a piece over the target's cell, keeping to empty cells where it can. */
    private void drop(Piece piece, int t, Actor prey) {
        int tx = cell(prey.pos.x), tz = cell(prey.pos.z);
        List<int[][]> best = new ArrayList<>();
        int fewest = Integer.MAX_VALUE;
        int[][] shape = SHAPES[piece.shape];
        for (int turn = 0; turn < 4; turn++) {
            int[][] turned = new int[4][];
            for (int c = 0; c < 4; c++) {
                int x = shape[c][0], z = shape[c][1];
                for (int k = 0; k < turn; k++) {
                    int old = x;
                    x = z;
                    z = -old;
                }
                turned[c] = new int[]{x, z};
            }
            for (int on = 0; on < 4; on++) {
                int[][] placed = new int[4][];
                boolean inside = true;
                int overlap = 0;
                for (int c = 0; c < 4; c++) {
                    int x = tx + turned[c][0] - turned[on][0], z = tz + turned[c][1] - turned[on][1];
                    inside &= x >= 0 && x < SIDE && z >= 0 && z < SIDE;
                    if (inside) overlap += filled[x * SIDE + z];
                    placed[c] = new int[]{x, z};
                }
                if (!inside || overlap > fewest) continue;
                if (overlap < fewest) best.clear();
                fewest = overlap;
                best.add(placed);
            }
        }
        piece.cells = best.get(stage.random.nextInt(best.size()));
        piece.from = t;
        piece.land = t + Math.max(24, Math.round(28 / stage.speed()));
        for (int[] at : piece.cells) filled[at[0] * SIDE + at[1]] = 1;
        // A row filled right across will pop once this piece is down
        for (int[] at : piece.cells) {
            boolean full = true;
            for (int x = 0; x < SIDE; x++) full &= filled[x * SIDE + at[1]] == 1;
            if (!full) continue;
            int when = piece.land + Math.max(24, Math.round(32 / stage.speed()));
            rows.add(new Row(at[1], when));
            for (int x = 0; x < SIDE; x++) filled[x * SIDE + at[1]] = 0;
            for (Piece other : pieces) {
                if (other.cells == null) continue;
                for (int c = 0; c < 4; c++) {
                    if (other.cells[c][1] == at[1] && other.popAt[c] < 0) other.popAt[c] = when;
                }
            }
        }
        replan();
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        for (Piece piece : pieces) {
            if (piece.cells == null || t < piece.land || t > piece.land + 2) continue;
            for (int[] at : piece.cells) {
                hits.add(new Hit.Rect(centre(at[0]), centre(at[1]), 0.72f, 0.72f, 0, 0, 3));
            }
        }
        for (Row row : rows) {
            if (t >= row.at() && t <= row.at() + 2) hits.add(new Hit.Rect(0, centre(row.z()), HALF, 0.72f, 0, 0, 3));
        }
        return hits;
    }

    @Override
    protected void show(int t, Frame f) {
        int dropped = 0;
        for (Piece piece : pieces) if (piece.cells != null) dropped++;
        if (dropped < total && t >= next) {
            drop(pieces.get(dropped), t, stage.actors.get(dropped % stage.actors.size()));
            next = t + gap();
        }

        int shadow = 0;
        for (int i = 0; i < total; i++) {
            Piece piece = pieces.get(i);
            if (piece.cells == null) {
                for (int c = 0; c < 4; c++) f.bone(cubes[i][c]).hide();
                continue;
            }
            int left = piece.land - t;
            float k = clamp01(1 - left / (float) (piece.land - piece.from));
            for (int c = 0; c < 4; c++) {
                int[] at = piece.cells[c];
                Frame.State cube = f.bone(cubes[i][c]);
                if (piece.popAt[c] >= 0 && t > piece.popAt[c]) {
                    cube.hide();
                    continue;
                }
                cube.at(centre(at[0]), left > 0 ? 9 * (1 - k * k) : 0, centre(at[1]));
                if (left > 0) cube.danger();
                else cube.scale(1, t - piece.land < 4 ? 1 : Math.max(0.12f, 1 - (t - piece.land - 3) / 8f), 1);
                if (left > 0 && shadow < shadows.length) {
                    f.bone(shadows[shadow++]).at(centre(at[0]), 0, centre(at[1])).scale(0.3f + 0.7f * k, 1, 0.3f + 0.7f * k);
                }
            }
            int[] first = piece.cells[0];
            if (t == piece.from) f.sound("block.note_block.xylophone", centre(first[0]), 4, centre(first[1]), 3f, 0.7f + (i % 8) * 0.1f);
            if (left == 0) {
                f.sound("block.wood.place", centre(first[0]), 0, centre(first[1]), 3f, 0.6f);
                f.sound("block.anvil.land", centre(first[0]), 0, centre(first[1]), 0.5f, 1.8f);
                for (int[] at : piece.cells) f.particle("POOF", centre(at[0]), 0.3f, centre(at[1]), 5, 0.6f);
            }
        }
        for (int i = shadow; i < shadows.length; i++) f.bone(shadows[i]).hide();

        int flash = 0;
        for (Row row : rows) {
            int left = row.at() - t;
            if (left > 0 && left <= 26 && flash < flashes.length) {
                Frame.State bar = f.bone(flashes[flash++]).at(0, 0, centre(row.z()));
                if ((left / 3) % 2 == 0) bar.hide();
                if (left % 6 == 0) f.sound("block.note_block.bell", 0, 1, centre(row.z()), 3f, 2f - left / 30f);
                if (left == 24) f.notice("Row complete, get out of it!", 0xFF4444);
            }
            if (left == 0) {
                f.sound("entity.firework_rocket.blast", 0, 1, centre(row.z()), 3f, 1.2f);
                for (int x = 0; x < SIDE; x++) FluffyShapes.confetti(f, centre(x), 0.5f, centre(row.z()), 0.6f, 2);
            }
        }
        for (int i = flash; i < flashes.length; i++) f.bone(flashes[i]).hide();

        float rise = smooth(t / 14f);
        f.bone(board).at(0, -1.2f * (1 - rise), 0);
        f.bone(fence).at(0, -1.4f * (1 - rise), 0);
        if (t == 4) f.notice("Keep out from under the blocks", 0x66DDFF);
    }
}
