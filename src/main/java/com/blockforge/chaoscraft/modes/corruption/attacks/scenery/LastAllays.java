package com.blockforge.chaoscraft.modes.corruption.attacks.scenery;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.corruption.attacks.display.BlightJob;
import com.blockforge.chaoscraft.modes.corruption.attacks.display.Rot;

/**
 * The last clean things in a rotting wood, fluttering in frightened circles. Catch them all before
 * the dark does, while pits open under you and waves of rot cross the clearing.
 */
public class LastAllays extends BlightJob {
    private float[][] home;
    private float[] phase;
    private int[] caught;
    private Bone trees;
    private Bone[] waves, pits;
    private final float[][] pit = new float[3][3];
    private int count, saved, pitCount;
    private float turning;

    @Override
    protected void make() {
        count = Math.round(stage.option("allays"));
        turning = 0.03f * stage.speed();
        home = new float[count][];
        phase = new float[count];
        caught = new int[count];
        float turn = stage.random.nextFloat() * 6.283f;
        for (int i = 0; i < count; i++) {
            home[i] = around(i, count, 7.6f, turn);
            phase[i] = stage.random.nextFloat() * 6.283f;
            caught[i] = -1;
        }
        trees = bone();
        for (int i = 0; i < 12; i++) {
            float[] at = around(i, 12, 13.4f, turn);
            Rot.deadTree(trees, at[0], at[1], i + 1);
        }
        waves = new Bone[2];
        for (int w = 0; w < 2; w++) {
            waves[w] = bone();
            Rot.hoop(waves[w], "black_concrete", 1, 30, 0.05f, 0.35f, 0.18f);
        }
        pits = new Bone[pit.length];
        for (int i = 0; i < pits.length; i++) {
            pits[i] = bone();
            Rot.disc(pits[i], "black_concrete", 1, 0.08f, 0.05f);
            for (int k = 0; k < 6; k++) {
                double a = Math.PI / 3 * k;
                pits[i].add(Rot.beam("sculk", sin(a) * 0.9f, 0, cos(a) * 0.9f, sin(a) * 1.15f, 0.9f, cos(a) * 1.15f, 0.2f));
            }
        }
        for (float[] p : pit) p[2] = -1000;

        int ripple = Math.max(40, ticks(stage.option("wave-ticks")));
        float speed = 0.3f * stage.speed();
        for (int start = stage.warn() + 20; start < deadline(); start += ripple) {
            double a = stage.random.nextDouble() * Math.PI * 2;
            float x = sin(a) * 13, z = cos(a) * 13;
            for (int k = 0; k * speed < 26 && start + k < deadline(); k++) {
                plan(start + k, 1, new Hit.Ring(x, z, 0.5f + k * speed, 0.5f * stage.size(), 0, 0.4f));
            }
        }
    }

    /** Where an allay is: {x, z}. */
    private float[] at(int i, int t) {
        double a = phase[i] + t * turning * (i % 2 == 0 ? 1 : -1);
        return new float[]{home[i][0] + sin(a) * 2, home[i][1] + cos(a) * 2};
    }

    @Override
    protected int window() {
        return 120 + count * 70;
    }

    @Override
    protected float yardRadius() {
        return 12;
    }

    @Override
    protected String task() {
        return "Catch every allay before the dark does.";
    }

    @Override
    protected void work(int t, Frame f) {
        for (int i = 0; i < count; i++) {
            if (caught[i] >= 0) continue;
            float[] p = at(i, t);
            for (Actor actor : stage.actors) {
                if (actor.distanceXZ(p[0], p[1]) <= 1.3f && actor.air < 1.3f) {
                    caught[i] = saved++;
                    f.sound("entity.allay.item_taken", p[0], 1, p[1], 3f, 1.2f);
                    f.particle("HAPPY_VILLAGER", p[0], 1.4f, p[1], 14, 0.6f);
                    break;
                }
            }
        }
        int every = Math.max(notice() + 10, ticks(stage.option("pit-ticks")));
        if (t >= stage.warn() && (t - stage.warn()) % every == 0 && t + notice() < deadline()) {
            float[] p = pit[pitCount++ % pit.length];
            p[0] = stage.target.pos.x;
            p[1] = stage.target.pos.z;
            p[2] = t + notice();
            plan(t + notice(), 3, new Hit.Circle(p[0], p[1], 2f * stage.size(), 0, 2.4f));
            f.sound("block.sculk.charge", p[0], 0, p[1], 3f, 0.5f);
        }
    }

