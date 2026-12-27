package com.blockforge.chaoscraft.modes.corruption.attacks.scenery;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.corruption.attacks.display.BlightJob;
import com.blockforge.chaoscraft.modes.corruption.attacks.display.Rot;

/**
 * The dark is eating the field and one soul lantern is left. It only burns brighter while everyone is
 * gathered in its light, and each time the dark surges, only that light is safe. Then it flees.
 */
public class LastLantern extends BlightJob {
    private float[][] spot;
    private Bone post, pool, graves;
    private int stages, hold, every, at, filled, moved, next;

    @Override
    protected void make() {
        stages = Math.round(stage.option("flights"));
        hold = Math.round(stage.option("hold-ticks"));
        every = Math.max(notice() + 6, ticks(stage.option("surge-ticks")));
        spot = new float[stages][];
        double a = stage.random.nextDouble() * Math.PI * 2;
        for (int i = 0; i < stages; i++) {
            float r = 7 + stage.random.nextFloat();
            spot[i] = new float[]{sin(a) * r, cos(a) * r};
            a += (stage.random.nextBoolean() ? 1 : -1) * (1.4 + stage.random.nextDouble() * 1.2);
        }
        next = stage.warn() + notice() + 14;
        post = bone();
        post.add(Rot.box("polished_blackstone", 0, 0.2f, 0, 1f, 0.4f, 1f));
        post.add(Rot.box("iron_chain[axis=y]", 0, 1.7f, 0, 0.4f, 2.6f, 0.4f));
        post.add(Rot.box("polished_blackstone", 0.45f, 3.0f, 0, 1.3f, 0.2f, 0.2f));
        post.add(Rot.box("soul_lantern", 0.9f, 2.45f, 0, 0.9f, 1.0f, 0.9f));
        pool = bone();
        Rot.hoop(pool, "sea_lantern", 1, 24, 0.05f, 0.08f, 0.05f);
        graves = bone();
        for (int i = 0; i < 16; i++) {
            float[] g = around(i, 16, 14, 0.2f);
            graves.add(Rot.box("sculk", g[0], 1.1f + (i % 3) * 0.5f, g[1], 1.1f, 2.2f + (i % 3), 0.7f).rotY(i).rotZ((i % 3 - 1) * 0.15));
            graves.add(Rot.box("sculk_shrieker", g[0], 2.4f + (i % 3), g[1], 0.9f, 0.5f, 0.9f));
        }
    }

    private float radius() {
        return 3.2f * Math.min(1.35f, stage.size());
    }

    @Override
    protected int window() {
        // Charging takes as long at any speed, so only the walking is hurried
        return Math.round(stages * hold * stage.speed()) + stages * 90 + 110;
    }

    @Override
    protected float yardRadius() {
        return 13;
    }

    @Override
    protected String task() {
        return "Gather in the lantern's light.";
    }

    @Override
    protected void work(int t, Frame f) {
        if (at >= stages) return;
        float x = spot[at][0], z = spot[at][1];
        boolean all = !stage.actors.isEmpty();
        for (Actor actor : stage.actors) all &= actor.distanceXZ(x, z) <= radius() - 0.3f;
        if (all && t >= moved + 16) filled++;
        if (t + notice() >= next && next < deadline()) {
            plan(next, 3, Hit.outside(x, z, radius(), 0, 4));
            next += every;
        }
        if (filled < hold) return;
        filled = 0;
        at++;
        moved = t;
        f.sound("block.beacon.activate", x, 2, z, 4f, 1.4f);
        f.particle("SOUL_FIRE_FLAME", x, 2.4f, z, 50, 1f);
        // The surges it had coming go with it
        calm(t + 1);
        next = t + notice() + 22;
    }

    @Override
    protected void look(int t, Frame f) {
        hazards(t, f);
        int i = Math.min(at, stages - 1);
        float[] from = spot[at == 0 ? 0 : Math.min(at - 1, stages - 1)];
        float glide = at == 0 ? 1 : smooth((t - moved) / 16f);
        float x = lerp(from[0], spot[i][0], glide), z = lerp(from[1], spot[i][1], glide);
        float rise = smooth(t / 24f);
        Rot.pose(f, post).at(x - 0.9f, -5 * (1 - rise) + 0.6f * sin(glide * Math.PI), z);
        float r = radius() * (succeeded() ? 1 + smooth((t - succeededAt()) / 24f) * 3 : rise);
        Rot.pose(f, pool).at(x, 0, z).scale(r, 1, r);
        Rot.pose(f, graves).at(0, -5 * (1 - smooth(t / 40f)), 0);
        if (t % 4 == 0 && !succeeded()) {
            f.particle("SOUL_FIRE_FLAME", x, 2.5f, z, 3, 0.25f);
            Rot.ringDust(f, Rot.SOUL, x, z, r, 0.2f, 28);
            // How far it has charged, as a ring climbing the post
            Rot.ringDust(f, Rot.WHITE, x, z, 0.8f, 0.3f + 2.4f * filled / Math.max(1f, hold), 10);
        }
        for (int v = 0; v < 8; v++) {
            double a = t * 0.04 + v * 0.785;
            float reach = radius() + 2 + 1.5f * sin(t * 0.07 + v);
            float vx = x + sin(a) * reach, vz = z + cos(a) * reach;
            if (!succeeded()) {
                f.prop("vex" + v, "mob:vex", vx, 1.2f + sin(t * 0.2 + v), vz, (float) -Math.toDegrees(a) - 90, 1.3f);
                if (t % 8 == v) f.particle("SCULK_SOUL", vx, 1.5f, vz, 3, 0.4f);
            }
        }
        int until = next - every - t;
        for (Hit hit : planned(t)) {
            if (hit instanceof Hit.Sector && !planned(t - 1).contains(hit)) {
                f.sound("entity.warden.sonic_boom", 0, 2, 0, 3f, 0.6f);
                for (int k = 0; k < 24; k++) {
                    double a = k * 0.262;
                    float reach = radius() + 1.5f + (k % 3) * 2.5f;
                    f.particle("SQUID_INK", x + sin(a) * reach, 1, z + cos(a) * reach, 8, 1f);
                }
            }
        }
        if (!succeeded() && t % 6 == 0) f.particle("ASH", x, 4, z, 60, 9f);
        if (until == 0) f.sound("block.sculk_shrieker.shriek", 0, 3, 0, 2f, 0.6f);
        if (t == 1) f.sound("entity.warden.emerge", 0, 1, 0, 3f, 0.7f);
    }

    @Override
    protected boolean done() {
        return at >= stages;
    }

    @Override
    protected Coach job(int t, Actor me) {
        if (at >= stages) return Coach.NONE;
        int place = Math.max(0, stage.actors.indexOf(me));
        double a = place * 2.1;
        return Coach.run(spot[at][0] + (place == 0 ? 0 : sin(a) * 0.8f), spot[at][1] + (place == 0 ? 0 : cos(a) * 0.8f),
                "Into the light");
    }
}
