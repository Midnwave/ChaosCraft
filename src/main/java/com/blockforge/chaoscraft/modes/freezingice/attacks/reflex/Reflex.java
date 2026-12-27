package com.blockforge.chaoscraft.modes.freezingice.attacks.reflex;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.freezingice.attacks.display.IceShapes;

/**
 * What the dodge attacks share: a rim of ice shards that holds players to a small floor, and a few sums.
 * The floor is slippery, so every safe place leaves room to slide.
 */
abstract class Reflex extends ZoneScript {
    private Bone rim;

    /** Radius of the floor the players are held to. */
    protected float yard() {
        return 8;
    }

    /** Builds the edge of the floor. */
    protected void edge(Bone bone) {
        IceShapes.rim(bone, yard() + 0.5f);
    }

    /** Builds the bones. */
    protected abstract void make();

    /** Poses everything for one tick. */
    protected abstract void pose(int t, Frame f);

    @Override
    protected final void build() {
        make();
        rim = bone();
        edge(rim);
    }

    @Override
    public Fence fence(int t) {
        return Fence.circle(0, 0, yard());
    }

    @Override
    protected final void show(int t, Frame f) {
        f.bone(rim).at(0, -1.3f * (1 - smooth(t / 12f)), 0);
        pose(t, f);
    }

    /** A time in ticks, shorter at higher speed but never under the least. */
    protected final int paced(float base, int least) {
        return Math.max(least, Math.round(base / stage.speed()));
    }

    /** A speed in blocks a tick that follows the speed knob within fair limits. */
    protected final float fast(float base, float least, float most) {
        return clamp(base * stage.speed(), least, most);
    }

    protected final int count(String option) {
        return Math.round(stage.option(option));
    }

    protected final float random(float from, float to) {
        return from + stage.random.nextFloat() * (to - from);
    }

    protected final int sign() {
        return stage.random.nextBoolean() ? 1 : -1;
    }

    protected static float heading(float dx, float dz) {
        return (float) Math.atan2(dx, dz);
    }

    protected static float distance(float ax, float az, float bx, float bz) {
        return (float) Math.hypot(ax - bx, az - bz);
    }

    protected static float clamp(float v, float least, float most) {
        return Math.max(least, Math.min(most, v));
    }

    /** Run there, or stand if there already. */
    protected static Coach steer(Actor me, float x, float z, String tip) {
        return me.distanceXZ(x, z) < 0.15f ? Coach.NONE : Coach.run(x, z, tip);
    }
}
