package com.blockforge.chaoscraft.modes.bluemoon.attacks.scenery;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.bluemoon.attacks.display.MoonJob;

import java.util.ArrayList;
import java.util.List;

import static com.blockforge.chaoscraft.modes.bluemoon.attacks.display.MoonKit.*;

/**
 * The night freezes solid. Only the braziers keep it off, one at a time, and everyone has to crowd the
 * same one before it dies and another catches, while icicles come down.
 */
final class ColdSnap extends MoonJob {
    private static final String[] PETS = {"mob:fox", "mob:rabbit", "mob:cat", "mob:rabbit"};

    private final List<float[]> falls = new ArrayList<>();
    private final Bone[] icicles = new Bone[6];
    private Bone[] braziers, flames;
    private Bone woods;
    private float[][] fires;
    private float radius;
    private int count, need, warm, lit, drops, gap;

    @Override
    protected void make() {
        count = Math.round(stage.option("fires"));
        need = ticks(stage.option("share-ticks"), 20);
        gap = ticks(36, 22);
        radius = 3f * clamp(stage.size(), 0.85f, 1.2f);
        fires = new float[count][];
        braziers = new Bone[count];
        flames = new Bone[count];
        float a = stage.random.nextFloat() * TAU;
        for (int i = 0; i < count; i++) {
            float r = 6.8f + stage.random.nextFloat() * 1.5f, x = sin(a) * r, z = cos(a) * r;
            fires[i] = new float[]{x, z};
            a += PI * (0.7f + 0.6f * stage.random.nextFloat()) * (stage.random.nextBoolean() ? 1 : -1);
            braziers[i] = bone();
            braziers[i].add(box("polished_blackstone", x, 0.2f, z, 1.5f, 0.4f, 1.5f));
            braziers[i].add(box("polished_blackstone", x, 0.2f, z, 1.5f, 0.38f, 1.5f).rotY(PI / 4));
            for (int k = 0; k < 4; k++) {
                float q = PI / 4 + TAU * k / 4;
                braziers[i].add(box("iron_chain", x + sin(q) * 0.75f, 0.85f, z + cos(q) * 0.75f, 0.5f, 0.9f, 0.5f));
            }
            braziers[i].add(box("campfire[lit=false]", x, 0.7f, z, 1f, 0.7f, 1f));
            flames[i] = bone();
            flames[i].add(box("campfire[lit=true]", x, 0.72f, z, 1.06f, 0.74f, 1.06f));
            flames[i].add(box("orange_stained_glass", x, 1.5f, z, 0.55f, 1.1f, 0.55f).rotY(PI / 4));
            flames[i].add(box("shroomlight", x, 1.2f, z, 0.35f, 0.5f, 0.35f));
            flames[i].add(box("yellow_stained_glass", x, 2.3f, z, 0.28f, 0.6f, 0.28f).rotY(0.3));
        }
        for (int i = 0; i < icicles.length; i++) {
            icicles[i] = bone();
            icicles[i].add(box("packed_ice", 0, 1.5f, 0, 0.75f, 0.9f, 0.75f));
            icicles[i].add(box("blue_ice", 0, 0.8f, 0, 0.48f, 0.7f, 0.48f).rotY(0.5));
            icicles[i].add(box("light_blue_stained_glass", 0, 0.25f, 0, 0.22f, 0.6f, 0.22f).rotY(1));
        }
        woods = bone();
        Frostland.trees(woods, stage.random, 14, 14);
        Frostland.shards(woods, stage.random, 13.6f, 12);
    }

    @Override
    protected float yardRadius() {
        return 13;
    }

    @Override
    protected int window() {
        return count * (Math.round(stage.option("share-ticks")) + 120) + 80;
    }

    @Override
    protected String task() {
        return stage.actors.size() > 1 ? "All of you to the same fire!" : "Keep to the fire as it moves!";
    }

    @Override
    protected List<Hit> hazards(int t) {
        List<Hit> hits = new ArrayList<>();
        for (float[] fall : falls) {
            if (t >= fall[0] && t < fall[0] + 3) {
                hits.add(new Hit.Circle(fall[1], fall[2], 1.2f * clamp(stage.size(), 0.8f, 1.2f), 0, 3));
            }
        }
        return hits;
    }

