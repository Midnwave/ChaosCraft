package com.blockforge.chaoscraft.modes.devilsdream.attacks.display;

import com.blockforge.chaoscraft.api.rig.*;

import static com.blockforge.chaoscraft.modes.devilsdream.attacks.display.Toys.*;

/**
 * A giant teddy bear has lost its button eyes and is feeling about for them. Carry each one back to its
 * lap before it wakes, while its paws come down on whoever it hears and the floor ripples after.
 */
final class ButtonEyes extends NightTask {
    private static final float BEAR = 9.3f;
    private static final float LAP = 4.6f;

    private Bone bear, head, lap;
    private Bone[] arms, buttons, paws, crosses;
    private Tasks.Carry[] carries;
    private float[][] sockets;
    private int eyes, every, thrown;
    private boolean ripples;
    private final float[][] slamAt = new float[4][];
    private final int[] slamTick = {-100, -100, -100, -100};

    @Override
    protected void make() {
        eyes = Math.round(stage.option("eyes"));
        every = Math.max(26, ticks(stage.option("slam-ticks")));
        ripples = stage.option("ripples") >= 0.5f;
        float s = Math.max(0.8f, Math.min(1.3f, stage.size()));

        carries = new Tasks.Carry[eyes];
        float side = stage.random.nextBoolean() ? 1 : -1;
        for (int i = 0; i < eyes; i++) {
            float[] at = polar(side * (i % 2 == 0 ? 1 : -1) * roll(1.7f, 2.6f), 8.2f);
            carries[i] = new Tasks.Carry(at[0], at[1], 0, LAP);
        }
        sockets = new float[][]{{-0.75f, 6.5f, -1.55f}, {0.75f, 6.5f, -1.55f}, {-0.75f, 3.1f, -1.6f},
                {0.75f, 3.1f, -1.6f}};

        bear = bone();
        box(bear, "brown_wool", 0, 2.4f, 0, 3.8f, 3.4f, 2.6f);
        box(bear, "stripped_oak_wood", 0, 2.3f, -1.35f, 2.4f, 2.4f, 0.14f);
        for (int i = -2; i <= 2; i++) box(bear, "black_concrete", i * 0.34f, 3.55f - Math.abs(i) * 0.06f, -1.45f, 0.1f, 0.26f, 0.05f);
        for (int side2 = -1; side2 <= 1; side2 += 2) {
            box(bear, "brown_wool", side2 * 1.7f, 0.7f, -1.9f, 1.4f, 1.4f, 2.6f);
            wheel(bear, "stripped_oak_wood", side2 * 1.7f, 0.7f, -3.25f, 0.55f, 0.1f);
        }
        box(bear, "red_wool", -1.2f, 3.3f, -1.4f, 0.8f, 0.7f, 0.1f);
        head = bone();
        box(head, "brown_wool", 0, 6.1f, 0, 3.2f, 2.9f, 2.9f);
        for (int side2 = -1; side2 <= 1; side2 += 2) {
            orb(head, "brown_wool", side2 * 1.55f, 7.7f, 0, 0.7f);
            wheel(head, "stripped_oak_wood", side2 * 1.55f, 7.7f, -0.62f, 0.38f, 0.1f);
        }
        box(head, "stripped_birch_wood", 0, 5.4f, -1.6f, 1.6f, 1.0f, 0.4f);
        box(head, "black_concrete", 0, 5.7f, -1.85f, 0.55f, 0.35f, 0.14f);
        box(head, "black_concrete", 0, 5.2f, -1.82f, 0.1f, 0.55f, 0.08f);
        box(head, "black_concrete", 0, 4.98f, -1.82f, 0.9f, 0.1f, 0.08f);
        crosses = bones(4);
        for (int i = 0; i < 4; i++) {
            beam(crosses[i], "black_concrete", -0.3f, -0.3f, 0, 0.3f, 0.3f, 0, 0.12f);
            beam(crosses[i], "black_concrete", -0.3f, 0.3f, 0, 0.3f, -0.3f, 0, 0.12f);
        }
        arms = bones(2);
        for (int i = 0; i < 2; i++) {
            float x = i == 0 ? -1 : 1;
            beam(arms[i], "brown_wool", 0, 0, 0, x * 1.4f, -2.2f, -0.6f, 1.1f);
            orb(arms[i], "stripped_oak_wood", x * 1.5f, -2.4f, -0.7f, 0.55f);
        }
        buttons = bones(eyes);
        for (Bone button : buttons) {
            wheel(button, "black_concrete", 0, 0, 0, 0.6f * s, 0.24f);
            for (int i = 0; i < 4; i++) {
                box(button, "red_concrete", (i % 2 == 0 ? -0.17f : 0.17f) * s, (i < 2 ? 0.17f : -0.17f) * s,
                        -0.14f, 0.14f * s, 0.14f * s, 0.05f);
            }
        }
        lap = ring(bone(), "yellow_stained_glass", 1.8f, 18, 0.2f, 0.06f, 0);
        paws = bones(4);
        for (Bone paw : paws) {
            disc(paw, "brown_wool", 1.9f * s, 0.9f, 0.45f, 4);
            disc(paw, "stripped_oak_wood", 0.9f * s, 0.14f, -0.06f, 4);
            for (int i = -1; i <= 1; i++) disc(paw, "stripped_oak_wood", 0.32f * s, 0.14f, -0.05f, 3);
        }
    }

    @Override
    protected int window() {
        return eyes * 170 + 220;
    }

    @Override
    protected String task() {
        return "Carry its button eyes back to its lap";
    }

    @Override
    protected float yardRadius() {
        return 10;
    }

