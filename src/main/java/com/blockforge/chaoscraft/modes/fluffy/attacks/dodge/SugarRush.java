package com.blockforge.chaoscraft.modes.fluffy.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

/**
 * A colossal jam roll thunders down a candy corridor. Run ahead of it: hop the liquorice, duck the
 * candy canes, weave round the jawbreakers. At the far end another one comes the other way.
 */
public class SugarRush extends DodgeScript {
    private static final float HALF_X = 3;
    private static final float HALF_Z = 13;
    private static final float ROLL = 2.6f;
    private static final float[] FIRST = {2.2f, 5.8f, 9.4f};
    private static final float[] SECOND = {8f, 4.6f, 1.2f, -2.2f, -5.6f, -9f};
    private static final int HURDLE = 0, BAR = 1, PAIR = 2, MIDDLE = 3;

    private Bone cake, walls, fence;
    private Bone[] first, second;
    private int[] kinds;
    private float speed;
    private int start, end0, start1, end1;

    @Override
    protected void build() {
        speed = Math.max(0.11f, Math.min(0.165f, 0.14f * stage.speed()));
        start = stage.warn();
        end0 = start + Math.round((9.5f + 12.5f) / speed);
        start1 = end0 + 36;
        end1 = start1 + Math.round((19 + 9.5f) / speed);
        cake = bone();
        float width = HALF_X * 2 + 0.6f;
        for (int i = 0; i < 16; i++) {
            double a = i * Math.PI / 8;
            float y = (float) Math.sin(a) * (ROLL - 0.25f), z = (float) Math.cos(a) * (ROLL - 0.25f);
            cake.add(FluffyShapes.box(i % 2 == 0 ? "orange_terracotta" : "yellow_terracotta", 0, y, z, width, 0.5f, 1.05f)
                    .rotX(Math.PI / 2 - a));
        }
        for (int side = -1; side <= 1; side += 2) {
            float x = side * (width / 2 + 0.05f);
            for (int i = 0; i < 26; i++) {
                double a = i * 0.55;
                float r = 0.2f + i * 0.088f;
                cake.add(FluffyShapes.box(i % 2 == 0 ? "red_concrete" : "white_concrete", x, (float) Math.sin(a) * r,
                        (float) Math.cos(a) * r, 0.2f, 0.55f, 0.55f).rotX(-a));
            }
        }
        kinds = new int[FIRST.length + SECOND.length];
        int last = -1;
        for (int i = 0; i < kinds.length; i++) {
            int kind;
            do kind = stage.random.nextInt(4);
            while (kind == last);
            kinds[i] = last = kind;
        }
        // Each lap asks for everything at least once
        kinds[0] = HURDLE;
        kinds[1] = stage.random.nextBoolean() ? BAR : PAIR;
        kinds[FIRST.length] = BAR;
        kinds[FIRST.length + 1] = MIDDLE;
        kinds[FIRST.length + 2] = HURDLE;
        first = new Bone[FIRST.length];
        for (int i = 0; i < first.length; i++) first[i] = obstacle(kinds[i]);
        second = new Bone[SECOND.length];
        for (int i = 0; i < second.length; i++) second[i] = obstacle(kinds[FIRST.length + i]);
        walls = bone();
        for (int side = -1; side <= 1; side += 2) {
            float x = side * (HALF_X + 1.0f);
            for (int i = 0; i < 9; i++) {
                float z = -HALF_Z + 1.4f + i * 2.9f;
                FluffyShapes.add(walls, i % 2 == 0 ? "brown_terracotta" : "orange_terracotta", x, 0.8f, z, 0.5f, 1.6f, 2.85f);
                FluffyShapes.add(walls, "white_concrete", x, 1.7f, z, 0.65f, 0.25f, 2.85f);
                FluffyShapes.ball(walls, i % 2 == 0 ? "lime_wool" : "magenta_wool", x, 2.2f, z, 0.45f);
            }
        }
        fence = bone();
        FluffyShapes.candyFenceBox(fence, HALF_X + 0.35f, HALF_Z);
    }

    private Bone obstacle(int kind) {
        Bone b = bone();
        switch (kind) {
            case HURDLE -> {
                for (int i = 0; i < 6; i++) {
                    FluffyShapes.add(b, i % 2 == 0 ? "black_concrete" : "gray_concrete", -2.75f + i * 1.1f, 0.28f, 0, 1.1f, 0.5f, 0.4f);
                }
                FluffyShapes.add(b, "red_concrete", 0, 0.55f, 0, 6.4f, 0.08f, 0.16f);
            }
            case BAR -> {
                for (int i = 0; i < 9; i++) {
                    FluffyShapes.add(b, i % 2 == 0 ? "red_concrete" : "white_concrete", -2.85f + i * 0.71f, 1.85f, 0, 0.71f, 0.55f, 0.45f);
                }
                for (int side = -1; side <= 1; side += 2) FluffyShapes.add(b, "white_concrete", side * 3.3f, 1.1f, 0, 0.35f, 2.2f, 0.35f);
            }
            case PAIR -> {
                for (int side = -1; side <= 1; side += 2) {
                    FluffyShapes.ball(b, side < 0 ? "purple_concrete" : "cyan_concrete", side * 1.55f, 0.85f, 0, 0.85f);
                    FluffyShapes.add(b, "white_concrete", side * 1.55f, 1.75f, 0, 0.35f, 0.12f, 0.35f);
                }
            }
            default -> {
                FluffyShapes.ball(b, "magenta_concrete", 0, 1.1f, 0, 1.15f);
                FluffyShapes.ring(b, "white_concrete", 0, 1.1f, 0, 1.17f, 16, 0.14f, 0.14f);
            }
        }
        return b;
    }

