package com.blockforge.chaoscraft.modes.bluemoon.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

/**
 * A great moon hangs over five strips of floor, sliced the same way. Whatever part of it is lit is the
 * part of the floor that freezes: stand where the moon is dark. A full moon leaves only the rim, and
 * a new moon burns the rim instead. No outlines are drawn: you read the moon.
 */
final class LunarPhases extends DodgeScript {
    private static final float R = 5;
    private static final int FULL = 31, NEW = 32;
    private static final int[] PHASES = {1, 16, 7, 28, 15, 30, 3, 24, FULL, NEW};
    private static final int STRIKE = 5;

    private final Bone[] lit = new Bone[5];
    private final Bone[] dark = new Bone[5];
    private final Bone[] frozen = new Bone[5];
    private Bone rimGlow, rimDim, rimFrozen, guides;
    private int[] phase;
    private int every, rounds;

    @Override
    protected void build() {
        rounds = Math.round(stage.option("phases"));
        // A bigger moon means longer walks, so it turns no faster than they take
        every = Math.max(Math.round(36 * Math.max(1, stage.size())),
                Math.round(stage.option("phase-ticks") / stage.speed()));
        phase = new int[rounds];
        phase[0] = stage.random.nextBoolean() ? 7 : 28;
        int full = 1 + stage.random.nextInt(rounds - 1), none = 1 + stage.random.nextInt(rounds - 1);
        if (none == full) none = 1 + none % (rounds - 1);
        for (int i = 1; i < rounds; i++) {
            if (i == full) phase[i] = FULL;
            else if (i == none) phase[i] = NEW;
            else {
                do phase[i] = PHASES[stage.random.nextInt(8)];
                while (phase[i] == phase[i - 1] || phase[i - 1] < 31 && Integer.bitCount(phase[i] & ~phase[i - 1]) == 0
                        || walk(phase[i - 1], phase[i]) > 6.5f);
            }
        }
        float s = stage.size();
        for (int i = 0; i < 5; i++) {
            float x = (i - 2) * 2 * s;
            float chord = (float) Math.sqrt(R * R - (i - 2) * (i - 2) * 4) * s;
            float my = (float) Math.sqrt(9 - (i - 2) * (i - 2) * 1.44f);
            float mx = (i - 2) * 1.2f;
            lit[i] = bone();
            lit[i].add(Lunar.box("sea_lantern", mx, 0, 0, 1.18f, my * 2, 0.8f));
            lit[i].add(Lunar.box("smooth_quartz", mx, 0, 0, 1.12f, my * 2 + 0.6f, 0.5f));
            dark[i] = bone();
            dark[i].add(Lunar.box("black_concrete", mx, 0, 0, 1.18f, my * 2, 0.8f));
            dark[i].add(Lunar.box("blue_terracotta", mx, 0, 0, 1.12f, my * 2 + 0.6f, 0.5f));
            frozen[i] = bone();
            frozen[i].add(Lunar.box("packed_ice", x, 0.06f, 0, 1.9f * s, 0.1f, chord * 2));
            for (int k = -2; k <= 2; k++) {
                Lunar.spike(frozen[i], "blue_ice", "sea_lantern", x + (k % 2) * 0.4f, k * chord * 0.4f, 2.2f, 0.6f);
            }
        }
        rimGlow = bone();
        Lunar.ghosts(rimGlow, Shapes.ring("ochre_froglight", 3.6f, 30, 0.35f, 0.35f, 0));
        rimDim = bone();
        Lunar.ghosts(rimDim, Shapes.ring("blackstone", 3.6f, 30, 0.2f, 0.2f, 0));
        // Both rings stand upright round the moon
        for (Bone ring : new Bone[]{rimGlow, rimDim}) {
            for (Part part : ring.parts) {
                part.center.set(part.center.x, part.center.z, 0);
                part.rot.premul(new org.joml.Quaternionf().rotateX((float) (Math.PI / 2)));
            }
        }
        rimFrozen = bone();
        for (int i = 0; i < 22; i++) {
            float a = Lunar.TAU * i / 22;
            Lunar.spike(rimFrozen, "blue_ice", "sea_lantern", sin(a) * 6 * s, cos(a) * 6 * s, 1.8f, 0.6f);
        }
        guides = bone();
        for (int i = 0; i < 6; i++) {
            float x = (i - 2.5f) * 2 * s;
            float chord = (float) Math.sqrt(Math.max(0, R * R * s * s - x * x));
            guides.add(Lunar.box("light_gray_concrete", x, 0.03f, 0, 0.08f, 0.05f, Math.max(1, chord * 2)));
        }
        Lunar.floorRing(guides, "light_gray_concrete", R * s, 36);
        rail(fence(0));
    }

    /** The furthest anyone could have to walk (at normal size) from the last safe floor to the next. */
    private static float walk(int before, int after) {
        float worst = 0;
        for (int k = 0; k < 16; k++) {
            float x, z;
            if (before == FULL || before == NEW) {
                float r = before == FULL ? 6 : 3.4f;
                x = sin(Lunar.TAU * k / 16) * r;
                z = cos(Lunar.TAU * k / 16) * r;
            } else {
                int slice = k % 5;
                if ((before & 1 << slice) != 0) continue;
                x = (slice - 2) * 2;
                z = k % 2 == 0 ? 2.5f : -2.5f;
            }
            float best = Float.MAX_VALUE;
            for (int i = 0; i < 5; i++) {
                if ((after & 1 << i) != 0) continue;
                float mid = (i - 2) * 2;
                best = Math.min(best, (float) Math.hypot(mid - x, z - Math.max(-2.5f, Math.min(2.5f, z))));
            }
            worst = Math.max(worst, best);
        }
        return worst;
    }

