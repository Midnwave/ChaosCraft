package com.blockforge.chaoscraft.modes.tutorial.attacks.display;

import com.blockforge.chaoscraft.api.rig.*;
import org.joml.Vector3f;

/** A dodge built from zones, with the training ground's friendly timing and floor marks. */
public abstract class ToyZone extends ZoneScript {
    public static final int MARK = 0xFFB020;

    /** A number of ticks at the current speed, never shorter than {@code least}. */
    protected final int beat(float ticks, int least) {
        return Math.max(least, Math.round(ticks / stage.speed()));
    }

    protected static void hide(Frame f, Bone... bones) {
        for (Bone bone : bones) f.bone(bone).hide();
    }

    /** Keeps an outline on the floor under something that is about to happen. */
    protected static void mark(Frame f, int t, Hit zone) {
        if (t % 4 == 0) f.warn(zone, MARK);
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

    /** How far below the floor a thing still is while it arrives, or again as it leaves. */
    protected final float sunk(int t) {
        return 6 * (1 - smooth(t / 18f)) + 7 * smooth((t - duration() + 16) / 16f);
    }

    /** The well done at the end. */
    protected final void cheer(int t, Frame f) {
        if (t == duration() - 14) f.sound("entity.player.levelup", 0, 1, 0, 1.5f, 1.4f);
    }
}
