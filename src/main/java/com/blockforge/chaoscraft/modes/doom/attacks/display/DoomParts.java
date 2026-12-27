package com.blockforge.chaoscraft.modes.doom.attacks.display;

import com.blockforge.chaoscraft.api.rig.*;
import org.joml.Vector3f;

import java.util.*;
import java.util.function.IntFunction;

/** Things shared by Doom's block display and environmental attacks. */
public final class DoomParts {
    private DoomParts() {}

    public static final float PI = (float) Math.PI;
    public static final float TAU = (float) (Math.PI * 2);

    /** A block that is for looks only. */
    public static Part block(String block, float x, float y, float z, float sizeX, float sizeY, float sizeZ) {
        return Part.box(block, x, y, z, sizeX, sizeY, sizeZ).ghost();
    }

    public static Bone add(Bone bone, List<Part> parts) {
        for (Part part : parts) bone.add(part.ghost());
        return bone;
    }

    /** A ball of turned cubes centred on a spot of the bone. */
    public static Bone ball(Bone bone, String block, float radius, float x, float y, float z) {
        for (Part part : Shapes.orb(block, radius)) {
            part.center.set(x, y, z);
            bone.add(part.ghost());
        }
        return bone;
    }

    /** A flat ring of blocks around a spot of the bone. */
    public static Bone band(Bone bone, String block, float radius, int segments, float width, float height, float y) {
        return add(bone, Shapes.ring(block, radius, segments, width, height, y));
    }

    public static float sin(double a) {
        return (float) Math.sin(a);
    }

    public static float cos(double a) {
        return (float) Math.cos(a);
    }

    public static float angle(float dx, float dz) {
        return (float) Math.atan2(dx, dz);
    }

    /** A point pulled inside a circle if it is outside. */
    public static float[] within(float x, float z, float cx, float cz, float radius) {
        float dx = x - cx;
        float dz = z - cz;
        float d = (float) Math.hypot(dx, dz);
        if (d <= radius || d < 1e-4f) return new float[]{x, z};
        return new float[]{cx + dx / d * radius, cz + dz / d * radius};
    }

    /** Follows the floor under the target, so an attack climbs with its players as the lava rises. */
    public static final class Footing {
        private float y;

        public float follow(Actor actor) {
            float want = actor.pos.y - actor.air;
            y += Math.max(-0.25f, Math.min(0.25f, want - y));
            return y;
        }
    }

    /** Raises everything posed this tick to the height players have climbed to. */
    public static void lift(Frame f, List<Bone> bones, float ground) {
        if (ground == 0) return;
        for (Bone bone : bones) f.bone(bone).pos.y += ground;
        liftCues(f, 0, ground);
        for (int i = 0; i < f.props.size(); i++) {
            Frame.Prop p = f.props.get(i);
            f.props.set(i, new Frame.Prop(p.id(), p.what(), p.x(), p.y() + ground, p.z(), p.yaw(), p.scale()));
        }
        for (int i = 0; i < f.targets.size(); i++) {
            Frame.Target g = f.targets.get(i);
            f.targets.set(i, new Frame.Target(g.id(), g.x(), g.y() + ground, g.z(), g.radius()));
        }
        for (int i = 0; i < f.hits.size(); i++) {
            if (f.hits.get(i) instanceof Hit.Gaze g) {
                f.hits.set(i, new Hit.Gaze(new Vector3f(g.eye()).add(0, ground, 0), g.x(), g.z(), g.radius()));
            }
        }
    }

    static void liftCues(Frame f, int from, float ground) {
        for (int i = from; i < f.cues.size(); i++) {
            Frame.Cue c = f.cues.get(i);
            if (c.kind() == Frame.Cue.Kind.NOTICE || c.kind() == Frame.Cue.Kind.TALLY) continue;
            f.cues.set(i, new Frame.Cue(c.kind(), c.key(), c.x(), c.y() + ground, c.z(), c.count(), c.spread(),
                    c.volume(), c.pitch(), c.color()));
        }
    }

    /** Zone outlines in dust, for when players have climbed above where the usual ones are drawn. */
    public static void outline(Frame f, List<Hit> zones, int rgb) {
        int drawn = 0;
        for (Hit zone : zones) {
            for (float[] point : Outline.points(zone)) {
                if (drawn++ >= 160) return;
                f.dust(rgb, point[0], point[1], point[2], 1, 0, 1.1f);
            }
        }
    }

