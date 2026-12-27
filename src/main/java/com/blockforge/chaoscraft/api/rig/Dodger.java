package com.blockforge.chaoscraft.api.rig;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.IntFunction;

/**
 * Works out the dodge from the danger zones alone: walk to the nearest spot that stays clear, jump
 * low ones, sneak under high ones, freeze, keep moving, look away or keep watching. It only looks as
 * far ahead as the warning outlines do, so it never knows more than a player would.
 * It does not understand {@link Hit.Gaze} (hiding behind things); such attacks write their own coach.
 */
public final class Dodger {
    /** Zones that end below this can be jumped. */
    private static final float LOW = 0.9f;
    /** Zones that start above this can be sneaked under. */
    private static final float HIGH = 1.5f;
    /** A low zone that stays longer than this on one spot cannot be jumped. */
    private static final int JUMPABLE_TICKS = 6;
    private static final float[][] MARGIN = {{0, 0}, {0.15f, 0}, {-0.15f, 0}, {0, 0.15f}, {0, -0.15f}};

    private final IntFunction<List<Hit>> danger;
    private final int horizon;
    private final Map<UUID, float[]> plans = new HashMap<>();
    private final Map<UUID, Integer> hopeless = new HashMap<>();
    /** The zones of the tick before this one, which is where a moving ring is sweeping from. */
    private List<Hit> last = List.of();

    /** @param lead how far ahead the zones are shown to players */
    public Dodger(IntFunction<List<Hit>> danger, int lead) {
        this.danger = danger;
        this.horizon = Math.max(10, Math.min(40, lead));
    }

    public Coach coach(int t, Actor me, Fence fence) {
        @SuppressWarnings("unchecked")
        List<Hit>[] ahead = new List[horizon];
        boolean quiet = true;
        for (int k = 0; k < horizon; k++) {
            ahead[k] = danger.apply(t + k);
            quiet &= ahead[k].isEmpty();
        }
        if (quiet) {
            plans.remove(me.id);
            return Coach.NONE;
        }
        last = t > 0 ? danger.apply(t - 1) : List.of();

        float px = me.pos.x;
        float pz = me.pos.z;
        boolean fenced = fence != null && fence.contains(px, pz, 0.6f);
        Fence yard = fenced ? fence : null;

        float[] target = {px, pz};
        int best = survives(ahead, me, px, pz, yard);
        if (best < horizon) {
            float[] old = plans.get(me.id);
            if (old != null) {
                int s = survives(ahead, me, old[0], old[1], yard);
                if (s > best) {
                    best = s;
                    target = old;
                }
            }
            Integer until = hopeless.get(me.id);
            if (best < horizon && (until == null || t >= until)) {
                search:
                for (float r = 0.75f; r <= 16; r += 0.75f) {
                    int around = Math.max(8, Math.round(r * 5));
                    for (int i = 0; i < around; i++) {
                        double a = Math.PI * 2 * i / around;
                        float x = px + (float) Math.sin(a) * r;
                        float z = pz + (float) Math.cos(a) * r;
                        if (yard != null && !yard.contains(x, z, -0.15f)) continue;
                        int s = survives(ahead, me, x, z, yard);
                        if (s > best) {
                            best = s;
                            target = new float[]{x, z};
                            if (s >= horizon) break search;
                        }
                    }
                }
                // Nothing is safe: keep to the best there is for a moment instead of searching again
                if (best < horizon) hopeless.put(me.id, t + 3);
            }
        }
        plans.put(me.id, target);
        return advise(t, me, ahead, target, yard);
    }

    /** Ticks a player heading for (tx, tz) stays untouched, up to the horizon. */
    private int survives(List<Hit>[] ahead, Actor me, float tx, float tz, Fence yard) {
        Actor probe = new Actor(me.id);
        float x = me.pos.x;
        float z = me.pos.z;
        for (int k = 0; k < horizon; k++) {
            float dx = tx - x;
            float dz = tz - z;
            float distance = (float) Math.sqrt(dx * dx + dz * dz);
            float step = Math.min(Sim.SPRINT, distance);
            if (distance > 1e-4f) {
                dx *= step / distance;
                dz *= step / distance;
                x += dx;
                z += dz;
            } else {
                dx = 0;
                dz = 0;
            }
            if (yard != null && !yard.contains(x, z, 0.1f)) return k;
            probe.velocity.set(dx, 0, dz);
            boolean arrived = distance <= Sim.SPRINT;

            List<Hit> hits = ahead[k];
            for (int i = 0; i < hits.size(); i++) {
                Hit hit = hits.get(i);
                Hit before = before(ahead, k, i);
                if (hit instanceof Hit.Idle || hit instanceof Hit.Stare || hit instanceof Hit.Unseen
                        || hit instanceof Hit.Gaze) {
                    continue;
                }
                if (hit instanceof Hit.Motion) {
                    probe.pos.set(x, 0, z);
                    if (HitMath.touches(hit, before, probe, List.of())) return k;
                    continue;
                }
                float bottom = bottom(hit);
                float top = top(hit);
                if (bottom >= HIGH) continue;
                if (!touches(hit, before, probe, x, z, arrived)) continue;
                if (top > LOW || lasts(ahead, k, x, z, probe) > JUMPABLE_TICKS) return k;
            }
        }
        return horizon;
    }

