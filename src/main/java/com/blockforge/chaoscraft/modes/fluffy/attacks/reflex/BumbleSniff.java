package com.blockforge.chaoscraft.modes.fluffy.attacks.reflex;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.fluffy.attacks.dodge.FluffyShapes;

/**
 * A giant bumblebee buzzes round your head. When it stops to sniff, do not move a muscle, however close
 * the sting comes. The moment it pulls back, the spot you are on is taken: step off it.
 */
final class BumbleSniff extends Reflex {
    private static final int APPROACH = 18;

    private Bone bee, sting, wingL, wingR;
    private int sniffs, freeze, strike, slot;
    private float wide;
    private float[][] marks;
    private float x, z;

    @Override
    protected float yard() {
        return sized(6);
    }

    @Override
    protected void make() {
        sniffs = Math.round(stage.option("sniffs"));
        freeze = Math.max(20, beat(stage.option("freeze-ticks")));
        strike = Math.max(13, beat(15));
        wide = stage.option("sting") * size;
        slot = APPROACH + freeze + strike + 14;
        end = stage.warn() + sniffs * slot + 8;
        for (int k = 0; k < sniffs; k++) {
            int from = stage.warn() + k * slot + APPROACH;
            dangers.add(from, from + freeze, new Hit.Motion(0, 0, yard() + 2));
        }
        marks = new float[sniffs][];
        x = 0;
        z = -yard();

        bee = bone();
        for (int i = 0; i < 5; i++) {
            String wool = i % 2 == 0 ? "yellow_wool" : "black_wool";
            float wideness = i == 0 || i == 4 ? 1.3f : 1.7f;
            FluffyShapes.add(bee, wool, 0, 0, -1.1f + i * 0.5f, wideness, wideness, 0.5f);
        }
        FluffyShapes.add(bee, "black_wool", 0, 0.05f, 1.6f, 1.2f, 1.2f, 0.6f);
        for (int s = -1; s <= 1; s += 2) {
            FluffyShapes.add(bee, "white_concrete", s * 0.32f, 0.2f, 1.93f, 0.34f, 0.42f, 0.12f);
            FluffyShapes.add(bee, "blue_concrete", s * 0.32f, 0.16f, 2.0f, 0.16f, 0.2f, 0.06f);
            FluffyShapes.add(bee, "black_concrete", s * 0.3f, 0.85f, 1.75f, 0.1f, 0.5f, 0.1f);
            FluffyShapes.add(bee, "yellow_concrete", s * 0.3f, 1.15f, 1.75f, 0.22f, 0.22f, 0.22f);
        }
        FluffyShapes.add(bee, "pink_concrete", 0, -0.28f, 1.92f, 0.3f, 0.12f, 0.08f);
        sting = bone();
        FluffyShapes.add(sting, "iron_block", 0, -0.3f, 0, 0.35f, 0.6f, 0.35f);
        FluffyShapes.add(sting, "iron_block", 0, -0.75f, 0, 0.18f, 0.4f, 0.18f);
        wingL = wing(-1);
        wingR = wing(1);
    }

    private Bone wing(int side) {
        Bone wing = bone();
        FluffyShapes.add(wing, "white_stained_glass", side * 0.95f, 0, -0.1f, 1.9f, 0.08f, 1.1f);
        FluffyShapes.add(wing, "light_blue_stained_glass", side * 1.1f, 0.06f, -0.55f, 1.3f, 0.05f, 0.6f);
        return wing;
    }

