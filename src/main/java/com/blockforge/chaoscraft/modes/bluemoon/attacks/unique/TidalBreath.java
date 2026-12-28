package com.blockforge.chaoscraft.modes.bluemoon.attacks.unique;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.bluemoon.attacks.display.MoonKit;

import java.util.ArrayList;
import java.util.List;

import static com.blockforge.chaoscraft.modes.bluemoon.attacks.display.MoonKit.*;

/**
 * The moon breathes and the tide answers: a ring of dry floor swells out and draws in again, with water
 * over everything else and spokes of surf wheeling round. A pearl waits at the far edge of each breath.
 */
final class TidalBreath extends MoonDodge {
    private static final float YARD = 11;
    private static final float LOW = 1.2f;
    private static final float SWELL = 4.4f;

    private final Bone[] inner = new Bone[28];
    private final Bone[] outer = new Bone[40];
    private Bone[] spokes;
    private Bone moon, pearl;
    private int breaths, period, taken = -1;
    private float band, turn, pace;

    @Override
    protected void build() {
        breaths = Math.round(stage.option("breaths"));
        period = ticks(stage.option("breath-ticks"), 62);
        band = 3.2f * clamp(stage.size(), 0.9f, 1.3f);
        turn = stage.random.nextFloat() * TAU;
        pace = (stage.random.nextBoolean() ? 1 : -1) * 0.05f;
        for (int i = 0; i < inner.length; i++) {
            inner[i] = bone();
            inner[i].add(box("blue_stained_glass", 0, 0.2f, 0, 0.75f, 0.4f, 0.45f));
        }
        for (int i = 0; i < outer.length; i++) {
            outer[i] = bone();
            outer[i].add(box("blue_stained_glass", 0, 0.3f, 0, 1.3f, 0.6f, 0.45f));
            outer[i].add(box("white_stained_glass", 0, 0.66f, 0, 1.3f, 0.12f, 0.3f));
        }
        spokes = new Bone[Math.round(stage.option("spokes"))];
        for (int i = 0; i < spokes.length; i++) {
            spokes[i] = bone();
            spokes[i].add(box("light_blue_stained_glass", 0, 0.2f, 6.3f, 0.45f, 0.4f, 9.6f));
            spokes[i].add(box("sea_lantern", 0, 0.1f, 6.3f, 0.14f, 0.14f, 9.6f));
        }
        moon = bone();
        UniqueKit.greatMoon(moon, "white_concrete", "light_gray_concrete", 2f * stage.size(), 2);
        pearl = bone();
        orb(pearl, "pearlescent_froglight", 0.35f, 0, 0, 0);
        rail(Fence.circle(0, 0, YARD));
    }

    @Override
    public Fence fence(int t) {
        return t < duration() - 20 ? Fence.circle(0, 0, YARD) : null;
    }

    @Override
    public int duration() {
        return stage.warn() + breaths * period + 40;
    }

    private float breath(int t) {
        float u = Math.max(0, t - stage.warn()) / (float) period;
        return LOW + SWELL * (0.5f - 0.5f * cos(TAU * u));
    }

    private boolean flooding(int t) {
        return t < stage.warn() + breaths * period;
    }

    private float spoke(int t, int i) {
        return turn + pace * Math.max(0, t - stage.warn()) + TAU * i / spokes.length;
    }

    @Override
    protected List<Hit> hazards(int t) {
        List<Hit> hits = new ArrayList<>();
        if (!flooding(t)) return hits;
        float dry = breath(t);
        hits.add(new Hit.Circle(0, 0, dry, 0, 3));
        hits.add(Hit.outside(0, 0, dry + band, 0, 3));
        // The surf only starts to wheel once the first breath is under way
        if (t >= stage.warn() + 24) {
            for (int i = 0; i < spokes.length; i++) {
                float a = spoke(t, i);
                hits.add(new Hit.Lane(sin(a) * 1.5f, cos(a) * 1.5f, sin(a) * 11, cos(a) * 11, 0.45f, 0, 0.4f));
            }
        }
        return hits;
    }

