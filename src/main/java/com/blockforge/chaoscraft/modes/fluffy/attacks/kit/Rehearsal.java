package com.blockforge.chaoscraft.modes.fluffy.attacks.kit;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.IntFunction;

/**
 * A coach for yards where several things arrive at once: it plays each spot forward with a player's own
 * walking, jumping and sneaking (no sneaking in mid air), so it never hops into something it must duck.
 */
public final class Rehearsal {
    /** Height of the feet on each tick of a jump, landing included, worked out the way the game does it. */
    private static final float[] HOP = new float[12];
    private static final int HORIZON = 34;

    static {
        float air = 0, rise = 0.42f;
        for (int i = 0; i < HOP.length; i++) {
            air = Math.max(0, air + rise);
            rise = (rise - 0.08f) * 0.98f;
            HOP[i] = air;
        }
    }

    private final IntFunction<List<Hit>> zones;
    private final Map<UUID, float[]> plans = new HashMap<>();

    public Rehearsal(IntFunction<List<Hit>> zones) {
        this.zones = zones;
    }

    private static final class Try {
        int lasted;
        boolean jump, sneak;
    }

    public Coach coach(int t, Actor me, Fence yard) {
        float[] spot = plans.getOrDefault(me.id, new float[]{me.pos.x, me.pos.z});
        Try best = play(t, me, spot, yard);
        if (best.lasted < HORIZON) {
            float[] here = {me.pos.x, me.pos.z};
            Try stay = play(t, me, here, yard);
            if (stay.lasted > best.lasted) {
                best = stay;
                spot = here;
            }
            search:
            for (float r = 0.8f; r <= 9 && best.lasted < HORIZON; r += 0.8f) {
                int around = Math.max(10, Math.round(r * 4));
                for (int i = 0; i < around; i++) {
                    double a = Math.PI * 2 * i / around;
                    float[] to = {me.pos.x + (float) Math.sin(a) * r, me.pos.z + (float) Math.cos(a) * r};
                    if (yard != null && !yard.contains(to[0], to[1], -0.2f)) continue;
                    Try tried = play(t, me, to, yard);
                    if (tried.lasted > best.lasted) {
                        best = tried;
                        spot = to;
                        if (best.lasted >= HORIZON) break search;
                    }
                }
            }
        }
        plans.put(me.id, spot);
        boolean moving = Math.hypot(spot[0] - me.pos.x, spot[1] - me.pos.z) > 0.001;
        String tip = best.jump ? "Jump!" : best.sneak ? "Sneak!" : moving ? "Get clear!" : "";
        return new Coach(moving ? spot[0] : null, moving ? spot[1] : null, best.jump, best.sneak, true, tip);
    }

    /**
     * The same, with somewhere to be: straight there when that is safe, otherwise the nearest safe spot to
     * it, keeping the job's eyes and punches.
     */
    public Coach toward(int t, Actor me, Fence yard, Coach job) {
        float[] goal = {job.x(), job.z()};
        Try best = play(t, me, goal, yard);
        float[] spot = goal;
        if (best.lasted < HORIZON) {
            search:
            for (float r = 0.8f; r <= 8; r += 0.8f) {
                int around = Math.max(10, Math.round(r * 4));
                for (int i = 0; i < around; i++) {
                    double a = Math.PI * 2 * i / around;
                    float[] to = {goal[0] + (float) Math.sin(a) * r, goal[1] + (float) Math.cos(a) * r};
                    if (yard != null && !yard.contains(to[0], to[1], -0.2f)) continue;
                    Try tried = play(t, me, to, yard);
                    if (tried.lasted > best.lasted) {
                        best = tried;
                        spot = to;
                        if (best.lasted >= HORIZON) break search;
                    }
                }
            }
            if (best.lasted < HORIZON) {
                Coach way = coach(t, me, yard);
                return new Coach(way.x(), way.z(), way.jump(), way.sneak(), true, way.tip(), job.look(), job.strike());
            }
        }
        boolean moving = Math.hypot(spot[0] - me.pos.x, spot[1] - me.pos.z) > 0.001;
        String tip = best.jump ? "Jump!" : best.sneak ? "Sneak!" : job.tip();
        return new Coach(moving ? spot[0] : null, moving ? spot[1] : null, best.jump, best.sneak, true, tip,
                job.look(), job.strike());
    }

