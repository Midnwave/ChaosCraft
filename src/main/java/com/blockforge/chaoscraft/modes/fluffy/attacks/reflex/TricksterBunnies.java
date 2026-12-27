package com.blockforge.chaoscraft.modes.fluffy.attacks.reflex;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.fluffy.attacks.dodge.FluffyShapes;

/**
 * Two giant bunnies call the next ribbon. Copy the white one: if it hops, hop. Do the opposite of the black
 * one, which lies. The ribbon itself only shows at the very last moment, too late to read.
 */
final class TricksterBunnies extends Reflex {
    private Bone lowNet, highNet;
    private final Bone[] bunny = new Bone[2];
    private int calls, tell, gap;
    private boolean[] liar, hops;

    @Override
    protected float yard() {
        return sized(5);
    }

    @Override
    protected void make() {
        calls = Math.round(stage.option("calls"));
        tell = Math.max(18, beat(stage.option("tell-ticks")));
        gap = tell + 17;
        end = strike(calls - 1) + 30;
        liar = new boolean[calls];
        hops = new boolean[calls];
        float lies = stage.option("liar-percent") / 100;
        for (int k = 0; k < calls; k++) {
            liar[k] = stage.random.nextFloat() < lies;
            hops[k] = stage.random.nextBoolean();
        }
        bunny[0] = bone();
        FluffyShapes.bunny(bunny[0], 3, "white_wool");
        FluffyShapes.ring(bunny[0], "gold_block", 0, 5.4f, 0.6f, 0.7f, 12, 0.2f, 0.2f);
        bunny[1] = bone();
        FluffyShapes.bunny(bunny[1], 3, "black_wool");
        for (int side = -1; side <= 1; side += 2) {
            FluffyShapes.add(bunny[1], "red_concrete", side * 0.45f, 2.95f, 1.77f, 0.3f, 0.16f, 0.1f);
            FluffyShapes.add(bunny[1], "red_nether_bricks", side * 0.95f, 3.6f, 0.9f, 0.3f, 0.8f, 0.3f);
        }
        lowNet = net("pink_wool", "white_wool");
        highNet = net("purple_wool", "magenta_wool");
    }

    private Bone net(String first, String second) {
        Bone net = bone();
        float wide = yard() * 2 + 1;
        for (int i = -4; i <= 4; i++) {
            float z = i * yard() / 4;
            FluffyShapes.add(net, Math.floorMod(i, 2) == 0 ? first : second, 0, 0, z, wide, 0.12f, 0.4f);
        }
        for (int side = -1; side <= 1; side += 2) {
            FluffyShapes.add(net, second, side * wide / 2, 0, 0, 0.4f, 0.2f, wide);
        }
        return net;
    }

    private int strike(int k) {
        return stage.warn() + tell + k * gap;
    }

    private int current(int t) {
        int k = 0;
        while (k < calls - 1 && t >= strike(k) + 4) k++;
        return k;
    }

    /** Whether the ribbon of a call comes in low, to be hopped. */
    private boolean low(int k) {
        return liar[k] != hops[k];
    }

    @Override
    protected void play(int t, Frame f) {
        if (t == 4) f.notice("Copy the WHITE bunny. Do the opposite of the BLACK one!", 0xFFFFFF);
        int k = current(t);
        int hit = strike(k);
        int d = t - (hit - tell);
        int who = liar[k] ? 1 : 0;
        float far = yard() + 2.2f;
        float height = low(k) ? 0.3f : 1.95f;
        if (t == hit - 5) {
            plan(hit, hit + 3, new Hit.Circle(0, 0, yard() + 1, low(k) ? 0 : 1.55f, low(k) ? 0.55f : 2.5f));
            f.sound("item.trident.throw", 0, height, 0, 3f, low(k) ? 0.8f : 1.4f);
        }
        for (int i = 0; i < 2; i++) {
            float side = i == 0 ? -1 : 1;
            Frame.State state = f.bone(bunny[i]).at(side * far, -5 * (1 - smooth(t / 18f)), 0)
                    .rotY(-side * Math.PI / 2);
            if (i != who || d < 0 || d > 16) {
                state.pos.y += 0.12f * sin(t * 0.2 + i * 2);
                continue;
            }
            float p = clamp01(d / 14f);
            if (hops[k]) state.pos.y += sin(Math.PI * p) * 3;
            else state.scale(1.2f, 1 - 0.55f * sin(Math.PI * Math.min(1, p * 1.1f)), 1.15f);
        }
        if (d == 0) {
            float side = who == 0 ? -1 : 1;
            f.sound("entity.rabbit.jump", side * far, 2, 0, 4f, hops[k] ? 1.2f : 0.6f);
            f.sound("block.note_block.bell", side * far, 2, 0, 3f, who == 0 ? 1.4f : 0.7f);
            f.particle(who == 0 ? "END_ROD" : "SMOKE", side * far, 3, 0, 20, 1.2f);
        }
        if (d > 0 && d < tell && d % 6 == 0) f.sound("block.note_block.hat", 0, 2, 0, 2f, 0.8f + d * 0.03f);

        Bone shown = low(k) ? lowNet : highNet;
        Frame.State other = f.bone(low(k) ? highNet : lowNet).hide();
        Frame.State ribbon = f.bone(shown);
        int in = t - (hit - 5);
        if (in < 0 || t >= hit + 4) {
            ribbon.hide();
            return;
        }
        float side = who == 0 ? -1 : 1;
        ribbon.at(side * (1 - clamp01(in / 5f)) * yard() * 2, height, 0);
        other.hide();
        if (t == hit) {
            f.sound("entity.player.attack.sweep", 0, height, 0, 3f, 1.3f);
            for (int i = -2; i <= 2; i++) f.particle("SWEEP_ATTACK", i * yard() / 3, height, 0, 1, 0.2f);
        }
    }

    @Override
    public Coach coach(int t, Actor me) {
        int k = current(t);
        int hit = strike(k);
        if (t < hit - tell + 3) return Coach.NONE.saying("Watch the bunnies");
        float side = liar[k] ? 1 : -1;
        Coach way = Coach.NONE.lookingAt(side * (yard() + 2.2f), 0)
                .saying((liar[k] ? "It lies: " : "Copy it: ") + (low(k) ? "hop" : "duck"));
        if (low(k)) {
            return t >= hit - 3 && t < hit && me.air <= 0.001f ? way.andJump() : way;
        }
        return t >= hit - 6 && t < hit + 3 ? way.andSneak() : way;
    }
}
