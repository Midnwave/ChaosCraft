package com.blockforge.chaoscraft.modes.bluemoon.attacks.display;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

import static com.blockforge.chaoscraft.modes.bluemoon.attacks.display.MoonKit.*;

/**
 * The hourglass that times the long night is cracked. Its star grains burst out, hit the floor hard and
 * lie glowing only a moment: catch enough of them before the glass runs out.
 */
final class LongNightGlass extends MoonJob {
    private static final float BACK = 11.5f;
    private static final int FALL = 30;

    private static final class Grain {
        float x, z;
        int land, gone;
        boolean taken;
    }

    private final List<Grain> grains = new ArrayList<>();
    private final Bone[] shown = new Bone[5];
    private Bone frame, top, bottom;
    private int need, caught, drop, stay;

    @Override
    protected void make() {
        need = Math.round(stage.option("grains"));
        drop = ticks(stage.option("drop-ticks"), 22);
        stay = ticks(90, 70);
        float s = stage.size();
        frame = bone();
        frame.add(box("dark_oak_planks", 0, 0.3f, 0, 4.4f * s, 0.6f, 3f));
        frame.add(box("dark_oak_planks", 0, 8.4f * s, 0, 4.4f * s, 0.6f, 3f));
        for (float x : new float[]{-1.9f, 1.9f}) {
            for (float z : new float[]{-1.2f, 1.2f}) {
                frame.add(box("gold_block", x * s, 4.35f * s, z, 0.3f, 7.8f * s, 0.3f));
            }
        }
        for (int i = 0; i < 5; i++) {
            float wide = (2.9f - i * 0.6f) * s;
            frame.add(box("tinted_glass", 0, (0.9f + i * 0.72f) * s, 0, wide, 0.66f * s, wide * 0.75f));
            frame.add(box("light_blue_stained_glass", 0, (7.8f - i * 0.72f) * s, 0, wide, 0.66f * s, wide * 0.75f));
        }
        // The crack the grains come out of
        frame.add(box("crying_obsidian", 0.1f, 4.4f * s, -0.45f, 0.12f, 1.4f, 0.1f).rotZ(0.6));
        frame.add(box("crying_obsidian", -0.2f, 4.0f * s, -0.45f, 0.1f, 0.8f, 0.1f).rotZ(-0.7));
        top = bone();
        top.add(box("sea_lantern", 0, 0, 0, 1.9f * s, 1.5f * s, 1.3f * s));
        bottom = bone();
        bottom.add(box("sea_lantern", 0, 0.5f, 0, 2.3f * s, 1f, 1.6f * s));
        for (int i = 0; i < shown.length; i++) {
            shown[i] = bone();
            star(shown[i], "pearlescent_froglight", 0, 0, 0, 0.8f);
        }
    }

    @Override
    protected float yardRadius() {
        return 10;
    }

    @Override
    protected int window() {
        return Math.round(stage.option("grains") * (stage.option("drop-ticks") + 34)) + 180;
    }

    @Override
    protected String task() {
        return "Catch the star grains before the night runs out";
    }

    private void release(Frame f, int t) {
        Grain grain = new Grain();
        // Somewhere out of reach of where you are now, so each one has to be run for
        for (int tries = 0; tries < 30; tries++) {
            float a = stage.random.nextFloat() * TAU, r = 2 + stage.random.nextFloat() * 6.5f;
            grain.x = sin(a) * r;
            grain.z = cos(a) * r;
            float away = stage.target.distanceXZ(grain.x, grain.z);
            if (away > 3.5f && away < 9 && Math.hypot(grain.x, grain.z) > 4) break;
        }
        grain.land = t + FALL;
        grain.gone = grain.land + stay;
        grains.add(grain);
        replan();
        f.sound("block.amethyst_block.break", 0, 4, BACK, 4f, 1.4f);
        f.particle("END_ROD", 0, 4.4f, BACK - 1, 10, 0.3f);
    }

    @Override
    protected void work(int t, Frame f) {
        if (t >= stage.warn() && (t - stage.warn()) % drop == 0) release(f, t);
        for (Grain grain : grains) {
            if (grain.taken || t < grain.land + 3 || t >= grain.gone) continue;
            for (Actor actor : stage.actors) {
                if (actor.distanceXZ(grain.x, grain.z) > 1.3f || actor.air >= 1.3f) continue;
                grain.taken = true;
                caught++;
                chime(f, grain.x, 1, grain.z, 5f, 0.8f + caught * 0.12f);
                if (caught < need) f.notice(caught + " of " + need + " grains", GOLD);
                break;
            }
        }
    }

