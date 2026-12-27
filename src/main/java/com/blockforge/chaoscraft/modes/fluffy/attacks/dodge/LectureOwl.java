package com.blockforge.chaoscraft.modes.fluffy.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Professor Plumpernickel. Hoots ripple out to be hopped, the owl swoops with wings spread at head height,
 * and a stern glare wants your eyes on the teacher. The pop quiz: books light up in turn, punch them in
 * that order before the lesson ends.
 */
public class LectureOwl extends PetBoss {
    private static final int BOOKS = 4;
    private static final String[] COVERS = {"red_wool", "blue_wool", "lime_wool", "yellow_wool"};

    private Bone[] rings, books, lamps, pots, blots;
    private Bone track, chalk;

    private Tasks.WeakPoints quiz;
    private Vector3f[] shelf;
    private int[] order;
    private int solved;
    private float showFrom, nextPot;
    private Actor slipped;
    /** Inkpots on their way: tick they land, x, z. */
    private final List<float[]> ink = new ArrayList<>();

    @Override
    public String model() {
        return "cc_fl_owl";
    }

    @Override
    protected List<Move> moves() {
        return List.of(new Move("hoot", 1.2f, 4.2f), new Move("swoop", 1.2f, 3.2f), new Move("glare", 1.6f, 3.2f));
    }

    @Override
    protected float jobSeconds() {
        return 17;
    }

    @Override
    protected String task() {
        return "Pop quiz! Punch the books in the order they light up";
    }

    @Override
    protected String stepSound() {
        return "entity.parrot.step";
    }

    @Override
    protected void blocks() {
        rings = new Bone[]{ringBone("white_wool"), ringBone("light_blue_wool")};
        track = stripBone("orange_stained_glass");
        chalk = discBone("white_concrete_powder");
        books = new Bone[BOOKS];
        lamps = new Bone[BOOKS];
        for (int i = 0; i < BOOKS; i++) {
            books[i] = prop();
            FluffyShapes.add(books[i], COVERS[i], 0, 1.0f, 0, 1.1f, 0.22f, 0.85f);
            FluffyShapes.add(books[i], "white_concrete", 0.04f, 1.2f, 0, 1.0f, 0.2f, 0.76f);
            FluffyShapes.add(books[i], COVERS[i], 0, 1.4f, 0, 1.1f, 0.22f, 0.85f);
            FluffyShapes.add(books[i], "gold_block", -0.52f, 1.2f, 0, 0.1f, 0.62f, 0.87f);
            lamps[i] = prop();
            FluffyShapes.add(lamps[i], "sea_lantern", 0, 2.4f, 0, 0.6f, 0.6f, 0.6f);
            FluffyShapes.add(lamps[i], COVERS[i], 0, 0.05f, 0, 1.9f, 0.06f, 1.9f);
        }
        pots = new Bone[4];
        blots = new Bone[4];
        for (int i = 0; i < pots.length; i++) {
            pots[i] = prop();
            FluffyShapes.ball(pots[i], "black_stained_glass", 0, 0, 0, 0.5f);
            FluffyShapes.add(pots[i], "black_concrete", 0, 0.5f, 0, 0.4f, 0.3f, 0.4f);
            FluffyShapes.add(pots[i], "brown_terracotta", 0, 0.7f, 0, 0.5f, 0.14f, 0.5f);
            blots[i] = discBone("black_concrete_powder");
        }
    }

    @Override
    protected void aim(Act act) {
        if (act.kind.equals("swoop")) {
            float far = Math.min(13, flat(act.origin, act.aim) + 4);
            Vector3f end = within(ahead(act.origin, act.yaw, far), 9.5f);
            act.v[0] = end.x;
            act.v[1] = end.z;
        }
    }

    /** Where the swoop has got to. */
    private Vector3f flying(Act act, float u) {
        float k = smooth((u - 1.2f) / 0.8f);
        return new Vector3f(lerp(act.origin.x, act.v[0], k), 0, lerp(act.origin.z, act.v[1], k));
    }

