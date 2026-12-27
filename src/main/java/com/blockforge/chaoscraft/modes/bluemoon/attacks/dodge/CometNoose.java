package com.blockforge.chaoscraft.modes.bluemoon.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

/**
 * A comet lassoes you: it draws a wall of ice round where you stand, and when the circle closes
 * everything inside it shatters. Get out through the part it has not drawn yet. The last noose is
 * drawn by two comets at once.
 */
final class CometNoose extends ZoneScript {
    private static final int LINKS = 20;
    private static final float YARD = 7.5f;

    private final Bone[] wall = new Bone[LINKS];
    private final Bone[] comets = new Bone[2];
    private Bone floor;
    private int count, close, cycle;
    private float radius;
    private float[] from, turn, x, z;
    private boolean[] aimed;

    @Override
    protected void build() {
        count = Math.round(stage.option("nooses"));
        close = Math.max(30, Math.round(stage.option("close-ticks") / stage.speed()));
        cycle = stage.warn() + close + 12;
        radius = 3.4f * stage.size();
        from = new float[count];
        turn = new float[count];
        x = new float[count];
        z = new float[count];
        aimed = new boolean[count];
        for (int i = 0; i < count; i++) {
            from[i] = stage.random.nextFloat() * Lunar.TAU;
            turn[i] = stage.random.nextBoolean() ? 1 : -1;
        }
        float length = Lunar.TAU * radius / LINKS;
        for (int i = 0; i < LINKS; i++) {
            wall[i] = bone();
            Lunar.spike(wall[i], "blue_ice", "sea_lantern", -length * 0.25f, 0, 2f, 0.45f);
            Lunar.spike(wall[i], "packed_ice", "blue_ice", length * 0.25f, 0, 1.4f, 0.4f);
            wall[i].add(Lunar.box("light_blue_stained_glass", 0, 0.5f, 0, length * 1.05f, 1f, 0.14f));
        }
        for (int i = 0; i < comets.length; i++) {
            comets[i] = bone();
            Lunar.orb(comets[i], "sea_lantern", 0.42f, 0, 0, 0);
            Lunar.orb(comets[i], "blue_stained_glass", 0.6f, 0, 0, 0);
            for (int k = 1; k <= 4; k++) {
                float s = 0.5f - k * 0.09f;
                comets[i].add(Lunar.box("light_blue_stained_glass", 0, k * 0.08f, -k * 0.5f, s, s, 0.6f));
            }
        }
        floor = bone();
        Lunar.floorRing(floor, "light_blue_concrete", radius - 0.5f, 26);
        rail(fence(0));
    }

    @Override
    public Fence fence(int t) {
        return Fence.circle(0, 0, YARD);
    }

    @Override
    public int duration() {
        return count * cycle + 10;
    }

    private int draws(int noose) {
        return noose * cycle + stage.warn();
    }

    private boolean twin(int noose) {
        return count > 1 && noose == count - 1;
    }

