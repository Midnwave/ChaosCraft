package com.blockforge.chaoscraft.modes.chain.attacks.scenery;

import com.blockforge.chaoscraft.api.rig.*;

/**
 * Alarm bells hang from gibbets round the yard and toll in an order. Ring them back in the same order to
 * call off the lockdown, while portcullis lines keep crashing down across the floor you are standing on.
 */
public class LockdownBells extends JailTask {
    private static final float RADIUS = 7.6f;
    private static final float[] PITCH = {0.6f, 0.75f, 0.9f, 1.05f, 1.25f, 1.5f};

    private Bone[] frames, bodies, lamps;
    private final Bone[] gates = new Bone[3];
    private float[][] at;
    /** order[k] is the bell to be rung k-th. */
    private int[] order;
    private final float[][] gateLine = new float[3][];
    private final int[] gateAt = {-100, -100, -100};
    private int rung, nextGate, gatesUsed, showFrom, showGap;
    private final int[] rangAt = new int[6];

    @Override
    protected void make() {
        int count = Math.round(stage.option("bells"));
        frames = new Bone[count];
        bodies = new Bone[count];
        lamps = new Bone[count];
        at = new float[count][];
        order = new int[count];
        for (int i = 0; i < count; i++) order[i] = i;
        for (int i = count - 1; i > 0; i--) {
            int j = stage.random.nextInt(i + 1);
            int swap = order[i];
            order[i] = order[j];
            order[j] = swap;
        }
        float turn = stage.random.nextFloat() * 6.283f;
        for (int i = 0; i < count; i++) {
            double a = turn + Math.PI * 2 * i / count;
            at[i] = new float[]{sin(a) * RADIUS, cos(a) * RADIUS, (float) (a + Math.PI)};
            Bone frame = frames[i] = bone();
            for (int side = -1; side <= 1; side += 2) {
                Yard.box(frame, "stripped_dark_oak_log", side * 1.15f, 2.0f, 0, 0.34f, 4.0f, 0.34f);
                Yard.beam(frame, "stripped_dark_oak_log", side * 1.15f, 3.0f, 0, side * 0.55f, 3.95f, 0, 0.18f);
                Yard.box(frame, "polished_blackstone", side * 1.15f, 0.2f, 0, 0.6f, 0.4f, 0.6f);
            }
            Yard.box(frame, "stripped_dark_oak_log[axis=x]", 0, 4.1f, 0, 2.9f, 0.36f, 0.4f);
            Yard.box(frame, "netherite_block", 0, 4.35f, 0, 0.5f, 0.2f, 0.5f);
            // Its number, as iron studs under the foot
            for (int k = 0; k <= i; k++) Yard.box(frame, "iron_block", -0.5f + k * 0.2f, 0.45f, 0.35f, 0.1f, 0.1f, 0.1f);
            String metal = i % 3 == 0 ? "gold_block" : i % 3 == 1 ? "exposed_copper" : "raw_gold_block";
            Bone body = bodies[i] = bone();
            Yard.chain(body, 0, 0, 0, 0, -0.55f, 0, 0.1f);
            Yard.box(body, metal, 0, -0.75f, 0, 0.5f, 0.3f, 0.5f);
            Yard.box(body, metal, 0, -1.2f, 0, 0.78f, 0.62f, 0.78f);
            Yard.box(body, metal, 0, -1.66f, 0, 1.0f, 0.32f, 1.0f);
            Yard.box(body, "netherite_block", 0, -1.86f, 0, 1.12f, 0.1f, 1.12f);
            Yard.box(body, "iron_block", 0, -2.05f, 0, 0.18f, 0.34f, 0.18f);
            lamps[i] = bone();
            Yard.part(lamps[i], "shroomlight", 0, 0, 0, 0.4f, 0.4f, 0.4f).glow(0xFFD24A);
            rangAt[i] = -100;
        }
        for (int g = 0; g < gates.length; g++) {
            gates[g] = bone();
            for (float x = -11; x <= 11; x += 1.1f) {
                Yard.box(gates[g], "iron_block", x, 1.5f, 0, 0.16f, 3.0f, 0.16f);
                Yard.part(gates[g], "netherite_block", x, 0.1f, 0, 0.11f, 0.26f, 0.11f).rotY(Math.PI / 4);
            }
            Yard.box(gates[g], "polished_blackstone", 0, 1.1f, 0, 23, 0.16f, 0.24f);
            Yard.box(gates[g], "polished_blackstone", 0, 2.5f, 0, 23, 0.16f, 0.24f);
        }
        showFrom = 8;
        showGap = pace(16);
        nextGate = stage.warn() + pace(20);
    }

    /** The tick the showing of the order is over. */
    private int shown() {
        return showFrom + showGap * order.length + 4;
    }

    @Override
    protected int window() {
        return 180 + order.length * 70;
    }

    @Override
    protected String task() {
        return "Watch the bells, then ring them in the same order!";
    }

