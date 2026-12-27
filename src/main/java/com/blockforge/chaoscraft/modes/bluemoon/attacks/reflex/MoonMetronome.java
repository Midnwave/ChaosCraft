package com.blockforge.chaoscraft.modes.bluemoon.attacks.reflex;

import com.blockforge.chaoscraft.api.rig.*;

import static com.blockforge.chaoscraft.modes.bluemoon.attacks.display.MoonKit.*;

/**
 * A metronome as tall as a house keeps time, and every beat crushes the half of the floor it swings to.
 * Cross on each beat as it quickens. Sometimes it strikes the same side twice: hold your nerve.
 */
final class MoonMetronome extends Snap {
    private static final float HALF = 3f, DEEP = 3.2f, AXIS = 4.2f;

    private int[] beats, sides;
    private Bone body, arm, weight, shards;

    @Override
    protected void build() {
        int count = Math.round(stage.option("beats"));
        float interval = stage.option("start-ticks") / stage.speed();
        float repeat = stage.option("repeats");
        beats = new int[count];
        sides = new int[count];
        int t = stage.warn(), side = stage.random.nextBoolean() ? 1 : -1;
        for (int i = 0; i < count; i++) {
            int step = Math.max(14, Math.round(interval));
            t += i == 0 ? Math.max(20, step) : step;
            // Never the same side three times over, and the second is always the other one
            boolean again = i > 1 && sides[i - 1] != sides[i - 2] && stage.random.nextFloat() < repeat;
            side = i > 0 && !again ? -sides[i - 1] : i > 0 ? sides[i - 1] : side;
            beats[i] = t;
            sides[i] = side;
            blow(i == 0 ? t - step : beats[i - 1] + 2, t, 3, new Hit.Rect(side * 1.75f, 0, 1.7f, DEEP + 0.4f, 0, 0, 3));
            interval *= 0.93f;
        }
        body = bone();
        for (int k = 0; k < 6; k++) {
            float w = 2.6f - k * 0.34f;
            body.add(box(k % 2 == 0 ? "dark_oak_planks" : "stripped_dark_oak_log", 0, 0.45f + k * 0.85f, AXIS + 0.55f, w, 0.85f, 1.0f));
        }
        body.add(box("gold_block", 0, 5.65f, AXIS + 0.55f, 0.55f, 0.4f, 0.6f));
        body.add(box("gold_block", 0, 0.1f, AXIS + 0.55f, 3.1f, 0.2f, 1.3f));
        for (int k = -3; k <= 3; k++) body.add(box("quartz_block", k * 0.16f, 3.2f + (k == 0 ? 0.3f : 0), AXIS + 0.02f, 0.06f, 0.24f, 0.05f));
        arm = bone();
        arm.add(box("iron_block", 0, 2.5f, 0, 0.18f, 5.0f, 0.12f));
        arm.add(box("gold_block", 0, 0, 0, 0.5f, 0.5f, 0.3f).rotZ(PI / 4));
        weight = moon(bone(), "sea_lantern", "blue_ice", 0.75f * stage.size(), 0, 0, 0);
        shards = bone();
        for (int k = 0; k < 12; k++) {
            float x = -1.2f + (k % 3) * 1.2f, z = -2.6f + (k / 3) * 1.73f;
            shards.add(box("packed_ice", x + (k % 2) * 0.3f, 0, z, 0.55f, 1.0f, 0.55f).rotY(k).rotX(0.2));
            shards.add(box("blue_ice", x + (k % 2) * 0.3f, -0.6f, z, 0.26f, 0.4f, 0.26f).rotY(k + 0.4));
        }
        rail(fence(0));
    }

    @Override
    public Fence fence(int t) {
        return Fence.box(0, 0, HALF, DEEP);
    }

    @Override
    public int duration() {
        return beats[beats.length - 1] + 20;
    }

    @Override
    protected void play(int t, Frame f) {
        int i = 0;
        while (i < beats.length && beats[i] + 4 <= t) i++;
        float lean = 0;
        if (i < beats.length) {
            int from = i == 0 ? stage.warn() : beats[i - 1] + 4;
            float before = i == 0 ? 0 : sides[i - 1];
            // Tips over toward the side it will hit, and lands on the beat
            float u = clamp((t - from) / (float) (beats[i] - from), 0, 1);
            lean = lerp(before, sides[i], smooth(u * 1.4f));
            int side = sides[i];
            float fall = clamp((t - beats[i] + 7) / 7f, 0, 1);
            if (t > beats[i] - Math.min(14, beats[i] - from)) {
                on(f, shards).at(side * 1.8f, t < beats[i] ? 5.2f - 4.6f * fall * fall : 0.6f, 0);
                if (t % 3 == 0) {
                    for (int k = 0; k < 8; k++) f.dust(FROST, side * (0.4f + (k % 4) * 0.8f), 0.12f, -2 + (k / 4) * 4, 1, 0.1f, 1.8f);
                    dustLine(f, FROST, side * 0.15f, 0.15f, -DEEP, side * 0.15f, 0.15f, DEEP, 12);
                }
            }
            if (t == beats[i]) {
                f.sound("block.note_block.hat", side * 2, 1, 0, 3, i % 2 == 0 ? 0.8f : 1.2f);
                f.sound("block.glass.break", side * 2, 0.5f, 0, 2.5f, 0.7f);
                for (int k = -1; k <= 1; k++) f.particle("SNOWFLAKE", side * 1.8f, 0.4f, k * 1.7f, 18, 0.9f);
            }
            if (t == beats[i] - 8) f.sound("block.note_block.bass", side * 2, 2, 0, 2, side > 0 ? 1.3f : 0.8f);
        }
        float up = smooth(t / 16f);
        float sink = -7 * (1 - up);
        float angle = lean * 0.62f;
        on(f, body).at(0, sink, 0);
        on(f, arm).at(0, 0.9f + sink, AXIS).rotZ(-angle);
        on(f, weight).at(sin(angle) * 4.2f, 0.9f + cos(angle) * 4.2f + sink, AXIS - 0.45f).rotZ(-angle * 2);
    }
}
