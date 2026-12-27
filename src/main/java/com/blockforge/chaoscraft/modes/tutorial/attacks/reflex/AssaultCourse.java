package com.blockforge.chaoscraft.modes.tutorial.attacks.reflex;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.tutorial.attacks.display.Toy;

import java.util.ArrayList;
import java.util.List;

/**
 * The assault course comes to you: hop the tyre rows, duck the padded beams and find the open door in
 * each wall, in whatever order they roll down the lane.
 */
class AssaultCourse extends Drill {
    private static final float BEGIN = 9.5f, END = -6, HALF = 4, DEEP = 3, WIDE = 4.4f;
    private static final int DOOR = 0, TYRES = 1, BEAM = 2;

    private Bone sides;
    private Bone[] gates;
    private int[] kinds, starts;
    private float[] doors;
    private float speed;

    @Override
    protected void build() {
        int count = Math.round(stage.option("gates"));
        int gap = beat(stage.option("gap-ticks"), 28);
        speed = Math.max(0.2f, Math.min(0.38f, stage.option("gate-speed") * stage.speed()));
        kinds = new int[count];
        starts = new int[count];
        doors = new float[count];
        gates = new Bone[count];
        for (int i = 0; i < count; i++) {
            // One of each to begin with, then as they come
            kinds[i] = i < 3 ? i : stage.random.nextInt(3);
            doors[i] = (stage.random.nextBoolean() ? 2 : -2) * (i > 0 && stage.random.nextFloat() < 0.33f ? 0 : 1);
            starts[i] = stage.warn() - 10 + i * gap;
            gates[i] = gate(kinds[i], doors[i]);
        }
        sides = bone();
        for (int side = -1; side <= 1; side += 2) {
            sides.add(Kit.box("white_concrete", side * (HALF + 0.55f), 0.02f, 2, 0.14f, 0.04f, 16));
            for (int i = 0; i < 6; i++) {
                float z = -5 + i * 3f;
                sides.add(Kit.box("stripped_oak_log", side * (HALF + 0.85f), 1.3f, z, 0.2f, 2.6f, 0.2f));
                sides.add(Kit.box(Toy.BRIGHT[(i * 2 + side + 8) % 8], side * (HALF + 0.85f), 2.4f, z + 0.32f, 0.08f,
                        0.36f, 0.5f));
            }
        }
        yard(Fence.box(0, 0, HALF, DEEP));
    }

    private Bone gate(int kind, float door) {
        Bone bone = bone();
        if (kind == TYRES) {
            for (int i = 0; i < 12; i++) {
                float x = -4.0f + i * 8f / 11;
                bone.add(Kit.box("black_concrete", x, 0.24f, 0, 0.68f, 0.48f, 0.3f));
                bone.add(Kit.box("light_gray_concrete", x, 0.24f, -0.16f, 0.22f, 0.16f, 0.03f));
            }
        } else if (kind == BEAM) {
            bone.add(Kit.box("blue_wool", 0, 1.98f, 0, 8.8f, 0.5f, 0.4f));
            for (int i = -3; i <= 3; i++) bone.add(Kit.box("yellow_wool", i * 1.3f, 1.98f, 0, 0.3f, 0.54f, 0.44f));
            for (int side = -1; side <= 1; side += 2) {
                bone.add(Kit.box("iron_block", side * 4.5f, 1.1f, 0, 0.18f, 2.2f, 0.18f));
            }
        } else {
            float left = door - 0.85f, right = door + 0.85f;
            for (float[] span : new float[][]{{-WIDE - 0.05f, left}, {right, WIDE + 0.05f}}) {
                float width = span[1] - span[0];
                if (width < 0.1f) continue;
                int planks = Math.max(1, Math.round(width / 0.9f));
                for (int i = 0; i < planks; i++) {
                    float x = span[0] + (i + 0.5f) * width / planks;
                    bone.add(Kit.box(i % 2 == 0 ? "spruce_planks" : "oak_planks", x, 1.3f, 0, width / planks, 2.6f, 0.3f));
                }
            }
            bone.add(Kit.box("lime_concrete", left, 1.3f, -0.02f, 0.16f, 2.6f, 0.38f));
            bone.add(Kit.box("lime_concrete", right, 1.3f, -0.02f, 0.16f, 2.6f, 0.38f));
            bone.add(Kit.box("lime_concrete", door, 2.72f, -0.02f, 1.86f, 0.24f, 0.38f));
        }
        return bone;
    }