    @Override
    protected void hazards(Act act, int t, float u, List<Hit> hits) {
        switch (act.kind) {
            case "hoot" -> {
                for (float from : new float[]{1.2f, 2.3f}) {
                    if (u >= from && u < from + 1.8f) {
                        hits.add(new Hit.Ring(act.origin.x, act.origin.z, 1.2f + 8 * (u - from), 0.5f, 0, 0.55f));
                    }
                }
            }
            case "swoop" -> {
                if (during(act, t, 1.2f, 2.05f)) {
                    Vector3f a = flying(act, u - speed / 20), b = flying(act, u);
                    hits.add(new Hit.Lane(a.x, a.z, b.x, b.z, 2.4f, 0, 3));
                    Vector3f right = local(b, act.yaw, 3, 0), left = local(b, act.yaw, -3, 0);
                    hits.add(new Hit.Lane(left.x, left.z, right.x, right.z, 0.7f, 1.5f, 3));
                }
            }
            case "glare" -> {
                if (during(act, t, 1.6f, 1.9f)) {
                    hits.add(new Hit.Unseen(act.origin.x, act.origin.z, act.origin.x, act.origin.z, 30));
                    hits.add(circle(act.aim, 1.8f));
                }
            }
            case "job" -> {
                for (float[] pot : ink) {
                    if (t >= pot[0] && t < pot[0] + 4) hits.add(new Hit.Circle(pot[1], pot[2], 1.6f, 0, 2.4f));
                }
            }
            default -> {}
        }
    }

    @Override
    protected void attack(Act act, int t, float u, Frame f) {
        switch (act.kind) {
            case "hoot" -> {
                if (moment(act, t, 0.3f)) f.sound("entity.fox.sniff", pos.x, 2, pos.z, 3f, 0.6f);
                if (moment(act, t, 1.2f) || moment(act, t, 2.3f)) {
                    f.sound("entity.phantom.ambient", pos.x, 3, pos.z, 4f, 1.6f);
                    f.particle("NOTE", pos.x, 4, pos.z, 8, 1.2f);
                }
            }
            case "swoop" -> {
                pos.set(flying(act, u));
                if (moment(act, t, 0.4f)) f.sound("entity.parrot.fly", pos.x, 3, pos.z, 4f, 0.6f);
                if (moment(act, t, 1.2f)) f.sound("entity.phantom.swoop", pos.x, 3, pos.z, 3f, 1.2f);
                if (u > 1.2f && u < 2.05f) f.particle("CLOUD", pos.x, 1, pos.z, 4, 0.8f);
            }
            case "glare" -> {
                if (moment(act, t, 0.5f)) {
                    f.sound("block.note_block.bell", pos.x, 3, pos.z, 4f, 0.6f);
                    f.notice("Eyes on the Professor!", 0xFFD040);
                }
                if (u > 0.5f && u < 1.6f && t % 3 == 0) f.particle("END_ROD", pos.x, 3.4f, pos.z, 3, 0.6f);
                if (moment(act, t, 1.6f)) {
                    f.sound("block.glass.break", pos.x, 3, pos.z, 3f, 1.6f);
                    f.particle("FLASH", pos.x, 3.5f, pos.z, 1, 0);
                    burst(f, "CLOUD", act.aim.x, act.aim.z, 1.8f, 12);
                }
            }
            default -> {}
        }
    }

    @Override
    protected void begin(Act act, Frame f) {
        shelf = around(BOOKS, 6);
        List<Integer> mixed = new ArrayList<>(List.of(0, 1, 2, 3));
        Collections.shuffle(mixed, stage.random);
        order = new int[BOOKS];
        quiz = new Tasks.WeakPoints();
        for (int k = 0; k < BOOKS; k++) {
            int i = order[k] = mixed.get(k);
            quiz.add("book" + i, shelf[i].x, 1.2f, shelf[i].z, 0.8f, 1);
        }
        solved = 0;
        showFrom = 0.3f;
        nextPot = 1.4f;
        ink.clear();
    }

    /** True once the books have all had their turn to light up. */
    private boolean asking(float u) {
        return u >= showFrom + BOOKS * 0.6f;
    }

