package com.blockforge.chaoscraft.modes.tutorial.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

/**
 * The exam owl sits with its head turned away. When it swings round and its eyes go red, do not move a
 * muscle. Sometimes it only half turns, to catch out the jumpy.
 */
class ProctorOwl extends Lesson {
    private static final float AT = 8f;

    private record Look(int turn, int from, int until, boolean real) {}

    private final List<Look> looks = new ArrayList<>();
    private Bone perch, body, head, redEyes;
    private final Bone[] wings = new Bone[2];
    private int turning;

    @Override
    protected void build() {
        turning = beat(22, 16);
        int watch = beat(stage.option("watch-ticks"), 20);
        int wanted = Math.round(stage.option("looks"));
        int at = Math.max(4, stage.warn() - turning);
        for (int i = 0; i < wanted; i++) {
            // A fake now and then, never first
            if (i > 0 && stage.random.nextFloat() < 0.45f) {
                looks.add(new Look(at, at + 10, at + 10, false));
                at += 24 + stage.random.nextInt(10);
            }
            int from = at + turning;
            int until = from + watch + stage.random.nextInt(10);
            looks.add(new Look(at, from, until, true));
            at = until + beat(34, 24) + stage.random.nextInt(24);
        }

        perch = bone();
        perch.add(Props.box("stripped_oak_log", 0, 1.3f, 0, 0.9f, 2.6f, 0.9f));
        perch.add(Props.box("stripped_oak_log[axis=x]", 0, 2.55f, 0, 4.2f, 0.45f, 0.6f));
        perch.add(Props.box("oak_leaves", -2.3f, 2.8f, 0, 0.9f, 0.7f, 0.9f));
        perch.add(Props.box("oak_leaves", 2.3f, 2.8f, 0, 0.9f, 0.7f, 0.9f));
        perch.add(Props.box("bookshelf", 0, 0.45f, 0, 2f, 0.9f, 2f));
        body = bone();
        body.add(Props.box("brown_wool", 0, 4.0f, 0, 2.2f, 2.5f, 1.7f));
        body.add(Props.box("white_wool", 0, 3.85f, -0.82f, 1.4f, 1.9f, 0.12f));
        for (int i = 0; i < 3; i++) {
            body.add(Props.box("stripped_oak_wood", (i % 2 == 0 ? -0.2f : 0.2f), 3.3f + i * 0.5f, -0.9f,
                    0.5f, 0.12f, 0.08f));
        }
        for (int side = -1; side <= 1; side += 2) {
            body.add(Props.box("orange_concrete", side * 0.5f, 2.82f, -0.7f, 0.55f, 0.22f, 0.7f));
            Bone wing = bone();
            wing.add(Props.box("brown_terracotta", side * 0.2f, -0.9f, 0, 0.4f, 1.9f, 1.3f));
            wing.add(Props.box("brown_wool", side * 0.25f, -1.9f, 0.2f, 0.3f, 0.5f, 0.8f));
            wings[(side + 1) / 2] = wing;
        }
        // The head's face is on its -z side, toward the class
        head = bone();
        head.add(Props.box("brown_wool", 0, 0, 0, 2.5f, 1.7f, 1.9f));
        head.add(Props.box("stripped_oak_wood", 0, -0.05f, -0.92f, 2.2f, 1.3f, 0.14f));
        for (int side = -1; side <= 1; side += 2) {
            head.add(Props.box("white_concrete", side * 0.55f, 0.1f, -1.02f, 0.85f, 0.85f, 0.1f));
            head.add(Props.box("black_concrete", side * 0.55f, 0.1f, -1.09f, 0.36f, 0.36f, 0.08f));
            head.add(Props.box("black_concrete", side * 0.55f, 0.65f, -1.05f, 1.0f, 0.14f, 0.14f).rotZ(side * 0.18));
            head.add(Props.box("brown_wool", side * 0.95f, 1.1f, 0, 0.5f, 0.8f, 0.5f).rotZ(-side * 0.35));
        }
        head.add(Props.box("orange_concrete", 0, -0.35f, -1.1f, 0.32f, 0.5f, 0.3f));
        head.add(Props.box("black_concrete", 0, 1.0f, 0, 2.0f, 0.14f, 1.6f));
        head.add(Props.box("gold_block", 0.9f, 0.9f, -0.5f, 0.14f, 0.55f, 0.14f));
        redEyes = bone();
        for (int side = -1; side <= 1; side += 2) {
            redEyes.add(Props.box("red_concrete", side * 0.55f, 0.1f, -1.16f, 0.62f, 0.62f, 0.08f).glow(0xFF2020));
        }
    }

    @Override
    public int duration() {
        return looks.getLast().until() + 34;
    }

    @Override
    protected List<Hit> danger(int t) {
        for (Look look : looks) {
            if (look.real() && t >= look.from() && t < look.until()) return List.of(new Hit.Motion(0, 0, 14));
        }
        return List.of();
    }

    @Override
    protected void show(int t, Frame f) {
        float rise = smooth(t / 20f);
        float sink = -6 * (1 - rise);
        // How far round the head is: 0 turned away, 1 staring at you
        float turn = 0;
        boolean watching = false;
        for (Look look : looks) {
            if (!look.real()) {
                if (t >= look.turn() && t < look.turn() + 20) turn = 0.45f * sin((t - look.turn()) / 20f * Math.PI);
                if (t == look.turn()) f.sound("block.note_block.flute", 0, 5, AT, 3f, 0.6f);
                continue;
            }
            if (t >= look.turn() && t < look.from()) turn = smooth((t - look.turn()) / (float) turning);
            if (t >= look.from() && t < look.until()) {
                turn = 1;
                watching = true;
            }
            if (t >= look.until() && t < look.until() + 10) turn = 1 - smooth((t - look.until()) / 10f);
            if (t == look.turn()) f.sound("block.note_block.flute", 0, 5, AT, 3f, 0.6f);
            if (t == look.turn() + 8) f.sound("block.note_block.flute", 0, 5, AT, 3f, 0.5f);
            if (t == look.from() - 4) f.sound("block.bell.use", 0, 5, AT, 3f, 1.6f);
            if (t == look.from()) f.notice("FREEZE!", 0xFF3030);
            if (t == look.until()) f.sound("block.note_block.chime", 0, 5, AT, 3f, 1.4f);
        }
        float breathe = sin(t * 0.1) * 0.03f;
        f.bone(perch).at(0, sink, AT);
        f.bone(body).at(0, sink + breathe, AT);
        f.bone(head).at(0, sink + 5.95f + breathe, AT).rotY((1 - turn) * Math.PI);
        Frame.State eyes = f.bone(redEyes);
        if (watching) eyes.at(0, sink + 5.95f + breathe, AT);
        else eyes.hide();
        for (int i = 0; i < 2; i++) {
            float flare = watching ? 0.5f + sin(t * 0.6) * 0.05f : 0;
            f.bone(wings[i]).at((i == 0 ? -1 : 1) * 1.15f, sink + 5.0f, AT).rotZ((i == 0 ? -1 : 1) * flare);
        }
        if (watching && t % 6 == 0) {
            f.dust(0xFF2020, -0.55f, 6.05f, AT - 1.3f, 2, 0.1f, 1.5f);
            f.dust(0xFF2020, 0.55f, 6.05f, AT - 1.3f, 2, 0.1f, 1.5f);
        }
        if (t == duration() - 24) f.sound("entity.player.levelup", 0, 1, 0, 1.5f, 1.4f);
    }

    @Override
    public int immunityTicks() {
        return 25;
    }
}
