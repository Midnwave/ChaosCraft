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
    /** Which way they are looking, flat and of length one. */
    public final Vector3f facing = new Vector3f(0, 0, 1);
    /** Height of the feet above the floor under the player. */
    public float air;

    public Actor(UUID id) {
        this.id = id;
    }

    public float height() {
        return sneaking ? 1.5f : 1.8f;
    }

    /** Is this spot within an angle of where they are looking? */
    public boolean looksAt(float x, float z, double halfAngle) {
        float dx = x - pos.x;
        float dz = z - pos.z;
        float length = (float) Math.sqrt(dx * dx + dz * dz);
        return length < 1e-3f || (dx * facing.x + dz * facing.z) / length >= Math.cos(halfAngle);
    }

    public float distanceXZ(float x, float z) {
        float dx = pos.x - x;
        float dz = pos.z - z;
        return (float) Math.sqrt(dx * dx + dz * dz);
    }
}
