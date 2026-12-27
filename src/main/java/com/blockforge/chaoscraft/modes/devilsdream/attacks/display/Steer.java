package com.blockforge.chaoscraft.modes.devilsdream.attacks.display;

import com.blockforge.chaoscraft.api.rig.Actor;
import com.blockforge.chaoscraft.api.rig.Coach;
import com.blockforge.chaoscraft.api.rig.Fence;
import com.blockforge.chaoscraft.api.rig.Hit;
import com.blockforge.chaoscraft.api.rig.HitMath;
import com.blockforge.chaoscraft.api.rig.Sim;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.IntFunction;

/**
 * The coach for the dream's attacks: it has somewhere it wants to be (a job to do, or nowhere) and
 * walks each choice out tick by tick, jumps and ducking included, to get there without being touched.
 */
public final class Steer {
    /** Heights of a jump, tick by tick. */
    private static final float[] ARC = {0.42f, 0.753f, 1.001f, 1.166f, 1.249f, 1.252f, 1.177f, 1.024f, 0.797f, 0.496f,
            0.127f};
    private static final float[][] NEAR = {{0, 0}, {0.12f, 0}, {-0.12f, 0}, {0, 0.12f}, {0, -0.12f}};
    private static final float[] REACHES = {0.5f, 1f, 1.6f, 2.3f, 3.1f, 4.1f, 5.3f, 6.8f, 8.5f, 10.5f};

    private final Map<UUID, Integer> leapt = new HashMap<>();
    private final Map<UUID, float[]> plans = new HashMap<>();
    private final Map<UUID, Integer> searchAfter = new HashMap<>();

    /** One choice walked out: how long it stays clear, and what to do on the first tick of it. */
    private record Walk(int lasts, boolean jump, boolean sneak) {}

    private List<Hit>[] ahead;
    private Hit[][] earlier;

    public Coach coach(int t, Actor me, Coach want, IntFunction<List<Hit>> zones, int horizon, Fence yard) {
        @SuppressWarnings("unchecked")
        List<Hit>[] seen = new List[horizon + 1];
        ahead = seen;
        boolean quiet = true;
        for (int k = 0; k <= horizon; k++) {
            ahead[k] = zones.apply(t + k);
            if (k < horizon) quiet &= ahead[k].isEmpty();
        }
        if (quiet) {
            plans.remove(me.id);
            return want;
        }
        earlier = new Hit[horizon + 1][];
        List<Hit> last = t > 0 ? zones.apply(t - 1) : List.of();
        for (int k = 0; k <= horizon; k++) earlier[k] = HitMath.pair(ahead[k], k > 0 ? ahead[k - 1] : last);

        int air = me.air > 0.001f ? Math.max(1, Math.min(ARC.length, t - leapt.getOrDefault(me.id, t - 1))) : 0;
        float goalX = want.x() == null ? me.pos.x : want.x();
        float goalZ = want.z() == null ? me.pos.z : want.z();

        Walk direct = walk(me, goalX, goalZ, horizon, air, yard);
        if (direct.lasts() >= horizon) {
            plans.remove(me.id);
            return dress(t, me, want, want.x(), want.z(), direct, want.tip());
        }

        float[] best = {me.pos.x, me.pos.z};
        Walk walk = walk(me, best[0], best[1], horizon, air, yard);
        float cost = walk.lasts() >= horizon ? cost(me, best[0], best[1], goalX, goalZ) : Float.MAX_VALUE;

        float[] old = plans.get(me.id);
        boolean kept = false;
        if (old != null) {
            Walk again = walk(me, old[0], old[1], horizon, air, yard);
            if (again.lasts() >= horizon) {
                walk = again;
                best = old;
                kept = true;
            }
        }
        if (!kept && t >= searchAfter.getOrDefault(me.id, 0)) {
            int foundAt = -1;
            for (int r = 0; r < REACHES.length; r++) {
                if (foundAt >= 0 && r > foundAt + 2) break;
                float reach = REACHES[r];
                for (int i = 0; i < 16; i++) {
                    double a = Math.PI * 2 * i / 16;
                    float x = me.pos.x + (float) Math.sin(a) * reach;
                    float z = me.pos.z + (float) Math.cos(a) * reach;
                    if (yard != null && !yard.contains(x, z, -0.15f)) continue;
                    float price = cost(me, x, z, goalX, goalZ);
                    if (walk.lasts() >= horizon && price >= cost) continue;
                    Walk tried = walk(me, x, z, horizon, air, yard);
                    if (tried.lasts() > walk.lasts() || tried.lasts() >= horizon && price < cost) {
                        walk = tried;
                        best = new float[]{x, z};
                        if (tried.lasts() >= horizon) {
                            cost = price;
                            if (foundAt < 0) foundAt = r;
                        }
                    }
                }
            }
            if (walk.lasts() < horizon) searchAfter.put(me.id, t + 2);
        }
        plans.put(me.id, best);
        boolean moving = Math.hypot(best[0] - me.pos.x, best[1] - me.pos.z) > 0.03;
        Float x = moving ? best[0] : null;
        Float z = moving ? best[1] : null;
        return dress(t, me, want, x, z, walk, moving ? "Get clear!" : want.tip());
    }

