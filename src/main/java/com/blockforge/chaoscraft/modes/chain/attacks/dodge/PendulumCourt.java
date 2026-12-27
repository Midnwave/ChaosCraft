package com.blockforge.chaoscraft.modes.chain.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;
import org.joml.Vector3f;

/**
 * Three giant anchors swing across a narrow court, each in its own time. A golden key shows which half
 * of the court will be spared when the floor blows. Time your way through the swings to reach it.
 */
public class PendulumCourt extends DodgeScript {
    private static final float[] LANES = {-3, 0, 3};
    private static final float[] PERIODS = {52, 44, 60};
    private static final float PIVOT = 9;
    private static final float ARM = 8.2f;
    private static final double SWING = Math.toRadians(60);
    private static final int ROUNDS = 3;
    private static final int ROUND = 70;
    private static final int BLAST = 8;

    private final Bone[] anchors = new Bone[LANES.length];
    private final float[] offsets = new float[LANES.length];
    private Bone frameBone, key, safe, doomed, fire;
    private int half;

    @Override
    protected void build() {
        for (int i = 0; i < LANES.length; i++) {
            offsets[i] = stage.random.nextBoolean() ? 1 : -1;
            Bone anchor = bone();
            for (Part part : Shapes.chain(new Vector3f(0, 0, 0), new Vector3f(0, -ARM + 0.9f, 0), 0.2f)) {
                anchor.add(part.ghost());
            }
            anchor.add(Part.box("iron_block", 0, -ARM, 0, 2.6f, 0.6f, 0.7f));
            anchor.add(Part.box("netherite_block", 0, -ARM + 0.6f, 0, 0.5f, 1.3f, 0.6f));
            for (int side = -1; side <= 1; side += 2) {
                anchor.add(Part.box("iron_block", side * 1.3f, -ARM + 0.45f, 0, 0.4f, 0.8f, 0.6f).rotZ(side * 0.2));
            }
            anchor.add(Part.box("gold_block", 0, -ARM + 1.35f, 0, 0.9f, 0.3f, 0.5f).ghost());
            anchors[i] = anchor;
        }
        frameBone = bone();
        for (float z : LANES) {
            for (int side = -1; side <= 1; side += 2) {
                frameBone.add(Part.box("dark_oak_log", side * 8.6f, PIVOT / 2, z, 0.5f, PIVOT, 0.5f).ghost());
            }
            frameBone.add(Part.box("dark_oak_log[axis=x]", 0, PIVOT + 0.2f, z, 17.7f, 0.5f, 0.5f).ghost());
        }
        key = bone();
        key.add(Part.box("gold_block", 0, 0, 0, 0.3f, 1.3f, 0.3f).glow(0xFFD24A).ghost());
        for (Part part : Shapes.ring("gold_block", 0.45f, 10, 0.2f, 0.2f, 0)) key.add(part.rotX(Math.PI / 2).ghost());
        key.add(Part.box("gold_block", 0.28f, -0.6f, 0, 0.4f, 0.2f, 0.25f).glow(0xFFD24A).ghost());
        safe = bone().add(Part.box("lime_stained_glass", 0, 0.1f, 3.6f, 3.8f, 0.06f, 6.6f).ghost());
        doomed = bone().add(Part.box("red_stained_glass", 0, 0.1f, 3.6f, 3.8f, 0.06f, 6.6f).ghost());
        fire = bone();
        fire.add(Part.box("orange_stained_glass", 0, 1.2f, 3.65f, 4.4f, 2.4f, 6.7f));
        fire.add(Part.box("shroomlight", 0, 0.3f, 2, 2.5f, 0.6f, 1.6f).ghost());
        fire.add(Part.box("magma_block", 0, 0.4f, 5, 3.0f, 0.8f, 1.6f).ghost());
        rail(fence(0));
    }

    @Override
    public Fence fence(int t) {
        return Fence.box(0, 0, 2, 7);
    }

    private int endOf(int round) {
        return stage.warn() + (round + 1) * ROUND;
    }

    private int roundAt(int t) {
        int round = 0;
        while (round + 1 < ROUNDS && t >= endOf(round) + BLAST) round++;
        return round;
    }

    @Override
    public int duration() {
        return endOf(ROUNDS - 1) + BLAST + 10;
    }

    /** Which end the key is at this round: +1 toward +z, -1 toward -z. */
    private int end(int round) {
        return round % 2 == 0 ? half : -half;
    }

    private double angle(int i, int t) {
        double period = PERIODS[i] / stage.speed();
        return offsets[i] * SWING * cos(Math.PI * 2 * Math.max(0, t - stage.warn()) / period);
    }

