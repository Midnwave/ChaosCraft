package com.blockforge.chaoscraft.modes.chain.attacks.unique;

import com.blockforge.chaoscraft.api.rig.*;

/**
 * The cells go round on a turntable, each marked with a tally of lamps: none, one or two. When the drum
 * stops, the only floor that will not burn is a cell whose tally matches the shackles you are wearing.
 * Count your own irons, then count theirs.
 */
public class SentenceCells extends DodgeScript {
    private static final int CELLS = 6;
    private static final float ROUND = 5.6f, INSIDE = 1.35f;

    private final Bone[] cell = new Bone[CELLS], none = new Bone[CELLS], one = new Bone[CELLS], two = new Bone[CELLS];
    private Bone table;
    private int[][] tally;
    private float[] turn;
    private int rounds, span;

    @Override
    protected void build() {
        rounds = Math.round(stage.option("rounds"));
        span = Math.max(70, Math.round(stage.option("round-ticks") / stage.speed()));
        tally = new int[rounds][CELLS];
        turn = new float[rounds];
        float angle = stage.random.nextFloat() * 6.283f;
        for (int r = 0; r < rounds; r++) {
            for (int i = 0; i < CELLS; i++) tally[r][i] = i % 3;
            for (int i = CELLS - 1; i > 0; i--) {
                int j = stage.random.nextInt(i + 1);
                int swap = tally[r][i];
                tally[r][i] = tally[r][j];
                tally[r][j] = swap;
            }
            turn[r] = angle;
            angle += (1 + stage.random.nextFloat() * 1.4f) * (stage.random.nextBoolean() ? 1 : -1);
        }
        table = bone();
        Irons.ring(table, "polished_blackstone", ROUND, 36, 2.7f, 0.08f, 0.04f);
        Irons.ring(table, "iron_block", ROUND + 1.4f, 36, 0.2f, 0.14f, 0.1f);
        Irons.post(table, 0, 0, 0.9f, 0.6f);
        for (int i = 0; i < CELLS; i++) {
            cell[i] = bone();
            for (int sx = -1; sx <= 1; sx += 2) {
                for (int sz = -1; sz <= 1; sz += 2) Irons.box(cell[i], "iron_block", sx * 1.1f, 1.2f, sz * 1.1f, 0.14f, 2.4f, 0.14f);
                Irons.beam(cell[i], "polished_blackstone", sx * 1.1f, 2.4f, -1.1f, sx * 1.1f, 2.4f, 1.1f, 0.18f);
                Irons.beam(cell[i], "polished_blackstone", -1.1f, 2.4f, sx * 1.1f, 1.1f, 2.4f, sx * 1.1f, 0.18f);
            }
            Irons.box(cell[i], "smooth_stone", 0, 0.1f, 0, 2.0f, 0.06f, 2.0f);
            none[i] = bone();
            Irons.box(none[i], "black_concrete", 0, 0, 0, 0.9f, 0.14f, 0.14f);
            one[i] = bone();
            Irons.box(one[i], "ochre_froglight", 0, 0, 0, 0.55f, 0.55f, 0.55f).glow(0xFFD24A);
            two[i] = bone();
            for (int side = -1; side <= 1; side += 2) {
                Irons.box(two[i], "ochre_froglight", side * 0.45f, 0, 0, 0.55f, 0.55f, 0.55f).glow(0xFFD24A);
            }
        }
        rail(fence(0));
    }

    @Override
    public int duration() {
        return stage.warn() + rounds * span + 16;
    }

    @Override
    public Fence fence(int t) {
        return Fence.circle(0, 0, 8);
    }

    private int round(int t) {
        return Math.max(0, Math.min(rounds - 1, (t - stage.warn()) / span));
    }

    private int judged(int r) {
        return stage.warn() + r * span + span - 8;
    }

    private float[] spot(int r, int i) {
        double a = turn[r] + Math.PI * 2 * i / CELLS;
        return new float[]{sin(a) * ROUND, cos(a) * ROUND};
    }

    private int owed(Actor actor) {
        return Math.min(2, stage.stacks(actor));
    }

