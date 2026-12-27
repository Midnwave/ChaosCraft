package com.blockforge.chaoscraft.modes.fluffy.attacks.reflex;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.fluffy.attacks.dodge.FluffyShapes;

/**
 * The garden is the open pages of a giant bedtime story. A page lifts and slams: be on the other one. When
 * both lift, the book is snapping shut and only the spine is safe. Some pages only pretend.
 */
final class PopupBook extends Reflex {
    private Bone spine, right, left;
    private int slams, late;
    private int[] strike, tell, side;
    private boolean[] fib;
    private float[] turn;

    @Override
    protected float yard() {
        return sized(5.8f);
    }

    @Override
    protected void make() {
        slams = Math.round(stage.option("slams"));
        float warning = stage.option("tell-ticks");
        float tricks = stage.option("fib-percent") / 100;
        late = Math.max(16, beat(17));
        strike = new int[slams];
        tell = new int[slams];
        side = new int[slams];
        fib = new boolean[slams];
        turn = new float[slams];
        int at = stage.warn();
        float facing = stage.random.nextFloat() * (float) Math.PI;
        int last = stage.random.nextBoolean() ? 1 : -1;
        for (int k = 0; k < slams; k++) {
            tell[k] = Math.max(20, beat(warning - k));
            strike[k] = at + tell[k];
            at = strike[k] + 15;
            if (k > 0 && k % 3 == 0) facing += (float) Math.PI / 2;
            turn[k] = facing;
            if (k % 4 == 3) {
                side[k] = 0;
            } else {
                last = k == 0 || stage.random.nextFloat() < 0.75f ? -last : last;
                side[k] = last;
                fib[k] = k > 0 && stage.random.nextFloat() < tricks;
            }
        }
        end = at + 16;

        spine = bone();
        FluffyShapes.add(spine, "red_concrete", 0, 0.12f, 0, 0.9f, 0.22f, yard() * 2 + 1.4f);
        for (int i = -3; i <= 3; i++) {
            FluffyShapes.add(spine, "gold_block", 0, 0.26f, i * yard() / 3.5f, 0.5f, 0.1f, 0.25f);
        }
        right = page(1);
        left = page(-1);
    }

    /** When slam k is settled for good. Fibs flip here, and no floor outline comes before it for any slam. */
    private int settles(int k) {
        return strike[k] - Math.min(late, tell[k]);
    }

    private void slam(int k) {
        float yaw = turn[k];
        if (side[k] != 0) {
            float[] at = turned(0, 0, yaw, side[k] * 8, 0);
            dangers.add(strike[k], strike[k] + 3, new Hit.Rect(at[0], at[1], 8, 12, yaw, 0, 3));
            return;
        }
        for (int way = -1; way <= 1; way += 2) {
            float[] at = turned(0, 0, yaw, way * 9.1f, 0);
            dangers.add(strike[k], strike[k] + 3, new Hit.Rect(at[0], at[1], 8, 12, yaw, 0, 3));
        }
    }

