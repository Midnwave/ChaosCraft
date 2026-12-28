package com.blockforge.chaoscraft.modes.devilsdream.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.List;

/** What most of the dream's attacks share: a held yard and a few ways to pose blocks. */
abstract class DreamScript extends ZoneScript {
    protected static final float PI = (float) Math.PI;
    protected static final float TAU = (float) (Math.PI * 2);

    private Fence yard;

    /** Chains players to a patch of floor and draws the rail. Call from build(). */
    protected final void hold(Fence fence) {
        yard = fence;
        rail(fence);
    }

    @Override
    public Fence fence(int t) {
        return yard;
    }

    /**
     * The automatic dodge, with two bits of sense added: stay down until the back edge of a high ripple
     * has passed, and never step into something that is burning right now.
     */
    @Override
    public Coach coach(int t, Actor me) {
        Coach coach = super.coach(t, me);
        List<Hit> now = at(t);
        List<Hit> before = at(t - 1);
        if (coach.x() != null && stepsInto(coach, me, now, before)) {
            coach = new Coach(null, null, coach.jump(), coach.sneak(), false, "Wait!", coach.look(), coach.strike());
        }
        for (int i = 0; i < now.size() && i < before.size(); i++) {
            if (now.get(i) instanceof Hit.Ring ring && ring.yMin() >= 1.5f && me.air <= 0.001f) {
                Actor standing = new Actor(me.id);
                standing.pos.set(me.pos.x, 0, me.pos.z);
                if (HitMath.touches(ring, before.get(i), standing, List.of())) return coach.andSneak();
            }
        }
        return coach;
    }

    private static boolean stepsInto(Coach coach, Actor me, List<Hit> now, List<Hit> before) {
        float dx = coach.x() - me.pos.x;
        float dz = coach.z() - me.pos.z;
        float distance = (float) Math.sqrt(dx * dx + dz * dz);
        if (distance < 1e-3f) return false;
        float step = Math.min(coach.sprint() ? Sim.SPRINT : Sim.WALK, distance) / distance;
        Actor here = new Actor(me.id);
        here.pos.set(me.pos.x, me.air, me.pos.z);
        here.air = me.air;
        Actor there = new Actor(me.id);
        there.pos.set(me.pos.x + dx * step, me.air, me.pos.z + dz * step);
        there.air = coach.jump() && me.air <= 0.001f ? 0.42f : me.air;
        for (int i = 0; i < now.size(); i++) {
            Hit hit = now.get(i);
            if (hit instanceof Hit.Motion || hit instanceof Hit.Idle || hit instanceof Hit.Stare
                    || hit instanceof Hit.Unseen || hit instanceof Hit.Gaze) {
                continue;
            }
            Hit old = i < before.size() ? before.get(i) : null;
            if (HitMath.touches(hit, old, there, List.of()) && !HitMath.touches(hit, old, here, List.of())) return true;
        }
        return false;
    }

    /** Heights of a jump, tick by tick. */
    private static final float[] ARC = {0.42f, 0.753f, 1.001f, 1.166f, 1.249f, 1.252f, 1.177f, 1.024f, 0.797f, 0.496f,
            0.127f};
    private static final float[][] NEAR = {{0, 0}, {0.12f, 0}, {-0.12f, 0}, {0, 0.12f}, {0, -0.12f}};
    private static final float[] REACHES = {0.6f, 1.2f, 1.9f, 2.7f, 3.6f, 4.6f, 5.8f, 7.2f, 9f};

    private float[] course;
    private int leapt = -100;
    private int searchAfter;

    /** One choice walked out: how long it stays clear, and what to do on the first tick of it. */
    private record Walk(int lasts, boolean jump, boolean sneak, float x, float z) {}

