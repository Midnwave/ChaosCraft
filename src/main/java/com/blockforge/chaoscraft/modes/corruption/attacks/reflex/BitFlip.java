package com.blockforge.chaoscraft.modes.corruption.attacks.reflex;

import com.blockforge.chaoscraft.api.rig.*;

/**
 * A giant toggle switch between a 0 and a 1. Whichever side the lever leans to is about to be wiped:
 * cross over. When it stands upright and rattles, both outer edges go and only the middle is left.
 */
public class BitFlip extends Quick {
    private int flips;
    /** 0 the left half, 1 the right half, 2 both outer edges. */
    private int[] side, when, throwAt;
    private int[] twitch;
    private Bone frame, lever, zeroLamp, oneLamp;
    private Bone[] doomed;

    @Override
    protected void build() {
        flips = Math.round(stage.option("flips"));
        float fastest = stage.option("fastest-ticks");
        side = new int[flips];
        when = new int[flips];
        throwAt = new int[flips];
        int at = stage.warn() + lead() + 8;
        for (int i = 0; i < flips; i++) {
            if (i == 0) side[i] = stage.random.nextInt(2);
            else if (side[i - 1] == 2) side[i] = stage.random.nextInt(2);
            else side[i] = stage.random.nextInt(4) == 0 ? 2 : stage.random.nextInt(4) == 0 ? side[i - 1] : 1 - side[i - 1];
            when[i] = at;
            throwAt[i] = at - lead() - 6;
            if (side[i] == 2) {
                plan(at, 5, new Hit.Rect(3.25f, 0, 1.25f, 3.8f, 0, 0, FULL), new Hit.Rect(-3.25f, 0, 1.25f, 3.8f, 0, 0, FULL));
            } else {
                plan(at, 5, new Hit.Rect(side[i] == 0 ? -2.5f : 2.5f, 0, 2.5f, 3.8f, 0, 0, FULL));
            }
            at += Math.max(28, Math.round(lerp(50, fastest, i / (float) (flips - 1)) / stage.speed()));
        }
        int jitters = Math.round(stage.option("jitters"));
        twitch = new int[jitters];
        for (int k = 0; k < jitters; k++) {
            int i = stage.random.nextInt(flips);
            twitch[k] = Math.max(0, throwAt[i] - 8);
        }

        frame = bone();
        frame.add(box("polished_blackstone", 0, 0.5f, 5.4f, 3.4f, 1.0f, 1.4f));
        frame.add(box("iron_block", 0, 1.15f, 5.4f, 2.6f, 0.3f, 1.0f));
        // A 0 on one side, a 1 on the other
        for (int s = -1; s <= 1; s += 2) {
            frame.add(box("black_concrete", s * 3.4f, 3.2f, 5.7f, 2.6f, 3.4f, 0.2f));
        }
        frame.add(box("white_concrete", -3.4f, 4.4f, 5.5f, 1.4f, 0.35f, 0.3f));
        frame.add(box("white_concrete", -3.4f, 2.0f, 5.5f, 1.4f, 0.35f, 0.3f));
        frame.add(box("white_concrete", -3.93f, 3.2f, 5.5f, 0.35f, 2.75f, 0.3f));
        frame.add(box("white_concrete", -2.87f, 3.2f, 5.5f, 0.35f, 2.75f, 0.3f));
        frame.add(box("white_concrete", 3.4f, 3.2f, 5.5f, 0.4f, 2.75f, 0.3f));
        frame.add(box("white_concrete", 3.05f, 4.25f, 5.5f, 0.7f, 0.35f, 0.3f));
        frame.add(box("white_concrete", 3.4f, 2.0f, 5.5f, 1.4f, 0.35f, 0.3f));
        for (int i = 0; i < 8; i++) frame.add(box("end_rod[facing=south]", 0, 0.08f, -3.4f + i * 0.97f, 0.5f, 0.5f, 0.8f));
        lever = make(box("iron_block", 0, 1.6f, 0, 0.4f, 3.2f, 0.4f),
                box("redstone_block", 0, 3.5f, 0, 1.1f, 0.9f, 0.9f),
                box("red_concrete", 0, 4.05f, 0, 0.7f, 0.25f, 0.6f));
        zeroLamp = make(box("red_stained_glass", -3.4f, 3.2f, 5.35f, 2.7f, 3.5f, 0.1f),
                box("redstone_block", -3.4f, 5.2f, 5.6f, 0.8f, 0.5f, 0.5f));
        oneLamp = make(box("red_stained_glass", 3.4f, 3.2f, 5.35f, 2.7f, 3.5f, 0.1f),
                box("redstone_block", 3.4f, 5.2f, 5.6f, 0.8f, 0.5f, 0.5f));
        doomed = new Bone[2];
        for (int s = 0; s < 2; s++) {
            doomed[s] = bone();
            for (int i = 0; i < 3; i++) {
                for (int k = 0; k < 5; k++) {
                    doomed[s].add(box((i + k) % 2 == 0 ? "magenta_stained_glass" : "black_stained_glass",
                            (i - 1) * 0.8f, 0.5f, -2.9f + k * 1.45f, 0.5f, 1f, 0.5f));
                }
            }
        }
        yard(Fence.box(0, 0, 4.5f, 3.5f));
    }

