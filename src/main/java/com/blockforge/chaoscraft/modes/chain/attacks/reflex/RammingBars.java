package com.blockforge.chaoscraft.modes.chain.attacks.reflex;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

/**
 * Rams punch out of the two walls of a cell passage to a quickening drum, each filling half of it. Swap
 * sides on the beat. Watch the lamps: now and then the same wall strikes twice.
 */
public class RammingBars extends Reflex {
    private static final float HALF = 3.0f, DEPTH = 2.5f;

    private int[] at, side;
    private final Bone[][] rams = new Bone[2][3];
    private final Bone[] walls = new Bone[2], lamps = new Bone[2], next = new Bone[2];

    @Override
    protected void build() {
        int beats = Math.round(stage.option("beats"));
        float pace = stage.option("beat-ticks");
        at = new int[beats];
        side = new int[beats];
        int when = stage.warn() + beat(pace, 16);
        side[0] = stage.random.nextBoolean() ? 1 : -1;
        for (int i = 0; i < beats; i++) {
            at[i] = when;
            when += beat(pace - i * 0.6f, 15);
            if (i > 0) side[i] = stage.random.nextFloat() < 0.8f ? -side[i - 1] : side[i - 1];
        }
        for (int w = 0; w < 2; w++) {
            int s = w == 0 ? -1 : 1;
            walls[w] = bone();
            Gear.bars(walls[w], s * 3.7f, -DEPTH - 0.4f, s * 3.7f, DEPTH + 0.4f, 3.0f, 0.55f);
            lamps[w] = lamp(s, "red_concrete", 0xFF2020);
            next[w] = lamp(s, "yellow_concrete", -1);
            for (int i = 0; i < 3; i++) {
                Bone ram = bone();
                Gear.box(ram, "iron_block", s * 1.9f, 1.1f, 0, 3.4f, 0.6f, 0.6f);
                Gear.box(ram, "netherite_block", s * 0.2f, 1.1f, 0, 0.35f, 2.0f, 1.5f);
                for (int k = -1; k <= 1; k++) {
                    Gear.box(ram, "iron_block", 0, 1.1f + k * 0.65f, 0, 0.25f, 0.25f, 0.25f).rotZ(Math.PI / 4);
                }
                rams[w][i] = ram;
            }
        }
        rail(fence(0));
    }

    private Bone lamp(int s, String block, int glow) {
        Bone lamp = bone();
        Gear.box(lamp, "polished_blackstone", s * 3.7f, 3.3f, 0, 0.6f, 0.2f, 0.6f);
        Gear.box(lamp, block, s * 3.7f, 3.65f, 0, 0.5f, 0.5f, 0.5f).glow(glow);
        return lamp;
    }

    @Override
    public Fence fence(int t) {
        return Fence.box(0, 0, HALF, DEPTH - 0.1f);
    }

    @Override
    public int duration() {
        return at[at.length - 1] + 18;
    }

    private Hit half(int s) {
        return new Hit.Rect(s * 1.4f, 0, 1.6f, DEPTH + 0.2f, 0, 0, 2.4f);
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        for (int i = 0; i < at.length; i++) {
            if (t >= at[i] && t < at[i] + 3) hits.add(half(side[i]));
        }
        return hits;
    }

    private int coming(int t) {
        for (int i = 0; i < at.length; i++) {
            if (t < at[i] + 3) return i;
        }
        return -1;
    }

    @Override
    protected void show(int t, Frame f) {
        blank(f);
        float rise = smooth(t / 14f);
        for (int w = 0; w < 2; w++) {
            int s = w == 0 ? -1 : 1;
            put(f, walls[w], 0, -3.2f * (1 - rise), 0);
            // How far out this wall's rams are
            float out = 0;
            for (int i = 0; i < at.length; i++) {
                if (side[i] != s) continue;
                out = Math.max(out, smooth((t - at[i] + 2) / 2f) * (1 - smooth((t - at[i] - 4) / 5f)));
            }
            for (int i = 0; i < 3; i++) {
                put(f, rams[w][i], s * 3.2f * (1 - out), -3 * (1 - rise), (i - 1) * 1.75f);
            }
        }
        int i = coming(t);
        if (i >= 0) {
            put(f, lamps[side[i] < 0 ? 0 : 1], 0, 0, 0);
            if (i + 1 < at.length) put(f, next[side[i + 1] < 0 ? 0 : 1], 0, side[i + 1] == side[i] ? 0.7f : 0, 0);
            mark(f, t, half(side[i]), 0xFF3020);
            if (t % 4 == 0) f.dust(0xFF3020, side[i] * 3.2f, 1.1f, 0, 8, 1.2f, 1.2f);
        }
        for (int k = 0; k < at.length; k++) {
            if (t == at[k]) {
                f.sound("block.piston.extend", side[k] * 2, 1, 0, 3f, 0.6f);
                f.sound(k % 2 == 0 ? "block.note_block.basedrum" : "block.note_block.snare", 0, 1.5f, 0, 3f, 0.8f);
                f.particle("CRIT", side[k] * 0.3f, 1.1f, 0, 20, 1.2f);
            }
            if (t == at[k] + 4) f.sound("block.piston.contract", side[k] * 2, 1, 0, 2f, 0.8f);
        }
        if (t == stage.warn() / 2) f.notice("The red lamp is the wall that strikes next", 0xFF5040);
    }

    @Override
    public int immunityTicks() {
        return 10;
    }

    @Override
    public Coach coach(int t, Actor me) {
        int i = coming(t);
        if (i < 0) return Coach.NONE;
        float x = -side[i] * 1.5f;
        float z = Math.max(-1.8f, Math.min(1.8f, me.pos.z));
        if (Math.abs(me.pos.x - x) < 0.2f) return Coach.NONE;
        return Coach.run(x, z, "Swap sides");
    }
}