    /** A ring of dust on the floor. */
    public static void halo(Frame f, int rgb, float x, float z, float radius, float y, int dots) {
        for (int i = 0; i < dots; i++) {
            double a = Math.PI * 2 * i / dots;
            f.dust(rgb, x + sin(a) * radius, y, z + cos(a) * radius, 1, 0, 1.2f);
        }
    }

    // ---- Getting a job done while things try to stop you ----

    private static final int HORIZON = 24;

    /**
     * Follows the job's advice as long as that is safe: hops low zones, ducks high ones, and goes
     * round anything else by the clear spot that is nearest to where the job wants you.
     */
    public static Coach weave(int t, Actor me, Coach job, IntFunction<List<Hit>> danger, Fence yard) {
        return weave(t, me, job, danger, yard, 0, 0);
    }

    /** The same while a wind carries players this far each tick. */
    @SuppressWarnings("unchecked")
    public static Coach weave(int t, Actor me, Coach job, IntFunction<List<Hit>> danger, Fence yard,
                              float windX, float windZ) {
        List<Hit>[] ahead = new List[HORIZON];
        boolean quiet = true;
        for (int k = 0; k < HORIZON; k++) {
            ahead[k] = danger.apply(t + k);
            quiet &= ahead[k].isEmpty();
        }
        if (quiet) return job;
        Hit[][] earlier = new Hit[HORIZON][];
        List<Hit> last = t > 0 ? danger.apply(t - 1) : List.of();
        for (int k = 0; k < HORIZON; k++) earlier[k] = HitMath.pair(ahead[k], k > 0 ? ahead[k - 1] : last);

        float px = me.pos.x;
        float pz = me.pos.z;
        float gx = job.x() == null ? px : job.x();
        float gz = job.z() == null ? pz : job.z();
        Fence held = yard != null && yard.contains(px, pz, 0.6f) ? yard : null;

        float[] target = {gx, gz};
        int best = survives(ahead, earlier, me, gx, gz, held, windX, windZ);
        boolean detour = false;
        if (best < HORIZON) {
            float away = Float.MAX_VALUE;
            for (float r = 0; r <= 12 && best < HORIZON; r += 0.75f) {
                int around = r == 0 ? 1 : Math.max(8, Math.round(r * 5));
                for (int i = 0; i < around; i++) {
                    double a = Math.PI * 2 * i / around;
                    float x = px + sin(a) * r;
                    float z = pz + cos(a) * r;
                    if (held != null && !held.contains(x, z, -0.15f)) continue;
                    int s = survives(ahead, earlier, me, x, z, held, windX, windZ);
                    // Near where the job wants you, between equals the one that is quicker to reach,
                    // and carrying on the way you are already going so you never dither
                    float off = (float) Math.hypot(x - gx, z - gz) + 0.4f * r;
                    float pace = (float) Math.hypot(me.velocity.x, me.velocity.z);
                    if (r > 0 && pace > 0.05f) {
                        off -= 0.8f * ((x - px) * me.velocity.x + (z - pz) * me.velocity.z) / (r * pace);
                    }
                    if (s > best || s == best && detour && off < away) {
                        best = s;
                        away = off;
                        target = new float[]{x, z};
                        detour = true;
                    }
                }
            }
        }

        boolean jump = false;
        boolean sneak = false;
        Actor probe = new Actor(me.id);
        float x = px;
        float z = pz;
        // Where the next ticks take you, and the first on which something low would catch your feet
        float[][] path = new float[AIR.length][];
        int low = -1;
        for (int k = 0; k < AIR.length; k++) {
            float dx = target[0] - x;
            float dz = target[1] - z;
            float d = (float) Math.hypot(dx, dz);
            if (d > 1e-4f && (detour || job.x() != null)) {
                float step = Math.min(Sim.SPRINT, d) / d;
                x += dx * step;
                z += dz * step;
            }
            x += windX;
            z += windZ;
            path[k] = new float[]{x, z};
            probe.pos.set(x, 0, z);
            probe.air = 0;
            if (low < 0 && lowTouch(ahead[k], earlier[k], probe)) low = k;
            if (k >= 4) continue;
            for (int i = 0; i < ahead[k].size(); i++) {
                Hit hit = ahead[k].get(i);
                if (bottom(hit) >= 1.5f) sneak |= HitMath.touches(hit, earlier[k][i], probe, List.of());
            }
        }
        if (low == 1) {
            jump = true;
        } else if (low == 2) {
            // A tick early is better than a hair late, as long as the jump still sees it through
            jump = true;
            for (int k = 0; k < AIR.length && jump; k++) {
                probe.pos.set(path[k][0], 0, path[k][1]);
                probe.air = AIR[k];
                jump = !lowTouch(ahead[k], earlier[k], probe);
            }
        }
        jump &= me.air <= 0.001f;
        if (!detour) {
            return new Coach(job.x(), job.z(), job.jump() || jump, job.sneak() || sneak, job.sprint(),
                    jump ? "Jump!" : sneak ? "Sneak!" : job.tip(), job.look(), job.strike());
        }
        return new Coach(target[0], target[1], jump, sneak, true, "Get clear!", job.look(), job.strike());
    }

