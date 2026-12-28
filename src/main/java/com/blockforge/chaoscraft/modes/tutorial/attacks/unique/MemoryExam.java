package com.blockforge.chaoscraft.modes.tutorial.attacks.unique;

import com.blockforge.chaoscraft.api.rig.*;

/**
 * The memory exam: nine squares, and the answers light up one after another. Then the lights go out and,
 * question by question, everything but the next remembered square gets the ruler. Honours students with
 * three stars or more sit one question extra.
 */
class MemoryExam extends DodgeScript {
    private static final int SHOW = 18, BETWEEN = 5, STUDY = 14;

    private float cell;
    private int[] answers;
    private int first, gap;
    private Bone board;
    private Bone[] tiles, lit, rulers, marks;
    private final java.util.Set<java.util.UUID> wrong = new java.util.HashSet<>();

    @Override
    protected void build() {
        cell = 3f * Math.max(0.85f, Math.min(1.2f, stage.size()));
        rail(Fence.box(0, 0, cell * 1.5f, cell * 1.5f));
        int count = Math.round(stage.option("answers")) + (stage.stacks(stage.target) >= 3 ? 1 : 0);
        gap = Math.max(30, Math.round(stage.option("answer-gap") / stage.speed()));
        answers = new int[count];
        int at = 4;
        for (int i = 0; i < count; i++) {
            // Always a neighbouring square, so it can be reached, and never the same one twice
            int next;
            do {
                int x = at / 3 + stage.random.nextInt(3) - 1;
                int z = at % 3 + stage.random.nextInt(3) - 1;
                next = x < 0 || x > 2 || z < 0 || z > 2 ? at : x * 3 + z;
            } while (next == at);
            answers[i] = at = next;
        }
        first = Math.max(stage.warn(), STUDY + count * (SHOW + BETWEEN)) + 40;

        tiles = new Bone[9];
        lit = new Bone[9];
        rulers = new Bone[9];
        for (int i = 0; i < 9; i++) {
            tiles[i] = bone().add(School.box((i / 3 + i % 3) % 2 == 0 ? "white_concrete" : "light_gray_concrete", 0, 0.03f,
                    0, cell - 0.15f, 0.06f, cell - 0.15f));
            lit[i] = bone().add(School.box("gold_block", 0, 0.08f, 0, cell - 0.5f, 0.08f, cell - 0.5f).glow(0xFFD820));
            rulers[i] = bone();
            rulers[i].add(School.box("stripped_birch_wood", 0, 0, 0, cell * 0.9f, 0.3f, cell * 0.45f));
            for (int k = -3; k <= 3; k++) {
                rulers[i].add(School.box("black_concrete", k * cell * 0.11f, 0.17f, cell * 0.14f, 0.07f, 0.04f,
                        cell * 0.14f));
            }
        }
        board = School.board(bone(), 7, 2.6f, 3.6f);
        marks = new Bone[count];
        for (int i = 0; i < count; i++) {
            marks[i] = bone();
            School.sign(marks[i], (char) ('1' + i), 0, 0, 0, 0.3f, "white_concrete");
        }
    }

    private float x(int tile) {
        return (tile / 3 - 1) * cell;
    }

    private float z(int tile) {
        return (tile % 3 - 1) * cell;
    }

    private int beatOf(int i) {
        return first + i * gap;
    }

    @Override
    public Fence fence(int t) {
        return Fence.box(0, 0, cell * 1.5f, cell * 1.5f);
    }

    /** The slapped part of a square. The outer squares reach past the fence, so no edge is safe. */
    private Hit slap(int tile) {
        float[] x = span(tile / 3);
        float[] z = span(tile % 3);
        return new Hit.Rect((x[0] + x[1]) / 2, (z[0] + z[1]) / 2, (x[1] - x[0]) / 2, (z[1] - z[0]) / 2, 0, 0, 3);
    }

    private float[] span(int index) {
        float from = (index - 1.5f) * cell;
        return new float[]{index == 0 ? from - 1 : from + 0.3f, index == 2 ? from + cell + 1 : from + cell - 0.3f};
    }

    @Override
    public int duration() {
        return beatOf(answers.length - 1) + 44;
    }

