package com.blockforge.chaoscraft.modes.corruption.attacks.reflex;

import com.blockforge.chaoscraft.api.rig.*;

/**
 * Four antennae ring you. One chirps and lights up: be facing it when its ping lands. They come faster
 * and faster, and every third one also bursts the floor you were on.
 */
public class Pingback extends Quick {
    private static final float AWAY = 7.5f;

    private int pings, chirp;
    private int[] when, source;
    private final float[][] burst = new float[24][];
    private Bone masts;
    private Bone[] lamps, mark;

    @Override
    protected void build() {
        pings = Math.round(stage.option("pings"));
        chirp = Math.round(stage.option("chirp-ticks"));
        float fastest = stage.option("fastest-ticks");
        when = new int[pings];
        source = new int[pings];
        int at = stage.warn() + 12;
        for (int i = 0; i < pings; i++) {
            when[i] = at;
            // The first comes from behind
            source[i] = i == 0 ? 2 : (source[i - 1] + 1 + stage.random.nextInt(3)) % 4;
            float[] mast = place(source[i]);
            plan(at, 5, new Hit.Unseen(mast[0], mast[1], 0, 0, 12));
            at += Math.max(14, Math.round(lerp(34, fastest, i / (float) Math.max(1, pings - 1)) / stage.speed()));
        }
        masts = bone();
        for (int m = 0; m < 4; m++) {
            float[] p = place(m);
            float a = (float) (Math.PI / 2 * m);
            masts.add(box("polished_blackstone", p[0], 0.4f, p[1], 1.3f, 0.8f, 1.3f).rotY(a));
            masts.add(box("iron_chain[axis=y]", p[0], 1.9f, p[1], 1.6f, 2.2f, 1.6f));
            masts.add(box("sculk", p[0], 1.9f, p[1], 0.3f, 2.2f, 0.3f));
            for (int k = -1; k <= 1; k++) {
                float sx = cos(a) * k * 0.65f, sz = -sin(a) * k * 0.65f;
                masts.add(box("cyan_stained_glass", p[0] + sx - sin(a) * Math.abs(k) * 0.3f, 3.3f,
                        p[1] + sz - cos(a) * Math.abs(k) * 0.3f, 0.7f, 1.4f, 0.18f).rotY(a));
            }
        }
        lamps = new Bone[4];
        for (int m = 0; m < 4; m++) {
            lamps[m] = make(box("sea_lantern", 0, 4.6f, 0, 0.9f, 0.9f, 0.9f).rotY(0.78).rotX(0.6),
                    box("cyan_concrete", 0, 4.6f, 0, 1.5f, 0.16f, 0.16f), box("cyan_concrete", 0, 4.6f, 0, 0.16f, 1.5f, 0.16f));
        }
        mark = makeMany(1, box("purple_concrete", 0, 0.06f, 0, 1.6f, 0.08f, 1.6f),
                box("magenta_concrete", 0, 0.09f, 0, 0.9f, 0.08f, 0.9f).rotY(0.78));
        yard(Fence.circle(0, 0, 5));
    }

    private float[] place(int mast) {
        return off(0, 0, Math.PI / 2 * mast, AWAY);
    }

    @Override
    public int duration() {
        return when[pings - 1] + 18;
    }

    @Override
    protected void paint(int t, Frame f) {
        float rise = smooth(t / 14f);
        pose(f, masts).at(0, -5 * (1 - rise), 0);
        for (Bone lamp : lamps) f.bone(lamp).hide();
        hide(f, mark);
        for (int i = 0; i < pings; i++) {
            float[] mast = place(source[i]);
            int lock = Math.max(1, when[i] - notice());
            if (i % 3 == 2 && t == lock) {
                burst[i] = new float[]{px(), pz()};
                plan(when[i], 4, new Hit.Circle(px(), pz(), 1.5f * stage.size(), 0, FULL));
            }
            if (burst[i] != null && t < when[i] + 6) {
                pose(f, mark[0]).at(burst[i][0], 0, burst[i][1]).scale(stage.size() * 1.6f, t >= when[i] ? 9 : 1,
                        stage.size() * 1.6f);
                if (t == when[i]) f.particle("REVERSE_PORTAL", burst[i][0], 0.8f, burst[i][1], 30, 0.6f);
            }
            if (t >= when[i] - chirp && t < when[i] + 5) {
                if (t % 4 < 3) pose(f, lamps[source[i]]).at(mast[0], 0, mast[1]);
                f.prop("ping" + source[i], "end_crystal", mast[0], 4.4f, mast[1], 0, 0.8f);
                if ((t - when[i] + chirp) % 5 == 0) {
                    f.sound("block.note_block.bell", mast[0], 3, mast[1], 2.5f, 1f + (t - when[i] + chirp) * 0.05f);
                }
            }
            if (t == when[i]) {
                f.sound("block.note_block.pling", mast[0], 3, mast[1], 2.5f, 2f);
                f.sound("entity.warden.sonic_boom", mast[0], 3, mast[1], 0.7f, 2f);
                for (int k = 1; k < 7; k++) {
                    float u = k / 7f;
                    f.particle("END_ROD", lerp(mast[0], px(), u), lerp(4.4f, 1.4f, u), lerp(mast[1], pz(), u), 1, 0.05f);
                }
            }
        }
    }

    @Override
    public int immunityTicks() {
        return 10;
    }
}
