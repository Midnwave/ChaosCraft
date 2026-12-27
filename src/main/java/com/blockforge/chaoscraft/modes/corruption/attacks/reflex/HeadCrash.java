package com.blockforge.chaoscraft.modes.corruption.attacks.reflex;

import com.blockforge.chaoscraft.api.rig.*;

/**
 * A drive's read arm seeks back and forth over you at head height: duck as it passes, stand again,
 * and get off the sector that goes bad under your feet afterwards.
 */
public class HeadCrash extends Quick {
    private static final float HUB = 10, REACH = 14, PARK = 0.74f;

    private int seeks, length;
    private float[] angle;
    private boolean[] live;
    /** The tick each bad sector is picked, and the tick it goes off. */
    private int[] mark, burn;
    private float[][] bad;
    private float radius;
    private Bone hub, arm;
    private Bone[] sectors;

    @Override
    protected void build() {
        seeks = Math.round(stage.option("seeks"));
        int stutter = Math.round(stage.option("stutter-ticks"));
        radius = stage.option("burn-radius") * stage.size();
        float rate = Math.max(0.03f, Math.min(0.065f, 0.05f * stage.speed()));
        mark = new int[seeks];
        burn = new int[seeks];
        bad = new float[seeks][];
        int most = stage.warn() + 16 + seeks * ((int) (PARK * 2 / rate) + stutter + 90);
        angle = new float[most];
        live = new boolean[most];
        float side = stage.random.nextBoolean() ? 1 : -1;
        float a = side * PARK;
        int t = 0;
        while (t < stage.warn() + 4) angle[t++] = a;
        for (int k = 0; k < seeks; k++) {
            // A twitch that never gets as far as you
            if (k > 0 && stage.random.nextBoolean()) {
                for (int i = 0; i < 8; i++) angle[t++] = side * (PARK - 0.11f * sin(Math.PI * i / 8));
            }
            float stop = (stage.random.nextFloat() - 0.5f) * 0.36f;
            int held = 0;
            while (a * side > -PARK) {
                if (held < stutter && a * side <= stop * side) held++;
                else a -= side * rate;
                angle[t] = a;
                live[t] = Math.abs(a) < 0.68f;
                t++;
            }
            mark[k] = t - 12;
            burn[k] = mark[k] + notice();
            while (t < burn[k] + 8) angle[t++] = a;
            side = -side;
        }
        length = t + 12;
        for (int i = t; i < angle.length; i++) angle[i] = a;
        float width = stage.size();
        for (int i = 0; i < t; i++) {
            if (!live[i]) continue;
            float[] base = place(angle[i], 2), tip = place(angle[i], REACH);
            plan(i, 1, new Hit.Lane(base[0], base[1], tip[0], tip[1], width, HEAD, ROOF));
        }

        hub = bone();
        for (int i = 0; i < 3; i++) {
            hub.add(box(i == 1 ? "black_concrete" : "iron_block", 0, 0.4f + i * 0.8f, 0, 1.8f - i * 0.4f, 0.8f, 1.8f - i * 0.4f)
                    .rotY(i * 0.6));
        }
        for (int i = 0; i < 26; i++) {
            float b = -1.1f + 2.2f * i / 25;
            for (float r : new float[]{5.5f, 12.4f}) {
                hub.add(box(r < 6 ? "cyan_stained_glass" : "purple_stained_glass", sin(b) * r, 0.04f, -cos(b) * r,
                        r * 0.09f, 0.05f, 0.14f).rotY(b));
            }
        }
        arm = bone();
        arm.add(beam("iron_block", 0, 2.1f, 0.5f, 0, 2.1f, 11.6f, 0.42f));
        arm.add(beam("red_concrete", 0, 1.8f, 2, 0, 1.8f, 11.6f, 0.16f));
        for (int i = 1; i < 6; i++) arm.add(box("black_concrete", 0, 2.1f, i * 1.9f, 0.56f, 0.56f, 0.3f));
        arm.add(box("black_concrete", 0, 1.98f, 12.4f, 1f, 0.6f, 1.5f));
        arm.add(box("redstone_block", 0, 1.6f, 12.7f, 0.4f, 0.2f, 0.7f));
        arm.add(box("iron_block", 0, 2.1f, -1.3f, 1.2f, 0.5f, 1.4f));
        sectors = new Bone[2];
        for (int i = 0; i < 2; i++) {
            sectors[i] = bone();
            for (int k = 0; k < 9; k++) {
                sectors[i].add(box((k & 1) == 0 ? "magenta_concrete" : "black_concrete", (k % 3 - 1) * 0.55f, 0.07f,
                        (k / 3 - 1) * 0.55f, 0.53f, 0.12f, 0.53f));
            }
        }
        yard(Fence.box(0, 0, 4.2f, 3.2f));
    }

    private float[] place(float a, float far) {
        return new float[]{sin(a) * far, HUB - cos(a) * far};
    }

    @Override
    public int duration() {
        return length;
    }

    @Override
    protected void paint(int t, Frame f) {
        int i = Math.min(angle.length - 1, t);
        float rise = smooth(t / 14f);
        pose(f, hub).at(0, -4 * (1 - rise), HUB);
        pose(f, arm).at(0, -3 * (1 - rise), HUB).rotY(Math.PI - angle[i]);
        for (int k = 0; k < seeks; k++) {
            if (t == mark[k]) {
                bad[k] = new float[]{px(), pz()};
                plan(burn[k], 4, new Hit.Circle(bad[k][0], bad[k][1], radius, 0, FULL));
                f.sound("block.respawn_anchor.charge", bad[k][0], 0.5f, bad[k][1], 1.5f, 1.4f);
            }
            if (t == burn[k]) {
                burst(f, bad[k][0], bad[k][1]);
            }
        }
        for (Bone sector : sectors) f.bone(sector).hide();
        for (int k = 0; k < seeks; k++) {
            if (bad[k] == null || t < mark[k] || t >= burn[k] + 6) continue;
            float s = radius / 0.85f;
            pose(f, sectors[k % 2]).at(bad[k][0], 0, bad[k][1]).scale(s, t >= burn[k] ? 14 : 1, s);
        }
        boolean moving = t > 0 && angle[i] != angle[i - 1];
        if (live[i]) {
            float[] tip = place(angle[i], 12.4f);
            if (t % 2 == 0) f.particle("ELECTRIC_SPARK", tip[0], 1.6f, tip[1], 5, 0.25f);
            if (t % 5 == 0) f.sound("block.note_block.hat", tip[0], 2, tip[1], 1.2f, 0.7f);
        }
        if (moving && !(i > 1 && angle[i - 1] != angle[i - 2])) f.sound("block.grindstone.use", 0, 2, HUB, 2f, 1.5f);
    }

    private static void burst(Frame f, float x, float z) {
        f.particle("EXPLOSION", x, 0.5f, z, 2, 0.4f);
        f.particle("REVERSE_PORTAL", x, 0.8f, z, 30, 0.6f);
        f.sound("entity.generic.explode", x, 0.5f, z, 1.2f, 1.3f);
    }

    @Override
    public int immunityTicks() {
        return 14;
    }
}
