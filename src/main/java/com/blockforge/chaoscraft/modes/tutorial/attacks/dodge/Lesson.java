package com.blockforge.chaoscraft.modes.tutorial.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;
import org.joml.Vector3f;

/** Shared bits of the training ground's attacks: friendly timing, aiming and floor marks. */
abstract class Lesson extends ZoneScript {
    static final int MARK = 0xFFB020;

    /** A number of ticks at the current speed, never shorter than {@code least}. */
    protected final int beat(float ticks, int least) {
        return Math.max(least, Math.round(ticks / stage.speed()));
    }

    /** Where a player will be in so many ticks if they carry on as they are, kept inside a fence. */
    protected static Vector3f ahead(Actor actor, int ticks, Fence fence) {
        float vx = actor.velocity.x;
        float vz = actor.velocity.z;
        float speed = (float) Math.hypot(vx, vz);
        if (speed > 0.3f) {
            vx *= 0.3f / speed;
            vz *= 0.3f / speed;
        }
        Vector3f at = new Vector3f(actor.pos.x + vx * ticks, 0, actor.pos.z + vz * ticks);
        if (fence != null) fence.hold(at);
        return at;
    }

    /** Keeps an outline on the floor under something that is about to come down. */
    protected static void mark(Frame f, int t, Hit zone) {
        if (t % 4 == 0) f.warn(zone, MARK);
    }

    protected static void hide(Frame f, Bone... bones) {
        for (Bone bone : bones) f.bone(bone).hide();
    }
}
