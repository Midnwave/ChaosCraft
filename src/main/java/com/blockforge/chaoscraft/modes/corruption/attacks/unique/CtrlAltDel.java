package com.blockforge.chaoscraft.modes.corruption.attacks.unique;

import com.blockforge.chaoscraft.api.rig.*;

/**
 * Three giant keys rise from the ground. Stand on CTRL, then ALT, then DEL before the first pops back up,
 * with stuck keys slamming down on you. Each reboot flushes a stack out of everybody.
 */
public class CtrlAltDel extends SysJob {
    private static final float R = 6f;
    private static final String[][] LETTERS = {
            {"111100100100111", "111010010010010", "110101110101101", "100100100100111"},
            {"010101111101101", "100100100100111", "111010010010010"},
            {"110101101101110", "111100110100111", "100100100100111"}};

    private int reboots, reboot, pressed, holds, slamEvery;
    private int[] downAt = new int[3];
    private float turn;
    private Bone[] keys, signs, pips;
    private Bone slam;
    private float slamX, slamZ;
    private int slamAt = -100;
    private boolean popped;

    @Override
    protected void make() {
        reboots = Math.round(stage.option("reboots"));
        holds = Math.max(100, ticks(stage.option("hold-ticks")));
        slamEvery = Math.max(36, ticks(stage.option("slam-ticks")));
        turn = stage.random.nextFloat() * 6.283f;
        keys = new Bone[3];
        signs = new Bone[3];
        pips = new Bone[3];
        for (int k = 0; k < 3; k++) {
            keys[k] = bone();
            keys[k].add(Sys.box("light_gray_concrete", 0, 0.22f, 0, 2.3f, 0.3f, 2.3f));
            keys[k].add(Sys.box("white_concrete", 0, 0.44f, 0, 1.9f, 0.16f, 1.9f));
            signs[k] = bone();
            String[] word = LETTERS[k];
            float px = 0.17f;
            float wide = word.length * 4 * px - px;
            signs[k].add(Sys.box("black_concrete", 0, 2.6f, 0.06f, wide + 0.4f, 1.25f, 0.1f));
            for (int c = 0; c < word.length; c++) {
                for (int row = 0; row < 5; row++) {
                    // One bar for each run of lit pixels, so the word takes few blocks
                    for (int col = 0; col < 3; col++) {
                        if (word[c].charAt(row * 3 + col) != '1') continue;
                        int end = col;
                        while (end + 1 < 3 && word[c].charAt(row * 3 + end + 1) == '1') end++;
                        float left = wide / 2 - (c * 4 + col) * px;
                        float run = (end - col + 1) * px;
                        signs[k].add(Sys.box("white_concrete", left - run / 2, 2.94f - row * px, -0.02f, run, px, 0.08f));
                        col = end;
                    }
                }
            }
            pips[k] = bone();
            Sys.pips(pips[k], "yellow_concrete", 0, 3.6f, 0, k + 1, 0.3f);
        }
        slam = bone();
        slam.add(Sys.box("light_gray_concrete", 0, 0.3f, 0, 2.6f, 0.6f, 2.6f));
        slam.add(Sys.box("red_concrete", 0, 0.66f, 0, 2.1f, 0.14f, 2.1f));
    }

    private float[] key(int k) {
        return around(k, 3, R, turn);
    }

    @Override
    protected int window() {
        return 80 + reboots * 170;
    }

    @Override
    protected String task() {
        return "Stand on CTRL, then ALT, then DEL, before the first one pops back up.";
    }

