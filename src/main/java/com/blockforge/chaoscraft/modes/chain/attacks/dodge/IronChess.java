package com.blockforge.chaoscraft.modes.chain.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

/**
 * The yard becomes a chess board and giant iron pieces take turns at the square you stand on: the rook
 * sweeps a row, the bishop a diagonal, the knight drops on one square and the king stamps nine.
 */
public class IronChess extends ZoneScript {
    private static final int ROOK = 0, BISHOP = 1, KNIGHT = 2, KING = 3;
    private static final String[] TIPS = {"Rook: leave the row", "Bishop: leave the diagonal",
            "Knight: leave the square", "King: get well clear"};

    private static final class Move {
        int kind, strike;
        boolean aimed;
        float x, z, dx, dz; // the square aimed at, and the way it slides
        Bone bone;
    }

    private final List<Move> moves = new ArrayList<>();
    private Bone board;
    private float cell, middle;
    private int wind;

    @Override
    protected void build() {
        cell = 2 * stage.size();
        middle = cell / 2;
        wind = Math.max(24, Math.round(stage.option("move-ticks") / stage.speed()));
        int turns = Math.round(stage.option("turns"));
        int first = Math.max(stage.warn() + 6, wind);
        for (int turn = 0; turn < turns; turn++) {
            int pieces = 1 + turn * 3 / turns;
            boolean king = false;
            for (int p = 0; p < pieces; p++) {
                Move move = new Move();
                // The first few turns show off one piece each
                move.kind = turn < 2 ? (p == 0 ? turn : KNIGHT) : stage.random.nextInt(4);
                if (move.kind == KING && king) move.kind = ROOK;
                king |= move.kind == KING;
                move.strike = first + turn * (wind + 14);
                move.bone = bone();
                piece(move.bone, move.kind);
                moves.add(move);
            }
        }
        board = bone();
        for (int i = 0; i < 8; i++) {
            for (int j = 0; j < 8; j++) {
                IronWorks.box(board, (i + j) % 2 == 0 ? "polished_blackstone" : "iron_block",
                        middle + (i - 3.5f) * cell, 0.02f, middle + (j - 3.5f) * cell, cell * 0.97f, 0.06f, cell * 0.97f);
            }
        }
        rail(fence(0));
    }