    @Override
    protected void look(int t, Frame f) {
        hazards(t, f);
        float rise = smooth(t / 30f);
        Rot.pose(f, trees).at(0, -8 * (1 - rise), 0);
        for (int i = 0; i < count; i++) {
            if (caught[i] < 0) {
                float[] p = at(i, t);
                float y = 0.9f + 0.3f * sin(t * 0.25 + i);
                double heading = phase[i] + t * turning * (i % 2 == 0 ? 1 : -1) + (i % 2 == 0 ? 1.57 : -1.57);
                f.prop("allay" + i, "mob:allay", p[0], y, p[1], (float) -Math.toDegrees(heading), 1.4f);
                if (t % 3 == i % 3) f.particle("END_ROD", p[0], y + 0.3f, p[1], 1, 0.15f);
                if (t % 5 == 0) Rot.ringDust(f, Rot.SOUL, p[0], p[1], 1.3f, 0.1f, 8);
            } else {
                // The saved ones circle whoever the attack is on
                double a = t * 0.12 + caught[i] * 6.283 / count;
                float x = stage.target.pos.x + sin(a) * 1.3f, z = stage.target.pos.z + cos(a) * 1.3f;
                float up = succeeded() ? smooth((t - succeededAt()) / 30f) * 6 : 0;
                f.prop("allay" + i, "mob:allay", x, 2 + up, z, (float) -Math.toDegrees(a + 1.57), 0.9f);
            }
        }
        for (int i = 0; i < pits.length; i++) {
            float since = t - (pit[i][2] - notice());
            if (since < 0 || since > notice() + 24 || succeeded()) {
                f.bone(pits[i]).hide();
                continue;
            }
            float open = smooth(since / notice()) * 2f * stage.size();
            float bite = t >= pit[i][2] ? 1 - smooth((t - pit[i][2] - 8) / 14f) : 0.15f;
            Rot.pose(f, pits[i]).at(pit[i][0], 0, pit[i][1]).scale(Math.max(0.1f, open), Math.max(0.1f, bite * 2.2f),
                    Math.max(0.1f, open));
            if (t == (int) pit[i][2]) Rot.burst(f, pit[i][0], 0.8f, pit[i][1], 1.4f);
        }
        for (int w = 0; w < 2; w++) f.bone(waves[w]).hide();
        int slot = 0;
        if (!succeeded()) {
            for (Hit hit : planned(t)) {
                if (hit instanceof Hit.Ring ring && slot < waves.length) {
                    Rot.pose(f, waves[slot++]).at(ring.x(), 0, ring.z()).scale(ring.radius(), 1, ring.radius());
                    if (ring.radius() < 0.5f + 0.4f * stage.speed()) f.sound("entity.warden.sonic_charge", ring.x(), 1, ring.z(), 4f, 0.8f);
                }
            }
        }
        if (t % 6 == 0) {
            for (int i = 0; i < 8; i++) {
                double a = i * 0.785 + t * 0.01;
                f.particle("SQUID_INK", sin(a) * 12.4f, 1, cos(a) * 12.4f, 4, 0.8f);
            }
        }
        if (t == 1) f.sound("entity.allay.ambient_without_item", 0, 2, 0, 4f, 0.7f);
    }

    @Override
    protected boolean done() {
        return saved >= count;
    }

    @Override
    protected Coach job(int t, Actor me) {
        float[] best = null;
        for (int i = 0; i < count; i++) {
            if (caught[i] >= 0) continue;
            float[] p = at(i, t + 6);
            if (best == null || me.distanceXZ(p[0], p[1]) < me.distanceXZ(best[0], best[1])) best = p;
        }
        return best == null ? Coach.NONE : Coach.run(best[0], best[1], "Catch it");
    }
}
