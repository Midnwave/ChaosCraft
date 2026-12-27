package com.blockforge.chaoscraft.modes.bluemoon.attacks.reflex;

import com.blockforge.chaoscraft.api.rig.*;

import static com.blockforge.chaoscraft.modes.bluemoon.attacks.display.MoonKit.*;

/**
 * A silver needle sews the floor, always a stitch ahead of where you are going: turn. Then it draws the
 * thread tight across your shins: hop it.
 */
final class FrostStitches extends Snap {
    private static final int THREAD = 17, TAUT = 26;

    private static final class Stitch {
        int at, lands;
        float x, z, ex, ez;
        boolean aimed, threaded;
    }

    private Stitch[] stitches;
    private int lock;
    private float lead, radius;
    private Bone needle, thread;
    private final Bone[] knots = new Bone[12], seams = new Bone[12];

    @Override
    protected void build() {
        int step = beat(stage.option("beat-ticks"), 30);
        lock = beat(14, 11);
        lead = stage.option("lead-ticks");
        radius = stage.size();
        stitches = new Stitch[Math.round(stage.option("stitches"))];
        int t = stage.warn();
        for (int i = 0; i < stitches.length; i++) {
            Stitch stitch = new Stitch();
            stitch.at = t;
            stitch.lands = t + lock;
            stitches[i] = stitch;
            t += Math.max(30, step - i / 2);
        }
        needle = bone();
        needle.add(box("iron_block", 0, 1.7f, 0, 0.22f, 3.0f, 0.22f));
        needle.add(box("quartz_block", 0, 0.18f, 0, 0.12f, 0.4f, 0.12f));
        needle.add(box("sea_lantern", 0, 3.45f, 0, 0.4f, 0.12f, 0.24f));
        for (int side = -1; side <= 1; side += 2) needle.add(box("iron_block", side * 0.17f, 3.75f, 0, 0.12f, 0.55f, 0.22f));
        needle.add(box("iron_block", 0, 4.05f, 0, 0.46f, 0.12f, 0.22f));
        thread = link(bone(), "light_blue_concrete", 0.11f);
        for (int i = 0; i < knots.length; i++) {
            knots[i] = bone();
            for (int k = 0; k < 2; k++) knots[i].add(box("light_blue_stained_glass", 0, 0.05f + k * 0.02f, 0, 0.2f, 0.1f, 1.3f * radius).rotY(PI / 4 + k * PI / 2));
            spike(knots[i], "packed_ice", "blue_ice", 0, 0, 0, 0.8f, 0.4f);
            seams[i] = link(bone(), "white_wool", 0.06f);
        }
        rail(fence(0));
    }

    @Override
    public Fence fence(int t) {
        return Fence.circle(0, 0, 5.5f);
    }

    @Override
    public int duration() {
        return stitches[stitches.length - 1].at + TAUT + 24;
    }

    @Override
    protected void play(int t, Frame f) {
        for (int i = 0; i < stitches.length; i++) {
            Stitch stitch = stitches[i];
            if (t == stitch.at && !stitch.aimed) {
                stitch.aimed = true;
                stitch.x = tx() + stage.target.velocity.x * lead;
                stitch.z = tz() + stage.target.velocity.z * lead;
                blow(t, stitch.lands, 3, new Hit.Circle(stitch.x, stitch.z, radius, 0, 2.5f));
                f.sound("block.amethyst_block.chime", stitch.x, 3, stitch.z, 3, 1.6f);
            }
            if (t == stitch.at + THREAD && !stitch.threaded) {
                stitch.threaded = true;
                float gap = far(stitch.x, stitch.z, tx(), tz());
                float dx = gap < 0.05f ? 1 : (tx() - stitch.x) / gap, dz = gap < 0.05f ? 0 : (tz() - stitch.z) / gap;
                stitch.ex = tx() + dx * 4;
                stitch.ez = tz() + dz * 4;
                blow(t, stitch.at + TAUT, 3, new Hit.Lane(stitch.x, stitch.z, stitch.ex, stitch.ez, 0.35f, 0, 0.55f));
                f.sound("item.trident.throw", stitch.x, 1, stitch.z, 1.6f, 1.8f);
            }
            if (!stitch.aimed) continue;
            // Every stitch stays sewn
            if (t >= stitch.lands) {
                int k = i % knots.length;
                on(f, knots[k]).at(stitch.x, 0, stitch.z).rotY(i);
                if (i > 0) stretch(f.bone(seams[k]), stitches[i - 1].x, 0.08f, stitches[i - 1].z, stitch.x, 0.08f, stitch.z);
            }
            if (t == stitch.lands) burst(f, stitch.x, 0.3f, stitch.z, 1.2f);
            if (t == stitch.at + TAUT) f.sound("block.note_block.bell", stitch.x, 0.5f, stitch.z, 2.5f, 1.9f);
        }
        int i = 0;
        while (i + 1 < stitches.length && t >= stitches[i + 1].at) i++;
        Stitch now = stitches[i];
        float up = smooth(t / 14f);
        if (!now.aimed) {
            on(f, needle).at(tx(), 4 + 6 * (1 - up), tz() + 2);
            return;
        }
        float x = now.x, z = now.z, y, tilt = 0;
        if (t < now.lands) {
            float u = (t - now.at) / (float) (now.lands - now.at);
            y = u < 0.6f ? 2.6f : 2.6f * (1 - (u - 0.6f) / 0.4f);
        } else if (now.threaded) {
            // The needle darts out to the far end with the thread behind it
            float u = smooth((t - now.at - THREAD) / 6f);
            x = lerp(now.x, now.ex, u);
            z = lerp(now.z, now.ez, u);
            y = 0.1f;
            tilt = 0.9f * u;
            float level = t < now.at + TAUT - 3 ? 0.06f : 0.34f;
            if (t < now.at + TAUT + 6) {
                stretch(f.bone(thread), now.x, level, now.z, x, level, z);
                if (t % 2 == 0) dustLine(f, t < now.at + TAUT - 3 ? SILVER : GOLD, now.x, level, now.z, x, level, z, 14);
            }
        } else {
            y = Math.min(1.4f, (t - now.lands) * 0.35f);
        }
        on(f, needle).at(x, y, z).rotY(heading(now.ex - now.x, now.ez - now.z)).rotX(tilt);
        if (t < now.lands && t % 3 == 0) dustRing(f, FROST, now.x, 0.15f, now.z, radius, 12);
    }
}
