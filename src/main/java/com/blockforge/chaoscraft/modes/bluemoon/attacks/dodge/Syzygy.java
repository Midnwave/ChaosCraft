package com.blockforge.chaoscraft.modes.bluemoon.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

/**
 * Three moons circle a black star. Whenever they swing into line, a beam fires along it through where
 * you are. Later two lines form at once, and you have to be in the wedge between them.
 */
final class Syzygy extends ZoneScript {
    private static final float ORBIT = 9, YARD = 7.8f;
    private static final String[] BODIES = {"sea_lantern", "pearlescent_froglight", "amethyst_block"};
    private static final int[] COLOURS = {Lunar.FROST, Lunar.SILVER, Lunar.VIOLET};

    private final Bone[] moons = new Bone[3];
    private final Bone[] beams = new Bone[2];
    private Bone core;
    private int events, cycle;
    private float[] axis;
    private boolean[] aimed;
    private int[][] flip;
    private final float[] from = new float[3], to = new float[3];

    @Override
    protected void build() {
        events = Math.round(stage.option("alignments"));
        cycle = stage.warn() + Math.max(14, Math.round(stage.option("rest-ticks") / stage.speed()));
        axis = new float[events];
        aimed = new boolean[events];
        flip = new int[events][3];
        for (int i = 0; i < events; i++) {
            axis[i] = stage.random.nextFloat() * Lunar.TAU;
            for (int m = 0; m < 3; m++) flip[i][m] = stage.random.nextInt(2);
            flip[i][1] = 1 - flip[i][0];
        }
        for (int m = 0; m < 3; m++) {
            moons[m] = bone();
            Lunar.moon(moons[m], BODIES[m], "deepslate", 0.9f * stage.size(), 26);
            from[m] = to[m] = m * Lunar.TAU / 3;
        }
        core = bone();
        Lunar.orb(core, "black_concrete", 0.8f, 0, 0, 0);
        Lunar.ghosts(core, Shapes.ring("crying_obsidian", 1.3f, 16, 0.25f, 0.25f, 0));
        for (int b = 0; b < 2; b++) {
            beams[b] = bone();
            Lunar.link(beams[b], "sea_lantern", 0.45f);
            Lunar.link(beams[b], "light_blue_stained_glass", 0.9f);
        }
        rail(fence(0));
    }

    @Override
    public Fence fence(int t) {
        return Fence.circle(0, 0, YARD);
    }

    @Override
    public int duration() {
        return events * cycle + 16;
    }

    private int fires(int event) {
        return event * cycle + stage.warn() + 4;
    }

    /** From the third alignment, every other one is a cross. */
    private boolean cross(int event) {
        return event >= 2 && (event % 2 == 0 || event == events - 1);
    }

    private Hit.Lane line(float a) {
        return new Hit.Lane(sin(a) * -ORBIT, cos(a) * -ORBIT, sin(a) * ORBIT, cos(a) * ORBIT,
                1.5f * stage.size(), 0, 3);
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        for (int i = 0; i < events; i++) {
            if (!aimed[i] || t < fires(i) || t > fires(i) + 4) continue;
            hits.add(line(axis[i]));
            if (cross(i)) hits.add(line(axis[i] + Lunar.PI / 2));
        }
        return hits;
    }

    @Override
    protected void show(int t, Frame f) {
        int now = Math.min(events - 1, t / cycle);
        if (t == now * cycle && !aimed[now]) {
            float px = stage.target.pos.x, pz = stage.target.pos.z;
            if (Math.hypot(px, pz) > 0.4) axis[now] = Lunar.heading(px, pz);
            aimed[now] = true;
            replan();
            for (int m = 0; m < 3; m++) {
                from[m] = to[m];
                float wanted = axis[now] + flip[now][m] * Lunar.PI + (cross(now) && m == 2 ? Lunar.PI / 2 : 0);
                // Each moon keeps going the same way round, some with a whole turn to spare
                float way = m == 1 ? -1 : 1;
                float travel = way * (wanted - from[m]) % Lunar.TAU;
                if (travel < 0) travel += Lunar.TAU;
                if (m == 2) travel += Lunar.TAU;
                to[m] = from[m] + way * travel;
            }
            f.sound("block.beacon.ambient", 0, 3, 0, 3f, 1.4f);
        }
        float u = clamp01((t - now * cycle) / (float) Math.max(1, fires(now) - now * cycle - 3));
        float grow = smooth(t / 14f);
        for (int m = 0; m < 3; m++) {
            float a = lerp(from[m], to[m], smooth(u));
            float x = sin(a) * ORBIT, z = cos(a) * ORBIT;
            f.bone(moons[m]).at(x, 1.7f, z).rotY(a).scale(grow);
            if (t % 3 == 0) {
                for (int i = 1; i <= 5; i++) {
                    float s = i / 6f;
                    f.dust(COLOURS[m], x * (1 - s), 1.7f - s, z * (1 - s), 1, 0.05f, 0.8f + u);
                }
            }
        }
        f.bone(core).at(0, 3.4f, 0).rotY(t * 0.08).scale(grow * (1 + 0.15f * sin(t * 0.4)));

        boolean firing = t >= fires(now) && t <= fires(now) + 4;
        for (int b = 0; b < 2; b++) {
            Frame.State beam = f.bone(beams[b]);
            if (!firing || b == 1 && !cross(now)) {
                beam.hide();
                continue;
            }
            float a = axis[now] + b * Lunar.PI / 2;
            Lunar.stretch(beam, sin(a) * -ORBIT, 0.9f, cos(a) * -ORBIT, sin(a) * ORBIT, 0.9f, cos(a) * ORBIT);
        }
        if (t == fires(now) - 10) f.sound("block.beacon.power_select", 0, 2, 0, 3f, 1.8f);
        if (t == fires(now)) {
            f.sound("entity.warden.sonic_boom", 0, 1, 0, 2.5f, 1.3f);
            for (int i = -8; i <= 8; i += 2) {
                f.particle("END_ROD", sin(axis[now]) * i, 1, cos(axis[now]) * i, 4, 0.5f);
                if (cross(now)) f.particle("END_ROD", cos(axis[now]) * i, 1, -sin(axis[now]) * i, 4, 0.5f);
            }
        }
    }

    @Override
    protected int warningColour() {
        return Lunar.VIOLET;
    }
}
