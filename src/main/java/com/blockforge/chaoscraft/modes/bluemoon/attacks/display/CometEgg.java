package com.blockforge.chaoscraft.modes.bluemoon.attacks.display;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

import static com.blockforge.chaoscraft.modes.bluemoon.attacks.display.MoonKit.*;

/**
 * Something is hatching inside a fallen comet. Crack the four lights that circle the shell before it
 * breaks out. It pulses rings of frost, and every light you break spits a spear of ice the way it faced.
 */
final class CometEgg extends MoonJob {
    private static final float CZ = 6.2f;
    private static final int LIGHTS = 4;

    private final Tasks.WeakPoints weak = new Tasks.WeakPoints();
    private Bone shell, nest, core, eye;
    private final Bone[] lights = new Bone[LIGHTS];
    private final Bone[] spears = new Bone[LIGHTS];
    private final float[][] spat = new float[LIGHTS][];
    private float turn, reach, pace;
    private int punches, pulse, lastBroke;

    @Override
    protected void make() {
        punches = Math.round(stage.option("punches"));
        pulse = ticks(stage.option("pulse-ticks"), 30);
        turn = stage.random.nextFloat() * TAU;
        pace = (stage.random.nextBoolean() ? 1 : -1) * 0.006f * stage.speed();
        reach = 2.1f * clamp(stage.size(), 0.9f, 1.1f);
        float s = clamp(stage.size(), 0.7f, 1.4f);
        shell = bone();
        ball(shell, "packed_ice", 1.55f * s, 56, 0, 1.9f, 0);
        ball(shell, "tinted_glass", 1.75f * s, 26, 0, 1.9f, 0);
        for (int i = 0; i < 9; i++) {
            float a = TAU * i / 9;
            shell.add(box("crying_obsidian", sin(a) * 1.6f * s, 1.2f + (i % 3) * 0.6f, cos(a) * 1.6f * s,
                    0.12f, 1.2f, 0.12f).rotZ(0.5 * sin(i * 3)));
        }
        nest = bone();
        for (int i = 0; i < 14; i++) {
            float a = TAU * i / 14, r = 2.1f + (i % 3) * 0.3f;
            nest.add(box(i % 2 == 0 ? "blackstone" : "end_stone", sin(a) * r, 0.25f, cos(a) * r, 1.1f, 0.5f, 0.8f)
                    .rotY(a).rotZ(0.2 * (i % 3 - 1)));
            if (i % 3 == 0) spike(nest, "blue_ice", "sea_lantern", sin(a) * 2.7f, 0, cos(a) * 2.7f, 1.3f, 0.45f);
        }
        core = bone();
        orb(core, "verdant_froglight", 0.7f, 0, 0, 0);
        eye = bone();
        eye.add(box("black_concrete", 0, 0, 0, 0.22f, 0.9f, 0.18f));
        eye.add(box("ochre_froglight", 0, 0, -0.04f, 0.9f, 0.55f, 0.12f));
        for (int i = 0; i < LIGHTS; i++) {
            float[] p = light(i, 0);
            weak.add("light" + i, p[0], 1.2f, p[1], 0.7f, punches);
            lights[i] = bone();
            orb(lights[i], "pearlescent_froglight", 0.38f, 0, 0, 0);
            star(lights[i], "amethyst_block", 0, 0, 0, 0.9f);
            spears[i] = bone();
            for (int k = 0; k < 9; k++) {
                spike(spears[i], "blue_ice", "white_stained_glass", (k % 2) * 0.3f - 0.15f, 0, 2.2f + k * 0.9f,
                        1.2f + (k % 3) * 0.5f, 0.55f);
            }
        }
    }

    private float[] light(int i, int t) {
        float a = turn + TAU * i / LIGHTS + pace * t;
        return new float[]{sin(a) * reach, CZ + cos(a) * reach, a};
    }

    @Override
    protected float yardRadius() {
        return 10.5f;
    }

    @Override
    protected int window() {
        return LIGHTS * (Math.round(stage.option("punches")) * 14 + 60) + 120;
    }

    @Override
    protected String task() {
        return "Crack all four lights before it hatches";
    }

    @Override
    public void onStrike(String id, Actor by) {
        if (!weak.strike(id, now) || !weak.broken(id)) return;
        int i = Integer.parseInt(id.substring(5));
        spat[i] = new float[]{now + 28, light(i, now)[2]};
        lastBroke = now;
        replan();
    }

    @Override
    protected boolean done() {
        return weak.allBroken();
    }

