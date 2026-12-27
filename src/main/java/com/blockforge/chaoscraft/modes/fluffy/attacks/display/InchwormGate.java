package com.blockforge.chaoscraft.modes.fluffy.attacks.display;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.fluffy.attacks.dodge.FluffyShapes;
import com.blockforge.chaoscraft.modes.fluffy.attacks.kit.FluffyYard;
import org.joml.Vector3f;

/**
 * A plush caterpillar as long as the yard inches sideways across it. Somewhere along its back it humps
 * up high enough to walk under; the little humps are too low. Find the tall one and go through.
 */
final class InchwormGate extends FluffyYard {
    private static final int PARTS = 11;
    private static final float SPACING = 1.2f;
    private static final float HALF_X = 4.6f, HALF_Z = 11;
    private static final float START = 14;

    private Bone[] body;
    private Bone head;
    private int passes, pass;
    private float pace, phase, wander;

    @Override
    protected float yard() {
        return 11;
    }

    @Override
    protected void edge(Bone bone) {
        FluffyShapes.candyFenceBox(bone, HALF_X, HALF_Z);
    }

    @Override
    public Fence fence(int t) {
        return Fence.box(0, 0, HALF_X, HALF_Z);
    }

    @Override
    protected void make() {
        passes = Math.round(stage.option("passes"));
        pace = 0.11f * stage.speed();
        pass = (int) Math.ceil(START * 2 / pace);
        wander = 0.017f * stage.speed() * stage.option("sway");
        // The tall hump is well off to one side as the first pass reaches the middle
        float arrive = stage.warn() + START / pace;
        phase = (float) (Math.PI / 2 * (stage.random.nextBoolean() ? 1 : -1)) - arrive * wander;

        body = new Bone[PARTS];
        for (int i = 0; i < PARTS; i++) {
            Bone b = body[i] = bone();
            FluffyShapes.ball(b, i % 2 == 0 ? "lime_wool" : "green_wool", 0, 0, 0, 0.78f * size);
            FluffyShapes.ball(b, "yellow_wool", 0, 0.62f * size, 0, 0.24f * size);
            for (int side = -1; side <= 1; side += 2) {
                FluffyShapes.add(b, "black_concrete", 0, -0.78f * size, side * 0.45f * size, 0.3f, 0.34f, 0.3f);
            }
        }
        head = bone();
        FluffyShapes.ball(head, "lime_wool", 0, 0, 0, 1.0f);
        for (int side = -1; side <= 1; side += 2) {
            FluffyShapes.add(head, "white_concrete", 0.92f, 0.28f, side * 0.4f, 0.16f, 0.42f, 0.42f);
            FluffyShapes.add(head, "black_concrete", 1.01f, 0.25f, side * 0.4f, 0.06f, 0.22f, 0.22f);
            head.add(Shapes.beam("black_concrete", new Vector3f(0.3f, 0.8f, side * 0.35f),
                    new Vector3f(0.9f, 1.9f, side * 0.8f), 0.14f).ghost());
            FluffyShapes.ball(head, "red_concrete", 0.95f, 2.0f, side * 0.85f, 0.26f);
        }
        FluffyShapes.add(head, "pink_concrete", 0.98f, -0.3f, 0, 0.12f, 0.16f, 0.6f);
        for (int i = 0; i < PARTS; i++) {
            int part = i;
            for (int k = 0; k < passes; k++) {
                int from = stage.warn() + k * pass;
                dangers.add(from, from + pass, t -> {
                    float y = height(part, t);
                    return new Hit.Circle(x(part), z(t), 0.8f * size, Math.max(0, y - 0.9f), y + 0.9f);
                });
            }
        }
    }

    private static float x(int part) {
        return (part - (PARTS - 1) / 2f) * SPACING;
    }

    private float z(int t) {
        int since = Math.max(0, t - stage.warn());
        int k = Math.min(passes - 1, since / pass);
        float along = START - (since - k * pass) * pace;
        return k % 2 == 0 ? along : -along;
    }

    /** Where along the body the tall hump is. */
    private float gap(int t) {
        return sin(t * wander + phase) * 2.6f;
    }

    /** Height of a segment's middle: 0.9 on the ground, 3.2 in the tall hump, 1.7 in the little one. */
    private float height(int part, int t) {
        float x = x(part);
        float tall = clamp01((2.5f * Math.min(1.2f, size) - Math.abs(x - gap(t))) / 0.5f);
        float fake = clamp01((1.9f - Math.abs(x + gap(t))) / 0.8f);
        if (Math.abs(gap(t)) < 1.6f) fake = 0;
        return 0.9f + Math.max(tall * 2.4f, fake * 0.8f);
    }

    @Override
    public int duration() {
        return stage.warn() + passes * pass + 20;
    }

    @Override
    protected void play(int t, Frame f) {
        int since = Math.max(0, t - stage.warn());
        float rise = smooth(t / 18f);
        float z = z(t);
        float away = since >= passes * pass ? smooth((since - passes * pass) / 16f) * 5 : 0;
        for (int i = 0; i < PARTS; i++) {
            float ripple = sin(t * 0.3 + i * 0.9) * 0.07f;
            f.bone(body[i]).at(x(i), height(i, t) + ripple - 4 * (1 - rise) - away, z);
        }
        f.bone(head).at(x(PARTS - 1) + 1.5f, height(PARTS - 1, t) + 0.3f - 4 * (1 - rise) - away, z)
                .rotZ(0.1 * sin(t * 0.2));
        if (t % 3 == 0 && since > 0 && since < passes * pass) {
            float g = gap(t);
            for (int side = -1; side <= 1; side += 2) f.particle("HAPPY_VILLAGER", g + side * 1.1f, 2.2f, z, 2, 0.15f);
            f.dust(0xBFFF70, g, 0.15f, z, 4, 0.5f, 1.4f);
        }
        if (t > stage.warn() && since % 14 == 0 && since < passes * pass) {
            f.sound("block.moss.step", 0, 1, z, 3f, 0.7f);
            f.sound("block.slime_block.step", gap(t), 2, z, 1.5f, 1.3f);
        }
        if (since < passes * pass && since % pass == 0 && t >= stage.warn()) {
            f.sound("entity.silverfish.ambient", 0, 2, z, 3f, 0.6f);
            if (t == stage.warn()) f.notice("Go under the TALL hump", 0x9CFF57);
        }
    }
}
