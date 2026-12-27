package com.blockforge.chaoscraft.modes.bluemoon.attacks.unique;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.bluemoon.attacks.display.MoonJob;

import java.util.ArrayList;
import java.util.List;

import static com.blockforge.chaoscraft.modes.bluemoon.attacks.display.MoonKit.*;

/**
 * The moon has broken and its pieces hang just out of reach. Leap for them: every third one caught
 * takes a little of the sickness that lets you leap so high.
 */
final class MoonShards extends MoonJob {
    private static final float WAVE = 0.3f;
    private static final float HIGH = 2.7f;

    private final List<float[]> shards = new ArrayList<>();
    private final List<Float> pulses = new ArrayList<>();
    private final List<float[]> chunks = new ArrayList<>();
    private final Bone[] falling = new Bone[4];
    private Bone[] pieces, slices;
    private Bone rim;
    private int count, caught, ringGap, chunkGap, nextRing, nextChunk;

    @Override
    protected void make() {
        count = Math.round(stage.option("shards"));
        ringGap = ticks(stage.option("ring-gap-ticks"), 34);
        chunkGap = ticks(stage.option("chunk-gap-ticks"), 22);
        nextRing = stage.warn() + 24;
        nextChunk = stage.warn() + 30;
        float turn = stage.random.nextFloat() * TAU;
        pieces = new Bone[count];
        slices = new Bone[count];
        for (int i = 0; i < count; i++) {
            float[] spot = around(i, count, 4.5f + stage.random.nextFloat() * 3.5f,
                    turn + stage.random.nextFloat() * 0.4f);
            // {x, z, tick it was caught}
            shards.add(new float[]{spot[0], spot[1], -1});
            pieces[i] = bone();
            pieces[i].add(box("sea_lantern", 0, 0, 0, 0.3f, 0.75f, 0.3f).rotZ(0.5));
            pieces[i].add(box("white_stained_glass", 0, 0, 0, 0.55f, 0.9f, 0.3f).rotZ(0.5));
            pieces[i].add(box("end_stone", 0.2f, -0.3f, 0, 0.3f, 0.3f, 0.32f).rotZ(0.9));
            slices[i] = bone();
            // One upright slice of the whole moon, its ends rounded off
            float width = 4f * stage.size() / count;
            float off = (i + 0.5f) / count * 2 - 1;
            float tall = 4f * stage.size() * (float) Math.sqrt(Math.max(0.15f, 1 - off * off));
            slices[i].add(box(i % 2 == 0 ? "white_concrete" : "calcite", off * 2f * stage.size(), 0, 0,
                    width * 1.02f, tall, 0.35f));
        }
        rim = ring(bone(), "light_blue_stained_glass", 2.4f * stage.size(), 26, 0.25f, 0.2f, 0);
        for (int i = 0; i < falling.length; i++) {
            falling[i] = bone();
            orb(falling[i], "calcite", 0.6f, 0, 0, 0);
        }
    }

    @Override
    protected float yardRadius() {
        return 11;
    }

    @Override
    protected int window() {
        return Math.round((count * 80 + 260) * Math.max(1, stage.speed()));
    }

    @Override
    protected String task() {
        return "Leap for the shards of the moon, and jump the waves";
    }

    @Override
    protected void work(int t, Frame f) {
        if (t >= stage.warn()) {
            for (int i = 0; i < count; i++) {
                float[] shard = shards.get(i);
                if (shard[2] >= 0) continue;
                for (Actor actor : stage.actors) {
                    if (actor.air > 0.45f && actor.distanceXZ(shard[0], shard[1]) <= 1.15f) {
                        shard[2] = t;
                        caught++;
                        if (caught % 3 == 0) stage.release(actor);
                        chime(f, shard[0], HIGH, shard[1], 3f, 0.8f + caught * 0.12f);
                        burst(f, shard[0], HIGH, shard[1], 0.8f);
                        break;
                    }
                }
            }
        }
        if (t >= nextRing) {
            pulses.add((float) t + 14);
            nextRing = t + ringGap;
            replan();
        }
        if (t >= nextChunk) {
            float[] at = UniqueKit.ahead(stage.target, 6, 10);
            chunks.add(new float[]{t + 30, at[0], at[1]});
            nextChunk = t + chunkGap;
            replan();
        }
    }

    @Override
    protected boolean done() {
        return caught >= count;
    }