    @Override
    protected List<Hit> hazards(int t) {
        List<Hit> hits = new ArrayList<>();
        int since = t - stage.warn() - 24;
        if (since >= 0) {
            float r = 2.2f + (since % pulse) * 0.42f;
            if (r < 10) hits.add(new Hit.Ring(0, CZ, r, 0.4f, 0, 0.55f));
        }
        for (float[] spear : spat) {
            if (spear == null || t < spear[0] || t >= spear[0] + 4) continue;
            hits.add(new Hit.Lane(0, CZ, sin(spear[1]) * 10, CZ + cos(spear[1]) * 10, 1.3f, 0, 3));
        }
        return hits;
    }

    @Override
    protected void pose(int t, Frame f) {
        float rise = smooth(t / 24f);
        float urge = succeeded() ? 0 : urgency();
        float rock = urge * 0.14f * sin(t * (0.3 + urge));
        f.bone(nest).at(0, -1 + rise, CZ);
        if (succeeded()) {
            // Cold again: it sinks back into its nest
            float gone = smooth((t - succeededAt()) / 20f);
            f.bone(shell).at(0, -2.5f * gone, CZ).scale(1 - gone * 0.3f);
        } else if (t >= deadline()) {
            f.bone(shell).at(0, 0, CZ).scale(1 + 0.3f * (t - deadline()), Math.max(0.05f, 1 - (t - deadline()) / 6f),
                    1 + 0.3f * (t - deadline()));
        } else {
            f.bone(shell).at(0, 14 * (1 - rise), CZ).rotZ(rock).rotY(t * 0.004);
        }
        float beat = 1 + 0.15f * sin(t * (0.25 + urge * 0.5));
        if (succeeded()) f.bone(core).hide();
        else f.bone(core).at(0, 1.9f + 14 * (1 - rise), CZ).rotY(t * 0.05).scale(beat * rise);
        float face = heading(stage.target.pos.x, stage.target.pos.z - CZ);
        if (urge > 0.45f && !succeeded()) {
            f.bone(eye).at(sin(face) * 1.9f, 2.1f, CZ + cos(face) * 1.9f).rotY(face)
                    .scale(1, (t % 37 < 3) ? 0.1f : smooth((urge - 0.45f) * 5), 1);
        } else f.bone(eye).hide();
        for (int i = 0; i < LIGHTS; i++) {
            String id = "light" + i;
            float[] p = light(i, t);
            weak.move(id, p[0], 1.2f, p[1]);
            if (weak.broken(id)) f.bone(lights[i]).hide();
            else {
                f.bone(lights[i]).at(p[0], 1.2f - 3 * (1 - rise), p[1]).rotY(t * 0.1 + i)
                        .scale(0.7f + 0.3f * weak.health(id) / punches);
            }
            float[] spear = spat[i];
            if (spear != null && t >= spear[0] - 3 && t < spear[0] + 14) {
                f.bone(spears[i]).at(0, 0, CZ).rotY(spear[1])
                        .scale(1, Math.max(0.05f, smooth((t - spear[0] + 3) / 3f) * (1 - smooth((t - spear[0] - 7) / 7f))), 1);
                if (t == spear[0]) {
                    f.sound("block.glass.break", sin(spear[1]) * 4, 1, CZ + cos(spear[1]) * 4, 4f, 0.5f);
                    for (int k = 3; k < 10; k += 2) f.particle("SNOWFLAKE", sin(spear[1]) * k, 0.6f, CZ + cos(spear[1]) * k, 6, 0.4f);
                }
            } else f.bone(spears[i]).hide();
        }
        if (!succeeded() && t < deadline()) weak.declare(f);
        if (t == lastBroke && t > 0) {
            f.sound("block.amethyst_block.break", 0, 2, CZ, 5f, 0.5f);
            f.particle("END_ROD", 0, 2, CZ, 30, 1.4f);
        }
        int since = t - stage.warn() - 24;
        if (since >= 0 && since % pulse == 0 && !succeeded() && t < deadline()) {
            f.sound("entity.warden.heartbeat", 0, 2, CZ, 5f, 0.6f + urge * 0.6f);
        }
        if (t == 2) f.sound("entity.generic.explode", 0, 1, CZ, 2f, 0.5f);
    }

    @Override
    protected Coach goal(int t, Actor me) {
        int pick = -1;
        float best = 1000;
        for (int i = 0; i < LIGHTS; i++) {
            if (weak.broken("light" + i)) continue;
            float[] p = light(i, t);
            float away = me.distanceXZ(p[0], p[1]);
            if (away < best) {
                best = away;
                pick = i;
            }
        }
        if (pick < 0) return Coach.NONE;
        float[] here = light(pick, t), soon = light(pick, t + 6);
        Coach go = Coach.run(sin(soon[2]) * (reach + 1.4f), CZ + cos(soon[2]) * (reach + 1.4f), "Crack the lights")
                .lookingAt(here[0], here[1]);
        return best <= 3.5f ? go.striking("light" + pick) : go;
    }
}
