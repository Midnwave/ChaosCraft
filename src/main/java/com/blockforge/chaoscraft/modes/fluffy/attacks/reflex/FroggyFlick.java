package com.blockforge.chaoscraft.modes.fluffy.attacks.reflex;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.fluffy.attacks.dodge.FluffyShapes;

/**
 * A fat frog hops round the yard and lashes its tongue, and its throat says how: green and flat for a
 * low sweep to hop, orange and reared up for a high sweep to duck, pink cheeks for a straight shot.
 */
final class FroggyFlick extends Reflex {
    private static final int LOW = 0, HIGH = 1, SHOT = 2;

    private Bone frog, tongue, tip;
    private Bone[] sacs;
    private int lashes, hop, puff, sweep, slot, lock;
    private float wide;
    private int[] kind;
    private float[] perches, ways;
    private float[][] shots;

    @Override
    protected float yard() {
        return sized(5.5f);
    }

    @Override
    protected void make() {
        lashes = Math.round(stage.option("lashes"));
        wide = stage.option("tongue") * size;
        hop = Math.max(8, beat(10));
        puff = Math.max(17, beat(stage.option("puff")));
        sweep = Math.max(6, beat(8));
        lock = Math.min(puff, Math.max(13, beat(15)));
        slot = hop + puff + sweep + 9;
        end = stage.warn() + lashes * slot + 12;
        kind = new int[lashes];
        perches = new float[lashes];
        ways = new float[lashes];
        shots = new float[lashes][];
        int[] bag = {LOW, HIGH, SHOT};
        for (int k = 0; k < lashes; k++) {
            if (k % 3 == 0) {
                for (int i = 2; i > 0; i--) {
                    int j = stage.random.nextInt(i + 1), swap = bag[i];
                    bag[i] = bag[j];
                    bag[j] = swap;
                }
            }
            kind[k] = bag[k % 3];
            perches[k] = k == 0 ? stage.random.nextFloat() - 0.5f
                    : perches[k - 1] + (stage.random.nextBoolean() ? 1 : -1) * (1.1f + 1.6f * stage.random.nextFloat());
            ways[k] = stage.random.nextBoolean() ? 1 : -1;
            if (kind[k] == SHOT) continue;
            float[] at = perch(k);
            float middle = heading(-at[0], -at[1]);
            float step = (float) Math.toRadians(116) / sweep * ways[k];
            float half = Math.abs(step) * 0.7f;
            float low = kind[k] == LOW ? 0 : 1.55f, high = kind[k] == LOW ? 0.55f : 2.5f;
            for (int j = 0; j < sweep; j++) {
                float a = middle - step * sweep / 2 + step * (j + 0.5f);
                dangers.add(lashAt(k) + j, lashAt(k) + j + 1,
                        new Hit.Sector(at[0], at[1], 0, 2 * yard() + 4, a - half, a + half, low, high));
            }
        }

        frog = bone();
        FluffyShapes.add(frog, "lime_concrete", 0, 0.95f, -0.1f, 2.3f, 1.3f, 2.1f);
        FluffyShapes.add(frog, "lime_wool", 0, 1.65f, -0.2f, 1.8f, 0.45f, 1.6f);
        FluffyShapes.add(frog, "yellow_wool", 0, 0.7f, 0.98f, 1.5f, 0.7f, 0.15f);
        FluffyShapes.add(frog, "red_terracotta", 0, 1.22f, 0.98f, 1.9f, 0.1f, 0.14f);
        for (int side = -1; side <= 1; side += 2) {
            FluffyShapes.add(frog, "green_concrete", side * 1.35f, 0.5f, -0.4f, 0.6f, 0.9f, 1.3f);
            FluffyShapes.add(frog, "lime_concrete", side * 1.45f, 0.14f, 0.45f, 0.75f, 0.28f, 1.0f);
            FluffyShapes.add(frog, "green_concrete", side * 0.85f, 0.35f, 1.05f, 0.34f, 0.7f, 0.34f);
            FluffyShapes.ball(frog, "white_concrete", side * 0.66f, 2.05f, 0.5f, 0.42f);
            FluffyShapes.add(frog, "black_concrete", side * 0.66f, 2.1f, 0.93f, 0.26f, 0.3f, 0.1f);
        }
        sacs = new Bone[]{bone(), bone(), bone()};
        FluffyShapes.ball(sacs[LOW], "emerald_block", 0, 0.55f, 1.15f, 0.55f);
        FluffyShapes.ball(sacs[HIGH], "orange_wool", 0, 0.8f, 1.15f, 0.6f);
        for (int side = -1; side <= 1; side += 2) {
            FluffyShapes.ball(sacs[SHOT], "pink_wool", side * 1.15f, 0.95f, 0.85f, 0.5f);
        }
        tongue = bone();
        FluffyShapes.add(tongue, "pink_concrete", 0, 0, 0.5f, 0.5f, 0.3f, 1);
        tip = bone();
        FluffyShapes.ball(tip, "pink_wool", 0, 0, 0, 0.4f);
    }

    private float[] perch(int k) {
        float far = yard() + 1.7f;
        return new float[]{sin(perches[k]) * far, cos(perches[k]) * far};
    }

    private int lashAt(int k) {
        return stage.warn() + k * slot + hop + puff;
    }

