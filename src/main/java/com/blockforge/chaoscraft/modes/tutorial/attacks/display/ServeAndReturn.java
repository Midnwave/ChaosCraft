package com.blockforge.chaoscraft.modes.tutorial.attacks.display;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

/**
 * A giant ball machine serves at a marked spot: stand on it and punch the ball back into the hopper.
 * Loose balls roll across the court while you do, so hop them.
 */
class ServeAndReturn extends ToyJob {
    private static final float MACHINE_Z = 9.5f;

    private Bone base, head, ball, court;
    private Bone[] rollers;
    private Tasks.Volley serve;
    private final float[] spot = new float[2];
    private int returns, scored, flight, gap;
    private final List<float[]> loose = new ArrayList<>();
    private float[] missed;
    private int missedAt = -100, scoredAt = -100;
    private float aim = (float) Math.PI;

    @Override
    protected void make() {
        returns = Math.round(stage.option("returns"));
        flight = beat(stage.option("flight-ticks"), 30);
        gap = beat(stage.option("roll-gap"), 40);
        spot[0] = stage.random.nextBoolean() ? 2.5f : -2.5f;
        spot[1] = 0.5f;
        serveNext(stage.warn() + 6);

        court = bone();
        court.add(Toy.box("green_concrete", 0, 0.02f, 3, 11, 0.04f, 11));
        for (int k = -1; k <= 1; k += 2) {
            court.add(Toy.box("white_concrete", k * 5.4f, 0.05f, 3, 0.18f, 0.04f, 11));
            court.add(Toy.box("white_concrete", 0, 0.05f, 3 + k * 5.4f, 11, 0.04f, 0.18f));
        }
        base = bone();
        base.add(Toy.box("yellow_concrete", 0, 1.2f, MACHINE_Z, 2.4f, 1.6f, 1.6f));
        base.add(Toy.box("black_concrete", 0, 0.45f, MACHINE_Z, 2.6f, 0.2f, 1.8f));
        for (int k = -1; k <= 1; k += 2) {
            Toy.wheel(base, "black_concrete", k * 1.4f, 0.5f, MACHINE_Z, 0.5f, 0.3f);
            Toy.wheel(base, "light_gray_concrete", k * 1.58f, 0.5f, MACHINE_Z, 0.22f, 0.3f);
        }
        // A wire basket full of balls on top
        for (int k = -1; k <= 1; k += 2) {
            base.add(Toy.box("iron_bars", k * 0.9f, 3.35f, MACHINE_Z + 0.2f, 0.12f, 0.9f, 1.2f));
            base.add(Toy.box("iron_block", k * 0.9f, 3.85f, MACHINE_Z + 0.2f, 0.14f, 0.14f, 1.3f));
        }
        base.add(Toy.box("iron_block", 0, 3.85f, MACHINE_Z + 0.85f, 1.9f, 0.14f, 0.14f));
        for (int i = 0; i < 4; i++) {
            Toy.ball(base, "lime_wool", -0.55f + i * 0.37f, 3.15f + (i % 2) * 0.25f, MACHINE_Z + 0.15f, 0.25f);
        }
        base.add(Toy.box("redstone_lamp", 0.8f, 2.15f, MACHINE_Z - 0.75f, 0.3f, 0.3f, 0.3f));
        // The barrel points along +z of its own bone
        head = bone();
        head.add(Toy.box("orange_concrete", 0, 0, 0, 1.3f, 1.0f, 1.0f));
        head.add(Toy.box("black_concrete", 0, 0, 0.95f, 0.8f, 0.8f, 1.2f));
        head.add(Toy.box("black_concrete", 0, 0, 0.95f, 0.79f, 0.79f, 1.19f).rotZ(Math.PI / 4));
        head.add(Toy.box("iron_block", 0, 0, 1.6f, 0.9f, 0.9f, 0.14f));
        ball = bone();
        Toy.ball(ball, "lime_wool", 0, 0, 0, 0.42f);
        ball.add(Toy.box("white_wool", 0, 0, 0, 0.9f, 0.1f, 0.2f));
        rollers = new Bone[6];
        for (int i = 0; i < rollers.length; i++) {
            rollers[i] = bone();
            Toy.ball(rollers[i], "lime_wool", 0, 0, 0, 0.36f);
            rollers[i].add(Toy.box("white_wool", 0, 0, 0, 0.1f, 0.8f, 0.2f));
        }
    }

    private void serveNext(int first) {
        serve = new Tasks.Volley(0, 2.6f, MACHINE_Z - 1.6f, spot[0], spot[1], first, flight, 0);
    }

    private void newSpot() {
        for (int attempt = 0; attempt < 30; attempt++) {
            float x = stage.random.nextFloat() * 8 - 4;
            float z = stage.random.nextFloat() * 6 - 2.5f;
            if (Math.hypot(x - spot[0], z - spot[1]) < 2.5f) continue;
            spot[0] = x;
            spot[1] = z;
            return;
        }
    }

    @Override
    protected float yardRadius() {
        return 10;
    }

    @Override
    protected int window() {
        return Math.round(returns * (stage.option("flight-ticks") + 50)) + 140;
    }

    @Override
    protected String task() {
        return "Punch the serves back";
    }

