package com.blockforge.chaoscraft.modes.tutorial.attacks.unique;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

/**
 * True or false: the teacher lobs a sum at wherever you are standing. If it is right, punch it back; if
 * it is wrong, leave it alone and get off the mark before it bursts.
 */
class TrueOrFalse extends LessonJob {
    private static final float TEACHER = 11f;

    private Bone teacher, board, mat;
    private final Bone[][] digits = new Bone[3][10];
    private Bone plus, equals;
    private Tasks.Volley ball;
    private final float[] spot = new float[2];
    private int need, right, flight, launch, mistakes, a, b, c;
    private int burstAt = -100, struckAt = -100, goodAt = -100;
    private float struckX, struckZ;
    private boolean truth, settled;

    @Override
    protected void make() {
        need = Math.round(stage.option("right-answers"));
        flight = beat(stage.option("flight-ticks"), 36);
        teacher = School.teacher(bone(), 1.2f, "green_wool");
        board = School.board(bone(), 9.4f, 2.8f, 5.4f);
        for (int slot = 0; slot < 3; slot++) {
            for (int n = 0; n < 10; n++) {
                digits[slot][n] = bone();
                School.sign(digits[slot][n], (char) ('0' + n), 0, 0, 0, 0.3f, "white_concrete");
            }
        }
        plus = bone();
        School.sign(plus, '+', 0, 0, 0, 0.3f, "yellow_concrete");
        equals = bone();
        School.sign(equals, '=', 0, 0, 0, 0.3f, "yellow_concrete");
        mat = bone();
        for (Part part : Shapes.ring("white_concrete", 1.3f, 18, 0.2f, 0.06f, 0.05f)) mat.add(part.ghost());
        next(stage.warn());
    }

    private void next(int at) {
        a = 1 + stage.random.nextInt(4);
        b = 1 + stage.random.nextInt(4);
        truth = stage.random.nextFloat() < 0.6f;
        c = a + b;
        if (!truth) c = Math.max(1, Math.min(9, c + (stage.random.nextBoolean() ? 1 : -1) * (1 + stage.random.nextInt(2))));
        truth = c == a + b;
        launch = at;
        settled = false;
        ball = null;
    }

    /** The question is thrown at wherever the player is standing just then. */
    private void launch() {
        spot[0] = stage.target.pos.x;
        spot[1] = stage.target.pos.z;
        ball = new Tasks.Volley(0, 2.8f, TEACHER - 1, spot[0], spot[1], launch, flight, 1000);
    }

    @Override
    protected float yardRadius() {
        return 12;
    }

    @Override
    protected int window() {
        return need * (Math.round(stage.option("flight-ticks")) + 60) + 170;
    }

    @Override
    protected String task() {
        return "True: punch it back. False: get off the mark";
    }

    @Override
    protected void work(int t, Frame f) {
        if (t == launch) {
            launch();
            f.sign(a + " + " + b + " = " + c + " ?", 6.5f, 0xFFD84A);
        }
        if (ball != null && !settled) {
            if (ball.update(f, t)) {
                settled = true;
                burstAt = t;
                if (truth) {
                    mistakes++;
                    f.tally("That one was true!", BAD);
                } else {
                    boolean clear = true;
                    for (Actor actor : stage.actors) clear &= actor.distanceXZ(spot[0], spot[1]) > fit(1.3f) + 0.3f;
                    if (clear) {
                        right++;
                        goodAt = t;
                    }
                }
            } else if (ball.returned() > 0) {
                settled = true;
                right++;
                goodAt = t;
            }
        }
        // Once dealt with, the next one comes from a fresh mark
        if (settled && right < need && t >= Math.max(burstAt, goodAt) + 16) next(t + 14);
    }

    @Override
    protected List<Hit> hazards(int t) {
        List<Hit> hits = new ArrayList<>();
        int lands = launch + flight;
        if (ball == null || t < lands || t >= lands + 3) return hits;
        // A false one is bound to burst; a true one only if it was let through
        if (!truth && struckAt < launch || truth && burstAt == lands) {
            hits.add(new Hit.Circle(spot[0], spot[1], fit(1.3f), 0, 2.4f));
        }
        return hits;
    }

