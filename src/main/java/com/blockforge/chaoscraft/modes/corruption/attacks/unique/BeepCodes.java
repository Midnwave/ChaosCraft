package com.blockforge.chaoscraft.modes.corruption.attacks.unique;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * The broken machine beeps out its error code, one sign at a time. Then the errors come, in that order and
 * with no sign at all: jump, duck or freeze from memory. A whole code with no mistake cures a stack.
 */
public class BeepCodes extends DodgeScript {
    private static final int JUMP = 0, DUCK = 1, FREEZE = 2;
    private static final int PAUSE = 30, REST = 24;

    private int codes, beeps, beat;
    private int[][] code;
    private Bone tower;
    private Bone[] signs, lamps;
    private final Set<UUID> slipped = new HashSet<>();
    private final Map<UUID, float[]> stood = new HashMap<>();

    @Override
    protected void build() {
        codes = Math.round(stage.option("codes"));
        beeps = Math.round(stage.option("beeps"));
        beat = Math.max(20, Math.round(stage.option("beat-ticks") / stage.speed()));
        code = new int[codes][beeps];
        for (int[] each : code) {
            for (int i = 0; i < beeps; i++) each[i] = stage.random.nextInt(3);
            // Always something that cannot be slept through
            each[stage.random.nextInt(beeps)] = JUMP;
        }
        tower = bone();
        tower.add(Sys.box("polished_blackstone", 0, 1.4f, 0, 2.2f, 2.8f, 1.6f));
        tower.add(Sys.box("iron_block", 0, 2.86f, 0, 2.4f, 0.14f, 1.8f));
        for (int s = -1; s <= 1; s += 2) {
            for (int k = 0; k < 2; k++) {
                float y = 0.75f + k * 1.3f;
                tower.add(Sys.box("gray_concrete", 0, y, s * 0.84f, 1f, 1f, 0.1f));
                tower.add(Sys.box("black_concrete", 0, y, s * 0.9f, 0.6f, 0.6f, 0.08f));
                tower.add(Sys.box("iron_block", 0, y, s * 0.95f, 0.2f, 0.2f, 0.06f));
            }
        }
        signs = new Bone[3];
        for (int i = 0; i < 3; i++) signs[i] = bone();
        // Jump: a low bar and an arrow up
        signs[JUMP].add(Sys.box("magenta_concrete", 0, -0.9f, 0, 2.6f, 0.4f, 0.3f));
        signs[JUMP].add(Sys.box("white_concrete", 0, 0, 0, 0.3f, 1.1f, 0.2f));
        for (int s = -1; s <= 1; s += 2) {
            signs[JUMP].add(Sys.beam("white_concrete", 0, 0.8f, 0, s * 0.6f, 0.2f, 0, 0.28f));
        }
        // Duck: a high bar and an arrow down
        signs[DUCK].add(Sys.box("cyan_concrete", 0, 0.9f, 0, 2.6f, 0.4f, 0.3f));
        signs[DUCK].add(Sys.box("white_concrete", 0, 0, 0, 0.3f, 1.1f, 0.2f));
        for (int s = -1; s <= 1; s += 2) {
            signs[DUCK].add(Sys.beam("white_concrete", 0, -0.8f, 0, s * 0.6f, -0.2f, 0, 0.28f));
        }
        // Freeze: a red stop sign
        signs[FREEZE].add(Sys.box("red_concrete", 0, 0, 0, 1.8f, 1.8f, 0.2f));
        signs[FREEZE].add(Sys.box("red_concrete", 0, 0, 0, 1.8f, 1.8f, 0.18f).rotZ(0.785));
        for (int s = -1; s <= 1; s += 2) signs[FREEZE].add(Sys.box("white_concrete", s * 0.3f, 0, 0, 0.3f, 1.2f, 0.26f));
        lamps = new Bone[beeps];
        for (int i = 0; i < beeps; i++) {
            lamps[i] = bone();
            lamps[i].add(Sys.box("sea_lantern", (i - (beeps - 1) / 2f) * 0.5f, 3.2f, 0, 0.3f, 0.3f, 0.3f));
        }
        Bone border = bone();
        Sys.border(border, Fence.circle(0, 0, 10));
        boundary(border);
    }

    private int round() {
        return beeps * beat * 2 + PAUSE + REST;
    }

    private int start(int c) {
        return stage.warn() + c * round();
    }

    /** The tick on which beat i of code c lands. */
    private int lands(int c, int i) {
        return start(c) + beeps * beat + PAUSE + i * beat;
    }

    @Override
    public int duration() {
        return start(codes) + 8;
    }

    @Override
    public Fence fence(int t) {
        return Fence.circle(0, 0, 10);
    }

