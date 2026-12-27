package com.blockforge.chaoscraft.modes.chain.attacks.unique;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Everyone is run onto one chain, and the turnkey wheels its ring bolt round the yard. When the great bell
 * tolls, be gathered within reach of the bolt or be wrenched off your feet. They take it toward whoever is
 * heaviest with irons.
 */
public class OneChainOneFate extends CellTask {
    private float[][] spot;
    private int[] toll;
    private Bone bolt, ring, bell, turnkey;
    private Bone[][] leads;
    private int tolls, rung, gap, nextFall, rangAt = -100;
    private float reach;
    private boolean punished;
    private final Set<UUID> caughtOut = new HashSet<>();

    @Override
    protected void make() {
        tolls = Math.round(stage.option("tolls"));
        gap = Math.max(70, pace(stage.option("toll-ticks")));
        reach = 2.3f * size();
        spot = new float[tolls][];
        toll = new int[tolls];
        for (int i = 0; i < tolls; i++) toll[i] = stage.warn() + gap * (i + 1) - 10;

        bolt = bone();
        Irons.box(bolt, "netherite_block", 0, 0.2f, 0, 0.9f, 0.4f, 0.9f);
        Irons.box(bolt, "iron_block", 0, 0.7f, 0, 0.26f, 0.7f, 0.26f);
        for (int i = 0; i < 8; i++) {
            double a = Math.PI * 2 * i / 8;
            Irons.box(bolt, "gold_block", sin(a) * 0.38f, 1.3f + cos(a) * 0.38f, 0, 0.2f, 0.2f, 0.2f).glow(0xFFD24A);
        }
        ring = bone();
        Irons.ring(ring, "iron_block", reach, 30, 0.2f, 0.12f, 0.06f);
        bell = bone();
        Irons.box(bell, "bell", 0, 0, 0, 1.6f, 1.6f, 1.6f);
        Irons.chain(bell, 0, 0.8f, 0, 0, 2.8f, 0, 0.16f);
        turnkey = bone();
        Irons.warder(turnkey, 1.0f);
        leads = new Bone[4][];
        for (int i = 0; i < leads.length; i++) leads[i] = Irons.rope(this::bone, 6, 0.14f);
        nextFall = stage.warn() + pace(50);
        next(0, 0, 0);
    }

    /** Where the bolt is taken for one toll: a fair walk from where it was, leaning to the most loaded. */
    private void next(int i, float fromX, float fromZ) {
        Actor heavy = stage.target;
        for (Actor actor : stage.actors) if (stage.stacks(actor) > stage.stacks(heavy)) heavy = actor;
        float[] best = null;
        float score = 1e9f;
        for (int tries = 0; tries < 24; tries++) {
            double a = stage.random.nextDouble() * Math.PI * 2;
            float r = 4 + stage.random.nextFloat() * 3;
            float x = sin(a) * r, z = cos(a) * r;
            float hop = (float) Math.hypot(x - fromX, z - fromZ);
            if (hop < 4 || hop > 9) continue;
            float s = stage.stacks(heavy) > 0 ? heavy.distanceXZ(x, z) : tries;
            if (s < score) {
                score = s;
                best = new float[]{x, z};
            }
        }
        spot[i] = best != null ? best : new float[]{-fromX * 0.5f + 4.5f, -fromZ * 0.5f};
    }

    @Override
    protected int window() {
        return real(gap * tolls);
    }

    @Override
    protected String task() {
        return "Gather at the bolt before each toll!";
    }

    @Override
    protected float yardRadius() {
        return 11;
    }

