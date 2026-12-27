package com.blockforge.chaoscraft.modes.tutorial.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

/**
 * The front of a little schoolhouse topples onto your square of floor. It has one open window: find
 * where the window will land and stand there. The next wall falls from another side.
 */
class FallingWall extends Lesson {
    private static final float HALF = 3.2f;
    private static final float REACH = 5f;
    private static final float WIDE = 4.2f;
    private static final float TALL = 8.6f;

    private Bone[] walls;
    private Bone patch;
    private int count, gap;
    private float window;
    private int[] sides;
    private float[][] holes;

    @Override
    protected void build() {
        count = Math.round(stage.option("walls"));
        window = stage.option("window-size") * stage.size();
        gap = beat(stage.option("fall-ticks"), 44);
        walls = new Bone[count];
        sides = new int[count];
        holes = new float[count][];
        int side = 0;
        for (int w = 0; w < count; w++) {
            if (w > 0) side = (side + (stage.random.nextBoolean() ? 1 : 3)) % 4;
            sides[w] = side;
            // The window's place in the wall is settled now, inside the yard wherever it falls
            float u = (stage.random.nextBoolean() ? 1 : -1) * (1.4f + stage.random.nextFloat() * 0.7f);
            float v = REACH + (stage.random.nextFloat() * 3 - 1.5f);
            holes[w] = new float[]{u, v};
            walls[w] = wall(u, v);
        }
        patch = bone();
        patch.add(Props.box("lime_stained_glass", 0, 0.04f, 0, window, 0.06f, window));
        rail(fence(0));
    }

    /** Built standing on its base line: x across, y up. */
    private Bone wall(float u, float v) {
        Bone bone = bone();
        float half = window / 2;
        panel(bone, "bricks", -WIDE, u - half, 0, TALL);
        panel(bone, "bricks", u + half, WIDE, 0, TALL);
        panel(bone, "bricks", u - half, u + half, 0, v - half);
        panel(bone, "bricks", u - half, u + half, v + half, TALL);
        for (int side = -1; side <= 1; side += 2) {
            bone.add(Props.box("white_concrete", u + side * half, v, 0, 0.24f, window + 0.24f, 0.5f));
            bone.add(Props.box("white_concrete", u, v + side * half, 0, window + 0.24f, 0.24f, 0.5f));
            bone.add(Props.box("green_concrete", u + side * (half + 0.5f), v, 0.05f, 0.6f, window, 0.36f));
            bone.add(Props.box("stripped_spruce_log", side * WIDE, TALL / 2, 0, 0.4f, TALL, 0.5f));
            // Roof edges up to the bell
            bone.add(Props.beam("dark_oak_planks", side * (WIDE + 0.3f), TALL, 0, 0, TALL + 2.2f, 0, 0.5f));
        }
        bone.add(Props.box("stripped_spruce_log[axis=x]", 0, TALL, 0, WIDE * 2, 0.35f, 0.5f));
        bone.add(Props.box("gold_block", 0, TALL + 0.9f, 0, 0.7f, 0.8f, 0.4f));
        return bone;
    }

    private static void panel(Bone bone, String block, float x1, float x2, float y1, float y2) {
        if (x2 - x1 < 0.05f || y2 - y1 < 0.05f) return;
        bone.add(Props.box(block, (x1 + x2) / 2, (y1 + y2) / 2, 0, x2 - x1, y2 - y1, 0.3f));
    }

    @Override
    public Fence fence(int t) {
        return Fence.box(0, 0, HALF, HALF);
    }

    private int impact(int w) {
        return stage.warn() + 8 + w * gap;
    }

    @Override
    public int duration() {
        return impact(count - 1) + 30;
    }

    private static float yaw(int side) {
        return (float) (Math.PI / 2 * side);
    }

    /** The floor under a part of wall w, between u1..u2 across and v1..v2 up. */
    private Hit.Rect floor(int w, float u1, float u2, float v1, float v2) {
        float a = yaw(sides[w]);
        float out = REACH - (v1 + v2) / 2;
        float across = (u1 + u2) / 2;
        return new Hit.Rect(sin(a) * out + cos(a) * across, cos(a) * out - sin(a) * across,
                (u2 - u1) / 2, (v2 - v1) / 2, a, 0, 3);
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        for (int w = 0; w < count; w++) {
            if (t < impact(w) || t >= impact(w) + 3) continue;
            float u = holes[w][0];
            float v = holes[w][1];
            float half = window / 2;
            hits.add(floor(w, -WIDE, u - half, 0, TALL));
            hits.add(floor(w, u + half, WIDE, 0, TALL));
            hits.add(floor(w, u - half, u + half, 0, v - half));
            hits.add(floor(w, u - half, u + half, v + half, TALL));
        }
        return hits;
    }

    @Override
    protected void show(int t, Frame f) {
        int current = 0;
        while (current < count - 1 && t >= impact(current) + 10) current++;
        for (int w = 0; w < count; w++) {
            int hit = impact(w);
            int appears = w == 0 ? 0 : hit - gap + 12;
            float a = yaw(sides[w]);
            float x = sin(a) * REACH;
            float z = cos(a) * REACH;
            Frame.State state = f.bone(walls[w]);
            if (t < appears || t >= hit + 14) {
                state.hide();
                continue;
            }
            float rise = smooth((t - appears) / 14f);
            float fall = clamp01((t - (hit - 16)) / 16f);
            // It creaks and nods before it goes
            float tilt = fall > 0 ? fall * fall * (float) (Math.PI / 2) : Math.max(0, sin(t * 0.35)) * 0.04f;
            float sink = smooth((t - hit - 6) / 8f);
            state.at(x, -(TALL + 3) * (1 - rise) - sink * 0.5f, z).rotY(a).rotX(-tilt);
            if (t == appears) f.sound("block.wood.place", x, 1, z, 3f, 0.5f);
            if (t == hit - 34) f.sound("block.wood.break", x, 4, z, 3f, 0.5f);
            if (t == hit - 16) f.sound("block.wood.fall", x, 6, z, 3f, 0.5f);
            if (t == hit) {
                f.sound("entity.generic.explode", 0, 0, 0, 1.5f, 0.8f);
                f.sound("block.bell.use", 0, 0, 0, 2f, 0.8f);
                f.particle("CLOUD", 0, 0.3f, 0, 60, 3);
                f.particle("POOF", x * 0.4f, 0.5f, z * 0.4f, 30, 2.5f);
            }
        }
        int hit = impact(current);
        if (t >= hit - gap + 24 && t < hit) {
            Hit.Rect safe = floor(current, holes[current][0] - window / 2, holes[current][0] + window / 2,
                    holes[current][1] - window / 2, holes[current][1] + window / 2);
            f.bone(patch).at(safe.x(), 0, safe.z()).rotY(safe.yaw());
            if (t % 6 == 0) f.dust(0x60FF60, safe.x(), 0.3f, safe.z(), 6, window / 3, 1.3f);
        } else {
            hide(f, patch);
        }
        if (t == duration() - 16) f.sound("entity.player.levelup", 0, 1, 0, 1.5f, 1.4f);
    }

    @Override
    public int immunityTicks() {
        return 25;
    }
}
