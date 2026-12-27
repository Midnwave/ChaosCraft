package com.blockforge.chaoscraft.modes.doom.attacks.unique;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.doom.attacks.display.DoomShow;

import java.util.*;

import static com.blockforge.chaoscraft.modes.doom.attacks.display.DoomParts.*;

/**
 * A wheel of branding irons spins over the whole yard, slows, and stamps every spoke that carries an
 * iron. Then it clicks round one notch and stamps again. Stand under an empty spoke, then step along.
 */
class BrandingWheel extends DoomShow {
    private static final float REACH = 10.5f;
    private static final float HIGH = 7;
    private static final int AGAIN = 26;
    private static final float SLICE = TAU / 8;

    private Bone[] spokes, irons;
    private Bone hub;
    private int rounds;
    private boolean[][] loaded;
    private float[] rest;
    private int[] step;
    private final Set<UUID> burnt = new HashSet<>();

    @Override
    protected void build() {
        rounds = Math.round(stage.option("rounds"));
        boolean heavy = stage.stacks(Brands.hottest(stage)) >= 2;
        loaded = new boolean[rounds][8];
        rest = new float[rounds];
        step = new int[rounds];
        // Never more than three irons side by side, so there is always a way through
        int[][] five = {{0, 1, 2, 4, 6}, {0, 1, 3, 4, 6}, {0, 1, 2, 4, 5}};
        int[][] six = {{0, 1, 2, 4, 5, 6}};
        float turn = 0;
        for (int k = 0; k < rounds; k++) {
            int[][] from = heavy ? six : five;
            int[] pick = from[stage.random.nextInt(from.length)];
            for (int i : pick) loaded[k][i] = true;
            turn += TAU * 1.5f + stage.random.nextFloat() * TAU;
            rest[k] = turn;
            step[k] = stage.random.nextBoolean() ? 1 : -1;
        }
        spokes = new Bone[8];
        irons = new Bone[8];
        for (int i = 0; i < 8; i++) {
            spokes[i] = bone();
            spokes[i].add(block("dark_oak_log[axis=z]", 0, 0, REACH / 2, 0.45f, 0.45f, REACH));
            spokes[i].add(block("iron_block", 0, 0, REACH, 1.0f, 0.6f, 0.5f));
            irons[i] = bone();
            for (float[] plate : new float[][]{{3.2f, 1.7f}, {5.8f, 3.4f}, {8.6f, 5.2f}}) {
                irons[i].add(block("orange_terracotta", 0, 0, plate[0], plate[1], 0.35f, 2.2f));
                irons[i].add(block("iron_block", 0, 0.3f, plate[0], 0.3f, 0.3f, 2.2f));
                irons[i].add(block("shroomlight", 0, -0.2f, plate[0], plate[1] * 0.7f, 0.1f, 0.25f).glow(0xFF4400));
            }
        }
        hub = bone();
        add(hub, Shapes.disc("polished_blackstone", 1.6f, 0.8f, 0, 3));
        add(hub, Shapes.disc("orange_terracotta", 1.5f, 0.2f, -0.5f, 3));
        hub.add(block("iron_block", 0, 3, 0, 0.8f, 5.4f, 0.8f));
        rail(fence(0));
    }

    @Override
    public Fence fence(int t) {
        return Fence.circle(0, 0, 9.6f);
    }

    @Override
    protected int lead() {
        return 22;
    }

    private int every() {
        return Math.max(AGAIN + 36, ticks(stage.option("round-ticks")));
    }

    private int stamp(int k) {
        return stage.warn() + 22 + k * every();
    }

    @Override
    public int duration() {
        return stamp(rounds - 1) + AGAIN + 30;
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        for (int k = 0; k < rounds; k++) {
            for (int second = 0; second < 2; second++) {
                int when = stamp(k) + second * AGAIN;
                if (t < when || t >= when + 3) continue;
                float turn = rest[k] + second * step[k] * SLICE;
                for (int i = 0; i < 8; i++) {
                    if (!loaded[k][i]) continue;
                    float a = wrap(turn + i * SLICE);
                    hits.add(new Hit.Sector(0, 0, 0, REACH, a - SLICE / 2 + 0.04f, a + SLICE / 2 - 0.04f, 0, 3));
                }
                hits.add(new Hit.Circle(0, 0, 1.8f, 0, 3));
            }
        }
        return hits;
    }

    @Override
    protected void draw(int t, Frame f) {
        int k = 0;
        while (k < rounds - 1 && t > stamp(k) + AGAIN + 8) k++;
        float from = k == 0 ? 0 : rest[k - 1] + step[k - 1] * SLICE;
        int begins = k == 0 ? 0 : stamp(k - 1) + AGAIN + 8;
        // Spins up and slows to a stop just as the floor is marked
        float spun = clamp01((t - begins) / (float) Math.max(1, stamp(k) - 22 - begins));
        float turn = lerp(from, rest[k], 1 - (1 - spun) * (1 - spun) * (1 - spun));
        int since = t - stamp(k);
        turn += step[k] * SLICE * smooth((since - 6) / 8f);
        if (spun < 1 && t % Math.max(2, Math.round(2 + 8 * spun)) == 0) {
            f.sound("block.note_block.basedrum", 0, HIGH, 0, 4f, 1.6f - spun);
        }
        if (t == 4) f.notice("Stand under an empty spoke - it stamps twice!", 0xFFAA33);
        float drop = 0;
        for (int second = 0; second < 2; second++) {
            int gone = since - second * AGAIN;
            if (gone >= -5 && gone < 0) drop = (gone + 5) / 5f;
            else if (gone >= 0 && gone < 4) drop = 1;
            else if (gone >= 4 && gone < 10) drop = 1 - (gone - 4) / 6f;
            if (gone == 0) {
                f.sound("block.anvil.land", 0, 1, 0, 5f, 0.5f);
                f.sound("item.firecharge.use", 0, 1, 0, 5f, 0.5f);
                for (int i = 0; i < 8; i++) {
                    if (!loaded[k][i]) continue;
                    float a = turn + i * SLICE;
                    for (float r = 3; r <= 9; r += 3) f.particle("FLAME", sin(a) * r, 0.4f, cos(a) * r, 8, 0.8f);
                }
            }
        }
        float rise = smooth(t / 20f);
        float y = HIGH + 8 * (1 - rise);
        for (int i = 0; i < 8; i++) {
            float a = turn + i * SLICE;
            f.bone(spokes[i]).at(0, y, 0).rotY(a);
            Frame.State iron = f.bone(irons[i]).at(0, lerp(y - 0.5f, 0.2f, drop * drop), 0).rotY(a);
            if (!loaded[k][i]) iron.hide();
        }
        f.bone(hub).at(0, y, 0).rotY(turn);
        if (t % 4 == 0) f.particle("SMALL_FLAME", 0, HIGH - 0.6f, 0, 10, 1.5f);

        for (Hit hit : at(t)) {
            for (Actor actor : stage.actors) {
                if (HitMath.touches(hit, null, actor, List.of())) burnt.add(actor.id);
            }
        }
        if (t == stamp(rounds - 1) + AGAIN + 14) {
            for (Actor actor : stage.actors) {
                if (actor.distanceXZ(0, 0) < 14 && !burnt.contains(actor.id)) {
                    stage.release(actor);
                    Brands.hiss(f, actor.pos.x, 1.5f, actor.pos.z);
                }
            }
        }
    }
}
