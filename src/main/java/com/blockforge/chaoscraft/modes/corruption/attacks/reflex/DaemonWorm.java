package com.blockforge.chaoscraft.modes.corruption.attacks.reflex;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Something tunnels after you, and every so often dives and comes up right under your feet. It is slower
 * than you are: keep running, and do not run back over it.
 */
public class DaemonWorm extends Quick {
    /** How far ahead the mound's path is settled, so it can be read. */
    private static final int AHEAD = 16;
    private static final float YARD = 7.5f;

    private int worms, eruptions, chase;
    private float pace, radius;
    private float[][][] path;
    private final float[][] erupt = new float[10][];
    private final Map<UUID, Float> heading = new HashMap<>();
    private Bone[] mounds, maws;
    private Bone[][] humps;

    @Override
    protected void build() {
        worms = Math.round(stage.option("worms"));
        eruptions = Math.round(stage.option("eruptions"));
        chase = Math.round(stage.option("chase-ticks"));
        pace = Math.min(0.23f, stage.option("crawl-speed") * stage.speed());
        radius = stage.size();
        path = new float[worms][stage.warn() + chase + AHEAD + 2][];
        float side = stage.random.nextFloat() * TAU;
        for (int w = 0; w < worms; w++) {
            float[] start = off(0, 0, side + (w - (worms - 1) / 2f) * 0.55f, 7);
            for (int t = 0; t <= begins(w); t++) path[w][t] = start;
        }
        mounds = new Bone[worms];
        humps = new Bone[worms][4];
        for (int w = 0; w < worms; w++) {
            mounds[w] = bone();
            mounds[w].add(box("mycelium", 0, 0.2f, 0, 1.3f, 0.4f, 1.3f).rotY(0.3));
            mounds[w].add(box("soul_soil", 0, 0.4f, 0, 0.9f, 0.4f, 0.9f).rotY(1.1));
            mounds[w].add(box("sculk", 0.2f, 0.6f, -0.1f, 0.5f, 0.35f, 0.5f).rotY(0.7).rotZ(0.3));
            for (int s = -1; s <= 1; s += 2) {
                mounds[w].add(box("bone_block", s * 0.35f, 0.65f, 0.45f, 0.18f, 0.55f, 0.18f).rotX(0.5).rotZ(s * -0.3));
                mounds[w].add(box("redstone_block", s * 0.18f, 0.62f, 0.3f, 0.14f, 0.14f, 0.14f));
            }
            for (int k = 0; k < 4; k++) {
                float s = 0.9f - k * 0.14f;
                humps[w][k] = make(box("warped_wart_block", 0, 0, 0, s, s, s).rotY(0.78), box("sculk", 0, s * 0.3f, 0, s * 0.7f, s, s * 0.7f),
                        box("purpur_block", 0, s * 0.75f, 0, 0.16f, 0.45f, 0.16f));
            }
        }
        maws = new Bone[2];
        for (int i = 0; i < 2; i++) {
            maws[i] = bone();
            for (int k = 0; k < 9; k++) {
                float a = TAU * k / 9;
                maws[i].add(box("warped_wart_block", sin(a) * 0.95f, 0.9f, cos(a) * 0.95f, 0.7f, 1.8f, 0.3f).rotY(a));
                maws[i].add(box("bone_block", sin(a) * 0.72f, 2.0f, cos(a) * 0.72f, 0.22f, 0.7f, 0.22f).rotY(a).rotX(-0.45));
            }
            maws[i].add(box("redstone_block", 0, 0.3f, 0, 1.1f, 0.3f, 1.1f).rotY(0.4));
        }
        yard(Fence.circle(0, 0, YARD));
    }

    private int begins(int w) {
        return stage.warn() + w * 30;
    }

    private int surfaces(int n) {
        return stage.warn() + 20 + n * Math.max(1, (chase - 30) / eruptions);
    }

    @Override
    public int duration() {
        return stage.warn() + chase + AHEAD;
    }

