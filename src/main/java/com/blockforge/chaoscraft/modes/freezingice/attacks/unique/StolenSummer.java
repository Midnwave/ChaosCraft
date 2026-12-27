package com.blockforge.chaoscraft.modes.freezingice.attacks.unique;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.freezingice.attacks.display.FrostJob;

import java.util.ArrayList;
import java.util.List;

import static com.blockforge.chaoscraft.modes.freezingice.attacks.display.IceShapes.*;

/**
 * The summer the Long Night took, locked in a block of ice. Break its four sides before the ice seals for
 * good. Your own cold is the weapon: the more frostbitten you are the harder your fist lands, and every
 * blow sheds some of it into the ice.
 */
public class StolenSummer extends FrostJob {
    private static final float HALF = 1.5f;
    private static final int RING_EVERY = 68, RING_TICKS = 34;

    private float cx, cz;
    private float blows;
    private final float[] left = new float[4];
    private final int[] struck = new int[4];
    private final List<float[]> spikes = new ArrayList<>();
    private Bone frame, sun, rays, ringBone, spikeBone;
    private final Bone[] panes = new Bone[4];

    @Override
    protected void make() {
        blows = Math.round(stage.option("blows"));
        float a = (float) (stage.random.nextDouble() * Math.PI * 2);
        cx = sin(a) * 5.5f;
        cz = cos(a) * 5.5f;
        frame = bone();
        for (int i = 0; i < 4; i++) {
            left[i] = blows;
            struck[i] = -100;
            float x = i < 2 ? -HALF : HALF, z = i % 2 == 0 ? -HALF : HALF;
            beam(frame, "blue_ice", x, 0, z, x, 3.2f, z, 0.34f);
            spike(frame, x, 3.2f, z, 0.9f, 0.34f);
        }
        for (int side = -1; side <= 1; side += 2) {
            beam(frame, "packed_ice", -HALF, 3.1f, side * HALF, HALF, 3.1f, side * HALF, 0.3f);
            beam(frame, "packed_ice", side * HALF, 3.1f, -HALF, side * HALF, 3.1f, HALF, 0.3f);
        }
        box(frame, "snow_block", 0, 0.1f, 0, 3.6f, 0.2f, 3.6f);
        for (int i = 0; i < 4; i++) {
            Bone pane = panes[i] = bone();
            double turn = i * Math.PI / 2;
            box(pane, "light_blue_stained_glass", sin(turn) * HALF, 1.6f, cos(turn) * HALF, HALF * 2 - 0.3f, 2.8f, 0.18f)
                    .rotY(turn);
            for (int k = -1; k <= 1; k++) {
                float ox = cos(turn) * k * 0.8f, oz = -sin(turn) * k * 0.8f;
                icicle(pane, sin(turn) * (HALF + 0.12f) + ox, 3.0f, cos(turn) * (HALF + 0.12f) + oz,
                        0.8f + (k + 1) * 0.25f, 0.24f);
            }
        }
        sun = bone();
        orb(sun, "ochre_froglight", 0, 0, 0, 0.55f);
        rays = bone();
        for (int i = 0; i < 8; i++) {
            double turn = i * Math.PI / 4;
            beam(rays, "yellow_stained_glass", sin(turn) * 0.65f, 0, cos(turn) * 0.65f, sin(turn) * 1.2f, 0,
                    cos(turn) * 1.2f, 0.14f);
        }
        ringBone = bone();
        ring(ringBone, "packed_ice", 1, 28, 0.12f, 0.45f, 0.22f);
        spikeBone = bone();
        spike(spikeBone, 0, 0, 0, 1.8f, 0.7f);
        for (int i = 0; i < 3; i++) spike(spikeBone, sin(i * 2.1) * 0.7f, 0, cos(i * 2.1) * 0.7f, 1.0f, 0.35f);
    }

    @Override
    protected int window() {
        return Math.round((140 + blows * 70) * Math.max(1, stage.speed()));
    }

    @Override
    protected String task() {
        return "Break the four sides of the ice. The colder you are, the harder you hit";
    }

    @Override
    protected float yardRadius() {
        return 10;
    }

    private float faceX(int i) {
        return cx + sin(i * Math.PI / 2) * HALF;
    }

    private float faceZ(int i) {
        return cz + cos(i * Math.PI / 2) * HALF;
    }

    @Override
    public void onStrike(String id, Actor by) {
        int i = Integer.parseInt(id.substring(id.indexOf('_') + 1));
        if (left[i] <= 0 || now - struck[i] < 8) return;
        struck[i] = now;
        left[i] -= 1 + Math.min(2, ColdKit.cold(stage, by) / 30f);
        shed = by;
    }

    private Actor shed;

    private int ringStart(int k) {
        return stage.warn() + 40 + k * RING_EVERY;
    }

    private float ringRadius(int age) {
        return 1.8f + age * 0.25f;
    }