    private int current() {
        for (int i = 0; i < eyes; i++) if (!carries[i].delivered()) return i;
        return -1;
    }

    private Actor carrier(Tasks.Carry carry) {
        Actor best = stage.target;
        for (Actor actor : stage.actors) {
            if (actor.distanceXZ(carry.x(), carry.z()) < best.distanceXZ(carry.x(), carry.z())) best = actor;
        }
        return best;
    }

    @Override
    protected void work(int t, Frame f) {
        int i = current();
        if (i >= 0 && t >= stage.warn()) {
            boolean was = carries[i].held();
            carries[i].update(stage.actors);
            if (!was && carries[i].held()) {
                f.sound("entity.item.pickup", carries[i].x(), 1, carries[i].z(), 2, 0.7f);
            }
            if (carries[i].delivered()) {
                f.sound("block.amethyst_block.chime", 0, 6, BEAR, 3, 0.8f);
                f.particle("HEART", 0, 8, BEAR - 2, 8, 1.2f);
            }
        }
        if (roomFor(t) && (t - (stage.warn() - lead())) % every == 0) {
            Actor prey = i >= 0 && carries[i].held() ? carrier(carries[i]) : victim(thrown);
            int slot = thrown++ % paws.length;
            float[] at = {prey.pos.x, prey.pos.z};
            slamAt[slot] = at;
            slamTick[slot] = t + lead();
            threats.add(new Hit.Circle(at[0], at[1], 1.8f, 0, 3), t + lead(), 4);
            if (ripples) {
                for (int k = 0; k < 16; k++) {
                    threats.addUnmarked(new Hit.Ring(at[0], at[1], 2.0f + k * 0.35f, 0.5f, 0, 0.7f), t + lead() + 4 + k, 1);
                }
            }
        }
    }

    @Override
    protected boolean done() {
        return current() < 0;
    }

    @Override
    protected void pose(int t, Frame f) {
        float rise = smooth(t / 24f);
        float sunk = -9 * (1 - rise);
        boolean asleep = succeeded();
        put(f, bear, 0, sunk, BEAR);
        put(f, head, 0, sunk - (asleep ? 0.3f : 0), BEAR).rotZ(asleep ? 0.18 : sin(t * 0.07f) * 0.12f);
        for (int i = 0; i < 2; i++) {
            float x = i == 0 ? -1.9f : 1.9f;
            put(f, arms[i], x, sunk + 3.9f, BEAR).rotX(asleep ? 0 : sin(t * 0.11f + i * PI) * 0.5f);
        }
        for (int i = 0; i < 4; i++) {
            float[] socket = sockets[i];
            Frame.State cross = put(f, crosses[i], socket[0], sunk + socket[1], BEAR + socket[2]);
            if (i >= eyes || carries[i].delivered()) cross.hide();
        }
        int now = current();
        for (int i = 0; i < eyes; i++) {
            Tasks.Carry carry = carries[i];
            if (carry.delivered()) {
                put(f, buttons[i], sockets[i][0], sunk + sockets[i][1], BEAR + sockets[i][2] - 0.06f);
            } else if (carry.held()) {
                put(f, buttons[i], carry.x(), 2.9f, carry.z()).rotY(t * 0.15);
            } else {
                put(f, buttons[i], carry.x(), 0.25f - 3 * (1 - rise), carry.z()).rotX(PI / 2);
                if (i == now && t % 8 == 0) f.particle("END_ROD", carry.x(), 1.2f, carry.z(), 4, 0.3f);
            }
        }
        put(f, lap, 0, 0.05f, LAP);
        if (asleep) hide(f, lap);

        for (int slot = 0; slot < paws.length; slot++) {
            int when = slamTick[slot];
            if (asleep || slamAt[slot] == null || t < when - lead() || t > when + 14) {
                hide(f, paws[slot]);
                continue;
            }
            float fall = smooth((t - (when - 8)) / 8f);
            float lift = smooth((t - when - 6) / 8f);
            put(f, paws[slot], slamAt[slot][0], 7 - 6.85f * fall + 6 * lift, slamAt[slot][1]);
            if (t == when) {
                f.sound("block.wool.fall", slamAt[slot][0], 0.5f, slamAt[slot][1], 4, 0.5f);
                f.sound("entity.ravager.step", slamAt[slot][0], 0.5f, slamAt[slot][1], 3, 0.6f);
                f.particle("CLOUD", slamAt[slot][0], 0.4f, slamAt[slot][1], 24, 1.2f);
            }
            if (t > when + 3 && t < when + 20 && ripples && t % 2 == 0) {
                float r = 2 + (t - when - 4) * 0.35f;
                for (int k = 0; k < 18; k++) {
                    double a = TAU * k / 18;
                    f.particle("WHITE_ASH", slamAt[slot][0] + sin(a) * r, 0.25f, slamAt[slot][1] + cos(a) * r, 2, 0.1f);
                    f.dust(0xD8C0A0, slamAt[slot][0] + sin(a) * r, 0.2f, slamAt[slot][1] + cos(a) * r, 1, 0, 1.3f);
                }
            }
        }
        if (!asleep && t % 90 == 40) f.sound("entity.polar_bear.warning", 0, 5, BEAR, 3, 0.5f);
        if (asleep && (t - succeededAt()) % 14 == 0) f.sound("entity.fox.sleep", 0, 5, BEAR, 3, 0.6f);
    }

    @Override
    protected Coach job(int t, Actor me) {
        int i = current();
        if (i < 0 || t < stage.warn()) return Coach.NONE;
        return carries[i].coach(me, "Pick up the button", "Bring it to the bear");
    }
}
