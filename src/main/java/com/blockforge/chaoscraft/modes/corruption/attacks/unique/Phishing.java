package com.blockforge.chaoscraft.modes.corruption.attacks.unique;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.Arrays;

/**
 * "You have mail. Click the link to secure your account." Envelopes circle you, each with a seal, and only
 * one seal is exactly the server's. Compare all four squares before you punch; a fake bites.
 */
public class Phishing extends SysJob {
    private static final String[] INKS = {"red_concrete", "lime_concrete", "light_blue_concrete", "yellow_concrete"};
    private static final float ORBIT = 6.5f;
    private static final float SPIN = 0.018f;

    private int count, rounds, round, real;
    private int[] seal = new int[4];
    private int[][] fake;
    private float turn;
    private int dealtAt, struckAt = -100, bitten = -1;
    private float biteX, biteZ;
    private Actor biteBy;
    private Bone server;
    private Bone[] envelopes;
    private Bone[][] shown, stamps;

    @Override
    protected void make() {
        count = Math.round(stage.option("envelopes"));
        rounds = Math.round(stage.option("rounds"));
        turn = stage.random.nextFloat() * 6.283f;
        server = bone();
        Sys.rack(server, -1.6f, 0, "sea_lantern");
        Sys.rack(server, 1.6f, 0, "sea_lantern");
        server.add(Sys.box("iron_block", 0, 3.7f, 0, 2.2f, 2.2f, 0.3f));
        server.add(Sys.box("black_concrete", 0, 2.45f, 0, 0.3f, 0.4f, 0.3f));
        shown = new Bone[4][4];
        for (int c = 0; c < 4; c++) {
            for (int ink = 0; ink < 4; ink++) {
                shown[c][ink] = bone();
                float x = (c % 2 == 0 ? -0.45f : 0.45f), y = 3.7f + (c < 2 ? 0.45f : -0.45f);
                shown[c][ink].add(Sys.box(INKS[ink], x, y, 0, 0.8f, 0.8f, 0.42f));
            }
        }
        envelopes = new Bone[count];
        stamps = new Bone[count][16];
        for (int i = 0; i < count; i++) {
            envelopes[i] = bone();
            envelopes[i].add(Sys.box("white_concrete", 0, 1.5f, 0, 1.6f, 1.3f, 0.14f));
            envelopes[i].add(Sys.beam("light_gray_concrete", -0.78f, 2.12f, 0.09f, 0, 1.55f, 0.09f, 0.07f));
            envelopes[i].add(Sys.beam("light_gray_concrete", 0.78f, 2.12f, 0.09f, 0, 1.55f, 0.09f, 0.07f));
            for (int c = 0; c < 4; c++) {
                for (int ink = 0; ink < 4; ink++) {
                    Bone stamp = bone();
                    float x = c % 2 == 0 ? -0.24f : 0.24f, y = 1.5f + (c < 2 ? 0.24f : -0.24f);
                    stamp.add(Sys.box(INKS[ink], x, y, 0, 0.42f, 0.42f, 0.26f));
                    stamps[i][c * 4 + ink] = stamp;
                }
            }
        }
        deal();
        int every = Math.max(36, ticks(stage.option("spam-ticks")));
        for (int from = stage.warn() + 20; from < deadline(); from += every) {
            // Spam lands where mail usually sits, a ring at a time: alternately the middle and the orbit
            float r = (from / every) % 2 == 0 ? 3.4f : ORBIT;
            for (int k = 0; k < 6; k++) {
                double a = from * 0.37 + Sys.TAU * k / 6;
                plan(from, 4, new Hit.Circle(sin(a) * r, cos(a) * r, 1.3f * stage.size(), 0, Sys.ROOF));
            }
        }
    }

