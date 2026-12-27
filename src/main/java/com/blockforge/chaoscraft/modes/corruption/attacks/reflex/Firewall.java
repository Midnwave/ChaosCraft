package com.blockforge.chaoscraft.modes.corruption.attacks.reflex;

import com.blockforge.chaoscraft.api.rig.*;

/** Walls of burning brick roll down the yard, each with one port open, and the port will not keep still. */
public class Firewall extends Quick {
    private static final float FAR = 7, END = -6, EDGE = 7;

    private int count, length;
    private float pace, gap, drift;
    private int[] start;
    /** Where each port is as it passes the middle, and which way it slides. */
    private float[] middle, way;
    private Bone[] left, right, port;

    @Override
    protected void build() {
        count = Math.round(stage.option("walls"));
        gap = stage.option("gap-blocks") * stage.size();
        drift = Math.min(0.11f, stage.option("drift") * stage.speed());
        pace = Math.max(0.14f, Math.min(0.32f, 0.22f * stage.speed()));
        int spacing = Math.max(32, Math.round(42 / stage.speed()));
        start = new int[count];
        middle = new float[count];
        way = new float[count];
        float side = stage.random.nextBoolean() ? 1 : -1;
        for (int w = 0; w < count; w++) {
            start[w] = stage.warn() + w * spacing;
            middle[w] = side * (1.8f + stage.random.nextFloat() * 1.2f);
            way[w] = stage.random.nextBoolean() ? 1 : -1;
            side = -side;
            for (int t = start[w]; t < start[w] + travel(); t++) {
                float z = FAR - pace * (t - start[w]);
                float g = at(w, t), half = gap / 2 + 0.4f;
                plan(t, 1, new Hit.Lane(-EDGE, z, g - half, z, 0.8f, 0, FULL),
                        new Hit.Lane(g + half, z, EDGE, z, 0.8f, 0, FULL));
            }
        }
        length = start[count - 1] + travel() + 14;

        left = new Bone[count];
        right = new Bone[count];
        port = new Bone[count];
        for (int w = 0; w < count; w++) {
            left[w] = panel(w);
            right[w] = panel(w);
            port[w] = bone();
            for (int s = -1; s <= 1; s += 2) {
                port[w].add(box("verdant_froglight", s * (gap / 2 + 0.15f), 1.4f, 0, 0.3f, 2.8f, 0.6f));
            }
            port[w].add(box("lime_concrete", 0, 2.95f, 0, gap + 0.6f, 0.3f, 0.6f));
        }
        yard(Fence.box(0, 0, 6, 4));
    }

    private Bone panel(int w) {
        Bone panel = bone();
        panel.add(box(w % 2 == 0 ? "orange_stained_glass" : "red_stained_glass", 0.5f, 1.3f, 0, 1, 2.6f, 0.5f));
        for (int row = 0; row < 4; row++) {
            panel.add(box("magma_block", 0.5f, 0.12f + row * 0.84f, 0, 1, 0.24f, 0.62f));
        }
        return panel;
    }

    private int travel() {
        return (int) Math.ceil((FAR - END) / pace);
    }

    private float at(int w, int t) {
        float passes = start[w] + FAR / pace;
        return Math.max(-4.4f, Math.min(4.4f, middle[w] + way[w] * drift * (t - passes)));
    }

    @Override
    public int duration() {
        return length;
    }

    @Override
    protected void paint(int t, Frame f) {
        for (int w = 0; w < count; w++) {
            if (t < start[w] - 14 || t >= start[w] + travel()) {
                hide(f, left[w], right[w], port[w]);
                continue;
            }
            float rise = smooth((t - start[w] + 14) / 12f);
            float z = FAR - pace * Math.max(0, t - start[w]);
            float g = at(w, Math.max(t, start[w]));
            float y = -3.2f * (1 - rise);
            float l = g - gap / 2 + EDGE, r = EDGE - g - gap / 2;
            pose(f, left[w]).at(-EDGE, y, z).scale(l, 1, 1);
            pose(f, right[w]).at(g + gap / 2, y, z).scale(r, 1, 1);
            pose(f, port[w]).at(g, y, z);
            if (t % 3 == 0) {
                for (int i = 0; i < 4; i++) {
                    float x = -EDGE + (t * 1.7f + i * 3.9f) % (EDGE * 2);
                    if (Math.abs(x - g) > gap / 2) f.particle("FLAME", x, 2.7f, z, 2, 0.15f);
                }
                f.dust(0x40FF90, g, 0.15f, z, 3, gap * 0.2f, 1.4f);
            }
            if (t == start[w]) f.sound("entity.breeze.wind_burst", g, 1, z, 2f, 0.5f);
            if (t > start[w] && t % 9 == 0) f.sound("block.fire.extinguish", g, 1, z, 0.8f, 0.6f);
            if (t > start[w] && t % 14 == 0) f.sound("block.note_block.pling", g, 1, z, 1.3f, 1.9f);
        }
    }

    @Override
    public Coach coach(int t, Actor me) {
        // To where the next port will be when its wall gets here
        for (int w = 0; w < count; w++) {
            int arrives = start[w] + Math.round((FAR - me.pos.z) / pace);
            if (t > arrives + 5) continue;
            if (t < start[w] - 10) break;
            return Coach.run(at(w, Math.max(arrives, start[w])), Math.max(-2.5f, Math.min(2.5f, me.pos.z)),
                    "Through the port!");
        }
        return Coach.NONE;
    }

    @Override
    public int immunityTicks() {
        return 16;
    }
}
