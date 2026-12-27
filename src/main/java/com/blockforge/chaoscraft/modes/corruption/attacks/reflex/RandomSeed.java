package com.blockforge.chaoscraft.modes.corruption.attacks.reflex;

import com.blockforge.chaoscraft.api.rig.*;

/**
 * A spinner over four squares of floor picks which of them to delete, sometimes three at once. Wait in
 * the middle until it has really stopped, then get onto a square it spared.
 */
public class RandomSeed extends Quick {
    private static final float Q = 1.8f;
    private static final float[][] CENTRE = {{Q, Q}, {Q, -Q}, {-Q, -Q}, {-Q, Q}};

    private int spins, spinTicks;
    private int[] start, stop, when;
    private boolean[][] doomed;
    private int[] first;
    private Bone post, needle;
    private Bone[] dim, lit, column;

    @Override
    protected void build() {
        spins = Math.round(stage.option("spins"));
        spinTicks = Math.max(16, ticks(stage.option("spin-ticks")));
        int most = Math.round(stage.option("most-doomed"));
        start = new int[spins];
        stop = new int[spins];
        when = new int[spins];
        first = new int[spins];
        doomed = new boolean[spins][4];
        int at = Math.max(2, stage.warn() - spinTicks);
        for (int i = 0; i < spins; i++) {
            start[i] = at;
            stop[i] = at + spinTicks;
            when[i] = stop[i] + lead() + 6;
            at = when[i] + Math.max(10, ticks(14));
        }
        post = make(box("polished_blackstone", 0, 0.3f, 0, 0.6f, 0.6f, 0.6f).rotY(0.78),
                box("iron_block", 0, 2.1f, 0, 0.22f, 3.6f, 0.22f));
        needle = make(box("gold_block", 0, 0, 0.8f, 0.24f, 0.2f, 1.7f), box("redstone_block", 0, 0, 1.8f, 0.55f, 0.22f, 0.55f).rotY(0.78),
                box("iron_block", 0, 0, -0.5f, 0.2f, 0.16f, 1.0f), box("sea_lantern", 0, 0.2f, 0, 0.45f, 0.3f, 0.45f));
        dim = new Bone[4];
        lit = new Bone[4];
        column = new Bone[4];
        for (int q = 0; q < 4; q++) {
            dim[q] = plate("purple_stained_glass", "purpur_block");
            lit[q] = plate("red_stained_glass", "redstone_block");
            column[q] = bone();
            for (int i = -1; i <= 1; i++) {
                for (int k = -1; k <= 1; k++) {
                    column[q].add(box((i + k) % 2 == 0 ? "magenta_stained_glass" : "black_stained_glass",
                            i * 1.1f, 0.5f, k * 1.1f, 0.7f, 1f, 0.7f));
                }
            }
        }
        yard(Fence.box(0, 0, Q * 2, Q * 2));
    }

    /** Chosen as the spin starts: leave the middle early and the square you went to is one of them. */
    private void choose(int i) {
        int most = Math.round(stage.option("most-doomed"));
        int many = Math.min(most, 1 + i * most / spins);
        first[i] = stage.random.nextInt(4);
        if (dist(px(), pz(), 0, 0) > 0.8f) {
            for (int q = 0; q < 4; q++) {
                if (CENTRE[q][0] * px() >= 0 && CENTRE[q][1] * pz() >= 0) first[i] = q;
            }
        }
        doomed[i][first[i]] = true;
        for (int n = 1; n < many; ) {
            int q = stage.random.nextInt(4);
            if (!doomed[i][q]) {
                doomed[i][q] = true;
                n++;
            }
        }
        for (int q = 0; q < 4; q++) {
            if (doomed[i][q]) plan(when[i], 4, new Hit.Rect(CENTRE[q][0], CENTRE[q][1], Q, Q, 0, 0, FULL));
        }
    }

