package com.blockforge.chaoscraft.modes.bluemoon.attacks.unique;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.bluemoon.attacks.display.MoonJob;

import java.util.ArrayList;
import java.util.List;

import static com.blockforge.chaoscraft.modes.bluemoon.attacks.display.MoonKit.*;

/**
 * The moon's heart has fallen. Its shell parts only just after it beats, and every beat flashes four
 * roots of light along the ground. A moonsick fist strikes it twice as hard, and leaves the sickness in it.
 */
final class MoonHeart extends MoonJob {
    private static final float ROOT = 11;

    private final List<float[]> beats = new ArrayList<>();
    private final List<float[]> ice = new ArrayList<>();
    private final Bone[] plates = new Bone[4];
    private final Bone[] shards = new Bone[4];
    private Bone core, henge;
    private int need, landed, beat, open, iceGap, nextBeat, nextIce, struckBeat = -1, hurtAt = -100;
    private float x, z, fromX, fromZ;
    private int movedAt = -100;

    @Override
    protected void make() {
        need = Math.round(stage.option("hits"));
        beat = ticks(stage.option("beat-ticks"), 30);
        open = Math.max(16, beat / 2);
        iceGap = ticks(stage.option("ice-gap-ticks"), 22);
        nextBeat = stage.warn() + 16;
        nextIce = stage.warn() + 30;
        float[] spot = UniqueKit.spot(stage.random, 6.2f, 7.5f, 0, 0, 6);
        x = fromX = spot[0];
        z = fromZ = spot[1];
        float size = stage.size();
        core = bone();
        core.add(box("sea_lantern", 0, 0, 0, 0.8f * size, 0.9f * size, 0.8f * size).rotY(PI / 4));
        core.add(box("amethyst_block", 0, 0, 0, 1f * size, 0.45f, 1f * size));
        core.add(box("light_blue_stained_glass", 0, 0, 0, 1.15f * size, 1.3f * size, 1.15f * size));
        for (int i = 0; i < 4; i++) {
            plates[i] = bone();
            plates[i].add(box("crying_obsidian", 0, 0, 0.72f * size, 1.1f * size, 1.3f * size, 0.22f));
            plates[i].add(box("obsidian", 0, 0.78f * size, 0.55f * size, 0.8f * size, 0.3f, 0.45f));
            plates[i].add(box("obsidian", 0, -0.78f * size, 0.55f * size, 0.8f * size, 0.3f, 0.45f));
        }
        for (int i = 0; i < shards.length; i++) {
            shards[i] = bone();
            spike(shards[i], "packed_ice", "blue_ice", 0, 0, 0, 1.3f, 0.7f);
        }
        henge = UniqueKit.henge(bone(), 13.4f, 12);
    }

    @Override
    protected float yardRadius() {
        return 12;
    }

    @Override
    protected int window() {
        // A beat for each strike and a few over, since each time it moves a beat or two goes by
        return Math.round(((need + 3) * beat + 300) * stage.speed());
    }

    @Override
    protected String task() {
        return "Strike the moon's heart when its shell opens. Jump its roots of light";
    }

    /** Whether the shell is apart on this tick, and has not been struck since it opened. */
    private boolean exposed(int t) {
        for (int i = beats.size() - 1; i >= 0; i--) {
            int since = t - (int) beats.get(i)[0];
            if (since >= 4 && since < 4 + open) return struckBeat != i && t - movedAt > 14;
        }
        return false;
    }

    private int lastBeat(int t) {
        for (int i = beats.size() - 1; i >= 0; i--) {
            if (t >= beats.get(i)[0]) return i;
        }
        return -1;
    }

    @Override
    protected void work(int t, Frame f) {
        if (t >= nextBeat - 20 && t >= stage.warn() - 4) {
            // Every other beat reaches for whoever is there; the next falls between
            float aim = heading(stage.target.pos.x - x, stage.target.pos.z - z) + (beats.size() % 2) * PI / 4;
            beats.add(new float[]{nextBeat, x, z, aim});
            nextBeat += beat;
            replan();
        }
        if (t >= nextIce) {
            float[] at = UniqueKit.ahead(stage.target, 6, 11);
            ice.add(new float[]{t + 30, at[0], at[1]});
            nextIce = t + iceGap;
            replan();
        }
        if (exposed(t)) f.target("heart", x, 1.5f, z, 0.9f);
    }

    @Override
    public void onStrike(String id, Actor by) {
        if (!exposed(now)) return;
        struckBeat = lastBeat(now);
        hurtAt = now;
        int before = landed;
        landed++;
        if (stage.stacks(by) > 0) {
            // The sickness goes out of the fist and into the stone
            landed++;
            stage.release(by);
        }
        if (landed < need && before / 2 != landed / 2) {
            float[] next = UniqueKit.spot(stage.random, 5.5f, 7.5f, x, z, 6);
            fromX = x;
            fromZ = z;
            x = next[0];
            z = next[1];
            movedAt = now;
            // Its waves die with it, and it is a full beat before it finds its rhythm again
            beats.clear();
            struckBeat = -1;
            nextBeat = now + Math.max(34, beat);
            replan();
        }
    }

    @Override
    protected boolean done() {
        if (landed < need) return false;
        UniqueKit.relieve(stage);
        return true;
    }