    private void deal() {
        for (int c = 0; c < 4; c++) seal[c] = stage.random.nextInt(4);
        real = stage.random.nextInt(count);
        fake = new int[count][];
        for (int i = 0; i < count; i++) {
            fake[i] = seal.clone();
            if (i == real) continue;
            // One or two squares off, and never the same forgery twice
            for (int tries = 0; tries < 40; tries++) {
                int[] copy = seal.clone();
                if (stage.random.nextBoolean()) {
                    int c = stage.random.nextInt(4);
                    copy[c] = (copy[c] + 1 + stage.random.nextInt(3)) % 4;
                } else {
                    int a = stage.random.nextInt(4), b = (a + 1 + stage.random.nextInt(3)) % 4;
                    copy[a] = (copy[a] + 1 + stage.random.nextInt(3)) % 4;
                    copy[b] = (copy[b] + 1 + stage.random.nextInt(3)) % 4;
                }
                boolean fresh = !Arrays.equals(copy, seal);
                for (int k = 0; k < i; k++) fresh &= !Arrays.equals(copy, fake[k]);
                if (fresh) {
                    fake[i] = copy;
                    break;
                }
            }
        }
    }

    private float[] envelope(int i, int t) {
        double a = turn + Sys.TAU * i / count + SPIN * stage.speed() * t;
        return new float[]{sin(a) * ORBIT, cos(a) * ORBIT};
    }

    @Override
    protected int window() {
        return 60 + rounds * 100;
    }

    @Override
    protected String task() {
        return "Punch the letter whose seal matches the server's in all four squares.";
    }

    @Override
    protected void work(int t, Frame f) {
        if (t < stage.warn() || t - dealtAt < 16) return;
        for (int i = 0; i < count; i++) {
            float[] p = envelope(i, t);
            f.target("mail" + i, p[0], 1.5f, p[1], 0.9f);
        }
    }

    @Override
    protected boolean done() {
        return round >= rounds;
    }

    @Override
    protected void look(int t, Frame f) {
        hazards(t, f);
        if (bitten >= 0) {
            f.affect("infection", 1, biteBy.pos.x, biteBy.pos.z, 0.5f);
            Sys.buzz(f, biteX, 1.5f, biteZ);
            f.sound("entity.evoker_fangs.attack", biteX, 1, biteZ, 3f, 0.8f);
            f.particle("LARGE_SMOKE", biteX, 1.5f, biteZ, 20, 0.6f);
            bitten = -1;
        }
        float grow = smooth(t / 14f);
        Sys.pose(f, server).at(0, -5 * (1 - grow), 0);
        for (int c = 0; c < 4; c++) {
            for (int ink = 0; ink < 4; ink++) {
                if (ink == seal[c]) Sys.pose(f, shown[c][ink]).at(0, -5 * (1 - grow), 0);
                else f.bone(shown[c][ink]).hide();
            }
        }
        boolean closing = t - dealtAt < 16 && dealtAt > 0;
        for (int i = 0; i < count; i++) {
            float[] p = envelope(i, t);
            float yaw = (float) Math.atan2(-p[0], -p[1]);
            float rise = closing ? smooth((t - dealtAt) / 16f) : grow;
            if (succeeded()) {
                f.bone(envelopes[i]).hide();
            } else {
                Sys.pose(f, envelopes[i]).at(p[0], -2 * (1 - rise), p[1]).rotY(yaw);
            }
            for (int c = 0; c < 4; c++) {
                for (int ink = 0; ink < 4; ink++) {
                    Bone stamp = stamps[i][c * 4 + ink];
                    if (succeeded() || ink != fake[i][c]) f.bone(stamp).hide();
                    else Sys.pose(f, stamp).at(p[0], -2 * (1 - rise), p[1]).rotY(yaw);
                }
            }
        }
    }

    @Override
    public void onStrike(String id, Actor by) {
        if (!id.startsWith("mail") || now - struckAt < 12) return;
        struckAt = now;
        int i = Integer.parseInt(id.substring(4));
        if (i == real) {
            round++;
            stage.release(by);
            dealtAt = now;
            if (round < rounds) deal();
        } else {
            float[] p = envelope(i, now);
            bitten = i;
            biteBy = by;
            biteX = p[0];
            biteZ = p[1];
        }
    }

    @Override
    protected Coach job(int t, Actor me) {
        if (round >= rounds || t - dealtAt < 16) return Coach.NONE;
        float[] p = envelope(real, t + 6);
        float[] at = envelope(real, t);
        Coach go = Coach.run(p[0] * 0.72f, p[1] * 0.72f, "That one").lookingAt(at[0], at[1]);
        return me.distanceXZ(at[0], at[1]) <= 3 ? go.striking("mail" + real) : go;
    }
}
