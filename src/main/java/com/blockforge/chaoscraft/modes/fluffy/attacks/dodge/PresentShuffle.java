package com.blockforge.chaoscraft.modes.fluffy.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

/**
 * Three identical presents. One has a kitten in it and you are shown which. Then they trade places, and the
 * other two go off with everything but the ground beside the kitten.
 */
public class PresentShuffle extends DodgeScript {
    private static final float SPREAD = 5.2f;
    private static final int PEEK = 36;
    private static final int GUESS = 30;
    private static final int AFTER = 18;

    /** Two presents changing places; a and b are which spots they start in. */
    private record Swap(int start, int a, int b) {}
    private record Round(int start, int boom, List<Swap> swaps) {}

    private final Bone[] boxes = new Bone[3];
    private final Bone[] lids = new Bone[3];
    private final Bone[] blasts = new Bone[2];
    private Bone kitten, fence;
    private final float[][] spots = new float[3][2];
    private final List<Round> rounds = new ArrayList<>();
    private int swapTicks, end;
    private float size, side;

    @Override
    protected void build() {
        size = stage.size();
        double turned = stage.random.nextDouble() * Math.PI * 2;
        for (int i = 0; i < 3; i++) {
            double a = turned + Math.PI * 2 * i / 3;
            spots[i][0] = sin(a) * SPREAD;
            spots[i][1] = cos(a) * SPREAD;
        }
        swapTicks = Math.max(8, Math.round(15 / stage.speed()));
        int count = Math.round(stage.option("rounds"));
        int at = Math.max(4, stage.warn() - PEEK);
        for (int r = 0; r < count; r++) {
            int swaps = Math.round(stage.option("swaps")) + r;
            List<Swap> list = new ArrayList<>();
            int tick = at + PEEK;
            int last = -1;
            for (int s = 0; s < swaps; s++) {
                int kept;
                do {
                    kept = stage.random.nextInt(3);
                } while (kept == last);
                last = kept;
                list.add(new Swap(tick, (kept + 1) % 3, (kept + 2) % 3));
                tick += swapTicks;
            }
            int boom = tick + GUESS;
            rounds.add(new Round(at, boom, list));
            at = boom + AFTER;
        }
        end = at + 6;
        for (int i = 0; i < 3; i++) {
            boxes[i] = bone();
            lids[i] = bone();
            FluffyShapes.gift(boxes[i], lids[i], 1.9f * size, "light_blue_wool", "magenta_wool");
        }
        kitten = bone();
        FluffyShapes.catHead(kitten, 0, 0.62f * size, "orange_wool", "pink_concrete", "lime_concrete");
        for (int i = 0; i < 2; i++) {
            blasts[i] = bone();
            String[] colours = {"pink_wool", "yellow_wool", "light_blue_wool", "lime_wool"};
            for (int k = 0; k < 24; k++) {
                double a = Math.PI * 2 * k / 24;
                blasts[i].add(FluffyShapes.box(colours[k % 4], cos(a), 0, sin(a), 0.2f, 0.2f, 0.2f).rotY(k));
            }
        }
        fence = bone();
        FluffyShapes.candyFence(fence, 9);
    }

    @Override
    public Fence fence(int t) {
        return Fence.circle(0, 0, 9);
    }

    @Override
    public int duration() {
        return end;
    }

    private Round round(int t) {
        for (Round round : rounds) {
            if (t < round.boom() + AFTER) return round;
        }
        return rounds.getLast();
    }

    /** Where each present stands: order[spot] = which present. Present 0 holds the kitten. */
    private float[][] places(int t) {
        int[] order = {0, 1, 2};
        float[][] at = new float[3][];
        Swap moving = null;
        for (Round round : rounds) {
            for (Swap swap : round.swaps()) {
                if (t >= swap.start() + swapTicks) {
                    int keep = order[swap.a()];
                    order[swap.a()] = order[swap.b()];
                    order[swap.b()] = keep;
                } else if (t >= swap.start()) {
                    moving = swap;
                }
            }
        }
        for (int spot = 0; spot < 3; spot++) at[order[spot]] = new float[]{spots[spot][0], spots[spot][1]};
        if (moving != null) {
            float p = smooth((t - moving.start()) / (float) swapTicks);
            float bulge = sin(p * Math.PI);
            slide(at[order[moving.a()]], spots[moving.a()], spots[moving.b()], p, 1 + 0.35f * bulge);
            slide(at[order[moving.b()]], spots[moving.b()], spots[moving.a()], p, 1 - 0.55f * bulge);
        }
        return at;
    }

