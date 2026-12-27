package com.blockforge.chaoscraft.modes.fluffy.attacks.reflex;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.fluffy.attacks.dodge.FluffyShapes;

/**
 * Four coloured mats and a giant die. Stand on the colour it rolls, because the other three go bang. It
 * is not above tipping over onto a neighbouring colour after you have got there.
 */
final class LuckyDice extends Reflex {
    private static final String[] WOOL = {"pink_wool", "yellow_wool", "light_blue_wool", "lime_wool"};
    private static final String[] FACE = {"pink_concrete", "yellow_concrete", "light_blue_concrete",
            "lime_concrete"};
    private static final String[] NAME = {"PINK", "YELLOW", "BLUE", "GREEN"};
    private static final int[] TINT = {0xFF6FB5, 0xFFD21F, 0x3FB8FF, 0x66E04A};
    private static final int TUMBLE = 12;

    private Bone[] mats, dice;
    private int rolls, tell, late, slot;
    private int[] first, second;

    @Override
    protected float yard() {
        return sized(5.5f);
    }

    @Override
    protected void make() {
        rolls = Math.round(stage.option("rolls"));
        late = Math.max(18, beat(19));
        tell = Math.max(late + 8, beat(stage.option("tell-ticks")));
        slot = TUMBLE + tell + 12;
        end = stage.warn() + rolls * slot + 6;
        first = new int[rolls];
        second = new int[rolls];
        float tips = stage.option("tips") / 100;
        float[] start = aim(stage.target, 0.3f);
        int on = quadrant(start[0], start[1]);
        int before = on;
        for (int k = 0; k < rolls; k++) {
            first[k] = (before + 1 + stage.random.nextInt(3)) % 4;
            second[k] = first[k];
            if (k > 0 && stage.random.nextFloat() < tips) {
                second[k] = (first[k] + (stage.random.nextBoolean() ? 1 : 3)) % 4;
            }
            before = second[k];
        }

        float edge = yard() - 0.15f;
        mats = new Bone[4];
        dice = new Bone[4];
        for (int q = 0; q < 4; q++) {
            mats[q] = bone();
            // A whole quarter of the yard, laid in strips out to the fence
            for (int i = 0; i < 6; i++) {
                float mid = (i + 0.5f) * edge / 6, across = (float) Math.sqrt(edge * edge - mid * mid);
                FluffyShapes.add(mats[q], WOOL[q], sx(q) * (across / 2 + 0.08f), 0.05f, sz(q) * mid, across - 0.08f,
                        0.1f, edge / 6);
            }
            FluffyShapes.add(mats[q], FACE[q], sx(q) * edge * 0.4f, 0.12f, sz(q) * edge * 0.4f, edge * 0.3f, 0.06f,
                    edge * 0.3f);
            dice[q] = bone();
            FluffyShapes.add(dice[q], FACE[q], 0, 0, 0, 2.3f, 2.3f, 2.3f);
            for (int s = -1; s <= 1; s += 2) {
                for (int p = -1; p <= 1; p++) {
                    FluffyShapes.add(dice[q], "white_concrete", p * 0.62f, p * 0.62f, s * 1.17f, 0.42f, 0.42f, 0.08f);
                    FluffyShapes.add(dice[q], "white_concrete", s * 1.17f, p * 0.62f, -p * 0.62f, 0.08f, 0.42f, 0.42f);
                }
            }
        }
    }

    private static int sx(int q) {
        return q < 2 ? 1 : -1;
    }

    private static int sz(int q) {
        return q == 0 || q == 3 ? 1 : -1;
    }

    private static int quadrant(float x, float z) {
        if (x >= 0) return z >= 0 ? 0 : 1;
        return z < 0 ? 2 : 3;
    }

    private int strike(int k) {
        return stage.warn() + k * slot + TUMBLE + tell;
    }

    private void settle(int k) {
        for (int q = 0; q < 4; q++) {
            if (q == second[k]) continue;
            float from = q * (float) Math.PI / 2, to = from + (float) Math.PI / 2;
            plan(strike(k), strike(k) + 3, new Hit.Sector(0, 0, 0, 20, from, to, 0, 3));
        }
    }

