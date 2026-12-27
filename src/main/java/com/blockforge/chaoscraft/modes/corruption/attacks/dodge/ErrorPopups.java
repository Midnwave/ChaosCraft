package com.blockforge.chaoscraft.modes.corruption.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;

/**
 * Error windows open on top of you, faster and faster. Each crashes the floor under it when its bar
 * fills. Punch the red X to close one; a window that is not responding has no X, so get out.
 */
public class ErrorPopups extends Planned {
    private static final class Popup {
        int opens, crash;
        float x, z, bx, bz;
        boolean stuck, closed;
        int shut = -1;
        Hit zone;
    }

    private Bone[] windows, buttons, bars, frames, dead;
    private Popup[] popups;
    private float half;
    private int fuse, now;

    @Override
    protected void build() {
        popups = new Popup[Math.round(stage.option("popups"))];
        fuse = Math.max(stage.warn() + 8, ticks(Math.round(stage.option("fill-ticks"))));
        half = 2.3f * stage.size();
        int open = 4;
        for (int i = 0; i < popups.length; i++) {
            Popup p = new Popup();
            p.opens = open;
            p.crash = open + fuse;
            // The first cannot be closed, nor can every third or so after it
            p.stuck = i == 0 || i % 3 == 2 || stage.random.nextFloat() < 0.15f;
            open += Math.max(14, ticks(36) - i * 3);
            popups[i] = p;
        }
        int shown = 6;
        windows = new Bone[shown];
        buttons = new Bone[shown];
        bars = new Bone[shown];
        frames = new Bone[shown];
        dead = new Bone[shown];
        for (int i = 0; i < shown; i++) {
            windows[i] = bone();
            windows[i].add(Glitch.box("light_gray_concrete", 0, 2, 0, half * 1.7f, 2, 0.25f));
            windows[i].add(Glitch.box("blue_concrete", 0, 3.2f, 0, half * 1.7f, 0.5f, 0.3f));
            windows[i].add(Glitch.box("yellow_concrete", -half * 0.55f, 2.3f, -0.16f, 0.25f, 0.6f, 0.1f));
            windows[i].add(Glitch.box("yellow_concrete", -half * 0.55f, 1.75f, -0.16f, 0.25f, 0.25f, 0.1f));
            for (int k = 0; k < 3; k++) {
                windows[i].add(Glitch.box("gray_concrete", 0.35f, 2.55f - k * 0.3f, -0.15f, half * (1 - k * 0.2f), 0.12f, 0.08f));
            }
            bars[i] = bone().add(Glitch.box("lime_concrete", 0.5f, 0, 0, 1, 0.28f, 0.34f));
            dead[i] = bone().add(Glitch.box("white_concrete", 0, 3.2f, -0.2f, half * 1.4f, 0.16f, 0.1f));
            buttons[i] = bone();
            buttons[i].add(Glitch.box("red_concrete", 0, 0, 0, 0.8f, 0.8f, 0.3f));
            for (int s = -1; s <= 1; s += 2) {
                buttons[i].add(Glitch.box("white_concrete", 0, 0, -0.17f, 0.14f, 0.75f, 0.08f).rotZ(s * 0.78));
                buttons[i].add(Glitch.box("white_concrete", 0, 0, 0.17f, 0.14f, 0.75f, 0.08f).rotZ(s * 0.78));
            }
            buttons[i].add(Glitch.box("purpur_pillar", 0, -0.8f, 0, 0.16f, 0.9f, 0.16f));
            frames[i] = bone();
            for (int s = -1; s <= 1; s += 2) {
                frames[i].add(Glitch.box("red_concrete", s * half, 0.08f, 0, 0.18f, 0.1f, half * 2));
                frames[i].add(Glitch.box("red_concrete", 0, 0.08f, s * half, half * 2, 0.1f, 0.18f));
            }
        }
        yard(Fence.circle(0, 0, 9));
    }

    @Override
    public int duration() {
        return popups[popups.length - 1].crash + 20;
    }

