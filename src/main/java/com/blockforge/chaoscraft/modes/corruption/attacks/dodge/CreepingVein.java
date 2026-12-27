package com.blockforge.chaoscraft.modes.corruption.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;

/**
 * Sculk veins crawl in from the edge, hunting you a joint at a time. Each joint bursts a moment after
 * it grows, so keep walking, lead them round and never turn back into fresh growth.
 */
public class CreepingVein extends Planned {
    private static final float YARD = 8.5f;
    private static final float STEP = 1.3f;

    private Bone[][] joints;
    private Bone[] heads;
    private int veins, waves, length, every;
    private float[][][] spots;
    private int[][] grown;
    private final float[] heading = new float[4];
    private final float[][] tip = new float[4][2];

    @Override
    protected void build() {
        veins = Math.round(stage.option("veins"));
        waves = Math.round(stage.option("waves"));
        length = Math.round(stage.option("length"));
        every = Math.max(4, ticks(7));
        joints = new Bone[veins][length];
        heads = new Bone[veins];
        spots = new float[veins][length][2];
        grown = new int[veins][length];
        float size = stage.size();
        for (int v = 0; v < veins; v++) {
            for (int i = 0; i < length; i++) {
                Bone b = bone();
                b.add(Glitch.box("sculk", 0, 0.12f, 0, 0.9f * size, 0.24f, STEP * 1.2f));
                b.add(Glitch.box("sculk_catalyst", (i % 2 == 0 ? 0.3f : -0.3f) * size, 0.28f, 0,
                        0.45f, 0.45f, 0.45f).rotY(0.6 + i));
                b.add(Glitch.box("purple_concrete", 0, 0.26f, 0, 0.16f, 0.08f, STEP));
                b.add(Glitch.box("sculk", (i % 2 == 0 ? -0.65f : 0.65f) * size, 0.08f, 0.2f, 0.7f, 0.14f, 0.2f)
                        .rotY(i % 2 == 0 ? -0.6 : 0.6));
                joints[v][i] = b;
            }
            heads[v] = bone();
            heads[v].add(Glitch.box("sculk_shrieker", 0, 0.45f, 0, 0.9f, 0.8f, 0.9f));
            for (int k = -1; k <= 1; k += 2) {
                heads[v].add(Glitch.box("crying_obsidian", k * 0.4f, 0.55f, 0.6f, 0.18f, 0.18f, 0.9f).rotY(-k * 0.35));
            }
        }
        yard(Fence.circle(0, 0, YARD));
    }

    private int delay() {
        return Math.max(Math.max(26, lead() + 2), stage.warn() - 3);
    }

    private int waveLength() {
        // Long enough for the last vein's last joint to burst before the next wave
        return length * every + delay() + (veins - 1) * ticks(9) + 8;
    }

    @Override
    public int duration() {
        return 4 + waves * waveLength() + 8;
    }

    @Override
    protected void paint(int t, Frame f) {
        int since = t - 4;
        int wave = since < 0 ? -1 : since / waveLength();
        int into = since < 0 ? -1 : since % waveLength();
        if (wave >= 0 && wave < waves && into == 0) spawn(f);
        for (int v = 0; v < veins; v++) {
            boolean running = wave >= 0 && wave < waves;
            // The veins take turns, so their joints do not all burst at once
            int own = into - v * ticks(9);
            if (running && own >= 0 && own % every == 0 && own / every < length) creep(t, v, own / every, f);
            for (int i = 0; i < length; i++) {
                if (!running || own < i * every) {
                    f.bone(joints[v][i]).hide();
                    continue;
                }
                float[] spot = spots[v][i];
                int bursts = grown[v][i] + delay();
                float out = smooth((t - grown[v][i]) / 5f);
                float swell = t > bursts - 8 && t < bursts ? 1 + 0.12f * sin(t * 1.9) : 1;
                float y = t >= bursts && t < bursts + 6 ? 0.5f : t >= bursts + 6 ? -0.12f : 0;
                float ahead = i == 0 ? 0 : (float) Math.atan2(spot[0] - spots[v][i - 1][0], spot[1] - spots[v][i - 1][1]);
                Glitch.pose(f, joints[v][i]).at(spot[0], y, spot[1]).rotY(ahead).scale(swell, swell, out);
                if (t == bursts) {
                    f.particle("SCULK_SOUL", spot[0], 0.8f, spot[1], 8, 0.4f);
                    f.particle("REVERSE_PORTAL", spot[0], 0.8f, spot[1], 14, 0.5f);
                    f.sound("block.sculk_catalyst.bloom", spot[0], 0.5f, spot[1], 1.4f, 0.7f);
                }
            }
            if (running && own >= 0 && own < length * every) {
                Glitch.pose(f, heads[v]).at(tip[v][0], 0, tip[v][1]).rotY(heading[v]).scale(1 + 0.1f * sin(t * 0.7));
            } else {
                f.bone(heads[v]).hide();
            }
        }
    }

    private void spawn(Frame f) {
        double turn = stage.random.nextDouble() * Math.PI * 2;
        for (int v = 0; v < veins; v++) {
            double a = turn + 2 * Math.PI * v / veins;
            tip[v][0] = sin(a) * YARD;
            tip[v][1] = cos(a) * YARD;
            heading[v] = (float) Math.atan2(stage.target.pos.x - tip[v][0], stage.target.pos.z - tip[v][1]);
        }
        f.sound("entity.warden.emerge", 0, 1, 0, 2f, 1.3f);
    }

    private void creep(int t, int v, int i, Frame f) {
        float dx = stage.target.pos.x - tip[v][0], dz = stage.target.pos.z - tip[v][1];
        float wanted = (float) Math.atan2(dx, dz);
        float turn = Math.max(-0.45f, Math.min(0.45f, wrap(wanted - heading[v])));
        heading[v] = wrap(heading[v] + turn + (stage.random.nextFloat() - 0.5f) * 0.3f);
        float step = Math.min(STEP, Math.max(0.5f, (float) Math.hypot(dx, dz)));
        tip[v][0] += sin(heading[v]) * step;
        tip[v][1] += cos(heading[v]) * step;
        float d = (float) Math.hypot(tip[v][0], tip[v][1]);
        if (d > YARD) {
            tip[v][0] *= YARD / d;
            tip[v][1] *= YARD / d;
        }
        spots[v][i][0] = tip[v][0];
        spots[v][i][1] = tip[v][1];
        grown[v][i] = t;
        plan(t + delay(), 3, new Hit.Circle(tip[v][0], tip[v][1], 0.95f * stage.size(), 0, 2.2f));
        f.sound("block.sculk.spread", tip[v][0], 0.3f, tip[v][1], 1.6f, 0.6f);
    }
}
