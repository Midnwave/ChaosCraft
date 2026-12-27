package com.blockforge.chaoscraft.api.rig;

import org.joml.Vector3f;

/**
 * A danger area that is not one of the structure's own blocks.
 * Heights of ground hits are measured from the floor under the player, so jumping
 * clears them on any terrain.
 */
public sealed interface Hit {

    /** An expanding circle edge. */
    record Ring(float x, float z, float radius, float width, float yMin, float yMax) implements Hit {}

    /** A filled circle. */
    record Circle(float x, float z, float radius, float yMin, float yMax) implements Hit {}

    /** A slice of a circle; angles in radians, 0 = +z, positive toward +x. */
    record Sector(float x, float z, float rMin, float rMax, float from, float to, float yMin, float yMax)
            implements Hit {}

    /** A thick line between two floor points: a wall, a beam, a row of spikes. Rounded at the ends. */
    record Lane(float x1, float z1, float x2, float z2, float width, float yMin, float yMax) implements Hit {}

    /** A rectangle turned about its middle (yaw as for a heading): a floor tile, a slab. */
    record Rect(float x, float z, float halfX, float halfZ, float yaw, float yMin, float yMax) implements Hit {}

    /** A circle where moving at all is what gets you: walking, sneaking along or being in the air. */
    record Motion(float x, float z, float radius) implements Hit {}

    /** A circle where standing still is what gets you: keep your feet going. */
    record Idle(float x, float z, float radius) implements Hit {}

    /** Inside the circle, looking toward the spot (atX, atZ) is what gets you. */
    record Stare(float atX, float atZ, float x, float z, float radius) implements Hit {}

    /** Inside the circle, not looking toward the spot (atX, atZ) is what gets you. */
    record Unseen(float atX, float atZ, float x, float z, float radius) implements Hit {}

    /** A lit spot seen from an eye: cover between the eye and the player blocks it. */
    record Gaze(Vector3f eye, float x, float z, float radius) implements Hit {}

    /** Everywhere outside a circle. */
    static Sector outside(float x, float z, float radius, float yMin, float yMax) {
        return new Sector(x, z, radius, 64, (float) -Math.PI, (float) Math.PI, yMin, yMax);
    }
}
