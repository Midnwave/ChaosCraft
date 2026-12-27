package com.blockforge.chaoscraft.modes.chain.attacks.reflex;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

/**
 * An iron bar at ankle height splits the cell floor. The lamps show which half is about to burst into spikes:
 * cross to the other one, and hop the bar on the way.
 */
public class MindTheBar extends Reflex {
    private static final float WIDE = 4.0f, DEEP = 2.8f;

    private int grace;
    private int[] light, side;
    private float bar;
    private Bone rail2, floor;
    private final Bone[] spikes = new Bone[2], lamps = new Bone[2], unlit = new Bone[2];

    @Override
    protected void build() {
        int swaps = Math.round(stage.option("swaps"));
        grace = beat(stage.option("grace"), 24);
        bar = stage.random.nextBoolean() ? 1.8f : -1.8f;
        light = new int[swaps];
        side = new int[swaps];
        // The first half to go is the one you are standing on
        side[0] = bar > 0 ? -1 : 1;
        int when = stage.warn() + 6;
        for (int i = 0; i < swaps; i++) {
            light[i] = when;
            when += grace + beat(12, 10);
            if (i > 0) side[i] = stage.random.nextFloat() < 0.75f ? -side[i - 1] : side[i - 1];
        }
        rail2 = bone();
        Gear.box(rail2, "iron_block", bar, 0.3f, 0, 0.24f, 0.24f, DEEP * 2);
        for (int i = -2; i <= 2; i++) Gear.box(rail2, "polished_blackstone", bar, 0.2f, i * 1.3f, 0.34f, 0.4f, 0.24f);
        Gear.box(rail2, "orange_concrete", bar, 0.44f, 0, 0.14f, 0.05f, DEEP * 2);
        floor = bone();
        for (int i = -3; i <= 3; i++) {
            Gear.box(floor, "iron_bars", bar + i * 1.15f, 0.03f, 0, 0.14f, 0.05f, DEEP * 2);
        }
        for (int w = 0; w < 2; w++) {
            int s = w == 0 ? -1 : 1;
            spikes[w] = bone();
            for (int i = 0; i < 5; i++) {
                for (int k = 0; k < 6; k++) {
                    Gear.stake(spikes[w], bar + s * (0.5f + i * 0.8f), -2.4f + k * 0.96f, 1.6f);
                }
            }
            lamps[w] = lamp(s, "shroomlight", 0xFF3020);
            unlit[w] = lamp(s, "black_concrete", -1);
        }
        rail(fence(0));
    }

    private Bone lamp(int s, String block, int glow) {
        Bone lamp = bone();
        for (int end = -1; end <= 1; end += 2) {
            float x = bar + s * WIDE, z = end * DEEP;
            Gear.post(lamp, "iron_block", x, z, 2.2f, 0.26f);
            Gear.box(lamp, block, x, 2.75f, z, 0.6f, 0.6f, 0.6f).glow(glow);
        }
        return lamp;
    }

    @Override
    public Fence fence(int t) {
        return Fence.box(bar, 0, WIDE, DEEP);
    }

    @Override
    public int duration() {
        return light[light.length - 1] + grace + 20;
    }

    private Hit half(int s) {
        return new Hit.Rect(bar + s * 2.15f, 0, 1.95f, DEEP + 0.2f, 0, 0, 2.2f);
    }

    private Hit line() {
        return new Hit.Rect(bar, 0, 0.15f, DEEP + 0.2f, 0, 0, 0.45f);
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        hits.add(line());
        for (int i = 0; i < light.length; i++) {
            if (t >= light[i] + grace && t < light[i] + grace + 3) hits.add(half(side[i]));
        }
        return hits;
    }

    private int coming(int t) {
        for (int i = 0; i < light.length; i++) {
            if (t < light[i] + grace + 3) return t >= light[i] ? i : -1;
        }
        return -1;
    }

    @Override
    protected void show(int t, Frame f) {
        blank(f);
        float rise = smooth(t / 14f);
        put(f, floor, 0, 0, 0);
        put(f, rail2, 0, -0.6f * (1 - smooth(t / (float) stage.warn())), 0);
        int i = coming(t);
        for (int w = 0; w < 2; w++) {
            int s = w == 0 ? -1 : 1;
            boolean lit = i >= 0 && side[i] == s;
            put(f, lit ? lamps[w] : unlit[w], 0, -3 * (1 - rise), 0);
            float up = 0;
            for (int k = 0; k < light.length; k++) {
                if (side[k] != s) continue;
                int burst = light[k] + grace;
                up = Math.max(up, smooth((t - burst + 1) / 2f) * (1 - smooth((t - burst - 5) / 4f)));
            }
            if (up > 0.01f) put(f, spikes[w], 0, 0, 0).scale(1, up, 1);
        }
        if (i >= 0) {
            mark(f, t, half(side[i]), 0xFF3020);
            if (t % 4 == 0) f.particle("SMALL_FLAME", bar + side[i] * 2, 0.15f, 0, 14, 1.4f);
        }
        for (int k = 0; k < light.length; k++) {
            if (t == light[k]) {
                f.sound("block.note_block.bell", bar + side[k] * 3, 2, 0, 3f, 0.8f);
                f.sound("block.iron_trapdoor.open", bar + side[k] * 2, 0.2f, 0, 3f, 0.6f);
            }
            if (t == light[k] + grace) {
                f.sound("item.trident.hit_ground", bar + side[k] * 2, 0.5f, 0, 3f, 0.5f);
                f.particle("CRIT", bar + side[k] * 2, 0.8f, 0, 50, 1.6f);
            }
        }
        if (t == stage.warn() / 2) f.notice("Leave the lit half, and hop the bar", 0xFF6040);
    }

    @Override
    public int immunityTicks() {
        return 16;
    }

    @Override
    public Coach coach(int t, Actor me) {
        int i = coming(t);
        float z = Math.max(-2, Math.min(2, me.pos.z));
        // Until the first lamp, only make sure you are not standing on the bar
        if (i < 0) {
            float from = me.pos.x - bar;
            if (Math.abs(from) > 0.9f) return Coach.NONE;
            return Coach.run(bar + (from < 0 ? -1.3f : 1.3f), z, "Off the bar");
        }
        int safe = -side[i];
        float off = (me.pos.x - bar) * safe;
        if (off > 0.75f) return Coach.NONE;
        Coach go = Coach.run(bar + safe * 1.8f, z, "Cross over");
        if (me.air > 0.001f || off > 0) return go;
        // Too close to take off: step back for a run at it
        if (off > -0.75f) return Coach.run(bar - safe * 1.3f, z, "Cross over");
        return off > -1.3f ? go.andJump() : go;
    }
}
