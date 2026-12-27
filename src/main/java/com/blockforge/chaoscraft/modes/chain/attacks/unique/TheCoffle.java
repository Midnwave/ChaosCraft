package com.blockforge.chaoscraft.modes.chain.attacks.unique;

import com.blockforge.chaoscraft.api.rig.*;

/**
 * You are shackled into a file of marching prisoners. Keep to your place between them or the chain yanks
 * you off your feet, hopping the overseer's low lash and ducking the high one without falling behind.
 */
public class TheCoffle extends DodgeScript {
    private static final float ROUND = 4.6f, PLACE = 1.35f;

    private final Convict[] file = new Convict[4];
    private final Bone[][] links = new Bone[4][];
    private Bone marks, overseer;
    private Bone[] lash;
    private int[] at;
    private boolean[] high;
    private int march, side;
    private float omega;
    private boolean strayed;

    @Override
    protected void build() {
        int lashes = Math.round(stage.option("lashes"));
        // A short march is stretched so that every crack of the lash fits inside it
        march = Math.max(Math.round(stage.option("march-ticks")), 60 + lashes * 30);
        side = stage.random.nextBoolean() ? 1 : -1;
        omega = Math.min(0.13f, 0.1f * stage.speed()) / ROUND;
        at = new int[lashes];
        high = new boolean[lashes];
        for (int i = 0; i < lashes; i++) {
            at[i] = stage.warn() + 44 + i * Math.max(30, (march - 60) / lashes);
            high[i] = stage.random.nextBoolean();
        }
        for (int i = 0; i < file.length; i++) {
            file[i] = new Convict(this::bone, "black_concrete");
            links[i] = Irons.rope(this::bone, 4, 0.14f);
        }
        marks = bone();
        for (int s = -1; s <= 1; s += 2) Irons.box(marks, "lime_concrete", s * 0.22f, 0.04f, 0, 0.24f, 0.05f, 0.56f);
        Irons.ring(marks, "lime_concrete", PLACE, 20, 0.08f, 0.04f, 0.04f);
        overseer = bone();
        Irons.warder(overseer, 1.1f);
        lash = Irons.rope(this::bone, 14, 0.22f);
    }

    @Override
    public int duration() {
        return stage.warn() + march + 14;
    }

    /** Where a place in the file is at a tick: it starts under your feet and winds away. */
    private float[] place(int t) {
        float u = omega * (t - stage.warn());
        double a = -Math.PI / 2 + u;
        float r = ROUND + 0.8f * sin(u * 3);
        return new float[]{side * (ROUND + sin(a) * r), cos(a) * r};
    }

    private int mine(int t) {
        return Math.max(stage.warn(), t);
    }

    @Override
    protected void frame(int t, Frame f) {
        float rise = smooth(t / (stage.warn() * 0.8f));
        int gap = Math.max(10, Math.round(1.8f / (omega * ROUND)));
        int[] ahead = {gap * 2, gap, -gap, -gap * 2};
        float[] here = place(mine(t));
        for (int i = 0; i < file.length; i++) {
            int when = mine(t) + ahead[i];
            float[] p = place(when), q = place(when + 3);
            float yaw = (float) Math.atan2(q[0] - p[0], q[1] - p[1]);
            float y = -2.4f * (1 - rise);
            file[i].pose(f, p[0], y, p[1], yaw, t >= stage.warn() ? sin(t * 0.45 + i) : 0);
            float[] next = i == 1 ? here : i < 3 ? place(mine(t) + ahead[i + 1]) : place(mine(t) + ahead[i] - gap);
            Irons.stretch(f, links[i], p[0], y + 0.9f, p[1], next[0], y + 0.9f, next[1]);
        }
        f.bone(marks).at(here[0], 0.01f, here[1]).rotY(side * (omega * (mine(t) - stage.warn())));

        double watch = side * (omega * (t - stage.warn()) * 0.8 - 1.9);
        float ox = side * ROUND + sin(watch) * 8, oz = cos(watch) * 8;
        f.bone(overseer).at(ox, -3.6f * (1 - rise), oz).rotY(Math.atan2(here[0] - ox, here[1] - oz));

        boolean swung = false;
        for (int i = 0; i < at.length; i++) {
            int left = at[i] - t;
            float[] p = place(at[i]);
            float height = high[i] ? 1.95f : 0.22f;
            if (left > 0 && left <= 26) {
                // Raised high for a duck, trailed along the floor for a hop
                int colour = high[i] ? 0xC060FF : 0xFF9A20;
                if (t % 3 == 0) {
                    for (int k = 0; k < 16; k++) {
                        double a = Math.PI * 2 * k / 16;
                        f.dust(colour, p[0] + sin(a) * 2.2f, height, p[1] + cos(a) * 2.2f, 1, 0, 1.4f);
                    }
                }
                if (left == 24) f.sound(high[i] ? "block.note_block.pling" : "block.note_block.bass", ox, 2, oz, 4f, high[i] ? 1.6f : 0.7f);
            }
            if (left <= 8 && left > -5) {
                float u = (8 - left) / 12f;
                float dx = p[0] - ox, dz = p[1] - oz;
                float far = Math.max(0.1f, (float) Math.hypot(dx, dz));
                float wide = (u - 0.6f) * 6;
                Irons.stretch(f, lash, ox, 2.3f, oz, p[0] + dx / far * 1.6f - dz / far * wide, height,
                        p[1] + dz / far * 1.6f + dx / far * wide);
                swung = true;
            }
            if (left <= 0 && left > -3) {
                f.hit(new Hit.Circle(p[0], p[1], 2.2f, high[i] ? 1.55f : 0, high[i] ? 2.4f : 0.45f));
            }
            if (left == 0) {
                f.sound("entity.player.attack.sweep", p[0], 1, p[1], 3f, 0.6f);
                f.particle("SWEEP_ATTACK", p[0], height, p[1], 6, 1.2f);
            }
        }
        if (!swung) Irons.hide(f, lash);

        // A couple of seconds at least to find your place, however short the warning
        if (t >= Math.max(40, stage.warn() + 14) && t < stage.warn() + march) {
            if (stage.target.distanceXZ(here[0], here[1]) > PLACE) {
                Irons.catchOut(f, stage.target);
                strayed = true;
                if (t % 6 == 0) f.sound("block.chain.break", here[0], 1, here[1], 3f, 0.6f);
            }
        }
        if (t == stage.warn()) f.notice("March! Keep your place.", 0xFFD84A);
        if (t == stage.warn() + march) {
            f.sound("block.note_block.chime", here[0], 2, here[1], 3f, 1.2f);
            if (!strayed) stage.release(stage.target);
        }
        if (t >= stage.warn() && t % 11 == 0) f.sound("block.chain.step", here[0], 0.5f, here[1], 2f, 0.7f);
    }

    @Override
    public Coach coach(int t, Actor me) {
        if (t >= stage.warn() + march) return Coach.NONE;
        // A shade ahead of the mark, so a duck does not leave you behind
        float[] p = place(mine(t) + 6);
        Coach go = Coach.go(p[0], p[1], "Keep your place");
        for (int i = 0; i < at.length; i++) {
            int left = at[i] - t;
            if (high[i] && left <= 3 && left >= -3) return go.andSneak();
            if (!high[i] && left <= 2 && left >= 0) return go.andJump();
        }
        return go;
    }
}
