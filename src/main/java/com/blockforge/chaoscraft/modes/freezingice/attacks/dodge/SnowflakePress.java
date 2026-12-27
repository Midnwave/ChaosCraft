package com.blockforge.chaoscraft.modes.freezingice.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

import static com.blockforge.chaoscraft.modes.freezingice.attacks.dodge.FrostKit.*;

/**
 * A snowflake the size of a house turns overhead and stamps itself into the floor. Read its shape and
 * stand in one of its holes; then it lifts, turns, and stamps again.
 */
public class SnowflakePress extends ZoneScript {
    private float size;
    private float[] turns;
    private Bone flake, mark;

    @Override
    protected void build() {
        size = clamp(stage.size(), 0.9f, 1.25f);
        turns = new float[Math.round(stage.option("slams"))];
        turns[0] = (float) (stage.random.nextDouble() * Math.PI);
        for (int i = 1; i < turns.length; i++) {
            turns[i] = turns[i - 1] + (stage.random.nextBoolean() ? 1 : -1) * (float) (Math.PI / 6);
        }
        flake = shape(bone(), "snow_block", "packed_ice", 0.6f);
        mark = shape(bone(), "light_blue_stained_glass", "light_blue_stained_glass", 0.08f);
    }

    /** The snowflake lying flat around the origin, matching the zones exactly. */
    private Bone shape(Bone bone, String arm, String core, float thick) {
        disc(bone, core, 1.8f * size, thick, 0, 3);
        for (int i = 0; i < 6; i++) {
            double a = Math.PI / 3 * i;
            float len = 6.6f * size;
            box(bone, arm, sin(a) * len / 2, 0, cos(a) * len / 2, 0.8f, thick, len).rotY(a);
            for (int side = -1; side <= 1; side += 2) {
                float bx = sin(a) * 3.4f * size, bz = cos(a) * 3.4f * size;
                double out = a + side * Math.PI / 3;
                box(bone, core, bx + sin(out) * 0.75f * size, 0.01f, bz + cos(out) * 0.75f * size, 0.6f, thick,
                        1.5f * size).rotY(out);
            }
        }
        for (int i = 0; i < 36; i++) {
            double a = Math.PI * 2 * i / 36;
            box(bone, arm, sin(a) * 6.95f * size, 0, cos(a) * 6.95f * size, 1.25f * size, thick, 0.75f).rotY(a);
        }
        return bone;
    }

    private int period() {
        return Math.max(32, Math.round(44 / stage.speed()));
    }

    private int slamAt(int i) {
        return stage.warn() + lead() + i * period();
    }

    @Override
    public int duration() {
        return slamAt(turns.length - 1) + 24;
    }

    @Override
    public Fence fence(int t) {
        return Fence.circle(0, 0, 7 * size);
    }

    private int next(int t) {
        int i = 0;
        while (i + 1 < turns.length && t >= slamAt(i) + 8) i++;
        return i;
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        for (int i = 0; i < turns.length; i++) {
            if (t < slamAt(i) || t >= slamAt(i) + 3) continue;
            hits.add(new Hit.Circle(0, 0, 1.8f * size, 0, 3));
            hits.add(new Hit.Sector(0, 0, 6.6f * size, 9 * size, (float) -Math.PI, (float) Math.PI, 0, 3));
            for (int k = 0; k < 6; k++) {
                double a = turns[i] + Math.PI / 3 * k;
                hits.add(new Hit.Lane(0, 0, sin(a) * 6.6f * size, cos(a) * 6.6f * size, 0.8f, 0, 3));
                float bx = sin(a) * 3.4f * size, bz = cos(a) * 3.4f * size;
                for (int side = -1; side <= 1; side += 2) {
                    double out = a + side * Math.PI / 3;
                    hits.add(new Hit.Lane(bx, bz, bx + sin(out) * 1.4f * size, bz + cos(out) * 1.4f * size, 0.6f, 0, 3));
                }
            }
        }
        return hits;
    }

    @Override
    protected void show(int t, Frame f) {
        int i = next(t);
        int until = slamAt(i) - t;
        float turn = turns[i];
        float from = i == 0 ? turns[0] - 2 : turns[i - 1];
        float spun = from + (turn - from) * smooth((float) (period() - until) / (period() - 14));
        float height;
        if (until > 6) height = 8 * smooth(Math.min(1, (period() - until) / 12f));
        else if (until > 0) height = 8 * until / 6f;
        else height = 0;
        if (i == 0 && until > 6) height = 8 * smooth(t / 20f);
        f.bone(flake).at(0, height + 0.3f, 0).rotY(spun);
        Frame.State shadow = f.bone(mark).at(0, 0.06f, 0).rotY(turn);
        if (until > lead() * 0.75f || until < 0) shadow.hide();

        if (until == lead()) {
            f.sound("block.amethyst_block.resonate", 0, 4, 0, 3f, 0.6f);
            f.sound("block.beacon.ambient", 0, 4, 0, 3f, 1.8f);
        }
        if (until == 6) f.sound("entity.player.attack.sweep", 0, 3, 0, 3f, 0.4f);
        if (until == 0) {
            thud(f, 0, 0);
            for (int k = 0; k < 6; k++) {
                double a = turn + Math.PI / 3 * k;
                shatter(f, sin(a) * 5, 0.4f, cos(a) * 5);
            }
            chill(f, 3, 0, 0, 8);
        }
        if (t % 5 == 0) frost(f, 0, height + 0.3f, 0, 10, 4);
    }
}
