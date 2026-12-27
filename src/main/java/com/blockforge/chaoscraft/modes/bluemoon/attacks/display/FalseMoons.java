package com.blockforge.chaoscraft.modes.bluemoon.attacks.display;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

import static com.blockforge.chaoscraft.modes.bluemoon.attacks.display.MoonKit.*;

/**
 * Several moons circle low around you and only one is real: the only one that casts a shadow. Punch it,
 * and they mix again. The liars drop on you while you look.
 */
final class FalseMoons extends MoonJob {
    private static final float RADIUS = 6.5f, HIGH = 1.9f;

    private Bone[] moons, shadows, glints;
    private float[] drop, erupt;
    private float turn, pace;
    private int count, need, found, real, shuffleAt = -100, lastStrike = -100, nextSlam, slamEvery;
    private final List<float[]> slams = new ArrayList<>();

    @Override
    protected void make() {
        count = Math.round(stage.option("moons"));
        need = Math.round(stage.option("finds"));
        slamEvery = ticks(30, 18);
        nextSlam = stage.warn() + 14;
        turn = stage.random.nextFloat() * TAU;
        pace = (stage.random.nextBoolean() ? 1 : -1) * 0.007f * stage.speed();
        real = stage.random.nextInt(count);
        moons = new Bone[count];
        shadows = new Bone[count];
        glints = new Bone[count];
        drop = new float[count];
        erupt = new float[count];
        float s = stage.size();
        for (int i = 0; i < count; i++) {
            moons[i] = bone();
            moon(moons[i], "calcite", "diorite", 0.85f * s, 0, 0, 0);
            ring(moons[i], "light_blue_stained_glass", 1.3f * s, 14, 0.14f, 0.08f, 0);
            shadows[i] = bone();
            ghosts(shadows[i], Shapes.disc("black_concrete", 1.05f * s, 0.03f, 0.03f, 4));
            glints[i] = bone();
            star(glints[i], "crying_obsidian", 0, 0, 0, 1.4f * s);
            erupt[i] = -100;
        }
    }

    @Override
    protected float yardRadius() {
        return 10;
    }

    @Override
    protected int window() {
        return need * 110 + 120;
    }

    @Override
    protected String task() {
        return "Only the true moon casts a shadow: punch it";
    }

    private float[] place(int i, int t) {
        float a = turn + TAU * i / count + pace * t;
        return new float[]{sin(a) * RADIUS, cos(a) * RADIUS};
    }

    private boolean mixing(int t) {
        return t < shuffleAt + 30;
    }

    @Override
    protected void work(int t, Frame f) {
        if (t == nextSlam && !mixing(t)) {
            int liar = stage.random.nextInt(count - 1);
            if (liar >= real) liar++;
            int strike = t + Math.max(26, ticks(30, 22));
            float[] at = place(liar, strike);
            slams.add(new float[]{liar, strike, at[0], at[1]});
            replan();
            f.sound("block.bell.resonate", at[0], 2, at[1], 2f, 0.6f);
        }
        if (t >= nextSlam) nextSlam = t + slamEvery;
    }

    @Override
    protected List<Hit> hazards(int t) {
        List<Hit> hits = new ArrayList<>();
        for (float[] slam : slams) {
            if (t >= slam[1] && t < slam[1] + 4) hits.add(new Hit.Circle(slam[2], slam[3], 1.9f, 0, 3));
        }
        for (int i = 0; i < count; i++) {
            float since = t - erupt[i];
            if (since < 0 || since > 14) continue;
            float[] at = place(i, (int) erupt[i]);
            hits.add(new Hit.Ring(at[0], at[1], 0.6f + since * 0.3f, 0.4f, 0, 0.55f));
        }
        return hits;
    }

    @Override
    public void onStrike(String id, Actor by) {
        int i = Integer.parseInt(id.substring(4));
        if (mixing(now) || now - lastStrike < 8) return;
        lastStrike = now;
        if (i == real) {
            found++;
            shuffleAt = now;
            turn += TAU * stage.random.nextFloat();
            real = stage.random.nextInt(count);
        } else if (now - erupt[i] > 30) {
            erupt[i] = now + 14;
            replan();
        }
    }

    @Override
    protected boolean done() {
        return found >= need;
    }

    @Override
    protected void pose(int t, Frame f) {
        float rise = smooth(t / 24f);
        float since = t - shuffleAt;
        // After a true find they all dive into the middle and come out again
        float in = since < 30 ? (since < 15 ? smooth(since / 15f) : 1 - smooth((since - 15) / 15f)) : 0;
        if (t == shuffleAt + 1) {
            burst(f, stage.target.pos.x, 2, stage.target.pos.z, 2f);
            f.sound("block.beacon.activate", 0, 2, 0, 3f, 1.6f);
            if (found < need) f.notice("True! " + (need - found) + " more", GOLD);
        }
        for (int i = 0; i < count; i++) {
            float[] p = place(i, t);
            float x = p[0] * (1 - in), z = p[1] * (1 - in);
            float y = HIGH + 0.2f * sin(t * 0.12 + i * 2) + in * 3;
            float fall = 0;
            for (float[] slam : slams) {
                if ((int) slam[0] != i) continue;
                float left = slam[1] - t;
                if (left >= 0 && left < 26) {
                    float k = smooth((26 - left) / 26f);
                    x = lerp(x, slam[2], k);
                    z = lerp(z, slam[3], k);
                    y = left < 6 ? lerp(5, 0.9f, 1 - left / 6f) : lerp(y, 5, k);
                    fall = 1;
                    if (left == 0) burst(f, slam[2], 0.5f, slam[3], 2.5f);
                } else if (left < 0 && left > -10) {
                    x = slam[2];
                    z = slam[3];
                    y = lerp(0.9f, y, -left / 10f);
                }
            }
            boolean angry = t - erupt[i] > -14 && t - erupt[i] < 6;
            f.bone(moons[i]).at(x, y + 5 * (1 - rise), z).rotY(t * 0.03 + i).rotX(0.25 * sin(t * 0.05 + i));
            if (i == real && in < 0.5f && !succeeded()) f.bone(shadows[i]).at(x, 0, z).scale(rise);
            else f.bone(shadows[i]).hide();
            if (angry) f.bone(glints[i]).at(x, y, z).rotY(t * 0.5).scale(1.3f);
            else f.bone(glints[i]).hide();
            if (angry && t % 3 == 0) dustRing(f, BLOOD, x, 0.2f, z, 1.4f, 12);
            if (!mixing(t) && fall == 0 && t >= stage.warn() && !succeeded()) f.target("moon" + i, x, y, z, 1f);
            if (t % 9 == i % 9) f.particle("END_ROD", x, y, z, 1, 0.8f);
        }
        if (t == 2) f.sound("entity.illusioner.mirror_move", 0, 3, 0, 3f, 0.5f);
    }

    @Override
    protected Coach goal(int t, Actor me) {
        if (mixing(t)) return Coach.go(me.pos.x, me.pos.z, "Watch them settle");
        float[] soon = place(real, t + 6), here = place(real, t);
        float length = (float) Math.hypot(soon[0], soon[1]);
        Coach go = Coach.run(soon[0] * (1 - 2.2f / length), soon[1] * (1 - 2.2f / length), "Punch the one with a shadow")
                .lookingAt(here[0], here[1]);
        return me.distanceXZ(here[0], here[1]) <= 3.6f ? go.striking("moon" + real) : go;
    }
}
