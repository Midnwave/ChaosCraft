package com.blockforge.chaoscraft.modes.bluemoon.attacks.unique;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

import static com.blockforge.chaoscraft.modes.bluemoon.attacks.display.MoonKit.*;

/**
 * Moonbows sweep the yard, solid as glass. Each is low at its ends and high in the middle: hop the
 * skirts, duck under the crown, and keep off the two shoulders between.
 */
final class Moonbow extends MoonDodge {
    private static final float YARD = 8;
    private static final float REACH = 11;

    private final Bone[] bows = new Bone[3];
    private Bone moon;
    private int count;
    private int[] sets;
    private float speed;
    private float[][] ways;

    @Override
    protected void build() {
        count = Math.round(stage.option("bows")) + (stage.stacks(stage.target) >= 2 ? 2 : 0);
        speed = 0.25f * stage.option("sweep-speed") * clamp(stage.speed(), 0.85f, 1.3f);
        int close = Math.max(Math.round(8 / speed), Math.round(stage.option("gap-ticks") / stage.speed()));
        // Long enough for one to be clear of the yard before another crosses its path
        int cross = Math.max(close, Math.round(17 / speed));
        ways = new float[count][];
        sets = new int[count];
        float heading = stage.random.nextInt(8) * PI / 4;
        for (int i = 0; i < count; i++) {
            // They come in pairs, one behind the other, before the next pair turns
            if (i > 0 && i % 2 == 0) heading += (stage.random.nextBoolean() ? 1 : -1) * PI / 4 * (1 + stage.random.nextInt(2));
            sets[i] = i == 0 ? stage.warn() : sets[i - 1] + (i % 2 == 0 ? cross : close);
            // {heading it travels, how far the crown is off centre}
            ways[i] = new float[]{heading, i == 0 ? 0 : (stage.random.nextInt(7) - 3)};
        }
        String[] colours = {"pink_stained_glass", "white_stained_glass", "light_blue_stained_glass"};
        for (int k = 0; k < bows.length; k++) {
            bows[k] = bone();
            for (int c = 0; c < 3; c++) {
                float z = (c - 1) * 0.16f;
                for (int side = -1; side <= 1; side += 2) {
                    bows[k].add(box(colours[c], side * 6.75f, 0.2f + c * 0.1f, z, 4.5f, 0.14f, 0.14f));
                    // The shoulder climbs from the skirt to the crown
                    bows[k].add(box(colours[c], side * 3.75f, 1.15f + c * 0.1f, z, 2.4f, 0.14f, 0.14f)
                            .rotZ(-side * 0.9));
                }
                bows[k].add(box(colours[c], 0, 1.9f + c * 0.14f, z, 6, 0.14f, 0.14f));
            }
            for (int side = -1; side <= 1; side += 2) {
                bows[k].add(box("purple_stained_glass", side * 3.75f, 1.1f, 0, 1.4f, 2.1f, 0.3f));
                bows[k].add(box("sea_lantern", side * 9, 0.3f, 0, 0.45f, 0.6f, 0.45f));
            }
        }
        moon = bone();
        UniqueKit.greatMoon(moon, "white_concrete", "light_gray_concrete", 1.8f * stage.size(), 2);
        rail(Fence.circle(0, 0, YARD));
    }

    @Override
    public Fence fence(int t) {
        return t < duration() - 20 ? Fence.circle(0, 0, YARD) : null;
    }

    private int leaves(int i) {
        return sets[i];
    }

    @Override
    public int duration() {
        return leaves(count - 1) + Math.round(REACH * 2 / speed) + 30;
    }

    private static Hit bar(float cx, float cz, float ax, float az, float from, float to, float low, float top) {
        return new Hit.Lane(cx + ax * from, cz + az * from, cx + ax * to, cz + az * to, 0.55f, low, top);
    }

    @Override
    protected List<Hit> hazards(int t) {
        List<Hit> hits = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            float at = (t - leaves(i)) * speed - REACH;
            if (t < leaves(i) || at > REACH) continue;
            float dx = sin(ways[i][0]), dz = cos(ways[i][0]);
            float ax = dz, az = -dx;
            float cx = dx * at + ax * ways[i][1], cz = dz * at + az * ways[i][1];
            for (int side = -1; side <= 1; side += 2) {
                hits.add(bar(cx, cz, ax, az, side * 4.8f, side * 9, 0, 0.55f));
                hits.add(bar(cx, cz, ax, az, side * 3.3f, side * 4.3f, 0, 2.3f));
            }
            hits.add(bar(cx, cz, ax, az, -2.8f, 2.8f, 1.55f, 2.6f));
        }
        return hits;
    }

    @Override
    protected void pose(int t, Frame f) {
        int slot = 0;
        for (int i = 0; i < count; i++) {
            float at = (t - leaves(i)) * speed - REACH;
            float early = leaves(i) - t;
            if (early > 24 || at > REACH || slot >= bows.length) continue;
            float dx = sin(ways[i][0]), dz = cos(ways[i][0]);
            float shown = Math.max(-REACH, at);
            float cx = dx * shown + dz * ways[i][1], cz = dz * shown - dx * ways[i][1];
            float grown = early > 0 ? smooth(1 - early / 24f) : 1;
            f.bone(bows[slot++]).at(cx, -2.6f * (1 - grown), cz).rotY(ways[i][0]);
            if (t == leaves(i)) f.sound("block.amethyst_block.resonate", cx, 2, cz, 6f, 1.2f);
            if (at > -REACH && t % 3 == 0) {
                for (int k = -2; k <= 2; k++) {
                    float x = cx + dz * k * 2.6f, z = cz - dx * k * 2.6f;
                    f.particle("END_ROD", x, Math.abs(k) <= 1 ? 2.1f : 0.35f, z, 1, 0.2f);
                }
            }
        }
        for (int i = slot; i < bows.length; i++) f.bone(bows[i]).hide();
        f.bone(moon).at(0, 9 * smooth(t / 24f), 13);
        if (t == 4) f.sound("block.amethyst_block.chime", 0, 3, 0, 6f, 0.6f);
        if (t % 4 == 0) UniqueKit.motes(f, stage.random, 8, 4);
    }
}
