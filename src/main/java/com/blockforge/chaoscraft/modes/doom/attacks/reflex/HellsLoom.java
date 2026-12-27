package com.blockforge.chaoscraft.modes.doom.attacks.reflex;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

import static com.blockforge.chaoscraft.modes.doom.attacks.display.DoomParts.*;

/**
 * A loom in hell weaves walls of red-hot thread and pushes them across the floor. One has a slit to
 * slip through, one is a single thread at your shins, one at your throat. Read it and act.
 */
class HellsLoom extends Dart {
    private static final int RIGS = 4, RODS = 17;
    private static final float FROM = 9, TO = -6, SPAN = 6;

    private Bone frame;
    private Bone[][] rods;
    private Bone[] low, high, ends;
    private int[] kind;
    private float[] off, slit;
    private float[][] at;

    @Override
    protected void build() {
        int n = count("walls");
        kind = new int[n];
        off = new float[n];
        slit = new float[n];
        at = new float[n][];
        int first = stage.random.nextInt(3);
        for (int i = 0; i < n; i++) {
            kind[i] = i < 3 ? (first + i) % 3 : stage.random.nextInt(3);
            off[i] = (stage.random.nextBoolean() ? 1 : -1) * (1.7f + stage.random.nextFloat() * 1.3f);
        }
        frame = bone();
        for (float side : new float[]{-1, 1}) {
            frame.add(block("stripped_crimson_hyphae", side * 7.2f, 3, FROM, 0.9f, 6, 0.9f));
            frame.add(block("stripped_crimson_hyphae", side * 7.2f, 3, TO, 0.9f, 6, 0.9f));
            frame.add(block("crimson_planks", side * 7.2f, 5.8f, (FROM + TO) / 2, 0.5f, 0.5f, FROM - TO));
        }
        frame.add(block("gilded_blackstone", 0, 6.2f, FROM, 15, 0.7f, 0.9f));
        rods = new Bone[RIGS][RODS];
        low = new Bone[RIGS];
        high = new Bone[RIGS];
        ends = new Bone[RIGS];
        for (int r = 0; r < RIGS; r++) {
            for (int k = 0; k < RODS; k++) {
                rods[r][k] = bone();
                rods[r][k].add(block("red_stained_glass", 0, 1.5f, 0, 0.24f, 3, 0.24f));
                rods[r][k].add(block("redstone_block", 0, 1.5f, 0, 0.08f, 3, 0.08f));
                rods[r][k].add(block("polished_blackstone", 0, 3.1f, 0, 0.5f, 0.25f, 0.4f));
            }
            low[r] = bone();
            low[r].add(block("magma_block", 0, 0.3f, 0, SPAN * 2, 0.22f, 0.22f).glow(0xFF6600));
            high[r] = bone();
            high[r].add(block("magma_block", 0, 1.85f, 0, SPAN * 2, 0.3f, 0.3f).glow(0x66CCFF));
            high[r].add(block("light_blue_stained_glass", 0, 2.2f, 0, SPAN * 2, 0.3f, 0.12f));
            ends[r] = bone();
            for (float side : new float[]{-1, 1}) {
                ends[r].add(block("polished_blackstone", side * (SPAN + 0.3f), 1.2f, 0, 0.5f, 2.4f, 0.6f));
            }
        }
        rail(fence(0));
    }

    @Override
    public Fence fence(int t) {
        return Fence.box(0, 0, 5, 6);
    }

    private float pace() {
        return stage.option("wall-speed") * stage.speed();
    }

    private int spawn(int i) {
        return stage.warn() + i * ticks(30, 17);
    }

    private int life() {
        return (int) Math.floor((FROM - TO) / pace());
    }

    @Override
    public int duration() {
        return spawn(count("walls") - 1) + life() + 20;
    }

    private float z(int i, int t) {
        return at[i][1] + FROM - pace() * (t - spawn(i));
    }

