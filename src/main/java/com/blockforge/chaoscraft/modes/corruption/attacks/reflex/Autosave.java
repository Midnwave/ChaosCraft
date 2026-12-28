package com.blockforge.chaoscraft.modes.corruption.attacks.reflex;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.corruption.attacks.display.Nimble;

/**
 * Save points pop up one after another. Sprint into each before the world is rolled back, hopping the
 * red ring it throws out at you on the way.
 */
public class Autosave extends Quick {
    private int saves;
    private int[] shown, due;
    private final float[][] pad = new float[10][];
    private float radius, distance;
    private final Nimble nimble = new Nimble(26);
    private Bone disk, floor;
    private Bone[] rim, wave;

    @Override
    protected void build() {
        saves = Math.round(stage.option("saves"));
        radius = stage.option("radius") * stage.size();
        distance = stage.option("distance");
        shown = new int[saves];
        due = new int[saves];
        int at = 4;
        for (int i = 0; i < saves; i++) {
            shown[i] = at;
            due[i] = Math.max(stage.warn() + 24, at + notice() + Math.max(8, ticks(10)));
            at = due[i] + 6;
        }
        disk = make(box("blue_concrete", 0, 0, 0, 1.3f, 1.35f, 0.2f),
                box("iron_block", 0.1f, 0.42f, -0.02f, 0.7f, 0.5f, 0.26f),
                box("black_concrete", -0.02f, 0.42f, -0.04f, 0.18f, 0.38f, 0.28f),
                box("white_concrete", 0, -0.27f, -0.02f, 1.0f, 0.7f, 0.24f),
                box("light_blue_concrete", 0, -0.15f, -0.03f, 0.8f, 0.07f, 0.26f),
                box("light_blue_concrete", 0, -0.38f, -0.03f, 0.8f, 0.07f, 0.26f));
        floor = make(box("lime_stained_glass", 0, 0.04f, 0, 1.4f, 0.06f, 1.4f),
                box("lime_stained_glass", 0, 0.045f, 0, 1.4f, 0.06f, 1.4f).rotY(0.78));
        rim = makeMany(14, box("verdant_froglight", 0, 0.18f, 0, 0.45f, 0.36f, 0.22f));
        wave = makeMany(24, box("red_stained_glass", 0, 0.25f, 0, 1, 0.45f, 0.22f),
                box("redstone_block", 0, 0.1f, 0, 0.3f, 0.2f, 0.34f));
        yard(Fence.circle(0, 0, 8));
    }

    @Override
    public int duration() {
        return due[saves - 1] + 18;
    }

    private int ripple(int i) {
        return Math.max(shown[i] + 8, due[i] - 22);
    }

    @Override
    protected void paint(int t, Frame f) {
        for (int i = 0; i < saves; i++) {
            if (t == shown[i]) {
                float x = px(), z = pz();
                for (int tries = 0; tries < 40; tries++) {
                    float[] p = off(px(), pz(), stage.random.nextFloat() * TAU, distance);
                    if (Math.hypot(p[0], p[1]) > 6.5f) continue;
                    x = p[0];
                    z = p[1];
                    break;
                }
                pad[i] = new float[]{x, z};
                plan(due[i], 4, Hit.outside(x, z, radius, 0, FULL));
                int from = ripple(i);
                for (int k = 0; k < 18; k++) {
                    plan(from + k, 1, new Hit.Ring(x, z, 0.6f + k * 0.4f, 0.4f, 0, 0.4f));
                }
                f.sound("block.beacon.activate", x, 1, z, 2.5f, 1.8f);
            }
        }
        f.bone(disk).hide();
        f.bone(floor).hide();
        hide(f, rim);
        hide(f, wave);
        for (int i = 0; i < saves; i++) {
            if (pad[i] == null || t >= due[i] + 4) continue;
            float x = pad[i][0], z = pad[i][1];
            float pop = smooth((t - shown[i]) / 6f);
            pose(f, disk).at(x, 2.6f + sin(t * 0.2f) * 0.15f, z).rotY(t * 0.12f).scale(pop);
            pose(f, floor).at(x, 0, z).scale(radius * pop, 1, radius * pop);
            circle(f, rim, x, z, radius * pop + 0.12f, 0);
            int left = due[i] - t;
            if (left > 0 && left % (left > 14 ? 7 : 3) == 0) {
                f.sound("block.note_block.pling", x, 1, z, 2f, 2f - Math.min(30, left) / 30f);
            }
            if (left == 0) {
                f.sound("block.beacon.deactivate", x, 1, z, 3f, 1.6f);
                f.sound("entity.generic.explode", x, 1, z, 1f, 0.8f);
                for (int k = 0; k < 24; k++) {
                    float[] p = off(x, z, TAU * k / 24, radius + 1.2f + k % 3);
                    f.particle("REVERSE_PORTAL", p[0], 0.8f, p[1], 8, 0.5f);
                }
            }
            int k = t - ripple(i);
            if (k >= 0 && k < 18) circle(f, wave, x, z, 0.6f + k * 0.4f, 0);
            if (k >= 0 && k < 18) {
                float wide = TAU * (0.6f + k * 0.4f) / wave.length * 1.05f;
                for (Bone bone : wave) f.bone(bone).scale(wide, 1, 1);
            }
        }
    }

    @Override
    public Coach coach(int t, Actor me) {
        Coach want = Coach.NONE;
        for (int i = 0; i < saves; i++) {
            if (pad[i] == null || t >= due[i] + 4) continue;
            if (dist(me.pos.x, me.pos.z, pad[i][0], pad[i][1]) > radius * 0.35f) {
                want = Coach.run(pad[i][0], pad[i][1], "To the save point!");
            }
        }
        return nimble.advise(t, me, this::at, leash(t), want);
    }

    @Override
    public int immunityTicks() {
        return 14;
    }
}
