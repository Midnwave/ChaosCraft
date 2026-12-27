package com.blockforge.chaoscraft.modes.doom.attacks.display;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.List;

/**
 * A job to get done while things try to stop you. The attack names its hazards and where the job
 * wants a player; warnings, the way round the hazards and the climb with the lava are handled here.
 */
public abstract class DoomJob extends TaskScript {
    private final DoomParts.Footing footing = new DoomParts.Footing();
    protected float ground;

    /** Poses everything as if the floor were at height 0. */
    protected abstract void draw(int t, Frame f);

    /** Where to go and what to hit to get the job done, hazards aside. */
    protected abstract Coach job(int t, Actor me);

    /** What hurts on tick t while the job is on; only from things already decided. */
    protected List<Hit> hazard(int t) {
        return List.of();
    }

    protected int colour() {
        return 0xFF5522;
    }

    protected final int ticks(float base) {
        return Math.max(1, Math.round(base / stage.speed()));
    }

    private List<Hit> live(int t) {
        return t < stage.warn() || t >= deadline() ? List.of() : hazard(t);
    }

    @Override
    protected final void look(int t, Frame f) {
        ground = footing.follow(stage.target);
        draw(t, f);
        if (!succeeded()) {
            List<Hit> now = live(t);
            now.forEach(f::hit);
            if (t % 4 == 0) {
                for (int ahead : new int[]{28, 14}) {
                    for (Hit hit : live(t + ahead)) {
                        if (!now.contains(hit) && f.warnings.stream().noneMatch(w -> w.zone().equals(hit))) {
                            f.warn(hit, colour());
                        }
                    }
                }
            }
        }
        if (Math.abs(ground) > 0.7f && t % 4 == 0) {
            DoomParts.outline(f, f.warnings.stream().map(Frame.Warning::zone).toList(), colour());
            if (!succeeded() && t >= stage.warn() && t < deadline()) {
                float radius = lerp(yardRadius(), 1.5f, urgency());
                DoomParts.halo(f, 0xFF5533, 0, 0, radius, 0.15f, Math.min(48, Math.max(12, Math.round(radius * 4))));
            }
        }
        DoomParts.lift(f, bones(), ground);
    }

    @Override
    public Coach coach(int t, Actor me) {
        if (succeeded()) return Coach.NONE;
        Coach job = t < 2 ? Coach.NONE : job(t, me);
        return DoomParts.weave(t, me, job, this::live, fence(t));
    }

    @Override
    protected void blast(Frame f) {
        int from = f.cues.size();
        super.blast(f);
        DoomParts.liftCues(f, from, ground);
    }
}
