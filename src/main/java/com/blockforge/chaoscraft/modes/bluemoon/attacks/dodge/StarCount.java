package com.blockforge.chaoscraft.modes.bluemoon.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

/**
 * Five wedges of floor, each holding its own number of stars. The moon above wears stars too: only the
 * wedge with the same number survives. Later two little moons appear and you have to add them up.
 */
final class StarCount extends DodgeScript {
    private static final float REACH = 8.6f;
    private static final int WEDGES = 5, STRIKE = 5;

    private final Bone[] plates = new Bone[WEDGES];
    private final Bone[] burst = new Bone[WEDGES];
    private final Bone[] edges = new Bone[WEDGES];
    private final Bone[][] floorStars = new Bone[WEDGES][5];
    private final Bone[] skyStars = new Bone[5];
    private Bone moon, left, right, plus;
    private int rounds, period;
    private int[][] count;
    private int[] answer, part;
    private float turn;

    @Override
    protected void build() {
        rounds = Math.round(stage.option("rounds"));
        period = Math.max(46, Math.round(stage.option("round-ticks") / stage.speed()));
        turn = stage.random.nextFloat() * Lunar.TAU;
        count = new int[rounds][WEDGES];
        answer = new int[rounds];
        part = new int[rounds];
        for (int r = 0; r < rounds; r++) {
            for (int i = 0; i < WEDGES; i++) count[r][i] = i + 1;
            for (int i = WEDGES - 1; i > 0; i--) {
                int j = stage.random.nextInt(i + 1);
                int swap = count[r][i];
                count[r][i] = count[r][j];
                count[r][j] = swap;
            }
            // From the third round the number is a sum of two
            answer[r] = r >= 2 ? 2 + stage.random.nextInt(4) : 1 + stage.random.nextInt(5);
            part[r] = r >= 2 ? 1 + stage.random.nextInt(answer[r] - 1) : 0;
        }
        for (int i = 0; i < WEDGES; i++) {
            float a = turn + Lunar.TAU * i / WEDGES;
            plates[i] = bone();
            burst[i] = bone();
            for (int k = 1; k <= 7; k++) {
                float far = k * REACH / 7 - 0.3f;
                float wide = 2 * far * (float) Math.tan(Math.PI / WEDGES) * 0.86f;
                plates[i].add(Lunar.box(i % 2 == 0 ? "blue_concrete" : "black_concrete", sin(a) * far, 0.03f,
                        cos(a) * far, wide, 0.05f, REACH / 7).rotY(a));
                if (k >= 2) {
                    for (int e = -1; e <= 1; e++) {
                        float x = sin(a) * far + cos(a) * e * wide / 3, z = cos(a) * far - sin(a) * e * wide / 3;
                        Lunar.spike(burst[i], "blue_ice", "sea_lantern", x, z, 2.4f - Math.abs(e) * 0.5f, 0.55f);
                    }
                }
            }
            float border = a + Lunar.PI / WEDGES;
            edges[i] = bone().add(Lunar.box("light_gray_concrete", sin(border) * REACH / 2, 0.08f,
                    cos(border) * REACH / 2, 0.14f, 0.1f, REACH).rotY(border));
            for (int s = 0; s < 5; s++) {
                floorStars[i][s] = Lunar.star(bone(), "ochre_froglight", 0, 0, 0, 0.55f);
            }
        }
        for (int s = 0; s < 5; s++) skyStars[s] = Lunar.star(bone(), "pearlescent_froglight", 0, 0, 0, 0.8f);
        moon = bone();
        Lunar.moon(moon, "calcite", "light_gray_concrete", 1.5f, 26);
        left = bone();
        Lunar.moon(left, "calcite", "tuff", 0.95f, 18);
        right = bone();
        Lunar.moon(right, "calcite", "tuff", 0.95f, 18);
        plus = bone();
        plus.add(Lunar.box("sea_lantern", 0, 0, 0, 0.9f, 0.24f, 0.24f));
        plus.add(Lunar.box("sea_lantern", 0, 0, 0, 0.24f, 0.9f, 0.24f));
        rail(fence(0));
    }

    @Override
    public Fence fence(int t) {
        return Fence.circle(0, 0, REACH + 0.2f);
    }

    private int strike(int r) {
        return stage.warn() + 20 + r * period;
    }

    @Override
    public int duration() {
        return strike(rounds - 1) + STRIKE + 16;
    }

    private int round(int t) {
        for (int r = 0; r < rounds; r++) {
            if (t <= strike(r) + STRIKE) return r;
        }
        return rounds - 1;
    }

    private int safeWedge(int r) {
        for (int i = 0; i < WEDGES; i++) {
            if (count[r][i] == answer[r]) return i;
        }
        return 0;
    }

