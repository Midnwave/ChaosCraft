package com.blockforge.chaoscraft.modes.chain.attacks.unique;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.List;

/**
 * A runaway chain is paying out across the yard, its great hook skating about. Stand on the hook until the
 * ratchet bites, hopping each crack that runs down from the reel. A prisoner in irons weighs more and pins
 * it sooner.
 */
public class AnchorMan extends CellTask {
    private Bone reel, drum, hook, gauge;
    private Bone[] chain;
    private float angle0, dx, dz, grip, needed, x, z;
    private int dir, nextCrack, nextFall;
    private boolean holding;

    @Override
    protected void make() {
        needed = stage.option("grip-ticks");
        angle0 = stage.random.nextFloat() * 6.283f;
        dir = stage.random.nextBoolean() ? 1 : -1;
        double a = angle0 + Math.PI;
        dx = sin(a) * 10;
        dz = cos(a) * 10;
        nextCrack = stage.warn() + pace(40);
        nextFall = stage.warn() + pace(100);

        reel = bone();
        Irons.box(reel, "polished_blackstone_bricks", 0, 0.3f, 0, 3.0f, 0.6f, 1.6f);
        for (int side = -1; side <= 1; side += 2) Irons.post(reel, side * 1.3f, 0, 2.8f, 0.35f);
        drum = bone();
        Irons.box(drum, "stripped_spruce_log[axis=x]", 0, 0, 0, 2.3f, 1.1f, 1.1f);
        Irons.box(drum, "stripped_spruce_log[axis=x]", 0, 0, 0, 2.2f, 1.1f, 1.1f).rotX(Math.PI / 4);
        for (int i = -1; i <= 1; i++) Irons.box(drum, "iron_chain[axis=x]", i * 0.7f, 0, 0, 0.5f, 1.3f, 1.3f);
        hook = bone();
        float s = size();
        Irons.box(hook, "iron_block", 0, 0.14f, 0, 0.28f, 0.24f, 1.8f * s);
        for (int side = -1; side <= 1; side += 2) {
            Irons.beam(hook, "iron_block", 0, 0.14f, -0.9f * s, side * 0.85f * s, 0.14f, -0.2f * s, 0.24f);
            Irons.beam(hook, "netherite_block", side * 0.85f * s, 0.14f, -0.2f * s, side * 0.75f * s, 0.14f, 0.4f * s, 0.18f);
        }
        Irons.ring(hook, "netherite_block", 0.3f, 8, 0.14f, 0.2f, 0.14f);
        gauge = bone();
        Irons.box(gauge, "lime_concrete", 0, 0.5f, 0, 0.3f, 1.0f, 0.3f);
        chain = Irons.rope(this::bone, 12, 0.3f);
        place(0);
    }

    private float[] at(int t) {
        int since = Math.max(0, t - stage.warn());
        float a = angle0 + dir * 0.012f * stage.speed() * since;
        float r = 5.5f + 1.1f * sin(since * 0.03f * stage.speed());
        return new float[]{sin(a) * r, cos(a) * r};
    }

    private void place(int t) {
        float[] p = at(t);
        x = p[0];
        z = p[1];
    }

    @Override
    protected int window() {
        return real(150 + needed * 2.4f);
    }

    @Override
    protected String task() {
        return "Stand on the hook until it holds!";
    }

    @Override
    protected float yardRadius() {
        return 11;
    }

    @Override
    protected void work(int t, Frame f) {
        place(t);
        holding = false;
        if (t < stage.warn()) return;
        for (Actor actor : stage.actors) {
            if (actor.distanceXZ(x, z) > 1.5f * size() || actor.air > 1.3f) continue;
            grip += 1 + 0.5f * Math.min(2, stage.stacks(actor));
            holding = true;
            break;
        }
        if (t >= nextCrack) {
            f.sound("block.chain.fall", dx, 1, dz, 3f, 0.6f);
            nextCrack = t + pace(stage.option("crack-ticks"));
            crack(t + lead() - 20);
        }
        if (t >= nextFall) {
            strike(new Hit.Circle(stage.target.pos.x, stage.target.pos.z, 1.0f, 0, 2.4f), t, lead(), 4);
            nextFall = t + pace(120);
        }
    }

    private final java.util.List<Integer> cracks = new java.util.ArrayList<>();

    private void crack(int from) {
        cracks.add(from);
    }

    @Override
    protected boolean done() {
        return grip >= needed;
    }

    @Override
    protected void sweeps(int t, List<Hit> out) {
        for (int from : cracks) {
            float r = (t - from) * 0.34f;
            if (r > 0.5f && r < 20) out.add(new Hit.Ring(dx, dz, r, 0.5f, 0, 0.5f));
        }
    }

    @Override
    protected void scene(int t, Frame f) {
        float rise = smooth(t / (stage.warn() * 0.8f));
        float sink = -5 * (1 - rise);
        double facing = Math.atan2(-dx, -dz);
        f.bone(reel).at(dx, sink, dz).rotY(facing);
        float left = Math.max(0, 1 - grip / needed);
        f.bone(drum).at(dx, 1.8f + sink, dz).rotY(facing).rotX(holding ? Math.sin(t * 0.9) * 0.08 : t * 0.3 * left);
        float drop = t < stage.warn() ? 6 * (1 - smooth(t / (float) stage.warn())) : 0;
        double heading = Math.atan2(x - dx, z - dz);
        float shake = holding && !succeeded() ? 0.06f * sin(t * 2.4) : 0;
        f.bone(hook).at(x + shake, drop, z).rotY(heading + Math.PI);
        Irons.stretch(f, chain, dx, 1.8f + sink, dz, x, 0.2f + drop, z);
        f.bone(gauge).at(x, 2.0f, z).scale(1, Math.max(0.03f, Math.min(1, grip / needed)) * 1.6f, 1);
        if (succeeded() || t < stage.warn()) f.bone(gauge).hide();
        if (t % 4 == 0 && !succeeded()) {
            for (int i = 0; i < 16; i++) {
                double a = Math.PI * 2 * i / 16;
                f.dust(holding ? 0x60FF60 : 0xFFD24A, x + sin(a) * 1.5f * size(), 0.15f, z + cos(a) * 1.5f * size(), 1, 0, 1.1f);
            }
        }
        if (holding && t % 8 == 0) f.sound("block.lever.click", x, 0.3f, z, 3f, 0.6f + grip / needed);
        for (int from : cracks) {
            float r = (t - from) * 0.34f;
            if (r <= 0.5f || r >= 20 || t % 2 != 0 || succeeded()) continue;
            for (int i = 0; i < 40; i++) {
                double a = facing - 1.4 + 2.8 * i / 39;
                float px = dx + sin(a) * r, pz = dz + cos(a) * r;
                if (Math.hypot(px, pz) <= yardRadius()) f.particle("CRIT", px, 0.2f, pz, 2, 0.1f);
            }
        }
    }

    @Override
    protected Coach job(int t, Actor me) {
        float[] p = at(t + 8);
        return Coach.run(p[0], p[1], "Stay on the hook");
    }
}
