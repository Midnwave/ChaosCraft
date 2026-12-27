package com.blockforge.chaoscraft.modes.devilsdream.attacks.unique;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static com.blockforge.chaoscraft.modes.devilsdream.attacks.display.Toys.*;

/**
 * An eye takes notes on how you get away. Every time it strikes where you are, and also where you
 * will be if you do again what you did last. Dodge a new way each time and it learns nothing.
 */
final class LearnsYourStep extends Omen {
    private static final float YARD = 9;

    private static final class Habit {
        float x, z, dirX, dirZ, speedX, speedZ;
        boolean moved, repeated;
    }

    private record Bite(float x, float z, int at) {}

    private final Map<UUID, Habit> habits = new HashMap<>();
    private final List<Bite> bites = new ArrayList<>();
    private final float[][] written = new float[12][2];
    private Bone eye, lid, stalk;
    private Bone[] spikes, notes;
    private int rounds, gap, first, taken, noted;
    private float radius;

    @Override
    protected void build() {
        rounds = count("rounds");
        gap = timed(stage.option("gap-ticks"), 30);
        first = Math.max(stage.warn(), lead());
        radius = stage.option("radius") * big();
        hold(Fence.circle(0, 0, YARD));

        stalk = bone();
        beam(stalk, "black_concrete", 0, 0, 1.2f, 0.4f, 2.2f, 0.3f, 0.9f);
        beam(stalk, "black_concrete", 0.4f, 2.2f, 0.3f, -0.2f, 3.6f, 0.4f, 0.65f);
        beam(stalk, "black_concrete", -0.2f, 3.6f, 0.4f, 0, 4.6f, 0, 0.45f);
        eye = bone();
        Decor.eyeball(eye, 1.3f, "red_concrete");
        lid = bone();
        box(lid, "black_wool", 0, 0, 0, 2.9f, 0.3f, 2.9f);
        spikes = bones(10);
        for (Bone spike : spikes) {
            beam(spike, "obsidian", 0, -0.2f, 0, 0, 1.9f, 0, 0.5f);
            for (int i = 0; i < 5; i++) {
                float a = TAU * i / 5;
                beam(spike, "crying_obsidian", sin(a) * 1.0f, -0.2f, cos(a) * 1.0f, sin(a) * 0.45f, 1.3f,
                        cos(a) * 0.45f, 0.28f);
            }
        }
        notes = bones(12);
        for (Bone note : notes) box(note, "red_wool", 0, 0.04f, 0, 0.28f, 0.05f, 0.28f);
    }

    @Override
    public int duration() {
        return first + (rounds - 1) * gap + 36;
    }

    @Override
    protected void step(int t, Frame f) {
        for (Actor actor : stage.actors) {
            Habit habit = habits.computeIfAbsent(actor.id, k -> {
                Habit made = new Habit();
                made.x = actor.pos.x;
                made.z = actor.pos.z;
                return made;
            });
            habit.speedX = habit.speedX * 0.6f + actor.velocity.x * 0.4f;
            habit.speedZ = habit.speedZ * 0.6f + actor.velocity.z * 0.4f;
        }
        if (taken < rounds && t == first + taken * gap - lead()) {
            for (Actor actor : stage.actors) strike(t, f, actor);
            taken++;
        }
        if (t == first + (rounds - 1) * gap + 14) {
            for (Actor actor : stage.actors) {
                Habit habit = habits.get(actor.id);
                if (habit != null && habit.moved && !habit.repeated) {
                    fear().soothe(actor);
                    f.notice("It never learned you", 0x80FF80);
                }
            }
        }
        if (t % 6 == 0 && t >= 6) {
            written[noted % notes.length][0] = stage.target.pos.x;
            written[noted % notes.length][1] = stage.target.pos.z;
            noted++;
        }
        scene(t, f);
    }

    private void strike(int t, Frame f, Actor actor) {
        Habit habit = habits.get(actor.id);
        float x = actor.pos.x;
        float z = actor.pos.z;
        float gone = (float) Math.hypot(x - habit.x, z - habit.z);
        if (taken > 0 && gone > 1) {
            float dirX = (x - habit.x) / gone;
            float dirZ = (z - habit.z) / gone;
            if (habit.moved && dirX * habit.dirX + dirZ * habit.dirZ > 0.5f) {
                habit.repeated = true;
                f.notice("It knew you'd go that way", 0xFF3030);
            }
            habit.dirX = dirX;
            habit.dirZ = dirZ;
            habit.moved = true;
        }
        habit.x = x;
        habit.z = z;
        book(t, x, z);

        float speed = (float) Math.hypot(habit.speedX, habit.speedZ);
        float[] guess;
        if (speed > 0.08f) {
            guess = within(x + habit.speedX * lead(), z + habit.speedZ * lead(), YARD - 0.4f);
        } else if (habit.moved) {
            guess = within(x + habit.dirX * 3, z + habit.dirZ * 3, YARD - 0.4f);
        } else {
            float a = roll(0, TAU);
            guess = within(x + sin(a) * 3, z + cos(a) * 3, YARD - 0.4f);
        }
        book(t, guess[0], guess[1]);
        // The very frightened are second-guessed the other way too
        if (habit.moved && fear().of(actor) >= 3) {
            float[] back = within(x - habit.dirX * 3.4f, z - habit.dirZ * 3.4f, YARD - 0.4f);
            book(t, back[0], back[1]);
        }
        f.sound("block.sculk_sensor.clicking", x, 1, z, 3f, 0.7f);
    }

    private void book(int t, float x, float z) {
        threats.add(new Hit.Circle(x, z, radius, 0, 2.6f), t + lead(), 5);
        bites.add(new Bite(x, z, t + lead()));
    }

    private void scene(int t, Frame f) {
        float rise = smooth(t / 24f);
        float ey = 4.8f - 6 * (1 - rise);
        put(f, stalk, 0, -5 * (1 - rise), YARD + 1.3f);
        Actor mark = stage.target;
        float yaw = (float) Math.atan2(mark.pos.x, mark.pos.z - (YARD + 1.3f));
        put(f, eye, sin(t * 0.04f) * 0.3f, ey, YARD + 1.3f).rotY(yaw + PI);
        boolean blink = taken > 0 && t - (first + (taken - 1) * gap - lead()) < 6;
        put(f, lid, 0, ey + (blink ? 0.3f : 1.5f), YARD + 1.3f);
        bites.removeIf(bite -> t > bite.at() + 10);
        int shown = 0;
        for (Bite bite : bites) {
            int since = t - bite.at();
            if (since < -3 || shown >= spikes.length) continue;
            float up = since < 0 ? (since + 3) / 3f : since < 5 ? 1 : 1 - (since - 5) / 5f;
            put(f, spikes[shown++], bite.x(), -2 * (1 - up), bite.z()).scale(radius / 1.7f, 1, radius / 1.7f);
            if (since == 0) f.sound("block.pointed_dripstone.land", bite.x(), 0, bite.z(), 2f, 0.6f);
        }
        while (shown < spikes.length) hide(f, spikes[shown++]);
        // Its notes: where you have been
        for (int i = 0; i < notes.length; i++) {
            Frame.State note = put(f, notes[i], written[i][0], 0, written[i][1]);
            if (i >= noted) note.hide();
        }
    }

    @Override
    protected Coach wish(int t, Actor me) {
        return me.distanceXZ(0, 0) > 4 ? Coach.go(0, 0, "Keep your options open") : Coach.NONE;
    }
}
