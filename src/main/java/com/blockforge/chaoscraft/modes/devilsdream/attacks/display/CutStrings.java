package com.blockforge.chaoscraft.modes.devilsdream.attacks.display;

import com.blockforge.chaoscraft.api.rig.*;

import static com.blockforge.chaoscraft.modes.devilsdream.attacks.display.Toys.*;

/**
 * A giant marionette dances on strings tied down round the room. Punch through every peg to cut it loose,
 * between its stamps, its sliding kicks and the arms it swings at head height.
 */
final class CutStrings extends NightTask {
    private static final float STAGE = 6;

    private Bone control, torso, head, foot;
    private Bone[] limbs, strings, ties, pegs;
    private final Tasks.WeakPoints knots = new Tasks.WeakPoints();
    private float[][] places;
    private int count, cuts, every, moves, moveAt = -100, move;
    private float footX, footZ, kickX, kickZ;

    @Override
    protected void make() {
        count = Math.round(stage.option("pegs"));
        cuts = Math.round(stage.option("cuts"));
        every = Math.max(32, ticks(stage.option("stomp-ticks")));
        float s = Math.max(0.8f, Math.min(1.3f, stage.size()));

        control = bone();
        box(control, "dark_oak_planks", 0, 0, 0, 5.5f * s, 0.35f, 0.5f);
        box(control, "dark_oak_planks", 0, 0.2f, 0, 0.5f, 0.35f, 4.0f * s);
        box(control, "polished_blackstone", 0, 0.6f, 0, 0.9f, 0.6f, 0.9f);
        torso = bone();
        box(torso, "red_concrete", 0, 0, 0, 1.9f * s, 2.2f * s, 1.1f * s);
        box(torso, "white_concrete", 0, 0, -0.58f * s, 0.5f * s, 2.0f * s, 0.06f);
        for (int i = -1; i <= 1; i++) box(torso, "gold_block", 0, i * 0.6f * s, -0.63f * s, 0.18f, 0.18f, 0.06f);
        box(torso, "black_concrete", 0, -1.2f * s, 0, 2.0f * s, 0.3f, 1.2f * s);
        head = bone();
        box(head, "stripped_birch_wood", 0, 0, 0, 1.6f * s, 1.6f * s, 1.5f * s);
        box(head, "black_concrete", -0.38f * s, 0.2f * s, -0.77f * s, 0.3f * s, 0.34f * s, 0.05f);
        box(head, "black_concrete", 0.38f * s, 0.2f * s, -0.77f * s, 0.3f * s, 0.34f * s, 0.05f);
        box(head, "red_concrete", -0.45f * s, -0.2f * s, -0.77f * s, 0.26f * s, 0.2f * s, 0.05f);
        box(head, "red_concrete", 0.45f * s, -0.2f * s, -0.77f * s, 0.26f * s, 0.2f * s, 0.05f);
        box(head, "black_concrete", 0, -0.45f * s, -0.77f * s, 0.8f * s, 0.1f, 0.05f);
        box(head, "black_concrete", -0.38f * s, -0.58f * s, -0.77f * s, 0.06f, 0.3f * s, 0.05f);
        box(head, "black_concrete", 0.38f * s, -0.58f * s, -0.77f * s, 0.06f, 0.3f * s, 0.05f);
        box(head, "green_concrete", 0, 0.95f * s, 0, 1.75f * s, 0.35f * s, 1.65f * s);
        box(head, "green_concrete", 0, 1.4f * s, 0, 0.9f * s, 0.55f * s, 0.9f * s);
        box(head, "gold_block", 0, 1.8f * s, 0, 0.3f, 0.3f, 0.3f);
        limbs = bones(4);
        for (int i = 0; i < 4; i++) {
            boolean arm = i < 2;
            box(limbs[i], arm ? "red_concrete" : "blue_concrete", 0, -0.65f * s, 0, 0.5f * s, 1.3f * s, 0.5f * s);
            box(limbs[i], "dark_oak_log", 0, -1.4f * s, 0, 0.34f, 0.34f, 0.34f);
            box(limbs[i], "stripped_birch_wood", 0, -2.1f * s, 0, 0.42f * s, 1.3f * s, 0.42f * s);
            box(limbs[i], arm ? "stripped_birch_wood" : "black_concrete", 0, -2.95f * s, arm ? 0 : -0.2f,
                    0.6f * s, 0.45f * s, arm ? 0.5f * s : 1.0f * s);
        }
        foot = bone();
        box(foot, "black_concrete", 0, 0.45f, 0, 2.6f * s, 0.9f, 3.0f * s);
        box(foot, "black_concrete", 0, 0.75f, -1.5f * s, 2.2f * s, 1.2f, 1.0f * s);
        box(foot, "blue_concrete", 0, 1.7f, 0.3f, 1.2f * s, 1.8f, 1.2f * s);

        strings = bones(6);
        for (Bone string : strings) box(string, "white_wool", 0, 0, 0, 0.07f, 0.07f, 1);
        places = new float[count][];
        ties = bones(count);
        pegs = bones(count);
        float turn = roll(0, TAU);
        for (int i = 0; i < count; i++) {
            places[i] = polar(turn + TAU * i / count, 7.4f);
            knots.add("peg" + i, places[i][0], 0.9f, places[i][1], 0.6f, cuts);
            box(ties[i], "iron_chain[axis=z]", 0, 0, 0, 0.35f, 0.35f, 1);
            box(pegs[i], "stripped_dark_oak_log", 0, 0.55f, 0, 0.45f, 1.1f, 0.45f);
            box(pegs[i], "iron_block", 0, 1.15f, 0, 0.6f, 0.14f, 0.6f);
            box(pegs[i], "red_wool", 0, 0.9f, 0, 0.55f, 0.24f, 0.55f);
        }
    }

