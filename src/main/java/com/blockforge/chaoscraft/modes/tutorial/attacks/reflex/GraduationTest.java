package com.blockforge.chaoscraft.modes.tutorial.attacks.reflex;

import com.blockforge.chaoscraft.api.rig.*;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

/**
 * The last lesson: the blackboard chalks up one move after another and you have to make it in time.
 * Every move of the course is on the paper.
 */
class GraduationTest extends Drill {
    private static final float BZ = 10, FIRST = 1, WAVE = 0.45f, LAST = 18;
    private static final int JUMP = 0, DUCK = 1, STEP = 2, FREEZE = 3, TURN = 4, SEGMENTS = 40;

    private Bone board, teacher;
    private final Bone[] icons = new Bone[5];
    private final Bone[] waves = new Bone[2];
    private int[] kinds, calls;
    private Vector3f[] spots;

    @Override
    protected void build() {
        int count = Math.round(stage.option("commands"));
        float gap = stage.option("gap-ticks");
        float speedUp = stage.option("speed-up");
        kinds = new int[count];
        calls = new int[count];
        spots = new Vector3f[count];
        // All five moves first, in any order, then more of whatever comes
        int[] order = {JUMP, DUCK, STEP, FREEZE, TURN};
        for (int i = order.length - 1; i > 0; i--) {
            int j = stage.random.nextInt(i + 1);
            int swap = order[i];
            order[i] = order[j];
            order[j] = swap;
        }
        int at = stage.warn();
        for (int i = 0; i < count; i++) {
            kinds[i] = i < order.length ? order[i] : (kinds[i - 1] + 1 + stage.random.nextInt(4)) % 5;
            calls[i] = at;
            at += beat(gap * (1 - speedUp * (count > 1 ? i / (float) (count - 1) : 0)), 46);
        }
        board = bone();
        board.add(Kit.box("green_concrete", 0, 3.4f, 0.1f, 6.4f, 3.8f, 0.2f));
        board.add(Kit.box("stripped_oak_log[axis=x]", 0, 5.45f, 0.05f, 6.9f, 0.3f, 0.35f));
        board.add(Kit.box("stripped_oak_log[axis=x]", 0, 1.35f, -0.05f, 6.9f, 0.3f, 0.55f));
        board.add(Kit.box("white_concrete", -2.3f, 1.55f, -0.15f, 0.4f, 0.1f, 0.14f));
        for (int side = -1; side <= 1; side += 2) {
            board.add(Kit.box("stripped_oak_log", side * 3.35f, 2.8f, 0.05f, 0.3f, 5.6f, 0.35f));
        }
        teacher = Kit.buddy(bone(), 1.1f, "purple_wool", "black_concrete");
        teacher.add(Kit.box("black_concrete", 0, 3.05f, 0, 1.3f, 0.08f, 1.3f));
        teacher.add(Kit.box("gold_block", 0.6f, 2.85f, 0.4f, 0.08f, 0.45f, 0.08f));
        teacher.add(Kit.box("white_concrete", 0, 2.55f, 0.43f, 0.66f, 0.07f, 0.04f));

        // An arrow up, an arrow down, a cross, a stop hand and a struck-out eye
        for (int i = 0; i < icons.length; i++) icons[i] = bone();
        for (int k = 0; k < 2; k++) {
            Bone arrow = icons[k == 0 ? JUMP : DUCK];
            float up = k == 0 ? 1 : -1;
            arrow.add(Kit.box("white_concrete", 0, -up * 0.35f, 0, 0.45f, 1.7f, 0.08f));
            arrow.add(Kit.beam("white_concrete", -0.9f, up * 0.25f, 0, 0, up * 1.2f, 0, 0.3f));
            arrow.add(Kit.beam("white_concrete", 0.9f, up * 0.25f, 0, 0, up * 1.2f, 0, 0.3f));
        }
        icons[STEP].add(Kit.box("red_concrete", 0, 0, 0, 0.42f, 2.6f, 0.08f).rotZ(Math.PI / 4));
        icons[STEP].add(Kit.box("red_concrete", 0, 0, 0.001f, 0.42f, 2.6f, 0.08f).rotZ(-Math.PI / 4));
        icons[FREEZE].add(Kit.box("white_concrete", 0, -0.45f, 0, 1.2f, 1.1f, 0.08f));
        for (int i = 0; i < 4; i++) {
            icons[FREEZE].add(Kit.box("white_concrete", -0.46f + i * 0.31f, 0.55f, 0, 0.24f, 1.0f, 0.08f));
        }
        icons[FREEZE].add(Kit.box("white_concrete", 0.85f, -0.3f, 0, 0.7f, 0.28f, 0.08f).rotZ(0.6));
        for (int side = -1; side <= 1; side += 2) {
            icons[TURN].add(Kit.beam("white_concrete", -1.3f, 0, 0, 0, side * 0.75f, 0, 0.2f));
            icons[TURN].add(Kit.beam("white_concrete", 1.3f, 0, 0, 0, side * 0.75f, 0, 0.2f));
        }
        icons[TURN].add(Kit.box("light_blue_concrete", 0, 0, 0, 0.6f, 0.6f, 0.08f));
        icons[TURN].add(Kit.beam("red_concrete", -1.1f, -1.0f, -0.06f, 1.1f, 1.0f, -0.06f, 0.24f));
        for (int k = 0; k < 2; k++) {
            waves[k] = bone();
            for (int i = 0; i < SEGMENTS; i++) {
                double a = Math.PI * 2 * i / SEGMENTS;
                waves[k].add(Kit.box(k == 0 ? "orange_concrete" : "light_blue_concrete", sin(a), k == 0 ? 0.2f : 2.0f,
                        cos(a), 0.162f, 0.3f, 0.02f).rotY(a));
            }
        }
        yard(Fence.circle(0, 0, 7));
    }

