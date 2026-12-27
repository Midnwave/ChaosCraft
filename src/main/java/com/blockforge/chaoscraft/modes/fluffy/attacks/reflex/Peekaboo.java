package com.blockforge.chaoscraft.modes.fluffy.attacks.reflex;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.fluffy.attacks.dodge.FluffyShapes;

/**
 * A giant plush bunny pops out of one flowerpot or the other with its paws over its eyes. When the paws
 * come down it wants to be seen: be looking at it. Then it rolls carrots your way, so step off their line.
 */
final class Peekaboo extends Reflex {
    private Bone[] pots, carrots;
    private Bone bunny, leftPaw, rightPaw;
    private int pops, turn, watch, perPop, slot;
    private float[][] spots;
    private float[][] lanes;
    private int[] rolls;

    @Override
    protected float yard() {
        return sized(6);
    }

    @Override
    protected void make() {
        pops = Math.round(stage.option("pops"));
        turn = Math.max(18, beat(stage.option("turn-ticks")));
        watch = Math.round(stage.option("watch-ticks"));
        perPop = Math.round(stage.option("carrots"));
        slot = turn + watch + 16;
        end = stage.warn() + pops * slot + 10;
        float far = yard() + 1.1f;
        float first = (float) Math.PI + stage.random.nextFloat() * 1.4f - 0.7f;
        float second = first + (stage.random.nextBoolean() ? 1 : -1) * (1.8f + stage.random.nextFloat() * 0.9f);
        spots = new float[][]{{sin(first) * far, cos(first) * far}, {sin(second) * far, cos(second) * far}};
        for (int k = 0; k < pops; k++) {
            float[] at = spot(k);
            dangers.add(open(k), open(k) + 6, new Hit.Unseen(at[0], at[1], 0, 0, yard() + 3));
        }
        lanes = new float[pops * Math.max(1, perPop)][];
        rolls = new int[lanes.length];

        pots = new Bone[2];
        for (int i = 0; i < 2; i++) {
            pots[i] = bone();
            FluffyShapes.add(pots[i], "terracotta", 0, 0.6f, 0, 2.4f, 1.2f, 2.4f);
            FluffyShapes.add(pots[i], "orange_terracotta", 0, 1.3f, 0, 2.8f, 0.35f, 2.8f);
            FluffyShapes.ring(pots[i], "moss_block", 0, 1.5f, 0, 0.9f, 8, 0.6f, 0.25f);
            FluffyShapes.add(pots[i], "pink_concrete", 0, 0.65f, 1.23f, 0.6f, 0.6f, 0.08f);
        }
        bunny = bone();
        FluffyShapes.ball(bunny, "white_wool", 0, 0.4f, 0, 0.95f);
        FluffyShapes.ball(bunny, "white_wool", 0, 1.75f, 0, 0.8f);
        for (int s = -1; s <= 1; s += 2) {
            FluffyShapes.add(bunny, "white_wool", s * 0.38f, 3.05f, 0, 0.42f, 1.55f, 0.3f);
            FluffyShapes.add(bunny, "pink_wool", s * 0.38f, 3.1f, 0.14f, 0.2f, 1.15f, 0.08f);
            FluffyShapes.add(bunny, "black_concrete", s * 0.34f, 1.95f, 0.76f, 0.22f, 0.3f, 0.12f);
            FluffyShapes.add(bunny, "white_concrete", s * 0.34f + 0.05f, 2.04f, 0.83f, 0.08f, 0.08f, 0.04f);
        }
        FluffyShapes.add(bunny, "pink_concrete", 0, 1.65f, 0.82f, 0.24f, 0.18f, 0.12f);
        FluffyShapes.add(bunny, "red_concrete", 0, 1.35f, 0.76f, 0.5f, 0.12f, 0.08f);
        leftPaw = paw();
        rightPaw = paw();
        carrots = new Bone[3];
        for (int i = 0; i < carrots.length; i++) {
            carrots[i] = bone();
            FluffyShapes.add(carrots[i], "orange_concrete", 0, 0, 0.1f, 0.7f, 0.7f, 1.0f);
            FluffyShapes.add(carrots[i], "orange_concrete", 0, 0, 0.9f, 0.45f, 0.45f, 0.65f);
            FluffyShapes.add(carrots[i], "orange_concrete", 0, 0, 1.45f, 0.2f, 0.2f, 0.45f);
            FluffyShapes.add(carrots[i], "lime_wool", 0, 0, -0.65f, 0.25f, 0.25f, 0.55f);
            FluffyShapes.add(carrots[i], "green_wool", 0.22f, 0.1f, -0.6f, 0.2f, 0.2f, 0.45f);
            FluffyShapes.add(carrots[i], "green_wool", -0.22f, 0.1f, -0.6f, 0.2f, 0.2f, 0.45f);
        }
    }

    private Bone paw() {
        Bone paw = bone();
        FluffyShapes.ball(paw, "white_wool", 0, 0, 0, 0.42f);
        FluffyShapes.add(paw, "pink_wool", 0, 0, 0.4f, 0.4f, 0.4f, 0.08f);
        return paw;
    }

