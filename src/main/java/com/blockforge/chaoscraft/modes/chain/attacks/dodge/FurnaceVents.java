package com.blockforge.chaoscraft.modes.chain.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

/**
 * A chained-off floor of furnace vents. Green tiles stay cold; everything else erupts a moment later.
 * The warning gets shorter each time, and from the second time on one green tile is lying: it turns
 * orange halfway through.
 */
public class FurnaceVents extends DodgeScript {
    private static final int GRID = 5;
    private static final float CELL = 3;
    private static final int BURN = 8;
    private static final int AFTER = 10;

    private final Bone[] safeMarks = new Bone[GRID * GRID];
    private final Bone[] hotMarks = new Bone[GRID * GRID];
    private final Bone[] flames = new Bone[GRID * GRID];
    private Bone floor;
    private final List<boolean[]> safe = new ArrayList<>();
    private final List<Integer> liars = new ArrayList<>();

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
        rail(fence(0));
    }

    private static float cellX(int cell) {
        return (cell % GRID - GRID / 2) * CELL;
    }

    private static float cellZ(int cell) {
        return (cell / GRID - GRID / 2) * CELL;
    }

    @Override
    public Fence fence(int t) {
        // A touch inside the outer tiles, so there is no cold strip to stand in along the chain
        return Fence.box(0, 0, GRID * CELL / 2 - 0.4f, GRID * CELL / 2 - 0.4f);
    }

    private int waves() {
        return Math.round(stage.option("waves"));
    }

    private int warnFor(int wave) {
        return Math.round(stage.warn() * Math.max(0.85f, 1 - 0.05f * wave));
    }

    private int startOf(int wave) {
        int at = 0;
        for (int i = 0; i < wave; i++) at += warnFor(i) + BURN + AFTER;
        return at;
    }

    @Override
    public int duration() {
        return startOf(waves()) + 6;
    }

    /** Picks the cold tiles: never yours, always one a short run away; and perhaps one that is lying. */
    private void pick(Actor at, int wave) {
        int column = Math.max(0, Math.min(GRID - 1, Math.round(at.pos.x / CELL) + GRID / 2));
        int row = Math.max(0, Math.min(GRID - 1, Math.round(at.pos.z / CELL) + GRID / 2));
        int mine = row * GRID + column;
        List<Integer> near = new ArrayList<>();
        List<Integer> beside = new ArrayList<>();
        // No further than can be walked in this warning, after half a second to see it
        float far = Math.max(3.4f, Math.min(6.2f, (warnFor(wave) - 10) * Sim.WALK + 1.2f));
        for (int c = 0; c < GRID * GRID; c++) {
            float distance = at.distanceXZ(cellX(c), cellZ(c));
            if (c != mine && distance >= 2.8f && distance <= far) near.add(c);
            if (c != mine && Math.abs(c % GRID - column) + Math.abs(c / GRID - row) == 1) beside.add(c);
        }
        if (near.isEmpty()) near = beside;
        boolean[] cold = new boolean[GRID * GRID];
        cold[near.get(stage.random.nextInt(near.size()))] = true;
        for (int i = 0; i < Math.round(stage.option("safe-tiles")) - 1; i++) {
            int other = stage.random.nextInt(GRID * GRID);
            if (other != mine) cold[other] = true;
        }
        int liar = -1;
        if (wave > 0) {
            beside.removeIf(c -> cold[c]);
            if (!beside.isEmpty()) liar = beside.get(stage.random.nextInt(beside.size()));
        }
        safe.add(cold);
        liars.add(liar);
    }

    @Override
    protected void frame(int t, Frame f) {
        int wave = 0;
        while (wave + 1 < waves() && t >= startOf(wave + 1)) wave++;
        int tick = t - startOf(wave);
        if (tick == 0 && safe.size() == wave) pick(stage.target, wave);
        boolean[] cold = safe.get(wave);
        int warn = warnFor(wave);
        int liar = liars.get(wave);
        boolean done = t >= startOf(waves());
        boolean warning = !done && tick < warn;
        boolean burning = !done && tick >= warn && tick < warn + BURN;
        boolean stillLying = warning && tick < warn / 2;
        float grow = smooth((tick - warn + 1) / 3f);

        f.bone(floor).scale(done ? 0 : 1);
        for (int c = 0; c < GRID * GRID; c++) {
            float x = cellX(c);
            float z = cellZ(c);
            boolean green = !done && (cold[c] || c == liar && stillLying);
            f.bone(safeMarks[c]).at(x, 0, z).scale(green ? 1 : 0);
            f.bone(hotMarks[c]).at(x, 0, z).scale(warning && !green && (tick < warn - 10 || tick % 4 < 2) ? 1 : 0);
            Frame.State flame = f.bone(flames[c]).at(x, 0, z);
            if (burning && !cold[c]) flame.scale(1, grow, 1).danger();
            else flame.hide();
            if (burning && !cold[c] && tick % 3 == 0) f.particle("FLAME", x, 1.5f, z, 8, 1f);
        }
        if (tick == 0 && !done) f.sound("block.blastfurnace.fire_crackle", 0, 1, 0, 3f, 0.7f);
        if (liar >= 0 && tick == warn / 2) {
            f.sound("block.lever.click", cellX(liar), 1, cellZ(liar), 3f, 1.8f);
            f.particle("SMOKE", cellX(liar), 0.5f, cellZ(liar), 20, 1f);
        }
        if (tick == warn && !done) {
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
        int wave = safe.size() - 1;
        while (wave > 0 && t < startOf(wave)) wave--;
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
        return Coach.run(x, z, "Get onto a green tile, but do not trust it too soon");
    }
}