    private boolean safe(int r, Actor actor) {
        for (int i = 0; i < CELLS; i++) {
            float[] p = spot(r, i);
            if (tally[r][i] == owed(actor) && actor.distanceXZ(p[0], p[1]) <= INSIDE) return true;
        }
        return false;
    }

    @Override
    protected void frame(int t, Frame f) {
        int r = round(t);
        int since = t - stage.warn() - r * span;
        float rise = smooth(t / (stage.warn() * 0.8f));
        float spin = r == 0 ? 1 : smooth(since / 24f);
        float angle = r == 0 ? turn[0] : turn[r - 1] + wrap(turn[r] - turn[r - 1]) * spin;
        int left = judged(r) - t;
        f.bone(table).at(0, -0.6f * (1 - rise), 0).rotY(angle);
        for (int i = 0; i < CELLS; i++) {
            double a = angle + Math.PI * 2 * i / CELLS;
            float x = sin(a) * ROUND, z = cos(a) * ROUND;
            float sink = -3 * (1 - rise);
            f.bone(cell[i]).at(x, sink, z).rotY(a);
            // The tallies are dark while the drum turns
            boolean lit = spin >= 1;
            int marks = lit ? tally[r][i] : -1;
            f.bone(none[i]).at(x, 3.0f + sink, z).rotY(a);
            f.bone(one[i]).at(x, 3.0f + sink, z).rotY(a);
            f.bone(two[i]).at(x, 3.0f + sink, z).rotY(a);
            if (marks != 0) f.bone(none[i]).hide();
            if (marks != 1) f.bone(one[i]).hide();
            if (marks != 2) f.bone(two[i]).hide();
        }
        if (r > 0 && since == 0) f.sound("block.grindstone.use", 0, 2, 0, 4f, 0.5f);
        if (since == 26 || t == stage.warn()) {
            f.sound("block.note_block.bell", 0, 3, 0, 4f, 0.8f);
            f.notice("Which cell is yours?", 0xFFD84A);
        }
        if (left > 0 && left <= 30 && left % 5 == 0) f.sound("block.note_block.hat", 0, 2, 0, 4f, 1.2f);
        if (t >= stage.warn() && left > 0 && left <= 24 && t % 3 == 0) {
            for (int i = 0; i < 40; i++) {
                double a = i * 2.39996;
                float d = 8 * (float) Math.sqrt((i + 0.5f) / 40);
                f.particle("SMOKE", sin(a) * d, 0.15f, cos(a) * d, 1, 0.2f);
            }
        }
        if (t >= stage.warn() && t >= judged(r) && t < judged(r) + 3) {
            for (Actor actor : stage.actors) {
                if (!safe(r, actor)) Irons.catchOut(f, actor);
            }
        }
        // Struck off only once the floor is out, or the count would change while it burns
        if (r == rounds - 1 && t == judged(r) + 3) {
            for (Actor actor : stage.actors) if (safe(r, actor)) stage.release(actor);
        }
        if (t == judged(r) && t >= stage.warn()) {
            f.sound("entity.blaze.shoot", 0, 1, 0, 4f, 0.5f);
            f.sound("block.iron_door.close", 0, 1, 0, 4f, 0.6f);
            for (int i = 0; i < 100; i++) {
                double a = i * 2.39996;
                float d = 8 * (float) Math.sqrt((i + 0.5f) / 100);
                float x = sin(a) * d, z = cos(a) * d;
                boolean shelter = false;
                for (int c = 0; c < CELLS; c++) {
                    float[] p = spot(r, c);
                    shelter |= Math.hypot(x - p[0], z - p[1]) < 1.6f;
                }
                if (!shelter) f.particle("FLAME", x, 0.5f, z, 5, 0.3f);
            }
        }
    }

    @Override
    public Coach coach(int t, Actor me) {
        int r = round(t);
        float[] best = null;
        for (int i = 0; i < CELLS; i++) {
            float[] p = spot(r, i);
            if (tally[r][i] != owed(me)) continue;
            if (best == null || me.distanceXZ(p[0], p[1]) < me.distanceXZ(best[0], best[1])) best = p;
        }
        return best == null ? Coach.NONE : Coach.run(best[0], best[1], "Your own tally");
    }
}
