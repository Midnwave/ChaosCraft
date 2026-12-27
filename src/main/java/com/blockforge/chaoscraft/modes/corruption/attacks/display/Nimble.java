package com.blockforge.chaoscraft.modes.corruption.attacks.display;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.IntFunction;

/**
 * Coaching by trying moves out: each spot it might head for is walked through with the jumps and ducks it
 * would need, including the fall from a jump already under way, so nobody is caught coming down.
 */
public final class Nimble {
    private static final float[][] EDGE = {{0, 0}, {0.12f, 0}, {-0.12f, 0}, {0, 0.12f}, {0, -0.12f}};

    private final Map<UUID, Float> height = new HashMap<>();
    /** Where each was last headed to get out of the way. */
    private final Map<UUID, float[]> escape = new HashMap<>();
    /** How many ticks ahead it looks. */
    private final int ahead;

    public Nimble() {
        this(24);
    }

    public Nimble(int ahead) {
        this.ahead = ahead;
    }

    /** A step on the way: what to press, and whether it came through. */
    private record Trial(int safe, boolean jump, boolean sneak) {}

    /**
     * @param want what would be done if nothing were in the way; its look and punch are kept
     */
    public Coach advise(int t, Actor me, IntFunction<List<Hit>> danger, Fence fence, Coach want) {
        Float before = height.put(me.id, me.air);
        float rise = me.air > 0.001f && before != null ? (me.air - before - 0.08f) * 0.98f : 0;
        Fence yard = fence != null && fence.contains(me.pos.x, me.pos.z, 0.6f) ? fence : null;

        float wx = want.x() == null ? me.pos.x : want.x();
        float wz = want.z() == null ? me.pos.z : want.z();
        float[] spot = {wx, wz};
        Trial best = walk(t, me, danger, yard, wx, wz, rise);
        if (best.safe < ahead) {
            List<float[]> others = new ArrayList<>();
            others.add(new float[]{me.pos.x, me.pos.z});
            for (float r = 0.75f; r <= 9; r += 0.75f) {
                int around = Math.max(10, Math.round(r * 6));
                for (int i = 0; i < around; i++) {
                    double a = Math.PI * 2 * i / around;
                    float x = me.pos.x + (float) Math.sin(a) * r, z = me.pos.z + (float) Math.cos(a) * r;
                    if (yard == null || yard.contains(x, z, -0.15f)) others.add(new float[]{x, z});
                }
            }
            others.sort(Comparator.comparingDouble(c -> Math.hypot(c[0] - wx, c[1] - wz)
                    + 0.6 * Math.hypot(c[0] - me.pos.x, c[1] - me.pos.z)));
            // Stick with the last way out, or it dithers between two sides and leaves neither
            float[] held = escape.get(me.id);
            if (held != null) others.add(0, held);
            for (float[] other : others) {
                Trial trial = walk(t, me, danger, yard, other[0], other[1], rise);
                if (trial.safe > best.safe) {
                    best = trial;
                    spot = other;
                    if (trial.safe >= ahead) break;
                }
            }
            escape.put(me.id, spot);
        } else {
            escape.remove(me.id);
        }
        // Any step at all is taken, or the stand-in and the trial drift apart
        boolean moving = Math.hypot(spot[0] - me.pos.x, spot[1] - me.pos.z) > 0.001;
        String tip = best.jump ? "Jump!" : best.sneak ? "Sneak!" : spot[0] == wx && spot[1] == wz ? want.tip() : "Get clear!";
        return new Coach(moving ? spot[0] : null, moving ? spot[1] : null, best.jump, best.sneak, true, tip,
                want.look(), want.strike());
    }

    /** Heads for (tx, tz), hopping and ducking as things arrive. How many ticks it stays untouched. */
    private Trial walk(int t, Actor me, IntFunction<List<Hit>> danger, Fence yard, float tx, float tz, float rise) {
        Actor probe = new Actor(me.id);
        float x = me.pos.x, z = me.pos.z, air = me.air, up = rise;
        boolean firstJump = false, firstSneak = false;
        List<Hit> last = t > 0 ? danger.apply(t - 1) : List.of();
        for (int k = 0; k < ahead; k++) {
            List<Hit> hits = danger.apply(t + k);
            Hit[] earlier = HitMath.pair(hits, last);
            last = hits;
            float dx = tx - x, dz = tz - z;
            float distance = (float) Math.hypot(dx, dz);
            boolean sneak = false;
            for (int i = 0; i < hits.size(); i++) {
                if (bottom(hits.get(i)) < 1.5f) continue;
                probe.air = 0;
                probe.sneaking = false;
                for (float speed : new float[]{Sim.SNEAK, Sim.SPRINT}) {
                    float share = distance > speed ? speed / distance : 1;
                    probe.pos.set(x + dx * share, 0, z + dz * share);
                    sneak |= HitMath.touches(hits.get(i), earlier[i], probe, List.of());
                }
            }
            sneak &= air <= 0.001f;
            float speed = sneak ? Sim.SNEAK : Sim.SPRINT;
            float share = distance > speed ? speed / distance : 1;
            x += dx * share;
            z += dz * share;
            boolean jump = false;
            if (air <= 0.001f && !sneak) {
                probe.air = 0;
                probe.sneaking = false;
                probe.pos.set(x, 0, z);
                for (int i = 0; i < hits.size(); i++) {
                    if (top(hits.get(i)) <= 0.9f && HitMath.touches(hits.get(i), earlier[i], probe, List.of())) jump = true;
                }
            }
            if (jump) up = 0.42f;
            if (up != 0 || air > 0) {
                air = Math.max(0, air + up);
                up = air == 0 ? 0 : (up - 0.08f) * 0.98f;
            }
            if (k == 0) {
                firstJump = jump;
                firstSneak = sneak;
            }
            probe.air = air;
            probe.sneaking = sneak;
            for (int i = 0; i < hits.size(); i++) {
                Hit hit = hits.get(i);
                for (float[] edge : EDGE) {
                    probe.pos.set(x + edge[0], air, z + edge[1]);
                    if (HitMath.touches(hit, earlier[i], probe, List.of())) return new Trial(k, firstJump, firstSneak);
                    // The margin is only for things that cannot be hopped
                    if (top(hit) <= 0.9f) break;
                }
            }
            if (yard != null && !yard.contains(x, z, 0.1f)) return new Trial(k, firstJump, firstSneak);
        }
        return new Trial(ahead, firstJump, firstSneak);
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
