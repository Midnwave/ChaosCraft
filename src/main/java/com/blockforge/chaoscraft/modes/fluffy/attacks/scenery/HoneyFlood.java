package com.blockforge.chaoscraft.modes.fluffy.attacks.scenery;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.fluffy.attacks.dodge.FluffyShapes;
import com.blockforge.chaoscraft.modes.fluffy.attacks.kit.FluffyYard;

/**
 * The beekeeper's shed has burst. Honey wells up under your feet so you dare not stand, the great jars
 * lob dollops that splat where you are, and the bees sweep through at head height.
 */
final class HoneyFlood extends FluffyYard {
    private static final int GLOBS = 6;
    private static final int PATCHES = 6;

    private Bone[] jars, globs, splats, patches;
    private final float[][] glob = new float[GLOBS][];
    private final float[][] patch = new float[PATCHES][];
    private final float[][] swarm = new float[3][];
    private int globEvery, patchEvery, swarmEvery, end, thrown, poured, flown;

    @Override
    protected float yard() {
        return 10;
    }

    @Override
    protected void make() {
        globEvery = Math.max(14, beat(stage.option("globs-every")));
        patchEvery = Math.max(20, beat(stage.option("patch-every")));
        swarmEvery = Math.max(34, beat(stage.option("swarm-every")));
        end = stage.warn() + beat(stage.option("active-ticks"));

        jars = new Bone[3];
        for (int i = 0; i < 3; i++) {
            Bone b = bone();
            jars[i] = b;
            FluffyShapes.add(b, "honey_block", 0, 1.5f, 0, 2.0f, 2.8f, 2.0f);
            FluffyShapes.add(b, "honeycomb_block", 0, 1.3f, 0, 2.3f, 1.0f, 2.3f);
            FluffyShapes.add(b, "spruce_planks", 0, 3.15f, 0, 2.3f, 0.5f, 2.3f);
            FluffyShapes.add(b, "white_concrete", 0, 1.35f, 1.18f, 1.2f, 0.7f, 0.06f);
            FluffyShapes.add(b, "black_concrete", 0, 1.35f, 1.23f, 0.7f, 0.18f, 0.04f);
        }
        globs = new Bone[GLOBS];
        splats = new Bone[GLOBS];
        for (int i = 0; i < GLOBS; i++) {
            globs[i] = bone();
            FluffyShapes.ball(globs[i], "honey_block", 0, 0, 0, 0.6f);
            splats[i] = bone();
            FluffyShapes.disc(splats[i], "honeycomb_block", 0, 0.04f, 0, 1.2f, 0.08f);
        }
        patches = new Bone[PATCHES];
        for (int i = 0; i < PATCHES; i++) {
            patches[i] = bone();
            FluffyShapes.disc(patches[i], "honey_block", 0, 0.03f, 0, 1.8f, 0.07f);
        }
    }

    @Override
    public Coach coach(int t, Actor me) {
        return rehearse(t, me);
    }

    @Override
    public int duration() {
        return end + 40;
    }

