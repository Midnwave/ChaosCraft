package com.blockforge.chaoscraft.modes.devilsdream.attacks.display;

import com.blockforge.chaoscraft.api.rig.Actor;
import com.blockforge.chaoscraft.api.rig.Bone;
import com.blockforge.chaoscraft.api.rig.Coach;
import com.blockforge.chaoscraft.api.rig.Fence;
import com.blockforge.chaoscraft.api.rig.ZoneScript;

/** A dream set piece whose danger is fixed when it starts: a held yard and a sharper coach. */
public abstract class NightScript extends ZoneScript {
    private final Steer steer = new Steer();
    private Fence yard;

    /** Chains players to a patch of floor and draws the rail. Call from build(). */
    protected final void hold(Fence fence) {
        yard = fence;
        rail(fence);
    }

    @Override
    public Fence fence(int t) {
        return yard;
    }

    /** Where the coach would like to be if nothing threatened. */
    protected Coach wish(int t, Actor me) {
        return Coach.NONE;
    }

    @Override
    public Coach coach(int t, Actor me) {
        return steer.coach(t, me, wish(t, me), this::at, lead(), fence(t));
    }

    /** A length of time that gets shorter the faster the attack runs. */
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
}