    @Override
    protected void work(int t, Frame f) {
        if (t >= nextGate) {
            double a = stage.random.nextDouble() * Math.PI;
            float x = stage.target.pos.x, z = stage.target.pos.z;
            float dx = cos(a), dz = -sin(a);
            int g = gatesUsed++ % gates.length;
            gateLine[g] = new float[]{x, z, (float) a};
            Strike s = strike(new Hit.Lane(x - dx * 11.5f, z - dz * 11.5f, x + dx * 11.5f, z + dz * 11.5f,
                    1.0f * stage.size(), 0, 3), t, lead(), 5);
            gateAt[g] = s.from;
            f.sound("block.chain.step", x, 4, z, 3f, 0.5f);
            nextGate = t + pace(stage.option("gate-ticks"));
        }
    }

    @Override
    public void onStrike(String id, Actor by) {
        int i = Integer.parseInt(id.substring(4));
        if (now < shown() || now - rangAt[i] < 8 || rungAlready(i)) return;
        rangAt[i] = now;
        // A wrong bell starts the whole peal over
        rung = i == order[rung] ? rung + 1 : 0;
    }

    @Override
    protected boolean done() {
        return rung >= order.length;
    }

    private boolean rungAlready(int i) {
        for (int k = 0; k < rung; k++) if (order[k] == i) return true;
        return false;
    }

    @Override
    protected void scene(int t, Frame f) {
        float rise = smooth(t / (stage.warn() * 0.8f));
        for (int i = 0; i < order.length; i++) {
            float drop = -5 * (1 - rise);
            f.bone(frames[i]).at(at[i][0], drop, at[i][1]).rotY(at[i][2]);
            int showing = showingAt(t);
            int since = t - rangAt[i];
            double swing = since >= 0 && since < 30 ? 0.55 * sin(since * 0.5) * (1 - since / 30f) : 0.04 * sin(t * 0.07 + i);
            if (showing == i) swing = 0.5 * sin(t * 0.6);
            f.bone(bodies[i]).at(at[i][0], 3.95f + drop, at[i][1]).rotY(at[i][2]).rotX(swing);
            boolean lit = showing == i || succeeded() || rungAlready(i);
            if (lit) f.bone(lamps[i]).at(at[i][0], 4.8f + drop, at[i][1]).rotY(t * 0.2);
            else f.bone(lamps[i]).hide();
            if (!succeeded() && t >= shown() && !rungAlready(i)) f.target("bell" + i, at[i][0], 2.3f, at[i][1], 0.8f);
            if (rangAt[i] == t - 1) {
                f.sound("block.note_block.bell", at[i][0], 3, at[i][1], 3f, PITCH[i]);
                f.sound("block.bell.use", at[i][0], 3, at[i][1], 3f, PITCH[i]);
                f.particle("WAX_ON", at[i][0], 2.4f, at[i][1], 14, 0.7f);
            }
            if (showing == i && (t - showFrom) % showGap == 0) {
                f.sound("block.note_block.bell", at[i][0], 3, at[i][1], 3f, PITCH[i]);
                f.sound("block.bell.use", at[i][0], 3, at[i][1], 3f, PITCH[i]);
                f.particle("NOTE", at[i][0], 4.9f, at[i][1], 6, 0.5f);
            }
        }
        for (int g = 0; g < gates.length; g++) {
            int since = t - gateAt[g];
            if (gateLine[g] == null || since < -lead() || since > 16 || succeeded()) {
                f.bone(gates[g]).hide();
                continue;
            }
            float y = since < -6 ? 6.5f + 0.1f * sin(t * 1.9) : since < 0 ? 6.5f * (-since / 6f)
                    : since > 10 ? -(since - 10) * 0.55f : 0;
            f.bone(gates[g]).at(gateLine[g][0], y, gateLine[g][1]).rotY(gateLine[g][2]);
            if (since == 0) {
                f.sound("block.anvil.land", gateLine[g][0], 0, gateLine[g][1], 2f, 0.6f);
                f.particle("CRIT", gateLine[g][0], 0.3f, gateLine[g][1], 30, 2);
            }
        }
        if (!succeeded() && t % 40 == 0) f.sound("block.bell.resonate", 0, 4, 0, 2f, 0.5f);
        if (!succeeded() && t % 5 == 0) {
            double a = t * 0.09;
            f.dust(0xFF3020, sin(a) * 10.5f, 0.4f, cos(a) * 10.5f, 6, 0.2f, 1.5f);
            f.dust(0xFF3020, -sin(a) * 10.5f, 0.4f, -cos(a) * 10.5f, 6, 0.2f, 1.5f);
        }
    }

    /** Which bell is showing itself at this moment, or -1. */
    private int showingAt(int t) {
        int k = (t - showFrom) / showGap;
        return t >= showFrom && k < order.length && (t - showFrom) % showGap < showGap - 3 ? order[k] : -1;
    }

    @Override
    protected Coach job(int t, Actor me) {
        if (t < shown() + 4) return new Coach(null, null, false, false, false, "Watch the order");
        if (rung >= order.length) return Coach.NONE;
        int i = order[rung];
        float back = 2 / RADIUS;
        Coach go = Coach.run(at[i][0] * (1 - back), at[i][1] * (1 - back), "Ring the next bell")
                .lookingAt(at[i][0], at[i][1]);
        return me.distanceXZ(at[i][0], at[i][1]) <= 3.4f ? go.striking("bell" + i) : go;
    }
}
