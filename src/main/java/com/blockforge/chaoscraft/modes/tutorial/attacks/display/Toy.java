package com.blockforge.chaoscraft.modes.tutorial.attacks.display;

import com.blockforge.chaoscraft.api.rig.Bone;
import com.blockforge.chaoscraft.api.rig.Frame;
import com.blockforge.chaoscraft.api.rig.Part;
import com.blockforge.chaoscraft.api.rig.Shapes;
import org.joml.Vector3f;

/** Building pieces for toys and training-ground things. Everything here is looks only. */
public final class Toy {
    private Toy() {}

    public static final String[] BRIGHT = {"red_concrete", "orange_concrete", "yellow_concrete", "lime_concrete",
            "light_blue_concrete", "blue_concrete", "purple_concrete", "pink_concrete"};
    /** The same colours as sparks. */
    public static final int[] SPARKS = {0xE04040, 0xF08020, 0xFFE030, 0x70D020, 0x40C0F0, 0x4050E0, 0x9040D0,
            0xFF80B0};

    public static Part box(String block, float x, float y, float z, float sx, float sy, float sz) {
        return Part.box(block, x, y, z, sx, sy, sz).ghost();
    }

    public static Part beam(String block, float x1, float y1, float z1, float x2, float y2, float z2, float thick) {
        return Shapes.beam(block, new Vector3f(x1, y1, z1), new Vector3f(x2, y2, z2), thick).ghost();
    }

    /** A ball of blocks at a spot on the bone. Seven blocks. */
    public static Bone ball(Bone bone, String block, float x, float y, float z, float radius) {
        for (Part part : Shapes.orb(block, radius)) {
            part.center.add(x, y, z);
            bone.add(part.ghost());
        }
        return bone;
    }

    /** A flat smooth circle. */
    public static Bone ring(Bone bone, String block, float x, float y, float z, float radius, int segments,
                            float width, float height) {
        for (Part part : Shapes.ring(block, radius, segments, width, height, y)) {
            part.center.add(x, 0, z);
            bone.add(part.ghost());
        }
        return bone;
    }

    /** A filled circle. Four blocks. */
    public static Bone disc(Bone bone, String block, float x, float y, float z, float radius, float thick) {
        for (Part part : Shapes.disc(block, radius, thick, y, 4)) {
            part.center.add(x, 0, z);
            bone.add(part.ghost());
        }
        return bone;
    }

    /** A round upright drum from two squares turned over each other, standing on y. Two blocks. */
    public static Bone round(Bone bone, String block, float x, float y, float z, float radius, float height) {
        float side = radius * 1.8f;
        bone.add(box(block, x, y + height / 2, z, side, height, side));
        bone.add(box(block, x, y + height / 2, z, side * 0.99f, height * 0.99f, side * 0.99f).rotY(Math.PI / 4));
        return bone;
    }

    /** A wheel or coin standing upright, its face looking along z. */
    public static Bone wheel(Bone bone, String block, float x, float y, float z, float radius, float thick) {
        float side = radius * 1.75f;
        for (int i = 0; i < 4; i++) {
            bone.add(box(block, x, y, z, side, side, thick * (1 + i * 0.004f)).rotZ(Math.PI / 8 * i));
        }
        return bone;
    }

    private static final String[] DIGITS = {
            "111101101101111", "010110010010111", "111001111100111", "111001111001111", "101101111001001",
            "111100111001111", "111100111101111", "111001001001001", "111101111101111", "111101111001111"};

    /** A number standing up, readable from the -z side; its middle is at (cx, cy, cz). */
    public static void number(Bone bone, int digit, float cx, float cy, float cz, float cell, String block) {
        String rows = DIGITS[digit % 10];
        for (int i = 0; i < 15; i++) {
            if (rows.charAt(i) != '1') continue;
            bone.add(box(block, cx + (1 - i % 3) * cell, cy + (2 - i / 3) * cell, cz, cell, cell, 0.14f));
        }
    }

    /** A puff of bright paper scraps. */
    public static void confetti(Frame f, float x, float y, float z, int amount) {
        for (int i = 0; i < 6; i++) f.dust(SPARKS[i], x, y, z, amount, 1.2f, 1.6f);
        f.particle("FIREWORK", x, y, z, amount * 2, 0.5f);
    }
}
