package com.blockforge.chaoscraft.modes.doom.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.List;

/** Building blocks shared by Doom's attacks. */
final class Kit {
    private Kit() {}

    static final float PI = (float) Math.PI;
    static final float TAU = (float) (Math.PI * 2);

    /** Follows the floor under the target, so an attack climbs with its players as the lava rises. */
    static final class Footing {
        private float y;

        float follow(Actor actor) {
            float want = actor.pos.y - actor.air;
            y += Math.max(-0.25f, Math.min(0.25f, want - y));
            return y;
        }
    }

    /** A block that is for looks only. */
    static Part block(String block, float x, float y, float z, float sizeX, float sizeY, float sizeZ) {
        return Part.box(block, x, y, z, sizeX, sizeY, sizeZ).ghost();
    }

    static Bone add(Bone bone, List<Part> parts) {
        for (Part part : parts) bone.add(part.ghost());
        return bone;
    }

    /** A ball of cubes centred at a height above the bone. */
    static Bone ball(Bone bone, String block, float radius, float y) {
        for (Part part : Shapes.orb(block, radius)) {
            part.center.set(0, y, 0);
            bone.add(part.ghost());
        }
        return bone;
    }

    static float angle(float dx, float dz) {
        return (float) Math.atan2(dx, dz);
    }

    static float sin(double a) {
        return (float) Math.sin(a);
    }

    static float cos(double a) {
        return (float) Math.cos(a);
    }

    /** A thick line leaving a point at a heading, between two distances along it. */
    static Hit.Lane lane(float x, float z, double heading, float from, float to, float width, float yMin, float yMax) {
        float s = sin(heading);
        float c = cos(heading);
        return new Hit.Lane(x + s * from, z + c * from, x + s * to, z + c * to, width, yMin, yMax);
    }

    /** Zone outlines again at the height players have climbed to, as the usual ones stay far below. */
    static void outline(Frame f, List<Hit> zones, int rgb, float ground) {
        int drawn = 0;
        for (Hit zone : zones) {
            for (float[] point : Outline.points(zone)) {
                if (drawn++ >= 160) return;
                f.dust(rgb, point[0], point[1] + ground, point[2], 1, 0, 1.1f);
            }
        }
    }

    /** A point inside a round yard, pulled in if it is outside. */
    static float[] within(float x, float z, float cx, float cz, float radius) {
        float dx = x - cx;
        float dz = z - cz;
        float d = (float) Math.sqrt(dx * dx + dz * dz);
        if (d <= radius || d < 1e-4f) return new float[]{x, z};
        return new float[]{cx + dx / d * radius, cz + dz / d * radius};
    }
}