    @Override
    protected int window() {
        return count * (cuts * 14 + 60) + 260;
    }

    @Override
    protected String task() {
        return "Punch the pegs and cut its strings";
    }

    @Override
    protected float yardRadius() {
        return 10.5f;
    }

    private int cutSoFar() {
        int down = 0;
        for (int i = 0; i < count; i++) if (knots.broken("peg" + i)) down++;
        return down;
    }

    @Override
    protected void work(int t, Frame f) {
        if (t >= stage.warn()) knots.declare(f);
        // It grows more frantic with every string it loses
        int pace = Math.max(26, every - cutSoFar() * 3);
        if (!roomFor(t) || t < moveAt + pace) return;
        moveAt = t;
        move = moves % 3;
        Actor prey = victim(moves++);
        int when = t + lead();
        if (move == 0) {
            footX = prey.pos.x;
            footZ = prey.pos.z;
            threats.add(new Hit.Circle(footX, footZ, 2.0f, 0, 3), when, 4);
        } else if (move == 1) {
            float dx = prey.pos.x, dz = prey.pos.z - STAGE;
            float length = Math.max(0.5f, (float) Math.hypot(dx, dz));
            kickX = dx / length * 18;
            kickZ = STAGE + dz / length * 18;
            threats.add(new Hit.Lane(0, STAGE, kickX, kickZ, 1.6f, 0, 0.7f), when, 4);
        } else {
            for (int k = 0; k < 34; k++) {
                threats.addUnmarked(new Hit.Ring(0, STAGE, 1.5f + k * 0.5f, 0.6f, 1.55f, 2.6f), when + k, 1);
            }
        }
    }

    @Override
    public void onStrike(String id, Actor by) {
        knots.strike(id, now);
    }

    @Override
    protected boolean done() {
        return knots.allBroken();
    }

