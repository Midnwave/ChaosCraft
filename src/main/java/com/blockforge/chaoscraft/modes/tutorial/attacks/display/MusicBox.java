package com.blockforge.chaoscraft.modes.tutorial.attacks.display;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.List;

/**
 * A giant music box has run down. Stand in the glowing circle to wind it up while the ballerina
 * twirls and flings her ribbon round the floor. Jump the ribbon.
 */
class MusicBox extends ToyJob {
    private static final float BOX_Z = 4.5f;

    private Bone box, lid, dancer, key;
    private Bone pad, padDone;
    private Tasks.Charge[] charges;
    private int turns, hold, gap, active;
    private float pads;
    private int woundAt = -100;

    @Override
    protected void make() {
        turns = Math.round(stage.option("turns"));
        hold = beat(stage.option("hold-ticks"), 30);
        gap = beat(stage.option("ring-gap"), 30);
        pads = stage.option("pad-size");
        // Round the box, in an order that makes you walk
        float side = stage.random.nextBoolean() ? 1 : -1;
        double[] angles = {100 * side, -40 * side, -100 * side};
        charges = new Tasks.Charge[turns];
        for (int i = 0; i < turns; i++) {
            double a = Math.toRadians(angles[i]);
            charges[i] = new Tasks.Charge(sin(a) * 4, BOX_Z + cos(a) * 4, pads, hold);
        }

        box = bone();
        box.add(Toy.box("pink_concrete", 0, 0.7f, BOX_Z, 2.8f, 1.3f, 2.8f));
        box.add(Toy.box("gold_block", 0, 0.1f, BOX_Z, 3.0f, 0.2f, 3.0f));
        box.add(Toy.box("gold_block", 0, 1.38f, BOX_Z, 2.9f, 0.12f, 2.9f));
        for (int k = -1; k <= 1; k += 2) {
            for (int j = -1; j <= 1; j += 2) {
                Toy.ball(box, "gold_block", k * 1.4f, 0.12f, BOX_Z + j * 1.4f, 0.24f);
            }
            box.add(Toy.box("white_concrete", k * 0.7f, 0.75f, BOX_Z - 1.42f, 0.4f, 0.4f, 0.05f).rotZ(Math.PI / 4));
        }
        lid = bone();
        // Hinged along its near edge, which is the bone's origin
        lid.add(Toy.box("pink_concrete", 0, 1.35f, 0, 2.9f, 2.7f, 0.22f));
        lid.add(Toy.box("light_blue_stained_glass", 0, 1.35f, -0.13f, 2.3f, 2.1f, 0.05f));
        lid.add(Toy.box("gold_block", 0, 2.75f, 0, 3.0f, 0.14f, 0.3f));
        dancer = bone();
        Toy.disc(dancer, "white_wool", 0, 0.75f, 0, 0.9f, 0.12f);
        Toy.disc(dancer, "pink_stained_glass", 0, 0.88f, 0, 0.65f, 0.1f);
        dancer.add(Toy.box("white_concrete", 0.12f, 0.36f, 0, 0.16f, 0.72f, 0.16f));
        dancer.add(Toy.box("white_concrete", -0.2f, 0.45f, -0.25f, 0.16f, 0.16f, 0.7f));
        dancer.add(Toy.box("pink_concrete", 0, 1.3f, 0, 0.45f, 0.75f, 0.34f));
        dancer.add(Toy.box("birch_planks", 0, 1.9f, 0, 0.45f, 0.45f, 0.45f));
        dancer.add(Toy.box("brown_wool", 0, 2.18f, -0.08f, 0.52f, 0.22f, 0.5f));
        Toy.ball(dancer, "brown_wool", 0, 2.36f, -0.12f, 0.18f);
        for (int k = -1; k <= 1; k += 2) {
            dancer.add(Toy.beam("birch_planks", k * 0.25f, 1.55f, 0, k * 0.75f, 2.1f, 0, 0.13f));
        }
        key = bone();
        key.add(Toy.box("gold_block", 0.35f, 0, 0, 0.7f, 0.2f, 0.2f));
        for (int k = -1; k <= 1; k += 2) {
            Toy.ring(key, "gold_block", 0.95f, k * 0.45f, 0, 0.32f, 8, 0.16f, 0.16f);
        }
        key.add(Toy.box("gold_block", 0.95f, 0, 0, 0.22f, 0.9f, 0.16f));
        pad = bone();
        Toy.ring(pad, "gold_block", 0, 0.06f, 0, pads, 20, 0.22f, 0.08f);
        Toy.disc(pad, "yellow_stained_glass", 0, 0.03f, 0, pads * 0.85f, 0.05f);
        padDone = bone();
        Toy.ring(padDone, "lime_concrete", 0, 0.06f, 0, pads, 20, 0.22f, 0.08f);
    }