    private Bone page(int way) {
        Bone b = bone();
        float wide = yard() + 1.4f, deep = yard() * 2 + 1;
        FluffyShapes.add(b, "red_terracotta", way * (wide / 2 + 0.35f), 0.02f, 0, wide, 0.08f, deep + 0.6f);
        FluffyShapes.add(b, "white_concrete", way * (wide / 2 + 0.25f), 0.1f, 0, wide - 0.3f, 0.1f, deep);
        // A picture on each page: a sunny garden on one, a starry night on the other
        float x = way * 3.8f;
        if (way > 0) {
            FluffyShapes.disc(b, "yellow_concrete", x + 1, 0.17f, -3, 1.2f, 0.04f);
            FluffyShapes.add(b, "lime_concrete", x, 0.17f, 3.5f, 6f, 0.04f, 2.5f);
            for (int i = 0; i < 5; i++) {
                FluffyShapes.disc(b, i % 2 == 0 ? "pink_concrete" : "orange_concrete", x - 2.4f + i * 1.2f, 0.2f,
                        3.1f + (i % 2) * 0.9f, 0.4f, 0.04f);
            }
        } else {
            FluffyShapes.add(b, "blue_concrete", x, 0.17f, -2, 6f, 0.04f, 6);
            FluffyShapes.disc(b, "quartz_block", x + 1.4f, 0.2f, -3.2f, 0.9f, 0.04f);
            for (int i = 0; i < 6; i++) {
                b.add(FluffyShapes.box("gold_block", x - 2.3f + i * 0.85f, 0.21f, -0.3f - (i % 3) * 1.4f, 0.3f, 0.04f,
                        0.3f).rotY(Math.PI / 4));
            }
        }
        for (int i = 0; i < 4; i++) {
            FluffyShapes.add(b, "light_gray_concrete", way * (wide / 2 + 0.25f), 0.16f, -deep / 2 + 0.6f + i * 0.5f,
                    wide - 2, 0.03f, 0.14f);
        }
        return b;
    }

    @Override
    protected void play(int t, Frame f) {
        if (t == 4) f.notice("Get off the page that lifts. Both lifting? Stand on the spine!", 0xFFE9B0);
        int k = 0;
        while (k < slams - 1 && t >= strike[k] + 10) k++;
        int from = strike[k] - tell[k];
        float yaw = turn[k];
        float before = k > 0 ? turn[k - 1] : yaw;
        float now = lerp(before, yaw, smooth((t - from) / 8f));
        for (int j = 0; j < slams; j++) {
            if (t != settles(j)) continue;
            slam(j);
            replan();
            if (!fib[j]) continue;
            f.sound("item.book.page_turn", 0, 2, 0, 4f, 0.6f);
            f.sound("block.note_block.pling", 0, 2, 0, 3f, 1.8f);
        }
        float rise = smooth(t / 16f);
        f.bone(spine).at(0, -1.2f * (1 - rise), 0).rotY(now);
        for (int way = -1; way <= 1; way += 2) {
            float lift = 0;
            boolean shows = side[k] == 0 || side[k] == way;
            if (fib[k] && t < settles(k)) shows = side[k] != way;
            int d = t - from;
            if (d >= 0 && t < strike[k] + 2) {
                if (shows) {
                    int since = fib[k] && t >= settles(k) ? t - settles(k) : d;
                    lift = 1.05f * smooth(since / 8f);
                    if (t >= strike[k] - 3) lift *= clamp01((strike[k] - t) / 3f);
                } else if (fib[k] && t >= settles(k)) {
                    lift = 1.05f * (1 - smooth((t - settles(k)) / 6f));
                }
            }
            f.bone(way > 0 ? right : left).at(0, -1.2f * (1 - rise), 0).rotY(now).rotZ(way * lift);
            if (lift > 0.4f && t % 4 == 0 && shows) {
                for (int i = 1; i < 6; i++) {
                    float[] at = turned(0, 0, yaw, way * i * 1.1f, (i % 2) * 2 - 1);
                    f.dust(0xFF4A4A, at[0], 0.3f, at[1], 3, 0.5f, 1.4f);
                }
            }
        }
        if (t == from) f.sound("item.book.page_turn", 0, 2, 0, 4f, 1.1f);
        if (t == strike[k]) {
            f.sound("item.book.put", 0, 0.5f, 0, 4f, 0.5f);
            f.sound("entity.generic.explode", 0, 0.5f, 0, 1.5f, 1.5f);
            for (int way = -1; way <= 1; way += 2) {
                if (side[k] != 0 && side[k] != way) continue;
                for (int i = 1; i < 6; i++) {
                    for (int v = -2; v <= 2; v++) {
                        float[] at = turned(0, 0, yaw, way * (i * 1.1f + 0.4f), v * 2.2f);
                        f.particle("POOF", at[0], 0.3f, at[1], 3, 0.5f);
                    }
                }
            }
        }
    }
}
