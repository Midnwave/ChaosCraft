package com.blockforge.chaoscraft.modes.bluemoon.attacks.unique;

import com.blockforge.chaoscraft.api.rig.*;
import org.joml.Vector3f;

import java.util.List;
import java.util.Random;

import static com.blockforge.chaoscraft.modes.bluemoon.attacks.display.MoonKit.*;

/** What the attacks only the Blue Moon could have share. */
final class UniqueKit {
    private UniqueKit() {}

    static final String STATUS = "moonsickness";

    /** Whoever carries the most moonsickness, or the target when nobody carries more. */
    static Actor heaviest(Stage stage) {
        Actor best = stage.target;
        int most = stage.stacks(best);
        for (Actor actor : stage.actors) {
            int carried = stage.stacks(actor);
            if (carried > most) {
                most = carried;
                best = actor;
            }
        }
        return best;
    }

    /** The moon lets go of everyone here a little. */
    static void relieve(Stage stage) {
        for (Actor actor : stage.actors) stage.release(actor);
    }

    /** A great moon: a true sphere of tiles with dark seas pressed into it. */
    static Bone greatMoon(Bone bone, String body, String crater, float radius, int tiles) {
        ball(bone, body, radius, tiles, 0, 0, 0);
        float[][] spots = {{0.45f, 0.4f, -0.8f}, {-0.6f, 0.05f, -0.8f}, {0.05f, -0.55f, -0.83f},
                {0.85f, -0.2f, 0.5f}, {-0.4f, 0.7f, 0.6f}, {-0.7f, -0.5f, 0.5f}, {0.2f, 0.96f, -0.2f}};
        for (int i = 0; i < spots.length; i++) {
            Vector3f n = new Vector3f(spots[i][0], spots[i][1], spots[i][2]).normalize();
            float side = radius * (0.26f + 0.08f * (i % 3));
            Part part = box(crater, n.x * radius * 1.05f, n.y * radius * 1.05f, n.z * radius * 1.05f, side, side, 0.14f);
            part.rot.rotationTo(new Vector3f(0, 0, 1), n);
            bone.add(part);
        }
        return bone;
    }

    /**
     * A spot on the floor between two distances from the middle, at least {@code apart} from the point
     * given. Falls back to the far side of the middle.
     */
    static float[] spot(Random random, float min, float max, float fromX, float fromZ, float apart) {
        for (int i = 0; i < 60; i++) {
            float a = random.nextFloat() * TAU, r = min + random.nextFloat() * (max - min);
            float x = sin(a) * r, z = cos(a) * r;
            if (far(x, z, fromX, fromZ) >= apart) return new float[]{x, z};
        }
        float a = heading(-fromX, -fromZ);
        return new float[]{sin(a) * max, cos(a) * max};
    }

    /** Where someone is likely to be a few ticks from now, kept inside a round yard. */
    static float[] ahead(Actor actor, float ticks, float yard) {
        float x = actor.pos.x + actor.velocity.x * ticks, z = actor.pos.z + actor.velocity.z * ticks;
        float out = (float) Math.hypot(x, z);
        if (out > yard) {
            x *= yard / out;
            z *= yard / out;
        }
        return new float[]{x, z};
    }

    /** A place in the list of players, so each can be given one of their own. */
    static int seat(List<Actor> actors, Actor me) {
        for (int i = 0; i < actors.size(); i++) {
            if (actors.get(i).id.equals(me.id)) return i;
        }
        return 0;
    }

    /** Snow and silver motes drifting about a yard. */
    static void motes(Frame f, Random random, float radius, int count) {
        for (int i = 0; i < count; i++) {
            float a = random.nextFloat() * TAU, r = (float) Math.sqrt(random.nextFloat()) * radius;
            f.particle(i % 3 == 0 ? "END_ROD" : "SNOWFLAKE", sin(a) * r, 0.5f + random.nextFloat() * 5, cos(a) * r, 1, 0);
        }
    }

    /** A ring of standing moonstones round the edge of a yard. */
    static Bone henge(Bone bone, float radius, int count) {
        for (int i = 0; i < count; i++) {
            float a = TAU * (i + 0.5f) / count, x = sin(a) * radius, z = cos(a) * radius;
            float high = 2.2f + (i * 7 % 5) * 0.35f;
            bone.add(box("calcite", x, high / 2, z, 0.8f, high, 0.55f).rotY(a));
            bone.add(box(i % 2 == 0 ? "sea_lantern" : "pearlescent_froglight", x, high + 0.14f, z, 0.45f, 0.28f, 0.35f)
                    .rotY(a));
        }
        return bone;
    }
}
