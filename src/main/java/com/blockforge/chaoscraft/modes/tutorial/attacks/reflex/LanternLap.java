package com.blockforge.chaoscraft.modes.tutorial.attacks.reflex;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

/**
 * A toy lighthouse on wheels circles the yard with its lamp turned on you. Keep your back to it,
 * turning as it goes round, and watch for it coming back the other way. When the bulb blinks out you
 * may look where you like.
 */
class LanternLap extends Drill {
    private static final float TRACK = 7;
    private static final int PAUSE = 14;

    private Bone cart, tower, lit, dark, track;
    private float[] angle;

    @Override
    protected void build() {
        float laps = stage.option("laps");
        float total = laps * Kit.TURN;
        float step = Kit.TURN / beat(stage.option("turn-ticks"), 80);
        // Each leg is over a lap long, so every side of the yard gets looked at
        int legs = 1 + Math.min(Math.round(stage.option("reverses")), Math.max(0, (int) (laps / 1.25f) - 1));
        float leg = total / legs;
        List<Float> path = new ArrayList<>();
        float a = (float) Math.PI;
        for (int t = 0; t < stage.warn(); t++) path.add(a);
        for (int i = 0; i < legs; i++) {
            int dir = i % 2 == 0 ? 1 : -1;
            for (float gone = 0; gone < leg; gone += step) {
                a += dir * step;
                path.add(a);
            }
            for (int p = 0; p < PAUSE && i < legs - 1; p++) path.add(a);
        }
        angle = new float[path.size()];
        for (int i = 0; i < angle.length; i++) angle[i] = path.get(i);

        track = bone();
        for (float r : new float[]{TRACK - 0.45f, TRACK + 0.45f}) {
            for (Part part : Shapes.ring("iron_block", r, 40, 0.14f, 0.1f, 0.07f)) track.add(part.ghost());
        }
        for (int i = 0; i < 32; i++) {
            double r = Math.PI * 2 * i / 32;
            track.add(Kit.box("spruce_planks", sin(r) * TRACK, 0.03f, cos(r) * TRACK, 0.34f, 0.06f, 1.5f).rotY(r));
        }
        // Built with its front toward +z, which is turned to face the middle of the yard
        cart = bone();
        cart.add(Kit.box("blue_concrete", 0, 0.55f, 0, 1.6f, 0.3f, 1.6f));
        for (int x = -1; x <= 1; x += 2) {
            for (int z = -1; z <= 1; z += 2) {
                cart.add(Kit.box("black_concrete", x * 0.6f, 0.32f, z * 0.55f, 0.22f, 0.45f, 0.45f));
            }
        }
        tower = bone();
        String[] stripes = {"white_concrete", "red_concrete", "white_concrete", "red_concrete"};
        for (int i = 0; i < stripes.length; i++) {
            float w = 1.25f - i * 0.14f;
            tower.add(Kit.box(stripes[i], 0, 0.95f + i * 0.5f, 0, w, 0.5f, w));
        }
        tower.add(Kit.box("black_concrete", 0, 2.75f, 0, 1.15f, 0.12f, 1.15f));
        for (int x = -1; x <= 1; x += 2) {
            for (int z = -1; z <= 1; z += 2) {
                tower.add(Kit.box("iron_block", x * 0.36f, 3.15f, z * 0.36f, 0.1f, 0.7f, 0.1f));
            }
        }
        tower.add(Kit.box("red_concrete", 0, 3.6f, 0, 1.05f, 0.22f, 1.05f));
        tower.add(Kit.box("red_concrete", 0, 3.82f, 0, 0.65f, 0.22f, 0.65f));
        tower.add(Kit.box("gold_block", 0, 4.05f, 0, 0.18f, 0.28f, 0.18f));
        lit = bone();
        lit.add(Kit.box("sea_lantern", 0, 3.15f, 0, 0.6f, 0.6f, 0.6f).glow(0xFFF0A0));
        lit.add(Kit.box("yellow_stained_glass", 0, 3.15f, 0.42f, 0.55f, 0.55f, 0.12f));
        dark = bone();
        dark.add(Kit.box("gray_concrete", 0, 3.15f, 0, 0.55f, 0.55f, 0.55f));
        yard(Fence.circle(0, 0, 4.5f));
    }

    @Override
    public int duration() {
        return angle.length + 24;
    }

    /** The bulb blinks out now and then, never in the first few seconds. */
    private boolean shining(int t) {
        int u = t - stage.warn() - 100;
        return t >= stage.warn() && t < angle.length && (u < 0 || u % 120 < 120 - Math.round(stage.option("dark-ticks")));
    }

    private float[] lamp(int t) {
        float a = angle[Math.min(t, angle.length - 1)];
        return new float[]{sin(a) * TRACK, cos(a) * TRACK, a};
    }

    @Override
    protected List<Hit> danger(int t) {
        if (!shining(t)) return List.of();
        float[] at = lamp(t);
        return List.of(new Hit.Stare(at[0], at[1], 0, 0, 20));
    }

    @Override
    protected void show(int t, Frame f) {
        countIn(t, f);
        float y = -sunk(t);
        float[] at = lamp(t);
        boolean on = shining(t) || t < stage.warn();
        f.bone(track).at(0, y, 0);
        float yaw = at[2] + (float) Math.PI;
        f.bone(cart).at(at[0], y, at[1]).rotY(yaw);
        f.bone(tower).at(at[0], y, at[1]).rotY(yaw);
        hide(f, lit, dark);
        reveal(f, on ? lit : dark).at(at[0], y, at[1]).rotY(yaw);
        if (shining(t) && t % 2 == 0) {
            for (int k = 1; k <= 7; k++) {
                float u = k / 12f;
                f.dust(0xFFE860, at[0] * (1 - u), 3.1f - k * 0.2f, at[1] * (1 - u), 1, 0.04f + k * 0.05f, 1.2f);
            }
        }
        if (t == stage.warn() - 30) f.notice("Keep your back to the lamp!", 0xFFD040);
        if (t > stage.warn() && t < angle.length) {
            if (t % 10 == 0) f.sound("block.note_block.bit", at[0], 3, at[1], 1.5f, on ? 1f : 0.6f);
            if (shining(t) != shining(t - 1)) f.sound("block.lever.click", at[0], 3, at[1], 3f, shining(t) ? 1.4f : 0.7f);
            // It stops to turn round
            if (angle[t] == angle[t - 1] && angle[t - 1] != angle[t - 2]) f.sound("block.bell.use", at[0], 3, at[1], 3f, 1.4f);
        }
        cheer(t, f);
    }
}
