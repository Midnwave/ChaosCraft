package com.blockforge.chaoscraft.modes.tutorial.attacks.unique;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Mental arithmetic: the blackboard sets a sum and four answer posts stand round you. Punch the right
 * one, while the board rubbers come flying.
 */
class MentalMaths extends LessonJob {
    private final float[][] posts = new float[4][];
    private Bone[] stands;
    private Bone board;
    private Bone[][] sum, figures;
    private int[][] choices;
    private int[] left, right, correct;
    private final Drops rubbers = new Drops();
    private int questions, solved, askedAt, gap, mistakes, wrongAt = -100;
    private float wrongX, wrongZ;

    @Override
    protected void make() {
        questions = Math.round(stage.option("questions"));
        gap = beat(stage.option("rubber-gap"), 32);
        double base = Math.PI / 4 + (stage.random.nextDouble() - 0.5) * 0.3;
        stands = new Bone[4];
        for (int i = 0; i < 4; i++) {
            posts[i] = polar(base + i * Math.PI / 2, 7.2f);
            stands[i] = bone();
            stands[i].add(School.box("stripped_birch_wood", 0, 0.7f, 0, 0.5f, 1.4f, 0.5f));
            stands[i].add(School.box(School.MATS[i], 0, 2.2f, 0.12f, 1.5f, 1.9f, 0.2f));
        }
        board = School.board(bone(), 7, 2.8f, 4.4f);
        sum = new Bone[questions][4];
        figures = new Bone[questions][4];
        choices = new int[questions][4];
        left = new int[questions];
        right = new int[questions];
        correct = new int[questions];
        for (int q = 0; q < questions; q++) {
            left[q] = 1 + stage.random.nextInt(5);
            right[q] = 1 + stage.random.nextInt(4);
            int answer = left[q] + right[q];
            List<Integer> others = new ArrayList<>();
            for (int n = 1; n <= 9; n++) if (n != answer) others.add(n);
            Collections.shuffle(others, stage.random);
            correct[q] = stage.random.nextInt(4);
            for (int i = 0; i < 4; i++) {
                choices[q][i] = i == correct[q] ? answer : others.get(i);
                figures[q][i] = bone();
                School.sign(figures[q][i], (char) ('0' + choices[q][i]), 0, 0, 0, 0.3f, "white_concrete");
            }
            char[] signs = {(char) ('0' + left[q]), '+', (char) ('0' + right[q]), '='};
            for (int k = 0; k < 4; k++) {
                sum[q][k] = bone();
                School.sign(sum[q][k], signs[k], 0, 0, 0, 0.3f, "white_concrete");
            }
        }
        askedAt = stage.warn() - 20;
    }

    @Override
    protected float yardRadius() {
        return 12;
    }

    @Override
    protected int window() {
        return questions * 100 + 140;
    }

    @Override
    protected String task() {
        return "Punch the right answer";
    }

    private void ask(Frame f) {
        f.sign("What is " + left[solved] + " + " + right[solved] + "?", 6.5f, 0xFFD84A);
        f.sound("block.note_block.bell", 0, 3, 6, 4f, 1f);
    }

    @Override
    protected void work(int t, Frame f) {
        if (t == askedAt) ask(f);
        if (t >= stage.warn() && (t - stage.warn()) % gap == 0) {
            for (Actor actor : stage.actors) rubbers.add(actor.pos.x, actor.pos.z, fit(1.05f), t + 30);
        }
    }

    @Override
    protected List<Hit> hazards(int t) {
        return new ArrayList<>(rubbers.hits(t));
    }

    @Override
    public void onStrike(String id, Actor by) {
        if (!id.startsWith("post") || solved >= questions || now < askedAt + 14) return;
        if (id.charAt(4) - '0' == correct[solved]) {
            solved++;
            askedAt = now + 24;
        } else if (now - wrongAt > 20) {
            wrongAt = now;
            wrongX = by.pos.x;
            wrongZ = by.pos.z;
            mistakes++;
        }
    }

    @Override
    protected boolean done() {
        return solved >= questions;
    }

    @Override
    protected void show(int t, Frame f) {
        float down = sunk(t);
        int q = Math.min(questions - 1, solved);
        boolean asking = running(t) && t >= askedAt;
        f.bone(board).at(0, -down, 11.4f);
        for (int i = 0; i < 4; i++) {
            float x = posts[i][0];
            float z = posts[i][1];
            float yaw = (float) Math.atan2(x, z);
            f.bone(stands[i]).at(x, -down, z).rotY(yaw);
            for (int k = 0; k < questions; k++) {
                if (k == q && asking) f.bone(figures[k][i]).at(x, 2.2f - down, z).rotY(yaw);
                else hide(f, figures[k][i]);
            }
            if (asking) f.target("post" + i, x, 1.9f, z, 0.9f);
        }
        for (int k = 0; k < questions; k++) {
            for (int s = 0; s < 4; s++) {
                if (k == q && asking) f.bone(sum[k][s]).at((s - 1.5f) * 1.5f, 4.4f - down, 11.25f);
                else hide(f, sum[k][s]);
            }
        }
        rubbers.show(t, f, "sponge");
        if (t == askedAt - 23 && solved < questions) {
            f.sound("entity.player.levelup", 0, 2, 0, 2f, 1.6f);
            f.tally("Correct!", GOOD);
        }
        if (t == wrongAt + 1) {
            f.hit(new Hit.Circle(wrongX, wrongZ, 0.4f, 0, 3));
            f.particle("WHITE_SMOKE", wrongX, 1.6f, wrongZ, 20, 0.4f);
            f.tally("Not quite. Count again", BAD);
            f.sound("block.note_block.didgeridoo", wrongX, 1, wrongZ, 4f, 0.6f);
        }
        if (passed(t)) {
            f.tally(mistakes == 0 ? "Full marks!" : "Sums done", GOOD);
            starAll(f);
        }
        if (succeeded() && mistakes == 0 && t == succeededAt() + 8) starAll(f);
    }

    @Override
    protected Coach goal(int t, Actor me) {
        if (solved >= questions || t < askedAt) return rest("Think");
        float[] p = posts[correct[solved]];
        float[] spot = shortOf(p[0], p[1], 2.8f);
        Coach go = Coach.run(spot[0], spot[1], "Punch the answer").lookingAt(p[0], p[1]);
        return t >= askedAt + 14 && me.distanceXZ(p[0], p[1]) <= 3.6f ? go.striking("post" + correct[solved]) : go;
    }
}
