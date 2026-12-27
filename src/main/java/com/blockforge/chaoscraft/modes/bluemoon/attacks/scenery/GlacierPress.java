package com.blockforge.chaoscraft.modes.bluemoon.attacks.scenery;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

import static com.blockforge.chaoscraft.modes.bluemoon.attacks.display.MoonKit.*;

/**
 * Two glaciers grind together, first one way and then the other. Each pair has a notch cut through it:
 * stand in line with the notch and let the ice pass you by on both sides.
 */
final class GlacierPress extends ZoneScript {
    private static final float FAR = 9.5f, MEET = 0.7f, HALF = 9f, NOTCH = 1.35f, THICK = 0.6f;
    private static final int HOLD = 10, BACK = 22, COLUMNS = 14;

    private final Bone[][][] columns = new Bone[2][2][COLUMNS];
    private Bone ground;
    private int count, close, cycle;
    private float[] notches;
    private int first;

    @Override
    protected void build() {
        count = Math.round(stage.option("presses"));
        close = Math.max(40, Math.round(stage.option("close-ticks") / stage.speed()));
        cycle = 26 + close + HOLD + BACK;
        first = stage.random.nextInt(2);
        notches = new float[count];
        float sign = stage.random.nextBoolean() ? 1 : -1;
        for (int i = 0; i < count; i++) {
            notches[i] = sign * (2.2f + stage.random.nextFloat() * 2.6f);
            if (stage.random.nextBoolean()) sign = -sign;
        }
        for (int w = 0; w < 2; w++) {
            for (int side = 0; side < 2; side++) {
                for (int k = 0; k < COLUMNS; k++) {
                    Bone bone = bone();
                    float high = 2.6f + stage.random.nextFloat() * 2f;
                    bone.add(box(k % 3 == 0 ? "blue_ice" : "packed_ice", 0, high / 2, 0, 0.99f, high, THICK * 2));
                    bone.add(box("snow_block", 0, high + 0.1f, 0, 0.99f, 0.22f, THICK * 2.1f));
                    columns[w][side][k] = bone;
                }
            }
        }
        ground = bone();
        for (int i = 0; i < 4; i++) {
            float a = TAU * i / 4 + PI / 4;
            float x = sin(a) * 12, z = cos(a) * 12;
            spike(ground, "packed_ice", "blue_ice", x, 0, z, 6f, 2.4f);
            spike(ground, "blue_ice", "light_blue_stained_glass", x * 0.9f, 0, z * 1.1f, 3.5f, 1.4f);
        }
        rail(fence(0));
    }

    @Override
    public Fence fence(int t) {
        return Fence.box(0, 0, 7.5f, 7.5f);
    }

    private int startAt(int i) {
        return stage.warn() + 20 + i * cycle;
    }

    @Override
    public int duration() {
        return startAt(count) + 20;
    }

    /** How far each wall of press i is from the middle. */
    private float gap(int i, int t) {
        int since = t - startAt(i);
        if (since < close) return FAR - (FAR - MEET) * clamp(since / (float) close, 0, 1);
        if (since < close + HOLD) return MEET;
        return lerp(MEET, FAR, clamp((since - close - HOLD) / (float) BACK, 0, 1));
    }