    @Override
    protected void play(int t, Frame f) {
        if (t == 4) f.notice("Green: hop. Orange: duck. Pink cheeks: step aside!", 0x8CFF66);
        int k = Math.max(0, Math.min(lashes - 1, (t - stage.warn()) / slot));
        int d = t - stage.warn() - k * slot;
        int strike = lashAt(k);
        float[] at = perch(k);

        if (kind[k] == SHOT && t == strike - lock) {
            float[] prey = aim(stage.target, 0.2f);
            float[] mouth = turned(at[0], at[1], heading(prey[0] - at[0], prey[1] - at[1]), 0, 1.1f);
            float way = heading(prey[0] - mouth[0], prey[1] - mouth[1]);
            float[] far = turned(mouth[0], mouth[1], way, 0, 2 * yard() + 3);
            shots[k] = new float[]{mouth[0], mouth[1], far[0], far[1]};
            plan(strike, strike + 3, new Hit.Lane(mouth[0], mouth[1], far[0], far[1], wide, 0, 3));
        }

        float x = at[0], z = at[1], y = 0;
        float yaw = heading(-x, -z);
        if (d >= 0 && d < hop && k > 0) {
            float[] before = perch(k - 1);
            float p = smooth(d / (float) hop);
            x = lerp(before[0], at[0], p);
            z = lerp(before[1], at[1], p);
            y = sin(Math.PI * p) * 2.6f;
            yaw = heading(-x, -z);
            if (d == 0) f.sound("entity.frog.long_jump", x, 1, z, 3f, 1f);
            if (d == hop - 1) f.particle("POOF", x, 0.3f, z, 12, 0.8f);
        }
        if (t < stage.warn()) y = -3 * (1 - smooth(t / 16f));
        boolean telling = t >= stage.warn() && d >= hop && t < strike + sweep;
        float[] shot = kind[k] == SHOT ? shots[k] : null;
        if (shot != null) yaw = heading(shot[2] - at[0], shot[3] - at[1]);

        Frame.State body = f.bone(frog).at(x, y, z).rotY(yaw);
        if (telling && kind[k] == LOW) body.scale(1.15f, 0.66f, 1.1f);
        if (telling && kind[k] == HIGH) body.at(x, y + 0.7f, z).rotX(-0.45);
        float swell = telling ? 0.6f + 0.55f * smooth((d - hop) / (float) puff) + 0.06f * sin(t * 1.2) : 0;
        for (int i = 0; i < 3; i++) {
            Frame.State sac = f.bone(sacs[i]);
            if (!telling || i != kind[k]) {
                sac.hide();
                continue;
            }
            sac.at(x, y + (kind[k] == HIGH ? 0.7f : 0), z).rotY(yaw).scale(1, swell, 1);
        }
        if (t >= stage.warn() && d == hop) {
            float pitch = kind[k] == LOW ? 0.6f : kind[k] == HIGH ? 1.6f : 1.05f;
            f.sound("entity.frog.ambient", x, 1, z, 4f, pitch);
            f.sound(kind[k] == LOW ? "block.note_block.bass" : kind[k] == HIGH ? "block.note_block.bell"
                    : "block.note_block.pling", x, 1, z, 3f, pitch);
        }
        if (telling && t % 3 == 0 && t < strike) {
            int colour = kind[k] == LOW ? 0x52FF3A : kind[k] == HIGH ? 0xFF9A1F : 0xFF5FB0;
            float height = kind[k] == LOW ? 0.25f : kind[k] == HIGH ? 2.1f : 1f;
            ring(f, colour, x, height, z, 1.9f, 10);
        }

        Frame.State lick = f.bone(tongue), end = f.bone(tip);
        int j = t - strike;
        if (j >= 0 && j < sweep && kind[k] != SHOT) {
            float step = (float) Math.toRadians(116) / sweep * ways[k];
            float a = heading(-at[0], -at[1]) - step * sweep / 2 + step * (j + 0.5f);
            float height = kind[k] == LOW ? 0.28f : 1.95f;
            float[] mouth = turned(at[0], at[1], a, 0, 1.2f);
            float[] far = turned(at[0], at[1], a, 0, 2 * yard() + 2);
            stretch(lick, mouth[0], height, mouth[1], far[0], height, far[1]);
            end.at(far[0], height, far[1]);
            f.particle("CRIT", (mouth[0] + far[0]) / 2, height, (mouth[1] + far[1]) / 2, 8, 1.2f);
            if (j == 0) f.sound("entity.frog.tongue", at[0], 1, at[1], 4f, kind[k] == LOW ? 0.7f : 1.4f);
        } else if (j >= 0 && j < 5 && shot != null) {
            float out = j < 3 ? 1 : (5 - j) / 3f;
            float ex = lerp(shot[0], shot[2], out), ez = lerp(shot[1], shot[3], out);
            stretch(lick, shot[0], 1.0f, shot[1], ex, 1.0f, ez);
            end.at(ex, 1.0f, ez);
            if (j == 0) {
                f.sound("entity.frog.tongue", at[0], 1, at[1], 4f, 1f);
                f.sound("entity.slime.attack", at[0], 1, at[1], 3f, 1.2f);
            }
        } else {
            lick.hide();
            end.hide();
        }
        if (shot != null && t < strike) {
            mark(t, f, 0xFF5FB0, new Hit.Lane(shot[0], shot[1], shot[2], shot[3], wide, 0, 3));
        }
    }
}
