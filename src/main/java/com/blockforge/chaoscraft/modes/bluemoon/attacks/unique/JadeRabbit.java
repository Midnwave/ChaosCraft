package com.blockforge.chaoscraft.modes.bluemoon.attacks.unique;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.bluemoon.attacks.display.MoonJob;

import java.util.ArrayList;
import java.util.List;

import static com.blockforge.chaoscraft.modes.bluemoon.attacks.display.MoonKit.*;

/**
 * The rabbit in the moon is down here pounding its cure for moonsickness. Its blows shake the ground,
 * twice low and once high, and each one flings out a drop worth catching before it soaks away.
 */
final class JadeRabbit extends MoonJob {
    private static final float MORTAR = 8;
    private static final int LASTS = 130;

    /** {tick it lands, x, z, taken} */
    private final List<float[]> drops = new ArrayList<>();
    /** {tick of the blow, 1 when high} */
    private final List<int[]> blows = new ArrayList<>();
    private final Bone[] flasks = new Bone[5];
    private Bone rabbit, ears, pestle, mortar;
    private int need, got, pound, nextPound, number;
    private float wave;

    @Override
    protected void make() {
        need = Math.round(stage.option("drops"));
        pound = ticks(stage.option("pound-ticks"), 26);
        // Quicker than a run, so a shake cannot be trailed and landed on
        wave = stage.option("wave-speed") * clamp(stage.speed(), 0.92f, 1.25f);
        nextPound = stage.warn() + 16;
        float size = stage.size();
        mortar = bone();
        mortar.add(box("polished_diorite", 0, 0.35f, 0, 1.6f, 0.7f, 1.6f));
        for (int i = 0; i < 4; i++) {
            float a = TAU * i / 4;
            mortar.add(box("smooth_quartz", sin(a) * 0.9f, 0.95f, cos(a) * 0.9f, 2f, 0.55f, 0.28f).rotY(a));
        }
        pestle = bone();
        pestle.add(box("stripped_birch_wood", 0, 1.3f, 0, 0.35f, 2.4f, 0.35f));
        pestle.add(box("stripped_birch_wood", 0, 0.1f, 0, 0.7f, 0.5f, 0.7f));
        rabbit = bone();
        rabbit.add(box("white_wool", 0, 1f * size, 0, 1.7f * size, 1.8f * size, 1.4f * size));
        rabbit.add(box("white_wool", 0, 2.4f * size, -0.3f * size, 1.2f * size, 1.1f * size, 1.1f * size));
        rabbit.add(box("redstone_block", -0.28f * size, 2.55f * size, -0.87f * size, 0.16f, 0.16f, 0.1f));
        rabbit.add(box("redstone_block", 0.28f * size, 2.55f * size, -0.87f * size, 0.16f, 0.16f, 0.1f));
        rabbit.add(box("pink_wool", 0, 2.28f * size, -0.87f * size, 0.18f, 0.12f, 0.1f));
        rabbit.add(box("white_wool", -0.7f * size, 1.5f * size, -0.9f * size, 0.45f, 0.45f, 1.2f * size));
        rabbit.add(box("white_wool", 0.7f * size, 1.5f * size, -0.9f * size, 0.45f, 0.45f, 1.2f * size));
        ears = bone();
        for (int side = -1; side <= 1; side += 2) {
            ears.add(box("white_wool", side * 0.33f * size, 0.65f * size, 0, 0.3f, 1.4f * size, 0.22f).rotZ(-side * 0.12));
            ears.add(box("pink_wool", side * 0.33f * size, 0.65f * size, -0.1f, 0.14f, 1.1f * size, 0.08f).rotZ(-side * 0.12));
        }
        for (int i = 0; i < flasks.length; i++) {
            flasks[i] = bone();
            orb(flasks[i], "lime_stained_glass", 0.45f, 0, 0, 0);
            flasks[i].add(box("sea_lantern", 0, 0, 0, 0.25f, 0.25f, 0.25f));
        }
    }

    @Override
    protected float yardRadius() {
        return 11;
    }

    @Override
    protected int window() {
        return Math.round((need * pound * 2 + 240) * Math.max(1, stage.speed()) * stage.speed());
    }

    @Override
    protected String task() {
        return "Catch the rabbit's drops. Jump the low shakes, duck the high ones";
    }

    @Override
    protected void work(int t, Frame f) {
        // The pestle goes up a while before it comes down
        if (t >= nextPound - 16 && t >= stage.warn() - 4) {
            blows.add(new int[]{nextPound, number % 3 == 2 ? 1 : 0});
            float[] spot = null;
            for (int tries = 0; tries < 40; tries++) {
                spot = UniqueKit.spot(stage.random, 4.5f, 8, 0, 0, 4.5f);
                if (far(spot[0], spot[1], 0, MORTAR) > 4) break;
            }
            drops.add(new float[]{nextPound + 24, spot[0], spot[1], 0});
            nextPound += pound;
            number++;
            replan();
        }
        for (float[] drop : drops) {
            if (drop[3] != 0 || t < drop[0] + 4 || t > drop[0] + LASTS) continue;
            for (Actor actor : stage.actors) {
                if (actor.distanceXZ(drop[1], drop[2]) > 1.2f || actor.air >= 1.3f) continue;
                drop[3] = 1;
                got++;
                stage.release(actor);
                chime(f, drop[1], 1, drop[2], 3f, 0.9f + got * 0.1f);
                f.particle("WAX_ON", drop[1], 1, drop[2], 14, 0.4f);
                f.notice(got + " of " + need, GOLD);
                break;
            }
        }
    }