    @Override
    public void onStrike(String id, Actor by) {
        if (!id.equals(Tasks.Volley.ID) || settled || ball == null) return;
        if (truth) {
            ball.strike(now);
        } else if (now - struckAt > 30) {
            struckAt = now;
            struckX = by.pos.x;
            struckZ = by.pos.z;
            mistakes++;
            settled = true;
            burstAt = now;
        }
    }

    @Override
    protected boolean done() {
        return right >= need;
    }

    @Override
    protected void show(int t, Frame f) {
        float down = sunk(t);
        f.bone(teacher).at(0, -down, TEACHER);
        f.bone(board).at(0, -down, TEACHER + 1.4f);
        boolean asking = running(t) && t >= launch;
        for (int slot = 0; slot < 3; slot++) {
            int value = slot == 0 ? a : slot == 1 ? b : c;
            float x = (slot * 2 - 2) * 1.7f;
            for (int n = 0; n < 10; n++) {
                if (asking && n == value) f.bone(digits[slot][n]).at(x, 5.4f - down, TEACHER + 1.25f);
                else hide(f, digits[slot][n]);
            }
        }
        if (asking) {
            f.bone(plus).at(-1.7f, 5.4f - down, TEACHER + 1.25f);
            f.bone(equals).at(1.7f, 5.4f - down, TEACHER + 1.25f);
        } else {
            hide(f, plus, equals);
        }
        if (running(t) && ball != null) f.bone(mat).at(spot[0], 0, spot[1]);
        else hide(f, mat);
        if (running(t) && ball != null && !settled && ball.flying(t)) {
            float[] at = ball.at(t);
            f.prop("question", "item:paper", at[0], at[1], at[2], t * 30f, 2.4f);
            f.particle("END_ROD", at[0], at[1], at[2], 2, 0.15f);
            if (t == launch) f.sound("entity.egg.throw", 0, 3, TEACHER, 4f, 0.7f);
        }
        if (running(t) && ball != null && !settled && t % 4 == 0) {
            f.warn(new Hit.Circle(spot[0], spot[1], fit(1.3f), 0, 2.4f), 0xFFE040);
        }
        if (t == burstAt && burstAt == launch + flight) {
            f.sound("entity.generic.explode", spot[0], 1, spot[1], 2f, 1.6f);
            f.particle("EXPLOSION", spot[0], 0.8f, spot[1], 4, 0.7f);
        }
        if (t == struckAt + 1) {
            f.hit(new Hit.Circle(struckX, struckZ, 0.4f, 0, 3));
            f.particle("EXPLOSION", struckX, 1.2f, struckZ, 3, 0.4f);
            f.tally("That was false!", BAD);
            f.sound("entity.generic.explode", struckX, 1, struckZ, 2f, 1.6f);
        }
        if (t == goodAt) {
            f.sound("block.note_block.bell", 0, 3, 0, 4f, 0.8f + right * 0.15f);
            if (right < need) f.tally("Correct. " + (need - right) + " to go", GOOD);
        }
        if (passed(t)) {
            f.tally(mistakes == 0 ? "Not one mistake!" : "Quiz passed", GOOD);
            starAll(f);
        }
        if (succeeded() && mistakes == 0 && t == succeededAt() + 8) starAll(f);
    }

    @Override
    protected Coach goal(int t, Actor me) {
        if (settled || ball == null) return rest("Wait for the question");
        if (truth) {
            Coach go = ball.coach(me, t, "True! Punch it back");
            return me.distanceXZ(spot[0], spot[1]) < 0.3f
                    ? new Coach(null, null, false, false, false, go.tip(), go.look(), go.strike()) : go;
        }
        float out = (float) Math.hypot(spot[0], spot[1]);
        if (out < 4) return Coach.run(spot[0], spot[1] - 3.2f, "False! Leave it");
        float in = (out - 3.2f) / out;
        return Coach.run(spot[0] * in, spot[1] * in, "False! Leave it");
    }
}
