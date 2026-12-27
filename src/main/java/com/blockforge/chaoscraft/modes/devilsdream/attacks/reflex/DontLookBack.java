package com.blockforge.chaoscraft.modes.devilsdream.attacks.reflex;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

import static com.blockforge.chaoscraft.modes.devilsdream.attacks.display.Toys.*;

/**
 * Something tall walks in your footsteps. Keep going and never turn to look: stop and it has you, see it
 * and it has you. Now and then it throws a ripple at your heels, to be hopped without looking round.
 */
final class DontLookBack extends ReflexHunt {
    private static final float RIPPLE = 0.52f;

    private Bone figure, veil;
    private final Bone[] steps = new Bone[6];
    private Bone[] ripple;
    private float[][] walked;
    private int[] grabs;
    private int first, end, delay, known;
    private float gx, gz;
    private int grabbed = -100;

    @Override
    protected void build() {
        first = stage.warn();
        end = first + count("active-ticks");
        delay = span(stage.option("delay-ticks"), 20);
        walked = new float[end + 40][];
        grabs = new int[count("grabs")];
        for (int i = 0; i < grabs.length; i++) {
            grabs[i] = first + 24 + Math.round((end - first - 50) * (i + roll(0.1f, 0.6f)) / grabs.length);
        }
        float s = big();
        figure = bone();
        box(figure, "black_wool", 0, 0.6f, 0, 1.3f * s, 1.2f, 0.9f * s);
        box(figure, "gray_wool", 0, 1.7f, 0, 1.0f * s, 1.1f, 0.75f * s);
        box(figure, "black_wool", 0, 2.75f, 0, 1.15f * s, 1.1f, 0.65f * s);
        box(figure, "smooth_quartz", 0, 3.7f, 0.08f, 0.6f, 0.8f, 0.55f);
        for (int side = -1; side <= 1; side += 2) {
            box(figure, "black_concrete", side * 0.15f, 3.8f, 0.37f, 0.17f, 0.22f, 0.04f);
            beam(figure, "black_wool", side * 0.65f * s, 3.1f, 0, side * 1.0f * s, 1.6f, 0.35f, 0.24f);
            beam(figure, "smooth_quartz", side * 1.0f * s, 1.6f, 0.35f, side * 0.95f * s, 0.6f, 0.65f, 0.14f);
        }
        box(figure, "black_concrete", 0, 3.45f, 0.37f, 0.14f, 0.3f, 0.03f);
        veil = bone();
        box(veil, "black_wool", 0, 4.25f, 0, 0.95f, 0.28f, 0.95f);
        box(veil, "black_wool", 0, 3.6f, -0.34f, 0.9f, 1.3f, 0.22f);
        for (int side = -1; side <= 1; side += 2) box(veil, "black_wool", side * 0.42f, 3.6f, 0, 0.14f, 1.2f, 0.6f);
        for (int i = 0; i < steps.length; i++) {
            steps[i] = bone();
            box(steps[i], "soul_soil", -0.22f, 0.03f, 0, 0.3f, 0.04f, 0.5f);
            box(steps[i], "soul_soil", 0.22f, 0.03f, 0.25f, 0.3f, 0.04f, 0.5f);
        }
        ripple = circle(24, "sculk", 0.3f, 0.45f);
        hold(Fence.circle(0, 0, 9));
    }

    @Override
    public int duration() {
        return end + 24;
    }

    /** Where the thing stands: where you stood a little while ago. */
    private float[] at(int t) {
        int when = Math.max(0, Math.min(known, t - delay));
        float[] spot = walked[when];
        return spot != null ? spot : new float[]{stage.target.pos.x, stage.target.pos.z};
    }

    @Override
    protected List<Hit> live(int t) {
        if (t < first || t >= end) return List.of();
        Actor prey = stage.target;
        float[] it = at(t);
        List<Hit> hits = new ArrayList<>(2);
        hits.add(new Hit.Stare(it[0], it[1], prey.pos.x, prey.pos.z, 2));
        hits.add(new Hit.Idle(prey.pos.x, prey.pos.z, 2));
        return hits;
    }

    @Override
    protected void step(int t, Frame f) {
        Actor prey = stage.target;
        if (t < walked.length) {
            walked[t] = new float[]{prey.pos.x, prey.pos.z};
            known = t;
        }
        float[] it = at(t);
        for (int when : grabs) {
            if (t != when) continue;
            gx = it[0];
            gz = it[1];
            grabbed = t;
            for (int k = 0; k < 30; k++) {
                threats.addUnmarked(new Hit.Ring(gx, gz, 0.8f + k * RIPPLE, 0.35f, -1, ANKLE), t + 8 + k, 1);
            }
            f.sound("entity.warden.attack_impact", gx, 1, gz, 4, 0.6f);
        }
        int since = t - grabbed - 8;
        if (since >= 0 && since < 30) {
            float r = 0.8f + since * RIPPLE;
            pose(f, ripple, gx, gz, r, 0.26f);
            if (t % 3 == 0) f.dust(0x20C0C0, gx + sin(t) * r, 0.3f, gz + cos(t) * r, 4, 0.3f, 1.2f);
        } else {
            hide(f, ripple);
        }
        float rise = smooth((t - 6) / 24f) * (1 - smooth((t - end) / 18f));
        float facing = bearing(it[0], it[1], prey.pos.x, prey.pos.z);
        float lurch = sin(t * 0.25f) * 0.07f;
        float y = -5 * (1 - rise) + Math.abs(sin(t * 0.22f)) * 0.14f;
        put(f, figure, it[0], y, it[1]).rotY(facing).rotZ(lurch);
        put(f, veil, it[0], y, it[1]).rotY(facing).rotZ(lurch);
        for (int i = 0; i < steps.length; i++) {
            int when = t - delay - (i + 1) * 6;
            if (when < 0 || t >= end || walked[Math.min(when, known)] == null) {
                f.bone(steps[i]).hide();
                continue;
            }
            float[] spot = walked[Math.min(when, known)];
            float[] next = walked[Math.min(when + 3, known)];
            put(f, steps[i], spot[0], 0, spot[1]).rotY(bearing(spot[0], spot[1], next[0], next[1]));
        }
        if (t % 16 == 0 && t < end) f.sound("block.sculk_sensor.clicking", it[0], 2, it[1], 3, 0.6f);
        if (t % 22 == 11 && t < end) f.sound("entity.warden.heartbeat", it[0], 2, it[1], 3, 0.8f);
        if (t % 4 == 0 && t < end) f.particle("SCULK_SOUL", it[0], 2.5f, it[1], 2, 0.5f);
        if (t == 4) f.notice("Keep walking. Do not look back", 0x90E0E0);
    }

    @Override
    public Coach coach(int t, Actor me) {
        if (t < 6 || t >= end) return Coach.NONE;
        // Round and round, never stopping and never turning about
        float[] spot = polar(Math.atan2(me.pos.x, me.pos.z) + 0.6, 6);
        return reflexes(t, me, Coach.run(spot[0], spot[1], "Keep walking, eyes ahead"));
    }

    @Override
    public int immunityTicks() {
        return 20;
    }
}
