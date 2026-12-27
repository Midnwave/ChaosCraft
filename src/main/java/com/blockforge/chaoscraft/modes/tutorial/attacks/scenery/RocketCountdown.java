package com.blockforge.chaoscraft.modes.tutorial.attacks.scenery;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.tutorial.attacks.display.Toy;
import com.blockforge.chaoscraft.modes.tutorial.attacks.display.ToyJob;

import java.util.*;

/**
 * Launch day. Big numbered buttons stand round the rocket: punch them counting down to lift off, while
 * steam bursts out of the ground around you.
 */
class RocketCountdown extends ToyJob {
    private static final float YARD = 13f;
    private static final float ROCKET_Z = 9.5f;
    private static final float RING = 6.8f;
    private static final int VENTS = 6;

    private Tasks.WeakPoints buttons = new Tasks.WeakPoints();
    private Bone pad, rocket;
    private Bone[] stands, lamps, grates;
    private float[][] at;
    private int count, launches, launch, gap, fuse, liftedAt = -100, wrongAt = -100;
    private float vent;
    private final List<float[]> vents = new ArrayList<>();

    @Override
    protected void make() {
        count = Math.round(stage.option("numbers"));
        launches = Math.round(stage.option("launches"));
        gap = beat(stage.option("vent-gap"), 22);
        fuse = beat(34, 28);
        vent = stage.option("vent-size") * stage.size();
        stands = new Bone[count];
        lamps = new Bone[count];
        at = new float[count][];
        for (int i = 0; i < count; i++) {
            Bone stand = bone();
            Toy.round(stand, "polished_andesite", 0, 0, 0, 0.55f, 0.9f);
            Toy.round(stand, "red_concrete", 0, 0.9f, 0, 0.75f, 0.2f);
            stand.add(Toy.box("iron_block", 0, 1.45f, 0.15f, 0.12f, 0.9f, 0.12f));
            stand.add(Toy.box("white_concrete", 0, 2.45f, 0.2f, 1.25f, 1.45f, 0.14f));
            Toy.number(stand, i + 1, 0, 2.45f, 0.08f, 0.24f, "black_concrete");
            stands[i] = stand;
            lamps[i] = bone();
            Toy.ring(lamps[i], "lime_concrete", 0, 0.12f, 0, 1.0f, 12, 0.18f, 0.1f);
        }
        shuffle();

        pad = bone();
        Toy.round(pad, "smooth_stone", 0, 0, ROCKET_Z, 2.4f, 0.3f);
        for (int k = -1; k <= 1; k += 2) {
            pad.add(Toy.box("iron_block", k * 2.1f, 3.2f, ROCKET_Z + 0.6f, 0.2f, 6.4f, 0.2f));
            for (int h = 1; h <= 5; h += 2) {
                pad.add(Toy.box("yellow_concrete", k * 1.6f, h + 0.2f, ROCKET_Z + 0.6f, 0.9f, 0.12f, 0.12f));
            }
        }
        rocket = bone();
        for (int i = 0; i < 4; i++) {
            Toy.round(rocket, i == 2 ? "red_concrete" : "white_concrete", 0, 1.0f + i * 1.2f, 0, 0.9f, 1.2f);
        }
        Toy.round(rocket, "red_concrete", 0, 5.8f, 0, 0.7f, 0.6f);
        Toy.round(rocket, "red_concrete", 0, 6.4f, 0, 0.45f, 0.5f);
        rocket.add(Toy.box("red_concrete", 0, 7.15f, 0, 0.3f, 0.5f, 0.3f));
        rocket.add(Toy.box("light_blue_stained_glass", 0, 4.2f, -0.86f, 0.8f, 0.8f, 0.12f));
        rocket.add(Toy.box("iron_block", 0, 4.2f, -0.82f, 1.0f, 1.0f, 0.08f));
        for (int i = 0; i < 4; i++) {
            double a = Math.PI / 2 * i + Math.PI / 4;
            rocket.add(Toy.box("red_concrete", sin(a) * 1.15f, 1.3f, cos(a) * 1.15f, 0.2f, 1.6f, 0.9f).rotY(a));
        }
        Toy.round(rocket, "polished_blackstone", 0, 0.5f, 0, 0.55f, 0.5f);
        grates = new Bone[VENTS];
        for (int i = 0; i < VENTS; i++) {
            grates[i] = bone();
            for (int k = -2; k <= 2; k++) {
                grates[i].add(Toy.box("iron_block", k * 0.36f, 0.06f, 0, 0.16f, 0.08f, 1.8f));
            }
        }
    }

    /** Puts the buttons in new places and starts the count again. */
    private void shuffle() {
        List<Integer> seats = new ArrayList<>();
        for (int i = 0; i < count; i++) seats.add(i);
        Collections.shuffle(seats, stage.random);
        double turn = stage.random.nextDouble() * 0.4 - 0.2;
        for (int i = 0; i < count; i++) {
            double a = Math.PI * 2 * (seats.get(i) + 0.5) / count + turn;
            at[i] = new float[]{sin(a) * RING, cos(a) * RING};
        }
        buttons = new Tasks.WeakPoints();
        for (int i = count - 1; i >= 0; i--) buttons.add("n" + i, at[i][0], 2.0f, at[i][1], 0.8f, 1);
    }

    @Override
    protected float yardRadius() {
        return YARD;
    }

    @Override
    protected int window() {
        return Math.round(launches * (count * 62 + 90)) + 80;
    }

    @Override
    protected String task() {
        return "Punch the numbers counting down";
    }

