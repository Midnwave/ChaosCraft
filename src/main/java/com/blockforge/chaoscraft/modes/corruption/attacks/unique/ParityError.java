package com.blockforge.chaoscraft.modes.corruption.attacks.unique;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

/**
 * One bit in the memory block has flipped. The check lamps give it away: one row and one column burn red.
 * Punch the bit where they cross, ducking the refresh sweep.
 */
public class ParityError extends SysJob {
    private static final int N = 5;
    private static final float CELL = 2.2f;
    private static final float EDGE = 7f;

    private int rounds, noise, round, struckAt = -100, dealtAt;
    private boolean[] one;
    private int flipped;
    private Bone board;
    private Bone[] zeros, ones, okRow, okCol, badRow, badCol;

    @Override
    protected void make() {
        rounds = Math.round(stage.option("rounds"));
        noise = Math.round(stage.option("noise"));
        one = new boolean[N * N];
        zeros = new Bone[N * N];
        ones = new Bone[N * N];
        for (int i = 0; i < N * N; i++) {
            zeros[i] = bone();
            zeros[i].add(Sys.box("black_concrete", 0, 0.12f, 0, 1.4f, 0.2f, 1.4f));
            for (int s = -1; s <= 1; s += 2) {
                zeros[i].add(Sys.box("gray_concrete", s * 0.28f, 0.26f, 0, 0.16f, 0.1f, 0.7f));
                zeros[i].add(Sys.box("gray_concrete", 0, 0.26f, s * 0.35f, 0.4f, 0.1f, 0.16f));
            }
            ones[i] = bone();
            ones[i].add(Sys.box("white_concrete", 0, 0.12f, 0, 1.4f, 0.2f, 1.4f));
            ones[i].add(Sys.box("cyan_concrete", 0, 0.26f, 0, 0.2f, 0.1f, 0.86f));
            ones[i].add(Sys.box("cyan_concrete", -0.16f, 0.26f, 0.3f, 0.22f, 0.1f, 0.16f));
        }
        okRow = lamps("lime_concrete");
        okCol = lamps("lime_concrete");
        badRow = lamps("red_concrete");
        badCol = lamps("red_concrete");
        board = bone();
        Sys.outline(board, "green_terracotta", 5.6f, 5.6f, 0.3f, 0.06f);
        for (int i = 0; i < N; i++) {
            board.add(Sys.box("waxed_copper_block", x(i), 0.03f, 0, 0.12f, 0.04f, 11));
            board.add(Sys.box("waxed_copper_block", 0, 0.03f, x(i), 11, 0.04f, 0.12f));
        }
        deal();
        int every = Math.max(50, ticks(stage.option("sweep-ticks")));
        float speed = 0.32f * stage.speed();
        for (int from = stage.warn() + 30, n = 0; from < deadline(); from += every, n++) {
            boolean alongX = n % 2 == 0;
            for (int k = 0; k * speed <= 18 && from + k < deadline(); k++) {
                float at = -9 + k * speed;
                plan(from + k, 1, alongX ? new Hit.Lane(at, -9, at, 9, 0.4f, Sys.HEAD, Sys.ROOF)
                        : new Hit.Lane(-9, at, 9, at, 0.4f, Sys.HEAD, Sys.ROOF));
            }
        }
    }

    private Bone[] lamps(String block) {
        Bone[] set = new Bone[N];
        for (int i = 0; i < N; i++) {
            set[i] = bone();
            set[i].add(Sys.box("polished_blackstone", 0, 0.5f, 0, 0.3f, 1, 0.3f));
            set[i].add(Sys.box(block, 0, 1.25f, 0, 0.6f, 0.55f, 0.6f));
        }
        return set;
    }

    private static float x(int i) {
        return (i - (N - 1) / 2f) * CELL;
    }

    /** A fresh block whose every row and column has an even count, and then one bit of it flipped. */
    private void deal() {
        for (int z = 0; z < N - 1; z++) {
            boolean row = false;
            for (int x = 0; x < N - 1; x++) {
                one[x + z * N] = stage.random.nextBoolean();
                row ^= one[x + z * N];
            }
            one[N - 1 + z * N] = row;
        }
        for (int x = 0; x < N; x++) {
            boolean column = false;
            for (int z = 0; z < N - 1; z++) column ^= one[x + z * N];
            one[x + (N - 1) * N] = column;
        }
        // Never one that can be punched from where you stand
        for (int tries = 0; tries < 60; tries++) {
            flipped = stage.random.nextInt(N * N);
            if (stage.target.distanceXZ(x(flipped % N), x(flipped / N)) >= 4) break;
        }
        one[flipped] = !one[flipped];
    }

