package com.blockforge.chaoscraft.modes.bluemoon.attacks.scenery;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.bluemoon.attacks.display.MoonKit;

import java.util.ArrayList;
import java.util.List;

import static com.blockforge.chaoscraft.modes.bluemoon.attacks.display.MoonKit.*;

/**
 * The mountain sheds its snow. Boulders crash into the yard first: get behind one, on the downhill
 * side, and the avalanche breaks around it.
 */
final class Avalanche extends ZoneScript {
    private static final float FROM = 13f, SPAN = 12f, SHADOW = 1.35f, THICK = 0.7f;
    private static final int LUMPS = 20;
    private static final float[] LANES = {-6.2f, -3.3f, 3.3f, 6.2f};

    private final Bone[] lumps = new Bone[LUMPS];
    private Bone[] stones;
    private Bone mountain;
    private float[][][] spots;
    private int waves, rocks, rest, travel, cycle;
    private float pace;

    @Override
    protected void build() {
        waves = Math.round(stage.option("waves"));
        rocks = Math.round(stage.option("boulders"));
        pace = 0.34f * clamp(stage.speed(), 0.8f, 1.25f);
        rest = Math.max(44, Math.round(52 / stage.speed()));
        travel = Math.round(FROM * 2 / pace);
        cycle = 34 + rest + travel + 14;
        spots = new float[waves][rocks][];
        for (int i = 0; i < waves; i++) {
            float[] lanes = LANES.clone();
            for (int k = lanes.length - 1; k > 0; k--) {
                int j = stage.random.nextInt(k + 1);
                float keep = lanes[k];
                lanes[k] = lanes[j];
                lanes[j] = keep;
            }
            for (int k = 0; k < rocks; k++) spots[i][k] = new float[]{lanes[k], -2.5f + stage.random.nextFloat() * 6};
        }
        float s = clamp(stage.size(), 0.9f, 1.2f);
        stones = new Bone[rocks];
        for (int k = 0; k < rocks; k++) {
            stones[k] = bone();
            stones[k].add(box("cobbled_deepslate", 0, 1.1f, 0, 2.2f * s, 2.2f, 1.6f).rotZ(0.08));
            stones[k].add(box("blackstone", 0.1f, 1.3f, 0.05f, 1.6f * s, 2.3f, 1.7f).rotY(0.5));
            stones[k].add(box("snow_block", 0, 2.4f, 0, 1.7f * s, 0.4f, 1.4f).rotY(0.2));
        }
        for (int i = 0; i < LUMPS; i++) {
            lumps[i] = bone();
            float high = 1.6f + stage.random.nextFloat() * 1.6f;
            lumps[i].add(box("snow_block", 0, high / 2, 0, 1.25f, high, 1.3f));
            lumps[i].add(box(i % 3 == 0 ? "calcite" : "powder_snow", 0.15f, high * 0.55f, -0.55f, 0.9f, 0.9f, 0.9f)
                    .rotY(i).rotX(0.5));
        }
        mountain = bone();
        for (int i = -4; i <= 4; i++) {
            float high = 9 - Math.abs(i) * 1.4f + stage.random.nextFloat() * 1.5f;
            mountain.add(box("stone", i * 3.2f, high / 2, 17 + Math.abs(i % 2), 3.4f, high, 3f));
            mountain.add(box("snow_block", i * 3.2f, high + 0.5f, 17 + Math.abs(i % 2), 3f, 1.1f, 2.7f).rotY(i * 0.1));
        }
        Frostland.trees(mountain, stage.random, 13.5f, 12);
        rail(fence(0));
    }

    @Override
    public Fence fence(int t) {
        return Fence.circle(0, 0, 11);
    }

    private int dropAt(int i) {
        return stage.warn() + 34 + i * cycle;
    }

    private int surgeAt(int i) {
        return dropAt(i) + rest;
    }

    @Override
    public int duration() {
        return surgeAt(waves - 1) + travel + 30;
    }

    /** The stretches of the front that the boulders it has passed do not shelter, as {from, to} pairs. */
    private List<float[]> open(int i, float front) {
        float[] sheltered = new float[rocks];
        int n = 0;
        for (float[] rock : spots[i]) {
            if (rock[1] >= front) sheltered[n++] = rock[0];
        }
        java.util.Arrays.sort(sheltered, 0, n);
        List<float[]> stretches = new ArrayList<>();
        float from = -SPAN;
        for (int k = 0; k < n; k++) {
            stretches.add(new float[]{from, sheltered[k] - SHADOW});
            from = sheltered[k] + SHADOW;
        }
        stretches.add(new float[]{from, SPAN});
        return stretches;
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        for (int i = 0; i < waves; i++) {
            if (t >= dropAt(i) && t < dropAt(i) + 3) {
                for (float[] rock : spots[i]) hits.add(new Hit.Circle(rock[0], rock[1], 1.3f, 0, 3));
            }
            int since = t - surgeAt(i);
            if (since < 0 || since > travel) continue;
            float front = FROM - since * pace;
            for (float[] stretch : open(i, front)) {
                hits.add(new Hit.Rect((stretch[0] + stretch[1]) / 2, front, (stretch[1] - stretch[0]) / 2, THICK, 0,
                        0, 3.5f));
            }
        }
        return hits;
    }

