package com.blockforge.chaoscraft.modes.fluffy.attacks.unique;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.fluffy.attacks.dodge.FluffyShapes;
import com.blockforge.chaoscraft.modes.fluffy.attacks.kit.FluffyJob;

/**
 * Hold your breath. A bubble wand blows a bubble to stand perfectly still in, and a hat pin keeps
 * coming down to pop it with you inside. Every full breath is one hiccup gone.
 */
final class BreathBubble extends FluffyJob {
    private Bone wand, bubble, pin;
    private int breaths, need, every, next, held, taken, pinAt = -100, pins;
    private float turn, bx, bz, px, pz, radius;

    @Override
    protected void make() {
        size = stage.size();
        breaths = Math.round(stage.option("breaths"));
        need = Math.round(stage.option("hold-ticks"));
        every = Math.max(56, beat(stage.option("pin-every")));
        next = stage.warn() + beat(16);
        radius = 1.6f * size;
        turn = stage.random.nextFloat() * 6.28f;
        move();

        wand = bone();
        FluffyShapes.add(wand, "magenta_concrete", 0, 1.8f, 0, 0.4f, 3.6f, 0.4f);
        for (int i = 0; i < 14; i++) {
            double a = Math.PI * 2 * i / 14;
            wand.add(FluffyShapes.box("magenta_concrete", sin(a) * 1.4f, 4.9f + cos(a) * 1.4f, 0, 0.68f, 0.3f, 0.3f)
                    .rotZ(-a));
        }
        bubble = bone();
        FluffyShapes.at(bubble, Shapes.sphere("light_blue_stained_glass", radius, 40), 0, 0, 0);
        FluffyShapes.add(bubble, "white_concrete", radius * 0.45f, radius * 0.55f, -radius * 0.6f, 0.3f, 0.3f, 0.1f);
        pin = bone();
        FluffyShapes.add(pin, "iron_block", 0, 2.4f, 0, 0.22f, 4.6f, 0.22f);
        FluffyShapes.add(pin, "iron_block", 0, 0.1f, 0, 0.1f, 0.2f, 0.1f);
        FluffyShapes.ball(pin, "red_concrete", 0, 5.2f, 0, 0.8f);
    }

    /** The bubble drifts to a new place, well away from where the last one was. */
    private void move() {
        turn += 2.1f + stage.random.nextFloat() * 1.6f;
        bx = sin(turn) * 5.5f;
        bz = cos(turn) * 5.5f;
    }

    @Override
    protected float yardRadius() {
        return 10;
    }

    @Override
    protected int window() {
        return Math.round((breaths * (need * 3 + 80) + 120) * stage.speed());
    }

    @Override
    protected String task() {
        return "Hold your breath: stand still in the bubble";
    }

    @Override
    protected void work(int t, Frame f) {
        if (t < stage.warn()) return;
        for (Actor actor : stage.actors) {
            if (actor.still < 4 || actor.distanceXZ(bx, bz) > radius) continue;
            held++;
            if (held % 8 == 0) f.sound("block.note_block.flute", bx, 2, bz, 2f, 0.7f + held / (float) need);
            break;
        }
        if (held < need) return;
        held = 0;
        taken++;
        Hics.cure(stage);
        f.sound("entity.puffer_fish.blow_out", bx, 1, bz, 3f, 1.4f);
        f.particle("BUBBLE_POP", bx, 1.5f, bz, 60, 1.4f);
        f.particle("HEART", bx, 2, bz, 6, 0.8f);
        f.notice(taken + " / " + breaths + " deep breaths", 0x7CFF6B);
        if (taken < breaths) move();
    }

    @Override
    protected boolean done() {
        return taken >= breaths;
    }

    @Override
    protected void pose(int t, Frame f) {
        float rise = smooth(t / 16f);
        if (!succeeded() && t >= next && t < deadline() - 30) {
            next = t + every;
            pins++;
            px = bx;
            pz = bz;
            pinAt = t + beat(26);
            dangers.add(pinAt, pinAt + 3, new Hit.Circle(px, pz, 1.75f * size, 0, 3));
            f.sound("block.note_block.pling", px, 5, pz, 2f, 0.6f);
            if (pins % 2 == 0) {
                // The wand gives a hiccup of its own: a little wave along the floor
                Hics.hic(f, 0, 5, 9.5f);
                int start = pinAt + 12;
                float grow = Hics.ripple(0.32f, stage.speed());
                dangers.add(start, start + (int) (20 / grow),
                        tick -> new Hit.Ring(0, 10, 0.5f + (tick - start) * grow, 0.6f, 0, 0.7f));
            }
        }
        f.bone(wand).at(0, -6 * (1 - rise), 10);
        int since = t - pinAt;
        boolean popped = since >= 0 && since < 10 && Math.abs(px - bx) < 0.1f && Math.abs(pz - bz) < 0.1f;
        Frame.State ball = f.bone(bubble).at(bx, radius * 0.9f + sin(t * 0.12) * 0.12f, bz).rotY(t * 0.02).scale(rise);
        if (popped || succeeded()) ball.hide();

        Frame.State needle = f.bone(pin);
        if (since < -beat(26) || since > 8 || succeeded()) needle.hide();
        else {
            float drop = since >= 0 ? 0 : -since > 6 ? 5 + sin(t * 0.9) * 0.15f : -since * 5 / 6f;
            needle.at(px, drop, pz).scale(size);
            if (since == 0) {
                f.sound("entity.firework_rocket.blast", px, 1, pz, 2f, 1.6f);
                f.particle("CRIT", px, 0.4f, pz, 30, 0.9f);
            }
        }
        // How full the breath is, drawn round the floor under the bubble
        if (t % 3 == 0 && !succeeded()) {
            int filled = Math.round(24f * held / need);
            for (int i = 0; i < 24; i++) {
                double a = Math.PI * 2 * i / 24;
                f.dust(i < filled ? 0x7CFF6B : 0xFF9AD5, bx + sin(a) * radius, 0.15f, bz + cos(a) * radius, 1, 0, 1.3f);
            }
        }
        for (Hit hit : hazards(t)) {
            if (!(hit instanceof Hit.Ring ring) || t % 2 != 0) continue;
            for (int i = 0; i < 30; i++) {
                double a = Math.PI * 2 * i / 30;
                float x = ring.x() + sin(a) * ring.radius(), z = ring.z() + cos(a) * ring.radius();
                if (Math.hypot(x, z) <= yardRadius()) f.particle("BUBBLE_POP", x, 0.25f, z, 2, 0.1f);
            }
        }
    }

    @Override
    protected Coach job(int t, Actor me) {
        return Coach.run(bx, bz, "Into the bubble, then not a muscle");
    }
}