    /** The heading of the comet's head a share of the way round. */
    private float head(int noose, int comet, float share) {
        float arc = twin(noose) ? Lunar.PI : Lunar.TAU;
        return from[noose] + comet * Lunar.PI + turn[noose] * arc * share;
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            if (!aimed[i]) continue;
            int draw = draws(i);
            if (t < draw || t > draw + close + 5) continue;
            float share = clamp01((t - draw) / (float) close);
            int comets = twin(i) ? 2 : 1;
            int per = LINKS / comets;
            for (int c = 0; c < comets; c++) {
                for (int k = 0; k < per; k++) {
                    if (share * per < k + 1) break;
                    float a = head(i, c, k / (float) per), b = head(i, c, (k + 1) / (float) per);
                    hits.add(new Hit.Lane(x[i] + sin(a) * radius, z[i] + cos(a) * radius,
                            x[i] + sin(b) * radius, z[i] + cos(b) * radius, 0.45f, 0, 2.2f));
                }
                if (share < 1) {
                    float a = head(i, c, share);
                    hits.add(new Hit.Circle(x[i] + sin(a) * radius, z[i] + cos(a) * radius, 0.6f, 0, 2.2f));
                }
            }
            if (t >= draw + close) hits.add(new Hit.Circle(x[i], z[i], radius - 0.5f, 0, 3));
        }
        return hits;
    }

    @Override
    protected void show(int t, Frame f) {
        int now = Math.min(count - 1, t / cycle);
        if (t == now * cycle && !aimed[now]) {
            x[now] = stage.target.pos.x;
            z[now] = stage.target.pos.z;
            // The gap closes where the drawing began: near the middle of the yard, never against the fence
            if (Math.hypot(x[now], z[now]) > 0.3) from[now] = Lunar.heading(-x[now], -z[now]);
            aimed[now] = true;
            replan();
            f.sound("entity.firework_rocket.launch", x[now], 3, z[now], 3f, 0.5f);
        }
        int draw = draws(now);
        float share = clamp01((t - draw) / (float) close);
        boolean done = t > draw + close + 5;
        int comets = twin(now) ? 2 : 1;
        int per = LINKS / comets;
        for (int c = 0; c < this.comets.length; c++) {
            Frame.State state = f.bone(this.comets[c]);
            if (c >= comets || done || t >= draw + close) {
                state.hide();
                continue;
            }
            float a = head(now, c, share);
            float drop = 1 - smooth((t - now * cycle) / (float) Math.max(1, stage.warn()));
            float hx = x[now] + sin(a) * radius, hz = z[now] + cos(a) * radius;
            state.at(hx, 1.1f + drop * 9, hz).rotY(a + turn[now] * Lunar.PI / 2);
            f.particle("SNOWFLAKE", hx, 1.1f + drop * 9, hz, 5, 0.3f);
        }
        for (int c = 0; c < 2; c++) {
            for (int k = 0; k < LINKS / 2; k++) {
                int index = c * (LINKS / 2) + k;
                // One comet uses all the links as one run, two share them
                int comet = comets == 2 ? c : 0;
                int step = comets == 2 ? k : index;
                Frame.State state = f.bone(wall[index]);
                int appears = draw + Math.round(close * (step + 1) / (float) per);
                if (done || t < appears) {
                    state.hide();
                    continue;
                }
                float a = head(now, comet, (step + 0.5f) / per);
                float rise = smooth((t - appears) / 4f);
                state.at(x[now] + sin(a) * radius, 0, z[now] + cos(a) * radius).rotY(a).scale(1, rise, 1);
                if (t == appears && step % 4 == 0) {
                    f.sound("block.glass.place", x[now] + sin(a) * radius, 1, z[now] + cos(a) * radius, 1.5f, 0.6f);
                }
            }
        }
        Frame.State mark = f.bone(floor);
        if (done) mark.hide();
        else mark.at(x[now], 0, z[now]);
        if (t >= draw && t < draw + close && t % 8 == 0) {
            f.sound("block.note_block.bell", x[now], 1, z[now], 2f, 0.6f + share);
        }
        if (t == draw + close) {
            Lunar.impact(f, x[now], z[now], 2.5f);
            for (int k = 0; k < 8; k++) {
                float a = Lunar.TAU * k / 8;
                f.particle("SNOWFLAKE", x[now] + sin(a) * radius * 0.6f, 1, z[now] + cos(a) * radius * 0.6f, 12, 0.8f);
            }
        }
    }

    @Override
    public Coach coach(int t, Actor me) {
        if (t < duration()) {
            int now = Math.min(count - 1, t / cycle);
            if (aimed[now] && t < draws(now) + close && me.distanceXZ(x[now], z[now]) < radius + 0.6f) {
                // Leave through the stretch that gets drawn last, however slowly the circle closes
                float a = from[now] - turn[now] * 0.35f;
                return Coach.run(x[now] + sin(a) * (radius + 1.2f), z[now] + cos(a) * (radius + 1.2f),
                        "Out through the open side!");
            }
        }
        return super.coach(t, me);
    }

    @Override
    protected int warningColour() {
        return Lunar.FROST;
    }
}