    @Override
    protected void work(int t, Frame f) {
        if (rung < tolls && t == toll[rung]) {
            for (Actor actor : stage.actors) {
                if (actor.distanceXZ(spot[rung][0], spot[rung][1]) <= reach) continue;
                Irons.catchOut(f, actor);
                caughtOut.add(actor.id);
                if (!punished) {
                    punished = true;
                    f.affect("shackles", 1, actor.pos.x, actor.pos.z, 0.5f);
                }
            }
            rangAt = t;
            rung++;
            if (rung < tolls) next(rung, spot[rung - 1][0], spot[rung - 1][1]);
        }
        if (t >= nextFall && rung < tolls && t + lead() + 16 < toll[rung]) {
            strike(new Hit.Circle(stage.target.pos.x, stage.target.pos.z, 1.3f, 0, 2.4f), t, lead(), 4);
            nextFall = t + pace(60);
        }
    }

    /** Only those who were there for every toll get a shackle struck off. */
    @Override
    protected boolean earned(Actor actor) {
        return !caughtOut.contains(actor.id);
    }

    @Override
    protected boolean done() {
        return rung >= tolls;
    }

    @Override
    protected void scene(int t, Frame f) {
        float rise = smooth(t / (stage.warn() * 0.8f));
        int i = Math.min(rung, tolls - 1);
        // Wheeled from where the last toll rang to where the next will
        float[] to = spot[i];
        float[] from = i == 0 ? to : spot[i - 1];
        float u = rung >= tolls || i == 0 ? 1 : smooth((t - rangAt) / 30f);
        float x = lerp(from[0], to[0], u), z = lerp(from[1], to[1], u);
        float sink = -3 * (1 - rise);
        f.bone(bolt).at(x, sink, z).rotY(t * 0.05);
        f.bone(ring).at(x, sink, z).rotY(-t * 0.03);
        double a = Math.atan2(x, z);
        f.bone(turnkey).at(x + sin(a) * (reach + 1), sink * 1.5f, z + cos(a) * (reach + 1)).rotY(a + Math.PI);
        int left = rung < tolls ? toll[rung] - t : 0;
        float swing = t - rangAt < 30 ? (float) (Math.sin((t - rangAt) * 0.5) * (30 - (t - rangAt)) / 40f) : 0;
        f.bone(bell).at(to[0], 6.2f + 6 * (1 - rise), to[1]).rotZ(swing);
        for (int k = 0; k < leads.length; k++) {
            if (k >= stage.actors.size() || succeeded() || stage.actors.get(k).distanceXZ(x, z) > 20) {
                Irons.hide(f, leads[k]);
                continue;
            }
            Actor actor = stage.actors.get(k);
            Irons.stretch(f, leads[k], x, 1.0f, z, actor.pos.x, actor.pos.y + 0.8f, actor.pos.z);
        }
        if (rung < tolls && t >= stage.warn()) {
            if (t % 4 == 0) f.warn(new Hit.Circle(to[0], to[1], reach, 0, 0.2f), 0x60FF60);
            if (left <= 40 && left % 10 == 0) f.sound("block.note_block.basedrum", to[0], 1, to[1], 4f, 0.7f);
            if (left <= 10 && left % 3 == 0) f.particle("SMOKE", to[0], 5, to[1], 10, 1f);
        }
        if (t == rangAt) {
            f.sound("block.bell.use", x, 5, z, 4f, 0.5f);
            f.sound("block.anvil.land", x, 0, z, 3f, 0.5f);
            for (int k = 0; k < 24; k++) {
                double b = Math.PI * 2 * k / 24;
                f.particle("CRIT", spot[rung - 1][0] + sin(b) * (reach + 0.8f), 0.4f,
                        spot[rung - 1][1] + cos(b) * (reach + 0.8f), 6, 0.3f);
            }
        }
    }

    /** Nothing but the falling irons is run from; the toll is met by being at the bolt. */
    @Override
    protected void sweeps(int t, List<Hit> out) {}

    @Override
    protected Coach job(int t, Actor me) {
        if (rung >= tolls) return Coach.NONE;
        return Coach.run(spot[rung][0], spot[rung][1], "Gather at the bolt");
    }
}