    private float[] spot(int k) {
        return spots[k % 2];
    }

    private int open(int k) {
        return stage.warn() + k * slot + turn;
    }

    @Override
    protected void play(int t, Frame f) {
        if (t == 4) f.notice("Peekaboo! Be LOOKING at it when the paws come down", 0xFF9BCB);
        for (int i = 0; i < 2; i++) {
            f.bone(pots[i]).at(spots[i][0], -2 * (1 - smooth(t / 12f)), spots[i][1])
                    .rotY(heading(-spots[i][0], -spots[i][1]));
        }
        int k = Math.max(0, Math.min(pops - 1, (t - stage.warn()) / slot));
        int d = t - stage.warn() - k * slot;
        float[] at = spot(k);
        float x = at[0], z = at[1], yaw = heading(-x, -z);
        boolean on = t >= stage.warn();
        float up = !on ? smooth((t - 8f) / 12f) * 0.35f
                : d < turn + watch ? smooth((d + 4) / 8f) : 1 - smooth((d - turn - watch) / 7f);
        float y = lerp(-2.6f, 1.45f, clamp01(up));
        float bob = on && d < turn ? sin(t * 0.9) * 0.08f : 0;
        f.bone(bunny).at(x, y + bob, z).rotY(yaw).hide().visible = up > 0.02f;
        float covered = d < turn ? 1 : 1 - smooth((d - turn) / 3f);
        for (int s = -1; s <= 1; s += 2) {
            float[] hand = turned(x, z, yaw, s * lerp(1.25f, 0.34f, covered), 0.95f);
            Frame.State paw = f.bone(s < 0 ? leftPaw : rightPaw)
                    .at(hand[0], y + bob + lerp(0.6f, 1.95f, covered), hand[1]).rotY(yaw);
            paw.visible = up > 0.02f;
        }
        if (on && d < turn) {
            if (d == 1) {
                f.sound("entity.rabbit.ambient", x, 2, z, 4f, 1.2f);
                f.sound("block.note_block.flute", x, 2, z, 4f, 0.8f);
                f.notice("Peek...", 0xFFD1E8);
            }
            if (d % 6 == 0) f.sound("block.note_block.hat", x, 2, z, 4f, 0.9f + d / (float) turn);
            if (t % 3 == 0) ring(f, 0xFF4FA0, x, y + 1.9f, z, 0.9f + 1.6f * (1 - d / (float) turn), 14);
        }
        if (on && d == turn) {
            f.notice("...ABOO!", 0xFF4FA0);
            f.sound("entity.rabbit.attack", x, 3, z, 4f, 0.7f);
            f.sound("block.note_block.cow_bell", x, 3, z, 4f, 1.6f);
            f.particle("HEART", x, y + 4f, z, 8, 0.8f);
            f.particle("FLASH", x, y + 2f, z, 1, 0);
        }
        if (on && d == turn + watch) f.sound("block.wool.fall", x, 2, z, 4f, 0.7f);

        // Carrots, rolled while it is showing and on its way down
        for (int i = 0; i < perPop; i++) {
            int n = k * Math.max(1, perPop) + i;
            int lock = open(k) + 4 + i * 14;
            int lead = Math.max(12, beat(13));
            if (t == lock) {
                float[] prey = leading(stage.target, lead / 2, 0.3f);
                float way = heading(prey[0] - x, prey[1] - z);
                float reach = (float) Math.hypot(prey[0] - x, prey[1] - z) + 4.5f;
                float[] to = turned(x, z, way, 0, reach);
                lanes[n] = new float[]{x, z, to[0], to[1], way};
                rolls[n] = lock + lead;
                plan(rolls[n], rolls[n] + 5, new Hit.Lane(x, z, to[0], to[1], 0.9f * size, 0, 3));
                f.sound("entity.generic.eat", x, 2, z, 4f, 0.8f);
            }
        }
        for (int i = 0; i < carrots.length; i++) {
            Frame.State carrot = f.bone(carrots[i]).hide();
            for (int n = i; n < lanes.length; n += carrots.length) {
                if (lanes[n] == null) continue;
                int since = t - rolls[n];
                if (since >= 9 || since < -16) continue;
                float[] l = lanes[n];
                if (since < 0) mark(t, f, 0xFF8A1F, new Hit.Lane(l[0], l[1], l[2], l[3], 0.9f * size, 0, 3));
                float p = clamp01((since + 1) / 5f);
                float px = lerp(l[0], l[2], p), pz = lerp(l[1], l[3], p);
                carrot.visible = true;
                carrot.at(px, since < 0 ? 2.4f : 0.6f * size, pz).rotY(l[4]).rotZ(since < 0 ? 0 : since * 0.9)
                        .scale(size);
                if (since == 0) f.sound("entity.player.attack.sweep", px, 0.5f, pz, 4f, 1.4f);
                if (since >= 0 && since < 6) f.particle("CLOUD", px, 0.3f, pz, 4, 0.3f);
            }
        }
    }
}
