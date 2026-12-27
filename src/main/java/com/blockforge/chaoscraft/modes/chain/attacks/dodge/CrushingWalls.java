package com.blockforge.chaoscraft.modes.chain.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;

/**
 * Two iron walls slam together across a chained-off yard. One matching notch is cut into both: find the
 * green mark and be inside it when they meet.
 */
public class CrushingWalls extends DodgeScript {
    private static final int SEGMENTS = 10;
    private static final int WAVES = 3;
    private static final int CLOSE = 24;
    private static final int HOLD = 8;
    private static final int OPEN = 12;
    private static final float SHUT = 0.15f;
    private static final float DEEP = 1.4f;

    private final Bone[][] walls = new Bone[2][SEGMENTS];
    private Bone mark;
    private final int[] notches = {-1, -1, -1};
    private float size;

    @Override
    protected void build() {
        size = stage.size();
        float wide = 1.2f * size;
        for (int side = 0; side < 2; side++) {
            float out = side == 0 ? -1 : 1;
            for (int i = 0; i < SEGMENTS; i++) {
                Bone piece = bone();
                piece.add(Part.box(i % 2 == 0 ? "iron_block" : "polished_blackstone_bricks",
                        out * 0.5f, 1.6f, 0, 1, 3.2f, wide * 1.01f));
                piece.add(Part.box("chiseled_polished_blackstone", out * 0.5f, 3.35f, 0, 1.15f, 0.3f, wide).ghost());
                if (i % 2 == 1) {
                    piece.add(Part.box("pointed_dripstone[vertical_direction=up]", out * -0.02f, 1.2f, 0,
                            0.35f, 0.6f, 0.35f).rotZ(out * Math.PI / 2).ghost());
                }
                walls[side][i] = piece;
            }
        }
        mark = bone();
        mark.add(Part.box("lime_stained_glass", 0, 0.14f, 0, 2.4f * size, 0.08f, 2.2f * size).glow(0x55FF66).ghost());
        for (int side = -1; side <= 1; side += 2) {
            mark.add(Part.box("lime_concrete", 0, 0.16f, side * 1.15f * size, 6 * size, 0.08f, 0.14f).ghost());
        }
        rail(fence(0));
    }

    @Override
    public Fence fence(int t) {
        return Fence.box(0, 0, 6.5f * size, 5.4f * size);
    }

    private int warning(int wave) {
        return wave == 0 ? stage.warn() : Math.max(20, Math.round(stage.warn() * 0.8f));
    }

    private int closing() {
        return Math.max(10, Math.round(CLOSE / stage.speed()));
    }

    private int startOf(int wave) {
        int at = 0;
        for (int i = 0; i < wave; i++) at += warning(i) + closing() + HOLD + OPEN;
        return at;
    }

    private int waveAt(int t) {
        int wave = 0;
        while (wave + 1 < WAVES && t >= startOf(wave + 1)) wave++;
        return wave;
    }

    @Override
    public int duration() {
        return startOf(WAVES) + 6;
    }

    private float zOf(int segment) {
        return (segment - (SEGMENTS - 1) / 2f) * 1.2f * size;
    }

    /** The middle of the two segments that are cut back, starting at the given one. */
    private float notchZ(int first) {
        return (zOf(first) + zOf(first + 1)) / 2;
    }

    /** A notch a short run from the target, never where they already are. */
    private int pick(float from) {
        int[] fit = new int[SEGMENTS];
        int count = 0;
        for (int i = 1; i < SEGMENTS - 2; i++) {
            float away = Math.abs(notchZ(i) - from);
            if (away >= 2 * size && away <= 4.2f * size) fit[count++] = i;
        }
        return count > 0 ? fit[stage.random.nextInt(count)] : from > 0 ? 2 : SEGMENTS - 4;
    }

    @Override
    protected void frame(int t, Frame f) {
        int wave = waveAt(t);
        boolean done = t >= startOf(WAVES);
        if (!done && notches[wave] < 0) notches[wave] = pick(stage.target.pos.z);
        int notch = notches[wave];
        int tick = t - startOf(wave);
        int warn = warning(wave);
        int close = closing();
        float open = 7 * size;

        float face;
        if (tick < warn) face = open;
        else if (tick < warn + close) face = lerp(open, SHUT, (tick - warn + 1f) / close);
        else if (tick < warn + close + HOLD) face = SHUT;
        else face = lerp(SHUT, open, smooth((tick - warn - close - HOLD) / (float) OPEN));
        boolean biting = !done && tick >= warn && tick < warn + close + HOLD;
        float rise = smooth(t / (stage.warn() * 0.6f));

        for (int side = 0; side < 2; side++) {
            float out = side == 0 ? -1 : 1;
            for (int i = 0; i < SEGMENTS; i++) {
                boolean cut = i == notch || i == notch + 1;
                Frame.State state = f.bone(walls[side][i])
                        .at(out * (face + (cut ? DEEP * size : 0)), -3.8f * (1 - rise), zOf(i));
                if (done) state.hide();
                if (biting) state.danger();
            }
        }
        Frame.State spot = f.bone(mark).at(0, 0, notchZ(notch));
        if (done || tick >= warn + close + HOLD) spot.hide();

        if (done) return;
        if (tick == 0) f.sound("block.note_block.chime", 0, 1, notchZ(notch), 3f, 1.2f);
        if (tick == warn) f.sound("block.iron_door.close", 0, 2, 0, 3f, 0.5f);
        if (biting && tick % 3 == 0) {
            f.particle("CRIT", -face, 0.2f, stage.random.nextFloat() * 10 - 5, 5, 0.4f);
            f.particle("CRIT", face, 0.2f, stage.random.nextFloat() * 10 - 5, 5, 0.4f);
        }
        if (tick == warn + close) {
            f.sound("block.anvil.land", 0, 2, 0, 3f, 0.5f);
            f.particle("CLOUD", 0, 1, 0, 30, 2.5f);
        }
    }

    @Override
    public int immunityTicks() {
        return 16;
    }

    @Override
    public Coach coach(int t, Actor me) {
        int wave = waveAt(t);
        int notch = notches[wave];
        if (notch < 0 || t >= startOf(WAVES)) return Coach.NONE;
        return Coach.run(0, notchZ(notch), "Get into the green notch");
    }
}
