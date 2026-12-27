package com.blockforge.chaoscraft.modes.freezingice.attacks.reflex;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import static com.blockforge.chaoscraft.modes.freezingice.attacks.display.IceShapes.*;

/**
 * A timber slide breaks loose. Frozen logs come down the ice one after another: the ones rolling on the
 * floor must be jumped, the ones that have left the ground come through at head height.
 */
final class FrozenTimber extends Reflex {
    private static final float FAR = 11, HALF = 7.5f;

    private Bone[] logs;
    private boolean[] high;
    private float way, speed;
    private int gap;
    private Bone chute;

    @Override
    protected float yard() {
        return 6;
    }

    @Override
    protected void make() {
        int n = count("logs"), flying = Math.min(count("high"), n - 1);
        high = new boolean[n];
        List<Integer> places = new ArrayList<>();
        for (int i = 1; i < n; i++) places.add(i);
        Collections.shuffle(places, stage.random);
        for (int i = 0; i < flying; i++) high[places.get(i)] = true;
        way = random(-0.4f, 0.4f);
        speed = fast(0.42f, 0.32f, 0.7f);
        gap = paced(stage.option("gap"), 18);
        logs = new Bone[n];
        for (int i = 0; i < n; i++) {
            Bone log = logs[i] = bone();
            box(log, "spruce_log[axis=x]", 0, 0, 0, 14, 0.66f, 0.66f);
            box(log, "spruce_log[axis=x]", 0, 0, 0, 13.8f, 0.64f, 0.64f).rotX(Math.PI / 4);
            for (int k = -2; k <= 2; k++) {
                box(log, "packed_ice", k * 2.7f + (i % 3) * 0.3f, 0, 0, 0.5f, 0.76f, 0.76f).rotX(k * 0.5);
                box(log, "snow_block", k * 2.7f + 1.2f, 0.3f, 0, 0.9f, 0.16f, 0.4f);
            }
            for (int side = -1; side <= 1; side += 2) {
                box(log, "stripped_spruce_log[axis=x]", side * 7.05f, 0, 0, 0.14f, 0.6f, 0.6f);
            }
        }
        chute = bone();
        float x = sin(way) * FAR, z = cos(way) * FAR, px = cos(way), pz = -sin(way);
        for (int side = -1; side <= 1; side += 2) {
            float bx = x + px * side * HALF, bz = z + pz * side * HALF;
            box(chute, "spruce_log", bx, 1.7f, bz, 0.7f, 3.4f, 0.7f);
            beam(chute, "spruce_planks", bx, 3.2f, bz, bx + sin(way) * 2.6f, 4.2f, bz + cos(way) * 2.6f, 0.4f);
        }
        beam(chute, "spruce_planks", x + px * HALF, 3.3f, z + pz * HALF, x - px * HALF, 3.3f, z - pz * HALF, 0.35f);
    }

    private int launch(int i) {
        return stage.warn() + i * gap;
    }

    @Override
    public int duration() {
        return launch(logs.length - 1) + Math.round((FAR + 8) / speed) + 8;
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        float px = cos(way) * HALF, pz = -sin(way) * HALF;
        for (int i = 0; i < logs.length; i++) {
            float s = FAR - (t - launch(i)) * speed;
            if (t < launch(i) || Math.abs(s) > 7.5f) continue;
            float x = sin(way) * s, z = cos(way) * s;
            hits.add(new Hit.Lane(x - px, z - pz, x + px, z + pz, 0.4f, high[i] ? 1.55f : 0, high[i] ? 2.6f : 0.6f));
        }
        return hits;
    }

    @Override
    protected void pose(int t, Frame f) {
        f.bone(chute).at(0, -4.5f * (1 - smooth(t / 20f)), 0);
        for (int i = 0; i < logs.length; i++) {
            Frame.State state = f.bone(logs[i]);
            int u = t - launch(i);
            float s = FAR - Math.max(0, u) * speed;
            if (u < -16 || s < -8.5f) {
                state.hide();
                continue;
            }
            float x = sin(way) * s, z = cos(way) * s;
            float y = high[i] ? 2.05f : 0.42f;
            if (u < 0) y += (high[i] ? 1.2f : 0.3f) * -u / 16f;
            state.at(x, y, z).rotY(way).rotX(-(FAR - s) / 0.42f);
            if (u == -14) f.sound(high[i] ? "entity.phantom.flap" : "block.wood.place", x, y, z, 3f, high[i] ? 0.6f : 0.5f);
            if (u == 0) f.sound("block.wood.break", x, y, z, 3f, 0.5f);
            if (u > 0 && u % 6 == 0) f.sound(high[i] ? "entity.player.attack.sweep" : "block.wood.step",
                    x, y, z, 2f, 0.6f);
            if (u >= 0 && t % 2 == 0) {
                for (int k = -1; k <= 1; k++) {
                    f.particle(high[i] ? "CLOUD" : "SNOWFLAKE", x + cos(way) * k * 3, high[i] ? 1.9f : 0.2f,
                            z - sin(way) * k * 3, 3, 0.3f);
                }
            }
        }
    }
}
