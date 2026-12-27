package com.blockforge.chaoscraft.modes.doom.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.IntFunction;

/**
 * The right thing to do when there is a job and things trying to stop it: get on with the job while the way
 * there stays clear, go round what is in the way, and get out of harm's way when neither will do.
 */
final class FiendSteer {
    private static final int HORIZON = 24;
    private static final float[][] MARGIN = {{0, 0}, {0.15f, 0}, {-0.15f, 0}, {0, 0.15f}, {0, -0.15f}};
    private static final float[] DETOURS = {0.6f, -0.6f, 1.2f, -1.2f, 1.9f, -1.9f};

    private final IntFunction<List<Hit>> danger;
    private final Dodger dodger;
    private final Map<UUID, float[]> stands = new HashMap<>();
    private final Map<UUID, Float> turns = new HashMap<>();

    FiendSteer(IntFunction<List<Hit>> danger, int lead) {
        this.danger = danger;
        this.dodger = new Dodger(danger, lead);
    }

    /** What walking to a spot would meet: whether it is safe, and what has to be hopped or ducked. */
    private record Way(boolean clear, int hop, boolean sneak) {}

    Coach steer(int t, Actor me, Coach job, Fence fence) {
        float toX = job.x() == null ? me.pos.x : job.x(), toZ = job.z() == null ? me.pos.z : job.z();
        float speed = job.sprint() ? Sim.SPRINT : Sim.WALK;
        Actor probe = new Actor(me.id);
        Way way = walk(t, me, probe, toX, toZ, speed);
        // Already in the air over a sweep: stay where you took off so it passes under you
        if (me.air > 0.001f && sweptSoon(t, me, probe, 8) && planted(t, me, probe, 14)) {
            return hold(me, false, way.sneak(), job);
        }
        if (!way.clear()) {
            Coach round = detour(t, me, probe, job, toX, toZ, speed, fence);
            if (round != null) {
                stands.remove(me.id);
                return round;
            }
            Coach out = dodger.coach(t, me, fence);
            if (job.strike() != null && out.strike() == null) out = out.striking(job.strike());
            if (job.look() != null) out = out.lookingAt(job.look()[0], job.look()[1]);
            stands.remove(me.id);
            return out;
        }
        // Running along with a low sweep keeps it under your feet: stop, hop it where you are and let it pass
        if (way.hop() <= 8 && planted(t, me, probe, 30)) {
            return hold(me, me.air <= 0.001f && sweptSoon(t, me, probe, 2), way.sneak(), job);
        }
        stands.remove(me.id);
        Coach out = job;
        if (way.hop() <= 2 && me.air <= 0.001f) out = out.andJump();
        if (way.sneak()) out = out.andSneak();
        return out;
    }

    private Way walk(int t, Actor me, Actor probe, float toX, float toZ, float speed) {
        float x = me.pos.x, z = me.pos.z;
        boolean sneak = false;
        int hop = HORIZON;
        List<Hit> before = t > 0 ? danger.apply(t - 1) : List.of();
        for (int k = 0; k < HORIZON; k++) {
            float dx = toX - x, dz = toZ - z;
            float away = (float) Math.hypot(dx, dz);
            if (away > 1e-4f) {
                float step = Math.min(speed, away) / away;
                x += dx * step;
                z += dz * step;
            }
            List<Hit> hits = danger.apply(t + k);
            Hit[] earlier = HitMath.pair(hits, before);
            before = hits;
            for (int i = 0; i < hits.size(); i++) {
                Hit hit = hits.get(i);
                float[] band = band(hit);
                if (band == null) continue;
                if (band[1] <= 0.9f) {
                    // Low enough to hop: just be in the air when it gets here
                    if (k <= 8 && touches(hit, earlier[i], probe, x, z)) hop = Math.min(hop, k);
                } else if (band[0] >= 1.5f) {
                    probe.sneaking = false;
                    if (k <= 3 && touches(hit, earlier[i], probe, x, z)) sneak = true;
                } else if (touches(hit, earlier[i], probe, x, z)) {
                    return new Way(false, hop, sneak);
                }
            }
        }
        return new Way(true, hop, sneak);
    }

    /** A clear few steps that still head more or less for the job, or null when there is none. */
    private Coach detour(int t, Actor me, Actor probe, Coach job, float toX, float toZ, float speed, Fence fence) {
        float dx = toX - me.pos.x, dz = toZ - me.pos.z;
        float away = (float) Math.hypot(dx, dz);
        if (away < 1.5f) return null;
        double heading = Math.atan2(dx, dz);
        float reach = Math.min(4, away);
        Float last = turns.get(me.id);
        for (int i = -1; i < DETOURS.length; i++) {
            // The way taken last tick first, so it does not dither from one side to the other
            if (i < 0 && last == null) continue;
            float turn = i < 0 ? last : DETOURS[i];
            float x = me.pos.x + (float) Math.sin(heading + turn) * reach;
            float z = me.pos.z + (float) Math.cos(heading + turn) * reach;
            if (fence != null && !fence.contains(x, z, -0.3f)) continue;
            Way way = walk(t, me, probe, x, z, speed);
            if (!way.clear()) continue;
            turns.put(me.id, turn);
            return new Coach(x, z, way.hop() <= 2 && me.air <= 0.001f, way.sneak(), job.sprint(), job.tip(),
                    job.look(), job.strike());
        }
        turns.remove(me.id);
        return null;
    }

    /** Stays on one spot, walking back against whatever shoves you off it. */
    private Coach hold(Actor me, boolean jump, boolean sneak, Coach job) {
        float[] stand = stands.computeIfAbsent(me.id, id -> new float[]{me.pos.x, me.pos.z});
        return new Coach(stand[0], stand[1], jump, sneak, false, jump ? "Jump!" : "Let it come", job.look(),
                job.strike());
    }

    /** Whether nothing that cannot be hopped or ducked comes down where you are for a moment. */
    private boolean planted(int t, Actor me, Actor probe, int ticks) {
        for (int k = 0; k < ticks; k++) {
            for (Hit hit : danger.apply(t + k)) {
                float[] band = band(hit);
                if (band != null && band[1] > 0.9f && band[0] < 1.5f && touches(hit, null, probe, me.pos.x, me.pos.z)) {
                    return false;
                }
            }
        }
        return true;
    }

    /** Whether a low sweep reaches where you stand within a few ticks. */
    private boolean sweptSoon(int t, Actor me, Actor probe, int within) {
        for (int k = 0; k <= within; k++) {
            for (Hit hit : danger.apply(t + k)) {
                float[] band = band(hit);
                if (band != null && band[1] <= 0.9f && touches(hit, null, probe, me.pos.x, me.pos.z)) return true;
            }
        }
        return false;
    }

    private static boolean touches(Hit hit, Hit before, Actor probe, float x, float z) {
        for (float[] offset : MARGIN) {
            probe.pos.set(x + offset[0], 0, z + offset[1]);
            if (HitMath.touches(hit, before, probe, List.of())) return true;
        }
        return false;
    }

    /** The heights a zone covers, or null for one that is not about where you stand. */
    private static float[] band(Hit hit) {
        return switch (hit) {
            case Hit.Ring r -> new float[]{r.yMin(), r.yMax()};
            case Hit.Circle c -> new float[]{c.yMin(), c.yMax()};
            case Hit.Sector s -> new float[]{s.yMin(), s.yMax()};
            case Hit.Lane l -> new float[]{l.yMin(), l.yMax()};
            case Hit.Rect r -> new float[]{r.yMin(), r.yMax()};
            default -> null;
        };
    }
}
