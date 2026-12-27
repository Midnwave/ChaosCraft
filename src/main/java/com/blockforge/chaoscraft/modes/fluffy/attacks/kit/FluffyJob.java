package com.blockforge.chaoscraft.modes.fluffy.attacks.kit;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.List;

/**
 * A job to get done while something tries to stop you. The subclass poses in {@link #pose}, writes what
 * gets in the way into {@link #dangers} and says where the job takes you in {@link #job}; the coach then
 * does the job without walking into the trouble.
 */
public abstract class FluffyJob extends TaskScript {
    protected final Dangers dangers = new Dangers();
    protected float size;
    private Rehearsal rehearsal;

    /** The next thing to do about the job. */
    protected abstract Coach job(int t, Actor me);

    /** Poses everything and writes down new dangers. Every tick. */
    protected abstract void pose(int t, Frame f);

    /** A time in ticks made shorter or longer by the speed setting. */
    protected final int beat(float ticks) {
        return Math.max(1, Math.round(ticks / stage.speed()));
    }

    /** Where the target is now, pulled inside the yard. */
    protected final float[] aim(Actor actor, float margin) {
        float x = actor.pos.x, z = actor.pos.z;
        float out = (float) Math.hypot(x, z);
        float most = yardRadius() - margin;
        if (out > most) {
            x *= most / out;
            z *= most / out;
        }
        return new float[]{x, z};
    }

    /** What gets in the way during a tick. */
    protected final List<Hit> hazards(int t) {
        if (succeeded() || t < stage.warn() || t >= deadline()) return List.of();
        return dangers.at(t);
    }

    @Override
    protected final void look(int t, Frame f) {
        pose(t, f);
        if (succeeded()) return;
        List<Hit> current = hazards(t);
        for (Hit hit : current) f.hit(hit);
        if (t % 4 == 0) {
            for (int ahead : new int[]{24, 12}) {
                for (Hit hit : hazards(t + ahead)) {
                    if (f.warnings.size() < 36 && !current.contains(hit)
                            && f.warnings.stream().noneMatch(w -> w.zone().equals(hit))) {
                        f.warn(hit, 0xFF4030);
                    }
                }
            }
        }
    }

    @Override
    public final Coach coach(int t, Actor me) {
        if (succeeded()) return Coach.NONE;
        Coach job = job(t, me);
        if (rehearsal == null) rehearsal = new Rehearsal(this::hazards);
        if (job.x() != null) return rehearsal.toward(t, me, fence(t), job);
        Coach way = rehearsal.coach(t, me, fence(t));
        if (way.x() == null && !way.jump() && !way.sneak()) return job;
        return new Coach(way.x(), way.z(), way.jump(), way.sneak(), true, way.tip(), job.look(), job.strike());
    }
}
