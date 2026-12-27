package com.blockforge.chaoscraft.modes.doom.attacks.display;

import com.blockforge.chaoscraft.api.rig.*;

/** A zone attack drawn at floor height, then raised to wherever the lava has pushed players. */
public abstract class DoomShow extends ZoneScript {
    private final DoomParts.Footing footing = new DoomParts.Footing();
    protected float ground;

    @Override
    protected final void show(int t, Frame f) {
        ground = footing.follow(stage.target);
        draw(t, f);
        if (Math.abs(ground) > 0.7f && t % 4 == 0) DoomParts.outline(f, at(t + lead() / 2), warningColour());
        DoomParts.lift(f, bones(), ground);
    }

    /** Poses every bone, plays sounds and particles, all as if the floor were at height 0. */
    protected abstract void draw(int t, Frame f);

    /** Ticks something takes at the tuned speed. */
    protected final int ticks(float base) {
        return Math.max(1, Math.round(base / stage.speed()));
    }
}