    /** Zone i of tick k as it was one tick earlier, or null if it had none. */
    private Hit before(List<Hit>[] ahead, int k, int i) {
        List<Hit> earlier = k > 0 ? ahead[k - 1] : last;
        return i < earlier.size() ? earlier.get(i) : null;
    }

    private static boolean touches(Hit hit, Hit before, Actor probe, float x, float z, boolean margin) {
        int points = margin ? MARGIN.length : 1;
        for (int i = 0; i < points; i++) {
            probe.pos.set(x + MARGIN[i][0], 0, z + MARGIN[i][1]);
            if (HitMath.touches(hit, before, probe, List.of())) return true;
        }
        return false;
    }

    /** How many ticks in a row some low zone stays on a spot, from tick k. */
    private int lasts(List<Hit>[] ahead, int from, float x, float z, Actor probe) {
        int ticks = 0;
        for (int k = from; k < horizon && ticks <= JUMPABLE_TICKS; k++, ticks++) {
            boolean touched = false;
            for (int i = 0; i < ahead[k].size() && !touched; i++) {
                Hit hit = ahead[k].get(i);
                if (!low(hit)) continue;
                probe.pos.set(x, 0, z);
                touched = HitMath.touches(hit, before(ahead, k, i), probe, List.of());
            }
            if (!touched) break;
        }
        return ticks;
    }

    /** Turns the chosen spot into what to do this tick. */
    private Coach advise(int t, Actor me, List<Hit>[] ahead, float[] target, Fence yard) {
        float px = me.pos.x;
        float pz = me.pos.z;
        boolean moving = Math.hypot(target[0] - px, target[1] - pz) > 0.05;
        float x = px;
        float z = pz;
        boolean jump = false;
        boolean sneak = false;
        boolean idle = false;
        boolean frozen = false;
        float[] stare = null;
        float[] watch = null;

        Actor probe = new Actor(me.id);
        for (int k = 0; k < Math.min(horizon, 10); k++) {
            float dx = target[0] - x;
            float dz = target[1] - z;
            float distance = (float) Math.sqrt(dx * dx + dz * dz);
            if (distance > 1e-4f) {
                float step = Math.min(Sim.SPRINT, distance) / distance;
                x += dx * step;
                z += dz * step;
            }
            List<Hit> hits = ahead[k];
            for (int i = 0; i < hits.size(); i++) {
                Hit hit = hits.get(i);
                Hit before = before(ahead, k, i);
                probe.pos.set(x, 0, z);
                probe.velocity.zero();
                if (hit instanceof Hit.Idle zone) {
                    idle |= probe.distanceXZ(zone.x(), zone.z()) <= zone.radius() + 0.5f;
                } else if (hit instanceof Hit.Stare zone) {
                    if (k < 6 && probe.distanceXZ(zone.x(), zone.z()) <= zone.radius()) {
                        stare = new float[]{zone.atX(), zone.atZ()};
                    }
                } else if (hit instanceof Hit.Unseen zone) {
                    if (k < 8 && probe.distanceXZ(zone.x(), zone.z()) <= zone.radius()) {
                        watch = new float[]{zone.atX(), zone.atZ()};
                    }
                } else if (hit instanceof Hit.Motion zone) {
                    frozen |= k < 4 && probe.distanceXZ(zone.x(), zone.z()) <= zone.radius();
                } else if (k <= 3 && low(hit)) {
                    jump |= k <= 2 && HitMath.touches(hit, before, probe, List.of());
                } else if (k <= 3 && bottom(hit) >= HIGH) {
                    probe.air = 0;
                    sneak |= HitMath.touches(hit, before, probe, List.of());
                }
            }
        }

        Coach coach;
        if (frozen && !moving) {
            coach = new Coach(null, null, false, false, false, "Freeze!");
            jump = false;
        } else if (moving) {
            coach = Coach.run(target[0], target[1], "Get clear!");
        } else if (idle) {
            double a = t * 0.3;
            float wx = px + (float) Math.cos(a) * 1.1f;
            float wz = pz + (float) Math.sin(a) * 1.1f;
            if (yard != null && !yard.contains(wx, wz, -0.15f)) {
                wx = px - (float) Math.cos(a) * 1.1f;
                wz = pz - (float) Math.sin(a) * 1.1f;
            }
            coach = Coach.go(wx, wz, "Keep moving!");
        } else {
            coach = Coach.NONE;
        }
        if (jump && me.air <= 0.001f) coach = coach.andJump();
        if (sneak) coach = coach.andSneak();
        if (stare != null) coach = coach.lookingAt(px * 2 - stare[0], pz * 2 - stare[1]).saying("Don't look at it!");
        else if (watch != null) coach = coach.lookingAt(watch[0], watch[1]).saying("Keep your eyes on it!");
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
