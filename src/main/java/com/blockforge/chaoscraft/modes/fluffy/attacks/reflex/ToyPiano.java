package com.blockforge.chaoscraft.modes.fluffy.attacks.reflex;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.fluffy.attacks.dodge.FluffyShapes;

import java.util.ArrayList;
import java.util.List;

/**
 * You are standing on a giant toy piano that a kitten is learning to play. Step back past the running paw,
 * get onto the two keys a chord leaves alone, and slip off the key a trill is aimed at, faster and faster.
 */
final class ToyPiano extends Reflex {
    private static final float HALF_Z = 3.0f;
    private static final int RUN = 0, CHORD = 1, TRILL = 2;

    private record Phrase(int from, int what, int step, int lead, int way) {}

    private final List<Phrase> phrases = new ArrayList<>();
    private Bone[] key;
    private final Bone[] paw = new Bone[2];
    private int keys;
    private int[] struck;
    private int[] lifted;
    private float wide;
    private final List<int[]> presses = new ArrayList<>();

    private int keyCount() {
        return Math.round(stage.option("keys"));
    }

    private float halfX() {
        return keyCount() * 1.25f * stage.size() / 2;
    }

    @Override
    protected float yard() {
        return (float) Math.hypot(halfX(), HALF_Z);
    }

    @Override
    protected void edge(Bone bone) {
        FluffyShapes.candyFenceBox(bone, halfX(), HALF_Z);
    }

    @Override
    public Fence fence(int t) {
        return Fence.box(0, 0, halfX(), HALF_Z);
    }

    private float keyX(int i) {
        return (i - (keys - 1) / 2f) * wide;
    }

    private int keyUnder(float x) {
        return Math.max(0, Math.min(keys - 1, Math.round(x / wide + (keys - 1) / 2f)));
    }

    private Hit column(int i) {
        return new Hit.Rect(keyX(i), 0, wide / 2, HALF_Z + 0.3f, 0, 0, 3);
    }

    @Override
    protected void make() {
        keys = keyCount();
        wide = 1.25f * size;
        int count = Math.round(stage.option("phrases"));
        float tempo = stage.option("tempo");
        int at = stage.warn();
        int way = stage.random.nextBoolean() ? 1 : -1;
        for (int k = 0; k < count; k++) {
            int what = k % 2 == 0 ? RUN : k % 4 == 1 ? CHORD : TRILL;
            int step = Math.max(5, beat(tempo - k * 0.4f));
            int lead = what == RUN ? 16 : what == CHORD ? Math.max(23, beat(26)) : Math.max(14, beat(15));
            phrases.add(new Phrase(at, what, step, lead, way));
            if (what == RUN) {
                for (int i = 0; i < keys; i++) {
                    int which = way > 0 ? i : keys - 1 - i;
                    int hit = at + lead + i * step;
                    dangers.add(hit, hit + 3, column(which));
                    presses.add(new int[]{hit, which});
                }
                at += lead + (keys - 1) * step + 9;
                way = -way;
            } else if (what == CHORD) {
                at += lead + 11;
            } else {
                at += 3 * (lead + 5) + 7;
            }
        }
        end = at + 16;
        struck = new int[keys];
        lifted = new int[keys];
        java.util.Arrays.fill(struck, -100);
        java.util.Arrays.fill(lifted, -100);

        key = new Bone[keys];
        for (int i = 0; i < keys; i++) {
            key[i] = bone();
            FluffyShapes.add(key[i], i % 2 == 0 ? "white_concrete" : "smooth_quartz", 0, 0.08f, 0, wide * 0.93f, 0.16f,
                    HALF_Z * 2 - 0.2f);
            if (i < keys - 1 && i % 7 != 2 && i % 7 != 6) {
                FluffyShapes.add(key[i], "black_concrete", wide / 2, 0.22f, HALF_Z * 0.5f, wide * 0.45f, 0.14f,
                        HALF_Z * 0.85f);
            }
        }
        for (int i = 0; i < 2; i++) {
            paw[i] = bone();
            FluffyShapes.paw(paw[i], 0.5f * size, "orange_wool", "pink_concrete");
            FluffyShapes.add(paw[i], "orange_wool", 0, 1.4f * size, -1.1f * size, 0.8f * size, 0.8f * size, 1.6f * size);
            FluffyShapes.add(paw[i], "white_wool", 0, 2.1f * size, -2.0f * size, 0.9f * size, 0.9f * size, 0.9f * size);
        }
    }

