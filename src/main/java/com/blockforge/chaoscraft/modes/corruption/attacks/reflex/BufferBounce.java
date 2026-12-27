package com.blockforge.chaoscraft.modes.corruption.attacks.reflex;

import com.blockforge.chaoscraft.api.rig.*;

/**
 * A wave of raw data rolls over the yard, too tall to jump. Stand on the lit spring pad and let it
 * fling you over. The dark pads are dead.
 */
public class BufferBounce extends Quick {
    private static final float FROM = 12, TO = -7;
    private static final float TALL = 1.7f;

    private int waves, duds;
    private float pace;
    private int[] lit, start, fire;
    private float[][] pad, dead;
    private Bone wave, live;
    private Bone[] spring, dud;

    @Override
    protected void build() {
        waves = Math.round(stage.option("waves"));
        duds = Math.round(stage.option("dead-pads"));
        pace = Math.max(0.3f, Math.min(0.45f, stage.option("wave-speed") * stage.speed()));
        lit = new int[waves];
        start = new int[waves];
        fire = new int[waves];
        pad = new float[waves][];
        dead = new float[waves * 2][];
        float[] last = {0, 0};
        int at = Math.max(2, stage.warn() - 18);
        for (int w = 0; w < waves; w++) {
            pad[w] = somewhere(last, 2.8f, 6);
            last = pad[w];
            lit[w] = at;
            start[w] = at + 18;
            float arrives = start[w] + (FROM - pad[w][1]) / pace;
            fire[w] = Math.round(arrives - 8.5f);
            for (int t = start[w]; FROM - pace * (t - start[w]) > TO; t++) {
                float z = FROM - pace * (t - start[w]);
                plan(t, 1, new Hit.Lane(-7, z, 7, z, 0.8f, 0, TALL));
            }
            for (int d = 0; d < duds; d++) dead[w * 2 + d] = somewhere(pad[w], 2.5f, 9);
            at = Math.round(arrives) + Math.max(16, ticks(20));
        }

        wave = bone();
        for (int i = 0; i < 14; i++) {
            float x = -6.5f + i;
            float h = TALL - (i % 3) * 0.1f;
            wave.add(box(i % 2 == 0 ? "cyan_stained_glass" : "magenta_stained_glass", x, h / 2, 0, 0.98f, h, 0.55f));
            wave.add(box("white_stained_glass", x, h, -0.3f, 0.9f, 0.3f, 0.5f).rotX(0.5));
            if (i % 2 == 1) wave.add(box("sea_lantern", x, 0.5f + (i % 5) * 0.22f, -0.3f, 0.24f, 0.24f, 0.06f));
        }
        spring = new Bone[]{
                make(box("iron_block", 0, 0.05f, 0, 1.7f, 0.1f, 1.7f)),
                make(box("lime_concrete", 0, 0.1f, 0, 1.2f, 0.08f, 1.2f), box("lime_concrete", 0, 0.24f, 0, 1.2f, 0.08f, 1.2f).rotY(0.78),
                        box("iron_block", 0, 0.17f, 0, 0.4f, 0.3f, 0.4f))};
        live = make(box("verdant_froglight", 0, 0, 0, 1.5f, 0.12f, 1.5f), box("lime_stained_glass", 0, 0.5f, 0, 0.14f, 0.7f, 0.14f),
                box("verdant_froglight", 0, 1.1f, 0, 0.4f, 0.4f, 0.4f).rotY(0.78).rotZ(0.78));
        dud = new Bone[2];
        for (int d = 0; d < 2; d++) {
            dud[d] = make(box("iron_block", 0, 0.05f, 0, 1.7f, 0.1f, 1.7f), box("gray_concrete", 0, 0.16f, 0, 1.2f, 0.12f, 1.2f),
                    box("black_concrete", 0, 0.28f, 0, 1.5f, 0.12f, 1.5f));
        }
        yard(Fence.box(0, 0, 5, 5));
    }

