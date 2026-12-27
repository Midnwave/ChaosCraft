package com.blockforge.chaoscraft.api.rig;

import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.List;

/** Works out whether a player is touched. */
public final class HitMath {
    private HitMath() {}

    /** Points across the player's footprint; each is tested as a vertical line from feet to head. */
    private static final float[][] FOOTPRINT = footprint();

    private static float[][] footprint() {
        float[][] points = new float[17][];
        points[0] = new float[]{0, 0};
        for (int i = 0; i < 8; i++) {
            double a = Math.PI * 2 * i / 8;
            points[1 + i] = new float[]{(float) Math.cos(a) * Actor.RADIUS, (float) Math.sin(a) * Actor.RADIUS};
            points[9 + i] = new float[]{(float) Math.cos(a) * Actor.RADIUS / 2, (float) Math.sin(a) * Actor.RADIUS / 2};
        }
        return points;
    }

    /** A block placed in the attack's space. */
    public static final class Box {
        public final Vector3f center = new Vector3f();
        public final Vector3f half = new Vector3f();
        public final Quaternionf rot = new Quaternionf();
        public boolean present;

        public void set(Frame.State state, Part part) {
            center.set(part.center).mul(state.scale);
            state.rot.transform(center).add(state.pos);
            half.set(part.half).mul(state.scale).absolute();
            state.rot.mul(part.rot, rot);
            present = state.visible && half.x > 1e-4f && half.y > 1e-4f && half.z > 1e-4f;
        }

        public void set(Box other) {
            center.set(other.center);
            half.set(other.half);
            rot.set(other.rot);
            present = other.present;
        }
    }

    /** Does the box, moving from where it was last tick, touch the player? */
    public static boolean touches(Box previous, Box now, Actor actor) {
        float height = actor.height();
        if (!previous.present) return touches(now.center, now.half, now.rot, actor.pos, height);

        float travel = previous.center.distance(now.center);
        float reach = now.half.length() + travel + 1.5f;
        float dx = now.center.x - actor.pos.x;
        float dy = now.center.y - (actor.pos.y + height / 2);
        float dz = now.center.z - actor.pos.z;
        if (dx * dx + dy * dy + dz * dz > reach * reach) return false;

        // Fast blocks are checked in between, so they cannot skip through a player
        int steps = Math.min(8, Math.max(1, (int) Math.ceil(travel / 0.35f)));
        Vector3f center = new Vector3f();
        Quaternionf rot = new Quaternionf();
        for (int i = 1; i <= steps; i++) {
            float t = (float) i / steps;
            previous.center.lerp(now.center, t, center);
            previous.rot.slerp(now.rot, t, rot);
            if (touches(center, now.half, rot, actor.pos, height)) return true;
        }
        return false;
    }

    private static boolean touches(Vector3f center, Vector3f half, Quaternionf rot, Vector3f feet, float height) {
        Quaternionf inverse = new Quaternionf(rot).conjugate();
        Vector3f up = inverse.transform(new Vector3f(0, height, 0));
        Vector3f from = new Vector3f();
        for (float[] point : FOOTPRINT) {
            from.set(feet.x + point[0] - center.x, feet.y - center.y, feet.z + point[1] - center.z);
            inverse.transform(from);
            if (segmentHitsBox(from, up, half)) return true;
        }
        return false;
    }

    /** Segment from a point, along a direction, against a box centred on zero. */
    private static boolean segmentHitsBox(Vector3f from, Vector3f along, Vector3f half) {
        float near = 0;
        float far = 1;
        for (int axis = 0; axis < 3; axis++) {
            float o = from.get(axis);
            float d = along.get(axis);
            float h = half.get(axis);
            if (Math.abs(d) < 1e-6f) {
                if (o < -h || o > h) return false;
                continue;
            }
            float a = (-h - o) / d;
            float b = (h - o) / d;
            near = Math.max(near, Math.min(a, b));
            far = Math.min(far, Math.max(a, b));
            if (near > far) return false;
        }
        return true;
    }

    /** The furthest a ring can travel in one tick and still be the same ring. */
    private static final float RING_STEP = 3f;

    /**
     * For each zone of a tick, what it was the tick before, or null. A ring is matched by where its
     * centre and height are and by the nearest radius, not by its place in the list: when one ring ends,
     * the next must not look as if it swept across the gap between them.
     */
    public static Hit[] pair(List<Hit> now, List<Hit> before) {
        Hit[] earlier = new Hit[now.size()];
        boolean[] taken = new boolean[before.size()];
        while (true) {
            int ring = -1;
            int match = -1;
            float least = RING_STEP;
            for (int i = 0; i < earlier.length; i++) {
                if (earlier[i] != null || !(now.get(i) instanceof Hit.Ring a)) continue;
                for (int j = 0; j < taken.length; j++) {
                    if (taken[j] || !(before.get(j) instanceof Hit.Ring b)) continue;
                    if (a.x() != b.x() || a.z() != b.z() || a.yMin() != b.yMin() || a.yMax() != b.yMax()) continue;
                    float step = Math.abs(a.radius() - b.radius());
                    if (step <= least) {
                        least = step;
                        ring = i;
                        match = j;
                    }
                }
            }
            if (ring < 0) return earlier;
            earlier[ring] = before.get(match);
            taken[match] = true;
        }
    }

