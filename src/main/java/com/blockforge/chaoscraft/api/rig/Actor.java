package com.blockforge.chaoscraft.api.rig;

import org.joml.Vector3f;

import java.util.UUID;

/** A player as an attack sees them, in the attack's own coordinates. */
public final class Actor {
    public static final float RADIUS = 0.3f;

    public final UUID id;
    /** Feet position. */
    public final Vector3f pos = new Vector3f();
    public final Vector3f velocity = new Vector3f();
    public boolean sneaking;
    /** Height of the feet above the floor under the player. */
    public float air;

    public Actor(UUID id) {
        this.id = id;
    }

    public float height() {
        return sneaking ? 1.5f : 1.8f;
    }

    public float distanceXZ(float x, float z) {
        float dx = pos.x - x;
        float dz = pos.z - z;
        return (float) Math.sqrt(dx * dx + dz * dz);
    }
}
