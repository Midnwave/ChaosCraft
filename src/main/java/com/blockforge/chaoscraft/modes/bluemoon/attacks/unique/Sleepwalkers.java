package com.blockforge.chaoscraft.modes.bluemoon.attacks.unique;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.bluemoon.attacks.display.MoonJob;

import java.util.ArrayList;
import java.util.List;

import static com.blockforge.chaoscraft.modes.bluemoon.attacks.display.MoonKit.*;

/**
 * The moonsick walk in their sleep, and the moon lifts them off their feet with every swell. One of
 * these is only pretending: it does not rise with the rest.
 */
final class Sleepwalkers extends MoonJob {
    private static final float WAVE = 0.4f;

    private final List<Float> swells = new ArrayList<>();
    private final List<float[]> shards = new ArrayList<>();
    private final Bone[] falling = new Bone[4];
    private Bone[] walkers;
    private Bone moon;
    private float[][] at;
    private int count, rounds, found, gap, roundAt, nextSwell, nextShard, impostor, foundAt = -100, wrongAt = -100;
    private float turn, drift;
    private boolean punished, stirred;
    private Actor blame;

    @Override
    protected void make() {
        count = Math.round(stage.option("walkers"));
        rounds = Math.round(stage.option("rounds"));
        gap = ticks(stage.option("swell-ticks"), 36);
        roundAt = stage.warn();
        nextSwell = stage.warn() + 12;
        nextShard = stage.warn() + 30;
        turn = stage.random.nextFloat() * TAU;
        drift = (stage.random.nextBoolean() ? 1 : -1) * 0.004f * stage.speed();
        impostor = stage.random.nextInt(count);
        at = new float[count][2];
        walkers = new Bone[count];
        float size = stage.size();
        String[] shirts = {"light_blue_wool", "blue_wool", "purple_wool", "cyan_wool", "light_gray_wool", "white_wool"};
        for (int i = 0; i < count; i++) {
            walkers[i] = bone();
            for (int side = -1; side <= 1; side += 2) {
                walkers[i].add(box("black_wool", side * 0.14f * size, 0.35f * size, 0, 0.2f * size, 0.7f * size, 0.2f * size));
                // Arms held out before them, as sleepwalkers do
                walkers[i].add(box(shirts[i], side * 0.34f * size, 1.25f * size, 0.35f * size, 0.16f, 0.16f, 0.75f * size));
            }
            walkers[i].add(box(shirts[i], 0, 1.05f * size, 0, 0.55f * size, 0.7f * size, 0.3f * size));
            walkers[i].add(box("calcite", 0, 1.65f * size, 0, 0.45f * size, 0.45f * size, 0.45f * size));
            walkers[i].add(box("black_concrete", 0, 1.68f * size, 0.23f * size, 0.3f * size, 0.05f, 0.03f));
        }
        moon = bone();
        UniqueKit.greatMoon(moon, "white_concrete", "light_gray_concrete", 2.6f * size, 2);
        for (int i = 0; i < falling.length; i++) {
            falling[i] = bone();
            spike(falling[i], "white_stained_glass", "sea_lantern", 0, 0, 0, 1.2f, 0.6f);
        }
    }

    @Override
    protected float yardRadius() {
        return 11;
    }

    @Override
    protected int window() {
        return Math.round((rounds * (gap * 2 + 60) + 120) * Math.max(1, stage.speed()) * stage.speed());
    }

    @Override
    protected String task() {
        return "Watch them rise with the moon, then punch the one that stays down";
    }

    private void place(int t) {
        for (int i = 0; i < count; i++) {
            float[] spot = around(i, count, 7, turn + drift * t);
            at[i][0] = spot[0];
            at[i][1] = spot[1];
        }
    }

    @Override
    protected void work(int t, Frame f) {
        if (t < stage.warn()) return;
        place(t);
        if (t >= roundAt) {
            for (int i = 0; i < count; i++) f.target("walker" + i, at[i][0], 1.3f, at[i][1], 0.7f);
        }
        if (blame != null) {
            wrongAt = t;
            if (!punished) f.affect(UniqueKit.STATUS, 1, blame.pos.x, blame.pos.z, 0.6f);
            punished = true;
            blame = null;
            f.notice("It was asleep! Watch who stays down", BLOOD);
        }
        if (t >= nextSwell) {
            // The moon draws breath first, so the wave can be seen coming
            swells.add((float) t + 14);
            nextSwell = t + gap;
            replan();
        }
        if (!swells.isEmpty() && last(t) >= roundAt) stirred = true;
        if (t >= nextShard) {
            float[] spot = UniqueKit.ahead(stage.target, 6, 10);
            shards.add(new float[]{t + 30, spot[0], spot[1]});
            nextShard = t + ticks(34, 22);
            replan();
        }
    }