    @Override
    protected boolean done() {
        return got >= need;
    }

    @Override
    protected List<Hit> hazards(int t) {
        List<Hit> hits = new ArrayList<>();
        for (int[] blow : blows) {
            float radius = (t - blow[0]) * wave;
            if (radius >= 0.8f && radius < MORTAR + 12) {
                hits.add(blow[1] == 1 ? new Hit.Ring(0, MORTAR, radius, 0.7f, 1.55f, 2.6f)
                        : new Hit.Ring(0, MORTAR, radius, 0.75f, 0, 0.55f));
            }
        }
        return hits;
    }

    @Override
    protected void pose(int t, Frame f) {
        float rise = smooth(t / 24f);
        int[] next = null;
        for (int[] blow : blows) {
            if (blow[0] >= t) {
                next = blow;
                break;
            }
        }
        // Raised high ahead of a high shake, only a little ahead of a low one
        float lift = 0.4f;
        if (next != null) {
            int left = next[0] - t;
            float top = next[1] == 1 ? 2.6f : 1.1f;
            lift = left > 6 ? 0.4f + top * smooth((16 - left) / 10f) : (0.4f + top) * left / 6f;
        }
        f.bone(mortar).at(0, -3 * (1 - rise), MORTAR);
        f.bone(pestle).at(0, 0.7f + lift - 3 * (1 - rise), MORTAR);
        float squash = next != null && next[0] - t < 6 ? 0.9f : 1;
        f.bone(rabbit).at(0, -4 * (1 - rise), MORTAR + 2.1f).scale(1, squash, 1);
        f.bone(ears).at(0, 2.85f * stage.size() * squash - 4 * (1 - rise), MORTAR + 1.8f)
                .rotX(next != null && next[1] == 1 ? -0.35f : 0.1f * sin(t * 0.07f));
        if (next != null && next[1] == 1 && next[0] - t > 0 && t % 3 == 0) {
            dustRing(f, BLOOD, 0, 3.6f, MORTAR, 0.9f, 10);
        }
        for (int[] blow : blows) {
            float radius = (t - blow[0]) * wave;
            if (t == blow[0]) {
                f.sound("block.anvil.land", 0, 1, MORTAR, 4f, blow[1] == 1 ? 1.4f : 0.6f);
                f.particle("CLOUD", 0, 1.2f, MORTAR, 12, 0.5f);
            }
            if (radius >= 0.8f && radius < MORTAR + 11 && t % 2 == 0) {
                dustRing(f, blow[1] == 1 ? BLOOD : FROST, 0, blow[1] == 1 ? 1.8f : 0.2f, MORTAR, radius,
                        Math.min(44, Math.round(radius * 5) + 8));
            }
        }
        int slot = 0;
        for (float[] drop : drops) {
            float since = t - drop[0];
            if (drop[3] != 0 || since < -24 || since > LASTS || slot >= flasks.length) continue;
            float x = drop[1], z = drop[2];
            if (since < 0) {
                float go = 1 + since / 24f;
                f.bone(flasks[slot++]).at(x * go, lerp(1.4f, 0.45f, go) + sin(PI * go) * 5, MORTAR + (z - MORTAR) * go);
                if (t % 4 == 0) dustRing(f, TIDE, x, 0.15f, z, 1.1f, 12);
            } else {
                // It soaks away, flickering as it goes
                float left = (LASTS - since) / 30f;
                f.bone(flasks[slot++]).at(x, 0.45f + 0.1f * sin(t * 0.15f), z).rotY(t * 0.08)
                        .scale(clamp(left, 0.35f, 1));
                if (t % 6 == 0) {
                    f.particle("WAX_ON", x, 1.2f, z, 2, 0.3f);
                    dustRing(f, GOLD, x, 0.12f, z, 1.1f, 10);
                }
            }
        }
        for (int i = slot; i < flasks.length; i++) f.bone(flasks[i]).hide();
        if (t % 4 == 0) UniqueKit.motes(f, stage.random, 10, 4);
    }

    @Override
    protected Coach goal(int t, Actor me) {
        float[] best = null;
        for (float[] drop : drops) {
            if (drop[3] != 0 || t > drop[0] + LASTS) continue;
            // The one already down and nearest, or else the next to land
            float cost = me.distanceXZ(drop[1], drop[2]) + Math.max(0, drop[0] + 4 - t) * 0.28f;
            if (best == null || cost < best[0]) best = new float[]{cost, drop[1], drop[2]};
        }
        return best == null ? Coach.run(0, 1, "Watch the rabbit") : Coach.run(best[1], best[2], "Catch the drop");
    }
}