    private Bone plate(String glass, String edge) {
        Bone plate = make(box(glass, 0, 0.03f, 0, Q * 2 - 0.25f, 0.04f, Q * 2 - 0.25f));
        for (int s = -1; s <= 1; s += 2) {
            plate.add(box(edge, s * (Q - 0.12f), 0.07f, 0, 0.14f, 0.08f, Q * 2 - 0.25f));
            plate.add(box(edge, 0, 0.07f, s * (Q - 0.12f), Q * 2 - 0.25f, 0.08f, 0.14f));
        }
        return plate;
    }

    @Override
    public int duration() {
        return when[spins - 1] + 18;
    }

    private int now(int t) {
        for (int i = 0; i < spins; i++) if (t < when[i] + 6) return i;
        return -1;
    }

    private static float quarter(int q) {
        return towards(0, 0, CENTRE[q][0], CENTRE[q][1]);
    }

    @Override
    protected void paint(int t, Frame f) {
        float y = -5 * (1 - smooth(t / 14f));
        pose(f, post).at(0, y, 0);
        for (int k = 0; k < spins; k++) {
            if (t == start[k]) choose(k);
        }
        int i = now(t);
        boolean spinning = i >= 0 && t >= start[i] && t < stop[i];
        float turn = 0;
        if (i >= 0) {
            // Whirls, slows and comes to rest pointing at one of the doomed
            float u = clamp01((t - start[i]) / (float) spinTicks);
            turn = quarter(first[i]) - TAU * 3 * (1 - u) * (1 - u);
        }
        pose(f, needle).at(0, 3.7f + y, 0).rotY(turn);
        int showing = spinning ? Math.floorMod((int) Math.floor(turn / (TAU / 4)), 4) : -1;
        for (int q = 0; q < 4; q++) {
            boolean red = i >= 0 && (spinning ? q == showing : t >= stop[i] && doomed[i][q]);
            f.bone(dim[q]).hide();
            f.bone(lit[q]).hide();
            pose(f, red ? lit[q] : dim[q]).at(CENTRE[q][0], y * 0.2f, CENTRE[q][1]);
            f.bone(column[q]).hide();
            if (i >= 0 && doomed[i][q] && t >= when[i]) {
                pose(f, column[q]).at(CENTRE[q][0], 0, CENTRE[q][1]).scale(1, 2.6f * smooth((t - when[i] + 1) / 2f), 1);
            }
        }
        if (spinning && i >= 0 && showing != Math.floorMod((int) Math.floor((quarter(first[i])
                - TAU * 3 * sq(1 - clamp01((t - 1 - start[i]) / (float) spinTicks))) / (TAU / 4)), 4)) {
            f.sound("ui.button.click", 0, 2, 0, 2.5f, 1.4f);
        }
        if (i >= 0 && t == stop[i]) {
            f.sound("block.note_block.bell", 0, 3, 0, 3f, 0.8f);
            f.notice("GO", 0x40FF90);
        }
        if (i >= 0 && t == when[i]) {
            f.sound("entity.generic.explode", 0, 1, 0, 1.4f, 1f);
            f.sound("block.end_portal_frame.fill", 0, 1, 0, 2f, 0.6f);
            for (int q = 0; q < 4; q++) {
                if (doomed[i][q]) f.particle("REVERSE_PORTAL", CENTRE[q][0], 1.2f, CENTRE[q][1], 40, 1.2f);
            }
        }
    }

    private static float sq(float v) {
        return v * v;
    }

    @Override
    public Coach coach(int t, Actor me) {
        int i = now(t);
        if (i < 0) return Coach.NONE;
        if (t < stop[i]) {
            return me.distanceXZ(0, 0) < 0.3f ? new Coach(null, null, false, false, false, "Wait for it...")
                    : Coach.run(0, 0, "Back to the middle");
        }
        float[] best = null;
        for (int q = 0; q < 4; q++) {
            if (doomed[i][q]) continue;
            float[] here = {CENTRE[q][0] * 0.6f, CENTRE[q][1] * 0.6f};
            if (best == null || me.distanceXZ(here[0], here[1]) < me.distanceXZ(best[0], best[1])) best = here;
        }
        return Coach.run(best[0], best[1], "That one is safe!");
    }

    @Override
    public int immunityTicks() {
        return 14;
    }
}