    private boolean broken(boolean row, int i) {
        boolean odd = false;
        for (int k = 0; k < N; k++) odd ^= one[row ? k + i * N : i + k * N];
        return odd;
    }

    @Override
    protected int window() {
        return 60 + rounds * 80;
    }

    @Override
    protected String task() {
        return "A bit has flipped. Punch it where the red row meets the red column.";
    }

    @Override
    protected void work(int t, Frame f) {
        if (t < stage.warn() || t - dealtAt < 16) return;
        List<Integer> near = new ArrayList<>();
        for (Actor actor : stage.actors) {
            for (int i = 0; i < N * N; i++) {
                if (!near.contains(i) && actor.distanceXZ(x(i % N), x(i / N)) <= 3.2f) near.add(i);
            }
        }
        near.sort((a, b) -> Float.compare(stage.target.distanceXZ(x(a % N), x(a / N)),
                stage.target.distanceXZ(x(b % N), x(b / N))));
        for (int i = 0; i < near.size() && i < 6; i++) {
            int bit = near.get(i);
            f.target("bit" + bit, x(bit % N), 0.5f, x(bit / N), 0.6f);
        }
    }

    @Override
    protected boolean done() {
        return round >= rounds;
    }

    @Override
    protected void look(int t, Frame f) {
        hazards(t, f);
        answer(f);
        float grow = smooth(t / 14f);
        Sys.pose(f, board).at(0, 0, 0).scale(grow, 1, grow);
        for (int i = 0; i < N * N; i++) {
            boolean shows = one[i];
            // Honest bits flicker now and then; the flipped one never does anything to give itself away
            for (int n = 0; n < noise; n++) {
                int beat = t / 6 + n * 7;
                if (t % 6 < 3 && Math.floorMod(beat * 31 + n * 17, 53) % (N * N) == i) shows = !shows;
            }
            float flip = t - dealtAt < 12 ? smooth((t - dealtAt) / 12f) : 1;
            Bone bit = shows ? ones[i] : zeros[i];
            f.bone(shows ? zeros[i] : ones[i]).hide();
            Sys.pose(f, bit).at(x(i % N), 0, x(i / N)).scale(grow, 1, grow * Math.max(0.1f, flip));
        }
        for (int i = 0; i < N; i++) {
            boolean row = broken(true, i), column = broken(false, i);
            f.bone(row ? okRow[i] : badRow[i]).hide();
            f.bone(column ? okCol[i] : badCol[i]).hide();
            Sys.pose(f, row ? badRow[i] : okRow[i]).at(-EDGE, -2 * (1 - grow), x(i));
            Sys.pose(f, column ? badCol[i] : okCol[i]).at(x(i), -2 * (1 - grow), EDGE);
        }
    }

    @Override
    public void onStrike(String id, Actor by) {
        if (!id.startsWith("bit") || now - struckAt < 12) return;
        struckAt = now;
        int bit = Integer.parseInt(id.substring(3));
        if (bit == flipped) {
            round++;
            stage.release(by);
            dealtAt = now;
            if (round < rounds) deal();
            else one[flipped] = !one[flipped];
            wrongBit = -1;
        } else {
            wrongBit = bit;
            wrongBy = by;
        }
    }

    private int wrongBit = -1;
    private Actor wrongBy;

    /** The sound of getting it right or wrong, the tick after the punch. */
    private void answer(Frame f) {
        if (wrongBit >= 0) {
            f.affect("infection", 1, wrongBy.pos.x, wrongBy.pos.z, 0.5f);
            Sys.buzz(f, x(wrongBit % N), 1, x(wrongBit / N));
            wrongBit = -1;
        }
        if (now == struckAt + 1 && dealtAt == struckAt) Sys.ding(f, 0, 2, 0);
    }

    @Override
    protected Coach job(int t, Actor me) {
        if (round >= rounds || t - dealtAt < 16) return Coach.NONE;
        float bx = x(flipped % N), bz = x(flipped / N);
        float dx = me.pos.x - bx, dz = me.pos.z - bz;
        float length = Math.max(0.1f, (float) Math.hypot(dx, dz));
        Coach go = Coach.run(bx + dx / length * 1.5f, bz + dz / length * 1.5f, "Punch that bit").lookingAt(bx, bz);
        return length <= 3 ? go.striking("bit" + flipped) : go;
    }
}
