package com.blockforge.chaoscraft.modes.freezingice.attacks.reflex;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

import static com.blockforge.chaoscraft.modes.freezingice.attacks.display.IceShapes.*;

/**
 * A drowned ski run comes up the slope at you. Every gate is netted right across except between its two
 * flags, and the openings zigzag from side to side, faster near the bottom.
 */
final class GhostSlalom extends Reflex {
    private static final float WIDE = 6, DEEP = 3, FAR = 13, PAST = 8;

    private float[] open;
    private int[] launch;
    private float speed, width;
    private Bone[] gates;
    private Bone arch;

    @Override
    public Fence fence(int t) {
        return Fence.box(0, 0, WIDE, DEEP);
    }

    @Override
    protected void edge(Bone bone) {
        rimBox(bone, WIDE + 0.5f, DEEP + 0.4f);
    }

    @Override
    protected void make() {
        int n = count("gates");
        width = stage.option("width");
        speed = fast(0.36f, 0.26f, 0.6f);
        int gap = paced(stage.option("gap"), 20);
        open = new float[n];
        launch = new int[n];
        float most = WIDE - width / 2;
        float x = sign() * random(Math.min(most, width / 2 + 0.7f), most);
        int at = stage.warn();
        for (int i = 0; i < n; i++) {
            open[i] = x;
            launch[i] = at;
            at += Math.max(20, Math.round(gap * lerp(1.2f, 0.95f, i / (float) Math.max(1, n - 1))));
            float step = random(2.2f, 3.8f) * (x > 0 ? -1 : 1);
            x = clamp(x + step, -most, most);
        }
        gates = new Bone[n];
        for (int i = 0; i < n; i++) {
            Bone gate = gates[i] = bone();
            float left = open[i] - width / 2, right = open[i] + width / 2;
            net(gate, -WIDE - 0.5f, left);
            net(gate, right, WIDE + 0.5f);
            for (int side = 0; side < 2; side++) {
                float px = side == 0 ? left : right;
                String flag = side == 0 ? "red_wool" : "blue_wool";
                box(gate, "spruce_fence", px, 1.4f, 0, 0.3f, 2.8f, 0.3f);
                box(gate, flag, px + (side == 0 ? -0.45f : 0.45f), 2.4f, 0, 0.8f, 0.55f, 0.1f).glow(side == 0 ? 0xFF3030 : 0x3060FF);
            }
        }
        arch = bone();
        for (int side = -1; side <= 1; side += 2) {
            box(arch, "spruce_log", side * (WIDE + 0.9f), 2.0f, 0, 0.6f, 4.0f, 0.6f);
            box(arch, "snow_block", side * (WIDE + 0.9f), 4.1f, 0, 0.9f, 0.3f, 0.9f);
        }
        beam(arch, "red_wool", -WIDE - 0.9f, 3.8f, 0, WIDE + 0.9f, 3.8f, 0, 0.3f);
    }

    /** The netting across one closed stretch of a gate. */
    private static void net(Bone gate, float from, float to) {
        float length = to - from;
        if (length < 0.2f) return;
        float middle = (from + to) / 2;
        box(gate, "orange_stained_glass", middle, 1.25f, 0, length, 1.9f, 0.1f);
        box(gate, "white_wool", middle, 2.25f, 0, length, 0.14f, 0.16f);
        box(gate, "white_wool", middle, 0.3f, 0, length, 0.14f, 0.16f);
    }

    @Override
    public int duration() {
        return launch[launch.length - 1] + Math.round((FAR + PAST) / speed) + 8;
    }

    private float z(int i, int t) {
        return FAR - (t - launch[i]) * speed;
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        for (int i = 0; i < open.length; i++) {
            float z = z(i, t);
            if (t < launch[i] || Math.abs(z) > DEEP + 0.8f) continue;
            float left = open[i] - width / 2, right = open[i] + width / 2;
            float a = -WIDE - 1;
            if (left > a + 0.1f) hits.add(new Hit.Rect((a + left) / 2, z, (left - a) / 2, 0.15f, 0, 0, 2.5f));
            float b = WIDE + 1;
            if (right < b - 0.1f) hits.add(new Hit.Rect((right + b) / 2, z, (b - right) / 2, 0.15f, 0, 0, 2.5f));
        }
        return hits;
    }

    @Override
    public Coach coach(int t, Actor me) {
        for (int i = 0; i < open.length; i++) {
            if (z(i, t) < me.pos.z - 0.6f) continue;
            return steer(me, open[i], me.pos.z, "Through the flags!");
        }
        return Coach.NONE;
    }

    @Override
    protected void pose(int t, Frame f) {
        f.bone(arch).at(0, -5 * (1 - smooth(t / 20f)), FAR + 0.5f);
        for (int i = 0; i < open.length; i++) {
            Frame.State gate = f.bone(gates[i]);
            float z = z(i, t);
            if (t < launch[i] - 14 || z < -PAST) {
                gate.hide();
                continue;
            }
            float up = smooth((t - launch[i] + 14) / 12f);
            gate.at(0, -3.2f * (1 - up), Math.min(z, FAR));
            if (t == launch[i] - 6) f.sound("block.note_block.chime", open[i], 2, FAR, 3f, i % 2 == 0 ? 1.0f : 1.4f);
            if (t >= launch[i] && t % 3 == 0) {
                f.particle("SNOWFLAKE", open[i] - width / 2, 0.2f, z, 3, 0.2f);
                f.particle("SNOWFLAKE", open[i] + width / 2, 0.2f, z, 3, 0.2f);
            }
            if (Math.abs(z) <= speed / 2) f.sound("entity.player.attack.sweep", open[i], 1.5f, z, 3f, 1.2f);
        }
        if (t % 4 == 0) f.particle("WHITE_ASH", 0, 3, 3, 30, 5);
    }
}
