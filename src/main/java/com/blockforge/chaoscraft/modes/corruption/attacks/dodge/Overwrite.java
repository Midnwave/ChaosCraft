package com.blockforge.chaoscraft.modes.corruption.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;

/**
 * A print head writes over the world row by row. Fresh print burns and then cools. It skips bad
 * sectors, and its guide marks show them: stand in one, or get behind where the print has gone cold.
 */
public class Overwrite extends Planned {
    private static final int ROWS = 7;
    private static final float DEPTH = 2;
    private static final float HALF = 7;
    private static final float HOLE = 1.6f;

    private Bone printer;
    private Bone[][] ink;
    private Bone[] guides;
    private int passes, rowTicks, hot;
    private float speed;
    /** Middle of the two skipped sectors in every row of every pass. */
    private float[][][] holes;
    private int[] order;

    @Override
    protected void build() {
        passes = Math.round(stage.option("passes"));
        speed = 0.55f * stage.speed();
        rowTicks = Math.round(2 * HALF / speed) + 4;
        hot = Math.max(18, ticks(Math.round(stage.option("hot-ticks"))));
        holes = new float[passes][ROWS][2];
        order = new int[passes];
        float hole = HOLE * Math.max(0.9f, stage.size());
        for (int p = 0; p < passes; p++) {
            order[p] = p % 2 == 0 ? 1 : -1;
            for (int r = 0; r < ROWS; r++) {
                holes[p][r][0] = -5 + stage.random.nextFloat() * 3;
                holes[p][r][1] = 2 + stage.random.nextFloat() * 3;
                // Never print a gap right where the first pass finds you
                if (p == 0 && Math.abs(z(r) - stage.target.pos.z) < 1.5f) {
                    for (int h = 0; h < 2; h++) {
                        if (Math.abs(holes[p][r][h] - stage.target.pos.x) < hole) {
                            holes[p][r][h] = clampTo(stage.target.pos.x + (h == 0 ? -3.2f : 3.2f), 5.4f);
                        }
                    }
                }
            }
            for (int r = 0; r < ROWS; r++) {
                for (int into = 0; into < rowTicks + hot; into++) {
                    float head = -HALF + into * speed, tail = -HALF + (into - hot) * speed;
                    float from = Math.max(-HALF, tail), to = Math.min(HALF, head);
                    if (to - from < 0.1f) continue;
                    write(begin(p, r) + into, p, r, from, to, hole);
                }
            }
        }
        printer = bone();
        printer.add(Glitch.box("reinforced_deepslate", 0, 3.4f, 0, 1.6f, 1, DEPTH));
        printer.add(Glitch.box("observer", 0, 2.6f, 0, 1, 0.7f, 1));
        printer.add(Glitch.box("end_rod", 0, 1.5f, 0, 1.4f, 1.6f, 1.4f).rotX(Math.PI));
        printer.add(Glitch.box("redstone_lamp[lit=true]", 0, 4.1f, 0, 0.6f, 0.4f, 0.6f));
        printer.add(Glitch.box("purpur_pillar", 0, 4.3f, 0, 0.4f, 0.4f, DEPTH + 1));
        // One set of print for every row that can be hot at the same time
        ink = new Bone[Math.min(ROWS, (rowTicks + hot + rowTicks - 1) / rowTicks)][];
        for (int k = 0; k < ink.length; k++) {
            ink[k] = new Bone[14];
            for (int i = 0; i < 14; i++) {
                ink[k][i] = bone();
                ink[k][i].add(Glitch.box((i + k) % 2 == 0 ? "magenta_concrete" : "purple_concrete", 0, 0.14f, 0, 1, 0.24f, DEPTH - 0.1f));
                ink[k][i].add(Glitch.box("crying_obsidian", 0, 0.42f, (i % 3 - 1) * 0.5f, 0.4f, 0.35f, 0.4f).rotY(i));
            }
        }
        guides = new Bone[2];
        for (int h = 0; h < 2; h++) {
            guides[h] = bone();
            for (int s = -1; s <= 1; s += 2) {
                guides[h].add(Glitch.box("lime_concrete", s * (hole / 2 + 0.1f), 0.1f, 0, 0.16f, 0.16f, DEPTH - 0.2f));
                guides[h].add(Glitch.box("sea_lantern", s * (hole / 2 + 0.1f), 1.4f, 0, 0.22f, 0.22f, 0.22f));
            }
        }
        yard(Fence.box(0, 0, HALF, HALF));
    }