    @Override
    protected void play(int t, Frame f) {
        if (t == 4) f.notice("Stand on the colour the die shows!", 0xFFE66D);
        int k = t < stage.warn() ? 0 : Math.min(rolls - 1, (t - stage.warn()) / slot);
        int d = t - stage.warn() - k * slot;
        if (t == strike(k) - late) settle(k);
        for (int q = 0; q < 4; q++) {
            boolean bang = t >= strike(k) && t < strike(k) + 5 && q != second[k];
            f.bone(mats[q]).at(0, -0.4f * (1 - smooth(t / 10f)) + (bang ? 0.25f : 0), 0);
        }

        boolean tumbling = t >= stage.warn() && d < TUMBLE;
        boolean tipped = t >= strike(k) - late && second[k] != first[k];
        int shown = tumbling || t < stage.warn() ? (t / 2) % 4 : tipped ? second[k] : first[k];
        float y = 5 + sin(t * 0.15) * 0.15f;
        double spin = 0, roll = 0;
        if (tumbling) {
            y = 5 + sin(Math.PI * d / TUMBLE) * 1.5f;
            spin = d * 0.9;
            roll = d * 0.7;
        } else if (tipped && t - (strike(k) - late) < 6) {
            roll = (6 - (t - (strike(k) - late))) * 0.26;
        }
        for (int q = 0; q < 4; q++) {
            Frame.State die = f.bone(dice[q]).hide();
            if (q != shown) continue;
            die.visible = true;
            die.at(0, y - 4 * (1 - smooth(t / 14f)), 0).rotY(Math.PI / 4 + spin).rotX(roll);
        }
        if (t >= stage.warn() && d < TUMBLE && d % 3 == 0) f.sound("block.wood.hit", 0, 5, 0, 4f, 1.4f);
        if (t >= stage.warn() && d == TUMBLE) {
            f.notice(NAME[first[k]] + "!", TINT[first[k]]);
            f.sound("block.note_block.pling", 0, 4, 0, 4f, 1.0f + first[k] * 0.2f);
        }
        if (second[k] != first[k] && t == strike(k) - late) {
            f.notice("...oh! " + NAME[second[k]] + "!", TINT[second[k]]);
            f.sound("block.wood.fall", 0, 5, 0, 4f, 0.7f);
            f.sound("entity.witch.celebrate", 0, 5, 0, 3f, 1.6f);
        }
        if (t >= stage.warn() && d >= TUMBLE && t < strike(k)) {
            if (t % 3 == 0) f.dust(TINT[shown], 0, 3.2f, 0, 20, 0.8f, 1.6f);
            int left = strike(k) - t;
            if (left % 6 == 0) f.sound("block.note_block.hat", 0, 3, 0, 4f, 1.8f - left / (float) tell);
        }
        if (t == strike(k)) {
            f.sound("entity.generic.explode", 0, 1, 0, 3f, 1.5f);
            float out = yard() * 0.45f;
            for (int q = 0; q < 4; q++) {
                if (q == second[k]) continue;
                float cx = sx(q) * out, cz = sz(q) * out;
                f.particle("EXPLOSION", cx, 0.6f, cz, 6, out * 0.5f);
                FluffyShapes.confetti(f, cx, 1, cz, out * 0.6f, 6);
            }
        }
    }

    @Override
    public Coach coach(int t, Actor me) {
        int k = Math.floorDiv(t - stage.warn(), slot);
        if (k < 0 || k >= rolls || t - stage.warn() - k * slot < TUMBLE || t > strike(k) + 3) return Coach.NONE;
        int q = t >= strike(k) - late ? second[k] : first[k];
        int x = sx(q), z = sz(q);
        float[] to = nearest(me, (px, pz) -> px * x >= 0.75f && pz * z >= 0.75f && Math.hypot(px, pz) <= yard() - 0.3f,
                14);
        return to == null ? Coach.NONE : Coach.run(to[0], to[1], "Onto " + NAME[q]);
    }
}
