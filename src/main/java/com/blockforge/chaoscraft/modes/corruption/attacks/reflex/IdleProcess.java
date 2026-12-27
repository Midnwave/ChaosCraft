package com.blockforge.chaoscraft.modes.corruption.attacks.reflex;

import com.blockforge.chaoscraft.api.rig.*;

/**
 * Something tall and badly loaded circles you and strikes whenever you are not looking at it. It blinks
 * to new places, and all the while the floor under you keeps bursting, so move without looking away.
 */
public class IdleProcess extends Quick {
    private static final float AWAY = 6.5f;

    private int blinks, phase, every;
    private float orbit;
    private float[] from, dir;
    private final float[][] spot = new float[40][];
    private Bone body, arms;
    private Bone[] mark;

    @Override
    protected void build() {
        blinks = Math.round(stage.option("blinks"));
        every = Math.max(22, ticks(stage.option("spike-ticks")));
        orbit = stage.option("orbit-speed") * Math.min(1.3f, stage.speed());
        phase = Math.max(36, ticks(50));
        from = new float[blinks];
        dir = new float[blinks];
        for (int i = 0; i < blinks; i++) {
            dir[i] = stage.random.nextBoolean() ? 1 : -1;
            // It starts behind you, and never blinks to anywhere near where it just was
            from[i] = i == 0 ? (float) Math.PI
                    : bearing(i - 1, phase) + (1.9f + stage.random.nextFloat() * 1.2f) * (stage.random.nextBoolean() ? 1 : -1);
            for (int t = 12; t < phase; t++) {
                float[] at = off(0, 0, bearing(i, t), AWAY);
                plan(begins(i) + t, 1, new Hit.Unseen(at[0], at[1], 0, 0, 12));
            }
        }
        body = bone();
        for (int side = -1; side <= 1; side += 2) {
            body.add(box("black_concrete", side * 0.28f, 0.8f, 0, 0.26f, 1.6f, 0.26f));
            body.add(box("black_concrete", side * 0.34f, 0.08f, 0.14f, 0.34f, 0.16f, 0.55f));
        }
        for (int i = 0; i < 8; i++) {
            int a = i & 1, b = i >> 1 & 1, c = i >> 2 & 1;
            body.add(box((a + b + c) % 2 == 0 ? "magenta_concrete" : "black_concrete", (a - 0.5f) * 0.46f,
                    1.95f + b * 0.6f, (c - 0.5f) * 0.24f, 0.46f, 0.6f, 0.24f));
        }
        body.add(box("white_concrete", 0, 3.35f, 0, 0.75f, 0.75f, 0.7f).rotZ(0.14));
        body.add(box("black_concrete", 0.06f, 3.4f, 0.37f, 0.5f, 0.16f, 0.06f).rotZ(0.14));
        body.add(box("redstone_block", 0.1f, 3.4f, 0.4f, 0.12f, 0.12f, 0.04f));
        arms = bone();
        for (int side = -1; side <= 1; side += 2) {
            arms.add(beam("black_concrete", side * 0.55f, 2.7f, 0, side * 1.0f, 1.6f, 0.15f, 0.2f));
            arms.add(beam("black_concrete", side * 1.0f, 1.6f, 0.15f, side * 0.95f, 0.55f, 0.5f, 0.17f));
            for (int k = -1; k <= 1; k++) {
                arms.add(beam("end_rod", side * 0.95f, 0.6f, 0.5f, side * 0.95f + k * 0.18f, 0.1f, 0.8f, 0.22f));
            }
        }
        mark = new Bone[2];
        for (int i = 0; i < 2; i++) {
            mark[i] = bone();
            for (int k = 0; k < 7; k++) {
                float a = TAU * k / 7;
                float r = k == 0 ? 0 : 0.8f;
                mark[i].add(box(k % 2 == 0 ? "sculk" : "crying_obsidian", sin(a) * r, 0.1f, cos(a) * r, 0.26f, 0.2f, 0.26f)
                        .rotY(k).rotZ(0.2));
            }
        }
        yard(Fence.circle(0, 0, 5));
    }

    private int begins(int i) {
        return stage.warn() - 12 + i * phase;
    }

    private float bearing(int i, int into) {
        return from[i] + dir[i] * orbit * into;
    }

    @Override
    public int duration() {
        return begins(blinks) + 16;
    }

    @Override
    protected void paint(int t, Frame f) {
        int since = t - begins(0);
        int i = Math.max(0, Math.min(blinks - 1, since / phase));
        int into = Math.max(0, Math.min(phase - 1, since - i * phase));
        float a = bearing(i, into);
        boolean watched = stage.target.looksAt(sin(a) * AWAY, cos(a) * AWAY, HitMath.SEEN_ANGLE);
        // Unwatched, it creeps in and twitches
        float far = watched || into < 12 ? AWAY : AWAY - 0.6f - (t % 3) * 0.2f;
        float[] at = off(0, 0, a, far);
        float face = towards(at[0], at[1], 0, 0);
        float s = stage.size() * smooth(t / 12f);
        pose(f, body).at(at[0], 0, at[1]).rotY(face).scale(s);
        pose(f, arms).at(at[0], watched ? 0 : 0.35f, at[1]).rotY(face).scale(s);
        if (t >= begins(0) && into == 0 && since < blinks * phase) {
            f.sound("entity.enderman.teleport", at[0], 2, at[1], 2.5f, 0.5f);
            f.particle("REVERSE_PORTAL", at[0], 1.8f, at[1], 40, 0.8f);
        }
        if (t % 16 == 0) f.sound("entity.warden.heartbeat", at[0], 2, at[1], 2.5f, watched ? 0.8f : 1.5f);
        if (t % 6 == 0) f.particle("SQUID_INK", at[0], 1, at[1], 3, 0.4f);

        float radius = 1.5f * stage.size();
        for (Bone bone : mark) f.bone(bone).hide();
        int first = stage.warn() + 6;
        int last = begins(blinks) - notice() - 6;
        if (t >= first && t <= last && (t - first) % every == 0) {
            int n = (t - first) / every;
            spot[n % spot.length] = new float[]{px(), pz(), t + notice()};
            plan(t + notice(), 4, new Hit.Circle(px(), pz(), radius, 0, FULL));
        }
        for (int n = 0; n < spot.length; n++) {
            if (spot[n] == null || t >= spot[n][2] + 6) continue;
            boolean up = t >= spot[n][2];
            pose(f, mark[n % 2]).at(spot[n][0], 0, spot[n][1]).scale(stage.size(), up ? 9 : 1, stage.size());
            if (t == (int) spot[n][2]) {
                f.sound("block.sculk_shrieker.shriek", spot[n][0], 0.5f, spot[n][1], 0.7f, 1.6f);
                f.particle("SCULK_SOUL", spot[n][0], 0.8f, spot[n][1], 15, 0.6f);
            }
        }
    }

    @Override
    public Coach coach(int t, Actor me) {
        Coach coach = super.coach(t, me);
        // Eyes on where it is, not on where it is about to be
        for (Hit hit : at(t)) {
            if (hit instanceof Hit.Unseen zone) return coach.lookingAt(zone.atX(), zone.atZ());
        }
        return coach;
    }

    @Override
    public int immunityTicks() {
        return 18;
    }
}