    @Override
    protected float yardRadius() {
        return 11;
    }

    @Override
    protected int window() {
        return Math.round(turns * (stage.option("hold-ticks") + 75)) + 100;
    }

    @Override
    protected String task() {
        return "Stand in the circle and wind it up";
    }

    /** How far out the ribbon ring is. It starts inside the box, never under anyone. */
    private float ribbon(int u) {
        return 0.3f + (u % gap) * 0.23f * stage.speed();
    }

    @Override
    protected List<Hit> hazards(int t) {
        int u = t - stage.warn() - 10;
        if (u < 0) return List.of();
        float radius = ribbon(u);
        return radius > 14 ? List.of() : List.of(new Hit.Ring(0, BOX_Z, radius, 0.4f, 0, 0.45f));
    }

    @Override
    protected void work(int t, Frame f) {
        if (t < stage.warn()) return;
        if (charges[active].update(stage.actors)) {
            Tasks.Charge c = charges[active];
            if (t % 5 == 0) {
                f.sound("block.note_block.bit", 0, 2, BOX_Z, 2f, 0.7f + c.fraction() * 1.2f);
                f.particle("WAX_ON", c.x, 0.6f, c.z, 4, pads * 0.5f);
            }
        }
        if (charges[active].full()) {
            woundAt = t;
            f.sound("block.note_block.chime", 0, 3, BOX_Z, 3f, 1.2f + active * 0.3f);
            if (active < turns - 1) {
                active++;
                f.notice("Now the next circle!", 0xFFD040);
            }
        }
    }

    @Override
    protected boolean done() {
        return charges[turns - 1].full();
    }

    @Override
    protected void show(int t, Frame f) {
        float down = sunk(t);
        f.bone(box).at(0, -down, 0);
        float shut = !succeeded() && t >= deadline() ? smooth((t - deadline()) / 4f) : 0;
        f.bone(lid).at(0, 1.45f - down, BOX_Z + 1.4f).rotX(lerp(0.3f, -1.57f, shut));
        float filled = 0;
        for (Tasks.Charge c : charges) filled += c.fraction();
        boolean playing = succeeded() || charges[active].fraction() > 0;
        float twirl = succeeded() ? (t - succeededAt()) * 0.3f : t * 0.06f + filled * 3;
        f.bone(dancer).at(0, 1.45f - down, BOX_Z).rotY(twirl);
        f.bone(key).at(1.45f, 0.8f - down, BOX_Z).rotX(filled * Math.PI * 3);
        Tasks.Charge c = charges[active];
        if (!succeeded() && t < deadline()) {
            f.bone(pad).at(c.x, sunk(t) * -1, c.z).rotY(t * 0.03);
            if (t % 8 == 0) {
                for (int i = 0; i < 12; i++) {
                    double a = Math.PI * 2 * i / 12;
                    if (i / 12f < c.fraction()) f.dust(0x60FF60, c.x + sin(a) * pads, 0.5f, c.z + cos(a) * pads, 1, 0, 1.3f);
                }
            }
            hide(f, padDone);
        } else {
            f.bone(padDone).at(c.x, 0, c.z);
            hide(f, pad);
        }
        if (playing && t % 6 == 0 && (succeeded() || t - woundAt < 30)) {
            f.sound("block.note_block.chime", 0, 2, BOX_Z, 2f, 0.8f + ((t / 6) * 5 % 8) * 0.15f);
            f.particle("NOTE", sin(t) * 1.5f, 3, BOX_Z + cos(t) * 1.5f, 3, 0.4f);
        }
        int u = t - stage.warn() - 10;
        if (!succeeded() && u >= 0 && u % gap == 0 && t < deadline()) {
            f.sound("item.trident.riptide_1", 0, 2, BOX_Z, 1f, 1.8f);
            f.particle("CHERRY_LEAVES", 0, 1.5f, BOX_Z, 30, 1.5f);
        }
        if (!succeeded() && t < deadline() && u >= 0) {
            float radius = ribbon(u);
            if (radius > 1.5f && radius <= 14 && t % 2 == 0) {
                for (int i = 0; i < 24; i++) {
                    double a = Math.PI * 2 * i / 24 + t * 0.05;
                    f.dust(0xFF70C0, sin(a) * radius, 0.3f, BOX_Z + cos(a) * radius, 1, 0, 1.2f);
                }
            }
        }
    }

    @Override
    protected Coach goal(int t, Actor me) {
        Tasks.Charge c = charges[active];
        if (me.distanceXZ(c.x, c.z) < 0.5f) return new Coach(null, null, false, false, false, "Keep winding");
        return c.coach("Stand in the circle");
    }
}
