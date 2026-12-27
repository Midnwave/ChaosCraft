package com.blockforge.chaoscraft.modes.corruption.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;

/**
 * Respawn anchors drop around you, each charged one to four. A blast is as wide as its charge, so
 * count the lights and find the floor none of them reaches.
 */
public class AnchorOverload extends Planned {
    private static final float YARD = 8;

    private Bone[][] anchors;
    private Bone[][] pips;
    private Bone[] reach;
    private int count, rounds, fuse;
    private float[][] spot;
    private int[] charge;

    @Override
    protected void build() {
        count = Math.round(stage.option("anchors"));
        rounds = Math.round(stage.option("rounds"));
        fuse = Math.max(stage.warn() + 10, ticks(46));
        anchors = new Bone[count][5];
        pips = new Bone[count][4];
        reach = new Bone[count];
        spot = new float[count][2];
        charge = new int[count];
        for (int i = 0; i < count; i++) {
            for (int c = 1; c <= 4; c++) {
                anchors[i][c] = bone().add(Glitch.box("respawn_anchor[charges=" + c + "]", 0, 0.7f, 0, 1.4f, 1.4f, 1.4f));
                anchors[i][c].add(Glitch.box("crying_obsidian", 0, 0.1f, 0, 1.8f, 0.2f, 1.8f));
            }
            for (int c = 0; c < 4; c++) {
                pips[i][c] = bone().add(Glitch.box("glowstone", 0, 0, 0, 0.42f, 0.42f, 0.42f).glow(0xFFC830));
            }
            reach[i] = bone();
            Glitch.hoop(reach[i], "orange_stained_glass", 1, 20, 0.07f, 0.07f);
        }
        yard(Fence.circle(0, 0, YARD));
    }

    private float radius(int c) {
        return (0.8f + c * 1.0f) * stage.size();
    }

    private int period() {
        return fuse + 16;
    }

    @Override
    public int duration() {
        return 4 + rounds * period() + 6;
    }

    private boolean clear(float x, float z, float margin) {
        if (Math.hypot(x, z) > YARD - 0.4f) return false;
        for (int i = 0; i < count; i++) {
            if (Math.hypot(x - spot[i][0], z - spot[i][1]) < radius(charge[i]) + margin) return false;
        }
        return true;
    }

    /** A layout that catches you where you stand but leaves somewhere close to go. */
    private void layOut() {
        float px = stage.target.pos.x, pz = stage.target.pos.z;
        for (int attempt = 0; attempt < 80; attempt++) {
            for (int i = 0; i < count; i++) {
                double a = stage.random.nextDouble() * Math.PI * 2;
                float r = i == 0 ? 1.2f : 1.5f + stage.random.nextFloat() * (YARD - 2);
                float x = (i == 0 ? px : 0) + sin(a) * r, z = (i == 0 ? pz : 0) + cos(a) * r;
                float d = (float) Math.hypot(x, z);
                if (d > YARD - 1) {
                    x *= (YARD - 1) / d;
                    z *= (YARD - 1) / d;
                }
                spot[i][0] = x;
                spot[i][1] = z;
                charge[i] = 1 + stage.random.nextInt(attempt < 40 ? 4 : attempt < 65 ? 3 : 2);
            }
            charge[0] = Math.max(2, charge[0]);
            for (float r = 0.5f; r <= 5; r += 0.5f) {
                for (int k = 0; k < 16; k++) {
                    double a = Math.PI * 2 * k / 16;
                    if (clear(px + sin(a) * r, pz + cos(a) * r, 0.9f)) return;
                }
            }
        }
        // Nothing fitted: one big one is enough
        for (int i = 1; i < count; i++) charge[i] = 1;
    }

    @Override
    protected void paint(int t, Frame f) {
        int since = t - 4;
        boolean on = since >= 0 && since / period() < rounds;
        int into = on ? since % period() : 0;
        if (on && into == 0) {
            layOut();
            for (int i = 0; i < count; i++) {
                plan(t + fuse, 3, new Hit.Circle(spot[i][0], spot[i][1], radius(charge[i]), 0, 3));
            }
            f.sound("block.respawn_anchor.set_spawn", 0, 2, 0, 2f, 0.6f);
        }
        for (int i = 0; i < count; i++) {
            for (int c = 1; c <= 4; c++) f.bone(anchors[i][c]).hide();
            for (int c = 0; c < 4; c++) f.bone(pips[i][c]).hide();
            f.bone(reach[i]).hide();
            if (!on || into > fuse + 8) continue;
            float drop = smooth(into / 10f);
            int lit = Math.min(charge[i], 1 + into / 5);
            float shake = into > fuse - 8 && into < fuse ? 0.08f * sin(t * 2.4 + i) : 0;
            if (into < fuse) {
                Glitch.pose(f, anchors[i][lit]).at(spot[i][0] + shake, 7 * (1 - drop), spot[i][1]);
                for (int c = 0; c < lit; c++) {
                    float x = (c - (lit - 1) / 2f) * 0.55f;
                    Glitch.pose(f, pips[i][c]).at(spot[i][0] + x * cos(t * 0.05), 2.2f + 7 * (1 - drop),
                            spot[i][1] - x * sin(t * 0.05)).rotY(t * 0.05);
                }
                float r = radius(charge[i]) * smooth(into / (fuse * 0.7f));
                Glitch.pose(f, reach[i]).at(spot[i][0], 0, spot[i][1]).scale(r, 1, r);
            } else {
                if (into == fuse) {
                    f.particle("EXPLOSION", spot[i][0], 0.8f, spot[i][1], charge[i] * 2, radius(charge[i]) * 0.4f);
                    Glitch.burst(f, spot[i][0], 0.6f, spot[i][1], radius(charge[i]) * 0.5f);
                    f.sound("block.respawn_anchor.deplete", spot[i][0], 1, spot[i][1], 2f, 0.5f);
                    if (i == 0) f.sound("entity.generic.explode", spot[i][0], 1, spot[i][1], 2f, 0.7f);
                }
                for (int c = 0; c < 4; c++) {
                    double a = c * Math.PI / 2 + i;
                    float fly = (into - fuse) * 0.3f;
                    Glitch.pose(f, pips[i][c]).at(spot[i][0] + sin(a) * fly, 0.8f + fly * 0.4f, spot[i][1] + cos(a) * fly)
                            .scale(Math.max(0.01f, 1 - (into - fuse) / 8f));
                }
            }
        }
        if (on && into < fuse && into % 10 == 5) f.sound("block.respawn_anchor.charge", 0, 2, 0, 1.5f, 0.6f + into / (float) fuse);
    }
}
