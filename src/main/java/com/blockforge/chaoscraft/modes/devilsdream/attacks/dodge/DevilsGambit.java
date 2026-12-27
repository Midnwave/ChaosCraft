package com.blockforge.chaoscraft.modes.devilsdream.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

/**
 * The devil plays chess and you are on the board. Each turn his pieces move, then strike the squares
 * that piece can reach: rooks the row and file, bishops the diagonals, knights their L, the king all
 * round him. Stand on a square none of them attacks.
 */
final class DevilsGambit extends DreamScript {
    private static final int ROOK = 0, BISHOP = 1, KNIGHT = 2, KING = 3;
    private static final float SQUARE = 2;
    private static final int SLOTS = 3;

    private record Piece(int type, int column, int row) {}

    private final Bone[][] models = new Bone[SLOTS][4];
    private final Bone[] spikes = new Bone[48];
    private Bone board;
    private int turns, first, period;
    private Piece[][] played;

    @Override
    protected void build() {
        turns = Math.round(stage.option("turns"));
        first = stage.warn();
        period = lead() + ticks(22) + rest();
        played = new Piece[turns][];
        board = bone();
        for (int c = 0; c < 8; c++) {
            for (int r = 0; r < 8; r++) {
                Dream.box(board, (c + r) % 2 == 0 ? "blackstone" : "nether_bricks",
                        mid(c), 0.02f, mid(r), SQUARE - 0.06f, 0.05f, SQUARE - 0.06f);
            }
        }
        for (int i = 0; i < SLOTS; i++) {
            for (int type = 0; type < 4; type++) models[i][type] = model(type, i == 1 ? "crimson_hyphae" : "obsidian");
        }
        for (int i = 0; i < spikes.length; i++) {
            spikes[i] = bone();
            spikes[i].add(Dream.part("blackstone", 0, 0.5f, 0, 0.6f, 1.0f, 0.6f).rotY(PI / 4));
            Dream.box(spikes[i], "magma_block", 0, 1.2f, 0, 0.35f, 0.5f, 0.35f);
            Dream.box(spikes[i], "shroomlight", 0, 1.6f, 0, 0.16f, 0.4f, 0.16f);
        }
        hold(Fence.box(0, 0, 7.6f, 7.6f));
    }

    private Bone model(int type, String body) {
        Bone b = bone();
        Dream.box(b, "polished_blackstone", 0, 0.2f, 0, 1.7f, 0.4f, 1.7f);
        Dream.box(b, "gilded_blackstone", 0, 0.5f, 0, 1.35f, 0.2f, 1.35f);
        switch (type) {
            case ROOK -> {
                Dream.box(b, body, 0, 1.6f, 0, 1.0f, 2.0f, 1.0f);
                Dream.box(b, body, 0, 2.75f, 0, 1.45f, 0.35f, 1.45f);
                for (int x = -1; x <= 1; x += 2) {
                    for (int z = -1; z <= 1; z += 2) Dream.box(b, body, x * 0.55f, 3.15f, z * 0.55f, 0.35f, 0.45f, 0.35f);
                }
            }
            case BISHOP -> {
                Dream.box(b, body, 0, 1.5f, 0, 0.75f, 1.8f, 0.75f);
                Dream.box(b, "gold_block", 0, 2.45f, 0, 1.1f, 0.16f, 1.1f);
                b.add(Dream.part(body, 0, 2.95f, 0, 0.85f, 0.85f, 0.85f).rotY(PI / 4));
                b.add(Dream.part(body, 0, 3.45f, 0, 0.5f, 0.6f, 0.5f).rotZ(0.2));
                Dream.orb(b, "gold_block", 0.1f, 3.95f, 0, 0.18f);
            }
            case KNIGHT -> {
                b.add(Dream.part(body, 0, 1.4f, -0.1f, 0.8f, 1.8f, 0.9f).rotX(0.2));
                b.add(Dream.part(body, 0, 2.45f, 0.35f, 0.7f, 0.75f, 1.5f).rotX(0.35));
                Dream.box(b, body, -0.22f, 2.95f, -0.1f, 0.2f, 0.55f, 0.2f);
                Dream.box(b, body, 0.22f, 2.95f, -0.1f, 0.2f, 0.55f, 0.2f);
                Dream.box(b, "redstone_block", 0, 2.55f, 0.5f, 0.76f, 0.14f, 0.14f);
                for (int i = 0; i < 4; i++) Dream.box(b, "soul_sand", 0, 1.1f + i * 0.45f, -0.6f + i * 0.05f, 0.2f, 0.4f, 0.3f);
            }
            default -> {
                Dream.box(b, body, 0, 1.9f, 0, 1.0f, 2.6f, 1.0f);
                Dream.box(b, "gold_block", 0, 3.3f, 0, 1.35f, 0.22f, 1.35f);
                for (int i = 0; i < 4; i++) {
                    double a = PI / 2 * i;
                    Dream.box(b, "gold_block", sin(a) * 0.55f, 3.65f, cos(a) * 0.55f, 0.22f, 0.55f, 0.22f);
                }
                Dream.box(b, "bone_block", 0, 4.2f, 0, 0.22f, 1.0f, 0.22f);
                Dream.box(b, "bone_block", 0, 4.35f, 0, 0.7f, 0.22f, 0.22f);
                Dream.box(b, "shroomlight", 0, 2.6f, -0.52f, 0.6f, 0.18f, 0.06f);
            }
        }
        return b;
    }