    @Override
    protected List<Hit> hazards(int t) {
        List<Hit> hits = new ArrayList<>();
        for (float born : pulses) {
            float radius = (t - born) * WAVE;
            if (radius >= 0.3f && radius < 12) hits.add(new Hit.Ring(0, 0, radius, 0.75f, 0, 0.55f));
        }
        for (float[] chunk : chunks) {
            if (t >= chunk[0] && t < chunk[0] + 3) hits.add(new Hit.Circle(chunk[1], chunk[2], 1.25f, 0, 3));
        }
        return hits;
    }

    @Override
    protected void pose(int t, Frame f) {
        float rise = smooth(t / 24f);
        for (int i = 0; i < count; i++) {
            float[] shard = shards.get(i);
            float x = shard[0], z = shard[1];
            if (shard[2] < 0) {
                float bob = 0.15f * sin(t * 0.09f + i * 2);
                f.bone(pieces[i]).at(x, HIGH * rise + bob, z).rotY(t * 0.05 + i);
                f.bone(slices[i]).hide();
                if (t % 6 == i % 6) {
                    f.particle("END_ROD", x, HIGH, z, 1, 0.3f);
                    dustRing(f, GOLD, x, 0.12f, z, 1f, 10);
                }
            } else {
                float home = smooth((t - shard[2]) / 18f);
                if (home < 1) f.bone(pieces[i]).at(x * (1 - home), lerp(HIGH, 8, home), z * (1 - home)).rotY(t * 0.5);
                else f.bone(pieces[i]).hide();
                if (home >= 1) f.bone(slices[i]).at(0, 8.5f, 0);
                else f.bone(slices[i]).hide();
            }
        }
        f.bone(rim).at(0, 8.5f * rise, 0).rotX(PI / 2);
        if (t == succeededAt() + 1 && succeeded()) f.notice("The moon is whole", SILVER);
        int slot = 0;
        for (float[] chunk : chunks) {
            float left = chunk[0] - t;
            if (left < -5 || left > 30 || slot >= falling.length) continue;
            f.bone(falling[slot++]).at(chunk[1], Math.max(0.3f, left * 0.4f), chunk[2]).rotZ(t * 0.3);
            if (left > 0 && t % 5 == 0) dustRing(f, BLOOD, chunk[1], 0.15f, chunk[2], 1.25f, 12);
            if (left == 0) burst(f, chunk[1], 0.3f, chunk[2], 1.2f);
        }
        for (int i = slot; i < falling.length; i++) f.bone(falling[i]).hide();
        for (float born : pulses) {
            float radius = (t - born) * WAVE;
            if (radius >= 0.3f && radius < 11 && t % 2 == 0) {
                dustRing(f, TIDE, 0, 0.2f, 0, radius, Math.min(40, Math.round(radius * 6) + 6));
            }
            if (t == (int) born) f.sound("block.conduit.attack.target", 0, 1, 0, 3f, 0.8f);
        }
        if (t % 4 == 0) UniqueKit.motes(f, stage.random, 10, 4);
    }

    /** A wave about to pass under this spot: not the moment for a leap. */
    private boolean waveSoon(int t, Actor me) {
        float out = (float) Math.hypot(me.pos.x, me.pos.z);
        for (int k = 0; k <= 17; k++) {
            for (Hit hit : hurting(t + k)) {
                if (hit instanceof Hit.Ring ring && Math.abs(out - ring.radius()) < ring.width() + 0.6f) return true;
            }
        }
        return false;
    }

    private float[] nearest(Actor me) {
        float[] best = null;
        for (float[] shard : shards) {
            if (shard[2] < 0 && (best == null
                    || me.distanceXZ(shard[0], shard[1]) < me.distanceXZ(best[0], best[1]))) best = shard;
        }
        return best;
    }

    @Override
    protected Coach goal(int t, Actor me) {
        float[] next = nearest(me);
        return next == null ? Coach.NONE : Coach.run(next[0], next[1], "Leap for the shard");
    }

    @Override
    public Coach coach(int t, Actor me) {
        Coach way = super.coach(t, me);
        float[] next = nearest(me);
        if (next == null || way.jump() || me.air > 0.001f || me.distanceXZ(next[0], next[1]) > 0.8f
                || waveSoon(t, me)) return way;
        return way.andJump();
    }
}