    /**
     * A closer look than the automatic coach takes, for moving things that have to be jumped on the run:
     * each choice is walked out tick by tick, jumps and ducking included.
     */
    protected final Coach steer(int t, Actor me, String words) {
        int horizon = lead();
        boolean quiet = true;
        for (int k = 0; k < horizon; k++) quiet &= at(t + k).isEmpty();
        if (quiet) return Coach.NONE;
        int air = me.air > 0.001f ? Math.max(1, Math.min(ARC.length, t - leapt)) : 0;

        float[] best = course == null ? new float[]{me.pos.x, me.pos.z} : course;
        Walk walk = walk(t, me, best, horizon, air);
        if (walk.lasts() < horizon) {
            float[] here = {me.pos.x, me.pos.z};
            Walk still = walk(t, me, here, horizon, air);
            if (still.lasts() > walk.lasts()) {
                walk = still;
                best = here;
            }
            if (walk.lasts() < horizon && t >= searchAfter) {
                Fence fence = leash(t);
                search:
                for (float reach : REACHES) {
                    for (int i = 0; i < 16; i++) {
                        float a = TAU * i / 16;
                        float[] spot = {me.pos.x + sin(a) * reach, me.pos.z + cos(a) * reach};
                        if (fence != null && !fence.contains(spot[0], spot[1], -0.15f)) continue;
                        Walk tried = walk(t, me, spot, horizon, air);
                        if (tried.lasts() > walk.lasts()) {
                            walk = tried;
                            best = spot;
                            if (tried.lasts() >= horizon) break search;
                        }
                    }
                }
                if (walk.lasts() < horizon) searchAfter = t + 2;
            }
        }
        course = best;
        boolean moving = Math.hypot(walk.x() - me.pos.x, walk.z() - me.pos.z) > 0.03;
        Coach coach = moving ? Coach.run(walk.x(), walk.z(), words) : Coach.NONE;
        if (walk.jump()) {
            leapt = t;
            coach = coach.andJump();
        }
        return walk.sneak() ? coach.andSneak() : coach;
    }

    private Walk walk(int t, Actor me, float[] spot, int horizon, int air) {
        Fence fence = leash(t);
        boolean inside = fence != null && fence.contains(me.pos.x, me.pos.z, 0.6f);
        Actor probe = new Actor(me.id);
        probe.still = me.still;
        float x = me.pos.x, z = me.pos.z;
        boolean firstJump = false, firstSneak = false;
        float firstX = x, firstZ = z;
        for (int k = 0; k < horizon; k++) {
            float aimX = spot[0], aimZ = spot[1];
            // Where standing still is punished, pace about the spot once there
            if (Math.hypot(aimX - x, aimZ - z) < 0.6 && idling(t + k)) {
                aimX += cos((t + k) * 0.4f) * 0.6f;
                aimZ += sin((t + k) * 0.4f) * 0.6f;
            }
            float dx = aimX - x, dz = aimZ - z;
            float distance = (float) Math.sqrt(dx * dx + dz * dz);
            float step = distance > 1e-4f ? Math.min(Sim.SPRINT, distance) / distance : 0;
            boolean duck = false, leap = false;
            if (air == 0) {
                for (int ahead = 0; ahead <= 1 && !duck; ahead++) {
                    duck = struck(t + k + ahead, probe, x + dx * step, z + dz * step, 0, 1.8f, true);
                }
                if (duck) {
                    step = distance > 1e-4f ? Math.min(Sim.SNEAK, distance) / distance : 0;
                } else {
                    float further = Math.min(2, distance > 1e-4f ? distance / Math.max(0.01f, distance * step) : 0);
                    leap = struck(t + k + 1, probe, x + dx * step * further, z + dz * step * further, 0, 1.8f, false);
                }
            }
            x += dx * step;
            z += dz * step;
            if (air > 0 || leap) air = air >= ARC.length ? 0 : air + 1;
            if (k == 0) {
                firstJump = leap;
                firstSneak = duck;
                firstX = aimX;
                firstZ = aimZ;
            }
            if (inside && !fence.contains(x, z, 0.1f)) return new Walk(k, firstJump, firstSneak, firstX, firstZ);
            probe.sneaking = duck;
            probe.air = air == 0 ? 0 : ARC[air - 1];
            probe.velocity.set(dx * step, 0, dz * step);
            probe.pos.set(x, probe.air, z);
            probe.settle();
            boolean arrived = distance <= Sim.SPRINT;
            List<Hit> hits = at(t + k);
            List<Hit> before = at(t + k - 1);
            for (int i = 0; i < hits.size(); i++) {
                Hit hit = hits.get(i);
                if (hit instanceof Hit.Stare || hit instanceof Hit.Unseen || hit instanceof Hit.Gaze) continue;
                Hit old = i < before.size() ? before.get(i) : null;
                for (int m = 0; m < (arrived ? NEAR.length : 1); m++) {
                    probe.pos.set(x + NEAR[m][0], probe.air, z + NEAR[m][1]);
                    if (HitMath.touches(hit, old, probe, List.of())) {
                        return new Walk(k, firstJump, firstSneak, firstX, firstZ);
                    }
                }
            }
        }
        return new Walk(horizon, firstJump, firstSneak, firstX, firstZ);
    }

