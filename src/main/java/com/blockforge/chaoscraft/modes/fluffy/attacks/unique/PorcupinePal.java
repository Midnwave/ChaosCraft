package com.blockforge.chaoscraft.modes.fluffy.attacks.unique;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.fluffy.attacks.dodge.FluffyShapes;
import com.blockforge.chaoscraft.modes.fluffy.attacks.kit.FluffyJob;
import org.joml.Vector3f;

/**
 * A porcupine that only wants a hug, and it wants one most from whoever is fullest of hiccups (they look
 * so poppable). Walk it into the melted marshmallow to get it stuck, and hop the quills it shakes off.
 */
final class PorcupinePal extends FluffyJob {
    private static final int POOLS = 5;

    private Bone body;
    private final Bone[] pools = new Bone[POOLS];
    private final float[][] at = new float[POOLS][];
    private final boolean[] used = new boolean[POOLS];
    private int sinks, sunk, stuckUntil, picked = -1;
    private float px, pz = 9.5f, vx, vz, pace, heading = (float) Math.PI;

    @Override
    protected void make() {
        size = stage.size();
        sinks = Math.round(stage.option("sinks"));
        pace = Math.min(0.19f, 0.13f * stage.speed());
        float turn = stage.random.nextFloat() * 6.28f;

        body = bone();
        FluffyShapes.ball(body, "brown_wool", 0, 1.1f, -0.2f, 1.1f);
        FluffyShapes.ball(body, "white_terracotta", 0, 0.9f, 0.75f, 0.6f);
        FluffyShapes.add(body, "black_concrete", 0, 0.9f, 1.38f, 0.26f, 0.22f, 0.18f);
        for (int side = -1; side <= 1; side += 2) {
            FluffyShapes.add(body, "black_concrete", side * 0.28f, 1.2f, 1.25f, 0.18f, 0.22f, 0.1f);
            FluffyShapes.add(body, "pink_concrete", side * 0.45f, 0.95f, 1.2f, 0.22f, 0.12f, 0.08f);
        }
        for (int i = 0; i < 26; i++) {
            double a = i * 2.39996, up = 0.15 + 0.85 * (i % 13) / 13.0;
            float flat = (float) Math.sqrt(1 - up * up);
            Vector3f out = new Vector3f(sin(a) * flat, (float) up, cos(a) * flat);
            if (out.z > 0.55f) out.z = -out.z;
            body.add(Shapes.beam("dark_oak_planks", new Vector3f(out).mul(0.9f).add(0, 1.1f, -0.2f),
                    new Vector3f(out).mul(1.9f).add(0, 1.1f, -0.2f), 0.13f).ghost());
        }
        for (int i = 0; i < POOLS; i++) {
            at[i] = around(i, POOLS, 4.6f, turn);
            pools[i] = bone();
            FluffyShapes.disc(pools[i], "white_concrete", 0, 0.07f, 0, 1.4f, 0.1f);
            FluffyShapes.ball(pools[i], "white_wool", 0.5f, 0.15f, 0.3f, 0.35f);
            FluffyShapes.ball(pools[i], "pink_wool", -0.5f, 0.15f, -0.4f, 0.3f);
        }
        // Where it is about to be, as far as can be told: straight on the way it is going
        dangers.add(stage.warn(), deadline(), t -> new Hit.Circle(px + vx * (t - now), pz + vz * (t - now),
                1.35f * size, 0, 2.2f));
    }

    @Override
    protected float yardRadius() {
        return 12;
    }

    @Override
    protected int window() {
        return Math.round((sinks * 150 + 150) * stage.speed());
    }

    @Override
    protected String task() {
        return "Lure the porcupine into the marshmallow";
    }

    @Override
    protected boolean done() {
        return sunk >= sinks;
    }

