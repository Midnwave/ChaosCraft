package com.blockforge.chaoscraft.modes.bluemoon.attacks.scenery;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.List;
import java.util.Random;

import static com.blockforge.chaoscraft.modes.bluemoon.attacks.display.MoonKit.*;

/** The frozen night itself: the trees, weather and ground work these attacks share. */
final class Frostland {
    private Frostland() {}

    /** A ring of dead, snow-capped trees. */
    static Bone trees(Bone bone, Random random, float radius, int count) {
        for (int i = 0; i < count; i++) {
            float a = TAU * (i + 0.5f * random.nextFloat()) / count, r = radius + random.nextFloat() * 1.5f;
            float x = sin(a) * r, z = cos(a) * r, high = 3f + random.nextFloat() * 2.2f;
            bone.add(box("stripped_dark_oak_log", x, high / 2, z, 0.45f, high, 0.45f).rotY(a));
            bone.add(box("stripped_dark_oak_log", x + cos(a) * 0.5f, high * 0.72f, z - sin(a) * 0.5f, 1.1f, 0.2f, 0.2f)
                    .rotY(a).rotZ(0.5));
            bone.add(box("snow_block", x, high + 0.08f, z, 0.7f, 0.18f, 0.7f).rotY(a));
        }
        return bone;
    }

    /** Leaning shards of ice round the edge. */
    static Bone shards(Bone bone, Random random, float radius, int count) {
        for (int i = 0; i < count; i++) {
            float a = TAU * (i + 0.5f * random.nextFloat()) / count, r = radius + random.nextFloat();
            float high = 1.4f + random.nextFloat() * 2.4f;
            spike(bone, i % 2 == 0 ? "packed_ice" : "blue_ice", "light_blue_stained_glass",
                    sin(a) * r, 0, cos(a) * r, high, 0.5f + random.nextFloat() * 0.5f);
        }
        return bone;
    }

    /** Snow drifting through the air over the yard. */
    static void flurry(Frame f, Random random, float radius, int flakes) {
        for (int i = 0; i < flakes; i++) {
            float a = random.nextFloat() * TAU, r = (float) Math.sqrt(random.nextFloat()) * radius;
            f.particle("SNOWFLAKE", sin(a) * r, 0.5f + random.nextFloat() * 4.5f, cos(a) * r, 1, 0);
        }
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

    /** Where an actor stands in the list, so each gets a place of their own. */
    static int seat(List<Actor> actors, Actor me) {
        for (int i = 0; i < actors.size(); i++) {
            if (actors.get(i).id.equals(me.id)) return i;
        }
        return 0;
    }
}
