package com.blockforge.chaoscraft.modes.fluffy.attacks.reflex;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.fluffy.attacks.dodge.FluffyShapes;

/**
 * You are standing on a clock face. The low pink hand you hop, the high purple one you duck, and when the
 * cuckoo calls you freeze where you are. Then time runs the other way.
 */
final class CuckooClock extends Reflex {
    private static final float HUB = 1.0f;

    private Bone face, hub, high, low, door, bird;
    private float[] angle;
    private boolean[] live;
    private int[] calls;
    private int chimes, freeze, known;
    private float thick;

    @Override
    protected float yard() {
        return sized(8);
    }

    @Override
    protected void make() {
        float period = Math.max(40, stage.option("period") / stage.speed());
        float omega = (float) (Math.PI * 2) / period;
        float total = stage.option("sweeps") * (float) Math.PI;
        chimes = Math.round(stage.option("chimes"));
        freeze = Math.round(stage.option("freeze-ticks"));
        // Much thicker than this and a jump could not clear a slow hand
        thick = 0.7f * Math.min(1.15f, size);
        calls = new int[chimes];
        java.util.Arrays.fill(calls, -1000);

        float[] start = aim(stage.target, 0.5f);
        float way = stage.random.nextBoolean() ? 1 : -1;
        // The hands start square on to the player
        float a = heading(start[0], start[1]) + (float) Math.PI / 2;
        java.util.List<Float> angles = new java.util.ArrayList<>();
        java.util.List<Boolean> lives = new java.util.ArrayList<>();
        for (int t = 0; t < stage.warn(); t++) {
            angles.add(a);
            lives.add(false);
        }
        float turned = 0;
        int next = 0, ramp = 0;
        while (turned < total && angles.size() < 1800) {
            if (next < chimes && turned >= total * (next + 1) / (chimes + 1)) {
                calls[next] = angles.size() + 14;
                for (int i = 0; i < 14 + freeze + 10; i++) {
                    angles.add(a);
                    lives.add(false);
                }
                way = -way;
                ramp = 0;
                next++;
                continue;
            }
            ramp++;
            float step = omega * Math.min(1, ramp / 10f);
            a += way * step;
            turned += step;
            angles.add(a);
            lives.add(ramp > 8);
        }
        end = angles.size() + 10;
        angle = new float[angles.size()];
        live = new boolean[angles.size()];
        for (int i = 0; i < angle.length; i++) {
            angle[i] = angles.get(i);
            live[i] = lives.get(i);
        }

        float reach = yard();
        // The hands are their own warning: outlines of where they will be would only muddle the face
        dangers.add(stage.warn(), angle.length,
                t -> t <= known && t < angle.length && live[t] ? hand(angle[t], 1.55f, 2.4f) : null);
        dangers.add(stage.warn(), angle.length, t -> t <= known && t < angle.length && live[t]
                ? hand(angle[t] + (float) Math.PI, 0, 0.55f) : null);
        dangers.add(stage.warn(), angle.length, new Hit.Circle(0, 0, HUB, 0, 3));
        for (int i = 0; i < chimes; i++) {
            if (calls[i] > 0) dangers.add(calls[i], calls[i] + freeze, new Hit.Motion(0, 0, reach + 2));
        }

        face = bone();
        FluffyShapes.disc(face, "white_concrete", 0, 0.02f, 0, reach, 0.04f);
        for (int i = 0; i < 12; i++) {
            double at = Math.PI * 2 * i / 12;
            float big = i % 3 == 0 ? 0.55f : 0.3f;
            FluffyShapes.add(face, i % 3 == 0 ? "gold_block" : "black_concrete", sin(at) * (reach - 0.7f), 0.08f,
                    cos(at) * (reach - 0.7f), big, 0.08f, big);
        }
        hub = bone();
        FluffyShapes.disc(hub, "spruce_planks", 0, 1.3f, 0, HUB, 2.6f);
        FluffyShapes.add(hub, "dark_oak_planks", 0, 3.3f, 0, 1.6f, 1.4f, 1.6f);
        FluffyShapes.add(hub, "red_concrete", 0, 4.25f, 0, 2.1f, 0.5f, 2.1f);
        FluffyShapes.add(hub, "red_concrete", 0, 4.7f, 0, 1.2f, 0.45f, 1.2f);
        door = bone();
        FluffyShapes.add(door, "stripped_oak_log", 0.35f, 0, 0, 0.7f, 0.9f, 0.12f);
        bird = bone();
        FluffyShapes.ball(bird, "yellow_wool", 0, 0, 0, 0.42f);
        FluffyShapes.add(bird, "orange_concrete", 0, -0.02f, 0.5f, 0.22f, 0.18f, 0.3f);
        for (int s = -1; s <= 1; s += 2) FluffyShapes.add(bird, "black_concrete", s * 0.18f, 0.14f, 0.38f, 0.1f, 0.1f, 0.08f);

        high = bone();
        FluffyShapes.add(high, "purple_concrete", 0, 1.98f, reach / 2, thick, 0.8f, reach);
        FluffyShapes.add(high, "gold_block", 0, 1.98f, reach - 0.45f, thick * 2, 0.7f, 0.6f);
        low = bone();
        FluffyShapes.add(low, "pink_concrete", 0, 0.29f, reach / 2, thick, 0.5f, reach);
        FluffyShapes.add(low, "gold_block", 0, 0.29f, reach - 0.45f, thick * 2, 0.45f, 0.6f);
    }