    @Override
    protected void work(int t, Frame f) {
        if (t < stage.warn()) return;
        for (int k = 0; k < pressed; k++) {
            if (t - downAt[k] >= holds) popped = true;
        }
        if (popped) {
            pressed = 0;
            popped = false;
            f.sound("block.piston.contract", 0, 1, 0, 3f, 0.7f);
        }
        for (Actor actor : stage.actors) {
            if (actor.air > 1f) continue;
            for (int k = pressed; k < 3; k++) {
                float[] at = key(k);
                if (actor.distanceXZ(at[0], at[1]) > 1.3f) continue;
                if (k == pressed) {
                    downAt[k] = t;
                    pressed++;
                    f.sound("block.piston.extend", at[0], 1, at[1], 3f, 1f + k * 0.3f);
                    Sys.ding(f, at[0], 1, at[1]);
                    float speed = 0.3f * stage.speed();
                    for (int n = 0; n * speed < 11 && t + notice() + n < deadline(); n++) {
                        plan(t + notice() + n, 1, new Hit.Ring(at[0], at[1], 1.6f + n * speed, 0.5f, 0, Sys.LOW));
                    }
                } else if (pressed > 0) {
                    pressed = 0;
                    Sys.buzz(f, at[0], 1, at[1]);
                }
                break;
            }
        }
        if (pressed >= 3) {
            pressed = 0;
            reboot++;
            turn += 1.05f;
            cureAll();
            f.sound("block.beacon.activate", 0, 2, 0, 4f, 1.6f);
            f.notice("REBOOT " + reboot + " OF " + reboots, Sys.CLEAN);
            f.particle("FLASH", 0, 2, 0, 1, 0);
        }
        if ((t - stage.warn()) % slamEvery == 10 && t + notice() + 6 < deadline()) {
            slamX = stage.target.pos.x;
            slamZ = stage.target.pos.z;
            slamAt = t + notice();
            plan(slamAt, 4, new Hit.Rect(slamX, slamZ, 1.3f * stage.size(), 1.3f * stage.size(), 0, 0, Sys.ROOF));
        }
    }

    @Override
    protected boolean done() {
        return reboot >= reboots;
    }

    @Override
    protected void look(int t, Frame f) {
        hazards(t, f);
        float grow = smooth(t / 16f);
        for (int k = 0; k < 3; k++) {
            float[] at = key(k);
            boolean down = k < pressed || succeeded();
            float yaw = (float) Math.atan2(at[0], at[1]);
            Sys.pose(f, keys[k]).at(at[0], (down ? -0.3f : 0) - 0.6f * (1 - grow), at[1]).rotY(yaw);
            float ox = at[0] * 1.3f, oz = at[1] * 1.3f;
            Sys.pose(f, signs[k]).at(ox, -4 * (1 - grow), oz).rotY(yaw);
            Sys.pose(f, pips[k]).at(ox, -4 * (1 - grow), oz).rotY(yaw);
            if (down && !succeeded()) {
                float left = 1 - (t - downAt[k]) / (float) holds;
                com.blockforge.chaoscraft.modes.corruption.attacks.display.Rot.ringDust(f, Sys.CLEAN, at[0], at[1],
                        Math.max(0.2f, 1.4f * left), 0.5f, t % 3 == 0 ? 10 : 0);
                if (t % (left < 0.3f ? 4 : 12) == 0) f.sound("block.note_block.hat", at[0], 1, at[1], 2f, 1.5f);
            } else if (!succeeded() && k == pressed && t % 6 == 0) {
                com.blockforge.chaoscraft.modes.corruption.attacks.display.Rot.ringDust(f, Sys.GOLD, at[0], at[1], 1.3f, 0.6f, 14);
            }
        }
        float since = t - (slamAt - 8);
        if (since < 0 || since > 18 || succeeded()) f.bone(slam).hide();
        else {
            float drop = clamp01(since / 8f);
            Sys.pose(f, slam).at(slamX, 8 * (1 - drop * drop), slamZ).scale(stage.size(), 1, stage.size());
            if (t == slamAt) Sys.boom(f, slamX, 0.5f, slamZ);
        }
    }

    @Override
    protected Coach job(int t, Actor me) {
        if (t < stage.warn() || reboot >= reboots) return Coach.NONE;
        float[] at = key(pressed);
        return Coach.run(at[0], at[1], pressed == 0 ? "CTRL" : pressed == 1 ? "ALT" : "DEL");
    }
}
