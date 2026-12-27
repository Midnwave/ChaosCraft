package com.blockforge.chaoscraft.modes.chain.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.Frame;
import com.blockforge.chaoscraft.api.rig.Hit;
import com.blockforge.chaoscraft.api.rig.ZoneScript;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

/**
 * What the chain's four ModelEngine bosses share: a running order of moves, turning and the figure.
 * A move's zones only exist once the boss has committed to it, so it is aimed at where you are then,
 * and it always commits at least a warning ahead of the first thing that can hurt.
 */
abstract class ChainBossScript extends ZoneScript {

    /** One move: the boss travels from {@code start}, commits at {@code commit}, animates from {@code go}. */
    static final class Act {
        final String kind;
        final int start, commit, go, end;
        boolean started, set;
        /** Heading it turns from and to, where it stands, and the spot the move was aimed at. */
        float from, yaw;
        final Vector3f at = new Vector3f(), aim = new Vector3f(), origin = new Vector3f();

        Act(String kind, int start, int commit, int go, int end) {
            this.kind = kind;
            this.start = start;
            this.commit = commit;
            this.go = go;
            this.end = end;
        }
    }

    protected final List<Act> acts = new ArrayList<>();
    protected final Vector3f pos = new Vector3f();
    protected float yaw = (float) Math.PI, size = 1, speed = 1, height;
    private String animation = "spawn";
    private int since;

    @Override
    protected final void build() {
        // Jump and sneak heights are fixed, so a boss only grows a little
        size = Math.max(0.9f, Math.min(1.1f, stage.size()));
        speed = stage.speed();
        plan();
    }

    /** Chooses the running order with {@link #add} and builds the blocks. */
    protected abstract void plan();

    /** A move has just been committed to: aim it. */
    protected abstract void commit(Act act);

    /** Where to walk during a move's travel time; only asked when it has one. */
    protected void leave(Act act) {
        act.at.set(pos);
    }

    /** Ticks a moment of an animation takes at the current speed. */
    protected final int ticks(float seconds) {
        return Math.max(1, Math.round(seconds * 20 / speed));
    }

    /**
     * Appends a move. {@code firstHit} is when in its animation something can first hurt (0 for never),
     * so that the wait before it always covers the warning.
     */
    protected final Act add(String kind, int travel, float firstHit, float seconds) {
        int start = duration();
        int commit = start + travel;
        int wait = firstHit > 0 ? Math.max(6, stage.warn() + 2 - ticks(firstHit)) : 0;
        Act act = new Act(kind, start, commit, commit + wait, commit + wait + ticks(seconds));
        acts.add(act);
        return act;
    }

    protected final Act act(int t) {
        for (Act act : acts) {
            if (t < act.end) return act;
        }
        return acts.getLast();
    }

    @Override
    public final int duration() {
        return acts.isEmpty() ? 0 : acts.getLast().end;
    }

    /** Seconds into a move's animation, as the model counts them. */
    protected final float seconds(Act act, int t) {
        return (t - act.go) * speed / 20f;
    }

    /** True during the ticks of an animation from one moment to another. */
    protected final boolean during(Act act, int t, float from, float to) {
        int into = t - act.go;
        return into >= Math.round(from * 20 / speed) && into < Math.max(Math.round(from * 20 / speed) + 1,
                Math.round(to * 20 / speed));
    }

    /** True on the one tick an animation moment happens. */
    protected final boolean moment(Act act, int t, float at) {
        return t - act.go == Math.round(at * 20 / speed);
    }

    protected final void play(String name, int from) {
        animation = name;
        since = from;
    }

    protected final boolean playing(String name) {
        return animation.equals(name);
    }

    protected static float heading(Vector3f from, Vector3f to) {
        return (float) Math.atan2(to.x - from.x, to.z - from.z);
    }

    /** The point so far from another along a heading. */
    protected static Vector3f ahead(Vector3f from, float heading, float distance) {
        return new Vector3f(from.x + sin(heading) * distance, 0, from.z + cos(heading) * distance);
    }

    /** A spot given in blocks to the boss's own right and front when it faces {@code facing}. */
    protected static Vector3f local(Vector3f from, float facing, float right, float forward) {
        return new Vector3f(from.x + sin(facing) * forward - cos(facing) * right, 0,
                from.z + cos(facing) * forward + sin(facing) * right);
    }

    /** Turns toward a point, at most so many degrees. */
    protected final void face(Vector3f point, float degrees) {
        if (point.distanceSquared(pos.x, point.y, pos.z) < 0.04f) return;
        float most = (float) Math.toRadians(degrees);
        yaw = wrap(yaw + Math.max(-most, Math.min(most, wrap(heading(pos, point) - yaw))));
    }

    /** The turn from the old heading to the committed one, finished when the animation starts. */
    protected final void turn(Act act, int t) {
        float k = smooth((t + 1 - act.commit) / (float) Math.max(1, act.go - act.commit));
        yaw = wrap(act.from + wrap(act.yaw - act.from) * k);
    }

    @Override
    protected final void show(int t, Frame f) {
        Act act = act(t);
        if (!act.started) {
            act.started = true;
            act.origin.set(pos);
            leave(act);
        }
        if (!act.set && t >= act.commit) {
            act.set = true;
            act.from = yaw;
            act.yaw = yaw;
            commit(act);
            replan();
        }
        run(act, t, f);
        f.figure = new Frame.Figure(pos.x, height, pos.z, yaw, animation, since, speed, size);
    }

    /** Moves the boss, picks its animation and poses the blocks for one tick. */
    protected abstract void run(Act act, int t, Frame f);

    @Override
    protected final List<Hit> danger(int t) {
        Act act = act(t);
        List<Hit> hits = new ArrayList<>();
        zones(act, t, hits);
        return hits;
    }

    /** What hurts during tick {@code t} of a move; only what was committed to may appear. */
    protected abstract void zones(Act act, int t, List<Hit> hits);
}