    private Hit hand(float a, float bottom, float top) {
        return new Hit.Lane(0, 0, sin(a) * yard(), cos(a) * yard(), thick, bottom, top);
    }

    private int call(int t) {
        for (int c : calls) {
            if (t >= c - 14 && t < c + freeze + 2) return c;
        }
        return -1000;
    }

    @Override
    protected void play(int t, Frame f) {
        known = t + 5;
        replan();
        if (t == 4) f.notice("Hop the pink hand, duck the purple. CUCKOO means freeze!", 0xFFE66D);
        int now = Math.min(angle.length - 1, t);
        float a = angle[now];
        float rise = -0.3f * (1 - smooth(t / 10f));
        f.bone(face).at(0, rise, 0);
        f.bone(hub).at(0, -5 * (1 - smooth(t / 16f)), 0);
        f.bone(high).at(0, 0, 0).rotY(a);
        f.bone(low).at(0, 0, 0).rotY(a + Math.PI);
        float look = heading(stage.target.pos.x, stage.target.pos.z);
        int c = call(t);
        float out = c > 0 ? smooth((t - c + 14) / 8f) : 0;
        float[] sill = turned(0, 0, look, 0, 0.86f);
        float[] perch = turned(0, 0, look, 0, 0.6f + 1.0f * out);
        float[] hinge = turned(0, 0, look, -0.35f, 0.86f);
        f.bone(door).at(hinge[0], 3.35f, hinge[1]).rotY(look - out * 2.0f);
        f.bone(bird).at(perch[0], 3.35f + (out > 0 ? Math.abs(sin(t * 0.6)) * 0.2f : 0), perch[1]).rotY(look)
                .hide().visible = out > 0;

        if (c > 0 && t == c - 14) {
            f.notice("CUCKOO!", 0xFFD21F);
            f.sound("block.note_block.flute", sill[0], 3, sill[1], 4f, 1.6f);
            f.sound("block.bell.use", 0, 3, 0, 3f, 1.4f);
        }
        if (c > 0 && t == c - 8) f.sound("block.note_block.flute", sill[0], 3, sill[1], 4f, 1.2f);
        if (c > 0 && t == c) {
            f.notice("FREEZE!", 0xFF3030);
            f.sound("block.note_block.basedrum", 0, 1, 0, 4f, 0.5f);
        }
        if (c > 0 && t >= c && t < c + freeze && t % 4 == 0) {
            ring(f, 0x60C8FF, 0, 0.2f, 0, yard() - 0.3f, 40);
            for (int i = 0; i < 16; i++) {
                double r = stage.random.nextDouble() * Math.PI * 2, d = stage.random.nextDouble() * yard();
                f.particle("END_ROD", (float) (Math.sin(r) * d), 1.5f, (float) (Math.cos(r) * d), 1, 0.4f);
            }
        }
        if (c > 0 && t == c + freeze) {
            f.notice("...and backwards!", 0xC080FF);
            f.sound("block.iron_trapdoor.close", 0, 2, 0, 4f, 1.4f);
        }
        if (live[now] && t % 8 == 0) f.sound("block.note_block.hat", 0, 1, 0, 3f, t % 16 == 0 ? 1.0f : 1.5f);
        if (live[now] && t % 3 == 0) {
            for (int i = 2; i <= 7; i += 1) {
                float d = yard() * i / 7.5f;
                f.dust(0xFF4FA0, sin(a + Math.PI) * d, 0.65f, cos(a + Math.PI) * d, 1, 0, 1.1f);
                f.dust(0x8030E0, sin(a) * d, 1.55f, cos(a) * d, 1, 0, 1.1f);
            }
        }
    }

    @Override
    public Coach coach(int t, Actor me) {
        if (call(t) > 0) return Coach.NONE.saying("Hold perfectly still");
        float r = (float) Math.hypot(me.pos.x, me.pos.z);
        // Out by the numbers, where a hand is past in a moment
        float want = yard() - 2.0f;
        Coach way = Coach.NONE;
        if (Math.abs(r - want) > 0.3f) {
            float a = r < 0.1f ? 0 : heading(me.pos.x, me.pos.z);
            way = Coach.go(sin(a) * want, cos(a) * want, "Out to the numbers");
        }
        return timed(t, me, way);
    }
}
