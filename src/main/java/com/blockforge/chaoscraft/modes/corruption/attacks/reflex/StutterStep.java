package com.blockforge.chaoscraft.modes.corruption.attacks.reflex;

import com.blockforge.chaoscraft.api.rig.*;

/**
 * A broken metronome: a green ring closing on you means hop as it reaches your feet, a red halo coming
 * down means freeze as it reaches your head. The beats get quicker.
 */
public class StutterStep extends Quick {
    private static final int SHOW = 16;

    private int beats;
    private int[] when;
    private boolean[] hold;
    private Bone base, pendulum, green, red;
    private Bone[] ring, halo;

    @Override
    protected void build() {
        beats = Math.round(stage.option("beats"));
        float fastest = stage.option("fastest-ticks");
        float share = stage.option("hold-percent") / 100f;
        hold = new boolean[beats];
        when = new int[beats];
        int run = 1;
        for (int i = 1; i < beats; i++) {
            hold[i] = i == 1 || stage.random.nextFloat() < share;
            // Never the same thing four times running
            if (hold[i] == hold[i - 1] && run >= 3) hold[i] = !hold[i];
            run = hold[i] == hold[i - 1] ? run + 1 : 1;
        }
        int at = stage.warn() + 16;
        for (int i = 0; i < beats; i++) {
            when[i] = at;
            if (hold[i]) plan(at, 6, new Hit.Motion(0, 0, 7));
            else plan(at, 4, new Hit.Circle(0, 0, 6, 0, LOW));
            at += Math.max(17, Math.round(lerp(32, fastest, i / (float) (beats - 1)) / stage.speed()));
        }
        base = make(box("polished_blackstone", 0, 0.4f, 0, 2.6f, 0.8f, 1.6f),
                box("dark_oak_planks", 0, 1.4f, 0, 1.8f, 1.2f, 1.1f),
                box("dark_oak_planks", 0, 2.5f, 0, 1.2f, 1.0f, 0.9f),
                box("crying_obsidian", 0, 3.3f, 0, 0.8f, 0.6f, 0.7f));
        pendulum = make(box("iron_block", 0, 2.1f, -0.65f, 0.16f, 4.2f, 0.16f),
                box("amethyst_block", 0, 3.6f, -0.65f, 0.8f, 0.7f, 0.4f),
                box("sculk", 0, 4.4f, -0.65f, 0.4f, 0.4f, 0.4f).rotZ(0.78));
        green = make(box("verdant_froglight", 0, 5.4f, 0, 1.3f, 1.3f, 1.3f),
                box("lime_concrete", 0, 5.4f, 0, 2.2f, 0.3f, 0.3f));
        red = make(box("redstone_block", 0, 5.4f, 0, 1.3f, 1.3f, 1.3f),
                box("red_concrete", 0, 5.4f, 0, 0.3f, 2.2f, 0.3f), box("red_concrete", 0, 5.4f, 0, 2.2f, 0.3f, 0.3f));
        ring = makeMany(16, box("lime_stained_glass", 0, 0.25f, 0, 0.9f, 0.45f, 0.3f));
        halo = makeMany(12, box("red_stained_glass", 0, 0, 0, 0.75f, 0.18f, 0.3f));
        yard(Fence.circle(0, 0, 4.5f));
    }

    @Override
    public int duration() {
        return when[beats - 1] + 24;
    }

    @Override
    protected void paint(int t, Frame f) {
        float y = -6 * (1 - smooth(t / 14f));
        int next = 0;
        while (next < beats - 1 && t >= when[next] + 5) next++;
        pose(f, base).at(0, y, 6);
        float swing = sin(Math.PI * clamp01((t - (next == 0 ? 0 : when[next - 1])) / (float) Math.max(1,
                when[next] - (next == 0 ? 0 : when[next - 1]))) - Math.PI / 2) * (next % 2 == 0 ? 0.55f : -0.55f);
        pose(f, pendulum).at(0, y + 0.6f, 6).rotZ(swing);
        f.bone(green).hide();
        f.bone(red).hide();
        pose(f, hold[next] ? red : green).at(0, y, 6);
        for (Bone bone : ring) f.bone(bone).hide();
        for (Bone bone : halo) f.bone(bone).hide();
        for (int i = 0; i < beats; i++) {
            int left = when[i] - t;
            if (left == 14) {
                f.notice(hold[i] ? "FREEZE" : "HOP", hold[i] ? 0xFF3050 : 0x40FF90);
                f.sound("block.note_block.hat", 0, 2, 0, 1.5f, hold[i] ? 0.8f : 1.6f);
            }
            if (left == 0) {
                f.sound(hold[i] ? "block.note_block.bell" : "block.note_block.bass", 0, 1, 0, 3f, hold[i] ? 0.6f : 1.4f);
                if (!hold[i]) f.particle("POOF", 0, 0.2f, 0, 14, 1.2f);
            }
            if (left > SHOW || left < -4) continue;
            if (hold[i]) {
                circle(f, halo, 0, 0, 1.5f, left > 0 ? 2.1f + left * 0.2f : 2.1f);
            } else {
                circle(f, ring, 0, 0, left > 0 ? 0.4f + left * 0.36f : 0.4f, 0);
            }
        }
    }

    @Override
    public int immunityTicks() {
        return 10;
    }
}