    private Phrase current(int t) {
        Phrase now = phrases.get(0);
        for (Phrase phrase : phrases) if (t >= phrase.from()) now = phrase;
        return now;
    }

    @Override
    protected void play(int t, Frame f) {
        if (t == 4) f.notice("Keep off the key the paw is coming for!", 0xFFFFFF);
        Phrase now = current(t);
        int d = t - now.from();
        if (now.what() == CHORD && d == 0) {
            int under = keyUnder(stage.target.pos.x);
            List<Integer> starts = new ArrayList<>();
            for (int a : new int[]{under + 2, under - 3, under + 3, under - 4}) {
                if (a >= 0 && a + 1 < keys) starts.add(a);
            }
            int safe = starts.get(stage.random.nextInt(Math.min(2, starts.size())));
            for (int i = 0; i < keys; i++) {
                if (i == safe || i == safe + 1) continue;
                plan(t + now.lead(), t + now.lead() + 3, column(i));
                lifted[i] = t + now.lead();
                presses.add(new int[]{t + now.lead(), i});
            }
            f.sound("block.note_block.chime", keyX(safe), 1, 0, 3f, 1.6f);
        }
        if (now.what() == TRILL && d >= 0 && d < 3 * (now.lead() + 5) && d % (now.lead() + 5) == 0) {
            int under = keyUnder(stage.target.pos.x);
            int beside = under == 0 ? 1 : under == keys - 1 ? keys - 2
                    : under + (stage.random.nextBoolean() ? 1 : -1);
            for (int i : new int[]{under, beside}) {
                plan(t + now.lead(), t + now.lead() + 3, column(i));
                presses.add(new int[]{t + now.lead(), i});
            }
        }

        boolean[] soon = new boolean[keys];
        List<int[]> next = new ArrayList<>();
        for (int[] press : presses) {
            if (press[0] == t) {
                struck[press[1]] = t;
                float x = keyX(press[1]);
                f.sound("block.note_block.harp", x, 0.5f, 0, 3f, 0.6f + 1.4f * press[1] / keys);
                f.particle("NOTE", x, 0.8f, 0, 4, wide * 0.3f);
                f.particle("CRIT", x, 0.4f, 0, 10, wide * 0.3f);
            }
            if (press[0] >= t && press[0] < t + 16) next.add(press);
        }
        next.sort((a, b) -> a[0] - b[0]);
        for (int[] press : next) soon[press[1]] = true;

        for (int i = 0; i < keys; i++) {
            float y = -1.2f * (1 - smooth((t - i) / 12f));
            if (lifted[i] >= t) y += 1.6f * smooth((t - (lifted[i] - 24)) / 10f) * (lifted[i] - t < 3 ? (lifted[i] - t) / 3f : 1);
            int since = t - struck[i];
            if (since < 5) y -= 0.18f * (1 - since / 5f);
            f.bone(key[i]).at(keyX(i), y, 0);
            if (soon[i] && t % 3 == 0) {
                f.dust(0xFF4A6A, keyX(i), 0.45f, -HALF_Z * 0.5f, 3, wide * 0.3f, 1.3f);
                f.dust(0xFF4A6A, keyX(i), 0.45f, HALF_Z * 0.5f, 3, wide * 0.3f, 1.3f);
            }
        }

        int hands = 0;
        if (now.what() != CHORD) {
            for (int[] press : next) {
                if (hands >= (now.what() == TRILL ? 2 : 1)) break;
                int left = press[0] - t;
                float x = keyX(press[1]);
                float y = left < 4 ? left * 0.7f : 2.8f;
                f.bone(paw[hands++]).at(x, y + 0.2f, -0.2f);
            }
        }
        for (int i = hands; i < 2; i++) {
            float side = i == 0 ? -1 : 1;
            f.bone(paw[i]).at(side * (halfX() + 1.5f), 3.2f, -1);
        }
    }
}
