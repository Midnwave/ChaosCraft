package com.blockforge.chaoscraft.modes.fluffy.attacks.reflex;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.fluffy.attacks.dodge.FluffyShapes;

/**
 * A giant toy mousetrap follows under your feet, clicks three times and snaps. Too wide to step off:
 * jump on the snap. Now and then it only squeaks, and the real one comes right behind.
 */
final class SnapTraps extends Reflex {
    private static final int POOL = 8;

    private Bone[] plates, bars, cheeses;
    private int snaps, click;
    private float wide;
    private int[] starts, hits;
    private boolean[] dud;
    private float[][] spots;
    private int traps;

    @Override
    protected float yard() {
        return sized(7);
    }

    @Override
    protected void make() {
        snaps = Math.round(stage.option("snaps"));
        click = Math.max(6, beat(stage.option("click-ticks")));
        wide = 2.6f * size;
        float share = stage.option("duds") / 100;
        starts = new int[snaps];
        hits = new int[snaps];
        dud = new boolean[snaps];
        int at = stage.warn();
        for (int k = 0; k < snaps; k++) {
            dud[k] = k > 0 && !dud[k - 1] && stage.random.nextFloat() < share;
            starts[k] = at;
            hits[k] = at + click * 3 + (dud[k] ? 8 : 0);
            at = hits[k] + Math.max(14, beat(16));
        }
        end = at + 6;
        traps = Math.max(1, Math.min(POOL, stage.actors.size()));
        spots = new float[POOL][];
        plates = new Bone[POOL];
        bars = new Bone[POOL];
        cheeses = new Bone[POOL];
        float side = wide * 1.7f;
        for (int i = 0; i < traps; i++) {
            plates[i] = bone();
            FluffyShapes.add(plates[i], "oak_planks", 0, 0.05f, 0, side, 0.1f, side);
            for (int s = -1; s <= 1; s += 2) {
                FluffyShapes.add(plates[i], "stripped_oak_log", s * side / 2, 0.1f, 0, 0.3f, 0.2f, side);
            }
            FluffyShapes.add(plates[i], "iron_block", 0, 0.16f, 0, side, 0.16f, 0.22f);
            bars[i] = bone();
            for (int s = -1; s <= 1; s += 2) {
                FluffyShapes.add(bars[i], "iron_block", s * side * 0.42f, 0, side * 0.22f, 0.2f, 0.2f, side * 0.45f);
            }
            FluffyShapes.add(bars[i], "iron_block", 0, 0, side * 0.44f, side * 0.86f, 0.26f, 0.26f);
            cheeses[i] = bone();
            FluffyShapes.add(cheeses[i], "yellow_concrete", 0, 0.2f, 0, 0.8f, 0.4f, 0.55f);
            FluffyShapes.add(cheeses[i], "yellow_concrete", -0.2f, 0.5f, 0, 0.4f, 0.25f, 0.55f);
            FluffyShapes.add(cheeses[i], "orange_concrete", 0.15f, 0.41f, 0.05f, 0.18f, 0.06f, 0.18f);
        }
    }

    private int current(int t) {
        for (int k = 0; k < snaps; k++) {
            if (t < hits[k] + 9) return k;
        }
        return snaps - 1;
    }

    @Override
    protected void play(int t, Frame f) {
        if (t == 4) f.notice("Mousetraps! Jump when it snaps, not when it squeaks", 0xFFE66D);
        int k = current(t);
        boolean on = t >= stage.warn() && t >= starts[k];
        int lock = hits[k] - 7;
        for (int i = 0; i < traps; i++) {
            Actor prey = stage.actors.get(Math.min(i, stage.actors.size() - 1));
            if (t < lock || spots[i] == null) spots[i] = aim(prey, 0.3f);
            float[] at = spots[i];
            if (t == lock && on) plan(hits[k], hits[k] + 2, new Hit.Circle(at[0], at[1], wide, 0, 0.55f));
            float rise = -0.6f * (1 - smooth(t / 14f));
            f.bone(plates[i]).at(at[0], rise, at[1]);
            f.bone(cheeses[i]).at(at[0], rise + 0.1f, at[1] + wide * 0.45f);
            int since = t - hits[k];
            // Cocked back a notch a click, then over it goes
            float cocked = !on ? 0 : clamp01((t - starts[k]) / (click * 3f));
            float a = since < -2 ? 0.25f + cocked * 0.15f : since < 0 ? (since + 3) * 0.9f : since < 6
                    ? (float) Math.PI - 0.05f : (float) Math.PI * (1 - (since - 6) / 3f);
            f.bone(bars[i]).at(at[0], rise + 0.3f, at[1]).rotY(Math.PI).rotX(-Math.max(0, a));

            if (!on) continue;
            for (int c = 0; c < 3; c++) {
                if (t != starts[k] + c * click || (dud[k] && c == 2)) continue;
                f.sound("block.tripwire.click_on", at[0], 0.5f, at[1], 4f, 1.0f + c * 0.3f);
                f.sound("block.note_block.hat", at[0], 0.5f, at[1], 4f, 0.8f + c * 0.3f);
                ring(f, c == 2 ? 0xFF3030 : 0xFFD21F, at[0], 0.25f, at[1], wide, 24);
            }
            if (dud[k] && t == starts[k] + 2 * click) {
                f.sound("entity.bat.ambient", at[0], 0.5f, at[1], 4f, 1.8f);
                f.particle("NOTE", at[0], 1.4f, at[1], 6, 0.6f);
                if (i == 0) f.notice("squeak?", 0x9FE8FF);
            }
            if (t == lock) f.sound("block.piston.contract", at[0], 0.5f, at[1], 4f, 1.6f);
            if (t >= lock && t < hits[k] && t % 2 == 0) ring(f, 0xFF3030, at[0], 0.25f, at[1], wide, 30);
            if (since == 0) {
                f.sound("entity.iron_golem.hurt", at[0], 0.5f, at[1], 3f, 1.6f);
                f.sound("block.anvil.land", at[0], 0.5f, at[1], 1.5f, 1.9f);
                f.particle("CRIT", at[0], 0.4f, at[1], 40, wide * 0.6f);
                f.particle("CLOUD", at[0], 0.2f, at[1], 20, wide * 0.6f);
            }
        }
    }

    @Override
    public Coach coach(int t, Actor me) {
        return timed(t, me, Coach.NONE);
    }
}
