package com.blockforge.chaoscraft.modes.bluemoon.attacks.scenery;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.bluemoon.attacks.display.MoonKit;

import java.util.ArrayList;
import java.util.List;

import static com.blockforge.chaoscraft.modes.bluemoon.attacks.display.MoonKit.*;

/**
 * The moon drags the sea over the land from every side. Hop the low surf, duck under the curling
 * breakers, and find the gap in the walls of water.
 */
final class SpringTide extends ZoneScript {
    private static final float FROM = 11.5f, HALF = 9f, GAP = 1.6f;
    private static final int LOW = 0, HIGH = 1, SPLIT = 2;

    private Bone[] bodies;
    private Bone shore, moon;
    private int[] kind, side, start;
    private float[] gaps;
    private int count, life;
    private float pace;

    @Override
    protected void build() {
        count = Math.round(stage.option("waves"));
        int gap = Math.max(26, Math.round(stage.option("gap-ticks") / stage.speed()));
        pace = 0.3f * clamp(stage.speed(), 0.8f, 1.25f);
        life = Math.round(FROM * 2 / pace);
        kind = new int[count];
        side = new int[count];
        start = new int[count];
        gaps = new float[count];
        bodies = new Bone[count];
        int from = stage.random.nextInt(4), t = stage.warn() + 8;
        for (int i = 0; i < count; i++) {
            if (i > 0 && i % 3 == 0) {
                from = (from + 1 + stage.random.nextInt(3)) % 4;
                // Room for the last set to roll out before another side starts
                t += gap;
            }
            side[i] = from;
            start[i] = t;
            t += gap;
            kind[i] = i == 0 ? LOW : stage.random.nextInt(3);
            gaps[i] = (stage.random.nextBoolean() ? 1 : -1) * (2.2f + stage.random.nextFloat() * 2.6f);
            // Two walls in a row never ask for more of a dash than there is time for
            if (i > 0 && side[i - 1] == from && Math.abs(gaps[i] - gaps[i - 1]) > 5) gaps[i] = -gaps[i];
            bodies[i] = wave(i);
        }
        shore = bone();
        for (int s = 0; s < 4; s++) {
            float a = TAU * s / 4;
            for (int k = -6; k <= 6; k++) {
                float x = cos(a) * k * 1.9f + sin(a) * 12.5f, z = -sin(a) * k * 1.9f + cos(a) * 12.5f;
                shore.add(box(k % 2 == 0 ? "prismarine" : "dark_prismarine", x, 0.25f + 0.15f * (k & 1), z, 1.9f, 0.5f,
                        1.2f).rotY(a));
            }
        }
        moon = bone();
        moon(moon, "calcite", "light_gray_concrete", 2.6f, 0, 0, 0);
        rail(fence(0));
    }

    private Bone wave(int i) {
        Bone bone = bone();
        if (kind[i] == LOW) {
            bone.add(box("blue_stained_glass", 0, 0.28f, 0, HALF * 2, 0.55f, 0.7f));
            bone.add(box("white_wool", 0, 0.52f, 0, HALF * 2, 0.1f, 0.35f));
        } else if (kind[i] == HIGH) {
            bone.add(box("cyan_stained_glass", 0, 2.25f, 0, HALF * 2, 1.4f, 0.7f));
            bone.add(box("white_wool", 0, 3f, 0, HALF * 2, 0.2f, 0.5f));
            for (int k = -4; k <= 4; k++) {
                bone.add(box("light_blue_stained_glass", k * 2f, 1.75f, 0, 0.4f, 0.4f, 0.5f).rotZ(PI / 4));
            }
        } else {
            float g = local(i);
            float left = g - GAP + HALF, right = HALF - g - GAP;
            bone.add(box("blue_stained_glass", -HALF + left / 2, 1.4f, 0, left, 2.8f, 0.7f));
            bone.add(box("white_wool", -HALF + left / 2, 2.9f, 0, left, 0.25f, 0.5f));
            bone.add(box("blue_stained_glass", HALF - right / 2, 1.4f, 0, right, 2.8f, 0.7f));
            bone.add(box("white_wool", HALF - right / 2, 2.9f, 0, right, 0.25f, 0.5f));
            bone.add(box("sea_lantern", g - GAP, 1.4f, 0, 0.25f, 2.8f, 0.8f));
            bone.add(box("sea_lantern", g + GAP, 1.4f, 0, 0.25f, 2.8f, 0.8f));
        }
        return bone;
    }

    /** The gap along the wave's own length. Turned sideways, a wave's left is the world's far end. */
    private float local(int i) {
        return side[i] < 2 ? gaps[i] : -gaps[i];
    }

