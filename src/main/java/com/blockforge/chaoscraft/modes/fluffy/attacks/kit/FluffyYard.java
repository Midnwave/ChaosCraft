package com.blockforge.chaoscraft.modes.fluffy.attacks.kit;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.fluffy.attacks.dodge.FluffyShapes;

import java.util.List;

/** An attack inside a candy cane fence, with its dangers written down ahead of time. */
public abstract class FluffyYard extends ZoneScript {
    protected final Dangers dangers = new Dangers();
    protected float size;
    private Bone edge;

    /** Radius of the yard. */
    protected abstract float yard();

    protected abstract void make();

    protected abstract void play(int t, Frame f);

    @Override
    protected final void build() {
        size = stage.size();
        edge = bone();
        edge(edge);
        make();
    }

    /** The fence players see. A boxed yard overrides this and {@link #fence}. */
    protected void edge(Bone bone) {
        FluffyShapes.candyFence(bone, yard());
    }

    /** Writes down a danger found out about while running. */
    protected final void plan(int from, int to, java.util.function.IntFunction<Hit> zone) {
        dangers.add(from, to, zone);
        replan();
    }

    protected final void plan(int from, int to, Hit zone) {
        plan(from, to, t -> zone);
    }

    private Rehearsal rehearsal;

    /** For yards where several things arrive at once: rehearse each way out before taking it. */
    protected final Coach rehearse(int t, Actor me) {
        if (rehearsal == null) rehearsal = new Rehearsal(this::at);
        return rehearsal.coach(t, me, fence(t));
    }

    @Override
    public Fence fence(int t) {
        return Fence.circle(0, 0, yard());
    }

    @Override
    public Coach coach(int t, Actor me) {
        Coach coach = super.coach(t, me);
        // A ripple is hopped on the spot: running along with it would keep you in it
        Actor here = new Actor(me.id);
        here.pos.set(me.pos.x, 0, me.pos.z);
        boolean near = false, now = false;
        for (int k = 0; k < 11; k++) {
            List<Hit> ahead = at(t + k);
            Hit[] earlier = HitMath.pair(ahead, at(t + k - 1));
            for (int i = 0; i < ahead.size(); i++) {
                if (!HitMath.touches(ahead.get(i), earlier[i], here, List.of())) continue;
                // Something else is about to hit this spot: leave it to the usual dodge
                if (!(ahead.get(i) instanceof Hit.Ring)) return coach;
                near |= k < 6;
                now |= k >= 1 && k <= 2;
            }
        }
        boolean hanging = me.air > 0.001f && at(t).stream().anyMatch(h -> h instanceof Hit.Ring);
        if (!near && !hanging) return coach;
        return new Coach(null, null, now && me.air <= 0.001f, coach.sneak(), false, "Jump!", coach.look(),
                coach.strike());
    }

    @Override
    protected final List<Hit> danger(int t) {
        return dangers.at(t);
    }

    @Override
    protected final void show(int t, Frame f) {
        f.bone(edge).at(0, -1.4f * (1 - smooth(t / 10f)), 0);
        play(t, f);
    }

    /** A time in ticks made shorter or longer by the speed setting. */
    protected final int beat(float ticks) {
        return Math.max(1, Math.round(ticks / stage.speed()));
    }

    /** Where the target is now, pulled inside the yard. */
    protected final float[] aim(Actor actor, float margin) {
        float x = actor.pos.x, z = actor.pos.z;
        float out = (float) Math.hypot(x, z);
        float most = yard() - margin;
        if (out > most) {
            x *= most / out;
            z *= most / out;
        }
        return new float[]{x, z};
    }
}
