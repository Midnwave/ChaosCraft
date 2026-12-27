package com.blockforge.chaoscraft.modes.devilsdream.attacks.reflex;

import com.blockforge.chaoscraft.api.rig.*;

import static com.blockforge.chaoscraft.modes.devilsdream.attacks.display.Toys.*;

/**
 * A ring of teeth as wide as the yard closes like a mouth, over and over. Each has one gap in it: get
 * to the gap and let the jaw pass you by.
 */
final class TeethRing extends ReflexHunt {
    private static final int TEETH = 26;
    private static final float START = 8.5f, BAND = 1.0f;

    private Bone[] teeth, gums;
    private int rings, close, first;
    private float width, cx, cz, gapAt, way;

    @Override
    protected void build() {
        rings = count("rings");
        close = span(stage.option("close-ticks"), 30);
        first = Math.max(2, stage.warn() - close / 2);
        width = (float) Math.toRadians(stage.option("gap-degrees"));
        teeth = bones(TEETH);
        gums = bones(TEETH);
        for (int i = 0; i < TEETH; i++) {
            box(teeth[i], "bone_block", 0, 0.85f, 0, 0.5f, 1.1f, 0.5f);
            box(teeth[i], "smooth_quartz", 0, 1.65f, -0.05f, 0.3f, 0.6f, 0.3f);
            box(gums[i], "red_nether_bricks", 0, 0.2f, 0, 0.7f, 0.4f, 1);
        }
        hold(Fence.circle(0, 0, 9));
    }

    @Override
    public int duration() {
        return first + rings * close + 14;
    }

    private void open(int t, int n) {
        Actor prey = victim(n);
        float[] offset = polar(roll(0, TAU), roll(2, 3.2f));
        float[] spot = within(prey.pos.x + offset[0], prey.pos.z + offset[1], 6);
        cx = spot[0];
        cz = spot[1];
        // The gap is always somewhere across the ring from you
        gapAt = bearing(cx, cz, prey.pos.x, prey.pos.z) + PI + roll(-1.7f, 1.7f);
        way = stage.random.nextBoolean() ? 1 : -1;
        float twist = stage.option("twist") * 0.011f * way;
        for (int k = 0; k < close; k++) {
            threats.addUnmarked(jaw(radius(k), gapAt + twist * k), t + k, 1);
        }
    }

    private float radius(int since) {
        return START * (1 - since / (float) close) + 0.2f;
    }

    private Hit.Sector jaw(float r, float gap) {
        return new Hit.Sector(cx, cz, r - BAND / 2, r + BAND / 2, gap + width / 2, gap - width / 2 + TAU, -1, 3);
    }

    @Override
    protected void step(int t, Frame f) {
        int n = (t - first) / close;
        int since = t - first - n * close;
        boolean going = t >= first && n < rings;
        if (going && since == 0) {
            open(t, n);
            f.sound("entity.wither.shoot", cx, 2, cz, 4, 0.5f);
            f.sound("block.bone_block.break", cx, 1, cz, 5, 0.6f);
        }
        if (!going) {
            hide(f, teeth);
            hide(f, gums);
            return;
        }
        float gap = gapAt + stage.option("twist") * 0.011f * way * since;
        float r = radius(since);
        float up = smooth(since / 8f);
        float length = (TAU - width) / TEETH;
        for (int i = 0; i < TEETH; i++) {
            float a = gap + width / 2 + (i + 0.5f) * length;
            float x = cx + sin(a) * r, z = cz + cos(a) * r;
            float big = (i % 2 == 0 ? 1.0f : 0.75f) * clamp01(0.35f + r / 4);
            put(f, teeth[i], x, -2 * (1 - up), z).rotY(a).scale(1, big, 1);
            put(f, gums[i], x, -0.5f * (1 - up), z).rotY(a + PI / 2).scale(1, 1, Math.max(0.3f, length * r * 1.1f));
        }
        // The two ends of the gum stand out, so the way through reads at a glance
        if (t % 3 == 0) {
            for (int side = -1; side <= 1; side += 2) {
                float a = gap + side * width / 2;
                f.dust(0x40FF80, cx + sin(a) * r, 0.6f, cz + cos(a) * r, 6, 0.15f, 1.5f);
            }
        }
        if (t % 5 == 0) outline(t - t % 4, f, jaw(radius(Math.min(close - 1, since + 8)), gap), 0xE03030);
        if (since == close * 3 / 4) f.sound("entity.fox.bite", cx, 1, cz, 4, 0.5f);
        if (since == close - 2) {
            f.sound("entity.evoker_fangs.attack", cx, 1, cz, 5, 0.6f);
            f.particle("CRIT", cx, 0.8f, cz, 30, 0.6f);
        }
        if (t == first) f.notice("Get through the gap in the jaws", 0xFFF0D0);
    }

    @Override
    public int immunityTicks() {
        return 16;
    }
}