    /** A spot in the yard between two distances of another. */
    private float[] somewhere(float[] from, float least, float most) {
        for (int tries = 0; tries < 80; tries++) {
            float x = (stage.random.nextFloat() - 0.5f) * 7, z = (stage.random.nextFloat() - 0.5f) * 6;
            float d = dist(x, z, from[0], from[1]);
            if (d >= least && d <= most) return new float[]{x, z};
        }
        return new float[]{from[0] > 0 ? from[0] - 3.5f : from[0] + 3.5f, from[1]};
    }

    @Override
    public int duration() {
        return start[waves - 1] + (int) ((FROM - TO) / pace) + 10;
    }

    private int now(int t) {
        for (int w = 0; w < waves; w++) if (t < fire[w] + 16) return w;
        return -1;
    }

    @Override
    protected void paint(int t, Frame f) {
        f.bone(wave).hide();
        for (int w = 0; w < waves; w++) {
            float z = FROM - pace * (t - start[w]);
            if (t >= start[w] - 8 && z > TO) {
                float grow = smooth((t - start[w] + 8) / 10f);
                z = Math.min(FROM, z);
                pose(f, wave).at(0, 0, z).scale(1, grow, 1);
                if (t % 2 == 0) {
                    for (int i = 0; i < 5; i++) {
                        f.particle("END_ROD", -6 + (t * 1.3f + i * 2.9f) % 12, TALL + 0.2f, z, 1, 0.15f);
                    }
                }
                if (t % 8 == 0) f.sound("entity.breeze.wind_burst", 0, 1, z, 2f, 0.6f);
            }
            if (t == lit[w]) {
                f.sound("block.note_block.pling", pad[w][0], 0.5f, pad[w][1], 2.5f, 1.2f);
            }
            if (t == fire[w]) {
                // 0.65 peaks under 3 blocks, so landing never costs health
                f.push(pad[w][0], pad[w][1], 0.85f, 0, 0.65f, 0);
                f.sound("entity.slime.jump", pad[w][0], 0.3f, pad[w][1], 2.5f, 0.6f);
                f.sound("block.piston.extend", pad[w][0], 0.3f, pad[w][1], 2f, 1.6f);
                f.particle("POOF", pad[w][0], 0.3f, pad[w][1], 16, 0.6f);
            }
        }
        hide(f, spring);
        f.bone(live).hide();
        hide(f, dud);
        int w = now(t);
        if (w < 0 || t < lit[w]) return;
        float x = pad[w][0], z = pad[w][1];
        float pop = smooth((t - lit[w]) / 6f);
        // It squashes down as it winds up, then snaps
        float squash = t >= fire[w] ? 3.4f - 2.4f * smooth((t - fire[w]) / 8f) : 1 - 0.6f * smooth((t - fire[w] + 12) / 12f);
        pose(f, spring[0]).at(x, 0, z).scale(pop, 1, pop);
        pose(f, spring[1]).at(x, 0, z).scale(pop, squash, pop);
        pose(f, live).at(x, 0.36f * squash, z).rotY(t * 0.1f).scale(pop);
        if (t < fire[w] && t % 4 == 0) f.dust(0x40FF90, x, 1.6f, z, 4, 0.3f, 1.4f);
        if (t < fire[w] && fire[w] - t <= 16 && (fire[w] - t) % 4 == 0) {
            f.sound("block.note_block.hat", x, 0.5f, z, 2f, 1f + (16 - fire[w] + t) * 0.06f);
        }
        for (int d = 0; d < duds; d++) {
            float[] at = dead[w * 2 + d];
            pose(f, dud[d]).at(at[0], 0, at[1]).scale(pop, 1, pop);
        }
    }

    @Override
    public Coach coach(int t, Actor me) {
        int w = now(t);
        if (w < 0 || t < lit[w]) return Coach.NONE;
        return Coach.run(pad[w][0], pad[w][1], "Get on the lit pad!");
    }

    @Override
    public int immunityTicks() {
        return 18;
    }
}
