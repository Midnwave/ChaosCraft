package com.blockforge.chaoscraft.modes.chain.attacks.unique;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.*;

/**
 * Solitary confinement: at lock-down every prisoner must be alone in a cell with a green lamp. Share one
 * and you are both caught, and the red ones are full of spikes. The lamps change for every lock-down.
 */
public class OneCellEach extends CellTask {
    private static final float ROUND = 6.4f, INSIDE = 1.4f;

    private float[][] spot;
    private boolean[] green;
    private Bone[] cell, gate, good, bad, spikes;
    private final Map<UUID, Integer> claim = new HashMap<>();
    private final Set<UUID> caughtOut = new HashSet<>();
    private int cells, rounds, round, span, spare, slamAt, slammedAt = -100;
    private boolean punished;

    @Override
    protected void make() {
        rounds = Math.round(stage.option("rounds"));
        spare = Math.round(stage.option("spare-cells"));
        span = Math.max(72, pace(stage.option("round-ticks")));
        cells = Math.max(6, Math.min(8, stage.actors.size() + 4));
        spot = new float[cells][];
        green = new boolean[cells];
        cell = new Bone[cells];
        gate = new Bone[cells];
        good = new Bone[cells];
        bad = new Bone[cells];
        spikes = new Bone[cells];
        double turned = stage.random.nextDouble() * Math.PI * 2;
        for (int i = 0; i < cells; i++) {
            double a = turned + Math.PI * 2 * i / cells;
            spot[i] = new float[]{sin(a) * ROUND, cos(a) * ROUND, (float) a};
            cell[i] = bone();
            Irons.cell(cell[i], 1.2f, 2.4f);
            gate[i] = bone();
            Irons.bars(gate[i], -1.2f, 0, 1.2f, 0, 2.4f, 0.48f);
            good[i] = bone();
            Irons.box(good[i], "verdant_froglight", 0, 0, 0, 0.6f, 0.6f, 0.6f).glow(0x40FF60);
            bad[i] = bone();
            Irons.box(bad[i], "redstone_lamp", 0, 0, 0, 0.6f, 0.6f, 0.6f).glow(0xFF4040);
            spikes[i] = bone();
            for (int k = 0; k < 9; k++) {
                float x = (k % 3 - 1) * 0.6f, z = (k / 3 - 1) * 0.6f;
                Irons.box(spikes[i], "iron_block", x, 0.3f, z, 0.14f, 0.6f, 0.14f);
                Irons.box(spikes[i], "netherite_block", x, 0.66f, z, 0.08f, 0.2f, 0.08f).rotY(Math.PI / 4);
            }
        }
        slamAt = stage.warn() + span - 10;
        draw();
    }

    private void draw() {
        List<Integer> order = new ArrayList<>();
        for (int i = 0; i < cells; i++) order.add(i);
        Collections.shuffle(order, stage.random);
        Arrays.fill(green, false);
        int open = Math.max(1, Math.min(cells - 1, stage.actors.size() + spare));
        for (int i = 0; i < open; i++) green[order.get(i)] = true;
        claim.clear();
    }

    @Override
    protected int window() {
        return real(span * rounds);
    }

    @Override
    protected String task() {
        return "One prisoner to a green cell!";
    }

    @Override
    protected float yardRadius() {
        return 10;
    }

    /** Which cell each prisoner makes for: the nearest green one nobody before them has taken. */
    private void deal() {
        boolean[] taken = new boolean[cells];
        claim.clear();
        for (Actor actor : stage.actors) {
            int best = -1;
            for (int i = 0; i < cells; i++) {
                if (green[i] && !taken[i] && (best < 0
                        || actor.distanceXZ(spot[i][0], spot[i][1]) < actor.distanceXZ(spot[best][0], spot[best][1]))) {
                    best = i;
                }
            }
            if (best < 0) continue;
            taken[best] = true;
            claim.put(actor.id, best);
        }
    }