    @Override
    protected void pose(int t, Frame f) {
        float rise = smooth(t / 26f);
        float high = 12 - 8 * (1 - rise);
        float limp = succeeded() ? smooth((t - succeededAt()) / 16f) : 0;
        float bounce = sin(t * 0.18f) * 0.35f * (1 - limp);
        float swayX = sin(t * 0.06f) * 1.2f * (1 - limp);
        put(f, control, swayX * 0.5f, high, STAGE).rotZ(sin(t * 0.09f) * 0.2f).rotY(sin(t * 0.04f) * 0.4f);
        float y = 6.2f + bounce - 8 * (1 - rise) - 3.6f * limp;
        put(f, torso, swayX, y, STAGE).rotZ(sin(t * 0.13f) * 0.14f + limp * 1.2f);
        put(f, head, swayX, y + 2.3f * stage.size() - limp * 1.4f, STAGE - limp * 1.2f).rotZ(sin(t * 0.21f) * 0.25f)
                .rotX(limp);
        float[][] joints = {{-1.3f, 0.9f}, {1.3f, 0.9f}, {-0.55f, -1.2f}, {0.55f, -1.2f}};
        for (int i = 0; i < 4; i++) {
            boolean dangling = knots.broken("peg" + i % count);
            float swing = dangling ? sin(t * 0.3f + i) * 0.12f : sin(t * 0.18f + i * 1.7f) * 0.8f;
            put(f, limbs[i], swayX + joints[i][0], y + joints[i][1], STAGE)
                    .rotZ((i % 2 == 0 ? -1 : 1) * (i < 2 ? 0.7f + swing * 0.6f : swing * 0.2f) * (1 - limp))
                    .rotX(i < 2 ? 0 : swing * 0.5f * (1 - limp));
        }
        for (int i = 0; i < 6; i++) {
            float topX = swayX * 0.5f + (i < 2 ? (i == 0 ? -2.6f : 2.6f) : i < 4 ? (i == 2 ? -0.8f : 0.8f) : 0);
            float topZ = STAGE + (i < 4 ? 0 : (i == 4 ? -1.8f : 1.8f));
            float endX = swayX + (i < 2 ? (i == 0 ? -2.6f : 2.6f) : i < 4 ? (i == 2 ? -0.6f : 0.6f) : 0);
            float endY = i < 2 ? y - 0.2f : i < 4 ? y - 2.6f : y + (i == 4 ? 3.0f : 1.0f);
            Frame.State string = stretch(f, strings[i], topX, high, topZ, endX, endY, STAGE);
            if (i < cutSoFar()) string.hide();
        }
        for (int i = 0; i < count; i++) {
            boolean cut = knots.broken("peg" + i);
            put(f, pegs[i], places[i][0], -1.4f * (1 - rise) - (cut ? 0.5f : 0), places[i][1])
                    .rotZ(cut ? 0.5 : 0);
            Frame.State tie = stretch(f, ties[i], places[i][0], 1.1f, places[i][1], swayX, y - (i % 2), STAGE);
            if (cut || t < 14) tie.hide();
            if (!cut && knots.health("peg" + i) < cuts && t % 6 == 0) {
                f.particle("CRIT", places[i][0], 1.2f, places[i][1], 6, 0.3f);
            }
        }

        boolean stomping = move == 0 && !succeeded() && t >= moveAt && t <= moveAt + lead() + 12;
        if (stomping && t < deadline()) {
            int when = moveAt + lead();
            float fall = smooth((t - (when - 7)) / 7f);
            float lift = smooth((t - when - 5) / 7f);
            put(f, foot, footX, 8 - 8 * fall + 7 * lift, footZ);
            if (t == when) {
                f.sound("entity.zombie.attack_wooden_door", footX, 0.5f, footZ, 3, 0.6f);
                f.particle("EXPLOSION", footX, 0.4f, footZ, 4, 1.0f);
            }
        } else {
            hide(f, foot);
        }
        if (!succeeded() && t == moveAt) {
            f.sound(move == 2 ? "block.note_block.flute" : "block.wooden_door.open", 0, 5, STAGE, 3,
                    move == 2 ? 0.6f : 0.5f);
        }
        if (!succeeded() && move == 1 && t >= moveAt + lead() && t < moveAt + lead() + 4) {
            for (int k = 1; k < 16; k++) {
                f.particle("SWEEP_ATTACK", kickX * k / 16f, 0.35f, STAGE + (kickZ - STAGE) * k / 16f, 1, 0);
            }
        }
        if (!succeeded() && move == 2) {
            int since = t - (moveAt + lead());
            if (since >= 0 && since < 34) {
                float r = 1.5f + since * 0.5f;
                for (int k = 0; k < 28; k++) {
                    double a = TAU * k / 28;
                    f.dust(0xFF5050, sin(a) * r, 2.0f, STAGE + cos(a) * r, 1, 0, 1.5f);
                }
            }
        }
        if (succeeded() && t == succeededAt()) {
            f.sound("entity.armor_stand.break", 0, 3, STAGE, 3, 0.6f);
            f.particle("DUST_PLUME", 0, 1, STAGE, 40, 1.5f);
        }
    }

    @Override
    protected Coach job(int t, Actor me) {
        if (t < stage.warn()) return Coach.NONE;
        return knots.coach(me, "Cut the strings");
    }
}