    /** Whether press i closes along z (true) or along x. */
    private boolean alongZ(int i) {
        return (i + first) % 2 == 0;
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            if (t < startAt(i) || t >= startAt(i) + close + HOLD) continue;
            float p = gap(i, t), n = notches[i];
            float low = n - NOTCH + HALF, up = HALF - n - NOTCH;
            for (int side = -1; side <= 1; side += 2) {
                if (alongZ(i)) {
                    hits.add(new Hit.Rect(-HALF + low / 2, side * p, low / 2, THICK, 0, 0, 4));
                    hits.add(new Hit.Rect(HALF - up / 2, side * p, up / 2, THICK, 0, 0, 4));
                } else {
                    hits.add(new Hit.Rect(side * p, -HALF + low / 2, THICK, low / 2, 0, 0, 4));
                    hits.add(new Hit.Rect(side * p, HALF - up / 2, THICK, up / 2, 0, 0, 4));
                }
            }
        }
        return hits;
    }

    @Override
    protected int warningColour() {
        return FROST;
    }

    @Override
    protected void show(int t, Frame f) {
        float rise = smooth(t / 24f);
        f.bone(ground).at(0, -7 * (1 - rise), 0);
        int i = Math.max(0, Math.min(count - 1, (t - startAt(0) + 20) / cycle));
        boolean z = alongZ(i);
        float p = gap(i, t), n = notches[i];
        boolean shown = t >= startAt(i) - 24 && t < startAt(i) + close + HOLD + BACK;
        float up = smooth((t - startAt(i) + 24) / 20f);
        for (int w = 0; w < 2; w++) {
            float at = w == 0 ? -p : p;
            for (int side = 0; side < 2; side++) {
                for (int k = 0; k < COLUMNS; k++) {
                    float c = side == 0 ? n - NOTCH - 0.5f - k : n + NOTCH + 0.5f + k;
                    if (!shown || Math.abs(c) > HALF) {
                        f.bone(columns[w][side][k]).hide();
                        continue;
                    }
                    Frame.State state = f.bone(columns[w][side][k]).at(z ? c : at, -5 * (1 - up), z ? at : c);
                    if (!z) state.rotY(PI / 2);
                }
            }
        }
        if (shown) {
            // Things the glacier swallowed long ago stare out of its face
            String[] frozen = {"mob:sheep", "mob:panda", "mob:fox", "mob:iron_golem"};
            for (int k = 0; k < 4; k++) {
                float c = n + (k % 2 == 0 ? 3.2f : -3.2f);
                if (Math.abs(c) > HALF) continue;
                float at = (k < 2 ? -1 : 1) * (p - THICK - 0.05f);
                f.prop("frozen" + k, frozen[(k + i) % 4], z ? c : at, 0.3f, z ? at : c,
                        z ? (k < 2 ? 0 : PI) : (k < 2 ? PI / 2 : -PI / 2), 1f);
            }
            if (t % 4 == 0 && t < startAt(i) + close) {
                for (int k = -8; k <= 8; k += 2) {
                    if (Math.abs(k - n) < NOTCH + 0.5f) continue;
                    f.particle("SNOWFLAKE", z ? k : p - THICK, 0.3f, z ? p - THICK : k, 3, 0.3f);
                    f.particle("SNOWFLAKE", z ? k : -p + THICK, 0.3f, z ? -p + THICK : k, 3, 0.3f);
                }
            }
            if (t % 5 == 0 && t < startAt(i) + close) {
                // The line through the notch
                for (int k = -8; k <= 8; k++) f.dust(GOLD, z ? n : k, 0.15f, z ? k : n, 1, 0, 1f);
            }
            if (t >= startAt(i) && t < startAt(i) + close && t % 8 == 0) {
                f.sound("block.deepslate.break", z ? 0 : p, 1, z ? p : 0, 6f, 0.5f);
                f.sound("block.deepslate.break", z ? 0 : -p, 1, z ? -p : 0, 6f, 0.5f);
            }
            if (t == startAt(i) + close) {
                f.sound("entity.generic.explode", z ? -3 : 0, 1, z ? 0 : -3, 4f, 0.6f);
                f.particle("EXPLOSION", z ? -4 : 0, 1.5f, z ? 0 : -4, 6, 1.5f);
                f.particle("EXPLOSION", z ? 4 : 0, 1.5f, z ? 0 : 4, 6, 1.5f);
            }
        }
        if (t % 3 == 0) Frostland.flurry(f, stage.random, 9, 6);
        if (t == 2) f.notice("Stand in line with the notch", GOLD);
    }
}