    @Override
    protected void work(int t, Frame f) {
        if (serve.update(f, t)) {
            missed = new float[]{spot[0], spot[1]};
            missedAt = t;
            newSpot();
            serveNext(t + beat(22, 16));
        }
        if (serve.returned() > 0) {
            scored++;
            scoredAt = t;
            newSpot();
            serveNext(t + beat(14, 10));
        }
        // A loose ball sets off across wherever you are
        if (t >= stage.warn() && (t - stage.warn()) % gap == gap / 2) {
            float side = stage.random.nextBoolean() ? 1 : -1;
            float z = Math.max(-6, Math.min(6, stage.target.pos.z));
            loose.add(new float[]{t + 20, side, z});
        }
    }

    private float rollSpeed() {
        return Math.max(0.3f, 0.32f * stage.speed());
    }

    private float rollAt(float[] roll, int t) {
        return roll[1] * (11 - (t - roll[0]) * rollSpeed());
    }

    @Override
    protected List<Hit> hazards(int t) {
        List<Hit> hits = new ArrayList<>();
        for (float[] roll : loose) {
            float x = rollAt(roll, t);
            if (t >= roll[0] && x * roll[1] > -11) hits.add(new Hit.Circle(x, roll[2], 0.4f, 0, 0.75f));
        }
        return hits;
    }

    @Override
    public void onStrike(String id, Actor by) {
        if (id.equals(Tasks.Volley.ID) && serve.strike(now)) scoredAt = -now;
    }

    @Override
    protected boolean done() {
        return scored >= returns;
    }

    @Override
    protected void show(int t, Frame f) {
        float down = sunk(t);
        f.bone(court).at(0, -down * 0.1f, 0);
        float shake = t - scoredAt < 10 && scoredAt > 0 ? sin(t * 2.5) * 0.12f : 0;
        f.bone(base).at(shake, -down, 0);
        float wanted = (float) Math.atan2(spot[0], spot[1] - (MACHINE_Z - 0.4f));
        aim += wrap(wanted - aim) * 0.25f;
        f.bone(head).at(0, 2.6f - down, MACHINE_Z - 0.4f).rotY(aim);

        boolean live = !succeeded() && t < deadline();
        if (live && serve.flying(t)) {
            float[] at = serve.at(t);
            f.bone(ball).at(at[0], Math.max(0.42f, at[1]), at[2]).rotX(t * 0.4);
            if (t % 3 == 0) f.particle("ITEM_SLIME", at[0], at[1], at[2], 2, 0.1f);
        } else {
            hide(f, ball);
        }
        if (live && !serve.returning()) {
            Hit mark = new Hit.Circle(spot[0], spot[1], 1.4f, 0, 2);
            if (t % 4 == 0) f.warn(mark, 0xFFE040);
            if (t % 6 == 0) f.dust(0xFFE040, spot[0], 0.2f, spot[1], 5, 0.5f, 1.3f);
        }
        if (live && t >= stage.warn() && !serve.returning() && serve.flying(t) && !serve.flying(t - 1)) {
            f.sound("block.dispenser.launch", 0, 3, MACHINE_Z - 1.5f, 3f, 0.8f);
            f.particle("CLOUD", 0, 2.6f, MACHINE_Z - 2, 12, 0.3f);
        }
        if (missed != null && t - missedAt <= 2) {
            f.hit(new Hit.Circle(missed[0], missed[1], 1.4f, 0, 2));
            if (t == missedAt) {
                f.sound("entity.slime.squish", missed[0], 0.5f, missed[1], 3f, 0.7f);
                f.particle("ITEM_SLIME", missed[0], 0.5f, missed[1], 50, 1f);
            }
        }
        if (scoredAt < 0 && t == -scoredAt + 1) f.sound("entity.player.attack.sweep", spot[0], 1, spot[1], 3f, 1.2f);
        if (scoredAt == t) {
            f.sound("block.note_block.bell", 0, 3, MACHINE_Z, 3f, 1f + scored * 0.15f);
            f.particle("CRIT", 0, 3.4f, MACHINE_Z, 30, 0.8f);
            f.notice(scored >= returns ? "Jammed it!" : "Returns left: " + (returns - scored), 0x80FF80);
        }
        if (succeeded()) {
            int u = t - succeededAt();
            if (u % 4 == 0 && u < 24) {
                f.particle("LARGE_SMOKE", 0, 4, MACHINE_Z, 10, 0.5f);
                Toy.confetti(f, 0, 3.8f, MACHINE_Z, 5);
            }
        }
        for (int i = 0; i < rollers.length; i++) {
            float[] roll = loose.size() > i ? loose.get(loose.size() - 1 - i) : null;
            if (roll == null || succeeded() || rollAt(roll, t) * roll[1] <= -11) {
                hide(f, rollers[i]);
                continue;
            }
            float x = t < roll[0] ? roll[1] * 11 : rollAt(roll, t);
            f.bone(rollers[i]).at(x, 0.4f, roll[2]).rotZ(roll[1] * (t - roll[0]) * 0.8);
            if (t == (int) roll[0]) f.sound("block.wool.step", x, 0.4f, roll[2], 3f, 0.6f);
        }
    }

    @Override
    protected Coach goal(int t, Actor me) {
        Coach go = serve.coach(me, t, "Stand on the yellow mark and hit it back");
        return me.distanceXZ(spot[0], spot[1]) < 0.3f ? new Coach(null, null, false, false, false, go.tip(), go.look(),
                go.strike()) : go;
    }
}