    @Override
    protected int warningColour() {
        return SILVER;
    }

    private int wave(int t) {
        return Math.max(0, Math.min(waves - 1, (t - dropAt(0) + 34) / cycle));
    }

    @Override
    protected void show(int t, Frame f) {
        float rise = smooth(t / 26f);
        f.bone(mountain).at(0, -10 * (1 - rise), 0);
        int i = wave(t);
        float fall = dropAt(i) - t;
        for (int k = 0; k < rocks; k++) {
            float[] rock = spots[i][k];
            boolean gone = t > surgeAt(i) + travel + 6;
            if (fall > 30 || gone) {
                f.bone(stones[k]).hide();
                continue;
            }
            f.bone(stones[k]).at(rock[0], Math.max(0, fall * 0.45f), rock[1])
                    .rotY(k + Math.max(0, fall) * 0.2);
            if (fall > 0 && t % 5 == 0) dustRing(f, BLOOD, rock[0], 0.15f, rock[1], 1.3f, 14);
            if (fall == 0) {
                burst(f, rock[0], 0.3f, rock[1], 3f);
                f.particle("LARGE_SMOKE", rock[0], 0.4f, rock[1], 14, 1.2f);
            }
            // The safe side, marked while the snow gathers
            if (fall <= 0 && t < surgeAt(i) + travel / 2 && t % 6 == 0) {
                for (int d = 1; d <= 3; d++) f.dust(GOLD, rock[0], 0.15f, rock[1] - 0.9f - d * 0.7f, 3, 0.25f, 1.2f);
            }
        }
        int since = t - surgeAt(i);
        float front = FROM - Math.max(0, since) * pace;
        boolean rolling = since >= -20 && since <= travel;
        List<float[]> stretches = rolling ? open(i, front) : List.of();
        for (int k = 0; k < LUMPS; k++) {
            float x = -SPAN + (k + 0.5f) * SPAN * 2 / LUMPS;
            boolean covered = false;
            for (float[] stretch : stretches) covered |= x > stretch[0] - 0.2f && x < stretch[1] + 0.2f;
            if (!covered) {
                f.bone(lumps[k]).hide();
                continue;
            }
            float swell = since < 0 ? smooth((since + 20) / 20f) : 1;
            f.bone(lumps[k]).at(x, -0.3f + 0.25f * sin(t * 0.7 + k), front + 0.25f * sin(t * 0.5 + k * 2))
                    .scale(1, Math.max(0.05f, swell), 1);
            if (t % 3 == 0 && k % 2 == 0) {
                f.particle("SNOWFLAKE", x, 2.2f, front + 0.6f, 12, 0.8f);
                f.particle("CLOUD", x, 0.8f, front + 1f, 2, 0.5f);
            }
        }
        if (rolling && since >= 0) {
            for (int k = 0; k < 8; k++) {
                float x = -8.4f + k * 2.4f;
                boolean covered = false;
                for (float[] stretch : stretches) covered |= x > stretch[0] && x < stretch[1];
                if (!covered) continue;
                float hop = Math.abs(sin(t * 0.35 + k));
                f.prop("chunk" + k, "item:snowball", x, 0.5f + hop * 2.2f, front - 0.9f, t * 0.4f + k, 2f);
            }
            for (int k = 0; k < 2; k++) {
                float x = k == 0 ? -8.8f : 8.8f;
                f.prop("panda" + k, "mob:panda", x, 1.4f + Math.abs(sin(t * 0.25 + k)), front - 0.4f, t * 0.35f, 1.1f);
            }
        }
        for (int w = 0; w < waves; w++) {
            if (t == surgeAt(w) - 20) {
                f.notice("AVALANCHE! Get behind a boulder", BLOOD);
                f.sound("entity.ender_dragon.growl", 0, 8, FROM, 8f, 0.5f);
            }
            if (t >= surgeAt(w) && t < surgeAt(w) + travel && (t - surgeAt(w)) % 12 == 0) {
                f.sound("block.snow.break", 0, 1, FROM - (t - surgeAt(w)) * pace, 10f, 0.5f);
            }
        }
        if (t % 4 == 0) Frostland.flurry(f, stage.random, 11, 8);
    }

    @Override
    public Coach coach(int t, Actor me) {
        int i = wave(t);
        // Once a front has gone past, think about the next boulders as soon as they are known
        if (t > surgeAt(i) + travel / 2 + 20 && i < waves - 1) i++;
        float[] best = null;
        for (float[] rock : spots[i]) {
            if (best == null || me.distanceXZ(rock[0], rock[1] - 2.1f) < me.distanceXZ(best[0], best[1])) {
                best = new float[]{rock[0], rock[1] - 2.1f};
            }
        }
        return MoonKit.plan(this::at, t, me, fence(t), best[0], best[1], "Get behind a boulder");
    }
}
