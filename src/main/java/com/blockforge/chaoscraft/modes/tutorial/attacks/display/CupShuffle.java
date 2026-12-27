package com.blockforge.chaoscraft.modes.tutorial.attacks.display;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

/**
 * Giant cups and a ball: watch where the ball goes, let the cups stop sliding, then punch the right
 * one. A spare teacup keeps hopping onto you while you look.
 */
class CupShuffle extends ToyJob {
    private static final float ROW = 7f;
    private static final int SHOW = 36;

    private Bone[] cups;
    private Bone ball, teacup, table;
    private int count, swaps, swapTicks, rounds, round, from, ballCup, hopEvery;
    private float gap;
    private int[] slot;
    private final List<int[]> moves = new ArrayList<>();
    private final List<float[]> hops = new ArrayList<>();
    private int struck = -100, cue = 0;
    private float[] cueAt;

    @Override
    protected void make() {
        count = Math.round(stage.option("cups"));
        swaps = Math.round(stage.option("swaps"));
        swapTicks = beat(stage.option("swap-ticks"), 9);
        rounds = Math.round(stage.option("rounds"));
        hopEvery = beat(52, 32);
        gap = count <= 3 ? 3.4f : count == 4 ? 3f : 2.5f;
        from = Math.max(10, stage.warn() - SHOW - 6);

        table = bone();
        float half = (count - 1) * gap / 2 + 1.6f;
        table.add(Toy.box("green_wool", 0, 0.04f, ROW, half * 2, 0.06f, 3.4f));
        for (int k = -1; k <= 1; k += 2) {
            table.add(Toy.box("stripped_dark_oak_log[axis=x]", 0, 0.1f, ROW + k * 1.8f, half * 2, 0.2f, 0.2f));
            table.add(Toy.box("stripped_dark_oak_log[axis=z]", k * half, 0.1f, ROW, 0.2f, 0.2f, 3.4f));
        }
        cups = new Bone[count];
        for (int i = 0; i < count; i++) {
            Bone cup = bone();
            Toy.round(cup, "white_concrete", 0, 0, 0, 1.05f, 0.25f);
            Toy.round(cup, "red_concrete", 0, 0.25f, 0, 0.95f, 0.7f);
            Toy.round(cup, "white_concrete", 0, 0.95f, 0, 0.9f, 0.22f);
            Toy.round(cup, "red_concrete", 0, 1.17f, 0, 0.82f, 0.65f);
            Toy.round(cup, "red_concrete", 0, 1.82f, 0, 0.68f, 0.3f);
            Toy.ball(cup, "gold_block", 0, 2.25f, 0, 0.18f);
            cups[i] = cup;
        }
        ball = bone();
        Toy.ball(ball, "yellow_concrete", 0, 0, 0, 0.45f);
        ball.add(Toy.box("white_concrete", 0, 0, 0, 0.3f, 0.9f, 0.3f));
        teacup = bone();
        Toy.round(teacup, "light_blue_concrete", 0, 0, 0, 0.8f, 0.9f);
        Toy.round(teacup, "white_concrete", 0, 0.9f, 0, 0.9f, 0.2f);
        teacup.add(Toy.box("light_blue_concrete", 1.0f, 0.6f, 0, 0.5f, 0.15f, 0.3f));
        teacup.add(Toy.box("light_blue_concrete", 1.2f, 0.4f, 0, 0.15f, 0.55f, 0.3f));
        teacup.add(Toy.box("light_blue_concrete", 1.0f, 0.2f, 0, 0.5f, 0.15f, 0.3f));

        slot = new int[count];
        for (int i = 0; i < count; i++) slot[i] = i;
        ballCup = stage.random.nextInt(count);
        shuffle();
    }

    /** Lays out the swaps for one go. */
    private void shuffle() {
        moves.clear();
        int last = -1;
        for (int i = 0; i < swaps; i++) {
            int a;
            int b;
            do {
                a = stage.random.nextInt(count);
                b = stage.random.nextInt(count - 1);
                if (b >= a) b++;
            } while (a * 10 + b == last || b * 10 + a == last);
            last = a * 10 + b;
            moves.add(new int[]{a, b});
        }
    }

    @Override
    protected float yardRadius() {
        return 11;
    }

    @Override
    protected int window() {
        return Math.round(rounds * (SHOW * 2 + swaps * stage.option("swap-ticks") + 110)) + 80;
    }

    @Override
    protected String task() {
        return "Watch the ball, then punch its cup";
    }

    private int stops() {
        return from + SHOW + swaps * swapTicks;
    }

    private float slotX(int i) {
        return (i - (count - 1) / 2f) * gap;
    }

    /** Where a cup is at a tick, {x, z}. */
    private float[] place(int cup, int t) {
        int[] where = new int[count];
        System.arraycopy(slot, 0, where, 0, count);
        int u = t - from - SHOW;
        int step = u < 0 ? -1 : Math.min(swaps, u / swapTicks);
        for (int i = 0; i < step; i++) swap(where, moves.get(i));
        float x = slotX(where[cup]);
        float z = ROW;
        if (step >= 0 && step < swaps) {
            int[] move = moves.get(step);
            boolean first = where[cup] == move[0];
            if (first || where[cup] == move[1]) {
                float v = smooth((u - step * swapTicks) / (float) swapTicks);
                float other = slotX(first ? move[1] : move[0]);
                z += (first ? 1 : -1) * sin(Math.PI * v) * 1.5f;
                x = lerp(x, other, v);
            }
        }
        return new float[]{x, z};
    }

