package com.blockforge.chaoscraft.modes.tutorial.attacks.display;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

/**
 * A giant gumball machine cracks and spills. Gather every gumball before it bursts, and sidestep the
 * jawbreakers it keeps rolling out at you.
 */
class GumballSpill extends ToyJob {
    private static final float MACHINE_Z = 9f;
    private static final int LAND = 30;

    private final Tasks.Pickups gumballs = new Tasks.Pickups();
    private Bone machine, globe;
    private Bone[] balls, breakers;
    private int count, gap, lead, gotAt = -100, got = -1;
    private float speed;
    private final List<float[]> rolls = new ArrayList<>();

    @Override
    protected void make() {
        count = Math.round(stage.option("gumballs"));
        gap = beat(stage.option("roll-gap"), 30);
        lead = beat(30, 24);
        speed = Math.max(0.25f, stage.option("roll-speed") * stage.speed());
        double turn = stage.random.nextDouble() * Math.PI * 2;
        for (int i = 0; i < count; i++) {
            float[] at = around(i, count, 4.6f + stage.random.nextFloat() * 3, (float) turn);
            gumballs.add(at[0], at[1]);
        }

        machine = bone();
        Toy.round(machine, "red_concrete", 0, 0, MACHINE_Z, 1.5f, 0.45f);
        Toy.round(machine, "red_concrete", 0, 0.45f, MACHINE_Z, 0.85f, 1.3f);
        Toy.round(machine, "red_concrete", 0, 1.75f, MACHINE_Z, 1.45f, 0.4f);
        machine.add(Toy.box("iron_block", 0, 1.15f, MACHINE_Z - 0.85f, 0.8f, 0.7f, 0.15f));
        machine.add(Toy.box("black_concrete", 0, 0.95f, MACHINE_Z - 0.95f, 0.35f, 0.25f, 0.1f));
        Toy.wheel(machine, "gold_block", 0, 1.4f, MACHINE_Z - 0.95f, 0.18f, 0.12f);
        Toy.round(machine, "red_concrete", 0, 5.1f, MACHINE_Z, 0.9f, 0.45f);
        Toy.ball(machine, "gold_block", 0, 5.75f, MACHINE_Z, 0.25f);
        globe = bone();
        for (Part part : Shapes.sphere("light_blue_stained_glass", 1.65f, 46)) {
            part.center.add(0, 3.65f, MACHINE_Z);
            globe.add(part.ghost());
        }
        for (int i = 0; i < 9; i++) {
            double a = i * 2.4;
            Toy.ball(globe, Toy.BRIGHT[i % 8], sin(a) * 0.75f, 2.65f + i * 0.13f, MACHINE_Z + cos(a) * 0.75f, 0.33f);
        }
        balls = new Bone[count];
        for (int i = 0; i < count; i++) {
            balls[i] = bone();
            Toy.ball(balls[i], Toy.BRIGHT[i % 8], 0, 0, 0, 0.42f);
            balls[i].add(Toy.box("white_concrete", 0.16f, 0.3f, -0.16f, 0.16f, 0.16f, 0.16f));
        }
        breakers = new Bone[3];
        for (int i = 0; i < breakers.length; i++) {
            breakers[i] = bone();
            Toy.ball(breakers[i], "white_concrete", 0, 0, 0, 0.9f);
            for (int k = 0; k < 3; k++) {
                breakers[i].add(Toy.box(Toy.BRIGHT[(i + k * 3) % 8], 0, 0, 0, 1.75f - k * 0.02f, 0.3f, 0.5f).rotZ(k * 1.05));
            }
        }
    }

    @Override
    protected float yardRadius() {
        return 10;
    }

    @Override
    protected int window() {
        return count * 42 + 140;
    }

    @Override
    protected String task() {
        return "Gather every gumball";
    }

    @Override
    protected void work(int t, Frame f) {
        if (t >= stage.warn() && (t - stage.warn()) % gap == 0) {
            Actor p = stage.target;
            float a = stage.random.nextFloat() * 6.28f;
            rolls.add(new float[]{p.pos.x - sin(a) * 9, p.pos.z - cos(a) * 9, sin(a), cos(a), t + lead});
        }
        if (t < LAND + 4) return;
        int taken = gumballs.take(stage.actors);
        if (taken >= 0) {
            got = taken;
            gotAt = t;
        }
    }

