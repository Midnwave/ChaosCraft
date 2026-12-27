package com.blockforge.chaoscraft.modes.fluffy.attacks.reflex;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.fluffy.attacks.dodge.FluffyShapes;

/**
 * A giant crayon scribbles a ring round you in hot wax, then colours it in. You cannot cross the line,
 * so get out through the part it has not drawn yet, before the circle closes.
 */
final class CrayonScribble extends Reflex {
    private static final int BITS = 24;
    private static final String[] WAX = {"red_concrete", "blue_concrete", "lime_concrete"};
    private static final int[] TINT = {0xFF3A3A, 0x3A6BFF, 0x55E04A};

    private Bone[] crayons, fills;
    private Bone[][] lines;
    private int loops, draw, slot;
    private float radius;
    private float[][] circles;

    @Override
    protected float yard() {
        return sized(8);
    }

    @Override
    protected void make() {
        loops = Math.round(stage.option("loops"));
        radius = stage.option("radius") * size;
        draw = Math.max(Math.max(28, beat(stage.option("draw-ticks"))), (int) Math.ceil((radius + 1.6f) / 0.2f) + 4);
        slot = draw + 24;
        end = stage.warn() + loops * slot + 8;
        circles = new float[loops][];
        crayons = new Bone[3];
        fills = new Bone[3];
        lines = new Bone[3][BITS];
        float bit = (float) (2 * Math.PI * radius / BITS) * 1.08f;
        for (int c = 0; c < 3; c++) {
            crayons[c] = bone();
            FluffyShapes.add(crayons[c], WAX[c], 0, 2.0f, 0, 0.85f, 3.0f, 0.85f);
            FluffyShapes.add(crayons[c], "white_concrete", 0, 2.0f, 0, 0.9f, 1.8f, 0.9f);
            FluffyShapes.add(crayons[c], WAX[c], 0, 2.0f, 0.44f, 0.55f, 1.0f, 0.05f);
            FluffyShapes.add(crayons[c], WAX[c], 0, 0.38f, 0, 0.6f, 0.3f, 0.6f);
            FluffyShapes.add(crayons[c], WAX[c], 0, 0.12f, 0, 0.3f, 0.26f, 0.3f);
            FluffyShapes.add(crayons[c], WAX[c], 0, 3.62f, 0, 0.85f, 0.25f, 0.85f);
            for (int i = 0; i < BITS; i++) {
                lines[c][i] = bone();
                FluffyShapes.add(lines[c][i], WAX[c], 0, 0.14f, 0, bit, 0.28f, 0.5f);
                FluffyShapes.add(lines[c][i], WAX[c], (i % 2 == 0 ? 0.15f : -0.15f), 0.65f, 0, 0.12f, 1.0f, 0.12f);
            }
            fills[c] = bone();
            FluffyShapes.disc(fills[c], WAX[c], 0, 0, 0, 1, 0.1f);
        }
    }

    private int lockAt(int k) {
        return stage.warn() + k * slot;
    }

    private void lock(int k) {
        float[] c = aim(stage.target, 1.0f);
        float way = stage.random.nextBoolean() ? 1 : -1;
        float a0 = Math.hypot(c[0], c[1]) > 1 ? heading(-c[0], -c[1]) + way * 0.5f
                : stage.random.nextFloat() * (float) Math.PI * 2;
        circles[k] = new float[]{c[0], c[1], a0, way};
        int from = lockAt(k);
        plan(from + 4, from + draw + 3, t -> {
            float sweep = way * sweep(t - from);
            return new Hit.Sector(c[0], c[1], radius - 0.25f, radius + 0.25f, a0, a0 + sweep, 0, 3);
        });
        plan(from + draw + 3, from + draw + 6, new Hit.Circle(c[0], c[1], radius - 0.3f, 0, 3));
    }

    /** How much of the ring is drawn, in radians. */
    private float sweep(int since) {
        return (float) (Math.PI * 2) * clamp01(since / (float) draw);
    }

