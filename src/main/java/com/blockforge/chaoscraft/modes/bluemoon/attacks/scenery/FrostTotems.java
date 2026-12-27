package com.blockforge.chaoscraft.modes.bluemoon.attacks.scenery;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.bluemoon.attacks.display.MoonJob;

import java.util.ArrayList;
import java.util.List;

import static com.blockforge.chaoscraft.modes.bluemoon.attacks.display.MoonKit.*;

/**
 * Totems of ice call the blizzard. Smash every one of them while snow boulders come rolling through and
 * the wind shoves you about.
 */
final class FrostTotems extends MoonJob {
    private static final float OUT = 8.5f, EDGE = 12.5f;

    private final Tasks.WeakPoints points = new Tasks.WeakPoints();
    private final List<float[]> boulders = new ArrayList<>();
    private final Bone[] balls = new Bone[6];
    private Bone[] totems, rubble;
    private Bone woods;
    private float[][] spots;
    private boolean[] down;
    private int count, punches, fallen, nextBall, gap;
    private float roll, gust;

    @Override
    protected void make() {
        count = Math.round(stage.option("totems"));
        punches = Math.round(stage.option("punches"));
        gap = ticks(stage.option("boulder-gap-ticks"), 22);
        roll = 0.2f * clamp(stage.speed(), 0.8f, 1.3f);
        nextBall = stage.warn();
        float turn = stage.random.nextFloat() * TAU;
        spots = new float[count][];
        down = new boolean[count];
        totems = new Bone[count];
        rubble = new Bone[count];
        float s = clamp(stage.size(), 0.8f, 1.3f);
        for (int i = 0; i < count; i++) {
            spots[i] = around(i, count, OUT, turn);
            points.add("totem" + i, spots[i][0], 1.5f, spots[i][1], 0.9f, punches);
            totems[i] = bone();
            totems[i].add(box("packed_ice", 0, 0.45f, 0, 1.5f * s, 0.9f, 1.5f * s));
            totems[i].add(box("blue_ice", 0, 1.4f, 0, 1.05f * s, 1f, 1.05f * s).rotY(PI / 4));
            totems[i].add(box("snow_block", 0, 2.45f, 0, 1.3f * s, 1.1f, 1.3f * s));
            // The face looks to the middle, which is local -z
            totems[i].add(box("sea_lantern", -0.3f * s, 2.6f, -0.66f * s, 0.22f, 0.22f, 0.1f));
            totems[i].add(box("sea_lantern", 0.3f * s, 2.6f, -0.66f * s, 0.22f, 0.22f, 0.1f));
            totems[i].add(box("black_concrete", 0, 2.18f, -0.66f * s, 0.6f, 0.14f, 0.08f));
            totems[i].add(box("prismarine", -0.75f * s, 3.2f, 0, 0.3f, 1.1f, 0.3f).rotZ(0.6));
            totems[i].add(box("prismarine", 0.75f * s, 3.2f, 0, 0.3f, 1.1f, 0.3f).rotZ(-0.6));
            rubble[i] = bone();
            for (int k = 0; k < 5; k++) {
                float q = TAU * k / 5;
                rubble[i].add(box(k % 2 == 0 ? "packed_ice" : "snow_block", sin(q) * 0.8f, 0.2f, cos(q) * 0.8f,
                        0.6f, 0.4f, 0.5f).rotY(q).rotZ(0.4));
            }
        }
        for (int i = 0; i < balls.length; i++) {
            balls[i] = bone();
            orb(balls[i], "snow_block", 0.8f, 0, 0, 0);
            balls[i].add(box("blue_ice", 0.5f, 0.3f, 0.3f, 0.45f, 0.45f, 0.45f).rotY(0.6));
            balls[i].add(box("packed_ice", -0.4f, -0.3f, -0.4f, 0.5f, 0.5f, 0.5f).rotX(0.6));
        }
        woods = bone();
        Frostland.trees(woods, stage.random, 14.5f, 15);
    }

    @Override
    protected float yardRadius() {
        return 13;
    }

    @Override
    protected int window() {
        return count * (70 + punches * 10) + 220;
    }

    @Override
    protected String task() {
        return "Smash the ice totems! Dodge the boulders";
    }

    private float[] at(float[] ball, int t) {
        float gone = (t - ball[0] - 24) * roll;
        return new float[]{ball[1] + ball[3] * gone, ball[2] + ball[4] * gone};
    }

    @Override
    protected List<Hit> hazards(int t) {
        List<Hit> hits = new ArrayList<>();
        for (float[] ball : boulders) {
            if (t < ball[0] + 24 || (t - ball[0] - 24) * roll > EDGE * 2) continue;
            float[] at = at(ball, t);
            hits.add(new Hit.Circle(at[0], at[1], 0.95f, 0, 2.2f));
        }
        return hits;
    }