    @Override
    protected List<Hit> hazards(int t) {
        List<Hit> zones = new ArrayList<>();
        for (float[] spike : spikes) {
            if (t >= spike[2] && t < spike[2] + 4) zones.add(new Hit.Circle(spike[0], spike[1], 1.3f, 0, 2));
        }
        int age = t - ringStart(0);
        if (age >= 0 && age % RING_EVERY < RING_TICKS) {
            zones.add(new Hit.Ring(cx, cz, ringRadius(age % RING_EVERY), 0.5f, 0, 0.6f));
        }
        return zones;
    }

    @Override
    protected void work(int t, Frame f) {
        int gap = Math.max(26, Math.round(stage.option("spike-gap") / stage.speed()));
        if (t >= stage.warn() && (t - stage.warn()) % gap == 0) {
            Actor prey = ColdKit.coldest(stage);
            spikes.add(new float[]{prey.pos.x, prey.pos.z, t + 32});
            replan();
        }
        if (shed != null) {
            ColdKit.warm(f, shed, 4);
            f.particle("SNOWFLAKE", shed.pos.x, 1.4f, shed.pos.z, 8, 0.3f);
            shed = null;
        }
        for (int i = 0; i < 4; i++) {
            if (left[i] > 0) f.target("pane_" + i, faceX(i), 1.3f, faceZ(i), 0.8f);
            if (struck[i] == t - 1) {
                f.sound(left[i] > 0 ? "block.glass.break" : "entity.generic.explode", faceX(i), 1.4f, faceZ(i), 3f,
                        left[i] > 0 ? 1.5f : 1.4f);
                f.particle("ITEM_SNOWBALL", faceX(i), 1.4f, faceZ(i), 18, 0.5f);
            }
        }
    }

    @Override
    protected boolean done() {
        for (float side : left) if (side > 0) return false;
        return true;
    }

    @Override
    protected void succeed(Frame f) {
        super.succeed(f);
        f.sound("block.fire.ambient", cx, 2, cz, 5f, 0.6f);
        f.particle("FLAME", cx, 2, cz, 120, 2.5f);
        for (Actor actor : stage.actors) ColdKit.warm(f, actor, 20);
    }

    @Override
    protected void pose(int t, Frame f) {
        float rise = smooth(t / 18f);
        float base = -3.5f * (1 - rise);
        f.bone(frame).at(cx, base, cz);
        for (int i = 0; i < 4; i++) {
            Frame.State pane = f.bone(panes[i]);
            if (left[i] <= 0) pane.hide();
            else {
                float jolt = t - struck[i] < 4 ? 0.08f : 0;
                pane.at(cx + jolt, base - (1 - left[i] / blows) * 0.5f, cz);
            }
        }
        float climb = succeeded() ? smooth((t - succeededAt()) / 26f) : 0;
        f.bone(sun).at(cx, base + 1.7f + climb * 4 + 0.15f * sin(t * 0.1), cz).rotY(t * 0.05).scale(1 + climb);
        f.bone(rays).at(cx, base + 1.7f + climb * 4, cz).rotY(t * 0.08).scale(1 + climb * 1.6f);

        int age = t - ringStart(0);
        Frame.State circle = f.bone(ringBone);
        if (age >= 0 && age % RING_EVERY < RING_TICKS && !succeeded()) {
            float r = ringRadius(age % RING_EVERY);
            circle.at(cx, 0, cz).scale(r, 1, r);
            if (age % RING_EVERY == 0) f.sound("block.glass.break", cx, 1, cz, 3f, 0.6f);
        } else circle.hide();

        float[] last = spikes.isEmpty() ? null : spikes.getLast();
        int due = last == null ? 99 : (int) last[2] - t;
        if (last == null || due > 6 || due < -8 || succeeded()) f.bone(spikeBone).hide();
        else {
            f.bone(spikeBone).at(last[0], -2 * clamp01(due / 6f), last[1]);
            if (due == 0) shatter(f, last[0], 0.8f, last[1]);
        }
        if (t % 6 == 0) f.particle(succeeded() ? "FLAME" : "SNOWFLAKE", cx, 3.6f, cz, 8, 0.9f);
    }

    @Override
    protected Coach wish(int t, Actor me) {
        int best = -1;
        for (int i = 0; i < 4; i++) {
            if (left[i] > 0 && (best < 0 || me.distanceXZ(faceX(i), faceZ(i)) < me.distanceXZ(faceX(best), faceZ(best)))) {
                best = i;
            }
        }
        if (best < 0) return Coach.NONE;
        float sx = cx + sin(best * Math.PI / 2) * (HALF + 1.6f), sz = cz + cos(best * Math.PI / 2) * (HALF + 1.6f);
        Coach coach = Coach.run(sx, sz, "Break the ice").lookingAt(faceX(best), faceZ(best));
        return me.distanceXZ(faceX(best), faceZ(best)) <= 3.4f ? coach.striking("pane_" + best) : coach;
    }
}
