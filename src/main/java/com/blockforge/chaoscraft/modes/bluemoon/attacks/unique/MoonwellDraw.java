package com.blockforge.chaoscraft.modes.bluemoon.attacks.unique;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.bluemoon.attacks.display.MoonJob;

import java.util.ArrayList;
import java.util.List;

import static com.blockforge.chaoscraft.modes.bluemoon.attacks.display.MoonKit.*;

/**
 * The moonwells have run dry. Stand in one and the sickness drains out of you to fill it, faster the more
 * you carry. Every so often a well heaves its water back up: step out, and step in again.
 */
final class MoonwellDraw extends MoonJob {
    private static final float WELL = 1.9f;

    private final List<float[]> drops = new ArrayList<>();
    private final Bone[] falling = new Bone[4];
    private Bone[] stones, water, column;
    /** {x, z, filled, next surge, the surge now coming} */
    private float[][] wells;
    private int need, fill, surgeGap, dropGap, nextDrop;

    @Override
    protected void make() {
        need = Math.round(stage.option("wells"));
        fill = ticks(stage.option("fill-ticks"), 18);
        surgeGap = ticks(stage.option("surge-gap-ticks"), 40);
        dropGap = ticks(stage.option("drop-gap-ticks"), 20);
        nextDrop = stage.warn() + 24;
        float turn = stage.random.nextFloat() * TAU;
        wells = new float[need][];
        stones = new Bone[need];
        water = new Bone[need];
        column = new Bone[need];
        for (int i = 0; i < need; i++) {
            float[] spot = around(i, need, 6.4f, turn);
            wells[i] = new float[]{spot[0], spot[1], 0, -1, -1};
            stones[i] = bone();
            ring(stones[i], "mossy_stone_bricks", WELL + 0.15f, 14, 0.35f, 0.4f, 0.2f);
            for (int side = -1; side <= 1; side += 2) {
                stones[i].add(box("calcite", side * (WELL + 0.3f), 1.2f, 0, 0.35f, 2.4f, 0.35f));
            }
            stones[i].add(box("dark_prismarine", 0, 2.5f, 0, WELL * 2 + 1, 0.25f, 0.5f));
            water[i] = bone();
            water[i].add(box("light_blue_stained_glass", 0, 0, 0, WELL * 1.5f, 0.12f, WELL * 1.5f));
            water[i].add(box("light_blue_stained_glass", 0, 0.01f, 0, WELL * 1.5f, 0.1f, WELL * 1.5f).rotY(PI / 4));
            column[i] = bone();
            column[i].add(box("light_blue_stained_glass", 0, 0.5f, 0, WELL * 1.3f, 1, WELL * 1.3f).rotY(PI / 4));
        }
        for (int i = 0; i < falling.length; i++) {
            falling[i] = bone();
            orb(falling[i], "sea_lantern", 0.5f, 0, 0, 0);
        }
    }

    @Override
    protected float yardRadius() {
        return 11;
    }

    @Override
    protected int window() {
        return Math.round((need * (fill * 2 + 140) + 140) * Math.max(1, stage.speed()) * stage.speed());
    }

    @Override
    protected String task() {
        return "Stand in each moonwell until it fills, and get clear when it heaves";
    }

    @Override
    protected void work(int t, Frame f) {
        if (t < stage.warn()) return;
        for (float[] well : wells) {
            if (well[2] >= fill) continue;
            // Each well heaves on its own time, counted from when it first has someone in it
            if (well[3] >= 0 && t >= well[3]) {
                well[4] = t + 24;
                well[3] = t + surgeGap;
                replan();
                f.sound("block.conduit.ambient", well[0], 1, well[1], 4f, 0.6f);
            }
            float pour = 0;
            for (Actor actor : stage.actors) {
                if (actor.air < 1.3f && actor.distanceXZ(well[0], well[1]) <= WELL) {
                    pour = Math.max(pour, 1 + 0.25f * Math.min(2, stage.stacks(actor)));
                }
            }
            if (pour <= 0) continue;
            if (well[3] < 0) well[3] = t + surgeGap / 3;
            well[2] = Math.min(fill, well[2] + pour);
            if (well[2] >= fill) {
                for (Actor actor : stage.actors) {
                    if (actor.distanceXZ(well[0], well[1]) <= WELL) stage.release(actor);
                }
                chime(f, well[0], 1, well[1], 4f, 1.2f);
                f.particle("END_ROD", well[0], 1.5f, well[1], 30, 0.8f);
                f.notice("A moonwell is full", TIDE);
            } else if (t % 10 == 0) {
                f.sound("block.note_block.chime", well[0], 1, well[1], 2f, 0.6f + well[2] / fill);
            }
        }
        if (t >= nextDrop) {
            float[] at = UniqueKit.ahead(stage.target, 4, 10);
            drops.add(new float[]{t + 30, at[0], at[1]});
            nextDrop = t + dropGap;
            replan();
        }
    }

