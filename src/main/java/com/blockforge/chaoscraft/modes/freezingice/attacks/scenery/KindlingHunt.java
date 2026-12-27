package com.blockforge.chaoscraft.modes.freezingice.attacks.scenery;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.freezingice.attacks.display.FrostJob;

import java.util.ArrayList;
import java.util.List;

import static com.blockforge.chaoscraft.modes.freezingice.attacks.display.IceShapes.*;

/**
 * Night drops on the frozen wood and the great fire is nearly out. Gather the kindling scattered in the
 * dark while the wolves that have been waiting for this run you down.
 */
public class KindlingHunt extends FrostJob {
    private static final float RIM = 13;
    private static final int WATCH = 32;

    private static final class Lunge {
        float x, z, dx, dz;
        int start;
    }

    private int count, pack, gap;
    private float run;
    private final Tasks.Pickups wood = new Tasks.Pickups();
    private final List<Lunge> lunges = new ArrayList<>();
    private int[] takenAt;
    private Bone pyre, fire;
    private Bone[] bundles, trees;

    @Override
    protected void make() {
        count = Math.round(stage.option("bundles"));
        pack = Math.round(stage.option("wolves"));
        gap = Math.max(30, Math.round(stage.option("lunge-gap") / stage.speed()));
        run = 0.55f * clamp(stage.speed(), 0.75f, 1.3f);
        float turn = (float) (stage.random.nextDouble() * Math.PI * 2);
        for (int i = 0; i < count; i++) {
            float r = 6 + (i % 3) * 2.3f;
            float[] at = around(i, count, r, turn);
            wood.add(at[0], at[1]);
        }
        takenAt = new int[count];

        pyre = bone();
        for (int i = 0; i < 8; i++) {
            double a = i * Math.PI / 4;
            beam(pyre, i % 2 == 0 ? "spruce_log" : "dark_oak_log", sin(a) * 1.6f, 0, cos(a) * 1.6f, 0, 2.4f, 0, 0.34f);
            box(pyre, "cobblestone", sin(a + 0.4) * 2.0f, 0.2f, cos(a + 0.4) * 2.0f, 0.6f, 0.4f, 0.6f).rotY(a);
        }
        fire = bone();
        box(fire, "shroomlight", 0, 1.0f, 0, 0.8f, 0.8f, 0.8f).rotY(0.5).glow(0xFF8800);
        box(fire, "orange_stained_glass", 0, 1.8f, 0, 1.2f, 1.8f, 1.2f).rotY(1.1).glow(0xFF8800);
        box(fire, "yellow_stained_glass", 0, 2.9f, 0, 0.6f, 1.6f, 0.6f).rotY(0.3);

        bundles = new Bone[count];
        for (int i = 0; i < count; i++) {
            Bone bundle = bundles[i] = bone();
            for (int k = -1; k <= 1; k++) {
                box(bundle, "stripped_spruce_log[axis=x]", 0, 0.14f, k * 0.24f, 1.1f, 0.22f, 0.22f).rotY(k * 0.2);
            }
            box(bundle, "stripped_oak_log[axis=x]", 0, 0.34f, 0, 1.0f, 0.2f, 0.2f).rotY(-0.3);
            box(bundle, "brown_wool", 0, 0.22f, 0, 0.12f, 0.42f, 0.78f);
        }
        trees = new Bone[11];
        for (int i = 0; i < trees.length; i++) {
            float[] at = around(i, trees.length, 15.4f, 0.2f);
            Bone tree = trees[i] = bone();
            float h = 4.5f + (i % 3);
            box(tree, "spruce_log", at[0], h * 0.2f, at[1], h * 0.1f, h * 0.4f, h * 0.1f);
            for (int k = 0; k < 4; k++) {
                float y = h * (0.35f + 0.18f * k);
                float w = h * (0.55f - 0.11f * k);
                box(tree, "spruce_leaves", at[0], y, at[1], w, h * 0.14f, w).rotY(k * 0.6 + i);
                box(tree, "snow_block", at[0], y + h * 0.085f, at[1], w * 0.55f, h * 0.04f, w * 0.55f).rotY(k * 0.6 + i);
            }
        }
    }

    @Override
    protected int window() {
        return count * 45 + 150;
    }

    @Override
    protected String task() {
        return "Gather the kindling. Hop or dodge the wolves";
    }

    @Override
    protected float yardRadius() {
        return 14;
    }

    @Override
    protected List<Hit> hazards(int t) {
        List<Hit> zones = new ArrayList<>();
        for (Lunge wolf : lunges) {
            float far = (t - wolf.start) * run;
            if (far < 0 || far > RIM * 2) continue;
            zones.add(new Hit.Circle(wolf.x + wolf.dx * far, wolf.z + wolf.dz * far, 0.55f, 0, 0.65f));
        }
        return zones;
    }

