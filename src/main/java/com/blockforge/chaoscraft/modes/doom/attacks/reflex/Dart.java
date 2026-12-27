package com.blockforge.chaoscraft.modes.doom.attacks.reflex;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.doom.attacks.display.DoomShow;

import static com.blockforge.chaoscraft.modes.doom.attacks.display.DoomParts.*;

/** Base for Doom's dodge set: quick strikes aimed at the player, inside a chained yard. */
abstract class Dart extends DoomShow {
    /** Ticks a single strike stays dangerous. */
    static final int BITE = 4;

    /** Where the target stands now, pulled inside a circle round the start. */
    final float[] spot(float reach) {
        return within(stage.target.pos.x, stage.target.pos.z, 0, 0, reach);
    }

    /** Where the target will be after some ticks if they carry on as they are. */
    final float[] headed(float reach, float after) {
        Actor a = stage.target;
        return within(a.pos.x + a.velocity.x * after, a.pos.z + a.velocity.z * after, 0, 0, reach);
    }

    float yard() {
        return 9;
    }

    @Override
    public Fence fence(int t) {
        return Fence.circle(0, 0, yard());
    }

    final int count(String option) {
        return Math.round(stage.option(option));
    }

    /** Ticks at the tuned speed, never fewer than a player needs. */
    final int ticks(float base, int least) {
        return Math.max(least, ticks(base));
    }

    /** A thick line from a point along an angle. */
    static Hit.Lane along(float x, float z, double angle, float from, float to, float width, float yMin, float yMax) {
        float s = sin(angle), c = cos(angle);
        return new Hit.Lane(x + s * from, z + c * from, x + s * to, z + c * to, width, yMin, yMax);
    }

    /** At shin height, to be jumped. */
    static final float LOW = 0.6f;
    /** From here up, to be sneaked under. */
    static final float HIGH = 1.55f;

    static void boom(Frame f, String sound, float x, float z, float spread) {
        f.sound(sound, x, 1, z, 2.5f, 0.7f);
        f.particle("EXPLOSION", x, 0.5f, z, 3, spread);
        f.particle("LARGE_SMOKE", x, 0.5f, z, 12, spread);
    }

    /** A demon on two legs, about {@code tall} blocks high, its face toward -z. */
    static Bone demon(Bone bone, String skin, String trim, float tall) {
        float u = tall / 4f;
        for (float side : new float[]{-1, 1}) {
            bone.add(block(skin, side * 0.38f * u, 0.7f * u, 0, 0.45f * u, 1.4f * u, 0.5f * u));
            bone.add(block(trim, side * 0.38f * u, 0.1f * u, -0.1f * u, 0.55f * u, 0.2f * u, 0.7f * u));
            bone.add(block(skin, side * 0.82f * u, 2.0f * u, 0, 0.35f * u, 1.3f * u, 0.4f * u).rotZ(side * 0.25));
            bone.add(block("bone_block", side * 0.42f * u, 3.85f * u, 0, 0.16f * u, 0.55f * u, 0.16f * u)
                    .rotZ(-side * 0.45));
            bone.add(block("shroomlight", side * 0.18f * u, 3.35f * u, -0.42f * u, 0.16f * u, 0.12f * u, 0.06f * u));
        }
        bone.add(block(skin, 0, 2.15f * u, 0, 1.2f * u, 1.5f * u, 0.7f * u));
        bone.add(block(trim, 0, 1.5f * u, 0, 1.3f * u, 0.3f * u, 0.8f * u));
        bone.add(block(skin, 0, 3.3f * u, 0, 0.8f * u, 0.8f * u, 0.8f * u));
        bone.add(block("black_concrete", 0, 3.08f * u, -0.41f * u, 0.45f * u, 0.14f * u, 0.04f * u));
        return bone;
    }
}
