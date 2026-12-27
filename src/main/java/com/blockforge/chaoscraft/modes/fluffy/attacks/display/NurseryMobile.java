package com.blockforge.chaoscraft.modes.fluffy.attacks.display;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.fluffy.attacks.dodge.FluffyShapes;
import com.blockforge.chaoscraft.modes.fluffy.attacks.kit.FluffyYard;
import org.joml.Vector3f;

/**
 * A giant cot mobile hangs over you and begins to turn. Each plush toy swings at its own height: reel
 * low ones are jumped, head-high ones are ducked, and they keep reeling up to change.
 */
final class NurseryMobile extends FluffyYard {
    private static final float HUB = 8;

    private Bone stand, hub;
    private Bone[] toys, arms, cords;
    private boolean[][] low;
    private float[] radius, turn, angle;
    private int count, period, end;

    @Override
    protected float yard() {
        return 6.6f;
    }

    @Override
    protected void make() {
        count = Math.round(stage.option("toys"));
        period = Math.max(46, beat(stage.option("switch-every")));
        end = stage.warn() + beat(stage.option("active-ticks"));

        stand = bone();
        FluffyShapes.add(stand, "stripped_birch_log", 0, 4.6f, 8.2f, 0.7f, 9.2f, 0.7f);
        stand.add(Shapes.beam("stripped_birch_log", new Vector3f(0, 9.2f, 8.2f), new Vector3f(0, 9.6f, 0), 0.5f)
                .ghost());
        FluffyShapes.add(stand, "iron_chain[axis=y]", 0, 8.85f, 0, 0.6f, 1.4f, 0.6f);
        hub = bone();
        FluffyShapes.disc(hub, "white_concrete", 0, 0, 0, 0.8f, 0.3f);
        FluffyShapes.ball(hub, "gold_block", 0, -0.35f, 0, 0.35f);

        toys = new Bone[count];
        arms = new Bone[count];
        cords = new Bone[count];
        radius = new float[count];
        turn = new float[count];
        angle = new float[count];
        String[] wool = {"yellow_wool", "light_blue_wool", "pink_wool", "lime_wool", "red_wool", "purple_wool"};
        int sense = stage.random.nextBoolean() ? 1 : -1;
        for (int i = 0; i < count; i++) {
            radius[i] = 0.55f + i * 5.65f / (count - 1);
            // The outside one goes right round quickly enough that there is no corner to wait in
            float linear = i == count - 1 ? 0.3f : 0.14f + 0.03f * (i % 3);
            turn[i] = Math.min(0.05f, linear / radius[i]) * stage.speed() * (i % 2 == 0 ? sense : -sense);
            angle[i] = stage.random.nextFloat() * 6.28f;
            toys[i] = bone();
            toy(toys[i], i, wool[i % wool.length], 1.0f * size);
            arms[i] = bone();
            FluffyShapes.add(arms[i], "stripped_birch_log", 0, 0, 0.5f, 0.16f, 0.16f, 1);
            cords[i] = bone();
            FluffyShapes.add(cords[i], "white_wool", 0, -0.5f, 0, 0.08f, 1, 0.08f);
        }
        int periods = (end - stage.warn()) / period + 2;
        low = new boolean[periods][count];
        for (int p = 0; p < periods; p++) {
            for (int i = 0; i < count; i++) low[p][i] = stage.random.nextBoolean();
            // The one over the middle always changes, so standing there is never easy
            if (p > 0) low[p][0] = !low[p - 1][0];
        }
        // The outside toy never reels up, so there is no waiting by the fence for a gap
        for (int p = 1; p < periods; p++) low[p][count - 1] = low[0][count - 1];
        boolean skirt = low[0][count - 1];
        dangers.add(stage.warn(), end, t -> {
            float[] at = place(count - 1, t);
            return new Hit.Circle(at[0], at[1], 0.55f * size, skirt ? 0 : 1.55f, skirt ? 0.6f : 2.6f);
        });
        for (int i = 0; i < count - 1; i++) {
            int toy = i;
            for (int p = 0; p < periods; p++) {
                int from = stage.warn() + p * period;
                int start = Math.min(end, from + (p == 0 ? 0 : 10));
                int stop = Math.min(end, from + period - 16);
                boolean down = low[p][i];
                dangers.add(start, stop, t -> {
                    float[] at = place(toy, t);
                    return new Hit.Circle(at[0], at[1], 0.55f * size, down ? 0 : 1.55f, down ? 0.6f : 2.6f);
                });
            }
        }
    }