    @Override
    public int duration() {
        return when[flips - 1] + 18;
    }

    @Override
    protected void paint(int t, Frame f) {
        float y = -6 * (1 - smooth(t / 14f));
        pose(f, frame).at(0, y, 0);
        int now = -1;
        for (int i = 0; i < flips; i++) if (t >= throwAt[i]) now = i;
        float tilt = 0;
        int shown = now < 0 ? -1 : side[now];
        if (now >= 0) {
            float before = now == 0 ? 0 : lean(side[now - 1]);
            tilt = lerp(before, lean(side[now]), smooth((t - throwAt[now]) / 4f));
            if (shown == 2) tilt = sin(t * 2.2f) * 0.1f;
        }
        for (int at : twitch) {
            if (t >= at && t < at + 6) tilt += sin(Math.PI * (t - at) / 6) * (at % 2 == 0 ? 0.35f : -0.35f);
            if (t == at) f.sound("block.tripwire.click_on", 0, 2, 5, 2f, 1.3f);
        }
        pose(f, lever).at(0, 1.2f + y, 5.4f).rotZ(tilt);
        f.bone(zeroLamp).hide();
        f.bone(oneLamp).hide();
        boolean pending = now >= 0 && t < when[now] + 5;
        if (pending && shown != 1) pose(f, zeroLamp).at(0, y, 0);
        if (pending && shown != 0) pose(f, oneLamp).at(0, y, 0);
        for (Bone bone : doomed) f.bone(bone).hide();
        for (int i = 0; i < flips; i++) {
            if (t == throwAt[i]) {
                f.sound("block.lever.click", 0, 3, 5, 3f, 0.6f);
                f.sound("block.note_block.bell", 0, 3, 5, 2f, side[i] == 2 ? 1.8f : 1f);
            }
            if (t >= when[i] && t < when[i] + 7) {
                float up = 2.4f * smooth((t - when[i] + 1) / 2f);
                if (side[i] == 2) {
                    pose(f, doomed[0]).at(-3.25f, 0, 0).scale(0.8f, up, 1);
                    pose(f, doomed[1]).at(3.25f, 0, 0).scale(0.8f, up, 1);
                } else {
                    pose(f, doomed[0]).at(side[i] == 0 ? -2.3f : 2.3f, 0, 0).scale(2, up, 1);
                }
            }
            if (t == when[i]) {
                f.sound("entity.generic.explode", 0, 1, 0, 1.3f, 1.2f);
                f.sound("block.fire.extinguish", 0, 1, 0, 1.5f, 0.6f);
                for (int k = 0; k < 8; k++) {
                    float x = side[i] == 2 ? (k % 2 == 0 ? -3.3f : 3.3f) : (side[i] == 0 ? -1 : 1) * (0.8f + k % 4);
                    f.particle("REVERSE_PORTAL", x, 0.8f, -3 + k * 0.85f, 10, 0.4f);
                }
            }
        }
    }

    private static float lean(int which) {
        return which == 0 ? 0.65f : which == 1 ? -0.65f : 0;
    }

    @Override
    public int immunityTicks() {
        return 14;
    }
}