    @Override
    public Fence fence(int t) {
        return Fence.circle(0, 0, 6.8f * stage.size());
    }

    private int strike(int round) {
        return stage.warn() + 8 + round * every;
    }

    @Override
    public int duration() {
        return strike(rounds - 1) + STRIKE + 14;
    }

    /** The round that is being shown at a tick: it changes just after a strike. */
    private int round(int t) {
        for (int i = 0; i < rounds; i++) {
            if (t <= strike(i) + STRIKE) return i;
        }
        return rounds - 1;
    }

    @Override
    protected void frame(int t, Frame f) {
        int r = round(t);
        int bits = phase[r];
        float s = stage.size();
        boolean striking = t >= strike(r) && t <= strike(r) + STRIKE - 1;
        float rise = smooth(t / 16f);
        for (int i = 0; i < 5; i++) {
            boolean on = bits != NEW && (bits & 1 << i) != 0;
            int since = t - (r == 0 ? 0 : strike(r - 1) + STRIKE);
            // Each slice turns over like a shutter when the phase changes
            float turn = clamp01(since / 8f);
            Frame.State bright = f.bone(lit[i]).at(0, 7.5f * rise, 9).scale(1, Math.max(0.05f, turn), 1);
            Frame.State dim = f.bone(dark[i]).at(0, 7.5f * rise, 9).scale(1, Math.max(0.05f, turn), 1);
            if (on) dim.hide();
            else bright.hide();
            Frame.State ice = f.bone(frozen[i]);
            if (striking && on) ice.at(0, 0, 0);
            else ice.hide();
            if (striking && on && t <= strike(r) + 1) {
                float x = (i - 2) * 2 * s;
                float chord = (float) Math.sqrt(R * R - (i - 2) * (i - 2) * 4) * s;
                f.hit(new Hit.Rect(x, 0, 1f * s, chord, 0, 0, 3));
                for (int k = -2; k <= 2; k++) f.particle("SNOWFLAKE", x, 1, k * chord * 0.4f, 5, 0.6f);
            }
        }
        Frame.State glow = f.bone(rimGlow).at(0, 7.5f * rise, 9);
        Frame.State dim = f.bone(rimDim).at(0, 7.5f * rise, 9);
        if (bits == NEW) dim.hide();
        else glow.hide();
        Frame.State rim = f.bone(rimFrozen);
        if (striking && bits == NEW) {
            rim.at(0, 0, 0);
            if (t <= strike(r) + 1) {
                f.hit(new Hit.Sector(0, 0, 4.7f * s, 10, -Lunar.PI, Lunar.PI, 0, 3));
                for (int k = 0; k < 16; k++) {
                    float a = Lunar.TAU * k / 16;
                    f.particle("SNOWFLAKE", sin(a) * 5.8f * s, 1, cos(a) * 5.8f * s, 6, 0.5f);
                }
            }
        } else {
            rim.hide();
        }
        f.bone(guides).at(0, 0, 0);
        if (t == (r == 0 ? 2 : strike(r - 1) + STRIKE + 1)) f.sound("block.amethyst_block.resonate", 0, 3, 4, 3f, 0.8f);
        if (t >= strike(r) - 12 && t < strike(r) && (strike(r) - t) % 4 == 0) {
            f.sound("block.note_block.chime", 0, 3, 3, 3f, 0.6f + (12 - strike(r) + t) * 0.1f);
        }
        if (t == strike(r)) {
            f.sound("block.glass.break", 0, 1, 0, 3f, 0.5f);
            f.sound("entity.player.hurt_freeze", 0, 1, 0, 2f, 0.6f);
        }
    }

    @Override
    public int immunityTicks() {
        return 12;
    }

    @Override
    public Coach coach(int t, Actor me) {
        int bits = phase[round(t)];
        float s = stage.size();
        float x = me.pos.x, z = me.pos.z;
        float away = (float) Math.hypot(x, z);
        if (bits == FULL) {
            float out = 6f * s;
            float a = away < 0.2f ? 0 : Lunar.heading(x, z);
            return Coach.run(sin(a) * out, cos(a) * out, "Full moon: out to the rim");
        }
        if (bits == NEW) {
            if (away > 3.4f * s) {
                x *= 3.4f * s / away;
                z *= 3.4f * s / away;
            }
            return Coach.run(x, z, "New moon: stay inside");
        }
        float best = x, far = Float.MAX_VALUE;
        for (int i = 0; i < 5; i++) {
            if ((bits & 1 << i) != 0) continue;
            float mid = (i - 2) * 2 * s;
            if (Math.abs(mid - me.pos.x) < far) {
                far = Math.abs(mid - me.pos.x);
                best = mid;
            }
        }
        return Coach.run(best, Math.max(-2.5f, Math.min(2.5f, z)), "Stand where the moon is dark");
    }
}
