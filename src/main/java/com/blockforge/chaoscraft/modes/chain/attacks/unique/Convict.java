package com.blockforge.chaoscraft.modes.chain.attacks.unique;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.function.Supplier;

/** A prisoner in stripes with legs that march, built of blocks. */
final class Convict {
    private static final float HIP = 0.82f;

    final Bone body, left, right;

    Convict(Supplier<Bone> bones, String stripe) {
        body = bones.get();
        Irons.box(body, "white_concrete", 0, 1.22f, 0, 0.62f, 0.78f, 0.38f);
        Irons.box(body, stripe, 0, 1.06f, 0, 0.64f, 0.16f, 0.4f);
        Irons.box(body, stripe, 0, 1.4f, 0, 0.64f, 0.16f, 0.4f);
        Irons.box(body, "terracotta", 0, 1.83f, 0, 0.44f, 0.44f, 0.44f);
        Irons.box(body, stripe, 0, 2.1f, 0, 0.48f, 0.12f, 0.48f);
        for (int side = -1; side <= 1; side += 2) {
            Irons.box(body, "white_concrete", side * 0.42f, 1.2f, 0, 0.18f, 0.72f, 0.22f);
        }
        left = leg(bones, stripe);
        right = leg(bones, stripe);
    }

    private static Bone leg(Supplier<Bone> bones, String stripe) {
        Bone leg = bones.get();
        Irons.box(leg, "white_concrete", 0, -0.35f, 0, 0.24f, 0.7f, 0.26f);
        Irons.box(leg, stripe, 0, -0.35f, 0, 0.26f, 0.16f, 0.28f);
        Irons.box(leg, "netherite_block", 0, -0.74f, 0.05f, 0.28f, 0.16f, 0.38f);
        return leg;
    }

    /** @param stride positive lifts the left knee high, negative the right */
    void pose(Frame f, float x, float y, float z, float yaw, float stride) {
        f.bone(body).at(x, y, z).rotY(yaw);
        float c = (float) Math.cos(yaw), s = (float) Math.sin(yaw);
        leg(f, left, x - c * 0.17f, y, z + s * 0.17f, yaw, Math.max(0, stride));
        leg(f, right, x + c * 0.17f, y, z - s * 0.17f, yaw, Math.max(0, -stride));
    }

    private static void leg(Frame f, Bone leg, float x, float y, float z, float yaw, float lift) {
        f.bone(leg).at(x, y + HIP + lift * 0.3f, z).rotY(yaw).rotX(-lift * 0.9f);
    }
}
