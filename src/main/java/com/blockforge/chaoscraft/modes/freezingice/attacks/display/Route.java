package com.blockforge.chaoscraft.modes.freezingice.attacks.display;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.*;
import java.util.function.IntFunction;

/**
 * Bends a job's advice around whatever is about to hurt: head for where the job wants you if the way
 * stays clear, or else for the clear spot nearest to it, jumping low zones and ducking high ones.
 */
public final class Route {
    private static final int HORIZON = 24;
    private static final float LOW = 0.9f, HIGH = 1.5f;
    private static final int JUMPABLE = 6;
    private static final float[][] MARGIN = {{0, 0}, {0.2f, 0}, {-0.2f, 0}, {0, 0.2f}, {0, -0.2f}};

    /** How high the feet are on each tick of a jump. */
    private static final float[] ARC = {0.42f, 0.75f, 1.0f, 1.17f, 1.25f, 1.25f, 1.18f, 1.02f, 0.8f, 0.49f, 0.12f};

    private final IntFunction<List<Hit>> danger;
    private final Map<UUID, float[]> plans = new HashMap<>();
    private final Map<UUID, Integer> jumps = new HashMap<>();
    private Hit[][] earlier;
    private int now;

    public Route(IntFunction<List<Hit>> danger) {
        this.danger = danger;
    }

    public Coach steer(int t, Actor me, Fence fence, Coach wish) {
        @SuppressWarnings("unchecked")
        List<Hit>[] ahead = new List[HORIZON];
        boolean quiet = true;
        for (int k = 0; k < HORIZON; k++) {
            ahead[k] = danger.apply(t + k);
            quiet &= ahead[k].isEmpty();
        }
        if (quiet) {
            plans.remove(me.id);
            return wish;
        }
        earlier = new Hit[HORIZON][];
        List<Hit> last = t > 0 ? danger.apply(t - 1) : List.of();
        for (int k = 0; k < HORIZON; k++) earlier[k] = HitMath.pair(ahead[k], k > 0 ? ahead[k - 1] : last);

        now = t;
        float px = me.pos.x, pz = me.pos.z;
        Fence yard = fence != null && fence.contains(px, pz, 0.6f) ? fence : null;
        float gx = wish.x() == null ? px : wish.x(), gz = wish.z() == null ? pz : wish.z();

        float[] target = {gx, gz};
        boolean bent = false;
        if (survives(ahead, me, gx, gz, yard) < HORIZON) {
            bent = true;
            target = search(ahead, me, gx, gz, yard);
        }
        plans.put(me.id, target);
        return advise(ahead, me, target, wish, bent);
    }

    /** The clear spot that costs the least, judged by how near it is to where the job wants you. */
    private float[] search(List<Hit>[] ahead, Actor me, float gx, float gz, Fence yard) {
        float px = me.pos.x, pz = me.pos.z;
        float[] old = plans.get(me.id);
        if (old != null && survives(ahead, me, old[0], old[1], yard) >= HORIZON
                && Math.hypot(old[0] - gx, old[1] - gz) < 3) return old;
        List<float[]> spots = new ArrayList<>();
        for (float r = 0; r <= 12; r += 0.75f) {
            int around = r == 0 ? 1 : Math.max(8, Math.round(r * 4));
            for (int i = 0; i < around; i++) {
                double a = Math.PI * 2 * i / around;
                float x = px + (float) Math.sin(a) * r, z = pz + (float) Math.cos(a) * r;
                if (yard != null && !yard.contains(x, z, -0.2f)) continue;
                spots.add(new float[]{x, z, (float) Math.hypot(x - gx, z - gz) + 0.3f * r});
            }
        }
        spots.sort(Comparator.comparingDouble(s -> s[2]));
        float[] best = {px, pz};
        int longest = -1;
        for (float[] spot : spots) {
            int s = survives(ahead, me, spot[0], spot[1], yard);
            if (s >= HORIZON) return spot;
            if (s > longest) {
                longest = s;
                best = spot;
            }
        }
        return best;
    }