    @Override
    protected void frame(int t, Frame f) {
        int r = round(t);
        int since = t - (r == 0 ? 0 : strike(r - 1) + STRIKE);
        float shuffle = smooth(since / 10f);
        boolean striking = t >= strike(r) && t < strike(r) + STRIKE;
        int safe = safeWedge(r);
        for (int i = 0; i < WEDGES; i++) {
            float a = turn + Lunar.TAU * i / WEDGES;
            f.bone(plates[i]).at(0, 0, 0).scale(1, smooth(t / 14f), 1);
            f.bone(edges[i]).at(0, 0, 0);
            Frame.State ice = f.bone(burst[i]);
            if (striking && i != safe) ice.at(0, 0, 0);
            else ice.hide();
            for (int s = 0; s < 5; s++) {
                Frame.State star = f.bone(floorStars[i][s]);
                if (s >= count[r][i]) {
                    star.hide();
                    continue;
                }
                // Spread in a little cluster that can be counted at a glance
                float far = 4.4f + new float[]{0, -1.2f, 1.2f, -1.2f, 1.2f}[s];
                float side = new float[]{0, -0.85f, 0.85f, 0.85f, -0.85f}[s];
                if (count[r][i] == 2) {
                    far = 4.4f;
                    side = s == 0 ? -0.9f : 0.9f;
                } else if (count[r][i] == 3) {
                    far = 4.4f + (s - 1) * 1.3f;
                    side = (s - 1) * 0.9f;
                }
                star.at(sin(a) * far + cos(a) * side, 1.1f * shuffle + 0.1f * sin(t * 0.15 + s + i),
                        cos(a) * far - sin(a) * side).rotY(t * 0.05).scale(Math.max(0.05f, shuffle));
            }
        }
        boolean sum = part[r] > 0;
        float y = 7.5f;
        Frame.State big = f.bone(moon), one = f.bone(left), two = f.bone(right), sign = f.bone(plus);
        float yaw = Lunar.heading(stage.target.pos.x, stage.target.pos.z);
        float sx = cos(yaw), sz = -sin(yaw);
        if (sum) {
            big.hide();
            one.at(-sx * 2.6f, y, -sz * 2.6f);
            two.at(sx * 2.6f, y, sz * 2.6f);
            sign.at(0, y, 0).rotY(yaw);
        } else {
            big.at(0, y, 0).rotY(t * 0.01);
            one.hide();
            two.hide();
            sign.hide();
        }
        for (int s = 0; s < 5; s++) {
            Frame.State star = f.bone(skyStars[s]);
            if (s >= answer[r]) {
                star.hide();
                continue;
            }
            float cx = 0, cz = 0, ring = 2.6f;
            int of = answer[r], nth = s;
            if (sum) {
                boolean first = s < part[r];
                cx = (first ? -1 : 1) * sx * 2.6f;
                cz = (first ? -1 : 1) * sz * 2.6f;
                of = first ? part[r] : answer[r] - part[r];
                nth = first ? s : s - part[r];
                ring = 1.6f;
            }
            float b = Lunar.TAU * nth / of + t * 0.03f;
            star.at(cx + sx * sin(b) * ring, y + cos(b) * ring, cz + sz * sin(b) * ring).scale(shuffle);
        }
        if (t == (r == 0 ? 4 : strike(r - 1) + STRIKE + 1)) {
            f.sound("block.amethyst_block.resonate", 0, 6, 0, 3f, 0.9f);
            f.notice(sum ? "Add the two moons: stand on that many stars" : "Stand on as many stars as the moon wears",
                    Lunar.FROST);
        }
        if (t >= strike(r) - 16 && t < strike(r) && (strike(r) - t) % 4 == 0) {
            f.sound("block.note_block.bell", 0, 4, 0, 3f, 0.6f + (16 - strike(r) + t) * 0.07f);
        }
        if (t == strike(r)) {
            f.sound("block.glass.break", 0, 1, 0, 4f, 0.5f);
            f.sound("entity.generic.explode", 0, 1, 0, 2f, 1.3f);
            for (int i = 0; i < WEDGES; i++) {
                if (i == safe) continue;
                float a = turn + Lunar.TAU * i / WEDGES;
                for (int k = 2; k <= 6; k += 2) f.particle("SNOWFLAKE", sin(a) * k, 1, cos(a) * k, 14, 0.8f);
                float half = Lunar.PI / WEDGES;
                f.hit(new Hit.Sector(0, 0, 0.6f, REACH + 1, a - half, a + half, 0, 3));
            }
            f.hit(new Hit.Circle(0, 0, 0.7f, 0, 3));
        }
    }

    @Override
    public int immunityTicks() {
        return 12;
    }

    @Override
    public Coach coach(int t, Actor me) {
        int r = round(t);
        float a = turn + Lunar.TAU * safeWedge(r) / WEDGES;
        return Coach.run(sin(a) * 3.4f, cos(a) * 3.4f, "That many stars");
    }
}
