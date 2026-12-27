package com.blockforge.chaoscraft.modes.devilsdream.attacks.display;

import com.blockforge.chaoscraft.api.rig.Actor;
import com.blockforge.chaoscraft.api.rig.Bone;
import com.blockforge.chaoscraft.api.rig.Coach;
import com.blockforge.chaoscraft.api.rig.DodgeScript;
import com.blockforge.chaoscraft.api.rig.Fence;
import com.blockforge.chaoscraft.api.rig.Frame;
import com.blockforge.chaoscraft.api.rig.Hit;

import java.util.List;

/** A dream that watches: what it does is decided as it goes, from where you are and what you do. */
public abstract class NightHunt extends DodgeScript {
    protected final Threats threats = new Threats();
    private final Steer steer = new Steer();
    private Fence yard;

    protected final void hold(Fence fence) {
        yard = fence;
        rail(fence);
    }

    @Override
    public Fence fence(int t) {
        return yard;
    }

    /** How long before a booked zone hurts it is drawn on the floor. */
    protected int lead() {
        return Math.max(20, Math.min(36, stage.warn()));
    }

    protected int warningColour() {
        return 0xFF4030;
    }

    /** Poses, decides and books zones for one tick. */
    protected abstract void run(int t, Frame f);

    @Override
    protected final void frame(int t, Frame f) {
        run(t, f);
        threats.play(t, f, lead(), warningColour());
    }

    /** Everything known to hurt on a tick, for the coach. */
    protected List<Hit> zones(int t) {
        return threats.at(t);
    }

    /** Where the coach would like to be if nothing threatened. */
    protected Coach wish(int t, Actor me) {
        return Coach.NONE;
    }

    @Override
    public Coach coach(int t, Actor me) {
        return steer.coach(t, me, wish(t, me), this::zones, lead(), fence(t));
    }

    protected final int ticks(float atNormalSpeed) {
        return Math.max(1, Math.round(atNormalSpeed / stage.speed()));
    }

    protected final float roll(float low, float high) {
        return low + stage.random.nextFloat() * (high - low);
    }

    protected final Bone[] bones(int count) {
        Bone[] made = new Bone[count];
        for (int i = 0; i < count; i++) made[i] = bone();
        return made;
    }

    /** Each player in turn, so a crowd is shared out. */
    protected final Actor victim(int n) {
        return stage.actors.get(Math.floorMod(n, stage.actors.size()));
    }
}