    /** The breath's pearl lies just inside the far edge at its fullest. */
    private float[] place(int which) {
        float a = turn + which * 2.4f, r = LOW + SWELL + band - 0.9f;
        return new float[]{sin(a) * r, cos(a) * r};
    }

    @Override
    protected void work(int t, Frame f) {
        if (t < stage.warn() || !flooding(t)) return;
        int which = (t - stage.warn()) / period;
        if (taken == which) return;
        float u = (t - stage.warn()) / (float) period - which;
        float[] at = place(which);
        for (Actor actor : stage.actors) {
            if (u > 0.25f && u < 0.75f && actor.distanceXZ(at[0], at[1]) <= 1.1f && actor.air < 1.3f) {
                taken = which;
                stage.release(actor);
                chime(f, at[0], 1, at[1], 3f, 1.5f);
                f.particle("END_ROD", at[0], 1, at[1], 16, 0.4f);
                break;
            }
        }
    }

    @Override
    protected void pose(int t, Frame f) {
        float rise = smooth(t / Math.max(1f, stage.warn()));
        float dry = breath(t);
        float drain = flooding(t) ? 0 : smooth((t - stage.warn() - breaths * period) / 30f);
        for (int i = 0; i < inner.length; i++) {
            float a = TAU * i / inner.length;
            float r = dry - 0.25f;
            f.bone(inner[i]).at(sin(a) * r, -1 + rise - drain + 0.06f * sin(t * 0.2f + i), cos(a) * r).rotY(a)
                    .scale(Math.max(0.2f, r * TAU / inner.length / 0.7f), 1, 1);
        }
        for (int i = 0; i < outer.length; i++) {
            float a = TAU * i / outer.length;
            float r = dry + band + 0.25f;
            if (r > YARD + 0.3f) {
                f.bone(outer[i]).hide();
                continue;
            }
            f.bone(outer[i]).at(sin(a) * r, -1.2f + 1.2f * rise - drain + 0.1f * sin(t * 0.25f + i), cos(a) * r)
                    .rotY(a);
        }
        for (int i = 0; i < spokes.length; i++) {
            if (flooding(t) && t >= stage.warn() + 4) {
                float a = spoke(t, i);
                f.bone(spokes[i]).at(0, -0.6f * (1 - smooth((t - stage.warn()) / 24f)), 0).rotY(a);
                if (t % 4 == 0) f.particle("SPLASH", sin(a) * 6, 0.6f, cos(a) * 6, 6, 0.6f);
            } else {
                f.bone(spokes[i]).hide();
            }
        }
        float full = (dry - LOW) / SWELL;
        f.bone(moon).at(0, 9 + 2.5f * full, 13).scale(0.85f + 0.3f * full);
        int which = Math.max(0, (t - stage.warn()) / period);
        if (flooding(t) && taken != which && t >= stage.warn()) {
            float[] at = place(which);
            f.bone(pearl).at(at[0], 1 + 0.15f * sin(t * 0.2f), at[1]).rotY(t * 0.1);
            if (t % 8 == 0) dustRing(f, GOLD, at[0], 0.15f, at[1], 0.8f, 8);
        } else {
            f.bone(pearl).hide();
        }
        if (t >= stage.warn() && flooding(t) && (t - stage.warn()) % period == 0) {
            f.sound("block.conduit.ambient", 0, 2, 0, 6f, 0.5f);
        }
        if (t >= stage.warn() && flooding(t) && (t - stage.warn()) % period == period / 2) {
            f.sound("entity.generic.splash", 0, 1, 0, 5f, 0.5f);
        }
        if (t % 4 == 0) UniqueKit.motes(f, stage.random, 10, 3);
    }

    @Override
    public Coach coach(int t, Actor me) {
        // Keep your own bearing, in the middle of where the dry ring is about to be
        float out = (float) Math.hypot(me.pos.x, me.pos.z);
        float a = out < 0.2f ? turn + PI : heading(me.pos.x, me.pos.z);
        float mid = breath(t + 10) + band / 2;
        return MoonKit.plan(this::at, t, me, leash(t), sin(a) * mid, cos(a) * mid, "Stay on the dry ring");
    }
}
