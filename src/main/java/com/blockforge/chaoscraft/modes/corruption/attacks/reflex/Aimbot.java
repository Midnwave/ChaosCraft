package com.blockforge.chaoscraft.modes.corruption.attacks.reflex;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

/**
 * A gunsight follows you and fires lines through where you stand: across, along, slantwise, then both at
 * once. The sight shows which way the next one runs, and the beat keeps getting faster.
 */
public class Aimbot extends Quick {
    private static final float REACH = 9;

    private int beats;
    private int[] lock, when, shape;
    private float[] slant;
    private float width, sightX, sightZ;
    private final float[][] aimed = new float[20][];
    private Bone sight;
    private Bone[] bars, thin, thick;

    @Override
    protected void build() {
        beats = Math.round(stage.option("beats"));
        width = stage.option("lane-width") * stage.size();
        float fastest = stage.option("fastest-ticks");
        lock = new int[beats];
        when = new int[beats];
        shape = new int[beats];
        slant = new float[beats];
        int at = stage.warn() + 16;
        lock[0] = Math.max(2, at - notice());
        for (int i = 0; i < beats; i++) {
            when[i] = at;
            if (i > 0) lock[i] = when[i - 1] + 3;
            // Across and along to begin with, then slants and crosses
            shape[i] = i < 3 ? i % 2 : i % 4 == 3 ? 3 : stage.random.nextInt(3);
            slant[i] = stage.random.nextBoolean() ? 1 : -1;
            float t = Math.min(1, (i + 1) / (float) Math.max(1, beats - 1));
            at += Math.max(17, Math.round(lerp(34, fastest, t) / stage.speed()));
        }
        sight = bone();
        for (int i = 0; i < 16; i++) {
            float a = TAU * i / 16;
            sight.add(box(i % 4 == 0 ? "white_concrete" : "red_concrete", sin(a) * 1.5f, 0, cos(a) * 1.5f, 0.62f, 0.14f, 0.14f).rotY(a));
        }
        sight.add(box("redstone_block", 0, 0, 0, 0.24f, 0.24f, 0.24f).rotY(0.78));
        for (int i = 0; i < 4; i++) {
            float a = TAU * i / 4;
            sight.add(box("black_concrete", sin(a) * 1.8f, 0, cos(a) * 1.8f, 0.14f, 0.14f, 0.7f).rotY(a));
        }
        bars = new Bone[2];
        thin = new Bone[2];
        thick = new Bone[2];
        for (int i = 0; i < 2; i++) {
            bars[i] = make(box("sea_lantern", 0, 0, 0, 0.16f, 0.16f, 2.8f));
            thin[i] = make(box("redstone_block", 0, 0.07f, 0, 0.12f, 0.07f, REACH * 2));
            thick[i] = make(box("red_stained_glass", 0, 0.9f, 0, 1, 0.8f, REACH * 2),
                    box("white_concrete", 0, 0.9f, 0, 0.25f, 0.3f, REACH * 2));
        }
        yard(Fence.circle(0, 0, 6.5f));
    }

    @Override
    public int duration() {
        return when[beats - 1] + 18;
    }

    /** Which way each line of a beat runs. */
    private float[] headings(int i) {
        return switch (shape[i]) {
            case 0 -> new float[]{(float) (Math.PI / 2)};
            case 1 -> new float[]{0};
            case 2 -> new float[]{(float) (Math.PI / 4) * slant[i]};
            default -> new float[]{0, (float) (Math.PI / 2)};
        };
    }

    @Override
    protected void paint(int t, Frame f) {
        for (int i = 0; i < beats; i++) {
            if (t != lock[i]) continue;
            aimed[i] = new float[]{px(), pz()};
            List<Hit> hits = new ArrayList<>();
            for (float way : headings(i)) {
                float dx = sin(way) * REACH, dz = cos(way) * REACH;
                hits.add(new Hit.Lane(px() - dx, pz() - dz, px() + dx, pz() + dz, width, 0, FULL));
            }
            plan(when[i], 4, hits.toArray(Hit[]::new));
            f.sound("block.note_block.hat", px(), 1, pz(), 2.5f, 0.8f + i * 0.08f);
        }
        int next = -1;
        for (int i = 0; i < beats; i++) {
            if (t < when[i] + 4) {
                next = i;
                break;
            }
        }
        sightX = lerp(sightX, px(), 0.35f);
        sightZ = lerp(sightZ, pz(), 0.35f);
        float y = 4.2f + (1 - smooth(t / 14f)) * 5;
        pose(f, sight).at(sightX, y, sightZ);
        for (int k = 0; k < 2; k++) hide(f, bars[k], thin[k], thick[k]);
        if (next >= 0) {
            float[] ways = headings(next);
            for (int k = 0; k < ways.length; k++) pose(f, bars[k]).at(sightX, y, sightZ).rotY(ways[k]);
            if (aimed[next] != null) {
                for (int k = 0; k < ways.length; k++) {
                    if (t < when[next]) {
                        pose(f, thin[k]).at(aimed[next][0], 0, aimed[next][1]).rotY(ways[k]);
                    } else {
                        pose(f, thick[k]).at(aimed[next][0], 0, aimed[next][1]).rotY(ways[k]).scale(width, 1, 1);
                    }
                }
            }
        }
        for (int i = 0; i < beats; i++) {
            if (aimed[i] == null) continue;
            if (t < when[i] && t % 4 == 0) {
                for (float way : headings(i)) {
                    float dx = sin(way) * REACH, dz = cos(way) * REACH;
                    float x = aimed[i][0], z = aimed[i][1];
                    f.warn(new Hit.Lane(x - dx, z - dz, x + dx, z + dz, width, 0, FULL), 0xFF3050);
                }
            }
            if (t == when[i]) {
                f.sound("entity.firework_rocket.launch", aimed[i][0], 1, aimed[i][1], 2f, 0.6f);
                f.sound("entity.generic.explode", aimed[i][0], 1, aimed[i][1], 1f, 1.7f);
                for (float way : headings(i)) {
                    for (int k = -4; k <= 4; k++) {
                        f.particle("CRIT", aimed[i][0] + sin(way) * k * 1.4f, 0.9f, aimed[i][1] + cos(way) * k * 1.4f, 5, 0.3f);
                    }
                }
            }
        }
    }

    @Override
    public int immunityTicks() {
        return 10;
    }
}