    private static void toy(Bone b, int kind, String wool, float s) {
        switch (kind % 6) {
            case 0 -> {
                for (int i = 0; i < 4; i++) {
                    b.add(FluffyShapes.box(wool, 0, 0, 0, 1.15f * s, 0.3f * s, 0.35f * s).rotZ(i * Math.PI / 4));
                }
                FluffyShapes.ball(b, wool, 0, 0, 0, 0.35f * s);
                FluffyShapes.add(b, "black_concrete", -0.15f * s, 0.05f, 0.45f * s, 0.1f, 0.14f, 0.06f);
                FluffyShapes.add(b, "black_concrete", 0.15f * s, 0.05f, 0.45f * s, 0.1f, 0.14f, 0.06f);
            }
            case 1 -> {
                for (int i = -3; i <= 3; i++) {
                    double a = i * 0.42 - Math.PI / 2;
                    float thick = (0.45f - Math.abs(i) * 0.09f) * s;
                    FluffyShapes.add(b, wool, (float) Math.cos(a + Math.PI / 2) * -0.1f * s + (float) Math.abs(i) * 0.08f
                            * s - 0.1f * s, i * 0.17f * s, 0, thick, 0.25f * s, thick);
                }
            }
            case 2 -> {
                FluffyShapes.ball(b, wool, 0, -0.1f * s, 0, 0.42f * s);
                FluffyShapes.ball(b, wool, 0, 0.38f * s, 0.05f * s, 0.26f * s);
                for (int side = -1; side <= 1; side += 2) {
                    b.add(FluffyShapes.box(wool, side * 0.14f * s, 0.78f * s, 0, 0.13f * s, 0.45f * s, 0.1f * s)
                            .rotZ(-side * 0.25));
                    FluffyShapes.add(b, "black_concrete", side * 0.1f * s, 0.42f * s, 0.3f * s, 0.07f, 0.09f, 0.05f);
                }
            }
            case 3 -> FluffyShapes.duck(b, 0.6f * s);
            case 4 -> {
                for (int side = -1; side <= 1; side += 2) {
                    FluffyShapes.ball(b, wool, side * 0.24f * s, 0.18f * s, 0, 0.3f * s);
                }
                b.add(FluffyShapes.box(wool, 0, -0.08f * s, 0, 0.62f * s, 0.62f * s, 0.42f * s).rotZ(Math.PI / 4));
            }
            default -> {
                FluffyShapes.ball(b, "white_wool", 0, 0, 0, 0.4f * s);
                FluffyShapes.ball(b, "white_wool", -0.38f * s, -0.08f * s, 0, 0.28f * s);
                FluffyShapes.ball(b, "white_wool", 0.38f * s, -0.08f * s, 0, 0.3f * s);
                FluffyShapes.add(b, wool, 0, -0.48f * s, 0, 0.12f, 0.3f * s, 0.12f);
            }
        }
    }

    private float[] place(int i, int t) {
        float a = angle[i] + (t - stage.warn()) * turn[i];
        // The outside one keeps to the rim so its sweep never misses someone at the fence
        float r = i == count - 1 ? radius[i] + 0.15f : radius[i] + sin(t * 0.04 + i * 1.3) * 0.4f;
        return new float[]{sin(a) * r, cos(a) * r, a, r};
    }

    private float height(int i, int t) {
        int since = t - stage.warn();
        if (since < 0) {
            return lerp(6, low[0][i] ? 0.5f : 2.1f, smooth((t - 4) / (float) Math.max(8, stage.warn() - 6)));
        }
        int p = Math.min(low.length - 1, since / period);
        int into = since % period;
        float mine = low[p][i] ? 0.5f : 2.1f;
        if (i == count - 1) return mine;
        if (p > 0 && into < 10) return lerp(5, mine, into / 10f);
        if (into >= period - 16) return lerp(mine, 5, smooth((into - (period - 16)) / 6f));
        return mine;
    }

    @Override
    public Coach coach(int t, Actor me) {
        return rehearse(t, me);
    }

    @Override
    public int duration() {
        return end + 24;
    }

    @Override
    protected void play(int t, Frame f) {
        float rise = smooth(t / 18f);
        float lift = (1 - rise) * 5 + (t > end ? smooth((t - end) / 20f) * 6 : 0);
        f.bone(stand).at(0, -9 * (1 - rise), 0);
        f.bone(hub).at(0, HUB + lift, 0).rotY(t * 0.03);
        for (int i = 0; i < count; i++) {
            float[] at = place(i, Math.max(stage.warn(), t));
            float y = height(i, t) + lift;
            f.bone(toys[i]).at(at[0], y, at[1]).rotY(at[2] + Math.PI);
            f.bone(arms[i]).at(0, HUB - 0.3f + lift, 0).rotY(at[2]).scale(1, 1, at[3]);
            f.bone(cords[i]).at(at[0], HUB - 0.35f + lift, at[1]).scale(1, Math.max(0.1f, HUB - 0.8f - y + lift), 1);
            int into = (t - stage.warn()) % period;
            if (t > stage.warn() && t < end && into == period - 16 && i == 0) {
                f.sound("block.ladder.step", 0, 4, 0, 3f, 0.6f);
                f.sound("block.note_block.chime", 0, 6, 0, 3f, 1.4f);
            }
            if (t > stage.warn() && t < end && t % 5 == i % 5) {
                boolean down = height(i, t) < 1;
                f.dust(down ? 0xFF6FB5 : 0x6FC8FF, at[0], 0.1f, at[1], 3, 0.2f, 1.3f);
            }
        }
        if (t > stage.warn() && t < end && t % 9 == 0) {
            float[] tune = {0.94f, 1.12f, 1.25f, 1.41f, 1.25f, 1.12f, 0.94f, 0.84f};
            f.sound("block.note_block.bell", 0, HUB, 0, 2f, tune[t / 9 % tune.length]);
        }
        if (t == end) f.particle("END_ROD", 0, 3, 0, 40, 3f);
    }
}
