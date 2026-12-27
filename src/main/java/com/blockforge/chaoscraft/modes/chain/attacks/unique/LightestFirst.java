package com.blockforge.chaoscraft.modes.chain.attacks.unique;

import com.blockforge.chaoscraft.api.rig.*;

/**
 * Iron weights of every size hang round you from a gallows ring. Knock them down lightest first; one out
 * of turn and they are all hauled back up. The overseer bowls a great ball through you meanwhile.
 */
public class LightestFirst extends CellTask {
    private static final float HANG = 5, TOP = 5.4f;

    private Bone frame, roller;
    private Bone[] weight;
    private Bone[][] chain;
    private float[][] spot;
    private int[] fellAt;
    private int count, next, resetAt = -100, struckAt = -100, nextBall;
    private boolean punish, punished;

    @Override
    protected void make() {
        count = Math.round(stage.option("weights"));
        weight = new Bone[count];
        chain = new Bone[count][];
        spot = new float[count][];
        fellAt = new int[count];
        int[] place = new int[count];
        for (int i = 0; i < count; i++) place[i] = i;
        for (int i = count - 1; i > 0; i--) {
            int j = stage.random.nextInt(i + 1);
            int swap = place[i];
            place[i] = place[j];
            place[j] = swap;
        }
        double turned = stage.random.nextDouble() * Math.PI * 2;
        for (int i = 0; i < count; i++) {
            double a = turned + Math.PI * 2 * place[i] / count;
            spot[i] = new float[]{sin(a) * HANG, cos(a) * HANG};
            weight[i] = bone();
            Irons.ball(weight[i], radius(i));
            chain[i] = Irons.rope(this::bone, 4, 0.14f);
        }
        frame = bone();
        Irons.ring(frame, "dark_oak_planks", HANG, 28, 0.4f, 0.3f, TOP + 0.15f);
        for (int i = 0; i < 4; i++) {
            double a = turned + Math.PI / 4 + Math.PI / 2 * i;
            Irons.post(frame, sin(a) * (HANG + 1.3f), cos(a) * (HANG + 1.3f), TOP, 0.35f);
            Irons.beam(frame, "dark_oak_planks", sin(a) * (HANG + 1.3f), TOP, cos(a) * (HANG + 1.3f),
                    sin(a) * HANG, TOP + 0.15f, cos(a) * HANG, 0.25f);
        }
        roller = bone();
        Irons.ball(roller, 0.9f * size());
        nextBall = stage.warn() + pace(55);
    }

    /** Each one is plainly bigger than the one before it, however many there are. */
    private float radius(int rank) {
        return 0.2f + rank * (0.7f / Math.max(2, count - 1));
    }

    @Override
    protected int window() {
        return real(110 + count * 60);
    }

    @Override
    protected String task() {
        return "Punch the weights, smallest first!";
    }

    @Override
    protected float yardRadius() {
        return 10;
    }

    @Override
    protected void work(int t, Frame f) {
        if (t < stage.warn()) return;
        for (int i = next; i < count; i++) {
            f.target("weight" + i, spot[i][0], 1.3f, spot[i][1], Math.max(0.5f, radius(i)));
        }
        if (punish) {
            load(f);
            punish = false;
        }
        if (t >= nextBall) {
            double a = stage.random.nextDouble() * Math.PI * 2;
            float x = stage.target.pos.x, z = stage.target.pos.z;
            strike(new Hit.Lane(x - sin(a) * 9, z - cos(a) * 9, x + sin(a) * 9, z + cos(a) * 9, 1.8f * size(), 0, 2.4f),
                    t, lead(), 8);
            nextBall = t + pace(stage.option("ball-ticks"));
        }
    }

    @Override
    public void onStrike(String id, Actor by) {
        if (!id.startsWith("weight") || now - struckAt < 8) return;
        int which = Integer.parseInt(id.substring(6));
        struckAt = now;
        if (which == next) {
            fellAt[which] = now;
            next++;
        } else if (which > next) {
            next = 0;
            resetAt = now;
            if (!punished) punish = punished = true;
        }
    }

    @Override
    protected boolean done() {
        return next >= count;
    }

    @Override
    protected void scene(int t, Frame f) {
        float rise = smooth(t / (stage.warn() * 0.8f));
        float sink = -7 * (1 - rise);
        f.bone(frame).at(0, sink, 0);
        for (int i = 0; i < count; i++) {
            boolean down = i < next;
            float sway = down ? 0 : 0.18f * sin(t * 0.07 + i * 1.9);
            float x = spot[i][0] + sway * spot[i][1] / HANG, z = spot[i][1] - sway * spot[i][0] / HANG;
            float y = down ? Math.max(radius(i), 1.3f - (t - fellAt[i]) * 0.2f)
                    : 1.3f + Math.max(0, 1 - (t - resetAt) / 10f) * 1.5f;
            f.bone(weight[i]).at(x, y + sink, z).rotY(i);
            if (down) Irons.hide(f, chain[i]);
            else Irons.stretch(f, chain[i], x, y + radius(i) * 1.2f + sink, z, spot[i][0], TOP + sink, spot[i][1]);
            if (down && t == fellAt[i] + 5) {
                f.sound("block.anvil.land", x, 0, z, 2f, 1.4f - radius(i));
                f.particle("CAMPFIRE_COSY_SMOKE", x, 0.2f, z, 8, 0.5f);
            }
        }
        if (t == resetAt + 1) f.sound("block.chain.fall", 0, 3, 0, 3f, 0.5f);
        // The bowled ball crosses the yard along its line as the line strikes
        Strike rolling = null;
        for (Strike strike : strikes) {
            if (t >= strike.from - 14 && t < strike.to + 6) rolling = strike;
        }
        if (rolling != null && rolling.zone instanceof Hit.Lane lane && !succeeded()) {
            float u = (t - rolling.from + 14) / 28f;
            float r = 0.9f * size();
            f.bone(roller).at(lerp(lane.x1(), lane.x2(), u), r, lerp(lane.z1(), lane.z2(), u))
                    .rotY(Math.atan2(lane.x2() - lane.x1(), lane.z2() - lane.z1())).rotX(t * 0.6);
        } else {
            f.bone(roller).hide();
        }
    }

    @Override
    protected Coach job(int t, Actor me) {
        if (t < stage.warn() || next >= count) return Coach.NONE;
        float x = spot[next][0], z = spot[next][1];
        Coach go = Coach.run(x * 0.58f, z * 0.58f, "The next smallest").lookingAt(x, z);
        return me.distanceXZ(x, z) <= 3.5f && t - struckAt >= 8 ? go.striking("weight" + next) : go;
    }
}
