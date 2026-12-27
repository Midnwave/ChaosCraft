package com.blockforge.chaoscraft.modes.fluffy.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

/**
 * Four squeaky toys on four coloured mats play a tune. Then the tune is played back against you: on
 * every beat, be on the mat that squeaked at that point of the tune, or be zapped.
 */
public class SimonSqueaks extends DodgeScript {
    private static final float PAD = 1.8f;
    private static final float[][] CORNER = {{-1, -1}, {1, -1}, {1, 1}, {-1, 1}};
    private static final String[] DIM = {"red_terracotta", "blue_terracotta", "yellow_terracotta", "green_terracotta"};
    private static final String[] LIT = {"red_concrete", "light_blue_concrete", "yellow_concrete", "lime_concrete"};
    private static final String[] COLOUR = {"Red", "Blue", "Yellow", "Green"};
    private static final int[] RGB = {0xFF4040, 0x40B0FF, 0xFFE040, 0x60FF60};
    private static final float[] PITCH = {0.6f, 0.85f, 1.15f, 1.5f};
    private static final int[] GUIDE = {0xFF4040, 0x40B0FF, 0xFFE040, 0x60FF60};

    /** One round: when it starts and the pads in order. */
    private record Round(int from, int[] pads) {}

    private final List<Round> tunes = new ArrayList<>();
    private Bone[] dim, lit, toys;
    private Bone fence, note;
    private int flash, beat, end;

    @Override
    protected void build() {
        int rounds = Math.round(stage.option("rounds"));
        int first = Math.round(stage.option("first-length"));
        flash = Math.max(14, Math.round(17 / stage.speed()));
        beat = Math.max(26, Math.round(32 / stage.speed()));
        int at = stage.warn();
        int last = -1;
        for (int r = 0; r < rounds; r++) {
            int[] pads = new int[first + r];
            for (int i = 0; i < pads.length; i++) {
                int pad;
                do pad = stage.random.nextInt(4);
                while (pad == last);
                pads[i] = last = pad;
            }
            tunes.add(new Round(at, pads));
            at += pads.length * flash + 14 + pads.length * beat + 24;
        }
        end = at;

        dim = new Bone[4];
        lit = new Bone[4];
        toys = new Bone[4];
        for (int i = 0; i < 4; i++) {
            float x = CORNER[i][0] * PAD, z = CORNER[i][1] * PAD;
            dim[i] = bone().add(FluffyShapes.box(DIM[i], x, 0.04f, z, PAD * 2 - 0.12f, 0.08f, PAD * 2 - 0.12f));
            lit[i] = bone().add(FluffyShapes.box(LIT[i], x, 0.08f, z, PAD * 2 - 0.12f, 0.1f, PAD * 2 - 0.12f));
            FluffyShapes.add(lit[i], "sea_lantern", x, 0.15f, z, PAD * 0.8f, 0.06f, PAD * 0.8f);
            toys[i] = bone();
        }
        FluffyShapes.duck(toys[0], 1.2f);
        FluffyShapes.bunny(toys[1], 1.4f, "white_wool");
        FluffyShapes.catHead(toys[2], 0.9f, 0.85f, "orange_wool", "pink_wool", "lime_concrete");
        FluffyShapes.dogHead(toys[3], 0.95f, 0.85f, "brown_wool", "brown_terracotta");
        note = bone();
        FluffyShapes.ball(note, "white_wool", 0, 0, 0, 0.35f);
        note.add(FluffyShapes.box("white_wool", 0.28f, 0.6f, 0, 0.12f, 1.2f, 0.12f));
        note.add(FluffyShapes.box("white_wool", 0.55f, 1.05f, 0, 0.55f, 0.28f, 0.12f).rotZ(-0.4));
        fence = bone();
        FluffyShapes.candyFenceBox(fence, PAD * 2 + 0.2f, PAD * 2 + 0.2f);
    }

    @Override
    public Fence fence(int t) {
        return Fence.box(0, 0, PAD * 2, PAD * 2);
    }

    @Override
    public int duration() {
        return end + 10;
    }

    /** Which pad the tune is showing now, or -1. */
    private int showing(Round round, int t) {
        int k = t - round.from();
        if (k < 0 || k >= round.pads().length * flash) return -1;
        return k % flash < flash - 5 ? round.pads()[k / flash] : -1;
    }

    private int recall(Round round) {
        return round.from() + round.pads().length * flash + 14;
    }

