package com.blockforge.chaoscraft.modes.bluemoon.attacks.unique;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.bluemoon.attacks.display.MoonKit;

import java.util.ArrayList;
import java.util.List;

import static com.blockforge.chaoscraft.modes.bluemoon.attacks.display.MoonKit.*;

/**
 * The nights of a month march across the yard as walls, each as solid as its moon is lit. Slip through
 * on the dark side, and jump the full moons, which lie low and reach the whole way across.
 */
final class PhaseGates extends MoonDodge {
    private static final float HALF = 8;
    private static final float REACH = 11;
    private static final float[] LIT = {0.25f, 0.5f, 0.75f, 1};

    private static final class Gate {
        int leaves;
        /** Index into LIT, and whether the lit side is toward +x. */
        int phase;
        boolean waxing;
    }

    private final List<Gate> gates = new ArrayList<>();
    private final Bone[][] walls = new Bone[4][4];
    private final Bone[] moons = new Bone[4];
    private Bone lamp;
    private int count, apart;
    private float speed, way;

    @Override
    protected void build() {
        count = Math.round(stage.option("gates")) + (stage.stacks(stage.target) >= 2 ? 2 : 0);
        speed = 0.25f * stage.option("sweep-speed") * clamp(stage.speed(), 0.85f, 1.3f);
        // Never so close that the gap in one cannot be reached from the gap in the last
        apart = Math.max(46, Math.round(stage.option("gap-ticks") / stage.speed()));
        way = stage.random.nextBoolean() ? 1 : -1;
        boolean waxing = stage.random.nextBoolean();
        for (int i = 0; i < count; i++) {
            Gate gate = new Gate();
            gate.leaves = stage.warn() + i * apart;
            // The first covers the middle, so it cannot be ignored
            gate.phase = i == 0 ? 2 : stage.random.nextInt(4);
            if (i > 0 && gate.phase == 3 && gates.get(i - 1).phase == 3) gate.phase = stage.random.nextInt(3);
            gate.waxing = stage.random.nextBoolean() ? waxing : !waxing;
            gates.add(gate);
        }
        for (int k = 0; k < walls.length; k++) {
            for (int phase = 0; phase < 4; phase++) {
                walls[k][phase] = bone();
                float wide = HALF * 2 * LIT[phase];
                // Built from the +x edge; a waning gate is the same one turned about
                float middle = HALF - wide / 2;
                if (phase == 3) {
                    walls[k][phase].add(box("white_concrete", 0, 0.28f, 0, HALF * 2, 0.55f, 0.55f));
                    walls[k][phase].add(box("sea_lantern", 0, 0.58f, 0, HALF * 2, 0.08f, 0.2f));
                } else {
                    walls[k][phase].add(box("white_stained_glass", middle, 1.3f, 0, wide, 2.6f, 0.5f));
                    walls[k][phase].add(box("sea_lantern", middle, 2.7f, 0, wide, 0.2f, 0.6f));
                    walls[k][phase].add(box("calcite", HALF - wide, 1.4f, 0, 0.35f, 2.8f, 0.65f));
                }
            }
            moons[k] = bone();
            UniqueKit.greatMoon(moons[k], "white_concrete", "light_gray_concrete", 0.7f, 1);
        }
        lamp = bone();
        UniqueKit.greatMoon(lamp, "white_concrete", "light_gray_concrete", 2f * stage.size(), 2);
        rail(Fence.box(0, 0, HALF, HALF));
    }

    @Override
    public Fence fence(int t) {
        return t < duration() - 20 ? Fence.box(0, 0, HALF, HALF) : null;
    }

    @Override
    public int duration() {
        return gates.get(count - 1).leaves + Math.round(REACH * 2 / speed) + 30;
    }

    /** Where a gate is on its way across, or NaN when it is not on the floor. */
    private float at(Gate gate, int t) {
        float gone = (t - gate.leaves) * speed - REACH;
        return t >= gate.leaves && gone <= REACH ? gone : Float.NaN;
    }

    @Override
    protected List<Hit> hazards(int t) {
        List<Hit> hits = new ArrayList<>();
        for (Gate gate : gates) {
            float gone = at(gate, t);
            if (Float.isNaN(gone)) continue;
            float z = gone * way;
            if (gate.phase == 3) {
                hits.add(new Hit.Lane(-HALF, z, HALF, z, 0.55f, 0, 0.55f));
                continue;
            }
            float side = gate.waxing ? 1 : -1;
            float edge = HALF - HALF * 2 * LIT[gate.phase];
            hits.add(new Hit.Lane(side * (edge + 0.25f), z, side * HALF, z, 0.5f, 0, 2.8f));
        }
        return hits;
    }

    @Override
    public Coach coach(int t, Actor me) {
        float x = me.pos.x;
        for (Gate gate : gates) {
            // The first one still to get past: make for its dark side in good time
            if ((t - gate.leaves) * speed - REACH > me.pos.z * way + 1) continue;
            if (gate.phase < 3) {
                float side = gate.waxing ? 1 : -1;
                float edge = HALF - HALF * 2 * LIT[gate.phase];
                x = side * Math.min(x * side, edge - 0.9f);
            }
            break;
        }
        return MoonKit.plan(this::at, t, me, leash(t), x, me.pos.z, "Pass on the dark side");
    }

    @Override
    protected void pose(int t, Frame f) {
        int slot = 0;
        boolean[][] used = new boolean[walls.length][4];
        for (Gate gate : gates) {
            float early = gate.leaves - t;
            float gone = (t - gate.leaves) * speed - REACH;
            if (early > 30 || gone > REACH || slot >= walls.length) continue;
            float z = Math.max(-REACH, gone) * way;
            float grown = early > 0 ? smooth(1 - early / 30f) : 1;
            Bone wall = walls[slot][gate.phase];
            used[slot][gate.phase] = true;
            f.bone(wall).at(0, -3 * (1 - grown), z).scale(gate.waxing ? 1 : -1, 1, 1);
            // Its phase hangs over it, lit on the side that is solid
            float side = gate.waxing ? 1 : -1;
            f.bone(moons[slot]).at(side * (HALF - HALF * LIT[gate.phase]), -3 * (1 - grown) + 3.9f, z)
                    .scale(0.5f + LIT[gate.phase], 1, 1).rotY(t * 0.02);
            slot++;
            if (t == gate.leaves) f.sound("block.amethyst_block.resonate", 0, 2, z, 6f, 0.6f + gate.phase * 0.25f);
            if (gone > -REACH && t % 4 == 0 && gate.phase < 3) {
                float x = side * (HALF - HALF * 2 * LIT[gate.phase]);
                f.particle("END_ROD", x, 1.4f, z, 3, 0.5f);
                dustLine(f, GOLD, -side * HALF, 0.15f, z, x - side * 0.3f, 0.15f, z, 8);
            }
        }
        for (int k = 0; k < walls.length; k++) {
            for (int phase = 0; phase < 4; phase++) {
                if (!used[k][phase]) f.bone(walls[k][phase]).hide();
            }
            if (k >= slot) f.bone(moons[k]).hide();
        }
        f.bone(lamp).at(0, 9 * smooth(t / 24f), 13);
        if (t == 4) f.sound("block.bell.resonate", 0, 3, 0, 6f, 0.8f);
        if (t % 4 == 0) UniqueKit.motes(f, stage.random, 9, 4);
    }
}
