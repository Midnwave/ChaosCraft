package com.blockforge.chaoscraft.modes.bluemoon.attacks.reflex;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

import static com.blockforge.chaoscraft.modes.bluemoon.attacks.display.MoonKit.*;

/**
 * Your own echo steps out of the moonlight and walks exactly where you walked, a moment behind. Never
 * stop, and never turn back into it. Later there are more of them.
 */
final class MoonEcho extends ZoneScript {
    private static final float ROUND = 3.9f;
    private static final int MOST = 3;

    private float[] xs, zs;
    private int recorded = -1;
    private int echoes, active;
    private int[] delay, wakes;
    private float way, radius;
    private final Bone[] torso = new Bone[MOST], arms = new Bone[MOST], leftLeg = new Bone[MOST], rightLeg = new Bone[MOST];
    private Bone mirror;

    @Override
    protected void build() {
        echoes = Math.round(stage.option("echoes"));
        active = Math.max(100, Math.round(stage.option("active-ticks") / stage.speed()));
        int first = Math.max(20, Math.round(stage.option("delay-ticks") / stage.speed()));
        radius = 0.45f * clamp(stage.size(), 0.7f, 1.3f);
        way = stage.random.nextBoolean() ? 1 : -1;
        delay = new int[echoes];
        wakes = new int[echoes];
        for (int i = 0; i < echoes; i++) {
            delay[i] = Math.min(66, first + i * 13);
            wakes[i] = stage.warn() + i * active / 4;
        }
        xs = new float[duration() + 1];
        zs = new float[duration() + 1];
        for (int i = 0; i < echoes; i++) {
            String skin = i == 0 ? "light_blue_stained_glass" : i == 1 ? "purple_stained_glass" : "cyan_stained_glass";
            torso[i] = bone();
            torso[i].add(box(skin, 0, 1.1f, 0, 0.5f, 0.7f, 0.28f));
            torso[i].add(box(skin, 0, 1.68f, 0, 0.44f, 0.44f, 0.44f));
            torso[i].add(box("sea_lantern", -0.1f, 1.72f, 0.21f, 0.09f, 0.07f, 0.04f));
            torso[i].add(box("sea_lantern", 0.1f, 1.72f, 0.21f, 0.09f, 0.07f, 0.04f));
            torso[i].add(box("sea_lantern", 0, 1.15f, 0.14f, 0.12f, 0.12f, 0.04f).rotZ(PI / 4));
            arms[i] = bone();
            for (int side = -1; side <= 1; side += 2) arms[i].add(box(skin, side * 0.36f, -0.3f, 0, 0.18f, 0.66f, 0.2f));
            leftLeg[i] = bone();
            leftLeg[i].add(box(skin, -0.13f, -0.37f, 0, 0.21f, 0.74f, 0.24f));
            rightLeg[i] = bone();
            rightLeg[i].add(box(skin, 0.13f, -0.37f, 0, 0.21f, 0.74f, 0.24f));
        }
        mirror = bone();
        mirror.add(box("smooth_quartz", 0, 1.3f, 0, 1.7f, 2.6f, 0.2f));
        mirror.add(box("light_blue_stained_glass", 0, 1.3f, 0.13f, 1.35f, 2.2f, 0.06f));
        mirror.add(box("gold_block", 0, 2.75f, 0, 1.9f, 0.3f, 0.3f));
        mirror.add(box("gold_block", 0, 0.1f, 0, 1.9f, 0.2f, 0.4f));
        for (int side = -1; side <= 1; side += 2) mirror.add(box("gold_block", side * 0.92f, 1.4f, 0, 0.18f, 2.7f, 0.26f));
        rail(fence(0));
    }

    @Override
    public Fence fence(int t) {
        return Fence.circle(0, 0, 5);
    }

    @Override
    public int duration() {
        return stage.warn() + active + 12;
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        if (t >= stage.warn() + active) return hits;
        for (int i = 0; i < echoes; i++) {
            int was = t - delay[i];
            if (t < wakes[i] + delay[i] || was < 0 || was > recorded) continue;
            hits.add(new Hit.Circle(xs[was], zs[was], radius, 0, 2));
        }
        return hits;
    }

    @Override
    public Coach coach(int t, Actor me) {
        float a = heading(me.pos.x, me.pos.z);
        float out = (float) Math.hypot(me.pos.x, me.pos.z);
        float to = out < ROUND - 0.8f ? a + way * 0.15f : a + way * 0.5f;
        return Coach.run(sin(to) * ROUND, cos(to) * ROUND, "Keep going!");
    }

    @Override
    protected int warningColour() {
        return VIOLET;
    }

    @Override
    protected void show(int t, Frame f) {
        for (Bone bone : bones()) f.bone(bone).visible = false;
        if (t < xs.length) {
            xs[t] = stage.target.pos.x;
            zs[t] = stage.target.pos.z;
            recorded = t;
        }
        replan();
        float up = smooth(t / 16f);
        on(f, mirror).at(0, -3 * (1 - up), 6);
        for (int i = 0; i < echoes; i++) {
            int walks = wakes[i] + delay[i];
            int was = t - delay[i];
            if (t < wakes[i] || t >= stage.warn() + active + 8 || was < 0) continue;
            // Stands where you stood, filling in, before it sets off
            int from = Math.max(was, wakes[i]);
            if (t < walks) from = wakes[i];
            float x = xs[from], z = zs[from];
            int before = Math.max(0, from - 2);
            float dx = x - xs[before], dz = z - zs[before];
            float moving = (float) Math.hypot(dx, dz);
            float yaw = moving > 0.05f ? heading(dx, dz) : heading(stage.target.pos.x - x, stage.target.pos.z - z);
            float swing = moving > 0.05f && t >= walks ? sin(t * 0.7 + i) * 0.7f : 0;
            float grow = t < walks ? smooth((t - wakes[i]) / (float) delay[i]) : 1;
            on(f, torso[i]).at(x, 0, z).rotY(yaw).scale(grow);
            on(f, arms[i]).at(x, 1.42f * grow, z).rotY(yaw).rotX(swing).scale(grow);
            on(f, leftLeg[i]).at(x, 0.75f * grow, z).rotY(yaw).rotX(-swing).scale(grow);
            on(f, rightLeg[i]).at(x, 0.75f * grow, z).rotY(yaw).rotX(swing).scale(grow);
            if (t == wakes[i]) {
                f.sound("entity.illusioner.mirror_move", x, 1, z, 3, 0.8f + i * 0.2f);
                f.particle("SOUL", x, 1, z, 20, 0.5f);
            }
            if (t == walks) f.sound("block.amethyst_block.resonate", x, 1, z, 3, 0.7f);
            if (t % 2 == 0) f.dust(i == 0 ? FROST : i == 1 ? VIOLET : TIDE, x, 0.12f, z, 3, 0.2f, 1.4f);
            if (t % 14 == i * 4 && t >= walks) f.sound("block.powder_snow.step", x, 0.2f, z, 2, 1.4f);
        }
    }
}