    @Override
    protected List<Hit> hazards(int t) {
        List<Hit> hits = new ArrayList<>();
        for (float[] pulse : beats) {
            if (t < pulse[0] || t >= pulse[0] + 3) continue;
            for (int k = 0; k < 4; k++) {
                float a = pulse[3] + k * PI / 2;
                hits.add(new Hit.Lane(pulse[1], pulse[2], pulse[1] + sin(a) * ROOT, pulse[2] + cos(a) * ROOT,
                        0.6f, 0, 0.4f));
            }
        }
        for (float[] shard : ice) {
            if (t >= shard[0] && t < shard[0] + 3) hits.add(new Hit.Circle(shard[1], shard[2], 1.2f, 0, 3));
        }
        return hits;
    }

    @Override
    protected void pose(int t, Frame f) {
        float rise = smooth(t / 20f);
        f.bone(henge).at(0, -4.5f * (1 - rise), 0);
        float moved = smooth((t - movedAt) / 14f);
        float hx = lerp(fromX, x, moved), hz = lerp(fromZ, z, moved);
        float high = 1.5f + sin(PI * moved) * 2.5f - 4 * (1 - rise);
        int since = lastBeat(t) < 0 ? 99 : t - (int) beats.get(lastBeat(t))[0];
        float thump = since < 6 ? 0.35f * (1 - since / 6f) : 0;
        boolean parted = exposed(t);
        float gap = parted ? 0.55f : since < 4 + open ? 0.15f : 0;
        if (succeeded()) {
            float away = smooth((t - succeededAt()) / 20f);
            f.bone(core).at(hx, high + 9 * away, hz).rotY(t * 0.4).scale(1 - 0.7f * away);
            for (Bone plate : plates) f.bone(plate).hide();
        } else {
            f.bone(core).at(hx, high, hz).rotY(t * 0.04).scale(1 + thump);
            for (int i = 0; i < 4; i++) {
                float a = TAU * i / 4 + t * 0.015f;
                f.bone(plates[i]).at(hx + sin(a) * gap, high, hz + cos(a) * gap).rotY(a)
                        .rotX(parted ? 0.35f : 0).rotZ(t - hurtAt < 8 ? 0.2f * sin(t * 3) : 0);
            }
        }
        if (parted && t % 3 == 0) {
            f.particle("END_ROD", hx, high, hz, 4, 0.5f);
            dustRing(f, GOLD, hx, 0.15f, hz, 1.6f, 14);
        }
        if (since == 0) {
            f.sound("entity.warden.heartbeat", hx, 1, hz, 6f, 0.8f);
            f.sound("block.amethyst_block.resonate", hx, 1, hz, 4f, 0.6f);
        }
        if (t == hurtAt + 1) {
            burst(f, hx, high, hz, 1.6f);
            f.notice(Math.min(landed, need) + " of " + need, GOLD);
        }
        int slot = 0;
        for (float[] shard : ice) {
            float left = shard[0] - t;
            if (left < -5 || left > 30 || slot >= shards.length) continue;
            f.bone(shards[slot++]).at(shard[1], Math.max(0, left * 0.4f), shard[2]);
            if (left > 0 && t % 5 == 0) dustRing(f, FROST, shard[1], 0.15f, shard[2], 1.2f, 12);
            if (left == 0) f.sound("block.glass.break", shard[1], 0.5f, shard[2], 2f, 0.7f);
        }
        for (int i = slot; i < shards.length; i++) f.bone(shards[i]).hide();
        for (float[] pulse : beats) {
            float left = pulse[0] - t;
            if (left > 16 || left < -4) continue;
            for (int k = 0; k < 4; k++) {
                float a = pulse[3] + k * PI / 2;
                float ex = pulse[1] + sin(a) * ROOT, ez = pulse[2] + cos(a) * ROOT;
                if (left > 0 && t % 4 == 0) dustLine(f, VIOLET, pulse[1], 0.15f, pulse[2], ex, 0.15f, ez, 14);
                if (left == 0) {
                    dustLine(f, SILVER, pulse[1], 0.4f, pulse[2], ex, 0.4f, ez, 24);
                    for (int i = 2; i <= 10; i += 2) {
                        f.particle("END_ROD", pulse[1] + sin(a) * i, 0.3f, pulse[2] + cos(a) * i, 3, 0.15f);
                    }
                }
            }
        }
        if (t % 4 == 0) UniqueKit.motes(f, stage.random, 11, 4);
    }

    @Override
    public Coach coach(int t, Actor me) {
        Coach way = super.coach(t, me);
        if (way.x() == null || me.air > 0.001f) return way;
        // A root already lit cannot be jumped any more, so never step onto one: wait for it to go out
        float dx = way.x() - me.pos.x, dz = way.z() - me.pos.z;
        float left = Math.max(0.001f, (float) Math.hypot(dx, dz));
        float step = Math.min(0.28f, left) / left;
        Actor next = new Actor(me.id);
        next.pos.set(me.pos.x + dx * step, 0, me.pos.z + dz * step);
        for (Hit hit : hurting(t)) {
            if (!HitMath.touches(hit, hit, next, List.of()) || HitMath.touches(hit, hit, me, List.of())) continue;
            Coach wait = new Coach(me.pos.x, me.pos.z, false, false, false, way.tip());
            if (way.look() != null) wait = wait.lookingAt(way.look()[0], way.look()[1]);
            return way.strike() == null ? wait : wait.striking(way.strike());
        }
        return way;
    }

    @Override
    protected Coach goal(int t, Actor me) {
        float out = (float) Math.hypot(x, z);
        float stand = (out - 2.4f) / out;
        Coach go = Coach.run(x * stand, z * stand, "Strike the heart as it opens").lookingAt(x, z);
        return exposed(t) && me.distanceXZ(x, z) <= 3.5f ? go.striking("heart") : go;
    }
}
