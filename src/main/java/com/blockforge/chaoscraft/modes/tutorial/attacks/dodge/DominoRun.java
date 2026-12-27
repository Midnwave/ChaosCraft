package com.blockforge.chaoscraft.modes.tutorial.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

/**
 * A winding line of giant dominoes is set up right through where you stand, then the first one is
 * flicked. Follow the line with your eyes and get off it before the clatter reaches you.
 */
class DominoRun extends Lesson {
    private static final float SPACING = 0.95f;
    private static final float TALL = 1.7f;
    private static final int BEFORE = 9, AFTER = 4, LINE = BEFORE + AFTER + 1;

    private Bone[][] dominoes;
    private Bone finger;
    private int runs, step;
    private int[] locks, tips;
    /** Each domino's place and heading {x, z, yaw}, once its run has been laid out. */
    private float[][][] line;
    private float wide, bend;

    @Override
    protected void build() {
        runs = Math.round(stage.option("runs"));
        step = beat(stage.option("domino-ticks"), 2);
        wide = 1.25f * stage.size();
        bend = stage.option("bend");
        dominoes = new Bone[runs][LINE];
        line = new float[runs][][];
        locks = new int[runs];
        tips = new int[runs];
        int at = Math.max(4, stage.warn() - 20);
        for (int r = 0; r < runs; r++) {
            locks[r] = at;
            tips[r] = Math.max(stage.warn(), at + beat(20, 14));
            at = tips[r] + LINE * step + 14;
            for (int i = 0; i < LINE; i++) {
                Bone bone = bone();
                bone.add(Props.box(i == 0 ? "red_concrete" : "black_concrete", 0, TALL / 2, 0, wide, TALL, 0.28f));
                bone.add(Props.box("white_concrete", 0, TALL / 2, -0.15f, wide * 0.8f, 0.07f, 0.02f));
                int top = 1 + stage.random.nextInt(3);
                int bottom = 1 + stage.random.nextInt(3);
                pips(bone, top, TALL * 0.75f);
                pips(bone, bottom, TALL * 0.25f);
                dominoes[r][i] = bone;
            }
        }
        finger = bone();
        finger.add(Props.box("stripped_cherry_log[axis=z]", 0, 0, -0.9f, 0.5f, 0.5f, 1.8f));
        finger.add(Props.box("pink_concrete", 0, 0.14f, -0.25f, 0.34f, 0.24f, 0.42f));
        finger.add(Props.box("white_wool", 0, 0, -2.1f, 0.9f, 0.8f, 0.7f));
    }

    private void pips(Bone bone, int count, float y) {
        float[][] places = count == 1 ? new float[][]{{0, 0}}
                : count == 2 ? new float[][]{{-1, 1}, {1, -1}} : new float[][]{{-1, 1}, {0, 0}, {1, -1}};
        for (float[] place : places) {
            bone.add(Props.box("white_concrete", place[0] * wide * 0.25f, y + place[1] * 0.2f, -0.15f, 0.2f, 0.2f, 0.04f));
        }
    }

    /** Lays a bent line that passes through the spot the player is heading for. */
    private void lay(int r) {
        Vector3f aim = ahead(stage.target, tips[r] - locks[r] + BEFORE * step + 3, null);
        double from = stage.random.nextDouble() * 1.6 - 0.8 + (r % 2 == 0 ? 0 : (stage.random.nextBoolean() ? 1.6 : -1.6));
        float way = stage.random.nextBoolean() ? 1 : -1;
        line[r] = new float[LINE][];
        for (int i = 0; i < LINE; i++) {
            float s = (i - BEFORE) * SPACING;
            float back = s / (BEFORE * SPACING);
            float side = bend * way * back * back;
            float x = aim.x - sin(from) * s + cos(from) * side;
            float z = aim.z - cos(from) * s - sin(from) * side;
            line[r][i] = new float[]{x, z, 0};
        }
        for (int i = 0; i < LINE; i++) {
            float[] a = line[r][Math.max(0, i - 1)];
            float[] b = line[r][Math.min(LINE - 1, i + 1)];
            line[r][i][2] = (float) Math.atan2(b[0] - a[0], b[1] - a[1]);
        }
    }

    @Override
    public int duration() {
        return tips[runs - 1] + LINE * step + 24;
    }

    private Hit.Rect under(float[] domino) {
        return new Hit.Rect(domino[0] + sin(domino[2]) * TALL / 2, domino[1] + cos(domino[2]) * TALL / 2,
                wide / 2, TALL / 2, domino[2], 0, 1.6f);
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        for (int r = 0; r < runs; r++) {
            if (line[r] == null) continue;
            for (int i = 0; i < LINE; i++) {
                int down = tips[r] + i * step + 3;
                if (t >= down && t < down + 3) hits.add(under(line[r][i]));
            }
        }
        return hits;
    }

    @Override
    protected void show(int t, Frame f) {
        hide(f, finger);
        for (int r = 0; r < runs; r++) {
            if (t == locks[r]) {
                lay(r);
                replan();
            }
            int gone = tips[r] + LINE * step + 8;
            for (int i = 0; i < LINE; i++) {
                Frame.State state = f.bone(dominoes[r][i]);
                if (line[r] == null || t >= gone + 6) {
                    state.hide();
                    continue;
                }
                float[] at = line[r][i];
                float up = smooth((t - locks[r] - i * 0.7f) / 6f);
                float fall = clamp01((t - tips[r] - i * step) / 6f);
                float sink = smooth((t - gone) / 6f);
                state.at(at[0], -(TALL + 0.3f) * (1 - up) - sink * 0.4f, at[1]).rotY(at[2])
                        .rotX(fall * fall * 1.45f);
                if (t == tips[r] + i * step + 3) {
                    f.sound("block.bamboo_wood.hit", at[0], 0.5f, at[1], 1.5f, 0.8f + i * 0.05f);
                    f.particle("CRIT", at[0] + sin(at[2]) * TALL, 0.2f, at[1] + cos(at[2]) * TALL, 5, 0.3f);
                }
            }
            if (line[r] == null || t >= tips[r] + 4) continue;
            float[] first = line[r][0];
            if (t >= tips[r] - 14) {
                // A giant finger lines up and flicks the first one
                float reach = t < tips[r] ? -0.7f - 0.6f * smooth((t - tips[r] + 14) / 10f) : -0.25f;
                Frame.State flick = f.bone(finger);
                flick.visible = true;
                flick.at(first[0] + sin(first[2]) * reach, TALL * 0.8f, first[1] + cos(first[2]) * reach)
                        .rotY(first[2]);
            }
            if (t == locks[r] + 2) f.sound("block.note_block.xylophone", first[0], 1, first[1], 2f, 0.8f);
            if (t == tips[r] - 10) f.sound("block.note_block.xylophone", first[0], 1, first[1], 2f, 1.5f);
            for (int i = 0; i + 4 < LINE && t % 6 == 0; i += 4) {
                float[] a = line[r][i];
                float[] b = line[r][i + 4];
                f.warn(new Hit.Lane(a[0], a[1], b[0], b[1], wide, 0, 1), MARK);
            }
        }
        if (t == duration() - 14) f.sound("entity.player.levelup", 0, 1, 0, 1.5f, 1.4f);
    }
}