    @Override
    protected void pose(int t, Frame f) {
        vx = 0;
        vz = 0;
        if (!succeeded() && t >= stage.warn() && t >= stuckUntil) {
            Actor prey = Hics.fullest(stage);
            float dx = prey.pos.x - px, dz = prey.pos.z - pz, far = (float) Math.hypot(dx, dz);
            if (far > 0.3f) {
                vx = dx / far * pace;
                vz = dz / far * pace;
                px += vx;
                pz += vz;
                heading = (float) Math.atan2(vx, vz);
            }
            for (int i = 0; i < POOLS; i++) {
                if (!used[i] && Math.hypot(px - at[i][0], pz - at[i][1]) < 1.2f) sink(t, i, f);
            }
            if (t % 8 == 0) f.sound("entity.armadillo.step", px, 0, pz, 2f, 0.8f);
        }
        float rise = smooth(t / 16f);
        boolean stuck = t < stuckUntil;
        float waddle = stuck ? sin(t * 1.3) * 0.2f : sin(t * 0.5) * 0.08f;
        f.bone(body).at(px, -4 * (1 - rise) - (stuck || succeeded() ? 0.35f : 0), pz).rotY(heading)
                .rotZ(waddle).scale(size * 0.95f);
        if (t % 10 == 0 && !stuck && !succeeded()) f.particle("HEART", px, 2.6f * size, pz, 2, 0.4f);
        for (int i = 0; i < POOLS; i++) {
            Frame.State pool = f.bone(pools[i]).at(at[i][0], -0.3f * (1 - rise), at[i][1]);
            if (used[i] && t >= stuckUntil) pool.hide();
        }
        if (t % 2 == 0) {
            for (Hit hit : hazards(t)) {
                if (!(hit instanceof Hit.Ring wave)) continue;
                for (int i = 0; i < 30; i++) {
                    double a = Math.PI * 2 * i / 30 + t * 0.02;
                    f.particle("CRIT", wave.x() + sin(a) * wave.radius(), 0.3f, wave.z() + cos(a) * wave.radius(), 1, 0.05f);
                }
            }
        }
    }

    private void sink(int t, int pool, Frame f) {
        used[pool] = true;
        sunk++;
        picked = -1;
        px = at[pool][0];
        pz = at[pool][1];
        vx = 0;
        vz = 0;
        stuckUntil = t + Math.max(30, beat(46));
        f.sound("entity.armadillo.scute_drop", px, 1, pz, 3f, 0.6f);
        f.sound("block.slime_block.place", px, 0, pz, 3f, 0.7f);
        f.particle("POOF", px, 0.6f, pz, 30, 1.2f);
        f.notice("Stuck! " + sunk + " / " + sinks, 0x7CFF6B);
        if (sunk >= sinks) {
            Hics.cure(stage);
            return;
        }
        // It shakes itself and the quills go out along the floor
        int start = t + Math.max(10, beat(14));
        float x = px, z = pz, grow = Hics.ripple(0.3f, stage.speed());
        // Right across the yard: there is nowhere to stand and not hop them
        dangers.add(start, start + (int) (20 / grow),
                tick -> new Hit.Ring(x, z, 1.6f + (tick - start) * grow, 0.5f, 0, 0.7f));
    }

    /** The pool to stand behind: far from the porcupine, and not too far to get to. */
    @Override
    protected Coach job(int t, Actor me) {
        if (picked < 0 || used[picked]) {
            float best = -999;
            for (int i = 0; i < POOLS; i++) {
                if (used[i]) continue;
                float score = (float) Math.hypot(px - at[i][0], pz - at[i][1]) - 0.4f * me.distanceXZ(at[i][0], at[i][1]);
                if (score > best) {
                    best = score;
                    picked = i;
                }
            }
        }
        if (picked < 0) return Coach.NONE;
        float dx = at[picked][0] - px, dz = at[picked][1] - pz, far = Math.max(0.5f, (float) Math.hypot(dx, dz));
        float back = 1.6f + 1.4f * size;
        return Coach.run(at[picked][0] + dx / far * back, at[picked][1] + dz / far * back,
                "Put the marshmallow between you");
    }
}