    private float[] breaker(float[] roll, int t) {
        float d = (t - roll[4]) * speed;
        return new float[]{roll[0] + roll[2] * d, roll[1] + roll[3] * d};
    }

    private boolean rolling(float[] roll, int t) {
        return t >= roll[4] && (t - roll[4]) * speed < 18;
    }

    @Override
    protected List<Hit> hazards(int t) {
        List<Hit> hits = new ArrayList<>();
        for (float[] roll : rolls) {
            if (!rolling(roll, t)) continue;
            float[] p = breaker(roll, t);
            hits.add(new Hit.Circle(p[0], p[1], 0.8f, 0, 1.8f));
        }
        return hits;
    }

    @Override
    protected boolean done() {
        return gumballs.all();
    }

    @Override
    protected void show(int t, Frame f) {
        float down = sunk(t);
        float shake = !succeeded() ? sin(t * 2.2) * 0.02f + (t >= deadline() - 40 ? sin(t * 3) * 0.1f : 0) : 0;
        f.bone(machine).at(shake, -down, 0);
        if (!succeeded() && t >= deadline()) f.bone(globe).hide();
        else f.bone(globe).at(shake, -down, 0);
        for (int i = 0; i < count; i++) {
            if (gumballs.taken(i)) {
                hide(f, balls[i]);
                continue;
            }
            float u = clamp01((t - 4 - i) / (float) (LAND - 8));
            float x = lerp(0, gumballs.x(i), u);
            float z = lerp(MACHINE_Z - 1, gumballs.z(i), u);
            float hop = u < 1 ? 1.4f * (1 - u) + Math.abs(sin(u * Math.PI * 3)) * 1.6f * (1 - u) : 0;
            f.bone(balls[i]).at(x, 0.42f + hop - down, z).rotX(u * 8);
            if (t % 10 == i % 10 && u >= 1 && t < deadline()) f.dust(Toy.SPARKS[i % 8], x, 1.3f, z, 3, 0.2f, 1.3f);
        }
        if (t == 4) f.sound("block.stone.break", 0, 3, MACHINE_Z, 3f, 1.6f);
        if (t >= 4 && t < LAND && t % 4 == 0) f.sound("entity.slime.squish", 0, 1, MACHINE_Z - 2, 2f, 1.4f);
        if (gotAt == t && got >= 0) {
            float left = 0;
            for (int i = 0; i < count; i++) if (gumballs.taken(i)) left++;
            f.sound("block.note_block.pling", gumballs.x(got), 1, gumballs.z(got), 3f, 0.6f + left / count);
            f.particle("HAPPY_VILLAGER", gumballs.x(got), 1, gumballs.z(got), 14, 0.5f);
        }
        for (int i = 0; i < breakers.length; i++) {
            float[] roll = rolls.size() > i ? rolls.get(rolls.size() - 1 - i) : null;
            if (roll == null || succeeded() || (t - roll[4]) * speed >= 18) {
                hide(f, breakers[(rolls.size() + breakers.length - 1 - i) % breakers.length]);
                continue;
            }
            Bone bone = breakers[(rolls.size() + breakers.length - 1 - i) % breakers.length];
            float[] p = breaker(roll, t);
            float waiting = t < roll[4] ? (roll[4] - t) / lead : 0;
            f.bone(bone).at(p[0], 0.9f + waiting * 4, p[1]).rotY(Math.atan2(roll[2], roll[3])).rotX((t - roll[4]) * speed * 1.1);
            if (waiting > 0 && t % 4 == 0) {
                f.warn(new Hit.Lane(roll[0], roll[1], roll[0] + roll[2] * 18, roll[1] + roll[3] * 18, 1.6f, 0, 2), 0xFF4030);
            }
            if (t == (int) roll[4]) f.sound("block.wood.fall", p[0], 1, p[1], 3f, 0.6f);
        }
        if (succeeded() && t == succeededAt() + 1) {
            Toy.confetti(f, 0, 5.5f, MACHINE_Z, 20);
            f.sound("entity.firework_rocket.blast", 0, 5, MACHINE_Z, 3f, 1.2f);
        }
    }

    @Override
    protected Coach goal(int t, Actor me) {
        if (t < LAND + 4) return new Coach(null, null, false, false, false, "Watch where they roll");
        return gumballs.coach(me, "Gather the gumballs");
    }
}