    @Override
    protected void work(int t, Frame f) {
        if (t >= stage.warn() && (t - stage.warn()) % gap == 0) {
            Actor at = stage.actors.get(drops % stage.actors.size());
            falls.add(new float[]{t + 30, at.pos.x + (stage.random.nextFloat() - 0.5f) * 1.6f,
                    at.pos.z + (stage.random.nextFloat() - 0.5f) * 1.6f});
            drops++;
            replan();
            f.sound("block.pointed_dripstone.land", at.pos.x, 6, at.pos.z, 2f, 0.6f);
        }
        if (lit >= count) return;
        float[] fire = fires[lit];
        boolean all = true;
        for (Actor actor : stage.actors) all &= actor.distanceXZ(fire[0], fire[1]) <= radius;
        if (!all) return;
        if (warm % 10 == 0) f.sound("block.note_block.bell", fire[0], 1, fire[1], 2f, 0.8f + warm / (float) need);
        if (++warm >= need) {
            warm = 0;
            lit++;
            f.sound("block.fire.extinguish", fire[0], 1, fire[1], 4f, 0.7f);
            f.particle("LARGE_SMOKE", fire[0], 1.4f, fire[1], 24, 0.7f);
            if (lit < count) {
                f.notice("That one is dying. Next fire!", GOLD);
                f.sound("item.firecharge.use", fires[lit][0], 1, fires[lit][1], 5f, 0.8f);
                f.particle("FLAME", fires[lit][0], 1, fires[lit][1], 30, 0.8f);
            }
        }
    }

    @Override
    protected boolean done() {
        return lit >= count;
    }

    @Override
    protected void pose(int t, Frame f) {
        float rise = smooth(t / 24f);
        f.bone(woods).at(0, -5 * (1 - rise), 0);
        for (int i = 0; i < count; i++) {
            f.bone(braziers[i]).at(0, -2 * (1 - rise), 0);
            if (i == lit || succeeded()) {
                f.bone(flames[i]).at(0, 0.08f * sin(t * 0.7 + i), 0);
                if (t % 3 == 0) {
                    f.particle("FLAME", fires[i][0], 1.3f, fires[i][1], 4, 0.3f);
                    f.particle("CAMPFIRE_COSY_SMOKE", fires[i][0], 2.6f, fires[i][1], 1, 0.1f);
                }
            } else f.bone(flames[i]).hide();
        }
        if (!succeeded() && lit < count) {
            float[] fire = fires[lit];
            if (t % 4 == 0) {
                dustRing(f, GOLD, fire[0], 0.15f, fire[1], radius, 36);
                if (warm > 0) dustRing(f, 0xFF7A30, fire[0], 0.2f, fire[1], radius * warm / need, 24);
            }
            if (t % 12 == 0) f.sound("block.campfire.crackle", fire[0], 1, fire[1], 3f, 1f);
            // Creatures of the night warming themselves at the back of the heat
            for (int k = 0; k < PETS.length; k++) {
                float q = TAU * k / PETS.length + 0.6f;
                float x = fire[0] + sin(q) * (radius + 0.6f), z = fire[1] + cos(q) * (radius + 0.6f);
                f.prop("pet" + k, PETS[k], x, 0, z, heading(fire[0] - x, fire[1] - z), 0.9f);
            }
        }
        int slot = 0;
        for (float[] fall : falls) {
            float left = fall[0] - t;
            if (left < -6 || left > 30 || slot >= icicles.length) continue;
            float high = Math.max(0, left * 0.42f);
            f.bone(icicles[slot++]).at(fall[1], high, fall[2]);
            if (left > 0 && t % 5 == 0) dustRing(f, FROST, fall[1], 0.15f, fall[2], 1.2f, 12);
            if (left == 0) burst(f, fall[1], 0.3f, fall[2], 1.5f);
        }
        for (int i = slot; i < icicles.length; i++) f.bone(icicles[i]).hide();
        if (t % 2 == 0) Frostland.flurry(f, stage.random, 13, succeeded() ? 4 : 14);
        if (!succeeded() && t % 40 == 0) f.sound("entity.breeze.shoot", 0, 4, 0, 4f, 0.5f);
        if (t == 2) f.sound("entity.elder_guardian.curse", 0, 3, 0, 2f, 1.6f);
    }

    @Override
    protected Coach goal(int t, Actor me) {
        if (lit >= count) return Coach.NONE;
        int seat = Frostland.seat(stage.actors, me), n = stage.actors.size();
        float apart = n > 1 ? 1.1f : 0;
        return Coach.run(fires[lit][0] + sin(TAU * seat / n) * apart, fires[lit][1] + cos(TAU * seat / n) * apart,
                "Get to the fire");
    }
}
