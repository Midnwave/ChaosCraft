package com.blockforge.chaoscraft.modes.tutorial.attacks.unique;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * The spelling bee: step on the letter tiles to spell the word on the board, while a very large bee
 * takes a close interest in the best speller.
 */
class SpellingBee extends LessonJob {
    private static final String[] WORDS = {"STAR", "GOLD", "JUMP", "DUCK", "TEAM", "DESK", "PLAN", "CLAP"};
    private static final String SPARE = "BFHIKNORSTUY";

    private final float[][] tiles = new float[8][];
    private final char[] letters = new char[8];
    private Bone[] pads, gilt, shown;
    private Bone board;
    private String word;
    private int step, mistakes, on = -1;
    private float bx, bz, vx, vz, beeSpeed, ring;
    private int stamped = -1;

    @Override
    protected void make() {
        word = WORDS[stage.random.nextInt(WORDS.length)];
        beeSpeed = Math.min(0.16f, stage.option("bee-speed") * stage.speed());
        List<Character> spare = new ArrayList<>();
        for (char c : SPARE.toCharArray()) if (word.indexOf(c) < 0) spare.add(c);
        Collections.shuffle(spare, stage.random);
        List<Character> all = new ArrayList<>();
        for (char c : word.toCharArray()) all.add(c);
        for (int i = 0; i < 4; i++) all.add(spare.get(i));
        Collections.shuffle(all, stage.random);
        double base = stage.random.nextDouble() * Math.PI * 2;
        ring = stage.option("letter-radius");
        pads = new Bone[8];
        gilt = new Bone[8];
        for (int i = 0; i < 8; i++) {
            letters[i] = all.get(i);
            tiles[i] = polar(base + Math.PI * 2 * i / 8, ring);
            pads[i] = bone().add(School.box("white_concrete", 0, 0.03f, 0, 2.0f, 0.06f, 2.0f));
            School.floorSign(pads[i], letters[i], 0, 0.09f, 0, 0.3f, "black_concrete");
            gilt[i] = bone().add(School.box("lime_concrete", 0, 0.05f, 0, 2.3f, 0.04f, 2.3f));
        }
        board = School.board(bone(), 7.4f, 2.6f, 4.2f);
        shown = new Bone[4];
        for (int i = 0; i < 4; i++) {
            shown[i] = bone();
            School.sign(shown[i], word.charAt(i), 0, 0, 0, 0.34f, "white_concrete");
        }
        float[] start = polar(base + Math.PI / 8, 11);
        bx = start[0];
        bz = start[1];
    }

    @Override
    protected float yardRadius() {
        return 12;
    }

    @Override
    protected int window() {
        return 500;
    }

    @Override
    protected String task() {
        return "Spell " + word + ": step on the letters in order";
    }

    @Override
    protected void work(int t, Frame f) {
        int now = -1;
        for (int i = 0; i < 8; i++) {
            Actor p = stage.target;
            if (p.air < 1.3f && p.distanceXZ(tiles[i][0], tiles[i][1]) <= 1.15f) now = i;
        }
        if (now >= 0 && now != on && t >= stage.warn() - 20) {
            if (letters[now] == word.charAt(step)) {
                step++;
                f.sound("block.note_block.xylophone", tiles[now][0], 1, tiles[now][1], 3f, 0.7f + step * 0.2f);
                if (step < 4) f.notice(word.substring(0, step), GOOD);
            } else if (step == 0 || letters[now] != word.charAt(step - 1)) {
                if (step > 0) f.notice("Not " + letters[now] + "! You lose a letter", BAD);
                f.sound("block.note_block.bass", tiles[now][0], 1, tiles[now][1], 3f, 0.6f);
                step = Math.max(0, step - 1);
                mistakes++;
            }
        }
        on = now;
        if (t < stage.warn() + 24) return;
        Actor p = stage.target;
        float dx = p.pos.x - bx;
        float dz = p.pos.z - bz;
        float away = (float) Math.max(0.01, Math.hypot(dx, dz));
        float move = Math.min(beeSpeed, away);
        vx = dx / away * move;
        vz = dz / away * move;
        bx += vx;
        bz += vz;
        stamped = t;
    }

    @Override
    protected List<Hit> hazards(int t) {
        if (stamped < 0) return List.of();
        int ahead = Math.max(0, Math.min(6, t - stamped));
        return List.of(new Hit.Circle(bx + vx * ahead, bz + vz * ahead, fit(0.85f), 0, 2.4f));
    }

