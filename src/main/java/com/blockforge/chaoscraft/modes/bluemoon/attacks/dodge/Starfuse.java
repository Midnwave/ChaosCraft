package com.blockforge.chaoscraft.modes.bluemoon.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

/**
 * Nine star crystals joined by one long fuse. A spark races along it and each crystal blows as the
 * spark arrives. Follow the fuse with your eyes, and go where it has already been. The second time,
 * two sparks start from both ends.
 */
final class Starfuse extends ZoneScript {
    private static final int CRYSTALS = 9;
    private static final float YARD = 8;

    private final Bone[] crystals = new Bone[CRYSTALS];
    private final Bone[] marks = new Bone[CRYSTALS];
    private final Bone[] fuses = new Bone[CRYSTALS - 1];
    private final Bone[] sparks = new Bone[2];
    private int rounds, step, cycle;
    private float[][][] spot;
    private int[][] order;
    private boolean[] aimed;

    @Override
    protected void build() {
        rounds = Math.round(stage.option("rounds"));
        step = Math.max(7, Math.round(stage.option("spark-ticks") / stage.speed()));
        cycle = stage.warn() + (CRYSTALS - 1) * step + 14;
        spot = new float[rounds][CRYSTALS][2];
        order = new int[rounds][];
        aimed = new boolean[rounds];
        for (int r = 0; r < rounds; r++) {
            float turn = stage.random.nextFloat() * Lunar.TAU;
            for (int i = 1; i < CRYSTALS; i++) {
                float a = turn + Lunar.TAU * (i - 1) / 8;
                float far = i % 2 == 0 ? 5.6f : 3.3f;
                spot[r][i][0] = sin(a) * far;
                spot[r][i][1] = cos(a) * far;
            }
            order[r] = route(spot[r]);
        }
        float s = stage.size();
        for (int i = 0; i < CRYSTALS; i++) {
            crystals[i] = bone();
            crystals[i].add(Lunar.box("amethyst_block", 0, 0.5f, 0, 0.7f, 1f, 0.7f).rotY(0.7));
            crystals[i].add(Lunar.box("light_blue_stained_glass", 0.3f, 0.9f, 0, 0.3f, 1.2f, 0.3f).rotZ(-0.45));
            crystals[i].add(Lunar.box("light_blue_stained_glass", -0.3f, 0.8f, 0.1f, 0.3f, 1f, 0.3f).rotZ(0.5));
            crystals[i].add(Lunar.box("purple_stained_glass", 0, 0.8f, -0.3f, 0.3f, 1f, 0.3f).rotX(-0.5));
            Lunar.star(crystals[i], "sea_lantern", 0, 1.8f, 0, 0.45f);
            marks[i] = bone();
            Lunar.floorRing(marks[i], "purple_concrete", 2.3f * s, 20);
        }
        for (int i = 0; i < fuses.length; i++) fuses[i] = Lunar.link(bone(), "iron_chain[axis=z]", 0.7f);
        for (int i = 0; i < sparks.length; i++) {
            sparks[i] = bone();
            Lunar.star(sparks[i], "ochre_froglight", 0, 0, 0, 0.6f);
        }
        rail(fence(0));
    }

    /** A fuse that wanders from star to near star, with the middle one a few steps along. */
    private int[] route(float[][] at) {
        int[] route = new int[CRYSTALS];
        boolean[] used = new boolean[CRYSTALS];
        used[0] = true;
        int current = 1 + stage.random.nextInt(CRYSTALS - 1);
        int middle = 2 + stage.random.nextInt(2);
        for (int k = 0; k < CRYSTALS; k++) {
            if (k == middle) {
                route[k] = 0;
                continue;
            }
            route[k] = current;
            used[current] = true;
            int best = -1;
            double score = Double.MAX_VALUE;
            for (int i = 1; i < CRYSTALS; i++) {
                if (used[i]) continue;
                double d = Math.hypot(at[i][0] - at[current][0], at[i][1] - at[current][1]) + stage.random.nextFloat() * 3;
                if (d < score) {
                    score = d;
                    best = i;
                }
            }
            if (best >= 0) current = best;
        }
        return route;
    }

    @Override
    public Fence fence(int t) {
        return Fence.circle(0, 0, YARD);
    }