    private void piece(Bone bone, int kind) {
        String body = "netherite_block";
        IronWorks.box(bone, "polished_blackstone", 0, 0.2f, 0, 1.5f, 0.4f, 1.5f);
        IronWorks.box(bone, "gold_block", 0, 0.45f, 0, 1.25f, 0.14f, 1.25f);
        switch (kind) {
            case ROOK -> {
                IronWorks.box(bone, body, 0, 1.4f, 0, 0.95f, 1.8f, 0.95f);
                IronWorks.box(bone, "iron_block", 0, 2.45f, 0, 1.35f, 0.35f, 1.35f);
                for (int sx = -1; sx <= 1; sx += 2) {
                    for (int sz = -1; sz <= 1; sz += 2) {
                        IronWorks.box(bone, body, sx * 0.5f, 2.85f, sz * 0.5f, 0.35f, 0.5f, 0.35f);
                    }
                }
            }
            case BISHOP -> {
                IronWorks.box(bone, body, 0, 1.0f, 0, 0.9f, 1.0f, 0.9f);
                IronWorks.box(bone, body, 0, 1.8f, 0, 0.6f, 0.8f, 0.6f);
                IronWorks.box(bone, "iron_block", 0, 2.25f, 0, 1.0f, 0.2f, 1.0f);
                IronWorks.box(bone, body, 0, 2.75f, 0, 0.75f, 0.8f, 0.75f);
                IronWorks.box(bone, body, 0, 3.3f, 0, 0.45f, 0.45f, 0.45f).rotY(Math.PI / 4);
                IronWorks.box(bone, "gold_block", 0, 3.65f, 0, 0.25f, 0.25f, 0.25f);
                IronWorks.box(bone, "gold_block", 0, 2.8f, 0, 0.12f, 0.9f, 0.8f).rotX(0.5);
            }
            case KNIGHT -> {
                IronWorks.box(bone, body, 0, 1.1f, 0, 0.9f, 1.3f, 0.9f);
                IronWorks.box(bone, body, 0, 2.0f, 0.15f, 0.7f, 1.1f, 0.8f).rotX(0.35);
                IronWorks.box(bone, body, 0, 2.55f, 0.65f, 0.65f, 0.65f, 1.3f).rotX(0.25);
                IronWorks.box(bone, "iron_block", 0, 2.3f, 1.3f, 0.55f, 0.45f, 0.4f).rotX(0.25);
                for (int s = -1; s <= 1; s += 2) {
                    IronWorks.box(bone, "iron_block", s * 0.22f, 3.05f, 0.25f, 0.18f, 0.5f, 0.18f).rotZ(-s * 0.2);
                    IronWorks.box(bone, "redstone_block", s * 0.34f, 2.72f, 0.9f, 0.08f, 0.14f, 0.14f).glow(0xFF2020);
                }
                for (int i = 0; i < 4; i++) {
                    IronWorks.box(bone, "iron_chain", 0, 2.55f - i * 0.42f, -0.4f - i * 0.02f, 0.5f, 0.45f, 0.5f);
                }
            }
            default -> {
                IronWorks.box(bone, body, 0, 1.3f, 0, 1.15f, 1.6f, 1.15f);
                IronWorks.box(bone, "iron_block", 0, 2.2f, 0, 1.4f, 0.25f, 1.4f);
                IronWorks.box(bone, body, 0, 2.9f, 0, 0.8f, 1.2f, 0.8f);
                IronWorks.box(bone, "gold_block", 0, 3.6f, 0, 1.2f, 0.25f, 1.2f);
                IronWorks.box(bone, "gold_block", 0, 4.3f, 0, 0.26f, 1.2f, 0.26f).glow(0xFFD24A);
                IronWorks.box(bone, "gold_block", 0, 4.45f, 0, 0.85f, 0.26f, 0.26f).glow(0xFFD24A);
            }
        }
    }

    @Override
    public Fence fence(int t) {
        return Fence.box(middle, middle, 4 * cell - 0.4f, 4 * cell - 0.4f);
    }

    @Override
    public int duration() {
        return moves.get(moves.size() - 1).strike + 22;
    }

    /** The middle of the square along one axis that holds this spot. */
    private float square(float at, int offset) {
        int i = (int) Math.floor((at - middle) / cell + 4) + offset;
        return middle + (Math.max(0, Math.min(7, i)) - 3.5f) * cell;
    }

    private void aim(Move move, boolean neighbour) {
        int ox = 0;
        int oz = 0;
        // Extra pieces cover the ways out
        while (neighbour && ox == 0 && oz == 0) {
            ox = stage.random.nextInt(3) - 1;
            oz = stage.random.nextInt(3) - 1;
        }
        move.x = square(stage.target.pos.x, ox);
        move.z = square(stage.target.pos.z, oz);
        if (move.kind == ROOK) {
            boolean row = stage.random.nextBoolean();
            move.dx = row ? (stage.random.nextBoolean() ? 1 : -1) : 0;
            move.dz = row ? 0 : (stage.random.nextBoolean() ? 1 : -1);
        } else if (move.kind == BISHOP) {
            move.dx = stage.random.nextBoolean() ? 0.7071f : -0.7071f;
            move.dz = stage.random.nextBoolean() ? 0.7071f : -0.7071f;
        }
        move.aimed = true;
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        for (Move move : moves) {
            if (!move.aimed || t < move.strike || t >= move.strike + 4) continue;
            float wide = 16 * cell;
            switch (move.kind) {
                case ROOK -> hits.add(move.dz == 0
                        ? new Hit.Rect(middle, move.z, 4 * cell, cell * 0.45f, 0, 0, 3)
                        : new Hit.Rect(move.x, middle, cell * 0.45f, 4 * cell, 0, 0, 3));
                case BISHOP -> hits.add(new Hit.Lane(move.x - move.dx * wide / 2, move.z - move.dz * wide / 2,
                        move.x + move.dx * wide / 2, move.z + move.dz * wide / 2, cell * 0.8f, 0, 3));
                case KNIGHT -> hits.add(new Hit.Rect(move.x, move.z, cell * 0.75f, cell * 0.75f, 0, 0, 3));
                default -> hits.add(new Hit.Rect(move.x, move.z, cell * 1.45f, cell * 1.45f, 0, 0, 3));
            }
        }
        return hits;
    }

