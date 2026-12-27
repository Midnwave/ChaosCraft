package com.blockforge.chaoscraft.modes.fluffy.attacks.reflex;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.fluffy.attacks.kit.FluffyYard;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.List;

/** A short attack in a candy yard, with the little sums the dodge set shares. */
abstract class Reflex extends FluffyYard {
    /** The tick it is all over; set in make(). */
    protected int end = 200;

    @Override
    public final int duration() {
        return end;
    }

    /** A yard that grows a little with the size setting. */
    protected final float sized(float radius) {
        return radius * (0.7f + 0.3f * stage.size());
    }

    /** A spot seen from a heading: u off to one side, v ahead. */
    protected static float[] turned(float x, float z, double yaw, float u, float v) {
        float s = sin(yaw), c = cos(yaw);
        return new float[]{x + u * c + v * s, z - u * s + v * c};
    }

    protected static float heading(float dx, float dz) {
        return (float) Math.atan2(dx, dz);
    }

    /** The spot, pulled inside the fence. */
    protected final float[] inside(float x, float z, float margin) {
        float out = (float) Math.hypot(x, z), most = yard() - margin;
        if (out <= most) return new float[]{x, z};
        return new float[]{x * most / out, z * most / out};
    }

    /** Where someone will be if they carry on as they are. */
    protected final float[] leading(Actor actor, int ticks, float margin) {
        return inside(actor.pos.x + actor.velocity.x * ticks, actor.pos.z + actor.velocity.z * ticks, margin);
    }

    /** Keeps outlines on the floor where something is about to land. */
    protected static void mark(int t, Frame f, int colour, Hit... zones) {
        if (t % 3 != 0) return;
        for (Hit zone : zones) f.warn(zone, colour);
    }

    /** A circle of dots on the floor. */
    protected static void ring(Frame f, int colour, float x, float y, float z, float radius, int dots) {
        for (int i = 0; i < dots; i++) {
            double a = Math.PI * 2 * i / dots;
            f.dust(colour, x + sin(a) * radius, y, z + cos(a) * radius, 1, 0, 1.2f);
        }
    }

    /** Lays a one block long bone from one point to another. */
    protected static void stretch(Frame.State state, float x1, float y1, float z1, float x2, float y2, float z2) {
        Vector3f way = new Vector3f(x2 - x1, y2 - y1, z2 - z1);
        float length = way.length();
        state.at(x1, y1, z1).scale(1, 1, Math.max(0.01f, length));
        if (length > 1e-3f) state.rot.set(new Quaternionf().rotationTo(new Vector3f(0, 0, 1), way.div(length)));
    }

    /** Adds the hop or the duck the zones over a player's feet ask for in the next few ticks. */
    protected final Coach timed(int t, Actor me, Coach way) {
        Actor probe = new Actor(me.id);
        probe.pos.set(me.pos.x, 0, me.pos.z);
        boolean jump = false, sneak = false;
        for (int k = 0; k <= 4; k++) {
            List<Hit> hits = at(t + k);
            Hit[] earlier = HitMath.pair(hits, at(t + k - 1));
            for (int i = 0; i < hits.size(); i++) {
                Hit hit = hits.get(i);
                if (!HitMath.touches(hit, earlier[i], probe, List.of())) continue;
                if (top(hit) <= 0.9f) jump |= k >= 1 && k <= 2;
                else if (bottom(hit) >= 1.5f) sneak = true;
            }
        }
        if (jump && me.air <= 0.001f) way = way.andJump();
        if (sneak) way = way.andSneak();
        return way;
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