    @Override
    protected void work(int t, Frame f) {
        int took = wood.take(stage.actors);
        if (took >= 0) {
            takenAt[took] = t;
            f.sound("block.wood.break", wood.x(took), 0.5f, wood.z(took), 3f, 1.2f);
            f.sound("entity.item.pickup", wood.x(took), 1, wood.z(took), 2f, 1.0f);
            f.particle("HAPPY_VILLAGER", wood.x(took), 0.8f, wood.z(took), 10, 0.4f);
        }
        if (t < stage.warn() || (t - stage.warn()) % gap != 0) return;
        for (int k = 0; k < pack; k++) {
            Actor prey = stage.actors.get((lunges.size()) % stage.actors.size());
            // Each wolf of the pack comes from its own side, a little after the one before
            double a = stage.random.nextDouble() * Math.PI * 2;
            Lunge wolf = new Lunge();
            wolf.x = prey.pos.x + sin(a) * RIM;
            wolf.z = prey.pos.z + cos(a) * RIM;
            wolf.dx = -sin(a);
            wolf.dz = -cos(a);
            wolf.start = t + WATCH + k * 12;
            lunges.add(wolf);
        }
        replan();
    }

    @Override
    protected boolean done() {
        return wood.all();
    }

    @Override
    protected void pose(int t, Frame f) {
        float rise = smooth(t / 24f);
        f.bone(pyre).at(0, -3 * (1 - rise), 0);
        int have = 0;
        for (int i = 0; i < count; i++) if (wood.taken(i)) have++;
        float blaze = succeeded() ? 1.3f + smooth((t - succeededAt()) / 16f) : 0.2f + 0.6f * have / count;
        f.bone(fire).at(0, -0.3f, 0).rotY(t * 0.18).scale(blaze, blaze * (1 + 0.15f * sin(t * 0.8)), blaze);
        if (t % 3 == 0) {
            f.particle(succeeded() ? "FLAME" : "SMALL_FLAME", 0, 1.5f, 0, (int) (4 + 14 * blaze), 0.4f * blaze);
            f.particle("CAMPFIRE_COSY_SMOKE", 0, 3, 0, 2, 0.3f);
        }
        if (t == succeededAt()) {
            f.sound("item.firecharge.use", 0, 2, 0, 5f, 0.5f);
            f.particle("LAVA", 0, 2, 0, 50, 1.6f);
            f.particle("FLAME", 0, 3, 0, 120, 3);
        }
        for (Bone tree : trees) f.bone(tree).at(0, -7 * (1 - rise), 0);

        for (int i = 0; i < count; i++) {
            Frame.State bundle = f.bone(bundles[i]);
            if (!wood.taken(i)) {
                bundle.at(wood.x(i), 0.05f, wood.z(i)).rotY(i * 1.3);
                f.prop("stick" + i, "item:stick", wood.x(i), 1.1f + 0.15f * sin(t * 0.2 + i), wood.z(i), t * 0.1f, 1.4f);
                if (t % 9 == i % 9) f.particle("SMALL_FLAME", wood.x(i), 0.7f, wood.z(i), 2, 0.25f);
                continue;
            }
            float u = smooth((t - takenAt[i]) / 16f);
            bundle.at(wood.x(i) * (1 - u), 4 * sin(Math.PI * u), wood.z(i) * (1 - u)).rotY(u * 6);
            if (u >= 1) bundle.hide();
        }

        int shown = 0;
        for (Lunge wolf : lunges) {
            if (succeeded()) break;
            int left = wolf.start - t;
            float far = (t - wolf.start) * run;
            if (left > WATCH || far > RIM * 2) continue;
            String id = "wolf" + shown++;
            float way = heading(wolf.dx, wolf.dz);
            if (left > 0) {
                f.prop(id, "mob:wolf", wolf.x, 0, wolf.z, way, 2.0f);
                f.dust(0xFF2222, wolf.x + wolf.dx, 1.4f, wolf.z + wolf.dz, 2, 0.15f, 1.6f);
                if (t % 4 == 0) {
                    for (float u = 2; u < RIM * 2; u += 2) {
                        f.dust(0xFF6655, wolf.x + wolf.dx * u, 0.15f, wolf.z + wolf.dz * u, 1, 0.05f, 1.0f);
                    }
                }
                if (left == WATCH) f.sound("entity.wolf.ambient", wolf.x, 1, wolf.z, 5f, 0.5f);
            } else {
                float x = wolf.x + wolf.dx * far, z = wolf.z + wolf.dz * far;
                f.prop(id, "mob:wolf", x, 0.1f * Math.abs(sin(t * 1.1)), z, way, 2.0f);
                frost(f, x - wolf.dx, 0.3f, z - wolf.dz, 6, 0.4f);
                if (left == 0) f.sound("entity.wolf.hurt", wolf.x, 1, wolf.z, 5f, 0.5f);
                chill(f, 1, x, z, 0.8f);
            }
            if (shown >= 20) break;
        }
        if (t % 5 == 0) frost(f, sin(t * 0.05) * 9, 6, cos(t * 0.07) * 9, 24, 5);
        if (t % 80 == 30 && !succeeded()) f.sound("entity.wolf.whine", 0, 4, 12, 4f, 0.5f);
        if (t % 40 == 0 && !succeeded()) chill(f, 1, 0, 0, 14);
    }

    @Override
    protected Coach wish(int t, Actor me) {
        return wood.coach(me, "Gather the kindling");
    }
}
