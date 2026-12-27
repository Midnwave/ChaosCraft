package com.blockforge.chaoscraft.modes.doom.attacks.unique;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.doom.attacks.display.DoomJob;

import java.util.ArrayList;
import java.util.List;

import static com.blockforge.chaoscraft.modes.doom.attacks.display.DoomParts.*;

/**
 * A slug of living slag crawls after whoever carries the most brands. Stand so that a water grate
 * lies between you and it: each one it crosses cools it further, until it is a statue.
 */
class SlagCrawler extends DoomJob {
    private static final int LAG = 9;

    private Bone head, hump, tail;
    private Bone[] grates, waters, crusts;
    private float[][] grate;
    private boolean[] used;
    private int need, cooled, stun;
    private float x, z, yaw;
    private final List<float[]> trail = new ArrayList<>();
    private final List<float[]> globs = new ArrayList<>();

    @Override
    protected void make() {
        need = Math.round(stage.option("grates"));
        grate = new float[3][];
        used = new boolean[3];
        grates = new Bone[3];
        waters = new Bone[3];
        float turn = stage.random.nextFloat() * TAU;
        for (int i = 0; i < 3; i++) {
            grate[i] = around(i, 3, 6.5f, turn);
            grates[i] = bone();
            band(grates[i], "iron_block", 1.5f, 16, 0.3f, 0.16f, 0.08f);
            for (int b = -2; b <= 2; b++) grates[i].add(block("iron_bars", b * 0.55f, 0.1f, 0, 0.14f, 0.12f, 2.6f));
            waters[i] = bone();
            add(waters[i], Shapes.disc("blue_ice", 1.35f, 0.08f, 0.04f, 3));
        }
        float[] start = around(0, 3, 11, turn + PI / 3);
        x = start[0];
        z = start[1];
        yaw = angle(-x, -z);
        head = bone();
        head.add(block("red_terracotta", 0, 0.7f, 0.1f, 1.5f, 1.2f, 1.5f));
        head.add(block("blackstone", 0, 1.35f, -0.2f, 1.2f, 0.35f, 0.9f));
        for (float s : new float[]{-0.45f, 0.45f}) {
            head.add(block("basalt", s, 1.8f, 0.35f, 0.2f, 0.9f, 0.2f).rotZ(-s * 0.5));
            head.add(block("shroomlight", s * 1.25f, 2.25f, 0.35f, 0.36f, 0.36f, 0.36f).glow(0xFF6600));
        }
        head.add(block("yellow_stained_glass", 0, 0.45f, 0.9f, 0.9f, 0.4f, 0.2f));
        hump = segment(1.25f);
        tail = segment(0.9f);
        crusts = new Bone[3];
        float[] sizes = {1.55f, 1.3f, 0.95f};
        for (int i = 0; i < 3; i++) {
            crusts[i] = bone();
            float s = sizes[i];
            crusts[i].add(block("obsidian", 0, s * 0.8f, 0, s, s * 0.3f, s * 0.75f));
            crusts[i].add(block("crying_obsidian", s * 0.45f, s * 0.45f, 0, s * 0.2f, s * 0.5f, s * 0.5f));
        }
    }

    private Bone segment(float size) {
        Bone bone = bone();
        bone.add(block("red_terracotta", 0, size * 0.45f, 0, size, size * 0.8f, size));
        bone.add(block("blackstone", 0, size * 0.9f, 0, size * 0.6f, size * 0.3f, size * 0.6f).rotY(0.7));
        return bone;
    }

    @Override
    protected float yardRadius() {
        return 13;
    }

    private float crawl() {
        return Math.min(0.2f, stage.option("crawl-speed") * stage.speed());
    }

    @Override
    protected int window() {
        return need * (Math.round(17 / stage.option("crawl-speed")) + 60) + 120;
    }

    @Override
    protected String task() {
        return "Lure the slag over the water grates!";
    }

    private float bite() {
        return Brands.limit(stage.size(), 0.85f, 1.4f);
    }

    /** Where it was a while ago, for the rest of its body. */
    private float[] back(int ticks) {
        if (trail.isEmpty()) return new float[]{x, z};
        return trail.get(Math.max(0, trail.size() - 1 - ticks));
    }

    @Override
    protected List<Hit> hazard(int t) {
        List<Hit> hits = new ArrayList<>();
        hits.add(new Hit.Circle(x, z, bite(), 0, 2));
        float[] mid = back(LAG);
        hits.add(new Hit.Circle(mid[0], mid[1], bite() * 0.75f, 0, 1.6f));
        for (float[] glob : globs) {
            if (t >= glob[2] && t < glob[2] + 3) hits.add(new Hit.Circle(glob[0], glob[1], 1.6f, 0, 2.5f));
        }
        return hits;
    }