    private static float z(int row) {
        return (row - (ROWS - 1) / 2f) * DEPTH;
    }

    private int begin(int pass, int row) {
        int at = order[pass] > 0 ? row : ROWS - 1 - row;
        return stage.warn() + pass * (ROWS * rowTicks + hot + 10) + at * rowTicks;
    }

    private void write(int t, int p, int r, float from, float to, float hole) {
        float x = from;
        float[] gaps = holes[p][r];
        for (int h = 0; h <= 2; h++) {
            float end = h < 2 ? Math.min(to, gaps[h] - hole / 2) : to;
            if (end - x > 0.05f) {
                // Print at the rim bleeds over it, so hugging the wall is no way out
                float west = x <= -HALF + 0.01f ? x - 0.4f : x, east = end >= HALF - 0.01f ? end + 0.4f : end;
                float south = z(r) - DEPTH / 2 + 0.05f - (r == 0 ? 0.4f : 0);
                float north = z(r) + DEPTH / 2 - 0.05f + (r == ROWS - 1 ? 0.4f : 0);
                plan(t, 1, new Hit.Rect((west + east) / 2, (south + north) / 2, (east - west) / 2,
                        (north - south) / 2, 0, 0, 2.4f));
            }
            if (h < 2) x = Math.max(x, gaps[h] + hole / 2);
        }
    }

    @Override
    public int duration() {
        return stage.warn() + passes * (ROWS * rowTicks + hot + 10) + 6;
    }

    @Override
    protected void paint(int t, Frame f) {
        for (Bone[] row : ink) for (Bone b : row) f.bone(b).hide();
        for (Bone b : guides) f.bone(b).hide();
        float hole = HOLE * Math.max(0.9f, stage.size());
        int slot = 0;
        boolean printing = false;
        for (int p = 0; p < passes; p++) {
            for (int r = 0; r < ROWS; r++) {
                int into = t - begin(p, r);
                // The guide marks of a row show before the head reaches it
                if (into >= -Math.max(24, stage.warn()) && into < 0 && into >= -rowTicks) {
                    for (int h = 0; h < 2; h++) Glitch.pose(f, guides[h]).at(holes[p][r][h], 0, z(r));
                }
                if (into < 0 || into >= rowTicks + hot) continue;
                if (into < rowTicks) {
                    printing = true;
                    float head = Math.min(HALF, -HALF + into * speed);
                    Glitch.pose(f, printer).at(head, 0, z(r));
                    if (t % 2 == 0) f.particle("ELECTRIC_SPARK", head, 0.6f, z(r), 4, 0.5f);
                    if (into == 0) f.sound("block.piston.extend", head, 2, z(r), 3f, 0.7f);
                    if (into % 4 == 0) f.sound("block.note_block.hat", head, 2, z(r), 1.5f, 1.4f);
                }
                if (slot < ink.length) {
                    float reached = -HALF + into * speed, gone = -HALF + (into - hot) * speed;
                    for (int i = 0; i < 14; i++) {
                        // Each tile is cut to exactly the floor that hurts, so the gaps look their true width
                        float from = Math.max(-HALF + i, gone), to = Math.min(-HALF + i + 1, reached);
                        for (float gap : holes[p][r]) {
                            float west = gap - hole / 2, east = gap + hole / 2;
                            if (from >= west && from < east) from = east;
                            else if (from < west && to > west) to = west;
                        }
                        if (to - from > 0.08f) {
                            Glitch.pose(f, ink[slot][i]).at((from + to) / 2, 0, z(r)).scale(to - from, 1, 1);
                        }
                    }
                    slot++;
                }
            }
        }
        if (!printing) Glitch.pose(f, printer).at(-HALF - 2, t < stage.warn() ? 2 * (1 - smooth(t / 20f)) : 0, z(order[0] > 0 ? 0 : ROWS - 1));
        if (t == 2) f.notice("OVERWRITING...", Glitch.MAGENTA);
    }

    @Override
    protected int warningColour() {
        return Glitch.MAGENTA;
    }

    @Override
    public int immunityTicks() {
        return 16;
    }
}