    @Override
    protected boolean done() {
        return step >= 4;
    }

    @Override
    protected void show(int t, Frame f) {
        float down = sunk(t);
        for (int i = 0; i < 8; i++) {
            f.bone(pads[i]).at(tiles[i][0], -down * 0.2f, tiles[i][1]);
            int place = word.indexOf(letters[i]);
            if (place >= 0 && place < step) f.bone(gilt[i]).at(tiles[i][0], 0, tiles[i][1]);
            else f.bone(gilt[i]).hide();
        }
        f.bone(board).at(0, -down, 11.4f);
        for (int i = 0; i < 4; i++) {
            float bob = i == step && running(t) ? sin(t * 0.25) * 0.15f : 0;
            f.bone(shown[i]).at((i - 1.5f) * 1.5f, 4.2f - down + bob, 11.25f).scale(i < step ? 0.7f : 1);
        }
        if (running(t)) {
            float x = bx;
            float z = bz;
            float y = 1.2f + sin(t * 0.3) * 0.2f + down;
            f.prop("bee", "mob:bee", x, y, z, (float) Math.toDegrees(-Math.atan2(vx, vz)), 2.6f);
            if (t % 4 == 0) f.warn(new Hit.Circle(x, z, fit(0.85f), 0, 2.4f), 0xFFD820);
            if (t % 20 == 0) f.sound("entity.bee.loop_aggressive", x, 1.5f, z, 2f, 0.8f);
        }
        if (passed(t)) {
            f.notice(mistakes == 0 ? word + "! Spelled perfectly" : word + "! Well spelled", GOOD);
            f.particle("FIREWORK", 0, 4, 9, 40, 2f);
            starAll(f);
        }
        if (succeeded() && mistakes == 0 && t == succeededAt() + 8) starAll(f);
    }

    /** Whether a spot is on a letter that is neither wanted next nor the one just given. */
    private boolean wrong(float x, float z) {
        for (int i = 0; i < 8; i++) {
            if (letters[i] == word.charAt(step) || step > 0 && letters[i] == word.charAt(step - 1)) continue;
            if (Math.hypot(x - tiles[i][0], z - tiles[i][1]) <= 1.4) return true;
        }
        return false;
    }

    @Override
    protected Coach goal(int t, Actor me) {
        if (step >= 4 || t < stage.warn() - 20) return rest("Read the word");
        float x = 0;
        float z = 0;
        for (int i = 0; i < 8; i++) {
            if (letters[i] == word.charAt(step)) {
                x = tiles[i][0];
                z = tiles[i][1];
            }
        }
        if (Math.hypot(bx - me.pos.x, bz - me.pos.z) > 4) {
            return me.distanceXZ(x, z) < 0.5f ? rest("Next letter") : Coach.run(x, z, "Step on " + word.charAt(step));
        }
        // With the bee close, try each way out and take the best one that keeps clear of it
        float bestX = x;
        float bestZ = z;
        float best = -Float.MAX_VALUE;
        for (int i = 0; i < 24; i++) {
            float dx = sin(Math.PI * 2 * i / 24);
            float dz = cos(Math.PI * 2 * i / 24);
            float px = me.pos.x;
            float pz = me.pos.z;
            float ex = bx;
            float ez = bz;
            float nearest = 10;
            boolean trodden = false;
            for (int k = 0; k < 14; k++) {
                px += dx * Sim.SPRINT;
                pz += dz * Sim.SPRINT;
                float gap = (float) Math.max(0.01, Math.hypot(px - ex, pz - ez));
                ex += (px - ex) / gap * beeSpeed;
                ez += (pz - ez) / gap * beeSpeed;
                nearest = Math.min(nearest, gap);
                trodden |= k < 8 && wrong(px, pz);
            }
            float score = -(float) Math.hypot(x - px, z - pz) - Math.max(0, 2.2f - nearest) * 30
                    - Math.max(0, (float) Math.hypot(px, pz) - 10) * 8 - (trodden ? 12 : 0);
            if (score > best) {
                best = score;
                bestX = me.pos.x + dx * 1.5f;
                bestZ = me.pos.z + dz * 1.5f;
            }
        }
        return Coach.run(bestX, bestZ, "Round the bee");
    }
}