    @Override
    protected void work(Act act, int t, Frame f) {
        float u = seconds(act, t);
        if (slipped != null) {
            // A wrong book: the professor tuts, you hiccup and the order is shown again
            f.affect("hiccups", 1, slipped.pos.x, slipped.pos.z, 0.5f);
            f.sound("entity.villager.no", pos.x, 3, pos.z, 3f, 1.3f);
            f.notice("Wrong book! Watch the order again", 0xFF6060);
            slipped = null;
            solved = 0;
            showFrom = u + 0.2f;
        }
        for (int k = 0; k < BOOKS; k++) {
            if (moment(act, t, showFrom + k * 0.6f)) {
                Vector3f book = shelf[order[k]];
                f.sound("block.note_block.pling", book.x, 1, book.z, 4f, 0.8f + k * 0.2f);
                f.particle("END_ROD", book.x, 2.4f, book.z, 8, 0.4f);
            }
        }
        if (asking(u)) quiz.declare(f);
        if (u >= nextPot && t >= act.go) {
            float[] spot = {stage.target.pos.x, stage.target.pos.z};
            Vector3f in = within(new Vector3f(spot[0], 0, spot[1]), YARD - 1);
            ink.add(new float[]{t + ticks(1.4f), in.x, in.z});
            nextPot += 2.0f;
            replan();
        }
        for (float[] pot : ink) {
            if (t == (int) pot[0]) {
                f.sound("block.glass.break", pot[1], 0, pot[2], 2f, 0.8f);
                f.particle("LARGE_SMOKE", pot[1], 0.4f, pot[2], 12, 1);
            }
        }
    }

    @Override
    protected boolean done() {
        if (solved < BOOKS) return false;
        stage.actors.forEach(stage::release);
        return true;
    }

    @Override
    protected void struck(String id, Actor by) {
        if (solved >= BOOKS) return;
        if (id.equals("book" + order[solved])) {
            if (quiz.strikeInOrder(id, now)) solved++;
        } else if (quiz.health(id) > 0) {
            quiz.strikeInOrder(id, now);
            slipped = by;
        }
    }

    @Override
    protected Coach jobCoach(Act act, int t, Actor me) {
        if (!asking(seconds(act, t))) return Coach.NONE;
        return quiz.coach(me, "Punch the books in order!");
    }

    @Override
    protected void pose(Act act, int t, Frame f) {
        float u = seconds(act, t);
        boolean live = act.set && t >= act.commit;
        if (!live) return;
        switch (act.kind) {
            case "hoot" -> {
                int i = 0;
                for (float from : new float[]{1.2f, 2.3f}) {
                    if (u >= from && u < from + 1.8f) {
                        ring(f, rings[i], act.origin.x, act.origin.z, 1.2f + 8 * (u - from));
                    }
                    i++;
                }
                if (u < 1.2f) ring(f, rings[0], act.origin.x, act.origin.z, 1.2f);
            }
            case "swoop" -> {
                if (u < 2.05f) {
                    Vector3f end = new Vector3f(act.v[0], 0, act.v[1]);
                    strip(f, track, act.origin, act.yaw, 0, flat(act.origin, end) + 1, 2.4f);
                }
            }
            case "glare" -> {
                if (u < 1.9f) disc(f, chalk, act.aim.x, act.aim.z, 1.8f);
            }
            case "job" -> poseQuiz(act, t, f, u);
            default -> {}
        }
    }

    private void poseQuiz(Act act, int t, Frame f, float u) {
        if (t < act.go || finished(act) || t >= failAt(act) || shelf == null) return;
        for (int k = 0; k < BOOKS; k++) {
            int i = order[k];
            boolean done = k < solved;
            float lit = u - (showFrom + k * 0.6f);
            if (!done) put(f, books[i]).at(shelf[i].x, sin(t * 0.12f + i) * 0.1f, shelf[i].z).rotY(i * 1.3f);
            if (done) put(f, books[i]).at(shelf[i].x, -0.8f, shelf[i].z).rotY(i * 1.3f);
            if (lit >= 0 && lit < 0.5f) put(f, lamps[i]).at(shelf[i].x, 0, shelf[i].z);
        }
        int n = 0;
        for (int p = ink.size() - 1; p >= 0 && n < pots.length; p--) {
            float[] pot = ink.get(p);
            if (t >= pot[0] + 4) continue;
            float left = Math.max(0, (pot[0] - t) / (float) ticks(1.4f));
            put(f, pots[n]).at(pot[1], 0.5f + 9 * left, pot[2]).rotY(t * 0.2f);
            disc(f, blots[n], pot[1], pot[2], 1.6f);
            n++;
        }
    }
}