    private boolean idling(int t) {
        for (Hit hit : at(t)) if (hit instanceof Hit.Idle) return true;
        return false;
    }

    /** Would a high zone (or else a low one) touch a player standing there on a tick? */
    private boolean struck(int t, Actor me, float x, float z, float air, float height, boolean high) {
        List<Hit> hits = at(t);
        List<Hit> before = at(t - 1);
        Actor probe = new Actor(me.id);
        probe.air = air;
        probe.pos.set(x, air, z);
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
            if (HitMath.touches(hit, i < before.size() ? before.get(i) : null, probe, List.of())) return true;
        }
        return false;
    }

    /** Extra breathing space between the steps of an attack, if the owner asks for some. */
    protected final int rest() {
        return Math.round(stage.option("rest-ticks"));
    }

    /** A length of time that gets shorter the faster the attack runs. */
    protected final int ticks(float atNormalSpeed) {
        return Math.max(1, Math.round(atNormalSpeed / stage.speed()));
    }

    protected final Bone[] bones(int count) {
        Bone[] made = new Bone[count];
        for (int i = 0; i < count; i++) made[i] = bone();
        return made;
    }

    /** A bar one block long, to be stretched between two points by {@link #span}. */
    protected final Bone bar(String block, float width, float height) {
        Bone bone = bone();
        Dream.box(bone, block, 0, 0, 0, width, height, 1);
        return bone;
    }

    protected static Frame.State span(Frame f, Bone bar, float x1, float z1, float x2, float z2, float y) {
        float dx = x2 - x1;
        float dz = z2 - z1;
        float length = (float) Math.sqrt(dx * dx + dz * dz);
        return f.bone(bar).at((x1 + x2) / 2, y, (z1 + z2) / 2).rotY(Math.atan2(dx, dz)).scale(1, 1, length);
    }

    protected static Frame.State put(Frame f, Bone bone, float x, float y, float z) {
        return f.bone(bone).at(x, y, z);
    }

    protected static void hide(Frame f, Bone... hidden) {
        for (Bone bone : hidden) f.bone(bone).hide();
    }

    /** Segments of a circle or an arc, posed by {@link #arc}. */
    protected final Bone[] wave(int segments, String block, String trim, float width, float height) {
        Bone[] made = bones(segments);
        for (Bone bone : made) {
            Dream.box(bone, block, 0, 0, 0, width, height, 1);
            Dream.box(bone, trim, 0, height * 0.55f, 0, width * 0.55f, height * 0.25f, 1);
        }
        return made;
    }

    protected static void arc(Frame f, Bone[] segments, float x, float z, float radius, float from, float to, float y) {
        if (radius <= 0.05f) {
            hide(f, segments);
            return;
        }
        float step = (to - from) / segments.length;
        float length = Math.abs(step) * radius * 1.1f;
        for (int i = 0; i < segments.length; i++) {
            float a = from + step * (i + 0.5f);
            Frame.State segment = f.bone(segments[i]);
            segment.visible = true;
            segment.at(x + sin(a) * radius, y, z + cos(a) * radius).rotY(a + PI / 2).scale(1, 1, length);
        }
    }

    /** A spot in the yard, {@code radius} from the middle at {@code angle}. */
    protected static float[] polar(float angle, float radius) {
        return new float[]{sin(angle) * radius, cos(angle) * radius};
    }

    protected final float roll(float low, float high) {
        return low + stage.random.nextFloat() * (high - low);
    }

    /** Keeps a point within a circle round the middle. */
    protected static float[] within(float x, float z, float radius) {
        float d = (float) Math.sqrt(x * x + z * z);
        return d <= radius ? new float[]{x, z} : new float[]{x / d * radius, z / d * radius};
    }

    /** The angle to face so that every spot in {@code avoid} is as far out of view as it can be. */
    protected static float away(Actor me, List<float[]> avoid) {
        float best = 0;
        double most = -1;
        for (int i = 0; i < 72; i++) {
            float a = TAU * i / 72;
            double nearest = Math.PI;
            for (float[] spot : avoid) {
                double bearing = Math.atan2(spot[0] - me.pos.x, spot[1] - me.pos.z);
                nearest = Math.min(nearest, Math.abs(wrap(a - bearing)));
            }
            if (nearest > most) {
                most = nearest;
                best = a;
            }
        }
        return best;
    }
}
