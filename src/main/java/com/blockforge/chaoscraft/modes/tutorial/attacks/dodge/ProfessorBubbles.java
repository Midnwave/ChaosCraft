package com.blockforge.chaoscraft.modes.tutorial.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.List;

/**
 * Professor Bubbles teaches potions. Splash flasks (step out from under), a fizzy drink that fills the
 * yard with fumes (stand perfectly still), and a flash flask held up high (look away).
 */
class ProfessorBubbles extends Teacher {
    private static final float SPLASH = 2.3f;

    private Bone lab;
    private final Bone[] flasks = new Bone[3];
    private final Bone[] puddles = new Bone[3];
    private final Bone[] marks = new Bone[3];
    private Bone[] bubbles;
    private Bone flash;

    @Override
    public String model() {
        return "ero_witch";
    }

    @Override
    protected float baseScale() {
        return 1.3f;
    }

    @Override
    protected Act[] acts() {
        return new Act[]{
                new Act("throw_1", 60, 1.25f, 58, 72, 6f),
                new Act("drink", 50, 1.2f, 46, 54 + Math.round(stage.option("fume-ticks")), 5f),
                new Act("throw_2", 80, 1.5f, 52, 68, 5.5f)};
    }

    @Override
    protected void props() {
        lab = bone();
        String[] brews = {"lime_stained_glass", "magenta_stained_glass", "light_blue_stained_glass", "orange_stained_glass"};
        for (int i = 0; i < 4; i++) {
            double a = Math.PI / 4 + Math.PI / 2 * i;
            float x = sin(a) * (ARENA + 1.6f);
            float z = cos(a) * (ARENA + 1.6f);
            lab.add(Props.box("cauldron", x, 0.6f, z, 1.2f, 1.2f, 1.2f));
            lab.add(Props.box(brews[i], x, 1.25f, z, 0.95f, 0.15f, 0.95f));
            lab.add(Props.box("spruce_planks", x + 1.3f, 0.9f, z, 1f, 0.15f, 0.8f));
            lab.add(Props.box("spruce_fence", x + 1.3f, 0.45f, z, 0.6f, 0.9f, 0.6f));
            lab.add(Props.box(brews[(i + 1) % 4], x + 1.3f, 1.3f, z, 0.45f, 0.6f, 0.45f));
            lab.add(Props.box("glass", x + 1.3f, 1.75f, z, 0.2f, 0.35f, 0.2f));
        }
        for (Part part : Shapes.ring("purpur_block", ARENA + 0.3f, 48, 0.25f, 0.08f, 0.04f)) lab.add(part.ghost());
        for (int i = 0; i < 3; i++) {
            String brew = brews[i];
            flasks[i] = effect().addAll(Shapes.orb(brew, 0.42f));
            flasks[i].add(Props.box("glass", 0, 0.55f, 0, 0.22f, 0.4f, 0.22f));
            flasks[i].add(Props.box("oak_planks", 0, 0.8f, 0, 0.3f, 0.16f, 0.3f));
            Props.ghost(flasks[i]);
            puddles[i] = effect();
            for (Part part : Shapes.disc(brew, SPLASH, 0.14f, 0.1f, 5)) puddles[i].add(part.ghost());
            for (int k = 0; k < 7; k++) {
                double a = k * 0.9 + i;
                puddles[i].add(Props.box(brew, cos(a) * SPLASH * 0.7f, 0.5f + k % 3 * 0.3f, sin(a) * SPLASH * 0.7f,
                        0.35f, 0.35f, 0.35f).rotY(a));
            }
            marks[i] = effect();
            for (Part part : Shapes.ring("purple_concrete", SPLASH, 22, 0.18f, 0.07f, 0.05f)) marks[i].add(part.ghost());
        }
        bubbles = new Bone[24];
        for (int i = 0; i < bubbles.length; i++) {
            bubbles[i] = effect().add(Props.box(brews[2], 0, 0, 0, 0.55f, 0.55f, 0.55f));
            bubbles[i].add(Props.box("white_stained_glass", 0.1f, 0.1f, 0.1f, 0.2f, 0.2f, 0.2f));
        }
        flash = effect();
        flash.add(Props.box("glowstone", 0, 0, 0, 0.8f, 0.8f, 0.8f));
        for (int k = 0; k < 3; k++) {
            flash.add(Props.box("yellow_stained_glass", 0, 0, 0, 1.9f - k * 0.2f, 0.16f, 0.16f).rotZ(Math.PI / 3 * k));
            flash.add(Props.box("white_stained_glass", 0, 0, 0, 0.16f, 0.16f, 1.6f).rotY(Math.PI / 3 * k));
        }
    }

    @Override
    protected void scenery(int t, Frame f) {
        f.bone(lab).at(0, -4 * (1 - smooth(t / 20f)), 0);
    }

    @Override
    protected void plan(Turn turn) {
        if (turn.kind == 0) {
            // Where the two spare flasks land, either side of the aimed one
            turn.other.set(3.6f + stage.random.nextFloat() * 1.4f, stage.random.nextFloat() * 6.28f, 0);
        } else if (turn.kind == 2) {
            turn.other.set(turn.stand).lerp(turn.aim, 0.4f);
        }
    }

