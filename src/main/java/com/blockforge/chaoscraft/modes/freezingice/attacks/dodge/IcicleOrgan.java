package com.blockforge.chaoscraft.modes.freezingice.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;

import static com.blockforge.chaoscraft.modes.freezingice.attacks.dodge.FrostKit.*;

/**
 * A pipe organ of ice plays a tune, one pipe after another. Then it plays it again for real: every key
 * freezes over except the one whose pipe comes next in the tune.
 */
public class IcicleOrgan extends DodgeScript {
    private static final int LANES = 5;
    private static final float WIDTH = 2.2f;
    private static final float[] PITCH = {0.6f, 0.75f, 0.9f, 1.1f, 1.35f};

    private int[] tune, strikes;
    private final Bone[] pipes = new Bone[LANES];
    private final Bone[] lamps = new Bone[LANES];
    private final Bone[] spikes = new Bone[LANES];
    private Bone keys, case_;

    @Override
    protected void build() {
        tune = new int[Math.round(stage.option("notes"))];
        int last = 2;
        for (int i = 0; i < tune.length; i++) {
            int next;
            do {
                next = stage.random.nextInt(LANES);
            } while (next == last || Math.abs(next - last) > 2);
            tune[i] = last = next;
        }
        int beat = Math.max(24, Math.round(34 / stage.speed()));
        int first = Math.max(stage.warn(), noteAt(tune.length - 1) + 20) + 14;
        strikes = new int[tune.length];
        for (int i = 0; i < tune.length; i++) strikes[i] = first + i * beat;

        keys = bone();
        for (int i = 0; i < LANES; i++) {
            box(keys, i % 2 == 0 ? "white_concrete" : "light_blue_concrete", x(i), 0.04f, 0, WIDTH - 0.12f, 0.06f, 9);
            box(keys, "black_concrete", x(i) - WIDTH / 2, 0.08f, 0, 0.12f, 0.08f, 9);
        }
        box(keys, "black_concrete", x(LANES - 1) + WIDTH / 2, 0.08f, 0, 0.12f, 0.08f, 9);

        case_ = bone();
        box(case_, "dark_oak_planks", 0, 0.5f, 6.2f, LANES * WIDTH + 0.8f, 1, 1.4f);
        box(case_, "gold_block", 0, 1.05f, 5.55f, LANES * WIDTH + 0.8f, 0.12f, 0.12f);
        for (int side = -1; side <= 1; side += 2) {
            box(case_, "packed_ice", side * (LANES * WIDTH / 2 + 0.6f), 2.6f, 6.4f, 0.5f, 5.2f, 0.8f);
            spike(case_, side * (LANES * WIDTH / 2 + 0.6f), 5.2f, 6.4f, 1.4f, 0.45f);
        }
        for (int i = 0; i < LANES; i++) {
            float height = 2.6f + 0.55f * i;
            pipes[i] = bone();
            box(pipes[i], "packed_ice", x(i), 1 + height / 2, 6.4f, 0.85f, height, 0.85f);
            box(pipes[i], "ice", x(i), 1 + height / 2, 6.4f, 0.85f, height, 0.85f).rotY(Math.PI / 4);
            box(pipes[i], "gold_block", x(i), 1.3f, 6.4f, 1.05f, 0.16f, 1.05f);
            box(pipes[i], "gold_block", x(i), 1 + height - 0.3f, 6.4f, 1.05f, 0.16f, 1.05f);
            box(pipes[i], "black_concrete", x(i), 1.75f, 5.93f, 0.5f, 0.18f, 0.08f);
            spike(pipes[i], x(i), 1 + height, 6.4f, 0.9f, 0.6f);
            lamps[i] = bone();
            box(lamps[i], "sea_lantern", x(i), 1.3f, 5.3f, 0.7f, 0.5f, 0.5f).glow(0x66FFFF);
            box(lamps[i], "sea_lantern", x(i), 0.12f, -4.2f, WIDTH - 0.5f, 0.1f, 0.5f);
            spikes[i] = bone();
            for (int row = 0; row < 7; row++) {
                cluster(spikes[i], x(i) + (row % 2 == 0 ? 0.3f : -0.3f), -3.9f + row * 1.3f, 1.7f, 0.5f);
            }
        }
    }

    /** Lane 0 is on your left, with the deepest note. */
    private float x(int lane) {
        return (2 - lane) * WIDTH;
    }

    private int noteAt(int i) {
        return 10 + i * 9;
    }

    @Override
    public int duration() {
        return strikes[strikes.length - 1] + 24;
    }

    @Override
    public Fence fence(int t) {
        return Fence.box(0, 0, LANES * WIDTH / 2 - 0.1f, 4.3f);
    }

    @Override
    protected void frame(int t, Frame f) {
        float rise = smooth(t / 14f);
        float down = -5 * (1 - rise);
        f.bone(keys).at(0, -0.2f * (1 - rise), 0);
        f.bone(case_).at(0, down, 0);
        boolean[] lit = new boolean[LANES];
        for (int i = 0; i < tune.length; i++) {
            int lane = tune[i];
            if (t >= noteAt(i) && t < noteAt(i) + 7) lit[lane] = true;
            if (t == noteAt(i)) play(f, lane);
            // A short echo just before each beat, for those who only half remember
            if (t >= strikes[i] - 9 && t < strikes[i] - 4) lit[lane] = true;
            if (t == strikes[i] - 9) play(f, lane);
        }
        if (t == 2) f.notice("Remember the tune", 0x9FE8FF);
        if (t == noteAt(tune.length - 1) + 12) f.notice("Now stand on each key in that order", 0x66FFFF);

        int hitting = -1;
        for (int i = 0; i < tune.length; i++) {
            if (t >= strikes[i] && t < strikes[i] + 10) hitting = i;
        }
        for (int lane = 0; lane < LANES; lane++) {
            f.bone(pipes[lane]).at(0, down + (lit[lane] ? 0.25f : 0), 0);
            if (!lit[lane]) f.bone(lamps[lane]).hide();
            Frame.State state = f.bone(spikes[lane]);
            if (hitting < 0 || tune[hitting] == lane) {
                state.hide();
                continue;
            }
            state.at(0, -2 * (1 - smooth((t - strikes[hitting] + 1) / 3f)), 0);
            if (t < strikes[hitting] + 3) f.hit(new Hit.Rect(x(lane), 0, WIDTH / 2, 4.5f, 0, 0, 3));
        }
        if (hitting >= 0 && t == strikes[hitting]) {
            f.sound("block.glass.break", 0, 1, 0, 3f, 0.5f);
            f.sound("block.note_block.didgeridoo", 0, 1, 5, 3f, 0.5f);
            for (int lane = 0; lane < LANES; lane++) {
                if (lane != tune[hitting]) frost(f, x(lane), 1, 0, 14, 1.2f);
            }
            chill(f, 2, 0, 0, 7);
        }
    }

    private void play(Frame f, int lane) {
        f.sound("block.note_block.chime", x(lane), 2, 4, 3f, PITCH[lane]);
        f.sound("block.note_block.flute", x(lane), 2, 4, 3f, PITCH[lane]);
        f.particle("NOTE", x(lane), 4.8f + 0.55f * lane, 6.4f, 2, 0.3f);
    }

    @Override
    public Coach coach(int t, Actor me) {
        if (t < noteAt(0)) return Coach.NONE;
        int beat = 0;
        while (beat < tune.length - 1 && t >= strikes[beat] + 3) beat++;
        return Coach.run(x(tune[beat]), clamp(me.pos.z, -3, 3), "Follow the tune");
    }
}
