package com.blockforge.chaoscraft.modes.freezingice.attacks.reflex;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

import static com.blockforge.chaoscraft.modes.freezingice.attacks.display.IceShapes.*;

/**
 * A walrus the size of a boat belly-slides after you, steering as you move, until it is close enough to
 * flash its tusks. From then on it cannot turn. Step aside too early and it simply turns with you.
 */
final class TuskerCharge extends Reflex {
    private static final float FAR = 11, TURN = 0.09f;

    private float[] from;
    private float[][] pos;
    private float[] yaw;
    private int[] locked;
    private int gap;
    private float speed, lock, width;
    private Bone walrus, tusks;

    @Override
    protected float yard() {
        return 7;
    }

    @Override
    protected void make() {
        int n = count("charges");
        from = new float[n];
        pos = new float[n][];
        yaw = new float[n];
        locked = new int[n];
        for (int i = 0; i < n; i++) {
            from[i] = random(0, (float) (Math.PI * 2));
            locked[i] = -1;
        }
        speed = fast(0.32f, 0.26f, 0.45f);
        lock = stage.option("lock-range");
        gap = Math.max(paced(stage.option("gap"), 30), Math.round(19 / speed) + 6);
        width = clamp(1.05f * stage.size(), 0.8f, 1.5f);

        walrus = bone();
        orb(walrus, "brown_terracotta", 0, 1.0f, -0.6f, 1.25f);
        orb(walrus, "brown_concrete_powder", 0, 1.1f, 0.7f, 0.85f);
        box(walrus, "brown_wool", 0, 0.55f, -2.1f, 1.3f, 0.8f, 1.2f).rotY(0.2);
        for (int side = -1; side <= 1; side += 2) {
            box(walrus, "brown_wool", side * 1.3f, 0.2f, 0.1f, 1.1f, 0.24f, 0.6f).rotY(side * 0.4);
            box(walrus, "brown_wool", side * 0.6f, 0.15f, -2.8f, 0.6f, 0.2f, 0.9f).rotY(side * 0.6);
            box(walrus, "black_concrete", side * 0.34f, 1.5f, 1.48f, 0.18f, 0.18f, 0.08f);
            box(walrus, "stripped_spruce_wood", side * 0.3f, 0.95f, 1.5f, 0.55f, 0.4f, 0.3f);
            for (int k = -1; k <= 1; k++) {
                beam(walrus, "bone_block", side * 0.4f, 1.0f + k * 0.12f, 1.65f, side * 1.2f, 0.95f + k * 0.3f, 1.6f, 0.05f);
            }
        }
        box(walrus, "black_concrete", 0, 1.2f, 1.58f, 0.3f, 0.2f, 0.12f);
        tusks = bone();
        for (int side = -1; side <= 1; side += 2) {
            beam(tusks, "quartz_block", side * 0.28f, 0.85f, 1.55f, side * 0.4f, 0.15f, 2.15f, 0.2f);
            beam(tusks, "smooth_quartz", side * 0.4f, 0.15f, 2.15f, side * 0.45f, 0.05f, 2.55f, 0.12f);
        }
    }

    private int start(int i) {
        return stage.warn() + i * gap;
    }

    @Override
    public int duration() {
        return start(from.length) + 10;
    }

    /** Blocks it still slides once it can no longer turn. */
    private float rest() {
        return lock + 7;
    }

    private float[] straight(int i, int t) {
        float run = speed * (t - locked[i]);
        return new float[]{pos[i][0] + sin(yaw[i]) * run, pos[i][1] + cos(yaw[i]) * run};
    }

    private boolean sliding(int i, int t) {
        return locked[i] >= 0 && t >= locked[i] && speed * (t - locked[i]) <= rest();
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        for (int i = 0; i < from.length; i++) {
            if (!sliding(i, t)) continue;
            float[] p = straight(i, t);
            hits.add(new Hit.Lane(p[0] - sin(yaw[i]) * 0.8f, p[1] - cos(yaw[i]) * 0.8f,
                    p[0] + sin(yaw[i]) * 0.8f, p[1] + cos(yaw[i]) * 0.8f, width * 2, 0, 2.4f));
        }
        return hits;
    }

    @Override
    protected void pose(int t, Frame f) {
        Frame.State body = f.bone(walrus);
        Frame.State teeth = f.bone(tusks);
        body.hide();
        teeth.hide();
        for (int i = 0; i < from.length; i++) {
            int u = t - start(i);
            if (u < 0) continue;
            if (u == 0) {
                Actor prey = stage.target;
                pos[i] = new float[]{prey.pos.x + sin(from[i]) * FAR, prey.pos.z + cos(from[i]) * FAR};
                yaw[i] = heading(prey.pos.x - pos[i][0], prey.pos.z - pos[i][1]);
                f.sound("entity.polar_bear.warning", pos[i][0], 1, pos[i][1], 4f, 0.5f);
            }
            if (locked[i] < 0) {
                Actor prey = stage.target;
                float want = heading(prey.pos.x - pos[i][0], prey.pos.z - pos[i][1]);
                yaw[i] = wrap(yaw[i] + clamp(wrap(want - yaw[i]), -TURN, TURN));
                pos[i][0] += sin(yaw[i]) * speed;
                pos[i][1] += cos(yaw[i]) * speed;
                if (distance(pos[i][0], pos[i][1], prey.pos.x, prey.pos.z) <= lock) {
                    locked[i] = t;
                    f.sound("block.amethyst_block.chime", pos[i][0], 1.5f, pos[i][1], 4f, 1.8f);
                    f.sound("entity.goat.ram_impact", pos[i][0], 1.5f, pos[i][1], 4f, 0.6f);
                    f.particle("END_ROD", pos[i][0] + sin(yaw[i]) * 2, 0.8f, pos[i][1] + cos(yaw[i]) * 2, 14, 0.3f);
                }
                replan();
            }
            if (locked[i] >= 0 && !sliding(i, t)) continue;
            float[] p = locked[i] >= 0 ? straight(i, t) : pos[i];
            float rise = smooth(u / 8f);
            float roll = 0.08f * sin(t * 0.5);
            body.at(p[0], -2.5f * (1 - rise), p[1]).rotY(yaw[i]).rotZ(roll).scale(width / 1.05f);
            teeth.at(p[0], -2.5f * (1 - rise), p[1]).rotY(yaw[i]).rotZ(roll).scale(width / 1.05f);
            if (t % 2 == 0) f.particle("SNOWFLAKE", p[0] - sin(yaw[i]) * 2, 0.3f, p[1] - cos(yaw[i]) * 2, 10, 0.8f);
            if (t % 6 == 0) f.sound("block.snow.break", p[0], 0.5f, p[1], 3f, 0.5f);
            if (locked[i] >= 0) {
                float[] end = {pos[i][0] + sin(yaw[i]) * rest(), pos[i][1] + cos(yaw[i]) * rest()};
                f.warn(new Hit.Lane(p[0], p[1], end[0], end[1], width * 2, 0, 2.4f), 0x66CCFF);
                if (t == locked[i] + 6) f.sound("entity.hoglin.angry", p[0], 1, p[1], 3f, 0.7f);
            } else if (t % 4 == 0) {
                f.dust(0xFFDD66, p[0] + sin(yaw[i]) * 2.6f, 0.4f, p[1] + cos(yaw[i]) * 2.6f, 3, 0.2f, 1.2f);
            }
        }
    }
}
