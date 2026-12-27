package com.blockforge.chaoscraft.modes.tutorial.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

/** Athletics hurdles slide down a running lane at you. Jump each one; now and then two come close together. */
class HurdleRun extends Lesson {
    private Bone gate;
    private Bone[] hurdles;
    private int[] starts;
    private float speed, halfX, halfZ, far;

    @Override
    protected void build() {
        halfX = stage.option("lane-width") * stage.size();
        halfZ = 6.5f;
        far = halfZ + 3.5f;
        speed = Math.max(0.2f, 0.26f * stage.speed());
        int count = Math.round(stage.option("hurdles"));
        hurdles = new Bone[count];
        starts = new int[count];
        int gap = beat(stage.option("gap-ticks"), 20);
        int at = stage.warn();
        for (int i = 0; i < count; i++) {
            starts[i] = at;
            // Every third one comes hard on the heels of the one before: land and jump again
            at += i % 3 == 1 ? Math.max(15, Math.round(gap * 0.55f)) : gap + stage.random.nextInt(8);
            hurdles[i] = hurdle();
        }
        gate = bone();
        for (int side = -1; side <= 1; side += 2) {
            float x = side * (halfX + 0.8f);
            Props.striped(gate, "red_concrete", "white_concrete", new Vector3f(x, 0, far), new Vector3f(x, 3.6f, far),
                    0.5f, 6);
        }
        for (int i = 0; i < 12; i++) {
            float width = (halfX + 1.05f) * 2 / 12;
            float x = -halfX - 1.05f + (i + 0.5f) * width;
            gate.add(Props.box(i % 2 == 0 ? "black_wool" : "white_wool", x, 3.85f, far, width, 0.42f, 0.2f));
            gate.add(Props.box(i % 2 == 0 ? "white_wool" : "black_wool", x, 3.43f, far, width, 0.42f, 0.2f));
        }
        // Painted lane lines
        for (int side = -1; side <= 1; side += 2) {
            gate.add(Props.box("white_concrete", side * (halfX + 0.45f), 0.02f, 1.5f, 0.15f, 0.04f, far * 2));
        }
        rail(fence(0));
    }

    private Bone hurdle() {
        Bone bone = bone();
        for (int side = -1; side <= 1; side += 2) {
            float x = side * (halfX + 0.35f);
            bone.add(Props.box("light_gray_concrete", x, 0.07f, 0.25f, 0.28f, 0.14f, 0.85f));
            bone.add(Props.box("iron_block", x, 0.28f, 0, 0.16f, 0.5f, 0.16f));
        }
        Props.striped(bone, "red_concrete", "white_concrete", new Vector3f(-halfX - 0.35f, 0.46f, 0),
                new Vector3f(halfX + 0.35f, 0.46f, 0), 0.22f, 9);
        return bone;
    }

    @Override
    public Fence fence(int t) {
        return Fence.box(0, 0, halfX, halfZ);
    }

    private float zOf(int i, int t) {
        return far - (t - starts[i]) * speed;
    }

    private boolean running(int i, int t) {
        return t >= starts[i] && zOf(i, t) > -halfZ - 1.5f;
    }

    @Override
    public int duration() {
        return starts[starts.length - 1] + (int) Math.ceil((far + halfZ + 1.5f) / speed) + 12;
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        for (int i = 0; i < hurdles.length; i++) {
            if (running(i, t)) hits.add(new Hit.Lane(-halfX - 0.2f, zOf(i, t), halfX + 0.2f, zOf(i, t), 0.3f, 0, 0.55f));
        }
        return hits;
    }

    @Override
    protected void show(int t, Frame f) {
        float rise = smooth(t / 20f);
        f.bone(gate).at(0, -4 * (1 - rise), 0);
        for (int i = 0; i < hurdles.length; i++) {
            Frame.State state = f.bone(hurdles[i]).at(0, 0, zOf(i, t));
            if (!running(i, t)) {
                state.hide();
                continue;
            }
            if (t == starts[i]) {
                f.sound("block.note_block.snare", 0, 1, far, 2f, 0.8f);
                f.sound("block.piston.extend", 0, 1, far, 1.5f, 1.4f);
                f.particle("POOF", 0, 0.3f, far, 10, halfX / 2);
            }
            if ((t - starts[i]) % 5 == 0) f.particle("CLOUD", 0, 0.05f, zOf(i, t) + 0.3f, 3, halfX / 2);
        }
        if (t == 2) f.sound("block.note_block.pling", 0, 1, far, 2f, 0.8f);
        if (t == stage.warn() - 10) f.sound("block.note_block.pling", 0, 1, far, 2f, 1.6f);
        if (t == duration() - 10) f.sound("entity.player.levelup", 0, 1, 0, 1.5f, 1.4f);
    }

    @Override
    public int immunityTicks() {
        return 14;
    }
}