    @Override
    protected void show(int t, Frame f) {
        f.bone(board).at(0, -0.2f * (1 - smooth(t / 12f)), 0);
        int first = 0;
        for (int i = 0; i < moves.size(); i++) {
            Move move = moves.get(i);
            if (i == 0 || moves.get(i - 1).strike != move.strike) first = i;
            if (t == move.strike - wind) {
                aim(move, i != first);
                replan();
                f.sound("block.note_block.bell", move.x, 2, move.z, 3f, 0.6f + 0.25f * move.kind);
                f.sound("block.piston.extend", move.x, 1, move.z, 2f, 0.6f);
                if (i == first) f.notice(TIPS[move.kind], 0xFFC040);
            }
            Frame.State state = f.bone(move.bone);
            int since = t - move.strike;
            if (!move.aimed || since > 12) {
                state.hide();
                continue;
            }
            float lift = smooth((t - move.strike + wind) / 8f);
            float sink = -5 * smooth((since - 5) / 7f);
            double yaw = Math.atan2(move.dx, move.dz);
            if (move.kind == ROOK || move.kind == BISHOP) {
                // Waits off one end of its line, then drives along it through the square
                float back = move.kind == ROOK
                        ? 4 * cell + 1 + (move.dx != 0 ? (move.x - middle) * move.dx : (move.z - middle) * move.dz)
                        : 5 * cell;
                float shake = since < 0 ? 0.06f * sin(t * 2.2) : 0;
                float along = since < 0 ? -back : -back + clamp01((since + 1) / 5f) * (back + 5 * cell);
                state.at(move.x + move.dx * along + shake, -3.6f * (1 - lift) + sink, move.z + move.dz * along)
                        .rotY(yaw);
                if (since >= 0 && since < 5) f.particle("CRIT", move.x + move.dx * along, 0.6f, move.z + move.dz * along, 20, 0.8f);
            } else if (move.kind == KNIGHT) {
                float go = clamp01((t - move.strike + wind - 8) / (wind - 8f));
                float fromX = move.x + (move.x > middle ? -2 : 2) * cell;
                float fromZ = move.z + (move.z > middle ? -1 : 1) * cell;
                float y = 6 * go * (1 - go) * 2 - 3.6f * (1 - lift) + sink;
                state.at(lerp(fromX, move.x, go), y, lerp(fromZ, move.z, go))
                        .rotY(Math.atan2(move.x - fromX, move.z - fromZ));
            } else {
                float fall = clamp01((since + 6) / 6f);
                state.at(move.x, 7 + 6 * (1 - lift) - (7 * fall * fall) + sink, move.z).scale(1 + 0.45f * (cell / 2));
            }
            if (since == 0) {
                f.sound("block.anvil.land", move.x, 0, move.z, 3f, move.kind == KING ? 0.5f : 0.7f);
                f.sound("entity.iron_golem.damage", move.x, 1, move.z, 2f, 0.6f);
                f.particle("EXPLOSION", move.x, 0.4f, move.z, move.kind == KING ? 8 : 3, cell);
            }
        }
        if (t == 0) f.sound("block.chain.place", 0, 3, 0, 3f, 0.5f);
    }

    @Override
    public int immunityTicks() {
        return 14;
    }
}