    private void open(Popup p) {
        p.x = stage.target.pos.x + (stage.random.nextFloat() - 0.5f) * 1.4f;
        p.z = stage.target.pos.z + (stage.random.nextFloat() - 0.5f) * 1.4f;
        int sx = stage.random.nextBoolean() ? 1 : -1;
        p.bx = p.x + sx * half * 0.9f;
        p.bz = p.z + (stage.random.nextBoolean() ? 0.6f : -0.6f) * half;
        p.zone = new Hit.Rect(p.x, p.z, half, half, 0, 0, 3);
        plan(p.crash, 3, p.zone);
    }

    @Override
    protected void paint(int t, Frame f) {
        now = t;
        for (int i = 0; i < windows.length; i++) {
            f.bone(windows[i]).hide();
            f.bone(buttons[i]).hide();
            f.bone(bars[i]).hide();
            f.bone(frames[i]).hide();
            f.bone(dead[i]).hide();
        }
        for (int i = 0; i < popups.length; i++) {
            Popup p = popups[i];
            if (t == p.opens) {
                open(p);
                f.sound("block.note_block.pling", p.x, 2, p.z, 2f, 0.7f);
                f.sound("block.note_block.bit", p.x, 2, p.z, 2f, 0.5f);
            }
            int end = p.closed ? p.shut + 8 : p.crash + 8;
            if (t < p.opens || t >= end) continue;
            int slot = i % windows.length;
            float grow = smooth((t - p.opens) / 5f);
            float fade = p.closed ? 1 - smooth((t - p.shut) / 8f) : 1;
            float fall = !p.closed && t >= p.crash ? smooth((t - p.crash + 1) / 3f) : 0;
            // The window stands behind its square and slaps down when it crashes
            Glitch.pose(f, windows[slot]).at(p.x, 0, p.z + half).rotX(-fall * Math.PI / 2 * 0.97)
                    .scale(grow * fade, grow * fade, 1);
            float filled = clamp01((t - p.opens) / (float) fuse);
            if (fall == 0 && !p.closed) {
                Glitch.pose(f, bars[slot]).at(p.x - half * 0.75f, 1.25f, p.z + half - 0.22f)
                        .scale(Math.max(0.05f, half * 1.5f * filled), 1, 1);
                float pulse = filled > 0.7f && t % 4 < 2 ? 1.06f : 1;
                Glitch.pose(f, frames[slot]).at(p.x, 0, p.z).scale(grow * pulse, 1, grow * pulse);
                if (p.stuck) {
                    Glitch.pose(f, dead[slot]).at(p.x, 0, p.z + half);
                } else {
                    Glitch.pose(f, buttons[slot]).at(p.bx, 1.4f, p.bz).rotY(t * 0.08).scale(grow);
                    f.target("x" + i, p.bx, 1.4f, p.bz, 0.6f);
                }
            }
            if (!p.closed && t == p.crash) {
                f.sound("block.glass.break", p.x, 1, p.z, 2f, 0.5f);
                Glitch.boom(f, p.x, 0.5f, p.z);
                f.particle("ELECTRIC_SPARK", p.x, 0.5f, p.z, 40, half);
            }
            if (p.closed && t == p.shut + 1) f.sound("block.amethyst_block.chime", p.x, 2, p.z, 2f, 1.6f);
        }
    }

    @Override
    public void onStrike(String id, Actor by) {
        Popup p = popups[Integer.parseInt(id.substring(1))];
        if (p.closed || p.stuck) return;
        p.closed = true;
        p.shut = now;
        cancel(p.zone);
    }

    @Override
    public Coach coach(int t, Actor me) {
        Coach move = super.coach(t, me);
        for (int i = 0; i < popups.length; i++) {
            Popup p = popups[i];
            if (p.stuck || p.closed || t <= p.opens || t >= p.crash) continue;
            if (me.distanceXZ(p.bx, p.bz) < 4) return move.striking("x" + i).saying("Close it: punch the X");
        }
        return move;
    }
}
