package com.blockforge.chaoscraft.modes.tutorial.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

/**
 * Four giant crayons stand on their own colour of mat. The easel shows a colour, and then paint goes
 * everywhere except on that mat.
 */
class ColourClass extends Lesson {
    private static final String[] BLOCK = {"red_concrete", "blue_concrete", "lime_concrete", "yellow_concrete"};
    private static final String[] WOOL = {"red_wool", "blue_wool", "lime_wool", "yellow_wool"};
    private static final String[] NAME = {"RED", "BLUE", "GREEN", "YELLOW"};
    private static final int[] RGB = {0xFF3030, 0x3060FF, 0x50E030, 0xFFE020};
    private static final float OUT = 4.2f;

    private final Bone[] crayons = new Bone[4];
    private final Bone[] cards = new Bone[4];
    private final Bone[] splats = new Bone[4];
    private Bone easel;
    private float mat;
    private int every;
    private final List<Integer> calls = new ArrayList<>();

    @Override
    protected void build() {
        mat = stage.option("mat-size") * stage.size();
        every = beat(stage.option("call-ticks"), 42);
        int wanted = Math.round(stage.option("calls"));
        int last = -1;
        for (int i = 0; i < wanted; i++) {
            int next = stage.random.nextInt(4);
            if (next == last) next = (next + 1 + stage.random.nextInt(3)) % 4;
            calls.add(next);
            last = next;
        }
        float far = 8.5f;
        easel = bone();
        for (int k = -1; k <= 1; k += 2) {
            easel.add(Props.beam("stripped_oak_log", k * 2.2f, 0, far, k * 1.2f, 6.4f, far, 0.3f));
        }
        easel.add(Props.box("white_concrete", 0, 4.6f, far, 3.8f, 3.2f, 0.2f));
        easel.add(Props.box("oak_planks", 0, 2.85f, far - 0.15f, 4.2f, 0.25f, 0.5f));
        for (int c = 0; c < 4; c++) {
            Bone crayon = bone();
            // Behind its mat, out of the way
            float x = x(c) * 1.55f;
            float z = z(c) * 1.55f;
            crayon.add(Props.box(BLOCK[c], x, 2.0f, z, 0.9f, 4f, 0.9f));
            crayon.add(Props.box("white_concrete", x, 2.0f, z, 0.95f, 1.6f, 0.95f));
            crayon.add(Props.box("black_concrete", x, 2.85f, z, 0.97f, 0.14f, 0.97f));
            crayon.add(Props.box("black_concrete", x, 1.15f, z, 0.97f, 0.14f, 0.97f));
            crayon.add(Props.box(WOOL[c], x, 4.35f, z, 0.62f, 0.7f, 0.62f));
            crayon.add(Props.box(WOOL[c], x, 4.95f, z, 0.32f, 0.55f, 0.32f));
            for (Part part : Shapes.disc(WOOL[c], mat, 0.05f, 0.04f, 4)) {
                part.center.x += x(c);
                part.center.z += z(c);
                crayon.add(part.ghost());
            }
            crayons[c] = crayon;
            cards[c] = bone();
            cards[c].add(Props.box(BLOCK[c], 0, 4.6f, far - 0.16f, 3.0f, 2.4f, 0.12f));
            splats[c] = bone();
            // Paint over the whole yard, all but the safe mat, never in the safe colour
            for (int ix = -4; ix < 4; ix++) {
                for (int iz = -4; iz < 4; iz++) {
                    float px = (ix + 0.5f) * 1.55f;
                    float pz = (iz + 0.5f) * 1.55f;
                    if (Math.hypot(px - x(c), pz - z(c)) < mat + 0.9f) continue;
                    int mix = Math.floorMod(ix * 5 + iz * 3, 3);
                    splats[c].add(Props.box(BLOCK[(c + 1 + mix) % 4], px, 0.09f + mix * 0.012f, pz, 1.45f, 0.12f, 1.45f));
                }
            }
        }
        rail(fence(0));
    }

    private static float x(int c) {
        return (c % 2 == 0 ? 1 : -1) * OUT;
    }

    private static float z(int c) {
        return (c / 2 == 0 ? 1 : -1) * OUT;
    }

    /** Back to the middle between calls, then straight to the called mat. */
    @Override
    public Coach coach(int t, Actor me) {
        int i = 0;
        while (i < calls.size() - 1 && t >= splash(i) + 3) i++;
        if (t < (i == 0 ? 16 : splash(i - 1) + 8)) return Coach.run(0, 0, "Wait in the middle for the next colour");
        int c = calls.get(i);
        return Coach.run(x(c), z(c), "Run to the " + NAME[c].toLowerCase() + " mat");
    }

    @Override
    public Fence fence(int t) {
        return Fence.box(0, 0, 6.2f, 6.2f);
    }

    private int splash(int i) {
        return stage.warn() + 14 + i * every;
    }

    @Override
    public int duration() {
        return splash(calls.size() - 1) + 30;
    }

    @Override
    protected List<Hit> danger(int t) {
        for (int i = 0; i < calls.size(); i++) {
            if (t >= splash(i) && t < splash(i) + 3) {
                int c = calls.get(i);
                return List.of(Hit.outside(x(c), z(c), mat, 0, 2.5f));
            }
        }
        return List.of();
    }

    @Override
    protected void show(int t, Frame f) {
        float rise = smooth(t / 20f);
        f.bone(easel).at(0, -8 * (1 - rise), 0);
        int i = 0;
        while (i < calls.size() - 1 && t >= splash(i) + 8) i++;
        int c = calls.get(i);
        int shown = i == 0 ? 16 : splash(i - 1) + 8;
        for (int k = 0; k < 4; k++) {
            float hop = k == c && t >= shown && t < splash(i) ? Math.abs(sin(t * 0.25)) * 0.35f : 0;
            f.bone(crayons[k]).at(0, -6 * (1 - rise) + hop, 0);
            if (k == c && t >= shown && t < splash(i) + 8) f.bone(cards[k]).at(0, 0, 0);
            else hide(f, cards[k]);
            if (k == c && t >= splash(i) && t < splash(i) + 8) f.bone(splats[k]).at(0, 0, 0);
            else hide(f, splats[k]);
        }
        if (t == shown) {
            f.notice(NAME[c] + "!", RGB[c]);
            f.sound("block.note_block.chime", x(c), 2, z(c), 3f, 0.7f + c * 0.2f);
        }
        if (t >= shown && t < splash(i) && t % 6 == 0) f.dust(RGB[c], x(c), 1.2f, z(c), 8, mat * 0.6f, 1.6f);
        if (t == splash(i) - 16) f.sound("block.note_block.hat", 0, 3, 0, 3f, 1f);
        if (t == splash(i) - 8) f.sound("block.note_block.hat", 0, 3, 0, 3f, 1.6f);
        if (t == splash(i)) {
            f.sound("entity.slime.squish", 0, 1, 0, 3f, 0.6f);
            f.sound("entity.generic.splash", 0, 1, 0, 3f, 1f);
            for (int k = 0; k < 50; k++) {
                float px = -6 + stage.random.nextFloat() * 12;
                float pz = -6 + stage.random.nextFloat() * 12;
                if (Math.hypot(px - x(c), pz - z(c)) < mat + 0.5f) continue;
                f.dust(RGB[stage.random.nextInt(4)], px, 0.6f, pz, 5, 0.5f, 2f);
            }
        }
        if (t == duration() - 14) f.sound("entity.player.levelup", 0, 1, 0, 1.5f, 1.4f);
    }
}