    @Override
    public void onStrike(String id, Actor by) {
        if (now < roundAt) return;
        int which = id.charAt(id.length() - 1) - '0';
        if (which != impostor) {
            if (now - wrongAt > 16) blame = by;
            return;
        }
        found++;
        foundAt = now;
        stage.release(by);
        if (found < rounds) {
            roundAt = now + 24;
            turn += 1 + stage.random.nextFloat() * 4;
            impostor = stage.random.nextInt(count);
            stirred = false;
            // The next swell comes soon after they settle, to show the new one
            nextSwell = Math.max(now + 14, Math.min(nextSwell, now + gap / 2 + 10));
        }
    }

    @Override
    protected boolean done() {
        return found >= rounds;
    }

    @Override
    protected List<Hit> hazards(int t) {
        List<Hit> hits = new ArrayList<>();
        for (float born : swells) {
            float radius = (t - born) * WAVE;
            if (radius >= 0.3f && radius < 12) hits.add(new Hit.Ring(0, 0, radius, 0.75f, 0, 0.55f));
        }
        for (float[] shard : shards) {
            if (t >= shard[0] && t < shard[0] + 3) hits.add(new Hit.Circle(shard[1], shard[2], 1.2f, 0, 3));
        }
        return hits;
    }

    /** The tick of the latest swell that has started, or far in the past. */
    private float last(int t) {
        for (int i = swells.size() - 1; i >= 0; i--) {
            if (swells.get(i) <= t) return swells.get(i);
        }
        return -1000;
    }

    /** How high the moon has lifted them: up over ten ticks, down over twenty. */
    private float lifted(int t) {
        float since = t - last(t);
        return since < 10 ? smooth(since / 10f) : 1 - smooth((since - 10) / 20f);
    }

    @Override
    protected void pose(int t, Frame f) {
        float rise = smooth(t / 24f);
        if (t < stage.warn() || succeeded() || t >= deadline()) place(t);
        float lift = lifted(t);
        for (int i = 0; i < count; i++) {
            float x = at[i][0], z = at[i][1];
            boolean down = i == impostor && t >= roundAt;
            float high = down ? 0 : 1.3f * lift + 0.05f * sin(t * 0.1f + i);
            if (succeeded()) high = smooth((t - succeededAt()) / 20f) * 6;
            float settle = t < roundAt ? smooth(1 - (roundAt - t) / 24f) : 1;
            f.bone(walkers[i]).at(x, high - 3 * (1 - rise), z).rotY(heading(-x, -z) + (down ? 0 : 0.15f * sin(t * 0.05f + i)))
                    .scale(Math.max(0.05f, settle)).rotZ(t - wrongAt < 10 ? 0.15f * sin(t * 2) : 0);
            if (!down && lift > 0.4f && t % 4 == i % 4) f.particle("END_ROD", x, high, z, 2, 0.25f);
            if (t % 6 == 0) dustRing(f, SILVER, x, 0.12f, z, 0.6f, 8);
        }
        float swell = 1 + 0.12f * lift;
        f.bone(moon).at(0, 11 * rise, 0).scale(swell);
        if (t == (int) last(t)) f.sound("block.conduit.activate", 0, 6, 0, 6f, 0.6f);
        if (t == foundAt + 1) {
            f.sound("entity.phantom.death", 0, 2, 0, 3f, 1.7f);
            f.particle("POOF", 0, 1, 0, 1, 0);
            f.notice("Found it: " + found + " of " + rounds, GOLD);
        }
        int slot = 0;
        for (float[] shard : shards) {
            float left = shard[0] - t;
            if (left < -5 || left > 30 || slot >= falling.length) continue;
            f.bone(falling[slot++]).at(shard[1], Math.max(0, left * 0.4f), shard[2]);
            if (left > 0 && t % 5 == 0) dustRing(f, BLOOD, shard[1], 0.15f, shard[2], 1.2f, 12);
            if (left == 0) f.sound("block.glass.break", shard[1], 0.5f, shard[2], 2f, 1.2f);
        }
        for (int i = slot; i < falling.length; i++) f.bone(falling[i]).hide();
        for (float born : swells) {
            float radius = (t - born) * WAVE;
            if (radius >= 0.3f && radius < 11 && t % 2 == 0) {
                dustRing(f, VIOLET, 0, 0.2f, 0, radius, Math.min(40, Math.round(radius * 6) + 6));
            }
        }
        if (t % 4 == 0) UniqueKit.motes(f, stage.random, 10, 4);
    }

    @Override
    protected Coach goal(int t, Actor me) {
        float x = at[impostor][0], z = at[impostor][1];
        // Not until a swell has shown which it is
        if (!stirred || t < roundAt || t - last(t) < 10) {
            return Coach.run(me.pos.x * 0.6f, me.pos.z * 0.6f, "Watch who stays down").lookingAt(x, z);
        }
        Coach go = Coach.run(x * 0.65f, z * 0.65f, "Punch the one that stayed down").lookingAt(x, z);
        return me.distanceXZ(x, z) <= 3.4f ? go.striking("walker" + impostor) : go;
    }
}
