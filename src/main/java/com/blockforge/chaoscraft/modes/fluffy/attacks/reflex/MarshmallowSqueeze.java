package com.blockforge.chaoscraft.modes.fluffy.attacks.reflex;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.fluffy.attacks.dodge.FluffyShapes;

/**
 * Two walls of marshmallow close in from both sides while a teddy sits across one end. There is exactly
 * one way out: run for the open end before the middle shuts.
 */
final class MarshmallowSqueeze extends Reflex {
    private static final float START = 2.6f, THICK = 1.3f;
    private static final int SETTLE = 10;

    private Bone left, right, teddy;
    private int squeezes, close, slot;
    private float half;
    private float[][] where;

    @Override
    protected float yard() {
        return sized(8);
    }

    @Override
    protected void make() {
        squeezes = Math.round(stage.option("squeezes"));
        close = Math.max(24, beat(stage.option("close-ticks")));
        half = stage.option("length") * Math.min(1.25f, size);
        slot = SETTLE + close + 18;
        end = stage.warn() + squeezes * slot + 8;
        where = new float[squeezes][];
        left = wall(-1);
        right = wall(1);
        teddy = bone();
        float wide = 2 * (START + THICK);
        FluffyShapes.add(teddy, "brown_wool", 0, 0.7f, -0.2f, wide, 1.4f, 1.3f);
        FluffyShapes.teddyHead(teddy, 2.3f, 1.2f, "brown_wool", "white_terracotta");
        for (int s = -1; s <= 1; s += 2) {
            FluffyShapes.ball(teddy, "brown_wool", s * (wide / 2 - 0.5f), 0.8f, 0.5f, 0.75f);
            FluffyShapes.add(teddy, "white_terracotta", s * (wide / 2 - 0.5f), 0.8f, 1.25f, 0.6f, 0.6f, 0.15f);
        }
    }

    private Bone wall(int side) {
        Bone wall = bone();
        int puffs = Math.max(3, Math.round(half * 2 / 1.4f));
        float each = half * 2 / puffs;
        for (int i = 0; i < puffs; i++) {
            float z = -half + each * (i + 0.5f);
            String body = i % 2 == 0 ? "white_wool" : "pink_wool";
            FluffyShapes.add(wall, body, side * THICK / 2, 0.75f, z, THICK, 1.5f, each * 0.94f);
            FluffyShapes.add(wall, body, side * THICK / 2, 1.65f, z, THICK * 0.75f, 0.35f, each * 0.7f);
            FluffyShapes.add(wall, "black_concrete", side * -0.02f, 1.05f, z - each * 0.18f, 0.06f, 0.2f, 0.14f);
            FluffyShapes.add(wall, "black_concrete", side * -0.02f, 1.05f, z + each * 0.18f, 0.06f, 0.2f, 0.14f);
        }
        return wall;
    }

    private int lockAt(int k) {
        return stage.warn() + k * slot;
    }

    /** How far each wall is from the middle line, this many ticks after it started closing. */
    private float width(int since) {
        float p = clamp01(since / (float) close);
        return START * (1 - p * p);
    }

    private void lock(int k) {
        float[] c = aim(stage.target, 2.0f);
        float way = Math.hypot(c[0], c[1]) > 1.5f ? heading(-c[0], -c[1])
                : stage.random.nextFloat() * (float) Math.PI * 2;
        where[k] = new float[]{c[0], c[1], way};
        int from = lockAt(k) + SETTLE;
        for (int side = -1; side <= 1; side += 2) {
            int s = side;
            plan(from, from + close + 5, t -> {
                float[] at = turned(c[0], c[1], way, s * (width(t - from) + THICK / 2), 0);
                return new Hit.Rect(at[0], at[1], THICK / 2, half, way, 0, 3);
            });
        }
        float[] back = turned(c[0], c[1], way, 0, -(half + 1));
        plan(from, from + close + 5, new Hit.Rect(back[0], back[1], START + THICK, 0.8f, way, 0, 3));
    }

    @Override
    protected void play(int t, Frame f) {
        if (t == 4) f.notice("Marshmallow squeeze! Out of the open end!", 0xFFC1E3);
        int k = (t - stage.warn()) / slot;
        if (t < stage.warn() || k >= squeezes) {
            f.bone(left).hide();
            f.bone(right).hide();
            f.bone(teddy).hide();
            return;
        }
        if (t == lockAt(k)) lock(k);
        float[] w = where[k];
        if (w == null) return;
        int d = t - lockAt(k), since = d - SETTLE;
        float y = d < SETTLE ? 4 * (1 - smooth(d / (float) SETTLE))
                : since > close + 6 ? (since - close - 6) * 0.45f : 0;
        float wide = since > close + 6 ? width(close) + (since - close - 6) * 0.3f : width(since);
        float shake = since > 0 && since < close ? sin(t * 1.9) * 0.04f : 0;
        for (int s = -1; s <= 1; s += 2) {
            float[] at = turned(w[0], w[1], w[2], s * wide + shake, 0);
            f.bone(s < 0 ? left : right).at(at[0], y, at[1]).rotY(w[2]).hide().visible = since < close + 12;
        }
        float[] back = turned(w[0], w[1], w[2], 0, -(half + 1));
        f.bone(teddy).at(back[0], y, back[1]).rotY(w[2]).rotZ(shake).hide().visible = since < close + 12;

        if (d == 0) {
            f.sound("block.wool.place", w[0], 1, w[1], 4f, 0.6f);
            f.sound("entity.panda.pre_sneeze", back[0], 2, back[1], 4f, 0.8f);
        }
        if (d == SETTLE) {
            f.notice("SQUEEZE!", 0xFF4FA0);
            f.sound("block.piston.extend", w[0], 1, w[1], 3f, 0.6f);
        }
        if (since < 0 && t % 3 == 0) {
            // Where the walls will meet, and the way out
            for (int i = 0; i <= 10; i++) {
                float v = lerp(-half, half + 1.6f, i / 10f);
                float[] dot = turned(w[0], w[1], w[2], 0, v);
                f.dust(v > half ? 0x50FF70 : 0xFF3050, dot[0], 0.15f, dot[1], 2, 0.1f, 1.8f);
            }
        }
        if (since > 0 && since < close && since % Math.max(3, (int) ((close - since) / 4f)) == 0) {
            f.sound("block.slime_block.step", w[0], 1, w[1], 4f, 0.6f + since / (float) close);
        }
        if (since == close) {
            f.sound("entity.slime.squish", w[0], 1, w[1], 4f, 0.6f);
            f.sound("block.wool.break", w[0], 1, w[1], 4f, 0.5f);
            for (int i = 0; i < 6; i++) {
                float[] dot = turned(w[0], w[1], w[2], 0, lerp(-half, half, i / 5f));
                f.particle("CLOUD", dot[0], 1.4f, dot[1], 14, 0.5f);
            }
        }
    }

    @Override
    public Coach coach(int t, Actor me) {
        int k = Math.floorDiv(t - stage.warn(), slot);
        if (k < 0 || k >= squeezes || where[k] == null) return Coach.NONE;
        float[] w = where[k];
        if (t - lockAt(k) > SETTLE + close + 8) return Coach.NONE;
        float dx = me.pos.x - w[0], dz = me.pos.z - w[1];
        float across = dx * cos(w[2]) - dz * sin(w[2]);
        if (Math.abs(across) > START + THICK + 0.4f) return Coach.NONE;
        float[] out = turned(w[0], w[1], w[2], 0, half + 1.4f);
        float[] to = inside(out[0], out[1], 0.2f);
        return Coach.run(to[0], to[1], "Out of the open end");
    }
}