    @Override
    protected void work(int t, Frame f) {
        if (t < stage.warn()) return;
        int every = Math.max(40, ticks(stage.option("spit-every")));
        if ((t - stage.warn()) % every == 20 && t < deadline() - 30) {
            float[] spot = within(stage.target.pos.x, stage.target.pos.z, 0, 0, 12.5f);
            globs.add(new float[]{spot[0], spot[1], t + 28});
            f.sound("entity.llama.spit", x, 2, z, 3f, 0.5f);
        }
        if (cooled >= need) return;
        if (stun > 0) {
            stun--;
        } else {
            Actor hot = Brands.hottest(stage);
            float dx = hot.pos.x - x, dz = hot.pos.z - z;
            float far = (float) Math.hypot(dx, dz);
            if (far > 0.1f) {
                float step = Math.min(crawl(), far);
                x += dx / far * step;
                z += dz / far * step;
                yaw = angle(dx, dz);
            }
        }
        trail.add(new float[]{x, z});
        for (int i = 0; i < 3; i++) {
            if (used[i] || Math.hypot(x - grate[i][0], z - grate[i][1]) > 1.4f) continue;
            used[i] = true;
            cooled++;
            stun = 30;
            Brands.hiss(f, grate[i][0], 1, grate[i][1]);
            f.sound("entity.generic.extinguish_fire", grate[i][0], 1, grate[i][1], 4f, 0.5f);
            f.particle("CLOUD", grate[i][0], 2, grate[i][1], 60, 1.4f);
        }
    }

    @Override
    protected boolean done() {
        return cooled >= need;
    }

    @Override
    protected void succeed(Frame f) {
        super.succeed(f);
        f.affect("scorch", -1, 0, 0, 24);
    }

    @Override
    protected void draw(int t, Frame f) {
        float rise = smooth(t / 24f);
        for (int i = 0; i < 3; i++) {
            f.bone(grates[i]).at(grate[i][0], -0.4f * (1 - rise), grate[i][1]);
            Frame.State water = f.bone(waters[i]).at(grate[i][0], 0, grate[i][1]);
            if (used[i]) water.hide();
            else if (t % 5 == 0 && !succeeded()) {
                f.particle("SPLASH", grate[i][0], 0.3f, grate[i][1], 8, 0.8f);
                halo(f, Brands.COOL, grate[i][0], grate[i][1], 1.6f, 0.2f, 14);
            }
        }
        float[] mid = back(LAG), end = back(LAG * 2);
        float[][] at = {{x, z}, mid, end};
        Bone[] body = {head, hump, tail};
        float sunk = -2.6f * (1 - rise);
        for (int i = 0; i < 3; i++) {
            float wriggle = succeeded() ? 0 : sin(t * 0.35 - i * 1.3) * 0.1f;
            f.bone(body[i]).at(at[i][0], sunk + Math.abs(wriggle), at[i][1]).rotY(yaw);
            Frame.State crust = f.bone(crusts[i]).at(at[i][0], sunk + Math.abs(wriggle), at[i][1]).rotY(yaw);
            // It turns to stone from the tail forward
            if (cooled * 3 < need * (3 - i)) crust.hide();
        }
        if (!succeeded() && t < deadline()) {
            if (t % 3 == 0) {
                f.particle("LAVA", x, 1, z, 2, 0.5f);
                f.particle("LARGE_SMOKE", end[0], 0.5f, end[1], 2, 0.4f);
                halo(f, Brands.HOT, x, z, bite() + 0.2f, 0.15f, 10);
            }
            if (t % 20 == 0) f.sound("block.lava.pop", x, 1, z, 3f, 0.5f);
            if (t % 45 == 0) f.sound("entity.magma_cube.squish", x, 1, z, 3f, 0.5f);
            for (int i = 0; i < globs.size(); i++) {
                float[] glob = globs.get(i);
                int left = (int) glob[2] - t;
                if (left < 0 || left > 28) continue;
                float u = 1 - left / 28f;
                f.prop("glob" + i % 4, "item:magma_cream", lerp(x, glob[0], u), 1.2f + 16 * u * (1 - u),
                        lerp(z, glob[1], u), t * 0.3f, 2.2f);
                if (left == 0) {
                    f.particle("LAVA", glob[0], 0.4f, glob[1], 16, 1f);
                    f.sound("block.lava.extinguish", glob[0], 1, glob[1], 2f, 0.6f);
                }
            }
        }
        if (t == 2) f.sound("entity.ravager.roar", x, 1, z, 3f, 0.5f);
    }

    @Override
    protected Coach job(int t, Actor me) {
        int best = -1;
        float least = Float.MAX_VALUE;
        for (int i = 0; i < 3; i++) {
            if (used[i]) continue;
            float cost = (float) Math.hypot(grate[i][0] - x, grate[i][1] - z) + me.distanceXZ(grate[i][0], grate[i][1]);
            if (cost < least) {
                least = cost;
                best = i;
            }
        }
        if (best < 0) return Coach.NONE;
        float dx = grate[best][0] - x, dz = grate[best][1] - z;
        float far = Math.max(0.1f, (float) Math.hypot(dx, dz));
        float[] spot = within(grate[best][0] + dx / far * 3.4f, grate[best][1] + dz / far * 3.4f, 0, 0, 12.4f);
        return Coach.run(spot[0], spot[1], "Put a grate between you and it");
    }
}