    @Override
    protected void frame(int t, Frame f) {
        float grow = smooth(t / 16f);
        Sys.pose(f, tower).at(0, -3 * (1 - grow), 0);
        Sys.hide(f, signs);
        Sys.hide(f, lamps);
        int c = t < stage.warn() ? -1 : (t - stage.warn()) / round();
        if (t == 3) f.notice("Listen to the code, then do it from memory", Sys.DATA);
        if (c < 0 || c >= codes) return;
        int into = t - start(c);
        float look = (float) Math.atan2(stage.target.pos.x, stage.target.pos.z);
        if (into == 0) slipped.clear();
        if (into < beeps * beat) {
            int i = into / beat, within = into % beat;
            int kind = code[c][i];
            for (int k = 0; k <= i; k++) Sys.pose(f, lamps[k]).at(0, 0, 0);
            if (within < beat - 4) {
                float pop = smooth(within / 5f);
                Sys.pose(f, signs[kind]).at(0, 4.8f, 0).rotY(look).scale(pop);
            }
            if (within == 0) {
                f.sound("block.note_block.bit", 0, 4, 0, 4f, kind == JUMP ? 1.6f : kind == DUCK ? 1f : 0.55f);
                f.sign((i + 1) + ": " + (kind == JUMP ? "JUMP" : kind == DUCK ? "DUCK" : "FREEZE"), 6.5f,
                        kind == JUMP ? Sys.VIRUS : kind == DUCK ? Sys.DATA : Sys.BAD);
            }
            return;
        }
        if (into == beeps * beat + 4) {
            f.sign("NOW: from memory!", 6.5f, Sys.GOLD);
            f.sound("block.note_block.pling", 0, 4, 0, 4f, 1.9f);
        }
        for (int i = 0; i < beeps; i++) {
            int e = lands(c, i);
            int kind = code[c][i];
            // A ring closing on each player keeps time, and says nothing else
            if (t > e - 16 && t <= e && t % 2 == 0) {
                for (Actor actor : stage.actors) {
                    if (actor.distanceXZ(0, 0) > 16) continue;
                    com.blockforge.chaoscraft.modes.corruption.attacks.display.Rot.ringDust(f, Sys.WHITE, actor.pos.x,
                            actor.pos.z, 0.6f + (e - t) * 0.14f, 0.15f, 14);
                }
            }
            if (t >= e) Sys.pose(f, lamps[i]).at(0, 0, 0);
            int length = kind == JUMP ? 3 : kind == DUCK ? 4 : 10;
            if (t < e || t >= e + length) continue;
            for (Actor actor : stage.actors) {
                if (actor.distanceXZ(0, 0) > 16) continue;
                if (kind == FREEZE) f.hit(new Hit.Motion(actor.pos.x, actor.pos.z, 0.6f));
                else f.hit(new Hit.Circle(actor.pos.x, actor.pos.z, 0.05f, kind == JUMP ? 0 : Sys.HEAD,
                        kind == JUMP ? Sys.LOW : Sys.ROOF));
                if (kind == JUMP && t == e + 1 && actor.air <= Sys.LOW) slipped.add(actor.id);
                if (kind == DUCK && t == e + 1 && !actor.sneaking) slipped.add(actor.id);
                if (kind == FREEZE && t == e) stood.put(actor.id, new float[]{actor.pos.x, actor.pos.z});
                if (kind == FREEZE && t == e + 8) {
                    float[] was = stood.get(actor.id);
                    if (was == null || actor.distanceXZ(was[0], was[1]) > 0.05f || actor.air > 0.05f) {
                        slipped.add(actor.id);
                    }
                }
            }
            if (t == e) {
                f.sound("block.anvil.land", 0, 2, 0, 1.2f, 1.4f);
                f.particle("ELECTRIC_SPARK", 0, 3.5f, 0, 20, 1f);
            }
        }
        if (t == lands(c, beeps - 1) + 12) {
            for (Actor actor : stage.actors) {
                if (slipped.contains(actor.id) || actor.distanceXZ(0, 0) > 16) continue;
                stage.release(actor);
                Sys.ding(f, actor.pos.x, 1.5f, actor.pos.z);
            }
        }
    }

    @Override
    public Coach coach(int t, Actor me) {
        if (t < stage.warn()) return Coach.NONE;
        int c = (t - stage.warn()) / round();
        if (c >= codes) return Coach.NONE;
        for (int i = 0; i < beeps; i++) {
            int e = lands(c, i);
            int kind = code[c][i];
            if (kind == JUMP && t == e - 2 && me.air <= 0.001f) return Coach.jumpNow();
            if (kind == DUCK && t >= e - 2 && t < e + 4) return Coach.duck();
        }
        return Coach.NONE;
    }
}
