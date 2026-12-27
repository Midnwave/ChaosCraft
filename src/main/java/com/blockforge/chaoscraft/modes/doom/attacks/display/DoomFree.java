package com.blockforge.chaoscraft.modes.doom.attacks.display;

import com.blockforge.chaoscraft.api.rig.*;

/** An attack that adds its own hits and coach, drawn at floor height and then raised. */
public abstract class DoomFree extends DodgeScript {
    private final DoomParts.Footing footing = new DoomParts.Footing();
    protected float ground;

    @Override
    protected final void frame(int t, Frame f) {
        ground = footing.follow(stage.target);
        draw(t, f);
        if (Math.abs(ground) > 0.7f && t % 4 == 0) {
            DoomParts.outline(f, f.warnings.stream().map(Frame.Warning::zone).toList(), 0xFF5522);
        }
        DoomParts.lift(f, bones(), ground);
    }

    protected abstract void draw(int t, Frame f);

    protected final int ticks(float base) {
        return Math.max(1, Math.round(base / stage.speed()));
    }
}