    private Round round(int t) {
        Round now = tunes.get(0);
        for (Round round : tunes) if (t >= round.from()) now = round;
        return now;
    }

    @Override
    protected void frame(int t, Frame f) {
        Round round = round(t);
        int shown = showing(round, t);
        int k = t - recall(round);
        int step = k >= 0 ? k / beat : -1;
        boolean playing = step >= 0 && step < round.pads().length;
        int inBeat = playing ? k % beat : 0;
        // The zap lands at the very end of a beat
        boolean zapping = playing && inBeat >= beat - 3;
        int safe = playing ? round.pads()[step] : -1;

        float rise = smooth(t / 14f);
        for (int i = 0; i < 4; i++) {
            boolean glow = shown == i || zapping && safe == i;
            float x = CORNER[i][0] * PAD, z = CORNER[i][1] * PAD;
            f.bone(dim[i]).at(0, glow ? -0.2f : 0, 0);
            if (!glow) f.bone(lit[i]).hide();
            float hop = shown == i ? 1.1f : 0;
            boolean angry = zapping && safe != i;
            Frame.State toy = f.bone(toys[i]).at(x * 1.45f, hop - 2 * (1 - rise), z * 1.45f)
                    .rotY((float) Math.atan2(-x, -z))
                    .scale(angry ? 1.5f : shown == i ? 1.25f : 1);
            if (angry) {
                toy.danger();
                f.hit(new Hit.Rect(x, z, PAD, PAD, 0, 0, 3));
                if (inBeat == beat - 3) {
                    f.particle("ELECTRIC_SPARK", x, 0.6f, z, 45, 1.3f);
                    f.dust(RGB[i], x, 1.2f, z, 25, 1.2f, 1.6f);
                }
            }
        }

        if (shown >= 0 && (t - round.from()) % flash == 0) {
            float x = CORNER[shown][0] * PAD, z = CORNER[shown][1] * PAD;
            f.sound("block.note_block.pling", x, 1, z, 3f, PITCH[shown]);
            f.sound("block.slime_block.place", x, 1, z, 2f, PITCH[shown]);
            f.dust(GUIDE[shown], x, 2.2f, z, 20, 0.4f, 1.8f);
            f.notice(COLOUR[shown], RGB[shown]);
        }
        if (t == round.from() - 12) f.notice("Listen to the toys...", 0xFF99DD);
        if (t == recall(round) - 12) {
            f.sound("block.note_block.bell", 0, 2, 0, 3f, 1.4f);
            f.notice("Your turn: follow the tune!", 0xFFFFFF);
        }
        if (playing) {
            if (inBeat == 0) {
                f.notice("Step " + (step + 1) + " of " + round.pads().length, 0xFFFFFF);
            }
            if (inBeat % 8 == 0 && inBeat < beat - 6) f.sound("block.note_block.hat", 0, 2, 0, 2f, 1f + inBeat / 40f);
            if (inBeat == beat - 3) {
                float x = CORNER[safe][0] * PAD, z = CORNER[safe][1] * PAD;
                f.sound("block.note_block.pling", x, 1, z, 3f, PITCH[safe]);
                f.sound("entity.lightning_bolt.impact", 0, 1, 0, 1.2f, 1.6f);
            }
        }
        float bob = sin(t * 0.25) * 0.25f;
        Frame.State tune = f.bone(note).at(0, 3.6f + bob + 4 * (1 - rise), 0).rotY(t * 0.08);
        if (shown >= 0) tune.scale(1.5f);
        if (t == end - 4) {
            f.sound("entity.player.levelup", 0, 2, 0, 1.5f, 1.4f);
            FluffyShapes.confetti(f, 0, 2, 0, 2.5f, 20);
        }
        f.bone(fence).at(0, -1.4f * (1 - smooth(t / 10f)), 0);
    }

    @Override
    public Coach coach(int t, Actor me) {
        Round round = round(t);
        int k = t - recall(round);
        int step = k < 0 ? 0 : k / beat;
        int pad;
        if (step < round.pads().length) {
            pad = round.pads()[step];
        } else {
            int next = tunes.indexOf(round) + 1;
            if (next >= tunes.size()) return Coach.NONE;
            pad = tunes.get(next).pads()[0];
        }
        return Coach.go(CORNER[pad][0] * PAD, CORNER[pad][1] * PAD, "Stand on " + COLOUR[pad]);
    }
}
