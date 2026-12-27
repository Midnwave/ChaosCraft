package com.blockforge.chaoscraft.modes.bluemoon.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

/**
 * Stars drop out of the sky and draw a picture on the floor: lines of light join them one after another
 * and then burn. Stand inside the shapes, never on a line. Each picture is busier than the last.
 */
final class Constellation extends ZoneScript {
    private static final int STARS = 9, LINES = 11;
    private static final float YARD = 10;

    private final Bone[] stars = new Bone[STARS];
    private final Bone[] drawn = new Bone[LINES];
    private final Bone[] fire = new Bone[LINES];
    private int pictures, draw, cycle;
    private float[][][] spot;
    private int[][][] joins;
    private boolean[] aimed;
    private final String[] names = {"The Hunter", "The Net", "The Crown", "The Serpent", "The Loom"};

    @Override
    protected void build() {
        pictures = Math.round(stage.option("pictures"));
        draw = Math.max(2, Math.round(3 / stage.speed()));
        cycle = stage.warn() + LINES * draw + Math.round(stage.option("hold-ticks"));
        spot = new float[pictures][STARS][2];
        joins = new int[pictures][][];
        aimed = new boolean[pictures];
        for (int p = 0; p < pictures; p++) {
            float turn = stage.random.nextFloat() * Lunar.TAU;
            for (int i = 0; i < STARS; i++) {
                float a = turn + Lunar.TAU * i / STARS + (stage.random.nextFloat() - 0.5f) * 0.5f;
                float r = i % 3 == 2 ? 2 + stage.random.nextFloat() * 1.5f : 6 + stage.random.nextFloat() * 2;
                spot[p][i][0] = sin(a) * r;
                spot[p][i][1] = cos(a) * r;
            }
            joins[p] = picture(spot[p], Math.min(LINES, 7 + p * 2));
        }
        for (int i = 0; i < STARS; i++) {
            stars[i] = bone();
            Lunar.star(stars[i], "sea_lantern", 0, 0, 0, 1f);
            stars[i].add(Lunar.box("ochre_froglight", 0, 0, 0, 0.55f, 0.55f, 0.55f).rotY(0.78).rotZ(0.78));
        }
        for (int i = 0; i < LINES; i++) {
            drawn[i] = Lunar.link(bone(), "light_blue_stained_glass", 0.14f);
            fire[i] = bone();
            Lunar.link(fire[i], "sea_lantern", 0.3f);
            Lunar.link(fire[i], "blue_stained_glass", 0.75f);
        }
        rail(fence(0));
    }

    /** A crossing web of lines between the stars, the first of them through the middle. */
    private int[][] picture(float[][] at, int count) {
        List<int[]> lines = new ArrayList<>();
        while (lines.size() < count) {
            int a = stage.random.nextInt(STARS), b = stage.random.nextInt(STARS);
            if (a == b) continue;
            float length = (float) Math.hypot(at[a][0] - at[b][0], at[a][1] - at[b][1]);
            if (length < 4 || length > 13) continue;
            boolean same = false;
            for (int[] line : lines) same |= line[0] == a && line[1] == b || line[0] == b && line[1] == a;
            if (!same) lines.add(new int[]{a, b});
        }
        return lines.toArray(int[][]::new);
    }

    @Override
    public Fence fence(int t) {
        return Fence.circle(0, 0, YARD);
    }

    private int burns(int picture) {
        return picture * cycle + stage.warn() + LINES * draw + 6;
    }

    @Override
    public int duration() {
        return burns(pictures - 1) + 30;
    }

    private Hit.Lane lane(int p, int i) {
        float[] a = spot[p][joins[p][i][0]], b = spot[p][joins[p][i][1]];
        return new Hit.Lane(a[0], a[1], b[0], b[1], 1f * stage.size(), 0, 2.6f);
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        for (int p = 0; p < pictures; p++) {
            if (!aimed[p] || t < burns(p) || t > burns(p) + 6) continue;
            for (int i = 0; i < joins[p].length; i++) hits.add(lane(p, i));
        }
        return hits;
    }

    @Override
    protected int lead() {
        return 24;
    }

    @Override
    protected void show(int t, Frame f) {
        int now = Math.min(pictures - 1, t / cycle);
        if (t == now * cycle && !aimed[now]) {
            // The picture is drawn about you, with one of its first lines right through where you stand
            int[] first = joins[now][0];
            float[] a = spot[now][first[0]], b = spot[now][first[1]];
            float dx = stage.target.pos.x - (a[0] + b[0]) / 2, dz = stage.target.pos.z - (a[1] + b[1]) / 2;
            for (float[] p : spot[now]) {
                p[0] += dx;
                p[1] += dz;
            }
            aimed[now] = true;
            replan();
            f.notice(names[now % names.length], Lunar.FROST);
        }
        int from = now * cycle;
        boolean over = t > burns(now) + 14;
        for (int i = 0; i < STARS; i++) {
            float fall = smooth((t - from - i) / Math.max(8f, stage.warn() * 0.6f));
            Frame.State star = f.bone(stars[i]);
            if (over) {
                star.hide();
                continue;
            }
            star.at(spot[now][i][0], lerp(16, 0.7f, fall * fall), spot[now][i][1]).rotY(t * 0.08 + i);
            if (fall < 1 && t % 2 == 0) f.particle("END_ROD", spot[now][i][0], lerp(16, 0.7f, fall * fall) + 0.6f, spot[now][i][1], 2, 0.1f);
            if (t == from + i + Math.round(Math.max(8, stage.warn() * 0.6f))) {
                f.sound("block.amethyst_block.fall", spot[now][i][0], 1, spot[now][i][1], 2.5f, 0.8f + i * 0.1f);
            }
        }
        for (int i = 0; i < LINES; i++) {
            Frame.State line = f.bone(drawn[i]);
            Frame.State blaze = f.bone(fire[i]);
            if (i >= joins[now].length || over) {
                line.hide();
                blaze.hide();
                continue;
            }
            float[] a = spot[now][joins[now][i][0]], b = spot[now][joins[now][i][1]];
            float grow = clamp01((t - from - stage.warn() * 0.6f - i * draw) / 8f);
            boolean burning = t >= burns(now) && t <= burns(now) + 6;
            if (grow <= 0 || burning) line.hide();
            else Lunar.stretch(line, a[0], 0.2f, a[1], lerp(a[0], b[0], grow), 0.2f, lerp(a[1], b[1], grow));
            if (burning) Lunar.stretch(blaze, a[0], 0.8f, a[1], b[0], 0.8f, b[1]);
            else blaze.hide();
            if (t == from + Math.round(stage.warn() * 0.6f) + i * draw) {
                f.sound("block.note_block.harp", a[0], 1, a[1], 2.5f, 0.6f + i * 0.1f);
            }
            if (t == burns(now)) {
                for (int k = 0; k <= 4; k++) {
                    f.particle("END_ROD", lerp(a[0], b[0], k / 4f), 1, lerp(a[1], b[1], k / 4f), 3, 0.4f);
                }
            }
        }
        if (t == burns(now) - 16) f.sound("block.beacon.power_select", stage.target.pos.x, 2, stage.target.pos.z, 3f, 1.6f);
        if (t == burns(now)) {
            f.sound("entity.lightning_bolt.impact", 0, 2, 0, 3f, 1.4f);
            f.sound("block.amethyst_block.break", 0, 1, 0, 4f, 0.6f);
        }
    }

    @Override
    protected int warningColour() {
        return Lunar.FROST;
    }
}