    @Override
    protected boolean done() {
        for (float[] well : wells) {
            if (well[2] < fill) return false;
        }
        return true;
    }

    @Override
    protected List<Hit> hazards(int t) {
        List<Hit> hits = new ArrayList<>();
        for (float[] well : wells) {
            if (well[4] >= 0 && t >= well[4] && t < well[4] + 4) {
                hits.add(new Hit.Circle(well[0], well[1], WELL + 0.4f, 0, 4));
            }
        }
        for (float[] drop : drops) {
            if (t >= drop[0] && t < drop[0] + 3) hits.add(new Hit.Circle(drop[1], drop[2], 1.05f, 0, 3));
        }
        return hits;
    }

    @Override
    protected void pose(int t, Frame f) {
        float rise = smooth(t / 24f);
        for (int i = 0; i < need; i++) {
            float x = wells[i][0], z = wells[i][1];
            float level = wells[i][2] / fill;
            f.bone(stones[i]).at(x, -3.5f * (1 - rise), z).rotY(heading(x, z));
            f.bone(water[i]).at(x, 0.08f + 0.3f * level - 3.5f * (1 - rise), z).rotY(t * 0.02)
                    .scale(0.45f + 0.55f * level, 1, 0.45f + 0.55f * level);
            int since = t - (int) wells[i][4];
            boolean coming = wells[i][4] >= 0 && since < 0;
            if (wells[i][4] >= 0 && since >= 0 && since < 14) {
                f.bone(column[i]).at(x, 0, z).scale(1, 4.5f * sin(PI * since / 14f), 1);
                if (since == 0) {
                    f.sound("entity.generic.splash", x, 1, z, 5f, 0.7f);
                    f.particle("SPLASH", x, 1.5f, z, 60, 1f);
                }
            } else {
                f.bone(column[i]).hide();
            }
            if (coming && t % 3 == 0) {
                f.particle("BUBBLE_POP", x, 0.8f, z, 12, 1f);
                dustRing(f, BLOOD, x, 0.3f, z, WELL + 0.4f, 20);
            } else if (level >= 1 && t % 8 == 0) {
                f.particle("END_ROD", x, 2, z, 3, 0.5f);
            } else if (t % 8 == 0) {
                dustRing(f, level > 0 ? TIDE : GOLD, x, 0.5f, z, WELL, 16);
            }
        }
        int slot = 0;
        for (float[] drop : drops) {
            float left = drop[0] - t;
            if (left < -5 || left > 30 || slot >= falling.length) continue;
            f.bone(falling[slot++]).at(drop[1], Math.max(0.3f, left * 0.4f), drop[2]).scale(1, 1.5f, 1);
            if (left > 0 && t % 5 == 0) dustRing(f, FROST, drop[1], 0.15f, drop[2], 1.05f, 12);
            if (left == 0) {
                f.particle("SPLASH", drop[1], 0.3f, drop[2], 24, 0.6f);
                f.sound("entity.generic.splash", drop[1], 0.5f, drop[2], 2f, 1.4f);
            }
        }
        for (int i = slot; i < falling.length; i++) f.bone(falling[i]).hide();
        if (t % 4 == 0) UniqueKit.motes(f, stage.random, 10, 4);
    }

    @Override
    protected Coach goal(int t, Actor me) {
        float[] best = null;
        for (float[] well : wells) {
            if (well[2] < fill && (best == null || me.distanceXZ(well[0], well[1]) < me.distanceXZ(best[0], best[1]))) {
                best = well;
            }
        }
        return best == null ? Coach.NONE : Coach.run(best[0], best[1], "Fill the moonwell");
    }
}
