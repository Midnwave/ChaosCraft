package com.blockforge.chaoscraft.modes.corruption.attacks.reflex;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

/**
 * Inside an overheating machine: the floor burns anyone who stands, and cutting grids flash across at
 * head height. Never stop, not even while you duck.
 */
public class ThermalThrottle extends Quick {
    private int active, cores;
    private final List<Integer> pulses = new ArrayList<>();
    private final float[][] core = new float[10][];
    private Bone sinks, fan, grid, hint;
    private Bone[] hot;

    @Override
    protected void build() {
        active = Math.round(stage.option("active-ticks"));
        int every = Math.round(stage.option("pulse-ticks"));
        cores = Math.round(stage.option("cores"));
        plan(stage.warn(), active, new Hit.Idle(0, 0, 10));
        int at = stage.warn() + 20;
        while (at < stage.warn() + active - 10) {
            pulses.add(at);
            plan(at, 6, new Hit.Rect(0, 0, 8, 8, 0, HEAD, ROOF));
            float part = (at - stage.warn()) / (float) active;
            at += Math.max(16, Math.round(every * lerp(1, 0.65f, part) / stage.speed()) + stage.random.nextInt(8));
        }
        sinks = bone();
        for (int s = -1; s <= 1; s += 2) {
            for (int i = 0; i < 9; i++) {
                float c = -5.6f + i * 1.4f;
                sinks.add(box(i % 3 == 0 ? "exposed_copper" : "waxed_copper_block", s * 7.4f, 1.7f, c, 1.2f, 3.4f, 0.3f));
                sinks.add(box(i % 3 == 1 ? "weathered_copper" : "waxed_copper_block", c, 1.7f, s * 7.4f, 0.3f, 3.4f, 1.2f));
            }
            sinks.add(box("iron_block", s * 8.1f, 0.3f, 0, 0.4f, 0.6f, 13));
            sinks.add(box("iron_block", 0, 0.3f, s * 8.1f, 13, 0.6f, 0.4f));
        }
        fan = bone();
        fan.add(box("black_concrete", 0, 0, 0, 1.4f, 0.6f, 1.4f).rotY(0.78));
        fan.add(box("redstone_block", 0, -0.36f, 0, 0.6f, 0.14f, 0.6f));
        for (int i = 0; i < 6; i++) {
            float a = TAU * i / 6;
            fan.add(box("gray_concrete", sin(a) * 2.4f, 0, cos(a) * 2.4f, 1.3f, 0.14f, 3.6f).rotZ(0.35).rotY(a));
        }
        grid = lattice("red_stained_glass", 0.14f);
        hint = lattice("orange_stained_glass", 0.04f);
        hot = new Bone[3];
        for (int i = 0; i < 3; i++) {
            hot[i] = make(box("magma_block", 0, 0.05f, 0, 1.7f, 0.08f, 1.7f), box("magma_block", 0, 0.06f, 0, 1.7f, 0.08f, 1.7f).rotY(0.78),
                    box("shroomlight", 0, 0.14f, 0, 0.6f, 0.1f, 0.6f));
        }
        yard(Fence.circle(0, 0, 6.5f));
    }

    private Bone lattice(String block, float thick) {
        Bone lattice = bone();
        for (int i = -2; i <= 2; i++) {
            lattice.add(box(block, i * 2.8f, 0, 0, thick, thick, 13));
            lattice.add(box(block, 0, 0, i * 2.8f, 13, thick, thick));
        }
        return lattice;
    }

    private int coreAt(int n) {
        return stage.warn() + 26 + n * Math.max(1, (active - 50) / Math.max(1, cores));
    }

    @Override
    public int duration() {
        return stage.warn() + active + 16;
    }

    @Override
    protected void paint(int t, Frame f) {
        float rise = smooth(t / 16f);
        pose(f, sinks).at(0, -4 * (1 - rise), 0);
        pose(f, fan).at(0, 7 + (1 - rise) * 4, 0).rotY(t * (0.12f + Math.min(0.5f, t / 600f)));
        f.bone(grid).hide();
        f.bone(hint).hide();
        for (int at : pulses) {
            if (t >= at - 12 && t < at) {
                pose(f, hint).at(0, 2.0f + (at - t) * 0.22f, 0);
                if (t == at - 12) f.sound("block.respawn_anchor.charge", 0, 3, 0, 2.5f, 1.8f);
            }
            if (t >= at && t < at + 6) pose(f, grid).at(0, 1.75f, 0);
            if (t == at) {
                f.sound("block.fire.extinguish", 0, 2, 0, 2f, 1.4f);
                f.sound("entity.guardian.attack", 0, 2, 0, 1.5f, 1.8f);
                for (int k = 0; k < 16; k++) {
                    float a = TAU * k / 16;
                    f.particle("FLAME", sin(a) * 4, 1.75f, cos(a) * 4, 3, 0.4f);
                }
            }
        }
        for (int n = 0; n < cores; n++) {
            if (t != coreAt(n)) continue;
            core[n] = new float[]{px(), pz()};
            plan(t + notice(), 4, new Hit.Circle(px(), pz(), 1.4f * stage.size(), 0, FULL));
            f.sound("block.note_block.bass", px(), 0.3f, pz(), 2.5f, 0.6f);
        }
        hide(f, hot);
        for (int n = 0; n < cores; n++) {
            if (core[n] == null) continue;
            int hit = coreAt(n) + notice();
            if (t >= hit + 6) continue;
            float s = 1.4f * stage.size();
            pose(f, hot[n % 3]).at(core[n][0], 0, core[n][1]).scale(s, t >= hit ? 12 : 1, s);
            if (t == hit) {
                f.sound("entity.generic.explode", core[n][0], 0.5f, core[n][1], 1.2f, 1.3f);
                f.particle("LARGE_SMOKE", core[n][0], 0.8f, core[n][1], 16, 0.6f);
                f.particle("FLAME", core[n][0], 0.6f, core[n][1], 24, 0.6f);
            }
        }
        if (t >= stage.warn() - 10 && t < stage.warn() + active && t % 3 == 0) {
            for (int k = 0; k < 8; k++) {
                float a = k * 2.4f + t * 0.13f, r = 0.8f + (k * 1.7f + t * 0.07f) % 5;
                f.particle(k % 2 == 0 ? "SMOKE" : "FLAME", sin(a) * r, 0.1f, cos(a) * r, 1, 0.1f);
            }
        }
        if (t % 20 == 0) f.sound("block.beacon.ambient", 0, 4, 0, 3f, 1.9f);
    }

    @Override
    public Coach coach(int t, Actor me) {
        float way = towards(0, 0, me.pos.x, me.pos.z);
        float[] to = off(0, 0, way + 0.55f, 3.4f);
        boolean duck = duckSoon(t, me, 4);
        return new Coach(to[0], to[1], false, duck, false, duck ? "Duck, but keep going!" : "Never stop!");
    }

    @Override
    public int immunityTicks() {
        return 16;
    }
}