    @Override
    protected void play(int t, Frame f) {
        float rise = smooth(t / 18f);
        for (int i = 0; i < 3; i++) {
            double a = Math.PI * 2 * i / 3 + 0.5;
            boolean pouring = thrown > 0 && (thrown - 1) % 3 == i && (t - stage.warn()) % globEvery < 10;
            f.bone(jars[i]).at(sin(a) * 12.2f, -4 * (1 - rise), cos(a) * 12.2f).rotY(a + Math.PI)
                    .rotX(pouring ? 0.5f : 0);
        }
        int since = t - stage.warn();
        if (since >= -12 && (since + 12) % globEvery == 0 && t + 30 < end) {
            Actor who = stage.actors.get(thrown % stage.actors.size());
            float[] you = aim(who, 0.4f);
            int jar = thrown % 3;
            double a = Math.PI * 2 * jar / 3 + 0.5;
            int lands = t + 26;
            float x = you[0], z = you[1];
            glob[thrown++ % GLOBS] = new float[]{x, z, sin(a) * 11, cos(a) * 11, lands};
            plan(lands, lands + 3, new Hit.Circle(x, z, 1.3f * size, 0, 2.5f));
            f.sound("block.honey_block.fall", sin(a) * 11, 2, cos(a) * 11, 3f, 0.6f);
        }
        if (since >= 0 && since % patchEvery == 0 && t + 60 < end) {
            Actor who = stage.actors.get(poured % stage.actors.size());
            float[] you = aim(who, 0.5f);
            patch[poured++ % PATCHES] = new float[]{you[0], you[1], t + 24, t + 60};
            plan(t + 24, t + 60, new Hit.Idle(you[0], you[1], 1.8f * size));
            f.notice("Sticky! Keep your feet moving", 0xFFB000);
        }
        if (since >= 8 && (since - 8) % swarmEvery == 0 && t + 100 < end) {
            double a = stage.random.nextDouble() * Math.PI * 2;
            float dx = sin(a), dz = cos(a);
            float v = Math.max(0.2f, Math.min(0.5f, 0.3f * stage.speed()));
            int from = t + 16;
            swarm[flown++ % 3] = new float[]{dx, dz, from, v};
            // A wall of bees crossing the whole garden, high enough to duck under
            plan(from, from + (int) (22 / v), k -> {
                float h = -11 + (k - from) * v;
                return new Hit.Lane(dx * h - dz * 11, dz * h + dx * 11, dx * h + dz * 11, dz * h - dx * 11, 0.8f,
                        1.55f, 2.6f);
            });
            f.sound("block.beehive.exit", -dx * 10, 2, -dz * 10, 4f, 0.7f);
            f.notice("Bees at head height: sneak!", 0xFFE030);
        }

        for (int s = 0; s < 3; s++) {
            float[] run = swarm[s];
            for (int i = 0; i < 7; i++) {
                if (run == null) break;
                float gone = (t - run[2]) * run[3];
                if (gone > 22) break;
                float h = -11 + Math.max(0, gone);
                float along = (i - 3) * 3.1f;
                float x = run[0] * h - run[1] * along, z = run[1] * h + run[0] * along;
                f.prop("bee" + s + "_" + i, "mob:bee", x, 1.75f + sin(t * 0.5 + i) * 0.15f, z,
                        (float) Math.atan2(run[0], run[1]), 1.8f);
                if (t % 4 == 0) f.dust(0xFFD000, x, 1.9f, z, 3, 0.8f, 1.2f);
            }
            if (run != null && t < run[2] && t % 4 == 0) {
                f.warn(new Hit.Lane(run[0] * -9 - run[1] * 8, run[1] * -9 + run[0] * 8, run[0] * -9 + run[1] * 8,
                        run[1] * -9 - run[0] * 8, 0.8f, 1.55f, 2.6f), 0x50A0FF);
            }
        }
        for (int i = 0; i < GLOBS; i++) {
            float[] g = glob[i];
            Frame.State ball = f.bone(globs[i]);
            Frame.State splat = f.bone(splats[i]);
            if (g == null || t > g[4] + 50) {
                ball.hide();
                splat.hide();
                continue;
            }
            float left = clamp01((g[4] - t) / 26f);
            if (t < g[4]) {
                splat.hide();
                float x = lerp(g[0], g[2], left), z = lerp(g[1], g[3], left);
                float y = left * 3 + sin((1 - left) * Math.PI) * 5 + 0.4f;
                ball.at(x, y, z).scale(size, size * 1.2f, size);
                f.particle("FALLING_HONEY", x, y, z, 2, 0.2f);
            } else {
                ball.hide();
                splat.at(g[0], 0.01f * (i % 3), g[1]).scale(size * (1 - smooth((t - g[4] - 30) / 20f)));
                if (t == (int) g[4]) {
                    f.sound("block.honey_block.place", g[0], 0, g[1], 4f, 0.7f);
                    f.particle("LANDING_HONEY", g[0], 0.4f, g[1], 30, 0.9f);
                }
            }
        }
        for (int i = 0; i < PATCHES; i++) {
            float[] p = patch[i];
            Frame.State state = f.bone(patches[i]);
            if (p == null || t >= p[3]) {
                state.hide();
                continue;
            }
            state.at(p[0], 0.005f * i, p[1]).scale(size * smooth(1 - (p[2] - t) / 24f));
            if (t >= p[2] && t % 4 == i % 4) f.particle("DRIPPING_HONEY", p[0], 0.6f, p[1], 6, 1.1f);
        }
        if (t % 10 == 0) f.particle("WAX_ON", 0, 1.5f, 0, 8, 6);
    }
}