    @Override
    public Fence fence(int t) {
        return Fence.box(0, 0, 7, 7);
    }

    @Override
    public int duration() {
        return start[count - 1] + life + 30;
    }

    private float along(int i, int t) {
        float p = FROM - (t - start[i]) * pace;
        return side[i] % 2 == 0 ? p : -p;
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            if (t < start[i] || t > start[i] + life) continue;
            float p = along(i, t);
            boolean across = side[i] < 2;
            if (kind[i] == SPLIT) {
                float g = gaps[i];
                float left = g - GAP + HALF, right = HALF - g - GAP;
                hits.add(strip(across, p, -HALF + left / 2, left / 2, 0, 3));
                hits.add(strip(across, p, HALF - right / 2, right / 2, 0, 3));
            } else if (kind[i] == LOW) {
                hits.add(strip(across, p, 0, HALF, 0, 0.55f));
            } else {
                hits.add(strip(across, p, 0, HALF, 1.55f, 3f));
            }
        }
        return hits;
    }

    private static Hit strip(boolean across, float p, float mid, float half, float yMin, float yMax) {
        return across ? new Hit.Rect(mid, p, half, 0.35f, 0, yMin, yMax)
                : new Hit.Rect(p, mid, 0.35f, half, 0, yMin, yMax);
    }

    @Override
    protected int warningColour() {
        return TIDE;
    }

    @Override
    public Coach coach(int t, Actor me) {
        // Line up with the gap of whichever wall of water gets here soonest; otherwise hold the middle
        float x = 0, z = 0, soonest = Float.MAX_VALUE;
        for (int i = 0; i < count; i++) {
            if (kind[i] != SPLIT) continue;
            float mine = side[i] < 2 ? me.pos.z : me.pos.x;
            float reaches = start[i] + (FROM - (side[i] % 2 == 0 ? mine : -mine)) / pace;
            if (reaches < t - 2 || reaches >= soonest) continue;
            soonest = reaches;
            x = side[i] < 2 ? gaps[i] : 0;
            z = side[i] < 2 ? 0 : gaps[i];
        }
        return MoonKit.plan(this::at, t, me, leash(t), x, z, "");
    }

    @Override
    protected void show(int t, Frame f) {
        float rise = smooth(t / 24f);
        f.bone(shore).at(0, -1 * (1 - rise), 0);
        f.bone(moon).at(0, 15, 9).rotY(t * 0.004).scale(rise);
        for (int i = 0; i < count; i++) {
            if (t < start[i] - 20 || t > start[i] + life) {
                f.bone(bodies[i]).hide();
                continue;
            }
            float swell = smooth((t - start[i] + 20) / 20f) * smooth((start[i] + life - t) / 10f);
            float p = along(i, Math.max(t, start[i]));
            boolean across = side[i] < 2;
            Frame.State state = f.bone(bodies[i]).at(across ? 0 : p, 0, across ? p : 0);
            if (!across) state.rotY(PI / 2);
            state.scale(1, Math.max(0.05f, swell), 1);
            if (t % 3 == 0) {
                for (int k = -4; k <= 4; k++) {
                    if (kind[i] == SPLIT && Math.abs(k * 2 - gaps[i]) < GAP + 0.4f) continue;
                    float y = kind[i] == LOW ? 0.7f : 3f;
                    f.particle("SPLASH", across ? k * 2 : p, y, across ? p : k * 2, 3, 0.5f);
                }
            }
            // Fish ride the crest
            float ride = kind[i] == SPLIT ? gaps[i] + (gaps[i] > 0 ? -3.5f : 3.5f) : 3 * sin(t * 0.07 + i);
            float high = kind[i] == LOW ? 0.8f : 3.4f;
            f.prop("fish" + i, "item:tropical_fish", across ? ride : p, high + 0.2f * sin(t * 0.3), across ? p : ride,
                    t * 0.2f, 1.6f);
            if (t == start[i] - 20) f.sound("block.water.ambient", across ? 0 : p, 1, across ? p : 0, 8f, 0.5f);
            if (t == start[i]) {
                f.sound(kind[i] == HIGH ? "item.trident.riptide_2" : "entity.player.splash.high_speed",
                        across ? 0 : p, 1, across ? p : 0, 6f, kind[i] == LOW ? 1.2f : 0.7f);
                f.notice(kind[i] == LOW ? "Jump the surf" : kind[i] == HIGH ? "Duck the breaker" : "Find the gap",
                        kind[i] == LOW ? GOLD : kind[i] == HIGH ? VIOLET : FROST);
            }
        }
        if (t % 5 == 0) Frostland.flurry(f, stage.random, 10, 4);
    }
}