    @Override
    protected void play(int t, Frame f) {
        if (t == 4) f.notice("Don't let the crayon close you in!", 0xFF6B6B);
        int k = t < stage.warn() ? -1 : Math.min(loops - 1, (t - stage.warn()) / slot);
        if (k >= 0 && t == lockAt(k)) lock(k);
        for (int c = 0; c < 3; c++) {
            boolean mine = k >= 0 && k % 3 == c && circles[k] != null;
            Frame.State crayon = f.bone(crayons[c]).hide();
            Frame.State fill = f.bone(fills[c]).hide();
            if (!mine) {
                for (int i = 0; i < BITS; i++) f.bone(lines[c][i]).hide();
                continue;
            }
            float[] o = circles[k];
            int d = t - lockAt(k);
            float sweep = sweep(d);
            float now = o[2] + o[3] * sweep;
            float fade = smooth((d - draw - 9) / 8f);
            for (int i = 0; i < BITS; i++) {
                float a = o[2] + o[3] * (float) (Math.PI * 2) * (i + 0.5f) / BITS;
                Frame.State line = f.bone(lines[c][i]);
                line.at(o[0] + sin(a) * radius, -1.5f * fade, o[1] + cos(a) * radius).rotY(a);
                line.hide().visible = sweep >= (float) (Math.PI * 2) * (i + 0.5f) / BITS && fade < 1;
            }
            float tipX = o[0] + sin(now) * radius, tipZ = o[1] + cos(now) * radius;
            float lift = d < draw ? 0 : (d - draw) * 0.6f;
            crayon.visible = d < draw + 14;
            crayon.at(tipX, d < 5 ? 5 - d : lift, tipZ).rotY(now + o[3] * Math.PI / 2).rotX(0.32 * o[3] * o[3]);
            if (d == 0) f.sound("item.book.page_turn", o[0], 1, o[1], 4f, 1.4f);
            if (d < draw) {
                if (d % 4 == 0) f.sound("entity.sheep.shear", tipX, 0.5f, tipZ, 2.5f, 1.4f + d / (float) draw * 0.6f);
                f.dust(TINT[c], tipX, 0.3f, tipZ, 8, 0.25f, 1.5f);
                if (t % 4 == 0) {
                    // What is still to draw, dotted
                    for (float a = sweep + 0.3f; a < Math.PI * 2; a += 0.3f) {
                        float at = o[2] + o[3] * a;
                        f.dust(TINT[c], o[0] + sin(at) * radius, 0.15f, o[1] + cos(at) * radius, 1, 0, 0.9f);
                    }
                }
                if (d == draw / 2) f.notice("Halfway round!", TINT[c]);
            }
            if (d >= draw && d < draw + 12) {
                fill.visible = true;
                float grow = clamp01((d - draw + 1) / 3f);
                fill.at(o[0], 0.08f, o[1]).scale(radius * grow, d >= draw + 3 && d < draw + 6 ? 6 : 1, radius * grow);
            }
            if (d == draw + 3) {
                f.sound("entity.generic.explode", o[0], 1, o[1], 2f, 1.6f);
                f.sound("block.slime_block.break", o[0], 1, o[1], 4f, 0.7f);
                f.dust(TINT[c], o[0], 1, o[1], 120, radius * 0.6f, 2.0f);
                FluffyShapes.confetti(f, o[0], 1.2f, o[1], radius * 0.5f, 6);
            }
        }
    }

    @Override
    public Coach coach(int t, Actor me) {
        int k = Math.floorDiv(t - stage.warn(), slot);
        if (k < 0 || k >= loops || circles[k] == null) return Coach.NONE;
        float[] o = circles[k];
        if (t - lockAt(k) > draw + 6) return Coach.NONE;
        if (me.distanceXZ(o[0], o[1]) >= radius + 0.9f) return Coach.NONE;
        float a = o[2] - o[3] * 0.45f;
        float[] to = inside(o[0] + sin(a) * (radius + 1.4f), o[1] + cos(a) * (radius + 1.4f), 0.2f);
        return Coach.run(to[0], to[1], "Out through the gap");
    }
}
