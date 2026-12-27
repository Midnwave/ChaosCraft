package com.blockforge.chaoscraft.modes.corruption.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;

/**
 * A broken blade of a clock hand sweeps round a post: jump it. Then it lags, freezes, and catches up
 * all at once, hitting every bit of floor it skipped. The skipped slice glows while it hangs.
 */
public class LagSpike extends Planned {
    private static final float HUB = 5.5f;
    private static final float LENGTH = 11;

    private Bone post;
    private Bone[] blades, slices;
    private int arms, freeze;
    private float[] angle;
    /** Ticks the blade is frozen: the tick it catches up, or 0. */
    private int[] catchUp;
    private float skip;

    @Override
    protected void build() {
        arms = Math.round(stage.option("arms"));
        int active = Math.round(stage.option("active-ticks"));
        int lags = Math.round(stage.option("lags"));
        freeze = Math.max(28, ticks(30));
        skip = (float) Math.toRadians(stage.option("skip-degrees"));
        float turn = 0.055f * stage.speed() * (stage.random.nextBoolean() ? 1 : -1);
        angle = new float[stage.warn() + active + 8];
        catchUp = new int[angle.length];
        int gap = Math.max(freeze + 20, (active - 40) / Math.max(1, lags));
        double mine = Math.atan2(stage.target.pos.x, stage.target.pos.z - HUB);
        // Starts a little short of the player, so the first pass comes early
        float a = (float) mine - Math.signum(turn) * 1.3f;
        int held = 0, until = 0, done = 0, next = stage.warn() + 36;
        for (int t = 0; t < angle.length; t++) {
            if (t == next && done < lags && t + freeze < stage.warn() + active) {
                until = t + freeze;
                held = freeze;
                done++;
                next = t + gap + stage.random.nextInt(12);
            }
            if (held > 0) {
                catchUp[t] = until;
                held--;
            } else {
                if (t > 0 && catchUp[t - 1] > 0) a += Math.signum(turn) * skip;
                if (t >= stage.warn() - 16) a += turn;
            }
            angle[t] = a;
        }
        for (int t = stage.warn(); t < stage.warn() + active; t++) {
            for (int k = 0; k < arms; k++) {
                float b = angle[t] + (float) (2 * Math.PI * k / arms);
                if (catchUp[t] == 0) {
                    plan(t, 1, new Hit.Lane(sin(b) * 1.5f, HUB + cos(b) * 1.5f, sin(b) * LENGTH,
                            HUB + cos(b) * LENGTH, 0.5f, 0, 0.65f));
                } else if (t == catchUp[t] - 1) {
                    float end = b + Math.signum(turn) * skip;
                    plan(t + 1, 2, new Hit.Sector(0, HUB, 0, LENGTH, Math.min(b, end), Math.max(b, end), 0, 2.4f));
                }
            }
        }
        post = bone();
        for (int i = 0; i < 4; i++) {
            post.add(Glitch.box(i % 2 == 0 ? "purpur_pillar" : "crying_obsidian", 0, 0.6f + i * 1.1f, 0,
                    1.4f - i * 0.2f, 1.1f, 1.4f - i * 0.2f).rotY(i * 0.5));
        }
        post.add(Glitch.box("sea_lantern", 0, 5.2f, 0, 0.6f, 0.6f, 0.6f).rotY(0.78).rotX(0.6));
        blades = new Bone[arms];
        slices = new Bone[arms];
        for (int k = 0; k < arms; k++) {
            blades[k] = bone();
            for (int i = 0; i < 10; i++) {
                float z = 1.6f + i * 0.95f;
                blades[k].add(Glitch.box(i % 3 == 0 ? "magenta_concrete" : i % 3 == 1 ? "black_concrete"
                        : "purple_concrete", (i % 4 == 2 ? 0.1f : 0), 0.3f + (i % 4 == 1 ? 0.06f : 0), z,
                        0.34f, 0.5f, 0.92f));
                if (i % 2 == 0) blades[k].add(Glitch.box("end_rod", 0, 0.62f, z, 0.6f, 0.6f, 0.6f).rotX(Math.PI / 2));
            }
            // The slice it is about to skip, drawn from 0 toward positive angles
            slices[k] = bone();
            float spread = skip;
            for (int i = 0; i <= 6; i++) {
                double b = spread * i / 6;
                slices[k].add(Glitch.box("purple_stained_glass", sin(b) * 6, 0.07f, cos(b) * 6, 0.18f, 0.08f, 9.4f)
                        .rotY(b));
            }
        }
        yard(Fence.ring(0, HUB, 3.2f, 10.5f));
    }

    @Override
    public int duration() {
        return angle.length;
    }

    @Override
    protected void paint(int t, Frame f) {
        int i = Math.min(angle.length - 1, t);
        boolean frozen = catchUp[i] > 0;
        float rise = smooth(t / 18f);
        Glitch.pose(f, post).at(0, -6 * (1 - rise), HUB).rotY(frozen ? 0 : angle[i]);
        float way = Math.signum(angle[angle.length - 1] - angle[0]);
        // The tick it last caught up, so the skipped slice can flash while it hurts
        int jumped = -1;
        for (int j = i; j > Math.max(0, i - 3); j--) {
            if (catchUp[j] == 0 && catchUp[j - 1] == j) jumped = j;
        }
        for (int k = 0; k < arms; k++) {
            float a = angle[i] + (float) (2 * Math.PI * k / arms);
            Frame.State blade = Glitch.pose(f, blades[k]).at(0, 0, HUB).rotY(a).scale(1, 1, rise);
            if (frozen && t % 4 < 2) blade.hide();
            if (frozen) {
                Glitch.pose(f, slices[k]).at(0, 0, HUB).rotY(way > 0 ? a : a - skip);
            } else if (jumped > 0) {
                float old = angle[jumped - 1] + (float) (2 * Math.PI * k / arms);
                Glitch.pose(f, slices[k]).at(0, 0.5f, HUB).rotY(way > 0 ? old : old - skip).scale(1, 6, 1);
            } else {
                f.bone(slices[k]).hide();
            }
            if (t > 0 && i == t && catchUp[t - 1] == t) {
                double mid = a - way * skip / 2;
                f.particle("REVERSE_PORTAL", sin(mid) * 6, 1, HUB + cos(mid) * 6, 80, 2.5f);
                f.particle("SONIC_BOOM", sin(mid) * 6, 1, HUB + cos(mid) * 6, 1, 0);
            }
        }
        if (t > 0 && i == t && catchUp[t - 1] == t) {
            f.sound("entity.enderman.teleport", 0, 1, HUB, 3f, 0.5f);
            f.sound("item.mace.smash_ground_heavy", 0, 1, HUB, 3f, 0.6f);
        }
        if (frozen && (t == 0 || catchUp[i - 1] == 0)) {
            f.sound("block.sculk_sensor.clicking", 0, 2, HUB, 3f, 0.5f);
            f.notice("LAG...", Glitch.MAGENTA);
        }
        if (frozen && t % 6 == 0) f.sound("block.note_block.hat", 0, 2, HUB, 2f, 1.8f);
        if (!frozen && t % 10 == 0) f.sound("block.beacon.ambient", 0, 1, HUB, 2f, 1.9f);
    }

    @Override
    public int immunityTicks() {
        return 10;
    }
}