    private void slide(float[] into, float[] from, float[] to, float p, float out) {
        into[0] = lerp(from[0], to[0], p) * out;
        into[1] = lerp(from[1], to[1], p) * out;
    }

    @Override
    protected void frame(int t, Frame f) {
        Round round = round(t);
        float[][] at = places(t);
        int into = t - round.start();
        int since = t - round.boom();
        boolean peeking = into >= 0 && into < PEEK;
        float rise = smooth(t / 12f);

        for (int i = 0; i < 3; i++) {
            float shake = since >= -14 && since < 0 ? 0.08f * sin(t * 2.2 + i * 2) : 0;
            boolean burst = i > 0 && since >= 0 && since < AFTER;
            Frame.State box = f.bone(boxes[i]).at(at[i][0] + shake, -2.5f * (1 - rise), at[i][1]);
            Frame.State lid = f.bone(lids[i]);
            float open = i == 0 && peeking ? smooth(into / 7f) * smooth((PEEK - into) / 7f) : 0;
            lid.at(at[i][0] + shake, 1.9f * size - 2.5f * (1 - rise) + 1.6f * open, at[i][1])
                    .rotZ(open * 0.7f);
            if (burst) {
                box.hide();
                lid.hide();
            }
        }
        if (peeking || since >= 0 && since < AFTER) {
            float up = peeking ? smooth(into / 8f) * smooth((PEEK - into) / 6f) : smooth(since / 5f);
            double face = Math.atan2(-at[0][0], -at[0][1]);
            f.bone(kitten).at(at[0][0], 1.2f * size + 1.1f * size * up, at[0][1]).rotY(face).scale(up);
        } else {
            f.bone(kitten).hide();
        }
        for (int i = 0; i < 2; i++) {
            Frame.State blast = f.bone(blasts[i]);
            if (since < 0 || since > 7) {
                blast.hide();
                continue;
            }
            float r = 1 + since * 1.4f;
            blast.at(at[i + 1][0], 0.5f + since * 0.2f, at[i + 1][1]).scale(r, 1 + since * 0.4f, r);
        }

        if (into == 0) {
            f.sound("entity.cat.purreow", at[0][0], 2, at[0][1], 2.5f, 1.3f);
            f.notice("Watch the kitten!", 0xFF88DD);
        }
        if (peeking && t % 4 == 0) f.particle("HEART", at[0][0], 3.4f * size, at[0][1], 2, 0.5f);
        for (Swap swap : round.swaps()) {
            if (t == swap.start()) f.sound("block.note_block.xylophone", 0, 1, 0, 2f, 1.2f);
        }
        if (since >= -GUESS && since < 0 && t % 6 == 0) {
            f.sound("block.note_block.hat", 0, 1, 0, 3f, since > -12 ? 2f : 1f);
        }
        if (since >= 0 && since <= 2) {
            f.hit(Hit.outside(at[0][0], at[0][1], 2.4f * size, 0, 4));
        }
        if (since == 0) {
            for (int i = 1; i < 3; i++) {
                f.sound("entity.generic.explode", at[i][0], 1, at[i][1], 2f, 1.3f);
                f.sound("entity.firework_rocket.large_blast", at[i][0], 3, at[i][1], 2f, 1f);
                f.particle("EXPLOSION", at[i][0], 1.5f, at[i][1], 6, 1.6f);
                FluffyShapes.confetti(f, at[i][0], 1.5f, at[i][1], 3.5f, 20);
            }
        }
        f.bone(fence).at(0, -1.4f * (1 - rise), 0);
    }

    @Override
    public Coach coach(int t, Actor me) {
        Round round = round(t);
        float[] safe = places(t)[0];
        double toMiddle = Math.atan2(-safe[0], -safe[1]);
        float x = safe[0] + sin(toMiddle) * 1.6f * size, z = safe[1] + cos(toMiddle) * 1.6f * size;
        String tip = t - round.start() < PEEK ? "Remember which box the kitten is in"
                : "Stay with the kitten's box";
        return Coach.run(x, z, tip);
    }
}
