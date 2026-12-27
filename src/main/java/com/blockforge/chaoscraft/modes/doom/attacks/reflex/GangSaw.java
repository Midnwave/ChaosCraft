package com.blockforge.chaoscraft.modes.doom.attacks.reflex;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

import static com.blockforge.chaoscraft.modes.doom.attacks.display.DoomParts.*;

/**
 * A gang saw wider than the yard runs at you, turns and runs back from somewhere else. Jump it as it
 * arrives. Some runs it brakes just short of your feet and lunges late: jump early and you land on it.
 */
class GangSaw extends Dart {
    private static final float START = -8, END = 6, BRAKE = -2.6f, HALF = 4.2f;

    private Bone saw;
    private int[] begin;
    private boolean[] brakes, known;
    private float[][] at;
    private float[] way;

    @Override
    protected void build() {
        int n = count("passes");
        begin = new int[n];
        brakes = new boolean[n];
        known = new boolean[n];
        at = new float[n][];
        way = new float[n];
        int feints = Math.min(count("feints"), n - 1);
        for (int k = 0; k < feints; ) {
            int i = 1 + stage.random.nextInt(n - 1);
            if (brakes[i]) continue;
            brakes[i] = true;
            k++;
        }
        int t = stage.warn();
        for (int i = 0; i < n; i++) {
            begin[i] = t;
            way[i] = stage.random.nextFloat() * TAU;
            t = goes(i) + run(i) + ticks(6, 5);
        }
        saw = bone();
        saw.add(block("polished_basalt[axis=x]", 0, 0.42f, 0, HALF * 2 + 0.6f, 0.2f, 0.2f));
        for (float x = -HALF + 0.3f; x < HALF; x += 1.3f) {
            saw.add(block("iron_block", x, 0.42f, 0, 0.1f, 0.66f, 0.66f));
            saw.add(block("iron_block", x, 0.42f, 0, 0.09f, 0.66f, 0.66f).rotX(PI / 4));
            saw.add(block("light_gray_concrete", x, 0.42f, 0, 0.08f, 0.9f, 0.2f));
            saw.add(block("light_gray_concrete", x, 0.42f, 0, 0.08f, 0.2f, 0.9f));
            saw.add(block("redstone_block", x, 0.42f, 0, 0.16f, 0.22f, 0.22f));
        }
        for (float side : new float[]{-1, 1}) {
            saw.add(block("bone_block", side * (HALF + 0.55f), 0.42f, 0, 0.6f, 0.6f, 0.6f));
            saw.add(block("black_concrete", side * (HALF + 0.55f), 0.5f, -0.31f, 0.4f, 0.12f, 0.04f));
        }
        rail(fence(0));
    }

    private float pace() {
        return Math.min(0.75f, stage.option("saw-speed") * stage.speed());
    }

    private int goes(int i) {
        return begin[i] + ticks(14, 10);
    }

    private int halt() {
        return ticks(16, 13);
    }

    private int run(int i) {
        if (!brakes[i]) return (int) Math.ceil((END - START) / pace());
        return (int) Math.ceil((BRAKE - START) / pace()) + halt() + (int) Math.ceil((END - BRAKE) / (pace() * 1.2f));
    }

    /** How far along its run the saw is, measured from the spot it aimed at. */
    private float along(int i, int tau) {
        if (!brakes[i]) return Math.min(END, START + tau * pace());
        int reach = (int) Math.ceil((BRAKE - START) / pace());
        if (tau < reach) return Math.min(BRAKE, START + tau * pace());
        return Math.min(END, BRAKE + Math.max(0, tau - reach - halt()) * pace() * 1.2f);
    }

    @Override
    public int duration() {
        int n = begin.length - 1;
        return goes(n) + run(n) + 24;
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        for (int i = 0; i < begin.length; i++) {
            int tau = t - goes(i);
            if (!known[i] || tau < 0 || tau > run(i)) continue;
            float d = along(i, tau), s = sin(way[i]), c = cos(way[i]);
            float x = at[i][0] + s * d, z = at[i][1] + c * d;
            hits.add(new Hit.Lane(x - c * HALF, z + s * HALF, x + c * HALF, z - s * HALF, 0.5f * stage.size(), 0, LOW));
        }
        return hits;
    }

    @Override
    protected void draw(int t, Frame f) {
        Frame.State body = f.bone(saw).hide();
        for (int i = 0; i < begin.length; i++) {
            if (t == begin[i]) {
                at[i] = spot(7);
                known[i] = true;
                replan();
                f.sound("block.grindstone.use", at[i][0], 1, at[i][1], 3f, 0.5f);
                f.sound("entity.ravager.ambient", at[i][0], 1, at[i][1], 2f, 1.4f);
            }
            if (!known[i] || t < begin[i] || t > goes(i) + run(i) + 3) continue;
            int tau = t - goes(i);
            float d = tau < 0 ? START : along(i, tau), s = sin(way[i]), c = cos(way[i]);
            float x = at[i][0] + s * d, z = at[i][1] + c * d;
            boolean stopped = brakes[i] && tau > 0 && Math.abs(d - BRAKE) < 0.01f;
            body.visible = true;
            body.at(x, 0, z).rotY(way[i]);
            if (t % 2 == 0) {
                for (float k = -HALF + 0.3f; k < HALF; k += 1.3f) {
                    f.particle("CRIT", x + c * k, 0.15f, z - s * k, 1, 0.1f);
                }
            }
            if (tau < 0 && t % 4 == 0) {
                for (float k = START + 1; k < 2; k += 1.2f) {
                    f.dust(0xFF8833, at[i][0] + s * k, 0.12f, at[i][1] + c * k, 1, 0.05f, 1);
                }
            }
            if (tau == 0) f.sound("item.trident.riptide_1", x, 1, z, 2.5f, 0.7f);
            if (stopped && Math.abs(along(i, tau - 1) - BRAKE) > 0.01f) f.sound("block.iron_trapdoor.close", x, 1, z, 3f, 0.5f);
            if (stopped && t % 3 == 0) f.particle("LAVA", x, 0.3f, z, 4, 0.5f);
            if (stopped && along(i, tau + 1) > BRAKE + 0.01f) f.sound("item.firecharge.use", x, 1, z, 3f, 0.8f);
        }
        if (t % 5 == 0 && t > 0) f.sound("block.anvil.hit", 0, 0, 0, 0.3f, 2f);
    }
}