    @Override
    public int duration() {
        return calls[calls.length - 1] + 64;
    }

    private float radius(int i, int t) {
        return FIRST + (t - calls[i] - 12) * WAVE;
    }

    private boolean rippling(int i, int t) {
        return (kinds[i] == JUMP || kinds[i] == DUCK) && t >= calls[i] + 12 && radius(i, t) <= LAST;
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        for (int i = 0; i < kinds.length; i++) {
            int u = t - calls[i];
            if (rippling(i, t)) {
                hits.add(new Hit.Ring(0, BZ, radius(i, t), 0.4f, kinds[i] == JUMP ? 0 : 1.6f,
                        kinds[i] == JUMP ? 0.5f : 2.4f));
            }
            if (kinds[i] == STEP && spots[i] != null && u >= 30 && u < 33) {
                hits.add(new Hit.Circle(spots[i].x, spots[i].z, 1.6f * Math.max(0.8f, Math.min(1.4f, stage.size())), 0, 3));
            }
            if (kinds[i] == FREEZE && u >= 24 && u < 44) hits.add(new Hit.Motion(0, 0, 12));
            if (kinds[i] == TURN && u >= 24 && u < 36) hits.add(new Hit.Stare(0, BZ, 0, 0, 12));
        }
        return hits;
    }

    @Override
    protected void show(int t, Frame f) {
        countIn(t, f);
        float y = -sunk(t);
        f.bone(board).at(0, y, BZ);
        float yaw = (float) Math.atan2(stage.target.pos.x - 4.8f, stage.target.pos.z - BZ);
        f.bone(teacher).at(4.8f, y, BZ - 0.6f).rotY(yaw);
        for (Bone icon : icons) hide(f, icon);
        hide(f, waves[0], waves[1]);
        if (t == stage.warn() - 30) f.notice("Final test: do what the board says", 0xFFD040);
        for (int i = 0; i < kinds.length; i++) {
            int u = t - calls[i];
            int kind = kinds[i];
            if (u == 0) {
                if (kind == STEP) {
                    spots[i] = heading(30);
                    replan();
                }
                String[] words = {"JUMP!", "DUCK!", "STEP ASIDE!", "FREEZE!", "DON'T LOOK!"};
                int[] colours = {0xFF9020, 0x40C0FF, 0xFF4040, 0xFFFFFF, 0xFFE040};
                f.sign(words[kind], 6.5f, colours[kind]);
                f.sound("block.note_block.chime", 0, 3, BZ, 5f, 0.7f + kind * 0.25f);
                f.particle("WHITE_SMOKE", 0, 3.4f, BZ - 0.4f, 20, 1.2f);
            }
            if (u >= 0 && u < 40) {
                float pop = smooth(u / 5f);
                reveal(f, icons[kind]).at(0, y + 3.4f, BZ - 0.08f).scale(pop);
            }
            if (rippling(i, t)) {
                float r = radius(i, t);
                reveal(f, waves[kind]).at(0, 0, BZ).scale(r, 1, r);
                if (u == 12) f.sound("entity.player.attack.sweep", 0, 1, BZ, 4f, kind == JUMP ? 0.6f : 1.4f);
            }
            if (kind == STEP && spots[i] != null) {
                if (u >= 0 && u < 30) mark(f, t, new Hit.Circle(spots[i].x, spots[i].z,
                        1.6f * Math.max(0.8f, Math.min(1.4f, stage.size())), 0, 3));
                if (u == 30) {
                    f.sound("item.mace.smash_ground", spots[i].x, 0, spots[i].z, 2f, 1.3f);
                    f.particle("EXPLOSION", spots[i].x, 0.6f, spots[i].z, 3, 0.6f);
                }
            }
            if (kind == FREEZE && u >= 16 && u < 44 && t % 4 == 0) {
                Kit.circle(f, 0xFF3030, stage.target.pos.x, stage.target.pos.z, 0.8f, 0.2f, 12);
            }
            if (kind == TURN && u == 24) {
                f.sound("block.beacon.activate", 0, 3, BZ, 4f, 2f);
                f.particle("END_ROD", 0, 3.4f, BZ - 0.6f, 60, 1.5f);
            }
        }
        cheer(t, f);
    }

    @Override
    public int immunityTicks() {
        return 16;
    }
}