    private float[] landing(Turn turn, int i) {
        if (i == 0) return new float[]{turn.aim.x, turn.aim.z};
        double a = turn.other.y + (i == 1 ? 0 : 2.6);
        return new float[]{turn.aim.x + sin(a) * turn.other.x, turn.aim.z + cos(a) * turn.other.x};
    }

    private int fumes() {
        return beat(stage.option("fume-ticks"), 20);
    }

    @Override
    protected List<Hit> blow(Turn turn, int t) {
        int after = t - turn.strike();
        if (turn.kind == 0 && after >= 0 && after < 3) {
            float[] a = landing(turn, 0);
            float[] b = landing(turn, 1);
            float[] c = landing(turn, 2);
            return List.of(new Hit.Circle(a[0], a[1], SPLASH, 0, 2), new Hit.Circle(b[0], b[1], SPLASH, 0, 2),
                    new Hit.Circle(c[0], c[1], SPLASH, 0, 2));
        }
        if (turn.kind == 1 && after >= 0 && after < fumes()) {
            return List.of(new Hit.Motion(turn.stand.x, turn.stand.z, 18));
        }
        if (turn.kind == 2 && after >= 0 && after < 3) {
            return List.of(new Hit.Stare(turn.other.x, turn.other.z, turn.stand.x, turn.stand.z, 18));
        }
        return List.of();
    }

    @Override
    protected void perform(Turn turn, int into, Frame f) {
        int after = into - turn.hit;
        float x = turn.stand.x;
        float z = turn.stand.z;
        if (turn.kind == 0) {
            int release = Math.max(2, turn.hit - beat(18, 14));
            if (into == 0) f.sound("entity.witch.ambient", x, 2, z, 3f, 1f);
            if (into == release) f.sound("entity.witch.throw", x, 3, z, 3f, 0.9f);
            for (int i = 0; i < 3; i++) {
                float[] to = landing(turn, i);
                if (after < 0) put(f, marks[i]).at(to[0], 0, to[1]);
                if (into >= release && after < 0) {
                    float u = (into - release) / (float) (turn.hit - release);
                    put(f, flasks[i]).at(lerp(x, to[0], u), 3 * (1 - u) + sin(u * Math.PI) * 3, lerp(z, to[1], u))
                            .rotX(u * 8);
                }
                if (after >= 0 && after < 12) {
                    put(f, puddles[i]).at(to[0], after < 6 ? 0 : -(after - 6) * 0.15f, to[1]);
                }
                if (after == 0) {
                    f.sound("entity.splash_potion.break", to[0], 0, to[1], 3f, 0.8f + i * 0.2f);
                    f.particle("SPLASH", to[0], 0.5f, to[1], 40, 1.2f);
                    f.particle("WITCH", to[0], 0.7f, to[1], 25, 1.2f);
                }
            }
        } else if (turn.kind == 1) {
            if (into == 0) {
                f.sound("entity.generic.drink", x, 2, z, 3f, 1f);
                f.notice("Fizzing fumes: stand still!", 0x60D0FF);
            }
            if (after == -10) f.sound("entity.player.burp", x, 2, z, 3f, 1.2f);
            if (after == 0) f.sound("block.brewing_stand.brew", x, 2, z, 3f, 1.4f);
            if (into > turn.hit - 16 && after < fumes() + 8) {
                for (int i = 0; i < bubbles.length; i++) {
                    float grow = smooth((into - turn.hit + 16 - i % 6) / 10f);
                    float r = (1.2f + i % 6 * 1.3f) * grow;
                    double a = i * 2.4 + 0.02 * into;
                    put(f, bubbles[i]).at(x + cos(a) * r, 0.5f + (i * 7 % 10) * 0.28f + sin(into * 0.2 + i) * 0.15f,
                            z + sin(a) * r).scale(Math.max(0.05f, grow));
                }
                if (into % 4 == 0 && after >= 0) f.particle("BUBBLE_POP", x, 1.5f, z, 30, 3f);
                if (after >= 0 && into % 5 == 0) f.dust(0x60D0FF, x, 1, z, 30, 4f, 1.6f);
            }
            if (after == fumes()) f.sound("block.bubble_column.upwards_inside", x, 1, z, 3f, 1.2f);
        } else {
            float fx = turn.other.x;
            float fz = turn.other.z;
            if (into == 0) {
                f.sound("entity.witch.celebrate", x, 2, z, 3f, 1.1f);
                f.notice("Flash flask: look away!", 0xFFD040);
            }
            if (after < 4) {
                float grow = smooth(into / (float) turn.hit);
                put(f, flash).at(fx, 1 + 3.2f * smooth(into / 20f), fz).scale(0.4f + grow * 0.8f + (after >= 0 ? 1 : 0))
                        .rotY(into * 0.3);
                if (after < 0 && into % 5 == 0) f.sound("block.note_block.chime", fx, 4, fz, 3f, 0.6f + grow * 1.2f);
                if (after < 0 && into % 3 == 0) f.particle("END_ROD", fx, 4.2f, fz, 2, 0.5f);
            }
            if (after == 0) {
                f.sound("entity.firework_rocket.large_blast", fx, 4, fz, 3f, 1.5f);
                f.sound("block.beacon.activate", fx, 4, fz, 2f, 2f);
                f.particle("END_ROD", fx, 4.2f, fz, 80, 1.5f);
                f.particle("FIREWORK", fx, 4.2f, fz, 40, 0.8f);
            }
        }
    }
}
