package com.blockforge.chaoscraft.modes.oblivion;

import java.util.SplittableRandom;

/** Words with capital and small letters all mixed up, like "rUn iF YoU cAN". */
final class Mixed {
    private Mixed() {}

    /** @param seed the same one always mixes the same way */
    static String of(String text, long seed) {
        SplittableRandom random = new SplittableRandom(seed);
        StringBuilder mixed = new StringBuilder(text.length());
        int same = 0;
        boolean big = random.nextBoolean();
        for (char letter : text.toCharArray()) {
            if (!Character.isLetter(letter)) {
                mixed.append(letter);
                continue;
            }
            // Never more than two of a kind one after the other, so that even short words are mixed
            boolean other = same >= 2 || random.nextInt(100) < 64;
            if (same > 0 && other) {
                big = !big;
                same = 0;
            }
            same++;
            mixed.append(big ? Character.toUpperCase(letter) : Character.toLowerCase(letter));
        }
        return mixed.toString();
    }
}