    private float half() {
        return Math.min(3, stage.option("window") * stage.size()) / 2;
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        for (int i = 0; i < kind.length; i++) {
            if (at[i] == null || t < spawn(i) || t > spawn(i) + life()) continue;
            float z = z(i, t);
            if (kind[i] == 0) {
                hits.add(new Hit.Lane(-SPAN, z, slit[i] - half() - 0.25f, z, 0.5f, 0, 3));
                hits.add(new Hit.Lane(slit[i] + half() + 0.25f, z, SPAN, z, 0.5f, 0, 3));
            } else {
                hits.add(new Hit.Lane(-SPAN, z, SPAN, z, 0.5f, kind[i] == 1 ? 0 : HIGH, kind[i] == 1 ? LOW : 2.4f));
            }
        }
        return hits;
    }

    @Override
    protected void draw(int t, Frame f) {
        f.bone(frame).at(0, -7 * (1 - smooth(t / 20f)), 0);
        for (int r = 0; r < RIGS; r++) {
            for (Bone rod : rods[r]) f.bone(rod).hide();
            f.bone(low[r]).hide();
            f.bone(high[r]).hide();
            f.bone(ends[r]).hide();
        }
        for (int i = 0; i < kind.length; i++) {
            if (t == spawn(i)) {
                float x = Math.max(-4.5f, Math.min(4.5f, stage.target.pos.x));
                float z = Math.max(-5, Math.min(5, stage.target.pos.z));
                at[i] = new float[]{x, z};
                float s = x + off[i];
                slit[i] = Math.abs(s) > 3.8f ? x - off[i] : s;
                replan();
                f.sound("block.note_block.guitar", 0, 2, z + FROM, 4f, 0.5f + 0.35f * kind[i]);
                f.notice(kind[i] == 0 ? "Slip through the slit!" : kind[i] == 1 ? "Low thread - jump!"
                        : "High thread - duck!", kind[i] == 0 ? 0xFF8888 : kind[i] == 1 ? 0xFF9922 : 0x66CCFF);
            }
            if (at[i] == null || t < spawn(i) || t > spawn(i) + life()) continue;
            int r = i % RIGS;
            float z = z(i, t);
            Frame.State posts = f.bone(ends[r]);
            posts.visible = true;
            posts.at(0, 0, z);
            if (kind[i] == 0) {
                for (int k = 0; k < RODS; k++) {
                    float x = -SPAN + k * SPAN * 2 / (RODS - 1);
                    if (Math.abs(x - slit[i]) < half() + 0.2f) continue;
                    Frame.State rod = f.bone(rods[r][k]);
                    rod.visible = true;
                    rod.at(x, 0, z);
                }
                // The edges of the slit are always marked by a thread of their own
                if (t % 2 == 0) {
                    for (float y = 0.3f; y < 3; y += 0.6f) {
                        f.dust(0xFFFFFF, slit[i] - half(), y, z, 1, 0, 1);
                        f.dust(0xFFFFFF, slit[i] + half(), y, z, 1, 0, 1);
                    }
                }
            } else {
                Frame.State bar = f.bone(kind[i] == 1 ? low[r] : high[r]);
                bar.visible = true;
                bar.at(0, 0, z);
            }
            if (t % 4 == 0) {
                for (float x = -5; x <= 5; x += 2.5f) {
                    f.particle("SMALL_FLAME", x, kind[i] == 2 ? 1.85f : 0.35f, z, 2, 0.15f);
                }
            }
        }
        if (t == 0) f.sound("block.wood.place", 0, 2, 0, 4f, 0.5f);
    }

    @Override
    public Coach coach(int t, Actor me) {
        int next = -1;
        float near = 1e9f;
        for (int i = 0; i < kind.length; i++) {
            if (at[i] == null || t < spawn(i) || t > spawn(i) + life()) continue;
            float gap = z(i, t) - me.pos.z;
            if (gap > -0.6f && gap < near) {
                near = gap;
                next = i;
            }
        }
        if (next < 0) return Coach.NONE;
        if (kind[next] == 0) return Coach.run(slit[next], me.pos.z, "Through the slit");
        if (kind[next] == 2) return near < 1.6f ? Coach.duck() : Coach.NONE;
        return near > 0 && near < 0.55f + 2 * pace() ? Coach.jumpNow() : Coach.NONE;
    }
}