    @Override
    protected void work(int t, Frame f) {
        if (t >= stage.warn() - 8 && (t - stage.warn() + 8) % gap == 0) {
            for (Actor actor : stage.actors) {
                vents.add(new float[]{actor.pos.x + actor.velocity.x * fuse * 0.25f,
                        actor.pos.z + actor.velocity.z * fuse * 0.25f, t + fuse});
            }
            float[] r = around(stage.random.nextInt(16), 16, 2.5f + stage.random.nextFloat() * 6, 0);
            vents.add(new float[]{r[0], r[1], t + fuse});
        }
        buttons.declare(f);
        if (buttons.allBroken() && t > liftedAt + 10) {
            liftedAt = t;
            launch++;
            if (launch < launches) {
                shuffle();
                f.notice("Lift off! Ready the next one", 0x80FF80);
            }
        }
    }

    @Override
    public void onStrike(String id, Actor by) {
        if (succeeded() || now < stage.warn()) return;
        boolean started = buttons.health("n" + (count - 1)) == 0;
        if (buttons.strikeInOrder(id, now)) return;
        if (started && buttons.health("n" + (count - 1)) > 0) wrongAt = now;
    }

    @Override
    protected List<Hit> hazards(int t) {
        List<Hit> hits = new ArrayList<>();
        for (float[] v : vents) {
            if (t >= v[2] && t < v[2] + 6) hits.add(new Hit.Circle(v[0], v[1], vent, 0, 3.5f));
        }
        return hits;
    }

    @Override
    protected boolean done() {
        return launch >= launches;
    }

    @Override
    protected void show(int t, Frame f) {
        float down = sunk(t);
        f.bone(pad).at(0, -down, 0);
        // Each launch the rocket hops higher; on the last one it goes for good
        float lift = 0;
        float since = t - liftedAt;
        if (succeeded()) lift = since * since * 0.03f;
        else if (liftedAt > 0 && since < 30) lift = sin(Math.PI * since / 30) * 3;
        float rumble = !succeeded() && t > deadline() - 60 ? sin(t * 2.3) * 0.07f : 0;
        f.bone(rocket).at(rumble, lift - down, ROCKET_Z);
        for (int i = 0; i < count; i++) {
            float x = at[i][0];
            float z = at[i][1];
            boolean lit = buttons.broken("n" + i);
            float yaw = (float) Math.atan2(x, z);
            f.bone(stands[i]).at(x, -down - (lit ? 0.25f : 0), z).rotY(yaw);
            if (lit) f.bone(lamps[i]).at(x, 0, z).rotY(t * 0.05);
            else f.bone(lamps[i]).hide();
            if (lit && !succeeded() && t % 6 == 0) f.particle("END_ROD", x, 3.4f, z, 2, 0.4f);
        }
        if (!succeeded() && t % 4 == 0) f.particle("CAMPFIRE_COSY_SMOKE", 0, 0.6f, ROCKET_Z, 2, 0.7f);
        for (int i = 0; i < count; i++) {
            if (!succeeded() && buttons.broken("n" + i)) f.dust(0x40E040, at[i][0], 3.1f, at[i][1], 1, 0.3f, 1.4f);
        }
        int shown = 0;
        for (int i = vents.size() - 1; i >= 0 && !succeeded(); i--) {
            float[] v = vents.get(i);
            int into = t - (int) v[2];
            if (into < -fuse || into >= 8) continue;
            if (shown < VENTS) {
                f.bone(grates[shown]).at(v[0], into < 0 ? (into % 4 == 0 ? 0.05f : 0) : 0.15f, v[1]).rotY(i);
                shown++;
            }
            if (into < 0) {
                if (t % 4 == 0) f.warn(new Hit.Circle(v[0], v[1], vent, 0, 3.5f), 0xE0E0E0);
                if (t % 3 == 0) f.particle("CLOUD", v[0], 0.2f, v[1], 2, vent * 0.4f);
            } else {
                if (into == 0) f.sound("block.fire.extinguish", v[0], 0.5f, v[1], 1.4f, 0.7f);
                if (into < 6) {
                    for (int k = 0; k < 4; k++) f.particle("CLOUD", v[0], 0.4f + k * 0.8f, v[1], 8, vent * 0.35f);
                }
            }
        }
        for (int i = shown; i < VENTS; i++) f.bone(grates[i]).hide();
        if (t == wrongAt) {
            f.sound("block.note_block.didgeridoo", 0, 2, 0, 3f, 0.6f);
            f.notice("Wrong one! Start again from " + count, 0xFF6060);
            for (float[] p : at) f.particle("LARGE_SMOKE", p[0], 2.4f, p[1], 6, 0.4f);
        }
        for (int i = 0; i < count; i++) {
            if (buttons.health("n" + i) == 0 && !succeeded() && t % 20 == i * 3) {
                f.sound("block.note_block.bit", at[i][0], 2, at[i][1], 1f, 0.7f + i * 0.18f);
            }
        }
        if (liftedAt > 0 && t >= liftedAt && since < 40) {
            if (since == 0) f.sound("entity.firework_rocket.launch", 0, 3, ROCKET_Z, 4f, 0.5f);
            f.particle("FLAME", 0, lift + 0.3f, ROCKET_Z, 25, 0.5f);
            f.particle("CAMPFIRE_SIGNAL_SMOKE", 0, 0.6f, ROCKET_Z, 4, 1.4f);
            if (succeeded() && since % 6 == 0) Toy.confetti(f, 0, Math.min(10, lift + 2), ROCKET_Z - 1, 12);
        }
    }

    @Override
    protected Coach goal(int t, Actor me) {
        if (t < stage.warn()) return new Coach(null, null, false, false, false, "Find the biggest number");
        return buttons.coach(me, "Next number down");
    }
}
