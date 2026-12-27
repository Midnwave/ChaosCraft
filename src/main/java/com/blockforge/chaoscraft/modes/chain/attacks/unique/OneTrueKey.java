package com.blockforge.chaoscraft.modes.chain.attacks.unique;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.HashSet;
import java.util.Set;

/**
 * A great padlock shows the shape of its keyway. Keys hang on chains all round, each cut differently, and
 * only one has teeth of the right lengths. Read them, punch that one, and do it again for the next lock.
 */
public class OneTrueKey extends CellTask {
    private static final float HANG = 5.5f, LOCK = 9.4f;

    private Bone lock;
    private final Bone[] slot = new Bone[3];
    private Bone[] key;
    private Bone[][] tooth;
    private float[][] spot;
    private int[][] cut;
    private final int[] wanted = new int[3];
    private int keys, right, rounds, opened, struckAt = -100, dropped = -1, nextFall;
    private boolean punish, punished;

    @Override
    protected void make() {
        keys = Math.round(stage.option("keys"));
        rounds = Math.round(stage.option("rounds"));
        nextFall = stage.warn() + pace(50);

        lock = bone();
        Irons.box(lock, "iron_block", 0, 2.9f, 0.2f, 3.4f, 3.2f, 0.6f);
        Irons.box(lock, "netherite_block", 0, 2.9f, 0.5f, 3.7f, 3.5f, 0.2f);
        for (int side = -1; side <= 1; side += 2) Irons.box(lock, "iron_block", side * 1.0f, 5.2f, 0.3f, 0.4f, 1.8f, 0.4f);
        Irons.box(lock, "iron_block", 0, 6.2f, 0.3f, 2.4f, 0.4f, 0.4f);
        // The keyway: a shaft with three slots off it
        Irons.box(lock, "black_concrete", 0.95f, 2.9f, -0.16f, 0.3f, 2.5f, 0.1f);
        for (int row = 0; row < 3; row++) {
            slot[row] = bone();
            Irons.box(slot[row], "gold_block", -0.3f, 0, 0, 0.6f, 0.4f, 0.14f).glow(0xFFD24A);
        }

        key = new Bone[keys];
        tooth = new Bone[keys][3];
        spot = new float[keys][];
        double turned = stage.random.nextDouble() * Math.PI * 2;
        for (int i = 0; i < keys; i++) {
            double a = turned + Math.PI * 2 * i / keys;
            spot[i] = new float[]{sin(a) * HANG, cos(a) * HANG, (float) a};
            key[i] = bone();
            Irons.box(key[i], "gold_block", 0, 1.5f, 0, 0.16f, 1.6f, 0.16f);
            Irons.ring(key[i], "gold_block", 0.28f, 8, 0.12f, 0.12f, 2.5f);
            Irons.chain(key[i], 0, 2.55f, 0, 0, 4.8f, 0, 0.08f);
            for (int row = 0; row < 3; row++) {
                tooth[i][row] = bone();
                Irons.box(tooth[i][row], "gold_block", -0.15f, 0, 0, 0.3f, 0.2f, 0.14f);
            }
        }
        newLock();
    }

    private void newLock() {
        Set<Integer> used = new HashSet<>();
        int code = stage.random.nextInt(27);
        used.add(code);
        right = stage.random.nextInt(keys);
        cut = new int[keys][];
        cut[right] = digits(code);
        for (int row = 0; row < 3; row++) wanted[row] = cut[right][row];
        for (int i = 0; i < keys; i++) {
            if (i == right) continue;
            int other = stage.random.nextInt(27);
            while (!used.add(other)) other = stage.random.nextInt(27);
            cut[i] = digits(other);
        }
        dropped = -1;
    }

    private static int[] digits(int code) {
        return new int[]{code / 9 + 1, code / 3 % 3 + 1, code % 3 + 1};
    }

    @Override
    protected int window() {
        return real(90 + rounds * 120);
    }

    @Override
    protected String task() {
        return "Punch the key that fits the lock!";
    }

    @Override
    protected float yardRadius() {
        return 11;
    }

    @Override
    protected void work(int t, Frame f) {
        if (t < stage.warn()) return;
        for (int i = 0; i < keys; i++) {
            if (i != dropped) f.target("key" + i, spot[i][0], 1.4f, spot[i][1], 0.7f);
        }
        if (punish) {
            load(f);
            punish = false;
        }
        if (t >= nextFall) {
            strike(new Hit.Circle(stage.target.pos.x, stage.target.pos.z, 1.5f * size(), 0, 2.4f), t, lead(), 4);
            nextFall = t + pace(stage.option("drop-ticks"));
        }
    }

    @Override
    public void onStrike(String id, Actor by) {
        if (now - struckAt < 12 || !id.startsWith("key")) return;
        int which = Integer.parseInt(id.substring(3));
        struckAt = now;
        if (which != right) {
            dropped = which;
            if (!punished) punish = punished = true;
            return;
        }
        opened++;
        if (opened < rounds) newLock();
    }

    @Override
    protected boolean done() {
        return opened >= rounds;
    }

    @Override
    protected void scene(int t, Frame f) {
        float rise = smooth(t / (stage.warn() * 0.8f));
        float sink = -7 * (1 - rise);
        float open = succeeded() ? smooth((t - succeededAt()) / 12f) : 0;
        f.bone(lock).at(0, sink + open * 0.6f, LOCK);
        for (int row = 0; row < 3; row++) {
            f.bone(slot[row]).at(0.82f, 3.7f - row * 0.8f + sink, LOCK - 0.2f).scale(wanted[row], 1, 1);
        }
        for (int i = 0; i < keys; i++) {
            float sway = 0.06f * sin(t * 0.08 + i * 2);
            float fall = i == dropped ? Math.min(1.2f, (t - struckAt) * 0.12f) : 0;
            float y = sink * 0.8f - fall;
            f.bone(key[i]).at(spot[i][0], y, spot[i][1]).rotY(spot[i][2] + sway).rotZ(fall * 0.5f);
            float c = cos(spot[i][2] + sway), s = sin(spot[i][2] + sway);
            for (int row = 0; row < 3; row++) {
                f.bone(tooth[i][row]).at(spot[i][0] - c * 0.08f, 1.5f - row * 0.4f + y, spot[i][1] + s * 0.08f)
                        .rotY(spot[i][2] + sway).scale(cut[i][row], 1, 1);
            }
        }
        if (t == struckAt + 1) {
            boolean good = dropped < 0;
            f.sound(good ? "block.iron_door.open" : "block.chain.break", 0, 2, 0, 3f, good ? 1.2f : 0.6f);
        }
        if (t >= stage.warn() && t % 20 == 0 && !succeeded()) f.sound("block.chain.hit", 0, 3, LOCK, 3f, 0.8f);
    }

    @Override
    protected Coach job(int t, Actor me) {
        if (t < stage.warn()) return Coach.NONE;
        float x = spot[right][0], z = spot[right][1];
        Coach go = Coach.run(x * 0.66f, z * 0.66f, "That one fits").lookingAt(x, z);
        return me.distanceXZ(x, z) <= 3.6f && t - struckAt >= 12 ? go.striking("key" + right) : go;
    }
}