    /** Ticks a player heading for (tx, tz) stays untouched. */
    private int survives(List<Hit>[] ahead, Actor me, float tx, float tz, Fence yard) {
        Actor probe = new Actor(me.id);
        float x = me.pos.x, z = me.pos.z;
        for (int k = 0; k < HORIZON; k++) {
            float dx = tx - x, dz = tz - z;
            float distance = (float) Math.sqrt(dx * dx + dz * dz);
            if (distance > 1e-4f) {
                float step = Math.min(Sim.SPRINT, distance) / distance;
                dx *= step;
                dz *= step;
                x += dx;
                z += dz;
            } else {
                dx = 0;
                dz = 0;
            }
            if (yard != null && !yard.contains(x, z, 0.1f)) return k;
            probe.velocity.set(dx, 0, dz);
            List<Hit> hits = ahead[k];
            for (int i = 0; i < hits.size(); i++) {
                Hit hit = hits.get(i);
                if (hit instanceof Hit.Idle || hit instanceof Hit.Stare || hit instanceof Hit.Unseen
                        || hit instanceof Hit.Gaze) continue;
                if (hit instanceof Hit.Motion) {
                    probe.pos.set(x, 0, z);
                    if (HitMath.touches(hit, earlier[k][i], probe, List.of())) return k;
                    continue;
                }
                if (bottom(hit) >= HIGH) continue;
                boolean touched = false, squarely = false;
                for (int m = 0; m < MARGIN.length && !touched; m++) {
                    probe.pos.set(x + MARGIN[m][0], 0, z + MARGIN[m][1]);
                    touched = HitMath.touches(hit, earlier[k][i], probe, List.of());
                    squarely = touched && m == 0;
                }
                // A near miss this tick needs no jump, and it is too late for one anyway
                if (touched && (top(hit) > LOW || lasts(ahead, k, x, z, probe) > JUMPABLE
                        || (k > 0 || squarely) && !clears(me, k, top(hit)))) {
                    return k;
                }
            }
        }
        return HORIZON;
    }

    /** Whether a jump, under way or still to come, has the feet above a low zone k ticks from now. */
    private boolean clears(Actor me, int k, float height) {
        Integer jumped = jumps.get(me.id);
        if (jumped != null && me.air > 0.001f) {
            int step = now + k - jumped;
            if (step < ARC.length) return ARC[Math.max(0, step)] > height;
            return step > ARC.length;
        }
        return k >= 1;
    }

    private int lasts(List<Hit>[] ahead, int from, float x, float z, Actor probe) {
        int ticks = 0;
        for (int k = from; k < HORIZON && ticks <= JUMPABLE; k++, ticks++) {
            boolean touched = false;
            for (int i = 0; i < ahead[k].size() && !touched; i++) {
                if (!low(ahead[k].get(i))) continue;
                probe.pos.set(x, 0, z);
                touched = HitMath.touches(ahead[k].get(i), earlier[k][i], probe, List.of());
            }
            if (!touched) break;
        }
        return ticks;
    }

    private Coach advise(List<Hit>[] ahead, Actor me, float[] target, Coach wish, boolean bent) {
        float x = me.pos.x, z = me.pos.z;
        boolean jump = false, sneak = false, frozen = false;
        Actor probe = new Actor(me.id);
        for (int k = 0; k < 5; k++) {
            float dx = target[0] - x, dz = target[1] - z;
            float distance = (float) Math.sqrt(dx * dx + dz * dz);
            if (distance > 1e-4f) {
                float step = Math.min(Sim.SPRINT, distance) / distance;
                x += dx * step;
                z += dz * step;
            }
            for (int i = 0; i < ahead[k].size(); i++) {
                Hit hit = ahead[k].get(i);
                probe.pos.set(x, 0, z);
                if (hit instanceof Hit.Motion zone) {
                    frozen |= k < 4 && me.distanceXZ(zone.x(), zone.z()) <= zone.radius();
                } else if (k <= 2 && low(hit)) {
                    jump |= HitMath.touches(hit, earlier[k][i], probe, List.of());
                } else if (k <= 3 && bottom(hit) >= HIGH) {
                    sneak |= HitMath.touches(hit, earlier[k][i], probe, List.of());
                }
            }
        }
        if (frozen) return new Coach(null, null, false, false, false, "Freeze!", wish.look(), wish.strike());
        Coach coach = bent
                ? new Coach(target[0], target[1], false, false, true, "Get clear!", wish.look(), wish.strike())
                : wish;
        if (jump && me.air <= 0.001f) {
            coach = coach.andJump();
            jumps.put(me.id, now);
        }
        if (sneak) coach = coach.andSneak();
        return coach;
    }

    private static boolean low(Hit hit) {
        return !(hit instanceof Hit.Motion || hit instanceof Hit.Idle || hit instanceof Hit.Stare
                || hit instanceof Hit.Unseen || hit instanceof Hit.Gaze) && top(hit) <= LOW;
    }

    private static float bottom(Hit hit) {
        return switch (hit) {
            case Hit.Ring r -> r.yMin();
            case Hit.Circle c -> c.yMin();
            case Hit.Sector s -> s.yMin();
            case Hit.Lane l -> l.yMin();
            case Hit.Rect r -> r.yMin();
            default -> 0;
        };
    }

    private static float top(Hit hit) {
        return switch (hit) {
            case Hit.Ring r -> r.yMax();
            case Hit.Circle c -> c.yMax();
            case Hit.Sector s -> s.yMax();
            case Hit.Lane l -> l.yMax();
            case Hit.Rect r -> r.yMax();
            default -> 4;
        };
    }
}
