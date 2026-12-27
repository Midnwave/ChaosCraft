package com.blockforge.chaoscraft.modes.doom.attacks.unique;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.UUID;

import static com.blockforge.chaoscraft.modes.doom.attacks.display.DoomParts.*;

/** What Doom's own attacks do with scorch brands, and a few things they share. */
final class Brands {
    static final int HOT = 0xFF5522;
    static final int COOL = 0x55CCFF;

    private Brands() {}

    /** Whoever carries the most brands; the one it is aimed at when nobody carries more. */
    static Actor hottest(Stage stage) {
        Actor best = stage.target;
        int most = stage.stacks(best);
        for (Actor actor : stage.actors) {
            int count = stage.stacks(actor);
            if (count > most && actor.distanceXZ(0, 0) < 24) {
                most = count;
                best = actor;
            }
        }
        return best;
    }

    /** Brands an attack hands out on purpose: never more than two, so it cannot set anyone off from nothing. */
    static final class Debt {
        private int given;

        void brand(Frame f, Actor who) {
            if (given >= 2) return;
            given++;
            f.affect("scorch", 1, who.pos.x, who.pos.z, 0.4f);
            f.sound("item.firecharge.use", who.pos.x, who.air + 1, who.pos.z, 2f, 0.7f);
            f.particle("FLAME", who.pos.x, who.air + 1, who.pos.z, 20, 0.4f);
        }
    }

    /** Burns exactly this player this tick. */
    static void burn(Frame f, Actor who) {
        f.hit(new Hit.Circle(who.pos.x, who.pos.z, 0.05f, -1, 4));
    }

    /** The sight and sound of something being quenched. */
    static void hiss(Frame f, float x, float y, float z) {
        f.sound("block.fire.extinguish", x, y, z, 2.5f, 1.1f);
        f.particle("CLOUD", x, y, z, 24, 0.6f);
        f.particle("SNOWFLAKE", x, y + 0.5f, z, 14, 0.6f);
    }

    /** A ring of sparks over a player's head. */
    static void mark(Frame f, int rgb, Actor who) {
        halo(f, rgb, who.pos.x, who.pos.z, 0.6f, who.air + 2.3f, 8);
    }

    /** Standing on a spot of the floor. */
    static boolean on(Actor actor, float x, float z, float radius) {
        return actor.distanceXZ(x, z) <= radius && actor.air < 1.3f;
    }

    static Actor find(Stage stage, UUID id) {
        if (id == null) return null;
        for (Actor actor : stage.actors) if (actor.id.equals(id)) return actor;
        return null;
    }

    /** A spot some way off from another, on the side you are already on, kept inside the yard. */
    static float[] away(Actor me, float x, float z, float distance, float yard) {
        float dx = me.pos.x - x, dz = me.pos.z - z;
        float length = (float) Math.hypot(dx, dz);
        if (length < 0.3f) {
            // Dead on it: make for the middle
            dx = -x;
            dz = -z;
            length = (float) Math.hypot(dx, dz);
            if (length < 0.3f) {
                dx = 1;
                dz = 0;
                length = 1;
            }
        }
        float ax = x + dx / length * distance, az = z + dz / length * distance;
        if (Math.hypot(ax, az) > yard) {
            // The wall is that way, so go round toward the middle instead
            float in = (float) Math.hypot(x, z);
            ax = in < 0.3f ? distance : x - x / in * distance;
            az = in < 0.3f ? 0 : z - z / in * distance;
        }
        return new float[]{ax, az};
    }

    static float limit(float v, float low, float high) {
        return Math.max(low, Math.min(high, v));
    }
}
