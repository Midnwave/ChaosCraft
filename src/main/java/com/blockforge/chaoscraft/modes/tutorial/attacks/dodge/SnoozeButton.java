package com.blockforge.chaoscraft.modes.tutorial.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;
import org.joml.Vector3f;

import java.util.List;

/**
 * A giant alarm clock hops into your pen and starts counting down. Run up and punch its red button
 * before it goes off, or its ring knocks over everything in the pen.
 */
class SnoozeButton extends Lesson {
    private static final float PEN = 7f;

    private Bone body, hand, bells, button, hammer;
    private int count, hop, countdown, rest;
    private final Vector3f[] spots = new Vector3f[9];
    private final boolean[] snoozed = new boolean[9];
    private boolean clicked;

    @Override
    protected void build() {
        count = Math.round(stage.option("alarms"));
        hop = beat(16, 12);
        countdown = beat(stage.option("countdown-ticks"), 44);
        rest = beat(20, 14);
        spots[0] = new Vector3f(0, 0, 9);

        // The face looks along +z
        body = bone();
        for (int i = 0; i < 4; i++) {
            body.add(Props.box("light_blue_concrete", 0, 2f, 0, 2.5f, 2.5f, 0.8f + i * 0.002f).rotZ(Math.PI / 8 * i));
            body.add(Props.box("white_concrete", 0, 2f, 0.44f + i * 0.002f, 1.95f, 1.95f, 0.06f).rotZ(Math.PI / 8 * i));
        }
        for (int i = 0; i < 12; i++) {
            double a = Math.PI * 2 * i / 12;
            body.add(Props.box("black_concrete", sin(a) * 0.95f, 2f + cos(a) * 0.95f, 0.5f, 0.1f, 0.22f, 0.05f).rotZ(-a));
        }
        for (int side = -1; side <= 1; side += 2) {
            body.add(Props.beam("iron_block", side * 0.7f, 0.9f, 0, side * 1.25f, 0, 0.2f, 0.3f));
            body.add(Props.box("iron_block", side * 0.75f, 3.25f, 0, 0.14f, 0.5f, 0.14f).rotZ(-side * 0.5));
        }
        hand = bone();
        hand.add(Props.box("red_concrete", 0, 0.38f, 0, 0.12f, 0.9f, 0.05f));
        hand.add(Props.box("black_concrete", 0, 0, 0.02f, 0.24f, 0.24f, 0.05f));
        bells = bone();
        for (int side = -1; side <= 1; side += 2) {
            for (Part part : Shapes.orb("gold_block", 0.55f)) {
                part.center.set(side * 1.0f, 3.65f, 0);
                bells.add(part.ghost());
            }
        }
        hammer = bone();
        hammer.add(Props.box("iron_block", 0, 0.5f, 0, 0.12f, 0.9f, 0.12f));
        hammer.add(Props.box("black_concrete", 0, 1.0f, 0, 0.4f, 0.3f, 0.3f));
        button = bone();
        button.add(Props.box("gray_concrete", 0, 0, 0, 0.9f, 0.9f, 0.2f));
        button.add(Props.box("red_concrete", 0, 0, 0.25f, 0.65f, 0.65f, 0.35f).glow(0xFF3030));
    }

    @Override
    public Fence fence(int t) {
        return Fence.circle(0, 0, PEN);
    }

    private int cycle() {
        return hop + countdown + rest;
    }

    private int lock(int i) {
        return Math.max(4, stage.warn() - hop - countdown / 2) + i * cycle();
    }

    private int ring(int i) {
        return lock(i) + hop + countdown;
    }

    private int current(int t) {
        int i = 0;
        while (i < count - 1 && t >= lock(i + 1)) i++;
        return i;
    }

    @Override
    public int duration() {
        return ring(count - 1) + rest + 16;
    }

    @Override
    protected List<Hit> danger(int t) {
        for (int i = 0; i < count; i++) {
            if (!snoozed[i] && t >= ring(i) && t < ring(i) + 3) return List.of(new Hit.Circle(0, 0, PEN + 3, 0, 5));
        }
        return List.of();
    }

    @Override
    public void onStrike(String id, Actor by) {
        for (int i = 0; i < count; i++) {
            if (id.equals("snooze" + i) && !snoozed[i]) {
                snoozed[i] = true;
                clicked = true;
                replan();
            }
        }
    }

    /** Where the button is: on the clock's front, turned toward the player. */
    private Vector3f front(Vector3f clock, float yaw) {
        return new Vector3f(clock.x + sin(yaw) * 0.75f, 1.3f, clock.z + cos(yaw) * 0.75f);
    }

