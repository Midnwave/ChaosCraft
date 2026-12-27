package com.blockforge.chaoscraft.modes.devilsdream.attacks.unique;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

import static com.blockforge.chaoscraft.modes.devilsdream.attacks.display.Toys.*;

/**
 * The devil's contract covers the floor and burns, all but two seals. The golden one is wide and
 * close, and signing on it costs you dread. The black one is small, far off, over the ink, and free.
 */
final class SignTheContract extends Omen {
    private static final int BURN = 4;

    private record Clause(int from, int burns, int goldI, int goldJ, int wide, int blackI, int blackJ) {
        boolean golden(int i, int j) {
            return i >= goldI && i < goldI + wide && j >= goldJ && j < goldJ + 2;
        }

        float goldX() {
            return 2 * goldI + wide - 1;
        }

        float goldZ() {
            return 2 * goldJ + 1;
        }
    }

    private final List<Clause> clauses = new ArrayList<>();
    private final List<Actor> signed = new ArrayList<>();
    private Bone[] sheet, fire;
    private Bone gold, black, ink, quill;
    private int count, read, first;
    private boolean inked;

    @Override
    protected void build() {
        count = count("clauses");
        read = timed(stage.option("read-ticks"), 46);
        inked = stage.option("ink") >= 0.5f;
        first = Math.max(10, stage.warn() - 14);
        hold(Fence.box(0, 0, 7, 7));

        sheet = bones(49);
        fire = bones(49);
        for (int n = 0; n < 49; n++) {
            box(sheet[n], n % 2 == 0 ? "smooth_sandstone" : "cut_sandstone", 0, 0.02f, 0, 1.92f, 0.04f, 1.92f);
            box(fire[n], "magma_block", 0, 0.06f, 0, 1.8f, 0.1f, 1.8f);
        }
        gold = bone();
        box(gold, "gold_block", 0, 0.14f, 0, 3.4f, 0.1f, 3.4f);
        box(gold, "raw_gold_block", 0, 0.22f, 0, 1.6f, 0.1f, 1.6f);
        black = bone();
        box(black, "obsidian", 0, 0.14f, 0, 1.6f, 0.1f, 1.6f);
        box(black, "crying_obsidian", 0, 0.24f, 0, 0.8f, 0.1f, 0.8f);
        ink = bone();
        box(ink, "black_concrete", 0, 0, 0, 0.6f, 0.1f, 1);
        quill = bone();
        beam(quill, "bone_block", 0, 0, 0, 0.5f, 1.6f, 0, 0.16f);
        for (int i = 0; i < 5; i++) {
            beam(quill, "white_wool", 0.2f + i * 0.07f, 0.65f + i * 0.22f, 0, 0.75f + i * 0.07f, 1.05f + i * 0.22f, 0,
                    0.14f);
        }
    }

    @Override
    public int duration() {
        return first + count * (read + 14) + 20;
    }

    private static boolean middle(int i, int j) {
        return i == 0 && j == 0;
    }

    private Clause draw(int t) {
        Actor mark = stage.target;
        int wide = fear().worst() >= 3 ? 3 : 2;
        for (int attempt = 0; attempt < 300; attempt++) {
            int gi = stage.random.nextInt(8 - wide) - 3;
            int gj = stage.random.nextInt(6) - 3;
            int bi = stage.random.nextInt(7) - 3;
            int bj = stage.random.nextInt(7) - 3;
            Clause clause = new Clause(t, t + read, gi, gj, wide, bi, bj);
            if (middle(bi, bj) || clause.golden(0, 0)) continue;
            if (bi >= gi - 1 && bi <= gi + wide && bj >= gj - 1 && bj <= gj + 2) continue;
            float near = mark.distanceXZ(clause.goldX(), clause.goldZ());
            float far = mark.distanceXZ(2 * bi, 2 * bj);
            if (near >= 2.5f && near <= 7 && far >= near + 1.5f && far <= 10) return clause;
        }
        return mark.pos.x <= 0
                ? new Clause(t, t + read, 1, 1, wide, -3, -3)
                : new Clause(t, t + read, -3, 1, wide, 3, -3);
    }

