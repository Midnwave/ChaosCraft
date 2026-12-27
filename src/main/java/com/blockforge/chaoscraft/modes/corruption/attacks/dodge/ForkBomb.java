package com.blockforge.chaoscraft.modes.corruption.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;

/**
 * A runaway process: one command cube drops on you, then splits into two, four and eight. Every child
 * bursts where its wire points, so read the tree and stand between the leaves.
 */
public class ForkBomb extends Planned {
    private static final int LEVELS = 4;

    private final Bone[] cubes = new Bone[15];
    private final Bone[] wires = new Bone[15];
    private final Bone[] marks = new Bone[15];
    private final float[][] at = new float[15][2];
    private int forks, flight, start = -1;
    private float radius;

    @Override
    protected void build() {
        forks = Math.round(stage.option("forks"));
        flight = Math.max(stage.warn(), ticks(Math.round(stage.option("flight-ticks"))));
        radius = 1.75f * stage.size();
        for (int i = 0; i < 15; i++) {
            int level = level(i);
            float size = 1.5f - level * 0.22f;
            cubes[i] = bone();
            cubes[i].add(Glitch.box(level % 2 == 0 ? "command_block" : "chain_command_block", 0, 0, 0,
                    size, size, size));
            Glitch.wire(cubes[i], "crying_obsidian", 0, 0, 0, size + 0.08f, size + 0.08f, size + 0.08f, 0.1f);
            wires[i] = bone().add(Glitch.box("magenta_stained_glass", 0, 0.1f, 0.5f, 0.14f, 0.08f, 1));
            marks[i] = bone();
            Glitch.hoop(marks[i], "purple_concrete", radius * 0.6f, 8, 0.14f, 0.08f);
        }
        yard(Fence.circle(0, 0, 10));
    }

    private static int level(int i) {
        return i == 0 ? 0 : i < 3 ? 1 : i < 7 ? 2 : 3;
    }

    private int forkLength() {
        return (LEVELS) * flight + 14;
    }

    @Override
    public int duration() {
        return 4 + forks * forkLength() + 8;
    }

    private void grow(int t) {
        start = t;
        at[0][0] = stage.target.pos.x;
        at[0][1] = stage.target.pos.z;
        double base = stage.random.nextDouble() * Math.PI;
        for (int i = 1; i < 15; i++) {
            int parent = (i - 1) / 2;
            int level = level(i);
            double a = base + (level % 2 == 0 ? Math.PI / 2 : 0) + (stage.random.nextDouble() - 0.5) * 0.7
                    + (i % 2 == 0 ? Math.PI : 0);
            float reach = (level == 1 ? 3.8f : level == 2 ? 3.1f : 2.2f) * stage.size();
            at[i][0] = at[parent][0] + sin(a) * reach;
            at[i][1] = at[parent][1] + cos(a) * reach;
        }
        for (int i = 0; i < 15; i++) {
            float r = level(i) == 3 ? radius * 0.85f : radius;
            plan(t + (level(i) + 1) * flight, 3, new Hit.Circle(at[i][0], at[i][1], r, 0, 2.6f));
        }
    }

    @Override
    protected void paint(int t, Frame f) {
        if (t >= 4 && (t - 4) % forkLength() == 0 && (t - 4) / forkLength() < forks) grow(t);
        for (int i = 0; i < 15; i++) {
            int level = level(i);
            int parent = i == 0 ? 0 : (i - 1) / 2;
            int leaves = start + level * flight;
            int lands = leaves + flight;
            if (start < 0 || t < leaves || t > lands + 4) {
                f.bone(cubes[i]).hide();
                f.bone(wires[i]).hide();
                f.bone(marks[i]).hide();
                continue;
            }
            float p = (t - leaves) / (float) flight;
            float go = clamp01(p);
            float x = lerp(at[parent][0], at[i][0], smooth(go));
            float z = lerp(at[parent][1], at[i][1], smooth(go));
            float y = i == 0 ? lerp(9, 0.7f, go * go) : lerp(0.8f, 0.5f, go) + 3.5f * 4 * go * (1 - go);
            Glitch.pose(f, cubes[i]).at(x, y, z).rotY(t * 0.21 + i).rotX(t * 0.13).scale(t > lands ? 1.6f : 1);
            Glitch.pose(f, marks[i]).at(at[i][0], 0, at[i][1]).scale(0.7f + 0.3f * go);
            float dx = at[i][0] - at[parent][0], dz = at[i][1] - at[parent][1];
            float length = (float) Math.hypot(dx, dz);
            if (length < 0.1f) f.bone(wires[i]).hide();
            else Glitch.pose(f, wires[i]).at(at[parent][0], 0, at[parent][1]).rotY(Math.atan2(dx, dz)).scale(1, 1, length);
            if (t == leaves) f.sound("block.note_block.bit", x, 1, z, 1.2f, 0.5f + level * 0.4f);
            if (t == lands) {
                Glitch.burst(f, at[i][0], 0.6f, at[i][1], 0.8f);
                if (level == 0 || i % 2 == 0) Glitch.boom(f, at[i][0], 0.5f, at[i][1]);
            }
        }
    }
}
