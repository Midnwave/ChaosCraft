package com.blockforge.chaoscraft.api.rig;

import org.joml.Vector3f;

/**
 * The patch of floor an attack holds its players to, in the attack's own coordinates, so it cannot be
 * beaten by simply leaving. In the game a chain hauls a player back; in tests the stand-in is held.
 */
public sealed interface Fence {

    float x();

    float z();

    /** Is this spot inside, give or take a little? */
    boolean contains(float px, float pz, float slack);

    /** Moves a point to the nearest spot inside. True when it had to move. */
    boolean hold(Vector3f feet);

    /** A round yard; with an inner radius it is a ring, and the middle is off limits. */
    record Circle(float x, float z, float radius, float inner) implements Fence {
        @Override
        public boolean contains(float px, float pz, float slack) {
            double distance = Math.hypot(px - x, pz - z);
            return distance <= radius + slack && distance >= inner - slack;
        }

        @Override
        public boolean hold(Vector3f feet) {
            float dx = feet.x - x;
            float dz = feet.z - z;
            float distance = (float) Math.sqrt(dx * dx + dz * dz);
            float wanted = Math.max(inner, Math.min(radius, distance));
            if (wanted == distance) return false;
            if (distance < 1e-4f) {
                feet.x = x + wanted;
            } else {
                feet.x = x + dx / distance * wanted;
                feet.z = z + dz / distance * wanted;
            }
            return true;
        }
    }

    /** A rectangular yard or lane. */
    record Box(float x, float z, float halfX, float halfZ) implements Fence {
        @Override
        public boolean contains(float px, float pz, float slack) {
            return Math.abs(px - x) <= halfX + slack && Math.abs(pz - z) <= halfZ + slack;
        }

        @Override
        public boolean hold(Vector3f feet) {
            float px = Math.max(x - halfX, Math.min(x + halfX, feet.x));
            float pz = Math.max(z - halfZ, Math.min(z + halfZ, feet.z));
            boolean moved = px != feet.x || pz != feet.z;
            feet.x = px;
            feet.z = pz;
            return moved;
        }
    }

    static Fence circle(float x, float z, float radius) {
        return new Circle(x, z, radius, 0);
    }

    static Fence ring(float x, float z, float inner, float radius) {
        return new Circle(x, z, radius, inner);
    }

    static Fence box(float x, float z, float halfX, float halfZ) {
        return new Box(x, z, halfX, halfZ);
    }
}
