package com.blockforge.chaoscraft.modes.tutorial.attacks.unique;

import com.blockforge.chaoscraft.api.rig.Bone;
import com.blockforge.chaoscraft.api.rig.Part;
import com.blockforge.chaoscraft.modes.tutorial.attacks.display.Toy;

/** Schoolroom building pieces shared by the lessons. Everything here is looks only. */
final class School {
    private School() {}

    static final String[] MATS = {"red_concrete", "light_blue_concrete", "lime_concrete", "yellow_concrete",
            "purple_concrete", "orange_concrete", "pink_concrete", "blue_concrete"};
    static final int[] COLOURS = {0xE04040, 0x40C0F0, 0x70D020, 0xFFE030, 0x9040D0, 0xF08020, 0xFF80B0,
            0x4060E0};

    static Part box(String block, float x, float y, float z, float sx, float sy, float sz) {
        return Toy.box(block, x, y, z, sx, sy, sz);
    }

    /** A teacher in a gown and mortarboard, about three blocks tall at size 1, facing +z. */
    static Bone teacher(Bone bone, float s, String gown) {
        for (int side = -1; side <= 1; side += 2) {
            bone.add(box("black_concrete", side * 0.22f * s, 0.1f * s, 0.08f * s, 0.34f * s, 0.2f * s, 0.5f * s));
            bone.add(box(gown, side * 0.64f * s, 1.45f * s, 0, 0.28f * s, 0.95f * s, 0.34f * s));
            bone.add(box("iron_block", side * 0.18f * s, 2.34f * s, 0.37f * s, 0.24f * s, 0.18f * s, 0.04f));
        }
        bone.add(box(gown, 0, 0.68f * s, 0, 1.04f * s, 0.96f * s, 0.68f * s));
        bone.add(box(gown, 0, 1.55f * s, 0, 0.92f * s, 0.86f * s, 0.54f * s));
        bone.add(box("gold_block", 0, 1.55f * s, 0.29f * s, 0.14f * s, 0.6f * s, 0.04f));
        bone.add(box("stripped_birch_wood", 0, 2.3f * s, 0, 0.72f * s, 0.68f * s, 0.7f * s));
        bone.add(box("red_concrete", 0, 2.1f * s, 0.37f * s, 0.24f * s, 0.06f * s, 0.04f));
        return cap(bone, "black_concrete", "gold_block", 2.75f * s, s);
    }

    /** A graduation cap with its crown at the height given. */
    static Bone cap(Bone bone, String board, String tassel, float y, float s) {
        bone.add(box(board, 0, y - 0.05f * s, 0, 0.74f * s, 0.24f * s, 0.74f * s));
        bone.add(box(board, 0, y + 0.12f * s, 0, 1.25f * s, 0.1f * s, 1.25f * s));
        bone.add(box(tassel, 0.3f * s, y + 0.19f * s, 0.3f * s, 0.62f * s, 0.05f * s, 0.07f * s));
        bone.add(box(tassel, 0.62f * s, y - 0.12f * s, 0.3f * s, 0.1f * s, 0.6f * s, 0.1f * s));
        return bone;
    }

    /** A blackboard on two legs, facing -z, its middle at the height given. */
    static Bone board(Bone bone, float width, float height, float middle) {
        bone.add(box("green_concrete", 0, middle, 0.14f, width, height, 0.18f));
        bone.add(box("stripped_oak_log[axis=x]", 0, middle + height / 2, 0.1f, width + 0.4f, 0.26f, 0.32f));
        bone.add(box("stripped_oak_log[axis=x]", 0, middle - height / 2, 0.02f, width + 0.4f, 0.26f, 0.5f));
        for (int side = -1; side <= 1; side += 2) {
            bone.add(box("stripped_oak_log", side * (width / 2 + 0.1f), (middle + height / 2) / 2, 0.14f, 0.24f,
                    middle + height / 2, 0.24f));
        }
        return bone;
    }

    private static final String SIGNS = "0123456789ABCDEFGHIJKLMNOPRSTUY+=";
    private static final String[] FONT = {
            "111101101101111", "010110010010111", "111001111100111", "111001111001111", "101101111001001",
            "111100111001111", "111100111101111", "111001001001001", "111101111101111", "111101111001111",
            "010101111101101", "110101110101110", "011100100100011", "110101101101110", "111100110100111",
            "111100110100100", "011100101101011", "101101111101101", "111010010010111", "001001001101010",
            "101101110101101", "100100100100111", "101111111101101", "110101101101101", "010101101101010",
            "110101110100100", "110101110101101", "011100010001110", "111010010010010", "101101101101111",
            "101101010010010", "000010111010000", "000111000111000"};

    /** A sign painted flat on the floor, the right way up for someone looking toward +z. */
    static void floorSign(Bone bone, char sign, float cx, float y, float cz, float cell, String block) {
        String rows = FONT[Math.max(0, SIGNS.indexOf(sign))];
        for (int i = 0; i < 15; i++) {
            if (rows.charAt(i) != '1') continue;
            bone.add(box(block, cx + (1 - i % 3) * cell, y, cz + (2 - i / 3) * cell, cell, 0.05f, cell));
        }
    }

    /** A sign standing up, readable from the -z side; its middle is at (cx, cy, cz). */
    static void sign(Bone bone, char sign, float cx, float cy, float cz, float cell, String block) {
        String rows = FONT[Math.max(0, SIGNS.indexOf(sign))];
        for (int i = 0; i < 15; i++) {
            if (rows.charAt(i) != '1') continue;
            bone.add(box(block, cx + (1 - i % 3) * cell, cy + (2 - i / 3) * cell, cz, cell, cell, 0.12f));
        }
    }
}