    private float zOf(int i, int t) {
        return BEGIN - (t - starts[i]) * speed;
    }

    private boolean running(int i, int t) {
        return t >= starts[i] && zOf(i, t) > END;
    }

    @Override
    public int duration() {
        return starts[starts.length - 1] + (int) Math.ceil((BEGIN - END) / speed) + 20;
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        for (int i = 0; i < kinds.length; i++) {
            if (!running(i, t)) continue;
            float z = zOf(i, t);
            if (kinds[i] == TYRES) hits.add(new Hit.Lane(-WIDE + 0.2f, z, WIDE - 0.2f, z, 0.3f, 0, 0.5f));
            else if (kinds[i] == BEAM) hits.add(new Hit.Lane(-WIDE + 0.2f, z, WIDE - 0.2f, z, 0.35f, 1.6f, 2.4f));
            else {
                // The wall either side of the door
                for (float[] span : new float[][]{{-WIDE, doors[i] - 1.05f}, {doors[i] + 1.05f, WIDE}}) {
                    if (span[1] > span[0]) hits.add(new Hit.Lane(span[0], z, span[1], z, 0.4f, 0, 2.6f));
                }
            }
        }
        return hits;
    }

    @Override
    protected void show(int t, Frame f) {
        countIn(t, f);
        float y = -sunk(t);
        f.bone(sides).at(0, y, 0);
        for (int i = 0; i < kinds.length; i++) {
            if (!running(i, t)) {
                hide(f, gates[i]);
                continue;
            }
            float z = zOf(i, t);
            float rise = 4 * (1 - smooth((t - starts[i]) / 8f)) + 4 * smooth((END + 1.5f - z) / 1.5f);
            f.bone(gates[i]).at(0, -rise, z);
            if (t == starts[i]) {
                f.sound("block.note_block.snare", 0, 1, BEGIN, 3f, kinds[i] == TYRES ? 0.7f : kinds[i] == BEAM ? 1.6f : 1.1f);
                f.particle("POOF", 0, 0.3f, BEGIN, 16, 2);
            }
            if ((t - starts[i]) % 6 == 0) f.particle("DUST_PLUME", 0, 0.1f, z + 0.4f, 6, 2.2f);
        }
        if (t == stage.warn() - 30) f.notice("Jump, duck or find the door", 0xFFD040);
        cheer(t, f);
    }

    /** Takes the obstacles one at a time, from the middle of the lane. */
    @Override
    public Coach coach(int t, Actor me) {
        for (int i = 0; i < kinds.length; i++) {
            float far = zOf(i, t) - me.pos.z;
            if (t >= starts[i] && (far < -0.6f || !running(i, t))) continue;
            boolean seen = t >= starts[i];
            float x = seen && kinds[i] == DOOR ? doors[i] : me.pos.x;
            Coach coach = Math.hypot(x - me.pos.x, me.pos.z) < 0.1 ? Coach.NONE : Coach.run(x, 0, "Line up");
            if (seen && kinds[i] == TYRES && far <= 0.5f + 3 * speed && me.air <= 0.001f) return coach.andJump();
            if (seen && kinds[i] == BEAM && far <= 0.6f + 4 * speed) return coach.andSneak();
            return coach;
        }
        return Coach.NONE;
    }

    @Override
    public int immunityTicks() {
        return 14;
    }
}