    @Override
    protected void frame(int t, Frame f) {
        int warn = stage.warn();
        // The key starts at the far end from the target
        if (half == 0) {
            half = stage.target.pos.z > 0.1f ? -1 : stage.target.pos.z < -0.1f ? 1 : stage.random.nextBoolean() ? 1 : -1;
        }
        int round = roundAt(t);
        boolean done = t >= endOf(ROUNDS - 1) + BLAST;
        int end = end(round);
        float rise = smooth(t / (warn * 0.7f));
        float lift = 12 * (1 - rise);
        boolean live = t >= warn && !done;

        f.bone(frameBone).at(0, lift, 0);
        for (int i = 0; i < LANES.length; i++) {
            double a = angle(i, t);
            Frame.State state = f.bone(anchors[i]).at(0, PIVOT + lift, LANES[i]).rotZ(a);
            if (live) state.danger();
            if (live && Math.abs(a) < 0.1 && t % 2 == 0) f.sound("entity.player.attack.sweep", 0, 1, LANES[i], 2f, 0.5f);
        }

        boolean blasting = !done && t >= endOf(round) && t < endOf(round) + BLAST;
        double flip = end > 0 ? 0 : Math.PI;
        f.bone(key).at(0, 1.6f + 0.25f * sin(t * 0.15), end * 5.6f).rotY(t * 0.1).scale(done ? 0 : 1);
        Frame.State lime = f.bone(safe).at(0, 0, 0).rotY(flip);
        if (done) lime.hide();
        int left = endOf(round) - t;
        Frame.State red = f.bone(doomed).at(0, 0, 0).rotY(flip + Math.PI);
        if (done || blasting || left < 16 && t % 4 < 2) red.hide();
        Frame.State flames = f.bone(fire).at(0, 0, 0).rotY(flip + Math.PI);
        if (blasting) flames.scale(1, smooth((t - endOf(round) + 1) / 3f), 1).danger();
        else flames.hide();

        if (done) return;
        if (t == 0) f.sound("block.chain.place", 0, 5, 0, 3f, 0.5f);
        if (t == (round == 0 ? warn : endOf(round - 1) + BLAST)) {
            f.sound("block.note_block.bell", 0, 2, end * 5.6f, 3f, 1.4f);
            f.notice("Get to the key's end of the court", 0xFFD24A);
        }
        if (left > 0 && left <= 30 && left % 10 == 0) f.sound("block.note_block.hat", 0, 2, -end * 4, 3f, 0.6f);
        if (t == endOf(round)) {
            f.sound("entity.generic.explode", 0, 1, -end * 4, 3f, 0.7f);
            f.particle("LAVA", 0, 0.5f, -end * 3.5f, 40, 2.5f);
        }
    }

    /** Is this lane safe to walk through, for the next so many ticks, at this distance from the middle? */
    private boolean clear(int lane, int t, int ticks, float x) {
        for (int k = 0; k <= ticks; k++) {
            double a = angle(lane, t + k);
            // The head swings out and up: it matters only while low enough and near in x
            float headX = ARM * sin(a);
            float headY = PIVOT - ARM * cos(a);
            if (headY < 2.6f && Math.abs(headX - x) < 2.0f) return false;
        }
        return true;
    }

    @Override
    public Coach coach(int t, Actor me) {
        if (half == 0) return Coach.NONE;
        int end = end(roundAt(t));
        float z = me.pos.z;
        float x = Math.max(-1.5f, Math.min(1.5f, me.pos.x));
        float goal = end * 1.5f;
        // Inside a lane: carry on through if there is time, else back out the way we came
        for (int i = 0; i < LANES.length; i++) {
            if (Math.abs(z - LANES[i]) < 0.85f) {
                float way = goal >= z ? 1 : -1;
                int left = (int) Math.ceil(Math.abs(LANES[i] + way * 0.85f - z) / Sim.SPRINT) + 1;
                boolean on = clear(i, t, left, x);
                float to = LANES[i] + (on ? way : Math.signum(z - LANES[i])) * 1.5f;
                return Coach.run(x, to, "Out from under the anchor");
            }
        }
        if (z * end >= 1.0f) return Coach.go(x, z, "Stay in this gap until the key moves");
        // The next lane on the way
        int next = -1;
        for (int i = 0; i < LANES.length; i++) {
            boolean between = (LANES[i] - z) * (goal - z) > 0 && Math.abs(LANES[i] - z) < Math.abs(goal - z);
            if (between && (next < 0 || Math.abs(LANES[i] - z) < Math.abs(LANES[next] - z))) next = i;
        }
        if (next < 0) return Coach.run(x, goal, "Head for the key");
        float past = Math.abs(LANES[next] - z) + 0.9f;
        int needed = (int) Math.ceil(past / Sim.SPRINT) + 1;
        if (t < stage.warn() || clear(next, t, needed, x)) {
            return Coach.run(x, LANES[next] + Math.signum(goal - z) * 1.5f, "Now! Across");
        }
        return Coach.go(x, LANES[next] - Math.signum(goal - z) * 1.5f, "Wait for the swing to pass");
    }
}
