package com.blockforge.chaoscraft.modes.chain.attacks.unique;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.List;

/**
 * One long chain is threaded from a winch through every post in the yard. Follow it: walk to the posts in
 * the order it runs and each lets go. Touch one out of turn and it all threads itself again, while the
 * slack end sweeps round at ankle height.
 */
public class FollowTheChain extends CellTask {
    private static final float POSTS = 6.6f, HIGH = 2.4f, TAIL = 4.4f;

    private Bone winch, sweep;
    private Bone[] post, lamp;
    private Bone[][] run;
    private float[][] spot;
    private int[] order;
    private float wx, wz, sweepFrom, spin;
    private int count, done, resetAt = -100, nextFall;
    private boolean punish, punished, offAll = true;

    @Override
    protected void make() {
        count = Math.round(stage.option("posts"));
        post = new Bone[count];
        lamp = new Bone[count];
        run = new Bone[count][];
        spot = new float[count][];
        order = new int[count];
        double turned = stage.random.nextDouble() * Math.PI * 2;
        for (int i = 0; i < count; i++) {
            double a = turned + Math.PI * 2 * i / count;
            spot[i] = new float[]{sin(a) * POSTS, cos(a) * POSTS};
            order[i] = i;
            post[i] = bone();
            Irons.post(post[i], 0, 0, HIGH, 0.35f);
            Irons.ring(post[i], "polished_blackstone", 1.1f, 14, 0.14f, 0.08f, 0.04f);
            lamp[i] = bone();
            Irons.box(lamp[i], "verdant_froglight", 0, 0, 0, 0.45f, 0.45f, 0.45f).glow(0x40FF60);
        }
        for (int i = count - 1; i > 0; i--) {
            int j = stage.random.nextInt(i + 1);
            int swap = order[i];
            order[i] = order[j];
            order[j] = swap;
        }
        for (int i = 0; i < count; i++) run[i] = Irons.rope(this::bone, 8, 0.2f);
        double a = turned + Math.PI / count;
        wx = sin(a) * 9.2f;
        wz = cos(a) * 9.2f;
        winch = bone();
        Irons.box(winch, "polished_blackstone_bricks", 0, 0.3f, 0, 1.6f, 0.6f, 1.2f);
        for (int side = -1; side <= 1; side += 2) Irons.post(winch, side * 0.75f, 0, 2.0f, 0.25f);
        Irons.box(winch, "stripped_spruce_log[axis=x]", 0, 1.5f, 0, 1.3f, 0.8f, 0.8f);
        Irons.box(winch, "redstone_lamp", 0, 2.6f, 0, 0.5f, 0.5f, 0.5f).glow(0xFF4040);
        sweep = bone();
        for (float d = TAIL; d < 9; d += 0.8f) Irons.box(sweep, "iron_chain[axis=z]", 0, 0.22f, d, 0.4f, 0.4f, 0.85f);
        Irons.orb(sweep, "netherite_block", 0, 0.25f, 9.2f, 0.3f);
        Irons.orb(sweep, "iron_block", 0, 0.22f, TAIL, 0.22f);
        sweepFrom = stage.random.nextFloat() * 6.283f;
        // Never so slow that a hop cannot clear it
        spin = Math.max(0.03f, stage.option("sweep-speed") * stage.speed()) * (stage.random.nextBoolean() ? 1 : -1);
        nextFall = stage.warn() + pace(70);
    }

    @Override
    protected int window() {
        return real(100 + count * 75);
    }

    @Override
    protected String task() {
        return "Follow the chain from the red lamp!";
    }

    @Override
    protected float yardRadius() {
        return 10.5f;
    }

    @Override
    protected void work(int t, Frame f) {
        if (t < stage.warn()) return;
        for (Actor actor : stage.actors) {
            if (done >= count || actor.air > 1.3f) continue;
            if (actor.distanceXZ(spot[order[done]][0], spot[order[done]][1]) <= 1.4f) {
                done++;
                offAll = false;
                f.sound("block.chain.break", actor.pos.x, 1, actor.pos.z, 3f, 0.9f + done * 0.1f);
                continue;
            }
            for (int k = done + 1; k < count; k++) {
                if (actor.distanceXZ(spot[order[k]][0], spot[order[k]][1]) > 1.05f) continue;
                if (done > 0 || offAll) resetAt = t;
                offAll = false;
                done = 0;
                if (!punished) punish = punished = true;
            }
        }
        if (punish) {
            load(f);
            f.sound("block.chain.fall", 0, 2, 0, 3f, 0.5f);
            punish = false;
        }
        if (t >= nextFall) {
            strike(new Hit.Circle(stage.target.pos.x, stage.target.pos.z, 1.3f * size(), 0, 2.4f), t, lead(), 4);
            nextFall = t + pace(90);
        }
    }