    @Override
    protected void work(int t, Frame f) {
        if (claim.isEmpty()) deal();
        if (round >= rounds || t != slamAt) return;
        int[] held = new int[cells];
        int[] in = new int[stage.actors.size()];
        for (int k = 0; k < in.length; k++) {
            in[k] = -1;
            for (int i = 0; i < cells; i++) {
                if (stage.actors.get(k).distanceXZ(spot[i][0], spot[i][1]) <= INSIDE) in[k] = i;
            }
            if (in[k] >= 0) held[in[k]]++;
        }
        for (int k = 0; k < in.length; k++) {
            if (in[k] >= 0 && green[in[k]] && held[in[k]] == 1) continue;
            Actor actor = stage.actors.get(k);
            Irons.catchOut(f, actor);
            caughtOut.add(actor.id);
            if (!punished && in[k] >= 0 && held[in[k]] > 1) {
                punished = true;
                f.affect("shackles", 1, actor.pos.x, actor.pos.z, 0.6f);
            }
        }
        slammedAt = t;
        round++;
        slamAt += span;
    }

    /** Only a clean night's lock-down strikes a shackle off. */
    @Override
    protected boolean earned(Actor actor) {
        return !caughtOut.contains(actor.id);
    }

    @Override
    protected boolean done() {
        // Lets the doors stand shut a moment before the next lamps light
        return round >= rounds && now >= slammedAt + 6;
    }

    @Override
    protected void scene(int t, Frame f) {
        if (t == slammedAt + 14 && round < rounds) draw();
        float rise = smooth(t / (stage.warn() * 0.8f));
        float sink = -4 * (1 - rise);
        int since = t - slammedAt;
        boolean shut = since >= 0 && since < 14;
        for (int i = 0; i < cells; i++) {
            float a = spot[i][2];
            f.bone(cell[i]).at(spot[i][0], sink, spot[i][1]).rotY(a);
            float drop = shut ? Math.min(1, since / 3f) : 0;
            int left = slamAt - t;
            if (!shut && left <= 12 && left > 0) drop = (12 - left) * 0.015f;
            f.bone(gate[i]).at(spot[i][0] - sin(a) * 1.2f, 2.3f * (1 - drop) + sink, spot[i][1] - cos(a) * 1.2f).rotY(a);
            boolean open = green[i];
            f.bone(good[i]).at(spot[i][0], 3.0f + sink, spot[i][1]).rotY(t * 0.08);
            f.bone(bad[i]).at(spot[i][0], 3.0f + sink, spot[i][1]).rotY(t * 0.08);
            f.bone(open ? bad[i] : good[i]).hide();
            if (!open && shut) f.bone(spikes[i]).at(spot[i][0], 0, spot[i][1]).rotY(a).scale(1, Math.min(1, since / 3f) * 1.4f, 1);
            else f.bone(spikes[i]).at(spot[i][0], -0.55f + sink, spot[i][1]).rotY(a);
            if (open && t % 6 == 0 && t >= stage.warn() && !succeeded()) {
                f.dust(0x40FF60, spot[i][0] - sin(a) * 1.5f, 0.2f, spot[i][1] - cos(a) * 1.5f, 6, 0.5f, 1.2f);
            }
        }
        int left = slamAt - t;
        if (round < rounds && left > 0 && left <= 40 && left % 8 == 0) {
            f.sound("block.note_block.bass", 0, 2, 0, 4f, 0.6f + (40 - left) / 60f);
        }
        if (since == 0) {
            f.sound("block.iron_door.close", 0, 1, 0, 4f, 0.5f);
            f.sound("block.anvil.place", 0, 1, 0, 3f, 0.6f);
            for (int i = 0; i < cells; i++) f.particle("CRIT", spot[i][0], 1, spot[i][1], 14, 0.9f);
        }
    }

    @Override
    protected Coach job(int t, Actor me) {
        Integer mine = claim.get(me.id);
        if (mine == null || round >= rounds || t >= slammedAt && t < slammedAt + 15) return Coach.NONE;
        return Coach.run(spot[mine][0], spot[mine][1], "Your own green cell");
    }
}
