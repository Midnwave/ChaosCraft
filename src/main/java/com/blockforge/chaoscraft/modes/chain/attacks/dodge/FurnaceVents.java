package com.blockforge.chaoscraft.modes.chain.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

/** A floor of furnace vents. Green tiles stay cold; everything else erupts a moment later. */
public class FurnaceVents extends DodgeScript {
    private static final int GRID = 5;
    private static final float CELL = 3;
    private static final int BURN = 8;
    private static final int AFTER = 14;

    private final Bone[] safeMarks = new Bone[GRID * GRID];
    private final Bone[] hotMarks = new Bone[GRID * GRID];
    private final Bone[] flames = new Bone[GRID * GRID];
    private Bone floor;
    private final List<boolean[]> safe = new ArrayList<>();

    @Override
    protected void build() {
        floor = bone();
        for (int c = 0; c < GRID * GRID; c++) {
            float x = cellX(c);
            float z = cellZ(c);
            floor.add(Part.box("iron_trapdoor[half=bottom]", x, 0.1f, z, 1.8f, 0.5f, 1.8f).ghost());
            floor.add(Part.box("polished_blackstone", x - CELL / 2, 0.05f, z, 0.18f, 0.12f, CELL).ghost());
            floor.add(Part.box("polished_blackstone", x, 0.05f, z - CELL / 2, CELL, 0.12f, 0.18f).ghost());
        }
        for (int c = 0; c < GRID * GRID; c++) {
            safeMarks[c] = bone().add(Part.box("lime_stained_glass", 0, 0.22f, 0, 2.6f, 0.08f, 2.6f).ghost());
            hotMarks[c] = bone().add(Part.box("orange_stained_glass", 0, 0.22f, 0, 2.6f, 0.08f, 2.6f).ghost());
            flames[c] = bone()
                    .add(Part.box("orange_stained_glass", 0, 1.3f, 0, 2.6f, 2.6f, 2.6f))
                    .add(Part.box("shroomlight", 0, 0.7f, 0, 1.2f, 1.4f, 1.2f).rotY(Math.PI / 4).ghost())
                    .add(Part.box("magma_block", 0, 0.3f, 0, 2.2f, 0.4f, 2.2f).ghost());
        }
    }

    private static float cellX(int cell) {
        return (cell % GRID - GRID / 2) * CELL;
    }

    private static float cellZ(int cell) {
        return (cell / GRID - GRID / 2) * CELL;
    }

    private int waves() {
        return Math.round(stage.option("waves"));
    }

    private int cycle() {
        return stage.warn() + BURN + AFTER;
    }

    @Override
    public int duration() {
        return waves() * cycle() + 6;
    }

    /** Picks the cold tiles: never yours, always one right next to you. */
    private boolean[] pick(Actor at) {
        int column = Math.max(0, Math.min(GRID - 1, Math.round(at.pos.x / CELL) + GRID / 2));
        int row = Math.max(0, Math.min(GRID - 1, Math.round(at.pos.z / CELL) + GRID / 2));
        int mine = row * GRID + column;
        List<Integer> near = new ArrayList<>();
        for (int c = 0; c < GRID * GRID; c++) {
            if (c != mine && Math.abs(c % GRID - column) <= 1 && Math.abs(c / GRID - row) <= 1) near.add(c);
        }
        boolean[] cold = new boolean[GRID * GRID];
        cold[near.get(stage.random.nextInt(near.size()))] = true;
        for (int i = 0; i < Math.round(stage.option("safe-tiles")) - 1; i++) {
            int other = stage.random.nextInt(GRID * GRID);
            if (other != mine) cold[other] = true;
        }
        return cold;
    }

    @Override
    protected void frame(int t, Frame f) {
        int wave = Math.min(waves() - 1, t / cycle());
        int tick = t - wave * cycle();
        if (tick == 0 && safe.size() == wave) safe.add(pick(stage.target));
        boolean[] cold = safe.get(wave);
        boolean done = t >= waves() * cycle();
        boolean warning = !done && tick < stage.warn();
        boolean burning = !done && tick >= stage.warn() && tick < stage.warn() + BURN;
        float grow = smooth((tick - stage.warn() + 1) / 3f);

        f.bone(floor).scale(done ? 0 : 1);
        for (int c = 0; c < GRID * GRID; c++) {
            float x = cellX(c);
            float z = cellZ(c);
            f.bone(safeMarks[c]).at(x, 0, z).scale(!done && cold[c] ? 1 : 0);
            f.bone(hotMarks[c]).at(x, 0, z).scale(warning && !cold[c] && (tick < stage.warn() - 10 || tick % 4 < 2) ? 1 : 0);
            Frame.State flame = f.bone(flames[c]).at(x, 0, z);
            if (burning && !cold[c]) flame.scale(1, grow, 1).danger();
            else flame.hide();
            if (burning && !cold[c] && tick % 3 == 0) f.particle("FLAME", x, 1.5f, z, 8, 1f);
        }
        if (tick == 0 && !done) f.sound("block.blastfurnace.fire_crackle", 0, 1, 0, 3f, 0.7f);
        if (tick == stage.warn()) {
            f.sound("item.firecharge.use", 0, 1, 0, 3f, 0.6f);
            f.sound("entity.blaze.shoot", 0, 1, 0, 3f, 0.5f);
        }
    }

    @Override
    public int immunityTicks() {
        return 16;
    }

    @Override
    public Coach coach(int t, Actor me) {
        int wave = Math.min(safe.size() - 1, t / cycle());
        if (wave < 0) return Coach.NONE;
        boolean[] cold = safe.get(wave);
        float best = Float.MAX_VALUE;
        float x = 0, z = 0;
        for (int c = 0; c < GRID * GRID; c++) {
            if (!cold[c]) continue;
            float d = me.distanceXZ(cellX(c), cellZ(c));
            if (d < best) {
                best = d;
                x = cellX(c);
                z = cellZ(c);
            }
        }
        return Coach.run(x, z, "Get onto a green tile");
    }
}
