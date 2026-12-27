package com.blockforge.chaoscraft.modes.freezingice.attacks.reflex;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

import static com.blockforge.chaoscraft.modes.freezingice.attacks.display.IceShapes.*;

/**
 * A driverless sleigh comes bucking down on you. Running level, it goes straight through where you
 * stand. Leaning, it will swerve that way at the last moment, so the obvious dodge can be the wrong one.
 */
final class RunawaySled extends Reflex {
    private static final float FAR = 14, PAST = 9;

    private float[] way;
    private int[] lean;
    private float[][] aim;
    private int gap;
    private float speed, swerve, radius;
    private Bone[] sleds;

    @Override
    protected float yard() {
        return 7.5f;
    }

    @Override
    protected void make() {
        int n = count("runs");
        way = new float[n];
        lean = new int[n];
        aim = new float[n][];
        for (int i = 0; i < n; i++) {
            way[i] = random(0, (float) (Math.PI * 2));
            lean[i] = i == 0 || stage.random.nextFloat() < 0.35f ? 0 : sign();
        }
        if (n > 1 && lean[1] == 0) lean[1] = sign();
        gap = paced(stage.option("gap"), 40);
        speed = fast(0.5f, 0.36f, 0.75f);
        swerve = stage.option("swerve");
        radius = clamp(1.1f * stage.size(), 0.8f, 1.45f);
        sleds = new Bone[n];
        for (int i = 0; i < n; i++) {
            Bone sled = sleds[i] = bone();
            for (int side = -1; side <= 1; side += 2) {
                box(sled, "iron_block", side * 0.75f, 0.1f, 0, 0.14f, 0.2f, 2.6f);
                beam(sled, "iron_block", side * 0.75f, 0.1f, 1.3f, side * 0.75f, 0.9f, 1.9f, 0.16f);
                box(sled, "spruce_planks", side * 0.75f, 0.45f, -0.6f, 0.16f, 0.5f, 0.16f);
                box(sled, "spruce_planks", side * 0.75f, 0.45f, 0.6f, 0.16f, 0.5f, 0.16f);
                box(sled, "red_concrete", side * 0.85f, 1.05f, -0.1f, 0.14f, 0.5f, 1.9f);
                box(sled, "gold_block", side * 0.85f, 1.34f, -0.1f, 0.18f, 0.1f, 1.95f);
            }
            box(sled, "spruce_planks", 0, 0.75f, -0.1f, 1.75f, 0.16f, 2.1f);
            box(sled, "red_concrete", 0, 1.2f, -1.1f, 1.75f, 0.85f, 0.18f);
            box(sled, "green_wool", -0.35f, 1.2f, -0.45f, 0.7f, 0.7f, 0.7f).rotY(0.3);
            box(sled, "red_wool", 0.45f, 1.1f, -0.2f, 0.55f, 0.55f, 0.55f).rotY(-0.4);
            box(sled, "brown_wool", 0.0f, 1.25f, 0.35f, 0.9f, 0.9f, 0.7f).rotY(0.2);
            box(sled, "gold_block", -0.35f, 1.58f, -0.45f, 0.12f, 0.1f, 0.75f).rotY(0.3);
        }
    }

    private int start(int i) {
        return stage.warn() + i * gap;
    }

    @Override
    public int duration() {
        return start(way.length - 1) + Math.round((FAR + PAST) / speed) + 10;
    }

    /** Where sled i is after running u blocks. */
    private float[] at(int i, float u) {
        float left = FAR - u;
        float side = lean[i] * swerve * smooth((8 - left) / 6);
        return new float[]{aim[i][0] + sin(way[i]) * left - cos(way[i]) * side,
                aim[i][1] + cos(way[i]) * left + sin(way[i]) * side};
    }

    private float run(int i, int t) {
        return (t - start(i)) * speed;
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        for (int i = 0; i < way.length; i++) {
            if (aim[i] == null || t < start(i) || run(i, t) > FAR + PAST) continue;
            float[] p = at(i, run(i, t));
            hits.add(new Hit.Circle(p[0], p[1], radius, 0, 2.2f));
        }
        return hits;
    }

    @Override
    protected void pose(int t, Frame f) {
        for (int i = 0; i < way.length; i++) {
            if (t == start(i)) {
                aim[i] = new float[]{stage.target.pos.x, stage.target.pos.z};
                replan();
                float[] p = at(i, 0);
                f.sound("block.bell.use", p[0], 1, p[1], 4f, 1.6f);
                f.sound("entity.horse.gallop", p[0], 1, p[1], 3f, 0.6f);
            }
            Frame.State state = f.bone(sleds[i]);
            if (aim[i] == null || run(i, t) > FAR + PAST) {
                state.hide();
                continue;
            }
            float u = run(i, t);
            float[] p = at(i, u), q = at(i, u + 0.4f);
            float yaw = heading(q[0] - p[0], q[1] - p[1]);
            // The sled's own +x is the side a positive lean swerves to, so it heels over that way
            float tip = lean[i] * 0.34f * smooth(u / 3);
            float hop = 0.08f * Math.abs(sin(t * 0.9));
            state.at(p[0], hop, p[1]).rotY(yaw).rotZ(-tip).scale(radius / 1.1f);
            f.prop("bell" + i, "item:bell", p[0] + sin(yaw) * 1.5f, 1.4f, p[1] + cos(yaw) * 1.5f, yaw, 1.6f);
            if (t % 2 == 0) f.particle("SNOWFLAKE", p[0] - sin(yaw), 0.2f, p[1] - cos(yaw), 6, 0.6f);
            if (t % 5 == 0) f.sound("block.note_block.chime", p[0], 1, p[1], 3f, 1.5f);
            if (lean[i] != 0 && t % 3 == 0) {
                float x = p[0] - cos(way[i]) * lean[i] * 1.2f, z = p[1] + sin(way[i]) * lean[i] * 1.2f;
                f.dust(0xFFAA33, x, 0.6f, z, 4, 0.25f, 1.5f);
            }
        }
    }
}
