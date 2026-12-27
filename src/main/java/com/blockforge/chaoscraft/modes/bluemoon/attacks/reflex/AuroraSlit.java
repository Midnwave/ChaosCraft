package com.blockforge.chaoscraft.modes.bluemoon.attacks.reflex;

import com.blockforge.chaoscraft.api.rig.*;

import static com.blockforge.chaoscraft.modes.bluemoon.attacks.display.MoonKit.*;

/**
 * Curtains of aurora slide over you from ahead and behind. Each has one slit, and the slit will not hold
 * still: stay in it, turning when it turns, until the curtain has passed.
 */
final class AuroraSlit extends Snap {
    private static final float FROM = 8, END = -4, SIDE = 6.5f, THICK = 0.55f;
    private static final int PANELS = 13;

    private static final class Curtain {
        int out, gone, way;
    }

    private Curtain[] curtains;
    private float[] slit;
    private float v, width;
    private final Bone[][] halves = new Bone[2][2];
    private Bone frame;

    @Override
    protected void build() {
        v = clamp(0.2f * stage.speed(), 0.15f, 0.34f);
        width = stage.option("slit") * clamp(stage.size(), 0.85f, 1.25f);
        float slide = clamp(stage.option("slide-speed") * stage.speed(), 0.05f, 0.21f);
        int count = Math.round(stage.option("curtains"));
        curtains = new Curtain[count];
        int flight = Math.round((FROM - END) / v);
        int rest = Math.round((-END) / v) + 8;
        int t = stage.warn();
        int ahead = stage.random.nextBoolean() ? 1 : -1;
        for (int i = 0; i < count; i++) {
            Curtain curtain = new Curtain();
            curtain.way = ahead;
            curtain.out = t;
            curtain.gone = t + flight;
            curtains[i] = curtain;
            ahead = -ahead;
            t += rest + stage.random.nextInt(8);
        }
        // Where the slit is, tick by tick: it runs to a wall or turns back when it likes
        slit = new float[duration() + 40];
        float x = stage.random.nextBoolean() ? 2.3f : -2.3f;
        float way = x > 0 ? -1 : 1;
        int turn = stage.warn() + 20 + stage.random.nextInt(20);
        for (int k = 0; k < slit.length; k++) {
            if (k >= turn) {
                way = -way;
                turn = k + 18 + stage.random.nextInt(26);
            }
            if (k >= stage.warn()) x += way * slide;
            if (Math.abs(x) > 2.4f) {
                x = Math.signum(x) * 2.4f;
                way = -way;
            }
            slit[k] = x;
        }
        for (Curtain curtain : curtains) {
            sweep(curtain.out, curtain.out, flight, null, at -> side(curtain, at, -1));
            sweep(curtain.out, curtain.out, flight, null, at -> side(curtain, at, 1));
        }
        String[] colours = {"lime_stained_glass", "cyan_stained_glass", "light_blue_stained_glass", "purple_stained_glass"};
        for (int c = 0; c < 2; c++) {
            for (int s = 0; s < 2; s++) {
                int out = s == 0 ? -1 : 1;
                halves[c][s] = bone();
                for (int k = 0; k < PANELS; k++) {
                    float px = out * (0.25f + k * 0.5f);
                    float h = 2.3f + 0.7f * sin(k * 1.3 + c * 2 + s);
                    halves[c][s].add(box(colours[(k + c) % 4], px, h / 2, sin(k * 0.9) * 0.14f, 0.52f, h, 0.14f));
                }
                halves[c][s].add(box("sea_lantern", out * 0.06f, 1.2f, 0, 0.12f, 2.4f, 0.18f));
            }
        }
        frame = bone();
        for (int side = -1; side <= 1; side += 2) {
            frame.add(box("packed_ice", side * 4.4f, 1.8f, 0, 0.5f, 3.6f, 0.5f));
            frame.add(box("sea_lantern", side * 4.4f, 3.8f, 0, 0.6f, 0.4f, 0.6f));
        }
        rail(fence(0));
    }

    private float slitAt(int t) {
        return slit[Math.max(0, Math.min(slit.length - 1, t))];
    }

    private float z(Curtain curtain, int t) {
        return curtain.way * (FROM - v * (t - curtain.out));
    }

    private Hit side(Curtain curtain, int t, int out) {
        float z = z(curtain, t);
        float edge = slitAt(t) + out * (width / 2 + THICK / 2);
        return new Hit.Lane(edge, z, out * SIDE, z, THICK, 0, 2.6f);
    }

    @Override
    public Fence fence(int t) {
        return Fence.box(0, 0, 3.4f, 0.9f);
    }

    @Override
    public int duration() {
        return curtains[curtains.length - 1].gone + 8;
    }

    @Override
    public Coach coach(int t, Actor me) {
        if (t + 40 < stage.warn()) return Coach.NONE;
        return Coach.run(slitAt(t + 1), 0, "Stay in the slit!");
    }

    @Override
    protected void play(int t, Frame f) {
        on(f, frame).at(0, -4 * (1 - smooth(t / 14f)), 0);
        for (int i = 0; i < curtains.length; i++) {
            Curtain curtain = curtains[i];
            if (t < curtain.out || t >= curtain.gone) continue;
            float z = z(curtain, t), x = slitAt(t);
            on(f, halves[i % 2][0]).at(x - width / 2, 0, z);
            on(f, halves[i % 2][1]).at(x + width / 2, 0, z);
            if (t % 3 == 0) {
                f.particle("END_ROD", x - width / 2, 1.4f, z, 2, 0.1f);
                f.particle("END_ROD", x + width / 2, 1.4f, z, 2, 0.1f);
                for (int k = -5; k <= 5; k++) f.dust(k % 2 == 0 ? 0x60FFB0 : VIOLET, k, 3.1f + sin(t * 0.2 + k) * 0.3f, z, 1, 0.1f, 1.8f);
            }
            if (t == curtain.out) f.sound("block.beacon.activate", 0, 2, z, 3, 1.3f);
        }
        if (t >= stage.warn() && t % 3 == 0) dustLine(f, SILVER, slitAt(t) - 0.25f, 0.1f, 0, slitAt(t) + 0.25f, 0.1f, 0, 3);
        if (t > 20 && Math.signum(slitAt(t + 1) - slitAt(t)) != Math.signum(slitAt(t) - slitAt(t - 1))) {
            f.sound("block.amethyst_block.chime", slitAt(t), 1.5f, 0, 3, 1.7f);
        }
    }
}
