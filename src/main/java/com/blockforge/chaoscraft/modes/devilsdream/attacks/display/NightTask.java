package com.blockforge.chaoscraft.modes.devilsdream.attacks.display;

import com.blockforge.chaoscraft.api.rig.Actor;
import com.blockforge.chaoscraft.api.rig.Bone;
import com.blockforge.chaoscraft.api.rig.Coach;
import com.blockforge.chaoscraft.api.rig.Frame;
import com.blockforge.chaoscraft.api.rig.Hit;
import com.blockforge.chaoscraft.api.rig.TaskScript;

import java.util.List;

/** A job to get done while the dream does its best to stop you. */
public abstract class NightTask extends TaskScript {
    protected final Threats threats = new Threats();
    private final Steer steer = new Steer();

    /** How long before a booked zone hurts it is drawn on the floor. */
    protected int lead() {
        return 26;
    }

    protected int warningColour() {
        return 0xFF4030;
    }

    /** Poses everything. Every tick. */
    protected abstract void pose(int t, Frame f);

    /** Where to go and what to punch to get the job done, as if nothing were in the way. */
    protected abstract Coach job(int t, Actor me);

    @Override
    protected final void look(int t, Frame f) {
        pose(t, f);
        if (!succeeded() && t >= stage.warn() && t < deadline()) threats.play(t, f, lead(), warningColour());
    }

    /** Everything known to hurt on a tick, for the coach. */
    protected List<Hit> zones(int t) {
        return threats.at(t);
    }

    @Override
    public Coach coach(int t, Actor me) {
        if (succeeded() || t >= deadline()) return Coach.NONE;
        return steer.coach(t, me, job(t, me), this::zones, lead(), leash(t));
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

    /** Whether a zone booked now would land while the job is still on. */
    protected final boolean roomFor(int t) {
        return t >= stage.warn() - lead() && t + lead() + 8 < deadline();
    }
}