    public static boolean touches(Hit hit, Hit previous, Actor actor, List<Box> cover) {
        float height = actor.height();
        return switch (hit) {
            case Hit.Ring ring -> {
                float inner = ring.radius();
                float outer = ring.radius();
                if (previous instanceof Hit.Ring before && before.x() == ring.x() && before.z() == ring.z()) {
                    inner = Math.min(inner, before.radius());
                    outer = Math.max(outer, before.radius());
                }
                float distance = actor.distanceXZ(ring.x(), ring.z());
                float margin = ring.width() / 2 + Actor.RADIUS;
                yield distance >= inner - margin && distance <= outer + margin
                        && overlaps(actor.air, height, ring.yMin(), ring.yMax());
            }
            case Hit.Circle circle -> actor.distanceXZ(circle.x(), circle.z()) <= circle.radius() + Actor.RADIUS
                    && overlaps(actor.air, height, circle.yMin(), circle.yMax());
            case Hit.Sector sector -> {
                float distance = actor.distanceXZ(sector.x(), sector.z());
                if (distance < sector.rMin() - Actor.RADIUS || distance > sector.rMax() + Actor.RADIUS) yield false;
                if (!overlaps(actor.air, height, sector.yMin(), sector.yMax())) yield false;
                double angle = Math.atan2(actor.pos.x - sector.x(), actor.pos.z - sector.z());
                double slack = Math.atan2(Actor.RADIUS, Math.max(distance, 0.5f));
                double middle = (sector.from() + sector.to()) / 2.0;
                double span = Math.abs(sector.to() - sector.from()) / 2.0;
                yield Math.abs(DodgeScript.wrap(angle - middle)) <= span + slack;
            }
            case Hit.Lane lane -> DodgeScript.fromLine(actor.pos.x, actor.pos.z, lane.x1(), lane.z1(), lane.x2(),
                    lane.z2()) <= lane.width() / 2 + Actor.RADIUS && overlaps(actor.air, height, lane.yMin(), lane.yMax());
            case Hit.Rect rect -> {
                float dx = actor.pos.x - rect.x();
                float dz = actor.pos.z - rect.z();
                float cos = (float) Math.cos(rect.yaw());
                float sin = (float) Math.sin(rect.yaw());
                yield Math.abs(dx * cos - dz * sin) <= rect.halfX() + Actor.RADIUS
                        && Math.abs(dx * sin + dz * cos) <= rect.halfZ() + Actor.RADIUS
                        && overlaps(actor.air, height, rect.yMin(), rect.yMax());
            }
            case Hit.Motion still -> actor.distanceXZ(still.x(), still.z()) <= still.radius()
                    && (Math.hypot(actor.velocity.x, actor.velocity.z) > 0.04 || actor.air > 0.3f);
            // A moment's grace, so one late movement packet does not count as standing still
            case Hit.Idle idle -> actor.distanceXZ(idle.x(), idle.z()) <= idle.radius() && actor.still >= IDLE_TICKS;
            case Hit.Stare stare -> actor.distanceXZ(stare.x(), stare.z()) <= stare.radius()
                    && actor.looksAt(stare.atX(), stare.atZ(), STARE_ANGLE);
            case Hit.Unseen unseen -> actor.distanceXZ(unseen.x(), unseen.z()) <= unseen.radius()
                    && !actor.looksAt(unseen.atX(), unseen.atZ(), SEEN_ANGLE);
            case Hit.Gaze gaze -> actor.distanceXZ(gaze.x(), gaze.z()) <= gaze.radius()
                    && !covered(gaze.eye(), actor, cover);
        };
    }

    /** Ticks of standing before an {@link Hit.Idle} zone bites. */
    public static final int IDLE_TICKS = 6;
    /** Looking within this of a spot counts as staring at it. */
    public static final double STARE_ANGLE = Math.toRadians(40);
    /** Looking within this of a spot counts as keeping it in sight. */
    public static final double SEEN_ANGLE = Math.toRadians(55);

    private static boolean overlaps(float feet, float height, float min, float max) {
        return feet < max && feet + height > min;
    }

    /** Is something between the eye and the player's chest? */
    public static boolean covered(Vector3f eye, Actor actor, List<Box> cover) {
        Vector3f chest = new Vector3f(actor.pos.x, actor.pos.y + actor.height() * 0.6f, actor.pos.z);
        for (Box box : cover) {
            if (!box.present) continue;
            Quaternionf inverse = new Quaternionf(box.rot).conjugate();
            Vector3f from = inverse.transform(new Vector3f(eye).sub(box.center));
            Vector3f along = inverse.transform(new Vector3f(chest).sub(eye));
            if (segmentHitsBox(from, along, box.half)) return true;
        }
        return false;
    }
}
