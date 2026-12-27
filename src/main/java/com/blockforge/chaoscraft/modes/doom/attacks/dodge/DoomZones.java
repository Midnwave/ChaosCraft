package com.blockforge.chaoscraft.modes.doom.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;

/** Base for Doom's zone attacks: the structure rides up with the player as the lava rises. */
abstract class DoomZones extends ZoneScript {
    private final Kit.Footing footing = new Kit.Footing();
    /** Height of the floor under the target, compared with where the attack began. */
    protected float ground;

    @Override
    protected final void show(int t, Frame f) {
        ground = footing.follow(stage.target);
        draw(t, f);
        if (Math.abs(ground) > 0.7f && t % 4 == 0) Kit.outline(f, at(t + lead() / 2), warningColour(), ground);
    }

    /** Poses every bone, plays sounds and particles. */
    protected abstract void draw(int t, Frame f);

    protected final Frame.State put(Frame f, Bone bone, float x, float y, float z) {
        return f.bone(bone).at(x, y + ground, z);
    }

    protected final void sound(Frame f, String key, float x, float z, float volume, float pitch) {
        f.sound(key, x, 1 + ground, z, volume, pitch);
    }

    protected final void burst(Frame f, String particle, float x, float y, float z, int count, float spread) {
        f.particle(particle, x, y + ground, z, count, spread);
    }

    protected final void dust(Frame f, int rgb, float x, float y, float z, int count, float spread, float size) {
        f.dust(rgb, x, y + ground, z, count, spread, size);
    }

    /** Ticks something takes at the tuned speed. */
    protected final int ticks(float base) {
        return Math.max(1, Math.round(base / stage.speed()));
    }
}