    private static float cost(Actor me, float x, float z, float goalX, float goalZ) {
        return (float) (Math.hypot(goalX - x, goalZ - z) + 0.2 * Math.hypot(me.pos.x - x, me.pos.z - z));
    }

    private Coach dress(int t, Actor me, Coach want, Float x, Float z, Walk walk, String tip) {
        Coach coach = new Coach(x, z, false, false, true, tip, want.look(), want.strike());
        if (walk.jump() && me.air <= 0.001f) {
            leapt.put(me.id, t);
            coach = coach.andJump();
        }
        return walk.sneak() ? coach.andSneak() : coach;
    }

    private Walk walk(Actor me, float toX, float toZ, int horizon, int air, Fence yard) {
        boolean inside = yard != null && yard.contains(me.pos.x, me.pos.z, 0.6f);
        Actor probe = new Actor(me.id);
        probe.still = me.still;
        float x = me.pos.x, z = me.pos.z;
        boolean firstJump = false, firstSneak = false;
        for (int k = 0; k < horizon; k++) {
            float dx = toX - x, dz = toZ - z;
            float distance = (float) Math.sqrt(dx * dx + dz * dz);
            float step = distance > 1e-4f ? Math.min(Sim.SPRINT, distance) / distance : 0;
            boolean duck = false, leap = false;
            if (air == 0) {
                duck = struck(k, me, x + dx * step, z + dz * step, true)
                        || struck(k + 1, me, x + dx * step, z + dz * step, true);
                if (duck) {
                    step = distance > 1e-4f ? Math.min(Sim.SNEAK, distance) / distance : 0;
                } else {
                    float further = distance > 1e-4f ? Math.min(2, distance / Math.max(0.01f, distance * step)) : 0;
                    leap = struck(k + 1, me, x + dx * step * further, z + dz * step * further, false);
                }
            }
            x += dx * step;
            z += dz * step;
            if (air > 0 || leap) air = air >= ARC.length ? 0 : air + 1;
            if (k == 0) {
                firstJump = leap;
                firstSneak = duck;
            }
            if (inside && !yard.contains(x, z, 0.1f)) return new Walk(k, firstJump, firstSneak);
            probe.sneaking = duck;
            probe.air = air == 0 ? 0 : ARC[air - 1];
            probe.velocity.set(dx * step, 0, dz * step);
            boolean arrived = distance <= Sim.SPRINT;
            List<Hit> hits = ahead[k];
            for (int i = 0; i < hits.size(); i++) {
                Hit hit = hits.get(i);
                if (hit instanceof Hit.Stare || hit instanceof Hit.Unseen || hit instanceof Hit.Gaze
                        || hit instanceof Hit.Idle) {
                    continue;
                }
                for (int m = 0; m < (arrived ? NEAR.length : 1); m++) {
                    probe.pos.set(x + NEAR[m][0], probe.air, z + NEAR[m][1]);
                    if (HitMath.touches(hit, earlier[k][i], probe, List.of())) return new Walk(k, firstJump, firstSneak);
                }
            }
        }
        return new Walk(horizon, firstJump, firstSneak);
    }

    /** Would a high zone (or else a low one) touch someone standing there on a tick? */
    private boolean struck(int k, Actor me, float x, float z, boolean high) {
        if (k >= ahead.length) return false;
        List<Hit> hits = ahead[k];
        Actor probe = new Actor(me.id);
        probe.pos.set(x, 0, z);
        for (int i = 0; i < hits.size(); i++) {
            Hit hit = hits.get(i);
            float bottom, top;
            switch (hit) {
                case Hit.Ring r -> { bottom = r.yMin(); top = r.yMax(); }
                case Hit.Circle c -> { bottom = c.yMin(); top = c.yMax(); }
                case Hit.Sector s -> { bottom = s.yMin(); top = s.yMax(); }
                case Hit.Lane l -> { bottom = l.yMin(); top = l.yMax(); }
                case Hit.Rect r -> { bottom = r.yMin(); top = r.yMax(); }
                default -> { continue; }
            }
            if (high ? bottom < 1.5f : top > 0.9f) continue;
            if (HitMath.touches(hit, earlier[k][i], probe, List.of())) return true;
        }
        return false;
    }
}
