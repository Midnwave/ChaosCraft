package com.blockforge.chaoscraft.modes.bluemoon.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

/**
 * Boss move. The sky itself cracks into ten slices and comes down one slice after another. Where it has
 * already fallen is the only safe ground: stay just behind the collapse as it goes round, then again.
 */
final class HeavenCollapse extends ZoneScript {
    private static final float REACH = 11;
    private static final int SLICES = 10, DOWN = 4;

    private final Bone[] slices = new Bone[SLICES];
    private final Bone[] rubble = new Bone[SLICES];
    private Bone eye;
    private int rounds, step, cycle;
    private float turn;
    private int[][] order;

    @Override
    protected void build() {
        rounds = Math.round(stage.option("rounds"));
        step = Math.max(8, Math.round(stage.option("slice-ticks") / stage.speed()));
        cycle = stage.warn() + SLICES * step + 24;
        turn = stage.random.nextFloat() * Lunar.TAU;
        order = new int[rounds][SLICES];
        for (int r = 0; r < rounds; r++) {
            int from = stage.random.nextInt(SLICES);
            int way = r % 2 == 0 ? 1 : SLICES - 1;
            for (int i = 0; i < SLICES; i++) order[r][i] = (from + i * way) % SLICES;
            // Once a round, two neighbours swap places: watch, do not count
            int swap = 3 + stage.random.nextInt(SLICES - 5);
            int keep = order[r][swap];
            order[r][swap] = order[r][swap + 1];
            order[r][swap + 1] = keep;
        }
        for (int i = 0; i < SLICES; i++) {
            float a = angle(i);
            slices[i] = bone();
            rubble[i] = bone();
            for (int k = 1; k <= 7; k++) {
                float far = k * REACH / 7 - 0.7f;
                float wide = 2 * far * (float) Math.tan(Math.PI / SLICES) * 0.9f;
                String sky = (i + k) % 3 == 0 ? "black_concrete" : (i + k) % 3 == 1 ? "blue_concrete" : "blue_stained_glass";
                slices[i].add(Lunar.box(sky, sin(a) * far, 0, cos(a) * far, wide, 0.5f, REACH / 7 - 0.08f).rotY(a));
                if (k % 2 == 0) {
                    slices[i].add(Lunar.box("sea_lantern", sin(a + 0.08f) * far, -0.3f, cos(a + 0.08f) * far, 0.3f, 0.14f, 0.3f).rotY(k));
                }
                if (k >= 2) {
                    float side = (k % 2 == 0 ? 1 : -1) * wide / 3;
                    rubble[i].add(Lunar.box(sky, sin(a) * far + cos(a) * side, 0.14f, cos(a) * far - sin(a) * side,
                            wide * 0.3f, 0.28f, 0.8f).rotY(a + k).rotZ(0.3f));
                }
            }
        }
        eye = bone();
        Lunar.orb(eye, "crying_obsidian", 1.6f, 0, 0, 0);
        Lunar.ghosts(eye, Shapes.ring("sea_lantern", 2.4f, 18, 0.3f, 0.3f, 0));
        rail(fence(0));
    }

    private float angle(int slice) {
        return turn + Lunar.TAU * slice / SLICES;
    }

    @Override
    public Fence fence(int t) {
        return Fence.circle(0, 0, 9.5f);
    }

    private int falls(int round, int i) {
        return round * cycle + stage.warn() + i * step;
    }

    @Override
    public int duration() {
        return rounds * cycle + 10;
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        float half = Lunar.PI / SLICES;
        for (int r = 0; r < rounds; r++) {
            for (int i = 0; i < SLICES; i++) {
                if (t < falls(r, i) || t >= falls(r, i) + DOWN) continue;
                float a = angle(order[r][i]);
                hits.add(new Hit.Sector(0, 0, 0.5f, REACH, a - half, a + half, 0, 4));
            }
        }
        // The very middle goes with every fifth slice
        for (int r = 0; r < rounds; r++) {
            for (int i = 2; i < SLICES; i += 4) {
                if (t >= falls(r, i) && t < falls(r, i) + DOWN) hits.add(new Hit.Circle(0, 0, 1.6f, 0, 4));
            }
        }
        return hits;
    }

    @Override
    protected int lead() {
        return Math.max(24, step * 3);
    }

    @Override
    protected void show(int t, Frame f) {
        int r = Math.min(rounds - 1, t / cycle);
        float appear = smooth((t - r * cycle) / 18f);
        for (int place = 0; place < SLICES; place++) {
            int i = order[r][place];
            int at = falls(r, place);
            int until = at - t;
            float a = angle(i);
            float drop = clamp01((t - at + 8) / 8f);
            float tremble = until > 8 && until < 3 * step ? 0.18f * sin(t * 2.3f + i) : 0;
            // Slices about to go sag toward the floor
            float sag = until < 4 * step ? smooth(1 - until / (4f * step)) * 2.5f : 0;
            float y = lerp(9 - sag, 0, drop * drop);
            Frame.State slab = f.bone(slices[i]);
            Frame.State broken = f.bone(rubble[i]);
            if (t >= at + DOWN) {
                slab.hide();
                broken.at(0, 0, 0);
            } else {
                slab.at(sin(a) * (1 - appear) * 6, y + tremble + (1 - appear) * 8, cos(a) * (1 - appear) * 6);
                broken.hide();
            }
            if (t == at) {
                for (int k = 2; k <= 10; k += 2) {
                    f.particle("EXPLOSION", sin(a) * k, 0.5f, cos(a) * k, 1, 0.4f);
                    f.particle("SNOWFLAKE", sin(a) * k, 0.8f, cos(a) * k, 10, 0.8f);
                }
                f.sound("block.glass.break", sin(a) * 5, 1, cos(a) * 5, 5f, 0.5f);
                f.sound("entity.generic.explode", sin(a) * 5, 1, cos(a) * 5, 2f, 0.6f);
            }
            if (until == 2 * step) f.sound("block.glass.hit", sin(a) * 5, 8, cos(a) * 5, 4f, 0.5f);
        }
        f.bone(eye).at(0, 13, 0).rotY(t * 0.07).rotX(t * 0.03);
        if (t == r * cycle + 2) {
            f.notice(r == 0 ? "THE SKY IS BREAKING" : "Again, the other way round", Lunar.BLOOD);
            f.sound("entity.lightning_bolt.thunder", 0, 12, 0, 6f, 0.5f);
            f.sound("block.glass.break", 0, 12, 0, 6f, 0.5f);
        }
    }

    @Override
    protected int warningColour() {
        return 0x4060FF;
    }
}
