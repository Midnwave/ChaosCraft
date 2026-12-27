package com.blockforge.chaoscraft.modes.chain.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;

/**
 * Waves of rusted copper roll across a chained-off yard, each with one gap that slides from side to
 * side. The next wave comes from the other direction with its gap somewhere else.
 */
public class RustTide extends DodgeScript {
    private static final int COLUMNS = 30;
    private static final float FROM = 17;
    private static final float SWAY = 5;
    private static final float RATE = 0.025f;
    private static final int APART = 90;

    private Bone[][] columns;
    private Bone[] gapMarks;
    private float[] phase;

    @Override
    protected void build() {
        int waves = Math.round(stage.option("waves"));
        columns = new Bone[waves][COLUMNS];
        gapMarks = new Bone[waves];
        phase = new float[waves];
        float side = stage.random.nextBoolean() ? 1 : -1;
        for (int w = 0; w < waves; w++) {
            float lean = dir(w);
            for (int i = 0; i < COLUMNS; i++) {
                columns[w][i] = bone()
                        .add(Part.box(i % 2 == 0 ? "weathered_copper" : "exposed_copper", 0, 0.55f, 0, 1.02f, 1.1f, 0.9f))
                        .add(Part.box(i % 3 == 0 ? "oxidized_copper" : "weathered_cut_copper", 0, 1.55f, 0.15f * lean,
                                1.02f, 0.9f, 0.6f))
                        .add(Part.box("oxidized_cut_copper", 0, 2.15f, 0.4f * lean, 1.02f, 0.35f, 0.45f).rotX(0.5 * lean));
            }
            gapMarks[w] = bone().add(Part.box("lime_stained_glass", 0, 0.05f, 0, stage.option("gap-width") - 0.6f,
                    0.07f, 1.6f).glow(0x55FF55).ghost());
            // Each wave's gap is furthest out to one side as it crosses the middle, then the other side. That
            // keeps it off the centre line at both ends of the yard, so running to an end is no escape.
            float arrive = startOf(w) + FROM / speed();
            phase[w] = (float) ((w % 2 == 0 ? side : -side) * Math.PI / 2 - RATE * arrive);
        }
        rail(fence(0));
    }

    @Override
    public Fence fence(int t) {
        return Fence.box(0, 0, 8, 7);
    }

    private float speed() {
        return 0.23f * stage.speed();
    }

    private static int dir(int wave) {
        return wave % 2 == 0 ? 1 : -1;
    }

    private int startOf(int wave) {
        return stage.warn() + wave * APART;
    }

    private float gapAt(int wave, int t) {
        return SWAY * sin(RATE * t + phase[wave]);
    }

    private float zAt(int wave, int t) {
        return dir(wave) * Math.min(FROM, -FROM + speed() * Math.max(0, t - startOf(wave)));
    }

    @Override
    public float entry() {
        return (float) Math.PI;
    }

    @Override
    public int duration() {
        return startOf(columns.length - 1) + (int) Math.ceil(FROM * 2 / speed()) + 6;
    }

    @Override
    protected void frame(int t, Frame f) {
        float half = stage.option("gap-width") / 2;
        for (int w = 0; w < columns.length; w++) {
            int starts = startOf(w);
            float z = zAt(w, t);
            float gap = gapAt(w, t);
            float rise = smooth((t - starts + stage.warn()) / (stage.warn() * 0.8f));
            boolean done = z * dir(w) >= FROM;
            for (int i = 0; i < COLUMNS; i++) {
                float x = -COLUMNS / 2f + i + 0.5f;
                Frame.State state = f.bone(columns[w][i]).at(x, -2.4f * (1 - rise) - (rise == 0 ? 1 : 0)
                        + 0.15f * sin(t * 0.25 + i * 0.7), z);
                if (Math.abs(x - gap) < half || done || rise == 0) state.hide();
                else if (t >= starts) state.danger();
            }
            Frame.State mark = f.bone(gapMarks[w]).at(gap, 0, z);
            if (done || rise == 0) {
                mark.hide();
                continue;
            }
            if (t == starts - stage.warn() || w == 0 && t == 0) f.sound("block.copper.break", 0, 1, z, 4f, 0.5f);
            if (t % 12 == 0) {
                f.sound("item.bucket.empty_lava", 0, 1, z, 2.5f, 0.5f);
                f.particle("CAMPFIRE_COSY_SMOKE", -8, 2.4f, z, 4, 2f);
                f.particle("CAMPFIRE_COSY_SMOKE", 8, 2.4f, z, 4, 2f);
            }
            if (t % 4 == 0) f.dust(0x55FF55, gap, 1f, z, 6, 0.5f, 1.5f);
        }
    }

    @Override
    public int immunityTicks() {
        return 30;
    }

    @Override
    public Coach coach(int t, Actor me) {
        // The first wave that has not yet gone past you
        int wave = 0;
        while (wave < columns.length - 1 && (zAt(wave, t) - me.pos.z) * dir(wave) > 1.2f) wave++;
        float ahead = (me.pos.z - zAt(wave, t)) * dir(wave);
        int wait = ahead > 0 ? Math.round(ahead / speed()) : 0;
        float x = gapAt(wave, t + Math.min(wait, 12) + 1);
        return Coach.go(x, me.pos.z, "Get into the green gap and slide with it");
    }
}
