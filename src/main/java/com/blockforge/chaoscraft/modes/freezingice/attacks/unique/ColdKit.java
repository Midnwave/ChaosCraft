package com.blockforge.chaoscraft.modes.freezingice.attacks.unique;

import com.blockforge.chaoscraft.api.rig.*;

import static com.blockforge.chaoscraft.modes.freezingice.attacks.display.IceShapes.*;

/** Frostbite, fires and frozen figures shared by the attacks only this mode has. */
final class ColdKit {
    private ColdKit() {}

    // ---- Frostbite, as a percentage of the meter ----

    static int cold(Stage stage, Actor actor) {
        return Math.max(0, Math.min(100, stage.stacks(actor)));
    }

    /** Whoever carries the most; the one the attack is for when nobody carries any. */
    static Actor coldest(Stage stage) {
        Actor worst = stage.target;
        for (Actor actor : stage.actors) if (cold(stage, actor) > cold(stage, worst)) worst = actor;
        return worst;
    }

    static Actor warmest(Stage stage) {
        Actor best = stage.target;
        for (Actor actor : stage.actors) if (cold(stage, actor) < cold(stage, best)) best = actor;
        return best;
    }

    static void warm(Frame f, Actor actor, int percent) {
        f.affect("frostbite", -percent, actor.pos.x, actor.pos.z, 0.05f);
    }

    static void freeze(Frame f, Actor actor, int percent) {
        f.affect("frostbite", percent, actor.pos.x, actor.pos.z, 0.05f);
    }

    static int index(Stage stage, Actor me) {
        for (int i = 0; i < stage.actors.size(); i++) if (stage.actors.get(i).id.equals(me.id)) return i;
        return 0;
    }

    /** Hurts one player where they stand: for dangers no zone on the floor can describe. */
    static void bite(Frame f, Actor actor) {
        f.hit(new Hit.Circle(actor.pos.x, actor.pos.z, 0.02f, -1, 6));
    }

    // ---- Structures ----

    /** Logs leaning together inside a ring of stones. */
    static void firewood(Bone bone, float size) {
        for (int i = 0; i < 5; i++) {
            double a = i * Math.PI * 2 / 5;
            float s = (float) Math.sin(a), c = (float) Math.cos(a);
            beam(bone, "spruce_log", s * size * 0.8f, 0.12f, c * size * 0.8f, s * size * 0.08f, size * 0.7f,
                    c * size * 0.08f, size * 0.22f);
            float s2 = (float) Math.sin(a + 0.63), c2 = (float) Math.cos(a + 0.63);
            box(bone, "cobblestone", s2 * size, 0.12f, c2 * size, size * 0.34f, 0.24f, size * 0.34f).rotY(a);
        }
    }

    static void flames(Bone bone, float size) {
        box(bone, "shroomlight", 0, size * 0.4f, 0, size * 0.5f, size * 0.4f, size * 0.5f).rotY(0.4).glow(0xFF8800);
        box(bone, "orange_stained_glass", 0, size * 0.75f, 0, size * 0.65f, size * 0.95f, size * 0.65f).rotY(1.0)
                .glow(0xFF8800);
        box(bone, "yellow_stained_glass", 0, size * 1.2f, 0, size * 0.35f, size * 0.75f, size * 0.35f).rotY(0.2);
    }

    /** Stands flames on a spot, flickering. A height of nothing hides them. */
    static void burn(Frame f, int t, Bone flame, float x, float y, float z, float size) {
        if (size <= 0.05f) {
            f.bone(flame).hide();
            return;
        }
        f.bone(flame).at(x, y, z).rotY(t * 0.2).scale(size, size * (1 + 0.12f * (float) Math.sin(t * 0.9 + x)), size);
        if (t % 5 == 0) f.particle("FLAME", x, y + size, z, 3, 0.25f);
    }

    /** A frozen traveller, standing about two blocks tall and facing +z. */
    static void person(Bone bone, String coat) {
        box(bone, "spruce_planks", -0.16f, 0.35f, 0, 0.26f, 0.7f, 0.28f);
        box(bone, "spruce_planks", 0.16f, 0.35f, 0, 0.26f, 0.7f, 0.28f);
        box(bone, coat, 0, 1.05f, 0, 0.72f, 0.75f, 0.42f);
        box(bone, coat, -0.48f, 1.05f, 0, 0.2f, 0.7f, 0.24f).rotZ(-0.25);
        box(bone, coat, 0.48f, 1.05f, 0, 0.2f, 0.7f, 0.24f).rotZ(0.25);
        box(bone, "white_wool", 0, 1.45f, 0, 0.78f, 0.16f, 0.48f);
        box(bone, "calcite", 0, 1.74f, 0, 0.46f, 0.44f, 0.44f);
        box(bone, "brown_wool", 0, 2.03f, 0, 0.56f, 0.18f, 0.54f);
        box(bone, "brown_wool", 0, 1.0f, -0.34f, 0.5f, 0.55f, 0.28f);
    }

    /** A jagged shell of ice round something a person's size. */
    static void shell(Bone bone, float width, float height) {
        box(bone, "light_blue_stained_glass", 0, height * 0.5f, 0, width, height, width).rotY(0.3);
        box(bone, "ice", 0, height * 0.3f, 0, width * 1.12f, height * 0.55f, width * 0.8f).rotY(1.0);
        for (int i = 0; i < 4; i++) {
            double a = i * Math.PI / 2 + 0.6;
            float s = (float) Math.sin(a) * width * 0.55f, c = (float) Math.cos(a) * width * 0.55f;
            spike(bone, s, 0, c, height * (0.35f + 0.08f * i), width * 0.3f);
        }
    }
}
