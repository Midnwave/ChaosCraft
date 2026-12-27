package com.blockforge.chaoscraft.modes.devilsdream.attacks.unique;

import com.blockforge.chaoscraft.api.rig.Actor;
import com.blockforge.chaoscraft.api.rig.Coach;
import com.blockforge.chaoscraft.api.rig.Frame;
import com.blockforge.chaoscraft.api.rig.Hit;
import com.blockforge.chaoscraft.modes.devilsdream.attacks.display.NightTask;
import com.blockforge.chaoscraft.modes.devilsdream.attacks.display.Toys;

import java.util.ArrayList;
import java.util.List;

/** What the dream's own jobs share: dread, moving zones and a few ways of coaching. */
abstract class Vigil extends NightTask {
    protected static final float PI = Toys.PI;
    protected static final float TAU = Toys.TAU;
    /** A zone that ends here can be jumped. */
    protected static final float ANKLE = 0.6f;
    /** A zone that starts here can be ducked. */
    protected static final float NECK = 1.55f;

    private Fear fear;

    protected final Fear fear() {
        if (fear == null) fear = new Fear(stage);
        return fear;
    }

    /** Poses everything. Every tick. */
    protected abstract void scene(int t, Frame f);

    /** Zones worked out from how things stand or move, on top of the booked ones. */
    protected List<Hit> live(int t) {
        return List.of();
    }

    protected final boolean playing(int t) {
        return !succeeded() && t >= stage.warn() && t < deadline();
    }

    @Override
    protected final void pose(int t, Frame f) {
        scene(t, f);
        if (succeeded() || t >= deadline()) return;
        List<Hit> now = t >= stage.warn() ? live(t) : List.of();
        for (Hit hit : now) f.hit(hit);
        if (t % 4 != 0) return;
        for (int ahead : new int[]{lead(), lead() / 2}) {
            if (t + ahead < stage.warn() || t + ahead >= deadline()) continue;
            for (Hit hit : live(t + ahead)) {
                if (marks(hit) && !now.contains(hit) && f.warnings.size() < 30) f.warn(hit, warningColour());
            }
        }
    }

    private static boolean marks(Hit hit) {
        return !(hit instanceof Hit.Motion || hit instanceof Hit.Idle || hit instanceof Hit.Stare
                || hit instanceof Hit.Unseen || hit instanceof Hit.Gaze);
    }

    @Override
    protected final List<Hit> zones(int t) {
        List<Hit> all = threats.at(t);
        if (t >= stage.warn() && t < deadline()) all.addAll(live(t));
        return all;
    }

    protected final float pace() {
        return Math.max(0.8f, Math.min(1.35f, stage.speed()));
    }

    protected final float big() {
        return Math.max(0.85f, Math.min(1.2f, stage.size()));
    }

    /** A length of time that shortens as the attack speeds up, but never below what a person needs. */
    protected final int timed(float atNormalSpeed, int least) {
        return Math.max(least, ticks(atNormalSpeed));
    }

    protected final int count(String option) {
        return Math.round(stage.option(option));
    }

    /** Come up to a target from your own side of it and punch it. */
    protected static Coach punch(Actor me, float x, float z, String id, String tip) {
        float dx = me.pos.x - x;
        float dz = me.pos.z - z;
        float far = (float) Math.hypot(dx, dz);
        float back = far < 0.01f ? 0 : Math.min(2f, far) / far;
        Coach go = Coach.run(x + dx * back, z + dz * back, tip).lookingAt(x, z);
        return far <= 3.3f ? go.striking(id) : go;
    }
}
