package com.blockforge.chaoscraft.modes.bluemoon.attacks.reflex;

import com.blockforge.chaoscraft.api.rig.*;

import static com.blockforge.chaoscraft.modes.bluemoon.attacks.display.MoonKit.*;

/**
 * Drops fall from a little moon into the pool. A white drop throws a ripple to hop. A black one turns
 * the whole pool to ink: move while it is black and it takes you. Some drops think better of it and rise.
 */
final class Stillwater extends Snap {
    private static final float DEEP = 2.5f, HIGH = 6;
    private static final int FALL = 16, BEFORE = 14, INK = 11, SEGMENTS = 30;

    private static final class Drop {
        int lands;
        boolean black, false_;
    }

    private Drop[] drops;
    private float pool, v;
    private Bone font, moon, white, black, ink, ripple;

    @Override
    protected void build() {
        pool = 4.5f + stage.size();
        v = clamp(0.3f * stage.speed(), 0.24f, 0.4f);
        int count = Math.round(stage.option("drops"));
        int gap = beat(stage.option("gap-ticks"), 30);
        float share = stage.option("black-share");
        drops = new Drop[count];
        int t = stage.warn() + FALL;
        int inked = 0;
        for (int i = 0; i < count; i++) {
            Drop drop = new Drop();
            drop.black = i == 1 || i > 1 && stage.random.nextFloat() < share;
            // At least two ripples in every three or so, or there is nothing to jump
            if (drop.black && i > 1 && drops[i - 1].black && drops[i - 2].black) drop.black = false;
            drop.false_ = i > 2 && !drop.black && stage.random.nextFloat() < 0.2f && i < count - 1;
            drop.lands = t;
            t += gap + stage.random.nextInt(6);
            drops[i] = drop;
            if (drop.false_) continue;
            if (drop.black) {
                inked++;
                blow(drop.lands, drop.lands + BEFORE, INK, new Hit.Motion(0, DEEP, pool + 1));
            } else {
                int born = drop.lands;
                sweep(born, born, Math.round(pool / v), null, at -> new Hit.Ring(0, DEEP, 0.8f + v * (at - born), 0.4f, 0, 0.55f));
            }
        }
        float s = stage.size();
        font = bone();
        ring(font, "polished_blackstone", pool + 0.4f, 34, 0.6f, 0.34f, 0.17f);
        ring(font, "sea_lantern", pool + 0.4f, 12, 0.3f, 0.12f, 0.4f);
        for (int k = 0; k < 4; k++) font.add(box("blue_stained_glass", 0, 0.02f + k * 0.003f, 0, pool * 1.4f, 0.02f, pool * 1.4f).rotY(PI * k / 8));
        moon = moon(bone(), "sea_lantern", "light_blue_stained_glass", 1.1f * s, 0, 0, 0);
        white = orb(bone(), "white_stained_glass", 0.45f * s, 0, 0, 0);
        white.add(box("sea_lantern", 0, 0, 0, 0.3f * s, 0.3f * s, 0.3f * s));
        black = orb(bone(), "black_concrete", 0.45f * s, 0, 0, 0);
        black.add(box("crying_obsidian", 0, 0.45f * s, 0, 0.22f, 0.3f, 0.22f).rotY(PI / 4));
        ink = bone();
        for (int k = 0; k < 4; k++) ink.add(box("black_stained_glass", 0, 0.07f + k * 0.003f, 0, pool * 1.4f, 0.03f, pool * 1.4f).rotY(PI * k / 8 + 0.1));
        ripple = bone();
        ring(ripple, "white_stained_glass", 1, SEGMENTS, 0.09f, 0.22f, 0.14f);
        rail(fence(0));
    }

    @Override
    public Fence fence(int t) {
        return Fence.circle(0, DEEP, pool);
    }

    @Override
    public int duration() {
        return drops[drops.length - 1].lands + BEFORE + INK + 24;
    }

    @Override
    protected void play(int t, Frame f) {
        float up = smooth(t / 16f);
        on(f, font).at(0, -0.6f * (1 - up), DEEP);
        on(f, moon).at(0, HIGH + 1 + 5 * (1 - up), DEEP).rotY(t * 0.02);
        boolean inked = false;
        float ringAt = -1;
        for (Drop drop : drops) {
            Bone which = drop.black ? black : white;
            if (t >= drop.lands - FALL && t < drop.lands) {
                float u = (t - (drop.lands - FALL)) / (float) FALL;
                float y = HIGH * (1 - u * u);
                // The ones that lose their nerve stop half way down and climb back
                if (drop.false_) y = HIGH * (1 - sin(PI * u) * 0.55f);
                on(f, which).at(0, y, DEEP).rotY(t * 0.2);
                f.dust(drop.black ? 0x10061F : SILVER, 0, y, DEEP, 6, 0.25f, 1.6f);
            }
            if (t == drop.lands - FALL) {
                f.sound(drop.black ? "block.note_block.bass" : "block.note_block.chime", 0, 4, DEEP, 3, drop.black ? 0.6f : 1.4f);
            }
            if (drop.false_) continue;
            if (t == drop.lands) {
                f.sound("entity.dolphin.splash", 0, 0.3f, DEEP, 2.5f, drop.black ? 0.5f : 1.3f);
                f.particle("SPLASH", 0, 0.3f, DEEP, 30, 0.8f);
                if (drop.black) f.notice("Still!", VIOLET);
            }
            if (drop.black && t >= drop.lands && t < drop.lands + BEFORE + INK) {
                float spread = clamp((t - drop.lands) / (float) BEFORE, 0.05f, 1);
                on(f, ink).at(0, 0, DEEP).scale(spread, 1, spread);
                inked = t >= drop.lands + BEFORE;
                if (t == drop.lands + BEFORE) f.sound("block.conduit.attack.target", 0, 1, DEEP, 3, 0.5f);
            } else if (!drop.black && t >= drop.lands && t < drop.lands + Math.round(pool / v)) {
                ringAt = 0.8f + v * (t - drop.lands);
            }
        }
        if (ringAt > 0) {
            on(f, ripple).at(0, 0, DEEP).scale(ringAt, 1, ringAt);
            if (t % 3 == 0) dustRing(f, SILVER, 0, 0.3f, DEEP, ringAt, 20);
        }
        if (inked && t % 3 == 0) {
            for (int k = 0; k < 10; k++) {
                float a = TAU * k / 10 + t * 0.05f;
                f.particle("SOUL", sin(a) * pool * 0.7f, 0.2f, DEEP + cos(a) * pool * 0.7f, 1, 0.3f);
            }
        }
    }
}