    @Override
    protected boolean done() {
        return done >= count;
    }

    private float sweepAngle(int t) {
        return sweepFrom + spin * Math.max(0, t - stage.warn());
    }

    @Override
    protected void sweeps(int t, List<Hit> out) {
        float a = sweepAngle(t);
        out.add(new Hit.Lane(sin(a) * TAIL, cos(a) * TAIL, sin(a) * 9.2f, cos(a) * 9.2f, 0.3f, 0, 0.45f));
    }

    @Override
    protected void scene(int t, Frame f) {
        float rise = smooth(t / (stage.warn() * 0.8f));
        float sink = -4 * (1 - rise);
        f.bone(winch).at(wx, sink, wz).rotY(Math.atan2(-wx, -wz));
        for (int i = 0; i < count; i++) {
            f.bone(post[i]).at(spot[i][0], sink, spot[i][1]);
            boolean freed = false;
            for (int k = 0; k < done; k++) freed |= order[k] == i;
            if (freed) f.bone(lamp[i]).at(spot[i][0], HIGH + 0.6f, spot[i][1]).rotY(t * 0.15);
            else f.bone(lamp[i]).hide();
        }
        float fromX = wx, fromZ = wz, fromY = 1.9f;
        for (int k = 0; k < count; k++) {
            float[] to = spot[order[k]];
            if (k < done) Irons.hide(f, run[k]);
            else {
                float shiver = t < resetAt + 16 ? 0.15f * sin(t * 2.2) : 0;
                Irons.stretch(f, run[k], fromX, fromY + sink, fromZ, to[0], HIGH + 0.15f + sink + shiver, to[1]);
                // Beads of light run along the chain the way it is threaded
                float u = (t % 20) / 20f;
                if (t % 2 == 0 && !succeeded()) {
                    f.dust(k == done ? 0xFFD24A : 0xC8C8D8, lerp(fromX, to[0], u), lerp(fromY, HIGH + 0.15f, u),
                            lerp(fromZ, to[1], u), 2, 0.08f, 1.3f);
                }
            }
            fromX = to[0];
            fromZ = to[1];
            fromY = HIGH + 0.15f;
        }
        f.bone(sweep).at(0, -1.4f * (1 - rise), 0).rotY(sweepAngle(t));
        if (t >= stage.warn() && t % 2 == 0 && !succeeded()) {
            float a = sweepAngle(t);
            f.particle("CRIT", sin(a) * 9, 0.25f, cos(a) * 9, 3, 0.25f);
        }
    }

    @Override
    protected Coach job(int t, Actor me) {
        if (t < stage.warn() || done >= count) return Coach.NONE;
        float[] to = spot[order[done]];
        return Coach.run(to[0] * 0.9f, to[1] * 0.9f, "The next post on the chain");
    }

    /**
     * Whether the slack end reaches a spot within some ticks: where you stand, or where your next steps
     * towards (toX, toZ) take you.
     */
    private boolean swept(int t, Actor me, float toX, float toZ, int within) {
        float dx = toX - me.pos.x, dz = toZ - me.pos.z;
        float far = (float) Math.hypot(dx, dz);
        for (int k = 0; k <= within; k++) {
            float a = sweepAngle(t + k);
            float u = far < 1e-4f ? 0 : Math.min(far, Sim.SPRINT * k) / far;
            if (fromLine(me.pos.x + dx * u, me.pos.z + dz * u, sin(a) * TAIL, cos(a) * TAIL, sin(a) * 9.2f,
                    cos(a) * 9.2f) <= 0.5f) return true;
        }
        return false;
    }

    @Override
    public Coach coach(int t, Actor me) {
        Coach out = super.coach(t, me);
        if (t < stage.warn() || succeeded()) return out;
        float x = me.pos.x, z = me.pos.z;
        // Stop, hop it where you are as it gets to you, and never walk after it
        if (me.air > 0.001f && swept(t, me, x, z, 8)) return Coach.run(x, z, "Let it pass");
        if (me.air > 0.001f) return out;
        if (swept(t, me, x, z, 2)) return Coach.run(x, z, "Jump!").andJump();
        boolean walkingIn = out.x() != null && swept(t, me, out.x(), out.z(), 7);
        if (walkingIn) return Coach.run(x, z, "Wait for it");
        return new Coach(out.x(), out.z(), false, out.sneak(), out.sprint(), out.tip(), out.look(), out.strike());
    }
}
