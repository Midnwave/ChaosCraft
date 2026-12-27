package com.blockforge.chaoscraft.modes.corruption.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;

/**
 * Four great eyes ring you. Some part their lids, and meeting an open one burns: turn your view to
 * the one that stays shut. While you look away, the floor bursts where you stand.
 */
public class Watchers extends Planned {
    private static final float AWAY = 9;

    private final Bone[] eyes = new Bone[4];
    private final Bone[] upper = new Bone[4];
    private final Bone[] lower = new Bone[4];
    private Bone mark;
    private int rounds, open;
    private boolean[][] opened;
    private final float[] grab = new float[2];

    @Override
    protected void build() {
        rounds = Math.round(stage.option("rounds"));
        open = Math.round(stage.option("open-ticks"));
        float r = 1.1f * stage.size();
        opened = new boolean[rounds][4];
        for (int i = 0; i < 4; i++) {
            eyes[i] = bone();
            Glitch.eye(eyes[i], "magenta_concrete", r);
            eyes[i].add(Glitch.box("obsidian", 0, -r * 2.1f, -0.2f, 0.4f, r * 2.2f, 0.4f));
            upper[i] = bone().add(Glitch.box("purpur_block", 0, r * 0.55f, r * 1.18f, r * 2.3f, r * 1.1f, 0.18f));
            lower[i] = bone().add(Glitch.box("purpur_block", 0, -r * 0.55f, r * 1.18f, r * 2.3f, r * 1.1f, 0.18f));
        }
        for (int n = 0; n < rounds; n++) {
            int many = n == 0 ? 1 : Math.min(3, 1 + n * 3 / rounds + stage.random.nextInt(2));
            // The first is the one you start out looking at
            if (n == 0) opened[n][0] = true;
            for (int k = n == 0 ? 1 : 0; k < many; ) {
                int e = stage.random.nextInt(4);
                if (!opened[n][e]) {
                    opened[n][e] = true;
                    k++;
                }
            }
            for (int e = 0; e < 4; e++) {
                if (!opened[n][e]) continue;
                float[] at = place(e);
                plan(glare(n), open, new Hit.Stare(at[0], at[1], 0, 0, 11));
            }
        }
        mark = bone();
        Glitch.hoop(mark, "purple_concrete", 1.8f * stage.size(), 14, 0.16f, 0.07f);
        yard(Fence.circle(0, 0, 6));
    }

    private float[] place(int eye) {
        double a = Math.PI / 2 * eye;
        return new float[]{sin(a) * AWAY, cos(a) * AWAY};
    }

    private int period() {
        return stage.warn() + open + 14;
    }

    private int glare(int n) {
        return 4 + stage.warn() + n * period();
    }

    @Override
    public int duration() {
        return glare(rounds - 1) + open + 16;
    }

    @Override
    protected void paint(int t, Frame f) {
        int since = t - 4;
        boolean on = since >= 0 && since / period() < rounds;
        int n = on ? since / period() : rounds - 1;
        int into = on ? since % period() : period();
        int warn = stage.warn();
        if (on && into == 0) {
            grab[0] = stage.target.pos.x;
            grab[1] = stage.target.pos.z;
            plan(t + warn + 6, 3, new Hit.Circle(grab[0], grab[1], 1.8f * stage.size(), 0, 2.4f));
        }
        float rise = smooth(t / 16f);
        for (int e = 0; e < 4; e++) {
            float[] at = place(e);
            float yaw = (float) Math.atan2(-at[0], -at[1]);
            float y = 3 - 6 * (1 - rise);
            boolean will = on && opened[n][e];
            float part = !will ? 0 : into < warn ? 0.12f * smooth(into / 10f) + (into > warn - 8 && into % 2 == 0 ? 0.1f : 0)
                    : into < warn + open ? 1 : 1 - smooth((into - warn - open) / 5f);
            Glitch.pose(f, eyes[e]).at(at[0], y, at[1]).rotY(yaw);
            float r = 1.1f * stage.size();
            Glitch.pose(f, upper[e]).at(at[0], y + part * r * 1.15f, at[1]).rotY(yaw).scale(1, 1 - part * 0.7f, 1);
            Glitch.pose(f, lower[e]).at(at[0], y - part * r * 1.15f, at[1]).rotY(yaw).scale(1, 1 - part * 0.7f, 1);
            if (will && into < warn + open && t % 4 == 0) {
                f.dust(into < warn ? Glitch.PURPLE : Glitch.RED, at[0], y + 1.8f, at[1], 6, 0.4f, 1.6f);
            }
            if (will && into == 2) f.sound("entity.enderman.stare", at[0], 3, at[1], 2.5f, 0.6f);
            if (will && into == warn) f.particle("SONIC_BOOM", at[0] * 0.8f, 3, at[1] * 0.8f, 1, 0);
        }
        if (on && into < warn + 9) Glitch.pose(f, mark).at(grab[0], into >= warn + 6 ? 0.5f : 0, grab[1]).rotY(t * 0.1);
        else f.bone(mark).hide();
        if (on && into == warn) f.sound("entity.warden.sonic_boom", 0, 2, 0, 1.5f, 1.7f);
        if (on && into == warn + 6) Glitch.burst(f, grab[0], 0.6f, grab[1], 1);
    }

    @Override
    public int immunityTicks() {
        return 14;
    }

    @Override
    public Coach coach(int t, Actor me) {
        Coach move = super.coach(t, me);
        double best = 0;
        double bestAway = -1;
        boolean watched = false;
        java.util.List<Hit.Stare> stares = new java.util.ArrayList<>();
        for (int k = 0; k < 8; k++) {
            for (Hit hit : at(t + k)) {
                if (hit instanceof Hit.Stare stare) stares.add(stare);
            }
        }
        for (int i = 0; i < 24; i++) {
            double a = Math.PI * 2 * i / 24;
            double away = Math.PI;
            for (Hit.Stare stare : stares) {
                watched = true;
                away = Math.min(away, Math.abs(wrap(a - Math.atan2(stare.atX() - me.pos.x, stare.atZ() - me.pos.z))));
            }
            if (away > bestAway) {
                bestAway = away;
                best = a;
            }
        }
        if (!watched) return move;
        return move.lookingAt(me.pos.x + sin(best) * 4, me.pos.z + cos(best) * 4).saying("Look at the shut eye!");
    }
}
