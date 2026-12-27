package com.blockforge.chaoscraft.modes.corruption.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

/**
 * Leaking cores pour out a spreading black pool and spit globs at you. Punch a core from the edge of
 * its pool to shut it off; leave it too long and you cannot reach it any more.
 */
public class MemoryLeak extends Planned {
    private static final float YARD = 9.5f;

    private Bone[] cores, pools, globs;
    private float[][] spot;
    private int[] shut;
    private int count, active, every;
    private float rate, widest;
    private final float[] mark = new float[2];
    private int lands = -1000;

    @Override
    protected void build() {
        count = Math.round(stage.option("cores"));
        active = Math.round(stage.option("active-ticks"));
        every = Math.max(stage.warn() + 8, ticks(40));
        rate = 0.014f * stage.speed();
        widest = 3.1f * Math.min(1.1f, stage.size());
        cores = new Bone[count];
        pools = new Bone[count];
        globs = new Bone[count];
        spot = new float[count][2];
        shut = new int[count];
        double turn = Math.atan2(stage.target.pos.x, stage.target.pos.z) + Math.PI / count;
        for (int i = 0; i < count; i++) {
            double a = turn + 2 * Math.PI * i / count;
            spot[i][0] = sin(a) * 5.8f;
            spot[i][1] = cos(a) * 5.8f;
            shut[i] = -1;
            cores[i] = bone();
            cores[i].add(Glitch.box("command_block", 0, 1.2f, 0, 0.9f, 0.9f, 0.9f).glow(Glitch.MAGENTA));
            Glitch.wire(cores[i], "iron_bars", 0, 1.2f, 0, 1.2f, 1.2f, 1.2f, 0.12f);
            cores[i].add(Glitch.box("sculk_catalyst", 0, 0.35f, 0, 1.1f, 0.7f, 1.1f));
            pools[i] = bone();
            for (Part part : Shapes.disc("black_concrete", 1, 0.16f, 0.09f, 5)) pools[i].add(part.ghost());
            for (int k = 0; k < 6; k++) {
                double b = Math.PI / 3 * k;
                pools[i].add(Glitch.box("sculk", sin(b) * 0.75f, 0.14f, cos(b) * 0.75f, 0.32f, 0.2f, 0.32f).rotY(b));
            }
            globs[i] = bone();
            Glitch.parasite(globs[i], "sculk", "black_concrete", 0.5f);
        }
        yard(Fence.circle(0, 0, YARD));
    }

    private float pool(int t) {
        return Math.max(0.1f, Math.min(widest, 0.9f + (t - stage.warn()) * rate));
    }

    @Override
    public int duration() {
        return stage.warn() + active + 8;
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>(planned(t));
        for (int i = 0; i < count; i++) {
            if (shut[i] < 0 && t < stage.warn() + active) {
                hits.add(new Hit.Circle(spot[i][0], spot[i][1], pool(t), 0, 0.45f));
            }
        }
        return hits;
    }

    private int open() {
        int n = 0;
        for (int s : shut) if (s < 0) n++;
        return n;
    }

    @Override
    protected void paint(int t, Frame f) {
        boolean running = t < stage.warn() + active;
        // Globs are spat at whoever is near, one core after another
        if (running && t >= 6 && (t - 6) % every == 0 && open() > 0) {
            mark[0] = stage.target.pos.x;
            mark[1] = stage.target.pos.z;
            lands = t + stage.warn();
            plan(lands, 3, new Hit.Circle(mark[0], mark[1], 1.8f * stage.size(), 0, 2.4f));
        }
        float rise = smooth(t / 20f);
        boolean flying = running && t < lands + 3 && lands - t <= stage.warn();
        int thrower = -1;
        for (int i = 0; i < count; i++) {
            if (shut[i] < 0) thrower = thrower < 0 || (t / every) % count == i ? i : thrower;
        }
        for (int i = 0; i < count; i++) {
            f.bone(globs[i]).hide();
            if (shut[i] >= 0 || !running) {
                float gone = shut[i] >= 0 ? (t - shut[i]) / 12f : 1;
                if (gone < 1) {
                    Glitch.pose(f, cores[i]).at(spot[i][0], -gone * 1.5f, spot[i][1]).rotZ(gone);
                    Glitch.pose(f, pools[i]).at(spot[i][0], 0, spot[i][1]).scale(pool(shut[i]) * (1 - gone), 1, pool(shut[i]) * (1 - gone));
                } else {
                    f.bone(cores[i]).hide();
                    f.bone(pools[i]).hide();
                }
                continue;
            }
            float r = pool(t);
            Glitch.pose(f, cores[i]).at(spot[i][0], -2.5f * (1 - rise), spot[i][1]).rotY(t * 0.04 + i)
                    .scale(1 + 0.05f * sin(t * 0.35 + i));
            Glitch.pose(f, pools[i]).at(spot[i][0], t < stage.warn() ? -0.02f : 0, spot[i][1]).scale(r, 1, r);
            if (t >= stage.warn() - 10) f.target("core" + i, spot[i][0], 1.2f, spot[i][1], 0.75f);
            if (t % 6 == 0) f.particle("SQUID_INK", spot[i][0], 1.8f, spot[i][1], 3, 0.3f);
            if (t % 30 == i * 9) f.sound("block.sculk.spread", spot[i][0], 1, spot[i][1], 2f, 0.6f);
        }
        if (flying && thrower >= 0) {
            float p = clamp01(1 - (lands - t) / (float) stage.warn());
            Glitch.pose(f, globs[thrower]).at(lerp(spot[thrower][0], mark[0], p), 1.6f + 6 * 4 * p * (1 - p) - 1.2f * p,
                    lerp(spot[thrower][1], mark[1], p)).rotX(t * 0.3).rotY(t * 0.2);
        }
        if (t == lands) {
            Glitch.burst(f, mark[0], 0.5f, mark[1], 0.8f);
            f.particle("SQUID_INK", mark[0], 0.5f, mark[1], 30, 0.9f);
            f.sound("block.sculk_shrieker.break", mark[0], 0.5f, mark[1], 2f, 0.7f);
        }
    }

    @Override
    public void onStrike(String id, Actor by) {
        int i = Integer.parseInt(id.substring(4));
        if (shut[i] >= 0) return;
        shut[i] = now;
        replan();
    }

    private int now;

    @Override
    public Coach coach(int t, Actor me) {
        Coach move = super.coach(t, me);
        now = t;
        int best = -1;
        for (int i = 0; i < count; i++) {
            if (shut[i] < 0 && (best < 0 || me.distanceXZ(spot[i][0], spot[i][1])
                    < me.distanceXZ(spot[best][0], spot[best][1]))) {
                best = i;
            }
        }
        if (best < 0 || t < stage.warn() - 10) return move;
        float cx = spot[best][0], cz = spot[best][1];
        float away = Math.max(0.01f, me.distanceXZ(cx, cz));
        float stand = Math.max(1.6f, Math.min(3.9f, pool(t + 14) + 0.55f));
        float x = cx + (me.pos.x - cx) / away * stand, z = cz + (me.pos.z - cz) / away * stand;
        // A glob about to land here, or on the way here, comes first
        for (int k = 0; k < stage.warn() + 2; k++) {
            for (Hit hit : planned(t + k)) {
                if (hit instanceof Hit.Circle c
                        && fromLine(c.x(), c.z(), me.pos.x, me.pos.z, x, z) < c.radius() + 0.5f) {
                    return move;
                }
            }
        }
        return Coach.run(x, z, "Punch the leaking core").striking("core" + best);
    }
}
