package com.blockforge.chaoscraft.modes.devilsdream.attacks.unique;

import com.blockforge.chaoscraft.api.rig.Frame;
import com.blockforge.chaoscraft.api.rig.Hit;
import com.blockforge.chaoscraft.modes.devilsdream.attacks.display.NightHunt;
import com.blockforge.chaoscraft.modes.devilsdream.attacks.display.Toys;

import java.util.List;

/** What the dream's own dodges share: dread and zones that move by themselves. */
abstract class Omen extends NightHunt {
    protected static final float PI = Toys.PI;
    protected static final float TAU = Toys.TAU;
    protected static final float ANKLE = 0.6f;
    protected static final float NECK = 1.55f;

    private Fear fear;

    protected final Fear fear() {
        if (fear == null) fear = new Fear(stage);
        return fear;
    }

    /** Poses, decides and books zones for one tick. */
    protected abstract void step(int t, Frame f);

    /** Zones that move by themselves. Must be worked out from the tick alone, so the future can be asked. */
    protected List<Hit> live(int t) {
        return List.of();
    }

    /** Whether moving zones are outlined on the floor before they get there. */
    protected boolean foretell() {
        return true;
    }

    @Override
    protected final void run(int t, Frame f) {
        step(t, f);
        List<Hit> now = live(t);
        for (Hit hit : now) f.hit(hit);
        if (t % 4 != 0 || !foretell()) return;
        for (int ahead : new int[]{lead(), lead() / 2}) {
            for (Hit hit : live(t + ahead)) {
                boolean marks = !(hit instanceof Hit.Motion || hit instanceof Hit.Idle || hit instanceof Hit.Stare
                        || hit instanceof Hit.Unseen || hit instanceof Hit.Gaze);
                if (marks && !now.contains(hit) && f.warnings.size() < 30) f.warn(hit, warningColour());
            }
        }
    }

    @Override
    protected final List<Hit> zones(int t) {
        List<Hit> all = threats.at(t);
        all.addAll(live(t));
        return all;
    }

    protected final float pace() {
        return Math.max(0.8f, Math.min(1.35f, stage.speed()));
    }

    protected final float big() {
        return Math.max(0.85f, Math.min(1.2f, stage.size()));
    }

    protected final int timed(float atNormalSpeed, int least) {
        return Math.max(least, ticks(atNormalSpeed));
    }

    protected final int count(String option) {
        return Math.round(stage.option(option));
    }
}