    @Override
    protected void paint(int t, Frame f) {
        // Each mound's next step is taken toward where you are now, a little ahead of time
        for (int w = 0; w < worms; w++) {
            int k = t + AHEAD;
            if (k <= begins(w) || k >= stage.warn() + chase) continue;
            for (int s = begins(w) + 1; s <= k; s++) {
                if (path[w][s] != null) continue;
                float[] last = path[w][s - 1];
                float dx = px() - last[0], dz = pz() - last[1];
                float far = (float) Math.hypot(dx, dz);
                float go = far < pace ? far : pace;
                path[w][s] = far < 1e-4f ? last : new float[]{last[0] + dx / far * go, last[1] + dz / far * go};
                plan(s, 1, new Hit.Circle(path[w][s][0], path[w][s][1], radius, 0, FULL));
            }
        }
        for (int n = 0; n < eruptions; n++) {
            if (t != surfaces(n)) continue;
            erupt[n] = new float[]{px(), pz()};
            plan(t + notice(), 4, new Hit.Circle(px(), pz(), 1.6f * stage.size(), 0, FULL));
            f.sound("block.sculk_shrieker.shriek", px(), 0.2f, pz(), 1.2f, 0.6f);
        }
        float rise = smooth(t / 14f);
        for (int w = 0; w < worms; w++) {
            int i = Math.min(path[w].length - 1, t);
            float[] p = at(w, i);
            float[] ahead = at(w, i + 6);
            float way = dist(p[0], p[1], ahead[0], ahead[1]) < 0.05f ? towards(p[0], p[1], px(), pz())
                    : towards(p[0], p[1], ahead[0], ahead[1]);
            boolean gone = t >= stage.warn() + chase;
            float sunk = gone ? -2 * smooth((t - stage.warn() - chase) / 10f) : -1.2f * (1 - rise);
            float s = radius * 1.25f;
            pose(f, mounds[w]).at(p[0], sunk + Math.abs(sin(t * 0.5f)) * 0.08f, p[1]).rotY(way).scale(s);
            for (int k = 0; k < 4; k++) {
                float[] q = at(w, i - (k + 1) * 6);
                pose(f, humps[w][k]).at(q[0], sunk - 0.1f + sin(t * 0.35f - k * 1.4f) * 0.3f, q[1]).rotY(t * 0.05f + k);
            }
            if (t % 3 == 0 && !gone) {
                f.particle("SCULK_SOUL", p[0], 0.3f, p[1], 3, 0.5f);
                f.particle("SMOKE", p[0], 0.2f, p[1], 6, 0.5f);
            }
            if (t % 9 == 0 && !gone && t > 8) f.sound("entity.silverfish.step", p[0], 0.2f, p[1], 2.5f, 0.5f);
            if (t % 4 == 0 && !gone) f.warn(new Hit.Circle(at(w, i + AHEAD)[0], at(w, i + AHEAD)[1], radius, 0, FULL), 0xB030FF);
        }
        hide(f, maws);
        for (int n = 0; n < eruptions; n++) {
            if (erupt[n] == null) continue;
            int hit = surfaces(n) + notice();
            float x = erupt[n][0], z = erupt[n][1];
            if (t < hit && t % 3 == 0) {
                f.particle("SMOKE", x, 0.2f, z, 10, 0.8f);
                f.dust(0xE0203C, x, 0.15f, z, 6, 0.7f, 1.3f);
            }
            if (t >= hit && t < hit + 12) {
                float up = t < hit + 4 ? smooth((t - hit + 1) / 2f) : 1 - smooth((t - hit - 4) / 8f);
                pose(f, maws[n % 2]).at(x, -2.6f * (1 - up), z).rotY(n * 0.9f).scale(radius * 1.2f);
            }
            if (t == hit) {
                f.sound("entity.ravager.roar", x, 1, z, 2f, 0.5f);
                f.sound("entity.generic.explode", x, 0.5f, z, 1f, 0.7f);
                f.particle("EXPLOSION", x, 0.6f, z, 3, 0.6f);
            }
        }
    }

    private float[] at(int w, int t) {
        int i = Math.max(0, Math.min(path[w].length - 1, t));
        while (i > 0 && path[w][i] == null) i--;
        return path[w][i];
    }

    @Override
    public Coach coach(int t, Actor me) {
        // Tries every way to run for a moment ahead, and keeps as far from everything that hurts as it can
        float best = -1e9f;
        float[] to = {me.pos.x, me.pos.z};
        float before = heading.getOrDefault(me.id, towards(at(0, t)[0], at(0, t)[1], me.pos.x, me.pos.z));
        float chosen = before;
        for (int h = 0; h < 32; h++) {
            float way = TAU * h / 32;
            float x = me.pos.x, z = me.pos.z, room = 6;
            int clear = 0;
            for (int k = 0; k < AHEAD; k++) {
                x += sin(way) * Sim.SPRINT;
                z += cos(way) * Sim.SPRINT;
                if (Math.hypot(x, z) > YARD - 0.4f) break;
                float near = 6;
                for (Hit hit : at(t + k)) {
                    if (hit instanceof Hit.Circle c) near = Math.min(near, dist(x, z, c.x(), c.z()) - c.radius());
                }
                if (near < 0.4f) break;
                room = Math.min(room, near);
                clear++;
            }
            float[] worm = at(0, t);
            float score = clear * 100 + Math.min(room, 3) * 6 - Math.abs(wrap(way - before)) * 4
                    + Math.min(5, dist(x, z, worm[0], worm[1])) - (float) Math.abs(Math.hypot(x, z) - 4.5);
            if (score > best) {
                best = score;
                chosen = way;
                to = off(me.pos.x, me.pos.z, way, 2);
            }
        }
        heading.put(me.id, chosen);
        return Coach.run(to[0], to[1], "Keep running!");
    }

    @Override
    public int immunityTicks() {
        return 18;
    }
}
