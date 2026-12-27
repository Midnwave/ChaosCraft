package com.blockforge.chaoscraft.modes.tutorial.attacks.reflex;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.List;

/**
 * Two practice buddies turn a giant skipping rope round you. Jump each time it comes under your feet.
 * It gets quicker, and every so often they hold it up high for a moment.
 */
class SkippingRope extends Drill {
    private static final float HANDS = 1.42f, SAG = 1.38f, HALF = 3.7f;
    private static final int HOLD = 14;

    private final Bone[] buddies = new Bone[2];
    private Bone rope, mat;
    private int[] passes;
    private boolean[] held;

    @Override
    protected void build() {
        int swings = Math.round(stage.option("swings"));
        float gap = stage.option("gap-ticks");
        float speedUp = stage.option("speed-up");
        passes = new int[swings];
        held = new boolean[swings];
        int at = stage.warn() + 8;
        for (int i = 0; i < swings; i++) {
            passes[i] = at;
            at += beat(gap * (1 - speedUp * (swings > 1 ? i / (float) (swings - 1) : 0)), 16);
            held[i] = i % 4 == 2;
            if (held[i]) at += HOLD;
        }
        for (int k = 0; k < 2; k++) {
            buddies[k] = Kit.buddy(bone(), 1f, k == 0 ? "red_wool" : "lime_wool", "yellow_wool");
        }
        rope = bone();
        int pieces = 22;
        float thick = 0.13f * stage.size();
        for (int i = 0; i < pieces; i++) {
            float a = -HALF + 2 * HALF * i / pieces;
            float b = -HALF + 2 * HALF * (i + 1) / pieces;
            rope.add(Kit.beam(i % 2 == 0 ? "white_wool" : "red_wool", a, sag(a), 0, b, sag(b), 0, thick));
        }
        mat = bone();
        mat.add(Kit.box("yellow_concrete", 0, 0.015f, 0, 5.4f, 0.03f, 1.6f));
        for (int i = -2; i <= 2; i++) mat.add(Kit.box("orange_concrete", i * 1.1f, 0.035f, 0, 0.3f, 0.02f, 1.6f));
        yard(Fence.box(0, 0, 2.4f, 0.6f));
    }

    private static float sag(float x) {
        return -SAG * (1 - (x / HALF) * (x / HALF));
    }

    /** Where the rope is in its turn: a whole number of turns is under your feet, half a turn overhead. */
    private float turned(int t) {
        float pi = (float) Math.PI;
        if (t < passes[0]) return pi + pi * clamp01((t - passes[0] + 18) / 18f);
        int i = 0;
        while (i < passes.length - 1 && t >= passes[i + 1]) i++;
        if (i == passes.length - 1) return pi * clamp01((t - passes[i]) / 12f);
        int span = passes[i + 1] - passes[i];
        int into = t - passes[i];
        if (!held[i]) return Kit.TURN * into / span;
        float half = (span - HOLD) / 2f;
        if (into < half) return pi * into / half;
        if (into < half + HOLD) return pi;
        return pi + pi * (into - half - HOLD) / half;
    }

    @Override
    public int duration() {
        return passes[passes.length - 1] + 26;
    }

    @Override
    protected List<Hit> danger(int t) {
        for (int pass : passes) {
            if (Math.abs(t - pass) <= 1) {
                return List.of(new Hit.Lane(-HALF, 0, HALF, 0, 2.4f, 0, Math.min(0.85f, 0.45f * stage.size())));
            }
        }
        return List.of();
    }

    @Override
    protected void show(int t, Frame f) {
        countIn(t, f);
        float y = -sunk(t);
        for (int k = 0; k < 2; k++) {
            float side = k == 0 ? -1 : 1;
            f.bone(buddies[k]).at(side * (HALF + 0.35f), y, 0).rotY(-side * Math.PI / 2)
                    .rotX(sin(turned(t)) * 0.07f);
        }
        f.bone(rope).at(0, y + HANDS, 0).rotX(turned(t));
        f.bone(mat).at(0, y, 0);
        if (t == stage.warn() - 30) f.notice("Jump the rope!", 0xFFD040);
        for (int pass : passes) {
            if (t == pass - 6) f.sound("entity.player.attack.sweep", 0, 1, 0, 1.6f, 0.6f);
            if (t == pass) {
                f.sound("block.note_block.basedrum", 0, 0, 0, 2f, 1f);
                for (int i = -2; i <= 2; i++) f.particle("DUST_PLUME", i, 0.1f, 0, 2, 0.2f);
            }
        }
        cheer(t, f);
    }

    @Override
    public int immunityTicks() {
        return 10;
    }
}
