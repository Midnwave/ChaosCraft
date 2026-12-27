package com.blockforge.chaoscraft.modes.devilsdream.attacks.unique;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

import static com.blockforge.chaoscraft.modes.devilsdream.attacks.display.Toys.*;

/**
 * Eyes on stalks sweep the room and burn whatever they look at. None of them can see behind itself:
 * slip round and punch each one shut.
 */
final class BlindWatchers extends Vigil {
    private static final float HALF = 0.42f;

    private Bone[] stalks, eyes, shut;
    private Tasks.WeakPoints points;
    private float[][] at;
    private float[] phase, spin;
    private int count, hits;
    private float length;

    @Override
    protected void make() {
        count = Math.min(6, count("eyes") + (fear().worst() >= 2 ? 1 : 0));
        hits = count("hits");
        length = stage.option("length") * Math.max(0.9f, Math.min(1.15f, stage.size()));
        points = new Tasks.WeakPoints();
        at = new float[count][];
        phase = new float[count];
        spin = new float[count];
        float turn = roll(0, TAU);
        float rate = Math.min(0.028f, 0.018f * stage.option("turn") * pace());
        for (int i = 0; i < count; i++) {
            at[i] = polar(turn + TAU * i / count, 7.2f);
            phase[i] = roll(0, TAU);
            spin[i] = i % 2 == 0 ? rate : -rate;
            points.add("eye" + i, at[i][0], 2.2f, at[i][1], 0.9f, hits);
        }
        stalks = bones(count);
        for (Bone stalk : stalks) {
            beam(stalk, "crimson_stem", 0, 0, 0, 0.3f, 0.8f, 0.1f, 0.45f);
            beam(stalk, "crimson_stem", 0.3f, 0.8f, 0.1f, -0.2f, 1.6f, -0.1f, 0.38f);
            beam(stalk, "crimson_stem", -0.2f, 1.6f, -0.1f, 0, 2.2f, 0, 0.3f);
            for (int i = 0; i < 4; i++) {
                float a = TAU * i / 4;
                beam(stalk, "nether_wart_block", 0, 0.2f, 0, sin(a) * 0.9f, 0.05f, cos(a) * 0.9f, 0.2f);
            }
        }
        eyes = bones(count);
        for (Bone eye : eyes) Decor.eyeball(eye, 0.75f, "orange_concrete");
        shut = bones(count);
        for (Bone lid : shut) {
            orb(lid, "red_nether_bricks", 0, 0, 0, 0.75f);
            box(lid, "black_concrete", 0, 0, -0.9f, 1.0f, 0.1f, 0.1f);
        }
    }

    @Override
    protected int window() {
        return count * (90 + hits * 12) + 220;
    }

    @Override
    protected String task() {
        return "Get behind each eye and punch it shut";
    }

    @Override
    protected float yardRadius() {
        return 12;
    }

    private float heading(int i, int t) {
        return phase[i] + spin[i] * t;
    }

    @Override
    protected List<Hit> live(int t) {
        List<Hit> cones = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            if (points.broken("eye" + i)) continue;
            float a = wrap(heading(i, t));
            cones.add(new Hit.Sector(at[i][0], at[i][1], 0.9f, length, a - HALF, a + HALF, 0, 3));
        }
        return cones;
    }

    @Override
    protected void work(int t, Frame f) {
        if (t >= stage.warn()) points.declare(f);
    }

    @Override
    public void onStrike(String id, Actor by) {
        points.strike(id, now);
    }

    @Override
    protected boolean done() {
        return points.allBroken();
    }

    @Override
    protected void succeed(Frame f) {
        super.succeed(f);
        fear().sootheAll();
    }

    @Override
    protected void blast(Frame f) {
        super.blast(f);
        fear().frightenAll(f);
    }

    @Override
    protected void scene(int t, Frame f) {
        float rise = smooth(t / 24f);
        for (int i = 0; i < count; i++) {
            float x = at[i][0];
            float z = at[i][1];
            boolean open = !points.broken("eye" + i) && !succeeded();
            float a = heading(i, t);
            put(f, stalks[i], x, -2.6f * (1 - rise), z);
            put(f, eyes[i], x, 2.5f - 3.5f * (1 - rise), z).rotY(a + PI);
            put(f, shut[i], x, 2.5f - 3.5f * (1 - rise), z).rotY(a + PI);
            hide(f, open ? shut[i] : eyes[i]);
            if (!open || t >= deadline() || t % 3 != i % 3) continue;
            boolean live = t >= stage.warn();
            int colour = live ? 0xFF9020 : 0x806040;
            for (int k = 1; k <= 8; k++) {
                float r = length * k / 8;
                for (int side = -1; side <= 1; side += 2) {
                    f.dust(colour, x + sin(a + side * HALF) * r, 0.2f, z + cos(a + side * HALF) * r, 1, 0, 1.4f);
                }
            }
            for (int k = 0; k <= 8; k++) {
                float angle = a - HALF + HALF * k / 4;
                f.dust(colour, x + sin(angle) * length, 0.2f, z + cos(angle) * length, 1, 0, 1.4f);
            }
            if (live) f.particle("FLAME", x + sin(a) * 2, 1.6f, z + cos(a) * 2, 2, 0.2f);
        }
        if (t % 45 == 20 && !succeeded()) f.sound("entity.guardian.ambient_land", 0, 3, 0, 2f, 0.5f);
    }

    @Override
    protected Coach job(int t, Actor me) {
        if (t < stage.warn() - 10) return Coach.NONE;
        int best = -1;
        float nearest = Float.MAX_VALUE;
        for (int i = 0; i < count; i++) {
            if (points.broken("eye" + i)) continue;
            float far = me.distanceXZ(at[i][0], at[i][1]);
            if (far < nearest) {
                nearest = far;
                best = i;
            }
        }
        if (best < 0) return Coach.NONE;
        float a = heading(best, t + 10) + PI;
        float x = at[best][0];
        float z = at[best][1];
        Coach go = Coach.run(x + sin(a) * 2.2f, z + cos(a) * 2.2f, "Round behind it").lookingAt(x, z);
        return me.distanceXZ(x, z) <= 3.4f ? go.striking("eye" + best) : go;
    }
}