    @Override
    protected void play(int t, Frame f) {
        if (t == 4) f.notice("When the bee sniffs, DON'T MOVE. When it pulls back, step away", 0xFFE66D);
        int k = Math.max(0, Math.min(sniffs - 1, (t - stage.warn()) / slot));
        int d = t - stage.warn() - k * slot;
        float[] prey = aim(stage.target, 0.4f);
        float y = 3.4f, shake = 0, tail = 0;
        if (t < stage.warn() || d < APPROACH) {
            // Buzzing in, closer and closer
            float p = t < stage.warn() ? t / (float) stage.warn() : d / (float) APPROACH;
            double a = t * 0.16;
            float wantX = prey[0] + sin(a) * (3.5f - 2.2f * p), wantZ = prey[1] + cos(a) * (3.5f - 2.2f * p);
            x = lerp(x, wantX, 0.3f);
            z = lerp(z, wantZ, 0.3f);
            y = 3.4f + sin(t * 0.4) * 0.3f;
            if (t % 5 == 0) f.sound("entity.bee.loop", x, y, z, 3f, 1.1f);
        } else if (d < APPROACH + freeze) {
            int s = d - APPROACH;
            x = lerp(x, prey[0], 0.12f);
            z = lerp(z, prey[1] + 0.01f, 0.12f);
            y = 2.9f + sin(t * 0.25) * 0.1f;
            if (s == 0) {
                f.notice("SNIFF... freeze!", 0xFF5050);
                f.sound("entity.bee.pollinate", x, y, z, 4f, 0.6f);
                f.sound("block.note_block.bell", x, y, z, 4f, 0.5f);
            }
            // Sniffing, and pretending to strike
            if (s % 9 == 4) f.sound("entity.fox.sniff", x, y, z, 4f, 1.3f);
            if (s % 17 > 11) y -= sin(Math.PI * (s % 17 - 11) / 6f) * 0.9f;
            if (t % 3 == 0) ring(f, 0xFF3030, 0, 0.2f, 0, 2.2f, 22);
        } else {
            int s = d - APPROACH - freeze;
            if (s == 0) {
                float[] at = aim(stage.target, 0.2f);
                marks[k] = at;
                plan(t + strike, t + strike + 3, new Hit.Circle(at[0], at[1], wide, 0, 3));
                f.notice("MOVE!", 0x70FF70);
                f.sound("entity.bee.loop_aggressive", at[0], 3, at[1], 4f, 1.4f);
            }
            float[] at = marks[k] == null ? prey : marks[k];
            if (s < strike) {
                x = lerp(x, at[0], 0.4f);
                z = lerp(z, at[1], 0.4f);
                y = lerp(3.0f, 5.4f, smooth(s / (strike * 0.6f)));
                shake = sin(t * 2.6) * 0.12f;
                if (s > strike - 4) y = lerp(5.4f, 1.3f, (s - strike + 4) / 4f);
                tail = 0.5f;
                mark(t, f, 0xFFD21F, new Hit.Circle(at[0], at[1], wide, 0, 3));
            } else {
                x = at[0];
                z = at[1];
                int after = s - strike;
                y = after < 4 ? 1.3f : lerp(1.3f, 3.4f, smooth((after - 4) / 10f));
                tail = after < 4 ? 1.2f : 0.3f;
                if (after == 0) {
                    f.sound("entity.bee.sting", x, 0.5f, z, 4f, 0.7f);
                    f.sound("block.anvil.land", x, 0.5f, z, 1.2f, 1.8f);
                    f.particle("CRIT", x, 0.4f, z, 40, wide * 0.5f);
                    f.dust(0xFFC400, x, 0.3f, z, 40, wide * 0.5f, 1.6f);
                }
            }
        }
        float yaw = heading(prey[0] - x, prey[1] - z);
        float ry = y * smooth(t / 14f) + 6 * (1 - smooth(t / 14f));
        float[] body = turned(x, z, yaw, shake, 0);
        f.bone(bee).at(body[0], ry, body[1]).rotY(yaw).rotX(tail * 0.4);
        float[] back = turned(body[0], body[1], yaw, 0, -0.4f);
        f.bone(sting).at(back[0], ry - 0.7f, back[1]).rotY(yaw).rotX(-0.3).scale(1 + tail * 0.4f);
        double flap = sin(t * 2.2) * 0.55;
        float[] l = turned(body[0], body[1], yaw, -0.6f, 0), r = turned(body[0], body[1], yaw, 0.6f, 0);
        f.bone(wingL).at(l[0], ry + 0.85f, l[1]).rotY(yaw).rotZ(-flap);
        f.bone(wingR).at(r[0], ry + 0.85f, r[1]).rotY(yaw).rotZ(flap);
        f.dust(0x000000, x, 0.05f, z, 4, 0.5f, 0.9f);
    }
}