    @Override
    public Fence fence(int t) {
        return Fence.box(0, 0, HALF_X, HALF_Z);
    }

    @Override
    public int duration() {
        return end1 + 20;
    }

    private float front(int t) {
        if (t < start1) return -12.5f + speed * Math.max(0, Math.min(t, end0) - start);
        return 19 - speed * (Math.min(t, end1) - start1);
    }

    private static void block(Frame f, int kind, float z) {
        switch (kind) {
            case HURDLE -> f.hit(new Hit.Rect(0, z, 3.3f, 0.2f, 0, 0, 0.55f));
            case BAR -> f.hit(new Hit.Rect(0, z, 3.3f, 0.2f, 0, 1.55f, 2.2f));
            case PAIR -> {
                f.hit(new Hit.Circle(-1.55f, z, 0.85f, 0, 1.8f));
                f.hit(new Hit.Circle(1.55f, z, 0.85f, 0, 1.8f));
            }
            default -> f.hit(new Hit.Circle(0, z, 1.15f, 0, 2.3f));
        }
    }

    @Override
    protected void frame(int t, Frame f) {
        boolean lap0 = t < start1;
        float z = front(t);
        float face = lap0 ? 1 : -1;
        float rise = smooth(t / 14f);
        boolean rolling = lap0 ? t >= start && t < end0 : t < end1;
        Frame.State roll = f.bone(cake).at(0, ROLL - 6 * (1 - rise), z - face * ROLL);
        roll.rotX(z / ROLL);
        if (rolling) {
            roll.danger();
            // Everything the roll has reached is flattened
            float back = lap0 ? -HALF_Z - 2 : HALF_Z + 8;
            f.hit(new Hit.Rect(0, (z + back) / 2, HALF_X + 0.5f, Math.abs(z - back) / 2, 0, 0, 3));
            if (t % 8 == 0) f.sound("block.wool.step", 0, 1, z, 3f, 0.5f);
            if (t % 3 == 0) f.particle("POOF", 0, 0.2f, z, 12, 2.4f);
        }
        for (int i = 0; i < first.length; i++) {
            float at = FIRST[i];
            boolean live = lap0 && t < end0 && z - 0.6f < at;
            float up = smooth((t - 6 - i * 4) / 12f) * (live ? 1 : 0);
            f.bone(first[i]).at(0, -3 * (1 - up), at).scale(up > 0.02f ? 1 : 0);
            if (live && up > 0.9f && t >= start) block(f, kinds[i], at);
        }
        for (int i = 0; i < second.length; i++) {
            float at = SECOND[i];
            boolean live = !lap0 && t < end1 && z + 0.6f > at;
            float up = smooth((t - start1 + 6 - i * 3) / 12f) * (live ? 1 : 0);
            f.bone(second[i]).at(0, -3 * (1 - up), at).scale(up > 0.02f ? 1 : 0);
            if (live && up > 0.9f) block(f, kinds[FIRST.length + i], at);
        }
        if (t == 4) {
            f.notice("RUN! Hop, duck and weave", 0xFF77AA);
            f.sound("entity.ravager.roar", 0, 3, -12, 2f, 0.8f);
        }
        if (t == start || t == start1) f.sound("entity.generic.explode", 0, 2, z, 2f, 0.5f);
        if (t == end0) {
            f.notice("Another one! Turn round!", 0xFF3333);
            f.sound("entity.ravager.roar", 0, 3, 13, 2f, 1f);
            FluffyShapes.confetti(f, 0, 2, z, 3, 20);
        }
        if (t == end1) {
            f.sound("entity.player.levelup", 0, 2, 0, 1.5f, 1.3f);
            FluffyShapes.confetti(f, 0, 2, z, 3, 20);
        }
        f.bone(walls).at(0, -3 * (1 - rise), 0);
        f.bone(fence).at(0, -1.4f * (1 - rise), 0);
    }

    @Override
    public Coach coach(int t, Actor me) {
        boolean lap0 = t < start1;
        if (t >= end1 || t >= end0 && lap0) return Coach.NONE;
        float way = lap0 ? 1 : -1;
        float[] spots = lap0 ? FIRST : SECOND;
        int offset = lap0 ? 0 : FIRST.length;
        float wx = Math.max(-2.2f, Math.min(2.2f, me.pos.x));
        boolean jump = false, sneak = false, hold = false;
        for (int i = 0; i < spots.length; i++) {
            float ahead = (spots[i] - me.pos.z) * way;
            int kind = kinds[offset + i];
            if (kind == HURDLE && ahead > 0.85f && ahead < 1.3f) jump = true;
            if (kind == BAR && ahead > -0.7f && ahead < 0.8f) sneak = true;
            if (ahead > -1.3f && ahead < 3 && (kind == PAIR || kind == MIDDLE)) {
                wx = kind == PAIR ? 0 : (me.pos.x >= 0 ? 2.45f : -2.45f);
                float clear = kind == PAIR ? 0.3f : 0.75f;
                boolean lined = kind == PAIR ? Math.abs(me.pos.x) < clear : Math.abs(me.pos.x) > 1.55f;
                if (!lined && ahead > 0 && ahead < (kind == PAIR ? 1.6f : 1.9f)) hold = true;
                break;
            }
        }
        float wz = Math.max(-12.3f, Math.min(12.3f, me.pos.z + way * (hold ? 0 : 1.5f)));
        Coach go = Coach.go(wx, wz, jump ? "Jump!" : sneak ? "Duck!" : "Keep going!");
        if (jump) go = go.andJump();
        if (sneak) go = go.andSneak();
        return go;
    }
}