    /** Height of the feet on each tick of a jump. */
    private static final float[] AIR = {0.42f, 0.75f, 1.0f, 1.17f, 1.25f, 1.25f, 1.18f, 1.02f, 0.80f, 0.50f, 0.12f};

    /** How far into a jump someone at this height is, or -1 on the ground. */
    private static int phase(float air) {
        if (air <= 0.001f) return -1;
        int best = 0;
        for (int i = 1; i < AIR.length; i++) {
            if (Math.abs(AIR[i] - air) <= Math.abs(AIR[best] - air)) best = i;
        }
        return best;
    }

    private static boolean lowTouch(List<Hit> hits, Hit[] earlier, Actor probe) {
        for (int i = 0; i < hits.size(); i++) {
            Hit hit = hits.get(i);
            if (bottom(hit) < 1.5f && top(hit) <= 0.9f && !(hit instanceof Hit.Idle)
                    && HitMath.touches(hit, earlier[i], probe, List.of())) {
                return true;
            }
        }
        return false;
    }

    /** Ticks a player heading for a spot stays untouched, hopping when they must, up to the horizon. */
    private static int survives(List<Hit>[] ahead, Hit[][] earlier, Actor me, float tx, float tz, Fence yard,
                                float windX, float windZ) {
        Actor probe = new Actor(me.id);
        float x = me.pos.x;
        float z = me.pos.z;
        int still = me.still;
        int phase = phase(me.air);
        for (int k = 0; k < HORIZON; k++) {
            float dx = tx - x;
            float dz = tz - z;
            float d = (float) Math.hypot(dx, dz);
            if (d > 0.04f) {
                float step = Math.min(Sim.SPRINT, d) / d;
                x += dx * step;
                z += dz * step;
                still = 0;
            } else {
                still++;
            }
            x += windX;
            z += windZ;
            if (yard != null && !yard.contains(x, z, 0.1f)) return k;
            if (phase >= 0 && ++phase >= AIR.length) phase = -1;
            // On the ground with something low arriving next tick: take off now
            if (phase < 0 && k + 1 < HORIZON) {
                float ex = tx - x, ez = tz - z;
                float e = (float) Math.hypot(ex, ez);
                float step = e > 0.04f ? Math.min(Sim.SPRINT, e) / e : 0;
                probe.pos.set(x + ex * step + windX, 0, z + ez * step + windZ);
                probe.air = 0;
                if (lowTouch(ahead[k + 1], earlier[k + 1], probe)) phase = 0;
            }
            probe.pos.set(x, 0, z);
            probe.air = phase < 0 ? 0 : AIR[phase];
            List<Hit> hits = ahead[k];
            for (int i = 0; i < hits.size(); i++) {
                Hit hit = hits.get(i);
                if (bottom(hit) >= 1.5f) continue;
                if (hit instanceof Hit.Idle idle) {
                    if (still >= HitMath.IDLE_TICKS && probe.distanceXZ(idle.x(), idle.z()) <= idle.radius()) return k;
                    continue;
                }
                if (HitMath.touches(hit, earlier[k][i], probe, List.of())) return k;
            }
        }
        return HORIZON;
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