    @Override
    protected boolean done() {
        return caught >= need;
    }

    @Override
    protected List<Hit> hazards(int t) {
        List<Hit> hits = new ArrayList<>();
        for (Grain grain : grains) {
            if (t >= grain.land && t < grain.land + 3) hits.add(new Hit.Circle(grain.x, grain.z, 1.5f, 0, 3));
        }
        return hits;
    }

    @Override
    protected void pose(int t, Frame f) {
        float rise = smooth(t / 24f);
        float s = stage.size(), left = succeeded() ? 1 : 1 - urgency();
        f.bone(frame).at(0, -9 * (1 - rise), BACK);
        f.bone(top).at(0, (5.2f + 0.7f * left) * s - 9 * (1 - rise), BACK).scale(0.3f + 0.7f * left, Math.max(0.05f, left), 1);
        f.bone(bottom).at(0, 0.6f * s - 9 * (1 - rise), BACK).scale(1, Math.max(0.05f, (1 - left) * 2), 1);
        if (!succeeded() && t % 3 == 0 && left > 0) {
            f.particle("END_ROD", 0, 3.4f * s, BACK, 2, 0.15f);
            f.dust(GOLD, 0, 4.4f * s, BACK - 0.8f, 3, 0.2f, 1.2f);
        }
        int slot = 0;
        for (int i = grains.size() - 1; i >= 0 && slot < shown.length; i--) {
            Grain grain = grains.get(i);
            if (grain.taken || t >= grain.gone || succeeded()) continue;
            String id = "grain" + i % 30;
            if (t < grain.land) {
                float k = 1 - (grain.land - t) / (float) FALL;
                float x = lerp(0, grain.x, k), z = lerp(BACK - 1, grain.z, k);
                float y = lerp(4.4f, 0.8f, k) + 4 * sin(k * PI);
                f.bone(shown[slot]).at(x, y, z).rotY(t * 0.5).rotX(t * 0.3);
                f.prop(id, "item:nether_star", x, y, z, t * 20f, 1.4f);
                f.particle("END_ROD", x, y, z, 2, 0.1f);
                if (t % 4 == 0) dustRing(f, BLOOD, grain.x, 0.15f, grain.z, 1.5f, 16);
            } else {
                boolean fading = grain.gone - t < 25;
                float y = 0.8f + 0.15f * sin(t * 0.25 + i);
                if (!fading || t % 4 < 2) f.bone(shown[slot]).at(grain.x, y, grain.z).rotY(t * 0.1);
                else f.bone(shown[slot]).hide();
                f.prop(id, "item:nether_star", grain.x, y + 0.3f, grain.z, t * 6f, 1.2f);
                if (t == grain.land) burst(f, grain.x, 0.4f, grain.z, 1.5f);
                if (t % 6 == 0) dustRing(f, GOLD, grain.x, 0.15f, grain.z, 1.3f, 12);
            }
            slot++;
        }
        for (int i = slot; i < shown.length; i++) f.bone(shown[i]).hide();
        if (!succeeded() && t > stage.warn() && t % 20 == 0) f.sound("block.note_block.hat", 0, 3, BACK, 5f, 0.6f + urgency());
        if (t == 2) f.sound("block.glass.break", 0, 4, BACK, 4f, 0.5f);
    }

    @Override
    protected Coach goal(int t, Actor me) {
        Grain best = null;
        float score = 1000;
        for (Grain grain : grains) {
            if (grain.taken || t >= grain.gone) continue;
            // Run for the nearest, counting one still in the air as a little further off
            float away = me.distanceXZ(grain.x, grain.z) + Math.max(0, grain.land + 3 - t) * 0.15f;
            if (away < score && grain.gone - t > me.distanceXZ(grain.x, grain.z) / 0.25f) {
                score = away;
                best = grain;
            }
        }
        if (best == null) return Coach.go(me.pos.x, me.pos.z, "Watch the glass");
        return Coach.run(best.x, best.z, "Catch the grain");
    }

    @Override
    protected int warningColour() {
        return GOLD;
    }
}