    @Override
    protected void show(int t, Frame f) {
        int i = current(t);
        if (t == lock(i)) {
            Vector3f p = stage.target.pos;
            double a = Math.atan2(-p.x, -p.z) + stage.random.nextDouble() * 2 - 1;
            Vector3f spot = new Vector3f(p.x + sin(a) * 4.5f, 0, p.z + cos(a) * 4.5f);
            Fence.circle(0, 0, PEN - 1.5f).hold(spot);
            spots[i + 1] = spot;
            f.sound("block.note_block.hat", spot.x, 1, spot.z, 3f, 1f);
        }
        Vector3f from = spots[i];
        Vector3f to = spots[i + 1] == null ? from : spots[i + 1];
        float u = smooth((t - lock(i)) / (float) hop);
        Vector3f at = new Vector3f(from).lerp(to, u);
        float y = 4 * 2f * u * (1 - u) - 5 * (1 - smooth(t / 14f));
        y -= 5 * smooth((t - ring(count - 1) - rest) / 16f);
        float yaw = (float) Math.atan2(stage.target.pos.x - at.x, stage.target.pos.z - at.z);
        int into = t - lock(i) - hop;
        boolean counting = into >= 0 && t < ring(i) && !snoozed[i];
        boolean ringing = !snoozed[i] && t >= ring(i) && t < ring(i) + 14;
        float shake = ringing ? sin(t * 2.6) * 0.16f : 0;
        f.bone(body).at(at.x, y, at.z).rotY(yaw).rotZ(shake);
        f.bone(bells).at(at.x, y, at.z).rotY(yaw).rotZ(shake);
        float sweep = clamp01(into / (float) countdown);
        f.bone(hand).at(at.x + sin(yaw) * 0.55f, y + 2f, at.z + cos(yaw) * 0.55f).rotY(yaw).rotZ(-sweep * Math.PI * 2);
        f.bone(hammer).at(at.x, y + 3.1f, at.z).rotY(yaw).rotZ(ringing ? sin(t * 2.6) * 0.8f : shake);
        Vector3f press = front(at, yaw);
        Frame.State knob = f.bone(button).at(press.x, y + press.y, press.z).rotY(yaw);
        if (snoozed[i]) knob.scale(1, 1, 0.35f);
        if (counting) {
            f.target("snooze" + i, press.x, press.y, press.z, 0.8f);
            int every = sweep > 0.7f ? 5 : 10;
            if (into % every == 0) f.sound("block.note_block.hat", at.x, 2, at.z, 3f, sweep > 0.7f ? 2f : 1.2f);
            if (into == 0) f.notice("Punch the button!", 0xFF5040);
            if (t % 8 == 0) f.dust(0xFF3030, press.x, 1.3f, press.z, 4, 0.4f, 1.4f);
            if (t >= ring(i) - 40 && t % 4 == 0) f.warn(new Hit.Circle(0, 0, PEN, 0, 5), 0xFF4030);
        }
        if (clicked) {
            clicked = false;
            f.sound("block.lever.click", at.x, 1, at.z, 3f, 0.8f);
            f.sound("block.note_block.chime", at.x, 2, at.z, 3f, 1.2f);
            f.particle("HAPPY_VILLAGER", at.x, 2.5f, at.z, 20, 1.2f);
        }
        if (snoozed[i] && t % 10 == 0 && t < ring(i)) f.particle("CLOUD", at.x, 4.2f, at.z, 1, 0.2f);
        if (!snoozed[i] && t == ring(i)) {
            for (int k = 0; k < 3; k++) f.sound("block.bell.use", at.x, 3, at.z, 3f, 1f + k * 0.4f);
            f.sound("entity.generic.explode", at.x, 1, at.z, 1f, 1.4f);
            for (int k = 0; k < 16; k++) {
                double a = Math.PI * 2 * k / 16;
                f.particle("NOTE", sin(a) * 4, 1, cos(a) * 4, 2, 0.6f);
                f.particle("CLOUD", sin(a) * 6, 0.4f, cos(a) * 6, 4, 0.5f);
            }
        }
        if (t == duration() - 14) f.sound("entity.player.levelup", 0, 1, 0, 1.5f, 1.4f);
    }

    @Override
    public Coach coach(int t, Actor me) {
        int i = current(t);
        if (spots[i + 1] == null || snoozed[i] || t >= ring(i) || t < lock(i) + hop) {
            return new Coach(null, null, false, false, false, "Watch for the clock");
        }
        Vector3f spot = spots[i + 1];
        String id = "snooze" + i;
        if (me.distanceXZ(spot.x, spot.z) <= 3f) {
            return new Coach(null, null, false, false, false, "Punch it!").lookingAt(spot.x, spot.z).striking(id);
        }
        return Coach.run(spot.x, spot.z, "Run up and punch the red button").striking(id);
    }
}