    @Override
    public int duration() {
        return rounds * cycle + 8;
    }

    private boolean split(int round) {
        return round % 2 == 1;
    }

    /** The tick the crystal at a place along the fuse blows. */
    private int blows(int round, int place) {
        int along = split(round) ? Math.min(place, CRYSTALS - 1 - place) : place;
        return round * cycle + stage.warn() + along * step * (split(round) ? 2 : 1);
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        for (int r = 0; r < rounds; r++) {
            if (!aimed[r]) continue;
            for (int place = 0; place < CRYSTALS; place++) {
                int at = blows(r, place);
                if (t < at || t > at + 3) continue;
                float[] p = spot[r][order[r][place]];
                hits.add(new Hit.Circle(p[0], p[1], 2.3f * stage.size(), 0, 3));
            }
        }
        return hits;
    }

    @Override
    protected void show(int t, Frame f) {
        int r = Math.min(rounds - 1, t / cycle);
        if (t == r * cycle && !aimed[r]) {
            float px = stage.target.pos.x, pz = stage.target.pos.z;
            for (float[] p : spot[r]) {
                p[0] += px;
                p[1] += pz;
            }
            aimed[r] = true;
            replan();
            f.sound("block.amethyst_block.place", px, 1, pz, 3f, 0.6f);
        }
        float grow = smooth((t - r * cycle) / 10f);
        for (int place = 0; place < CRYSTALS; place++) {
            int i = order[r][place];
            float[] p = spot[r][i];
            int at = blows(r, place);
            Frame.State crystal = f.bone(crystals[i]);
            Frame.State mark = f.bone(marks[i]);
            if (t > at) {
                crystal.hide();
                mark.hide();
            } else {
                boolean next = at - t < 14;
                float shake = next ? 0.08f * sin(t * 2.2) : 0;
                crystal.at(p[0] + shake, 0, p[1]).scale(grow * (next ? 1.2f : 1));
                if (next) mark.at(p[0], 0, p[1]);
                else mark.hide();
            }
            if (t == at) {
                Lunar.impact(f, p[0], p[1], 2f);
                f.sound("block.amethyst_block.break", p[0], 1, p[1], 3f, 0.5f);
                f.particle("END_ROD", p[0], 1, p[1], 20, 1.3f);
            }
            if (place == CRYSTALS - 1) continue;
            float[] q = spot[r][order[r][place + 1]];
            Frame.State fuse = f.bone(fuses[place]);
            // A stretch of fuse is gone once a spark has run along it
            boolean burnt = t >= Math.max(at, blows(r, place + 1));
            if (burnt || grow < 0.5f) fuse.hide();
            else Lunar.stretch(fuse, p[0], 0.3f, p[1], q[0], 0.3f, q[1]);
        }
        for (int k = 0; k < 2; k++) {
            Frame.State spark = f.bone(sparks[k]);
            boolean used = k == 0 || split(r);
            int since = t - r * cycle - stage.warn();
            int leg = step * (split(r) ? 2 : 1);
            int legs = split(r) ? CRYSTALS / 2 : CRYSTALS - 1;
            if (!used || since >= legs * leg) {
                spark.hide();
                continue;
            }
            int place = since < 0 ? 0 : since / leg;
            float u = since < 0 ? 0 : (since % leg) / (float) leg;
            int a = k == 0 ? place : CRYSTALS - 1 - place, b = k == 0 ? place + 1 : CRYSTALS - 2 - place;
            float[] p = spot[r][order[r][a]], q = spot[r][order[r][b]];
            float x = lerp(p[0], q[0], u), z = lerp(p[1], q[1], u);
            spark.at(x, since < 0 ? 2.4f : 0.5f, z).rotY(t * 0.6).scale(grow);
            f.particle("FIREWORK", x, 0.5f, z, 2, 0.1f);
        }
        if (t >= r * cycle + stage.warn() && (t - r * cycle - stage.warn()) % step == step / 2) {
            f.sound("entity.firework_rocket.twinkle", spot[r][0][0], 1, spot[r][0][1], 1f, 1.6f);
        }
    }

    @Override
    protected int warningColour() {
        return Lunar.VIOLET;
    }
}