    @Override
    protected void work(int t, Frame f) {
        points.declare(f);
        if (t >= nextBall) {
            float a = stage.random.nextFloat() * TAU;
            float x = sin(a) * EDGE, z = cos(a) * EDGE;
            float dx = stage.target.pos.x - x, dz = stage.target.pos.z - z;
            float length = Math.max(0.1f, (float) Math.hypot(dx, dz));
            boulders.add(new float[]{t, x, z, dx / length, dz / length});
            nextBall = t + gap;
            replan();
            f.sound("block.snow.break", x, 1, z, 5f, 0.5f);
        }
        // The wind never shoves anyone into a boulder: it waits for a clear moment
        if (t >= stage.warn() && (t - stage.warn()) % 90 == 45 && clear(t)) {
            gust = stage.random.nextFloat() * TAU;
            f.push(0, 0, 14, sin(gust) * 0.16f, 0, cos(gust) * 0.16f);
            f.sound("entity.breeze.shoot", -sin(gust) * 10, 2, -cos(gust) * 10, 6f, 0.5f);
            for (int i = 0; i < 30; i++) {
                float r = (stage.random.nextFloat() - 0.5f) * 22, along = (stage.random.nextFloat() - 0.5f) * 20;
                f.particle("CLOUD", sin(gust) * along + cos(gust) * r, 0.6f + stage.random.nextFloat() * 2,
                        cos(gust) * along - sin(gust) * r, 2, 0.3f);
            }
        }
    }

    /** Whether no boulder comes near anyone in the next second. */
    private boolean clear(int t) {
        for (int k = 0; k <= 20; k += 4) {
            for (Hit hit : hazards(t + k)) {
                if (!(hit instanceof Hit.Circle ball)) continue;
                for (Actor actor : stage.actors) {
                    if (actor.distanceXZ(ball.x(), ball.z()) < 3) return false;
                }
            }
        }
        return true;
    }

    @Override
    public void onStrike(String id, Actor by) {
        if (!points.strike(id, now)) return;
        for (int i = 0; i < count; i++) {
            if (!id.equals("totem" + i)) continue;
            if (points.broken(id) && !down[i]) {
                down[i] = true;
                fallen++;
            }
        }
    }

    @Override
    protected boolean done() {
        return fallen >= count;
    }

    @Override
    protected void pose(int t, Frame f) {
        float rise = smooth(t / 26f);
        f.bone(woods).at(0, -5 * (1 - rise), 0);
        for (int i = 0; i < count; i++) {
            float x = spots[i][0], z = spots[i][1], face = heading(x, z);
            if (!down[i]) {
                float hurt = 1 - points.health("totem" + i) / (float) punches;
                f.bone(totems[i]).at(x, -4 * (1 - rise), z).rotY(face).rotZ(hurt * 0.22f * sin(t * 0.9));
                f.bone(rubble[i]).hide();
                if (hurt > 0 && t % 6 == 0) f.particle("SNOWFLAKE", x, 2, z, Math.round(hurt * 12), 0.6f);
                for (int k = 0; k < 4; k++) {
                    float q = t * 0.12f + TAU * k / 4 + i;
                    f.prop("flake" + i + "_" + k, "item:snowball", x + sin(q) * 1.5f, 2.6f + 0.6f * sin(q * 1.7),
                            z + cos(q) * 1.5f, q, 0.8f);
                }
                if (t % 9 == 0) f.particle("END_ROD", x, 3.6f, z, 2, 0.3f);
            } else {
                f.bone(totems[i]).hide();
                f.bone(rubble[i]).at(x, 0, z);
            }
        }
        f.prop("breeze", "mob:breeze", sin(t * 0.04) * 3, 6, cos(t * 0.04) * 3, t * 0.1f, 2f);
        int slot = 0;
        for (float[] ball : boulders) {
            float gone = (t - ball[0] - 24) * roll;
            if (t < ball[0] || gone > EDGE * 2 || slot >= balls.length) continue;
            float[] at = at(ball, Math.max(t, (int) ball[0] + 24));
            f.bone(balls[slot++]).at(at[0], 0.8f - 2 * Math.max(0, 1 - (t - ball[0]) / 18f), at[1])
                    .rotY(heading(ball[3], ball[4])).rotX(Math.max(0, gone) / 0.8f);
            if (t % 3 == 0) f.particle("SNOWFLAKE", at[0], 0.4f, at[1], 6, 0.6f);
            if (t < ball[0] + 24 && t % 4 == 0) {
                for (int k = 2; k < 12; k += 2) {
                    f.dust(FROST, ball[1] + ball[3] * k, 0.2f, ball[2] + ball[4] * k, 2, 0.15f, 1.2f);
                }
            }
        }
        for (int i = slot; i < balls.length; i++) f.bone(balls[i]).hide();
        if (t % 2 == 0) Frostland.flurry(f, stage.random, 13, succeeded() ? 4 : 16);
        if (t == 2) f.sound("entity.ender_dragon.growl", 0, 6, 0, 2f, 1.7f);
    }

    @Override
    protected Coach goal(int t, Actor me) {
        return points.coach(me, "Smash the totem");
    }
}