    private static void swap(int[] where, int[] move) {
        for (int c = 0; c < where.length; c++) {
            if (where[c] == move[0]) where[c] = move[1];
            else if (where[c] == move[1]) where[c] = move[0];
        }
    }

    @Override
    protected void work(int t, Frame f) {
        if (t >= stage.warn() && (t - stage.warn()) % hopEvery == 0) {
            Actor p = stage.target;
            hops.add(new float[]{p.pos.x, p.pos.z, t});
        }
    }

    @Override
    protected List<Hit> hazards(int t) {
        List<Hit> hits = new ArrayList<>();
        int u = t - from - SHOW;
        if (u >= 0 && t < stops()) {
            for (int c = 0; c < count; c++) {
                float[] p = place(c, t);
                if (Math.abs(p[1] - ROW) > 0.15f) hits.add(new Hit.Circle(p[0], p[1], 1f, 0, 2.3f));
            }
        }
        for (float[] hop : hops) {
            int land = (int) hop[2] + beat(34, 24);
            if (t >= land && t < land + 3) hits.add(new Hit.Circle(hop[0], hop[1], 1.3f, 0, 2f));
        }
        return hits;
    }

    @Override
    public void onStrike(String id, Actor by) {
        if (now < stops() || now - struck < 16 || !id.startsWith("cup")) return;
        struck = now;
        int cup = Integer.parseInt(id.substring(3));
        float[] p = place(cup, now);
        cueAt = p;
        for (int i = 0; i < swaps; i++) swap(slot, moves.get(i));
        if (cup == ballCup) {
            cue = 1;
            round++;
            ballCup = stage.random.nextInt(count);
            from = now + 24;
        } else {
            cue = -1;
            from = now + 12;
        }
        shuffle();
    }

    @Override
    protected boolean done() {
        return round >= rounds;
    }

    @Override
    protected void show(int t, Frame f) {
        f.bone(table).at(0, -sunk(t), 0);
        boolean showing = !succeeded() && t < from + SHOW;
        for (int c = 0; c < count; c++) {
            float[] p = place(c, t);
            float lift = 0;
            if (showing && c == ballCup && t >= from) {
                int u = t - from;
                lift = 2.2f * Math.min(smooth(u / 8f), smooth((SHOW - u) / 8f));
            }
            if (succeeded()) lift = 1.6f * smooth((t - succeededAt()) / 10f);
            f.bone(cups[c]).at(p[0], lift - sunk(t), p[1]);
            if (!succeeded() && t >= stops() && t < deadline()) f.target("cup" + c, p[0], 1.2f, p[1], 0.9f);
        }
        float[] b = place(ballCup, t);
        if (showing || succeeded()) f.bone(ball).at(b[0], 0.5f - sunk(t), b[1]).rotY(t * 0.1);
        else hide(f, ball);
        if (cueAt != null) {
            float[] p = cueAt;
            cueAt = null;
            if (cue > 0) {
                f.sound("entity.player.levelup", p[0], 1, p[1], 2f, 1.5f);
                Toy.confetti(f, p[0], 2.4f, p[1], 12);
                f.notice(succeeded() ? "Sharp eyes!" : "Yes! Again...", 0x80FF80);
            } else {
                f.sound("entity.villager.no", p[0], 1.5f, p[1], 3f, 1f);
                f.particle("CLOUD", p[0], 1.2f, p[1], 30, 0.7f);
                f.notice("Not that one! Watch again", 0xFF9060);
            }
        }
        int u = t - from - SHOW;
        if (!succeeded() && u >= 0 && u < swaps * swapTicks && u % swapTicks == 0) {
            f.sound("block.wool.place", 0, 1, ROW, 3f, 0.7f + (u / swapTicks) * 0.08f);
        }
        if (!succeeded() && t == stops()) f.sound("block.note_block.chime", 0, 2, ROW, 3f, 1f);
        if (!succeeded() && t == from) f.sound("block.note_block.bell", b[0], 2, b[1], 3f, 1.6f);

        float[] hop = hops.isEmpty() ? null : hops.get(hops.size() - 1);
        int land = hop == null ? 0 : (int) hop[2] + beat(34, 24);
        if (hop == null || succeeded() || t > land + 8) {
            hide(f, teacup);
        } else {
            float v = clamp01((t - hop[2]) / (land - hop[2]));
            float[] before = hops.size() > 1 ? hops.get(hops.size() - 2) : new float[]{-7, ROW - 2};
            f.bone(teacup).at(lerp(before[0], hop[0], v), 4 * 4 * v * (1 - v), lerp(before[1], hop[1], v)).rotY(t * 0.2);
            if (t == land) {
                f.sound("block.stone.hit", hop[0], 0, hop[1], 3f, 1.4f);
                f.particle("POOF", hop[0], 0.3f, hop[1], 20, 0.8f);
            }
        }
    }

    @Override
    protected Coach goal(int t, Actor me) {
        if (t < stops()) return Coach.go(0, 1.5f, "Watch the ball");
        float[] p = place(ballCup, t);
        float x = p[0] * 0.8f;
        float z = p[1] - 2.6f;
        Coach go = Coach.run(x, z, "Punch the ball's cup");
        return me.distanceXZ(p[0], p[1]) <= 3.6f ? go.lookingAt(p[0], p[1]).striking("cup" + ballCup) : go;
    }
}
