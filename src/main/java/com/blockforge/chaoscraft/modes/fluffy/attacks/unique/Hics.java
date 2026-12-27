package com.blockforge.chaoscraft.modes.fluffy.attacks.unique;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.fluffy.attacks.dodge.FluffyShapes;

/** Hiccups, and the plush the attacks only this mode has are built from. */
final class Hics {
    private Hics() {}

    /** One more hiccup for one player. */
    static void give(Frame f, Actor who) {
        f.affect("hiccups", 1, who.pos.x, who.pos.z, 0.5f);
    }

    /** One hiccup off everybody taking part. */
    static void cure(Stage stage) {
        for (Actor actor : stage.actors) stage.release(actor);
    }

    /** Whoever carries the most; the one it was aimed at when nobody carries any. */
    static Actor fullest(Stage stage) {
        Actor best = stage.target;
        for (Actor actor : stage.actors) {
            if (stage.stacks(actor) > stage.stacks(best)) best = actor;
        }
        return best;
    }

    /** The "hic": the same sniff the status plays, with a few notes. */
    static void hic(Frame f, float x, float y, float z) {
        f.sound("entity.fox.sniff", x, y, z, 3f, 2f);
        f.particle("NOTE", x, y + 0.6f, z, 5, 0.6f);
    }

    /** How fast a ripple on the floor spreads: never so slowly that one jump cannot clear it. */
    static float ripple(float base, float speed) {
        return Math.max(0.2f, base * speed);
    }

    /** 0 to 1 to 0 over a little hop that started {@code since} ticks ago. */
    static float hop(int since, int length) {
        return since < 0 || since >= length ? 0 : (float) Math.sin(Math.PI * since / length);
    }

    /** A sitting plush facing +z: belly, feet, arms, and a round head with button eyes. */
    static void plush(Bone b, float s, String fur, String belly) {
        FluffyShapes.ball(b, fur, 0, 1.0f * s, 0, 1.0f * s);
        FluffyShapes.ball(b, belly, 0, 0.95f * s, 0.55f * s, 0.62f * s);
        FluffyShapes.ball(b, fur, 0, 2.35f * s, 0.15f * s, 0.75f * s);
        for (int side = -1; side <= 1; side += 2) {
            FluffyShapes.ball(b, fur, side * 0.62f * s, 0.35f * s, 0.75f * s, 0.36f * s);
            FluffyShapes.ball(b, fur, side * 1.05f * s, 1.25f * s, 0.3f * s, 0.3f * s);
            FluffyShapes.add(b, "black_concrete", side * 0.28f * s, 2.5f * s, 0.86f * s, 0.16f * s, 0.2f * s, 0.1f * s);
        }
        FluffyShapes.add(b, "pink_concrete", 0, 2.2f * s, 0.9f * s, 0.24f * s, 0.16f * s, 0.12f * s);
    }

    /** A pair of ears for a plush of the same size: round, long or tufted by their shape. */
    static void ears(Bone b, float s, String fur, float width, float height) {
        for (int side = -1; side <= 1; side += 2) {
            FluffyShapes.add(b, fur, side * 0.52f * s, (3.0f + height / 2 - 0.2f) * s, 0.1f * s, width * s,
                    height * s, 0.25f * s);
        }
    }
}
