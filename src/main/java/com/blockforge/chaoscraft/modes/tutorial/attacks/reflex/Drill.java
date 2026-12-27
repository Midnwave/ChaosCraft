package com.blockforge.chaoscraft.modes.tutorial.attacks.reflex;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.tutorial.attacks.display.ToyZone;
import org.joml.Vector3f;

/** A training-ground drill: zones with friendly warnings, a yard to stay in and a count-in. */
abstract class Drill extends ToyZone {
    private Fence yard;

    /** Holds the players to a patch of floor and draws its rail. Call from build(). */
    protected final void yard(Fence shape) {
        yard = shape;
        rail(shape);
    }

    @Override
    public Fence fence(int t) {
        return yard;
    }

    @Override
    protected int warningColour() {
        return MARK;
    }

    /** Where the target will be in so many ticks if they carry on, kept inside the yard. */
    protected final Vector3f heading(int ticks) {
        return ahead(stage.target, ticks, yard);
    }

    /** A bone that was hidden earlier in the tick, brought back. */
    protected static Frame.State reveal(Frame f, Bone bone) {
        Frame.State state = f.bone(bone);
        state.visible = true;
        return state;
    }

    /** Three notes as the warning runs out, so the start is never a surprise. */
    protected final void countIn(int t, Frame f) {
        Kit.countIn(stage, t, f);
    }
}