    private static float mid(int square) {
        return -7 + SQUARE * square;
    }

    private static int square(float v) {
        return Math.max(0, Math.min(7, Math.round((v + 7) / SQUARE)));
    }

    private int turnAt(int i) {
        return first + lead() + i * period;
    }

    private static void zones(Piece piece, List<Hit> hits) {
        float x = mid(piece.column()), z = mid(piece.row());
        switch (piece.type()) {
            case ROOK -> {
                hits.add(new Hit.Lane(x, -8, x, 8, 1.8f, 0, 2.5f));
                hits.add(new Hit.Lane(-8, z, 8, z, 1.8f, 0, 2.5f));
            }
            case BISHOP -> {
                for (int slope = -1; slope <= 1; slope += 2) {
                    // The diagonal through the piece, cut off at the edge of the board
                    float low = -8 - x, high = 8 - x;
                    float za = slope > 0 ? -8 - z : z - 8, zb = slope > 0 ? 8 - z : z + 8;
                    float from = Math.max(low, za), to = Math.min(high, zb);
                    hits.add(new Hit.Lane(x + from, z + slope * from, x + to, z + slope * to, 1.5f, 0, 2.5f));
                }
            }
            case KNIGHT -> {
                int[][] jumps = {{0, 0}, {1, 2}, {2, 1}, {-1, 2}, {-2, 1}, {1, -2}, {2, -1}, {-1, -2}, {-2, -1}};
                for (int[] jump : jumps) {
                    int c = piece.column() + jump[0], r = piece.row() + jump[1];
                    if (c >= 0 && c < 8 && r >= 0 && r < 8) hits.add(new Hit.Rect(mid(c), mid(r), 0.95f, 0.95f, 0, 0, 2.5f));
                }
            }
            default -> hits.add(new Hit.Rect(x, z, 2.95f, 2.95f, 0, 0, 2.5f));
        }
    }

    private static boolean attacked(List<Hit> hits, float x, float z, Actor probe) {
        probe.pos.set(x, 0, z);
        for (Hit hit : hits) if (HitMath.touches(hit, null, probe, List.of())) return true;
        return false;
    }

    /** A position that attacks your square and still leaves somewhere close to go. */
    private Piece[] move(int turn) {
        float px = mid(square(stage.target.pos.x)), pz = mid(square(stage.target.pos.z));
        int count = turn < 2 ? 2 : 3;
        Actor probe = new Actor(stage.target.id);
        Piece[] found = null;
        for (int tries = 0; tries < 200; tries++) {
            Piece[] pieces = new Piece[count];
            List<Hit> hits = new ArrayList<>();
            for (int i = 0; i < count; i++) {
                pieces[i] = new Piece(stage.random.nextInt(4), stage.random.nextInt(8), stage.random.nextInt(8));
                zones(pieces[i], hits);
            }
            if (!attacked(hits, px, pz, probe)) continue;
            int free = 0;
            for (int c = 0; c < 8; c++) {
                for (int r = 0; r < 8; r++) {
                    if (Math.hypot(mid(c) - px, mid(r) - pz) <= 4.6 && !attacked(hits, mid(c), mid(r), probe)) free++;
                }
            }
            found = pieces;
            if (free >= 2) return pieces;
        }
        // Nothing fair turned up: a lone rook on your square
        return found != null && count == 0 ? found : new Piece[]{new Piece(ROOK, square(px), square(pz))};
    }