    /** How long someone heading for a spot stays untouched, and what they would do on the first tick. */
    private Try play(int t, Actor me, float[] to, Fence yard) {
        Try result = new Try();
        Actor probe = new Actor(me.id);
        float x = me.pos.x, z = me.pos.z;
        int still = me.still;
        // Already in the air: carry on from the tick after the nearest point of the arc
        int hop = 0;
        if (me.air > 0.001f) {
            int now = 0;
            for (int i = 1; i < HOP.length - 1; i++) {
                if (Math.abs(HOP[i] - me.air) < Math.abs(HOP[now] - me.air)) now = i;
            }
            hop = now + 2;
        }
        for (int k = 0; k < HORIZON; k++) {
            boolean ground = hop == 0;
            boolean jump = ground && (coming(t + k + 1, x, z, true) || coming(t + k + 2, x, z, true));
            boolean sneak = !jump && (coming(t + k, x, z, false) || coming(t + k + 1, x, z, false)
                    || coming(t + k + 2, x, z, false));
            boolean sneaking = sneak && ground;
            float dx = to[0] - x, dz = to[1] - z, far = (float) Math.hypot(dx, dz);
            float speed = sneaking ? Sim.SNEAK : Sim.SPRINT;
            if (far > speed) {
                dx *= speed / far;
                dz *= speed / far;
            }
            x += dx;
            z += dz;
            float air = 0;
            if (jump || hop > 0) {
                if (jump) hop = 1;
                air = HOP[hop - 1];
                hop = hop >= HOP.length ? 0 : hop + 1;
            }
            if (k == 0) {
                result.jump = jump;
                result.sneak = sneak;
            }
            probe.pos.set(x, air, z);
            probe.air = air;
            probe.sneaking = sneaking;
            probe.velocity.set(dx, 0, dz);
            still = Math.hypot(dx, dz) < 0.04 && air <= 0.3f ? still + 1 : 0;
            probe.still = still;
            if (yard != null && !yard.contains(x, z, 0.1f)) return result;
            List<Hit> now = zones.apply(t + k);
            Hit[] earlier = HitMath.pair(now, zones.apply(t + k - 1));
            boolean arrived = Math.hypot(to[0] - x, to[1] - z) < 1e-3;
            for (int i = 0; i < now.size(); i++) {
                Hit hit = now.get(i);
                if (HitMath.touches(hit, earlier[i], probe, List.of())) return result;
                // A little room to spare where you come to stand
                if (!arrived || !(hit instanceof Hit.Circle || hit instanceof Hit.Lane)) continue;
                for (int side = 0; side < 4; side++) {
                    probe.pos.set(x + (side == 0 ? 0.12f : side == 1 ? -0.12f : 0), air,
                            z + (side == 2 ? 0.12f : side == 3 ? -0.12f : 0));
                    if (HitMath.touches(hit, earlier[i], probe, List.of())) return result;
                }
                probe.pos.set(x, air, z);
            }
            result.lasted = k + 1;
        }
        return result;
    }

    /** Whether a low (or else a head high) zone is over a spot on a tick. */
    private boolean coming(int t, float x, float z, boolean low) {
        Actor probe = new Actor(new UUID(0, 0));
        probe.pos.set(x, 0, z);
        List<Hit> now = zones.apply(t);
        Hit[] earlier = HitMath.pair(now, zones.apply(t - 1));
        for (int i = 0; i < now.size(); i++) {
            float bottom = 0, top = 4;
            switch (now.get(i)) {
                case Hit.Ring r -> {
                    bottom = r.yMin();
                    top = r.yMax();
                }
                case Hit.Circle c -> {
                    bottom = c.yMin();
                    top = c.yMax();
                }
                case Hit.Lane l -> {
                    bottom = l.yMin();
                    top = l.yMax();
                }
                case Hit.Sector s -> {
                    bottom = s.yMin();
                    top = s.yMax();
                }
                default -> {
                    continue;
                }
            }
            if ((low ? top <= 0.9f : bottom >= 1.5f) && HitMath.touches(now.get(i), earlier[i], probe, List.of())) {
                return true;
            }
        }
        return false;
    }
}