    @Override
    protected void frame(int t, Frame f) {
        float down = 6 * (1 - smooth(t / 18f));
        float far = cell * 1.5f + 2.5f;
        f.bone(board).at(0, -down, far);
        for (int i = 0; i < 9; i++) {
            f.bone(tiles[i]).at(x(i), -down * 0.3f, z(i));
            f.bone(lit[i]).hide();
            f.bone(rulers[i]).hide();
        }
        for (Bone mark : marks) f.bone(mark).hide();
        if (t == 4) f.notice("Memory exam: remember the squares in order", 0xFFD84A);

        int shown = (t - STUDY) / (SHOW + BETWEEN);
        if (t >= STUDY && shown < answers.length && (t - STUDY) % (SHOW + BETWEEN) < SHOW) {
            int tile = answers[shown];
            f.bone(lit[tile]).at(x(tile), 0, z(tile));
            Frame.State mark = f.bone(marks[shown]);
            mark.visible = true;
            mark.at(0, 3.6f - down, far - 0.05f).scale(1.6f);
            if ((t - STUDY) % (SHOW + BETWEEN) == 0) {
                f.sound("block.note_block.chime", x(tile), 1, z(tile), 4f, 0.7f + tile * 0.12f);
                f.particle("END_ROD", x(tile), 0.6f, z(tile), 15, cell / 4);
            }
        }
        if (t == first - 36) f.sign("Pencils down. Stand on answer 1", 6, 0xFF8040);

        for (int i = 0; i < answers.length; i++) {
            int beat = beatOf(i);
            int left = beat - t;
            if (left > 0 && left <= 24) {
                // Every square flashes: which one is safe is for you to remember
                if (t % 6 < 3) {
                    for (int k = 0; k < 9; k++) {
                        f.warn(new Hit.Rect(x(k), z(k), cell / 2 - 0.25f, cell / 2 - 0.25f, 0, 0, 3), 0xFF4030);
                    }
                }
                Frame.State mark = f.bone(marks[i]);
                mark.visible = true;
                mark.at(0, 3.6f - down, far - 0.05f).scale(1.6f);
                if (left % 8 == 0) f.sound("block.note_block.hat", 0, 2, 0, 3f, 1.2f + (24 - left) / 30f);
            }
            if (t == beat) {
                f.sound("block.wood.break", 0, 1, 0, 5f, 0.5f);
                for (Actor actor : stage.actors) {
                    if (Math.abs(actor.pos.x - x(answers[i])) > cell / 2 || Math.abs(actor.pos.z - z(answers[i])) > cell / 2) {
                        wrong.add(actor.id);
                    }
                }
                if (i + 1 < answers.length) f.sign("Now answer " + (i + 2), 6, 0xFF8040);
            }
            if (t >= beat && t < beat + 12) {
                for (int k = 0; k < 9; k++) {
                    if (k == answers[i]) continue;
                    f.bone(rulers[k]).at(x(k), 0.2f + Math.max(0, t - beat - 3) * 0.4f, z(k));
                    if (t < beat + 2) f.hit(slap(k));
                    if (t == beat) f.particle("POOF", x(k), 0.3f, z(k), 6, cell / 4);
                }
                f.bone(lit[answers[i]]).at(x(answers[i]), 0, z(answers[i]));
            } else if (left > 0 && left <= 8) {
                for (int k = 0; k < 9; k++) {
                    if (k != answers[i]) f.bone(rulers[k]).at(x(k), 0.6f + left * 0.45f, z(k));
                }
            }
        }
        if (t == beatOf(answers.length - 1) + 14) {
            f.tally("Exam over", 0x80FF80);
            f.sound("entity.player.levelup", 0, 1, 0, 1.5f, 1.4f);
            for (Actor actor : stage.actors) {
                if (!wrong.contains(actor.id)) LessonJob.star(f, actor);
            }
        }
    }

    @Override
    public Coach coach(int t, Actor me) {
        if (t < first - 40) return Coach.NONE;
        for (int i = 0; i < answers.length; i++) {
            if (t <= beatOf(i) + 2) return Coach.run(x(answers[i]), z(answers[i]), "The next square you saw");
        }
        return Coach.NONE;
    }
}