    @Override
    public int duration() {
        return turnAt(turns - 1) + 24;
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        for (int i = 0; i < turns; i++) {
            int into = t - turnAt(i);
            if (played[i] != null && into >= 0 && into < 5) {
                for (Piece piece : played[i]) zones(piece, hits);
            }
        }
        return hits;
    }

    @Override
    protected void show(int t, Frame f) {
        int turn = 0;
        while (turn + 1 < turns && t >= turnAt(turn + 1) - lead()) turn++;
        if (t == turnAt(turn) - lead()) {
            played[turn] = move(turn);
            replan();
        }
        float rise = smooth(t / 16f);
        put(f, board, 0, -0.1f * (1 - rise), 0);
        for (Bone[] slot : models) hide(f, slot);
        hide(f, spikes);
        if (played[turn] == null) return;

        Piece[] now = played[turn];
        int since = t - (turnAt(turn) - lead());
        float slide = smooth(since / 12f);
        for (int i = 0; i < now.length; i++) {
            float fromX = i < 3 ? (i - 1) * 6 : 0, fromZ = 10;
            if (turn > 0 && played[turn - 1] != null && i < played[turn - 1].length) {
                fromX = mid(played[turn - 1][i].column());
                fromZ = mid(played[turn - 1][i].row());
            }
            float x = lerp(fromX, mid(now[i].column()), slide), z = lerp(fromZ, mid(now[i].row()), slide);
            float lift = sin(slide * PI) * 2.5f;
            int into = t - turnAt(turn);
            if (into >= -10 && into < 0) lift += smooth((into + 10) / 8f) * 0.9f;
            put(f, models[i][now[i].type()], x, lift, z).visible = true;
            if (since == 12) f.sound("block.stone.place", x, 0.5f, z, 3, 0.5f);
        }

        int into = t - turnAt(turn);
        if (into >= 0 && into < 9) {
            List<Hit> hits = new ArrayList<>();
            for (Piece piece : now) zones(piece, hits);
            Actor probe = new Actor(stage.target.id);
            int used = 0;
            float high = into < 5 ? smooth((into + 1) / 2f) : 1 - (into - 5) / 4f;
            for (int c = 0; c < 8 && used < spikes.length; c++) {
                for (int r = 0; r < 8 && used < spikes.length; r++) {
                    probe.pos.set(mid(c), 0, mid(r));
                    boolean under = false;
                    for (Hit hit : hits) under |= HitMath.touches(hit, null, probe, List.of());
                    if (!under) continue;
                    put(f, spikes[used++], mid(c), 0, mid(r)).scale(1.4f, high * 1.3f, 1.4f).visible = true;
                }
            }
            if (into == 0) {
                f.sound("block.respawn_anchor.deplete", 0, 1, 0, 3, 0.5f);
                f.sound("entity.generic.explode", 0, 1, 0, 2, 1.4f);
                for (int i = 0; i < 16; i++) {
                    f.particle("FLAME", mid(stage.random.nextInt(8)), 0.5f, mid(stage.random.nextInt(8)), 8, 0.6f);
                }
            }
        }
        if (since == 0) {
            f.sound("block.note_block.didgeridoo", 0, 4, 0, 3, 0.5f + turn * 0.08f);
            f.notice(turn == 0 ? "His move. Think like the pieces" : "His move", 0xD4AF37);
        }
        if (into == -10) f.sound("block.bell.resonate", 0, 4, 0, 3, 1.4f);
    }

    @Override
    public int immunityTicks() {
        return 14;
    }
}
