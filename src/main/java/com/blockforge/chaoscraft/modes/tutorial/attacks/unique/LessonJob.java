package com.blockforge.chaoscraft.modes.tutorial.attacks.unique;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.tutorial.attacks.display.ToyJob;

/** A lesson with a job to do: gold stars for doing it well, and the small sums the coach shares. */
abstract class LessonJob extends ToyJob {
    static final int GOOD = 0x80FF80;
    static final int BAD = 0xFF9060;

    /** One gold star for one player. */
    static void star(Frame f, Actor actor) {
        f.affect("stars", 1, actor.pos.x, actor.pos.z, 0.05f);
        f.sound("entity.experience_orb.pickup", actor.pos.x, 1, actor.pos.z, 1.5f, 1.3f);
        f.particle("WAX_ON", actor.pos.x, 2.2f, actor.pos.z, 12, 0.4f);
    }

    final void starAll(Frame f) {
        for (Actor actor : stage.actors) star(f, actor);
    }

    /** A width or radius at the current size, kept within what a lesson can take. */
    final float fit(float base) {
        return base * Math.max(0.8f, Math.min(1.3f, stage.size()));
    }

    /** True on the one tick the lesson has just been passed. */
    final boolean passed(int t) {
        return succeeded() && t == succeededAt() + 1;
    }

    /** True while the job is still on. */
    final boolean running(int t) {
        return !succeeded() && t < deadline();
    }

    static Coach rest(String tip) {
        return new Coach(null, null, false, false, false, tip);
    }

    /** A spot a few blocks short of something, on the side toward the middle. */
    static float[] shortOf(float x, float z, float gap) {
        float length = (float) Math.hypot(x, z);
        float k = length < 0.5f ? 0 : Math.max(0, length - gap) / length;
        return new float[]{x * k, z * k};
    }

    static float[] polar(double angle, float radius) {
        return new float[]{sin(angle) * radius, cos(angle) * radius};
    }
}
