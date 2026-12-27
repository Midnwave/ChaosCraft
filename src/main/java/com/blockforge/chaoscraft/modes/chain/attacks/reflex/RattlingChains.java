package com.blockforge.chaoscraft.modes.chain.attacks.reflex;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Chains lie across the floor through your spot and rattle one after another. Some snap taut and whip up at
 * your ankles; others only shiver and fall slack. Jump the real ones, and do not be fooled into jumping early.
 */
public class RattlingChains extends Reflex {
    private static final int POOL = 4, LENGTHS = 16;
    private static final float HALF = 8;

    private int rattle, snap;
    private boolean[] real, told;
    private int[] starts, strike;
    private float[] angle;
    private float[][] line;
    private final Bone[][] chains = new Bone[POOL][];
    private final Bone[] glow = new Bone[POOL], winchA = new Bone[POOL], winchB = new Bone[POOL];

    @Override
    protected void build() {
        List<Boolean> kinds = new ArrayList<>();
        for (int i = Math.round(stage.option("real")); i > 0; i--) kinds.add(true);
        for (int i = Math.round(stage.option("bluffs")); i > 0; i--) kinds.add(false);
        Collections.shuffle(kinds, stage.random);
        int count = kinds.size();
        real = new boolean[count];
        told = new boolean[count];
        starts = new int[count];
        strike = new int[count];
        angle = new float[count];
        line = new float[count][];
        rattle = beat(12, 10);
        snap = beat(11, 10);
        int when = stage.warn() + rattle + snap;
        for (int i = 0; i < count; i++) {
            real[i] = kinds.get(i);
            strike[i] = when;
            starts[i] = when - snap - rattle;
            angle[i] = (float) (stage.random.nextDouble() * Math.PI);
            // A real one comes hard on the heels of a bluff
            when += real[i] ? beat(18, 15) : beat(10, 9);
        }
        for (int i = 0; i < POOL; i++) {
            chains[i] = rope(LENGTHS, 0.55f);
            glow[i] = bone();
            glow[i].add(Part.box("orange_concrete", 0, 0, 0, 0.16f, 0.16f, 1).ghost().glow(0xFF8800));
            winchA[i] = winch();
            winchB[i] = winch();
        }
    }

    private Bone winch() {
        Bone winch = bone();
        Gear.box(winch, "polished_blackstone", -0.4f, 0.45f, 0, 0.22f, 0.9f, 0.5f);
        Gear.box(winch, "polished_blackstone", 0.4f, 0.45f, 0, 0.22f, 0.9f, 0.5f);
        Gear.box(winch, "dark_oak_log", 0, 0.6f, 0, 0.7f, 0.36f, 0.36f);
        Gear.box(winch, "iron_block", 0.58f, 0.6f, 0, 0.14f, 0.55f, 0.1f);
        return winch;
    }

    @Override
    public int duration() {
        return strike[strike.length - 1] + 18;
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        for (int i = 0; i < strike.length; i++) {
            if (told[i] && t >= strike[i] && t < strike[i] + 3) hits.add(zone(i));
        }
        return hits;
    }

    private Hit zone(int i) {
        float[] l = line[i];
        return new Hit.Lane(l[0], l[1], l[2], l[3], 0.7f, 0, 0.55f);
    }

    @Override
    protected void show(int t, Frame f) {
        blank(f);
        for (int i = 0; i < strike.length; i++) {
            if (t == starts[i]) {
                float[] at = ahead(strike[i] + 1 - t);
                float dx = sin(angle[i]) * HALF, dz = cos(angle[i]) * HALF;
                line[i] = new float[]{at[0] - dx, at[1] - dz, at[0] + dx, at[1] + dz};
                f.sound("block.chain.hit", at[0], 0.2f, at[1], 2f, 0.7f);
            }
            int verdict = strike[i] - snap;
            if (t == verdict) {
                told[i] = real[i];
                replan();
            }
            if (line[i] == null || t < starts[i] || t >= strike[i] + 9) continue;
            pose(t, f, i, verdict);
        }
    }

    private void pose(int t, Frame f, int i, int verdict) {
        float[] l = line[i];
        int slot = i % POOL;
        float mx = (l[0] + l[2]) / 2, mz = (l[1] + l[3]) / 2;
        double yaw = Math.atan2(l[2] - l[0], l[3] - l[1]);
        float length = HALF * 2;
        boolean judged = t >= verdict;
        boolean taut = judged && real[i];
        float y = 0.1f, sway = 0;
        if (!judged) sway = 0.14f * sin(t * 2.4 + i);
        else if (taut) y = t < strike[i] ? 0.28f : 0.55f - 0.45f * smooth((t - strike[i] - 2) / 5f);
        else y = 0.07f;
        float nx = cos(yaw) * sway, nz = -sin(yaw) * sway;
        stretch(f, chains[slot], l[0] + nx, y, l[1] + nz, l[2] - nx, y, l[3] - nz);
        put(f, winchA[slot], l[0], 0, l[1]).rotY(yaw + Math.PI / 2);
        put(f, winchB[slot], l[2], 0, l[3]).rotY(yaw + Math.PI / 2);
        if (taut && t < strike[i] + 4) {
            put(f, glow[slot], mx, y + 0.1f, mz).rotY(yaw).scale(1, 1, length);
            mark(f, t, zone(i), 0xFF8800);
        }
        if (!judged && t % 3 == 0) f.sound("block.chain.step", mx, 0.2f, mz, 1.6f, 0.8f + 0.1f * (i % 3));
        if (t == verdict) {
            if (real[i]) {
                f.sound("block.tripwire.attach", mx, 0.3f, mz, 3f, 1.6f);
                f.sound("item.armor.equip_chain", mx, 0.3f, mz, 3f, 0.7f);
                f.particle("ELECTRIC_SPARK", mx, 0.4f, mz, 20, 0.8f);
            } else {
                f.sound("block.chain.fall", mx, 0.2f, mz, 2.5f, 0.6f);
                f.dust(0x777777, mx, 0.2f, mz, 14, 0.8f, 1.2f);
            }
        }
        if (t == strike[i] && real[i]) {
            f.sound("entity.player.attack.sweep", mx, 0.4f, mz, 3f, 0.6f);
            f.particle("SWEEP_ATTACK", mx, 0.5f, mz, 6, 1.5f);
        }
    }

    @Override
    public int immunityTicks() {
        return 8;
    }
}
