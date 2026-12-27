package com.blockforge.chaoscraft.modes.chain.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;

/** A wave of rusted copper rolls across the arena with one gap that slides from side to side. */
public class RustTide extends DodgeScript {
    private static final int COLUMNS = 30;
    private static final float FROM = -22;
    private static final float TO = 22;

    private final Bone[] columns = new Bone[COLUMNS];
    private Bone gapMark;
    private float phase;
    private static final float SWAY = 6;
    private static final float RATE = 0.025f;

    @Override
    protected void build() {
        for (int i = 0; i < COLUMNS; i++) {
            columns[i] = bone()
                    .add(Part.box(i % 2 == 0 ? "weathered_copper" : "exposed_copper", 0, 0.55f, 0, 1.02f, 1.1f, 0.9f))
                    .add(Part.box(i % 3 == 0 ? "oxidized_copper" : "weathered_cut_copper", 0, 1.55f, 0.15f, 1.02f, 0.9f, 0.6f))
                    .add(Part.box("oxidized_cut_copper", 0, 2.15f, 0.4f, 1.02f, 0.35f, 0.45f).rotX(0.5));
        }
        gapMark = bone();
        gapMark.add(Part.box("lime_stained_glass", 0, 0.05f, 0, stage.option("gap-width") - 0.6f, 0.07f, 1.6f)
                .glow(0x55FF55).ghost());
        // Puts the gap off to one side of where you stand by the time the wave arrives
        float arrive = stage.warn() - FROM / speed();
        float side = stage.random.nextBoolean() ? 1 : -1;
        phase = (float) (side * Math.asin(5f / SWAY) - RATE * arrive);
    }

    private float speed() {
        return 0.22f * stage.speed();
    }

    private float gapAt(int t) {
        return SWAY * sin(RATE * t + phase);
    }

    private float zAt(int t) {
        return Math.min(TO, FROM + speed() * Math.max(0, t - stage.warn()));
    }

    @Override
    public float entry() {
        return (float) Math.PI;
    }

    @Override
    public int duration() {
        return stage.warn() + (int) Math.ceil((TO - FROM) / speed()) + 6;
    }

    @Override
    protected void frame(int t, Frame f) {
        float z = zAt(t);
        float gap = gapAt(t);
        float half = stage.option("gap-width") / 2;
        float rise = smooth(t / (stage.warn() * 0.8f));
        for (int i = 0; i < COLUMNS; i++) {
            float x = -COLUMNS / 2f + i + 0.5f;
            Frame.State state = f.bone(columns[i]).at(x, -2.4f * (1 - rise) - (rise == 0 ? 1 : 0) + 0.15f * sin(t * 0.25 + i * 0.7), z);
            if (Math.abs(x - gap) < half) state.hide();
            else if (t >= stage.warn()) state.danger();
        }
        f.bone(gapMark).at(gap, 0, z);

        if (t == 0) f.sound("block.copper.break", 0, 1, FROM, 4f, 0.5f);
        if (t % 12 == 0) {
            f.sound("item.bucket.empty_lava", 0, 1, z, 2.5f, 0.5f);
            f.particle("CAMPFIRE_COSY_SMOKE", -8, 2.4f, z, 4, 2f);
            f.particle("CAMPFIRE_COSY_SMOKE", 8, 2.4f, z, 4, 2f);
        }
        if (t % 4 == 0) f.dust(0x55FF55, gap, 1f, z, 6, 0.5f, 1.5f);
    }

    @Override
    public int immunityTicks() {
        return 30;
    }

    @Override
    public Coach coach(int t, Actor me) {
        float ahead = me.pos.z - zAt(t);
        int wait = ahead > 0 ? Math.round(ahead / speed()) : 0;
        float x = gapAt(t + Math.min(wait, 12) + 1);
        return Coach.go(x, me.pos.z, "Get into the green gap and slide with it");
    }
}
