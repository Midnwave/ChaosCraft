package com.blockforge.chaoscraft.modes.devilsdream.attacks.reflex;

import com.blockforge.chaoscraft.api.rig.Actor;
import com.blockforge.chaoscraft.api.rig.Bone;
import com.blockforge.chaoscraft.api.rig.Coach;
import com.blockforge.chaoscraft.api.rig.Frame;
import com.blockforge.chaoscraft.api.rig.Hit;
import com.blockforge.chaoscraft.api.rig.HitMath;
import com.blockforge.chaoscraft.modes.devilsdream.attacks.display.NightHunt;
import com.blockforge.chaoscraft.modes.devilsdream.attacks.display.Toys;

import java.util.List;

/** What the dodge set shares: zones worked out from how things stand, aiming, and quick reflexes. */
abstract class ReflexHunt extends NightHunt {
    protected static final float PI = (float) Math.PI;
    protected static final float TAU = (float) (Math.PI * 2);
    /** A zone that ends here can be jumped. */
    protected static final float ANKLE = 0.65f;
    /** A zone that starts here can be ducked. */
    protected static final float NECK = 1.55f;

    /** How big things are, within what stays fair. */
    protected final float big() {
        return Math.max(0.85f, Math.min(1.15f, stage.size()));
    }

    protected final float pace() {
        return Math.max(0.8f, Math.min(1.4f, stage.speed()));
    }

    /** A length of time that shortens as the attack speeds up, but never below what a person needs. */
    protected final int span(float atNormalSpeed, int least) {
        return Math.max(least, ticks(atNormalSpeed));
    }

    protected final int count(String option) {
        return Math.round(stage.option(option));
    }

    @Override
    protected final void run(int t, Frame f) {
        step(t, f);
        for (Hit hit : live(t)) f.hit(hit);
    }

    protected abstract void step(int t, Frame f);

    /** Zones worked out as things stand now rather than booked: they hurt, and the coach sees them coming. */
    protected List<Hit> live(int t) {
        return List.of();
    }

    @Override
    protected final List<Hit> zones(int t) {
        List<Hit> all = threats.at(t);
        all.addAll(live(t));
        return all;
    }

    /** Draws a floor outline, refreshed often enough to stay up. */
    protected static void outline(int t, Frame f, Hit zone, int rgb) {
        if (t % 4 == 0) f.warn(zone, rgb);
    }

    /** Where a player will be if they carry on as they are, kept inside a circle round the middle. */
    protected static float[] ahead(Actor a, int ticks, float radius) {
        return Toys.within(a.pos.x + a.velocity.x * ticks, a.pos.z + a.velocity.z * ticks, radius);
    }

    protected static float bearing(float fromX, float fromZ, float toX, float toZ) {
        return (float) Math.atan2(toX - fromX, toZ - fromZ);
    }

    /** A heading as the yaw in degrees that a prop takes. */
    protected static float degrees(float heading) {
        return (float) -Math.toDegrees(heading);
    }

    /** Segments of a circle on the floor. */
    protected final Bone[] circle(int segments, String block, float width, float height) {
        Bone[] made = bones(segments);
        for (Bone bone : made) Toys.box(bone, block, 0, 0, 0, width, height, 1);
        return made;
    }

    protected static void pose(Frame f, Bone[] segments, float x, float z, float radius, float y) {
        float length = TAU * radius / segments.length * 1.08f;
        for (int i = 0; i < segments.length; i++) {
            float a = TAU * i / segments.length;
            f.bone(segments[i]).at(x + sin(a) * radius, y, z + cos(a) * radius).rotY(a + PI / 2).scale(1, 1, length);
        }
    }

    protected static void hide(Frame f, Bone... bones) {
        for (Bone bone : bones) f.bone(bone).hide();
    }

    /**
     * Adds the jump or the duck to a move when something is about to reach the player, for coaches that
     * steer for themselves.
     */
    protected final Coach reflexes(int t, Actor me, Coach coach) {
        float x = me.pos.x, z = me.pos.z;
        if (coach.x() != null) {
            float dx = coach.x() - x, dz = coach.z() - z;
            float far = (float) Math.sqrt(dx * dx + dz * dz);
            if (far > 1e-4f) {
                float go = Math.min(0.28f, far) / far;
                x += dx * go;
                z += dz * go;
            }
        }
        Actor probe = new Actor(me.id);
        probe.pos.set(x, 0, z);
        boolean jump = false, duck = false;
        for (int k = 0; k <= 2; k++) {
            for (Hit hit : zones(t + k)) {
                if (top(hit) <= 0.9f) jump |= HitMath.touches(hit, null, probe, List.of());
                else if (bottom(hit) >= 1.5f) duck |= HitMath.touches(hit, null, probe, List.of());
            }
        }
        if (jump && me.air <= 0.001f) coach = coach.andJump();
        return duck ? coach.andSneak() : coach;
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

    /** Run to a spot, or stand if already there. */
    protected static Coach runTo(Actor me, float x, float z, String tip) {
        return me.distanceXZ(x, z) < 0.12f ? new Coach(null, null, false, false, false, tip) : Coach.run(x, z, tip);
    }
}