    @Override
    protected void step(int t, Frame f) {
        if (clauses.size() < count && t == first + clauses.size() * (read + 14)) {
            Clause clause = draw(t);
            clauses.add(clause);
            for (int i = -3; i <= 3; i++) {
                for (int j = -3; j <= 3; j++) {
                    if (clause.golden(i, j) || i == clause.blackI() && j == clause.blackJ()) continue;
                    threats.addUnmarked(new Hit.Rect(2 * i, 2 * j, 1, 1, 0, 0, 2.6f), clause.burns(), BURN);
                }
            }
            if (inked) {
                float[] line = inkLine(clause);
                threats.add(new Hit.Lane(line[0], line[1], line[2], line[3], 0.6f, 0, 0.4f), t + 18, read - 22);
            }
            f.notice("Sign here", 0xFFD84A);
            f.sound("item.book.page_turn", 0, 1, 0, 3f, 0.6f);
        }
        if (!clauses.isEmpty()) {
            Clause clause = clauses.getLast();
            if (t == clause.burns()) {
                for (Actor actor : stage.actors) {
                    if (Math.abs(actor.pos.x - clause.goldX()) > clause.wide()
                            || Math.abs(actor.pos.z - clause.goldZ()) > 2) continue;
                    signed.add(actor);
                    fear().frighten(f, actor);
                    f.notice("Signed in gold: it keeps a piece of you", 0xFFB020);
                }
                f.sound("item.firecharge.use", 0, 1, 0, 3f, 0.6f);
                f.sound("entity.blaze.shoot", 0, 1, 0, 3f, 0.5f);
            }
        }
        if (t == duration() - 18) {
            for (Actor actor : stage.actors) if (!signed.contains(actor)) fear().soothe(actor);
        }
        scene(t, f);
    }

    /** A line of ink across the way from the golden seal to the black one. */
    private static float[] inkLine(Clause clause) {
        float gx = clause.goldX();
        float gz = clause.goldZ();
        float dx = 2 * clause.blackI() - gx;
        float dz = 2 * clause.blackJ() - gz;
        float length = (float) Math.hypot(dx, dz);
        float mx = gx + dx / 2;
        float mz = gz + dz / 2;
        float px = -dz / length * 4;
        float pz = dx / length * 4;
        return new float[]{mx - px, mz - pz, mx + px, mz + pz};
    }

    private void scene(int t, Frame f) {
        Clause clause = clauses.isEmpty() ? null : clauses.getLast();
        boolean reading = clause != null && t < clause.burns();
        boolean burning = clause != null && t >= clause.burns() && t < clause.burns() + 10;
        float rise = smooth(t / 20f);
        for (int n = 0; n < 49; n++) {
            int i = n / 7 - 3;
            int j = n % 7 - 3;
            put(f, sheet[n], 2 * i, -0.3f * (1 - rise), 2 * j);
            boolean doomed = clause != null && !clause.golden(i, j) && !(i == clause.blackI() && j == clause.blackJ());
            if (doomed && burning) {
                put(f, fire[n], 2 * i, 0, 2 * j).scale(1, 1 + (clause.burns() + 10 - t) * 0.6f, 1);
                if (t == clause.burns() && n % 3 == 0) f.particle("FLAME", 2 * i, 0.5f, 2 * j, 12, 0.7f);
            } else {
                hide(f, fire[n]);
            }
        }
        if (clause == null || t >= clause.burns() + 10) {
            hide(f, gold, black, ink, quill);
            return;
        }
        float in = smooth((t - clause.from()) / 8f);
        put(f, gold, clause.goldX(), -0.4f * (1 - in), clause.goldZ()).scale(clause.wide() / 2f, 1, 1);
        put(f, black, 2 * clause.blackI(), -0.4f * (1 - in), 2 * clause.blackJ());
        put(f, quill, clause.goldX(), 1.6f + sin(t * 0.15f) * 0.2f, clause.goldZ()).rotY(t * 0.05f);
        if (inked && t >= clause.from() + 12 && t < clause.burns() - 4) {
            float[] line = inkLine(clause);
            span(f, ink, line[0], line[1], line[2], line[3], t < clause.from() + 18 ? 0.02f : 0.2f);
        } else {
            hide(f, ink);
        }
        if (!reading) return;
        f.warn(new Hit.Rect(clause.goldX(), clause.goldZ(), clause.wide(), 2, 0, 0, 1), 0xFFD040);
        f.warn(new Hit.Rect(2 * clause.blackI(), 2 * clause.blackJ(), 1, 1, 0, 0, 1), 0x8040C0);
        int left = clause.burns() - t;
        if (left <= 40 && left % 8 == 0) f.sound("block.note_block.hat", 0, 2, 0, 3f, 1.6f - left / 60f);
    }

    @Override
    protected Coach wish(int t, Actor me) {
        if (clauses.isEmpty()) return Coach.NONE;
        Clause clause = clauses.getLast();
        return Coach.run(2 * clause.blackI(), 2 * clause.blackJ(), "The black seal is free");
    }
}
