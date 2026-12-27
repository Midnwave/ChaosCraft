package com.blockforge.chaoscraft.modes.tutorial.attacks.reflex;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.tutorial.attacks.display.Toy;

import java.util.List;

/**
 * Musical statues with a very strict record player. Keep dancing while the music plays; when the
 * needle scratches off, do not move at all.
 */
class MusicalStatues extends Drill {
    private static final float AT = 10;
    private static final int CHANGE = 12;
    private static final float[] TUNE = {1f, 1.19f, 1.33f, 1.19f, 1.5f, 1.33f, 1.19f, 0.89f};

    private Bone cabinet, record, arm, horn, go, stop;
    private int[][] turns;

    @Override
    protected void build() {
        int rounds = Math.round(stage.option("rounds"));
        int play = beat(stage.option("play-ticks"), 28);
        int freeze = beat(stage.option("freeze-ticks"), 18);
        turns = new int[rounds][];
        int at = stage.warn() + CHANGE;
        for (int i = 0; i < rounds; i++) {
            int stops = at + Math.round(play * (0.7f + stage.random.nextFloat() * 0.6f));
            turns[i] = new int[]{at, stops, stops + CHANGE, stops + CHANGE + freeze};
            at = turns[i][3] + CHANGE;
        }
        cabinet = bone();
        cabinet.add(Kit.box("stripped_dark_oak_wood", 0, 0.9f, 0, 3.4f, 1.8f, 2.6f));
        cabinet.add(Kit.box("gold_block", 0, 1.82f, 0, 3.5f, 0.1f, 2.7f));
        for (int x = -1; x <= 1; x += 2) {
            cabinet.add(Kit.box("gold_block", x * 1.4f, 0.9f, -1.33f, 0.14f, 1.6f, 0.08f));
            cabinet.add(Kit.box("black_concrete", x * 0.6f, 0.8f, -1.32f, 0.7f, 0.7f, 0.06f));
        }
        record = bone();
        Toy.disc(record, "black_concrete", 0, 0, 0, 1.15f, 0.1f);
        Toy.disc(record, "red_concrete", 0, 0.07f, 0, 0.38f, 0.1f);
        record.add(Kit.box("white_concrete", 0.6f, 0.07f, 0, 0.5f, 0.03f, 0.1f));
        arm = bone();
        arm.add(Kit.box("iron_block", 0, 0.1f, -0.55f, 0.12f, 0.12f, 1.2f));
        arm.add(Kit.box("iron_block", 0, -0.05f, -1.15f, 0.2f, 0.3f, 0.2f));
        horn = bone();
        horn.add(Kit.beam("gold_block", 1.2f, 1.9f, 0.7f, 1.2f, 3.6f, 0.7f, 0.3f));
        for (int i = 0; i < 6; i++) {
            float w = 0.5f + i * i * 0.09f;
            horn.add(Kit.box(i % 2 == 0 ? "gold_block" : "yellow_concrete", 1.2f - i * 0.22f, 3.6f + i * 0.14f,
                    0.5f - i * 0.38f, w, w, 0.34f));
        }
        go = lamp("lime_concrete", "sea_lantern");
        stop = lamp("red_concrete", "redstone_block");
        yard(Fence.circle(0, 0, 8));
    }

    private Bone lamp(String shade, String bulb) {
        Bone lamp = bone();
        for (int x = -1; x <= 1; x += 2) {
            lamp.add(Kit.box("iron_block", x * 2.9f, 1.4f, 0, 0.2f, 2.8f, 0.2f));
            lamp.add(Kit.box(shade, x * 2.9f, 3.2f, 0, 0.95f, 0.95f, 0.95f));
            lamp.add(Kit.box(bulb, x * 2.9f, 3.2f, -0.5f, 0.45f, 0.45f, 0.1f));
        }
        return lamp;
    }

    @Override
    public int duration() {
        return turns[turns.length - 1][3] + 26;
    }

    @Override
    protected List<Hit> danger(int t) {
        for (int[] turn : turns) {
            if (t >= turn[0] && t < turn[1]) return List.of(new Hit.Idle(0, 0, 9));
            if (t >= turn[2] && t < turn[3]) return List.of(new Hit.Motion(0, 0, 9));
        }
        return List.of();
    }

    @Override
    protected void show(int t, Frame f) {
        countIn(t, f);
        float y = -sunk(t);
        boolean stopped = false;
        int spun = 0;
        for (int[] turn : turns) {
            stopped |= t >= turn[1] && t < turn[3] + 2;
            spun += Math.max(0, Math.min(t, turn[1]) - turn[0]);
            if (t == turn[0]) f.notice("DANCE!", 0x50E050);
            if (t == turn[1]) {
                f.sound("block.grindstone.use", 0, 2, AT, 3f, 1.8f);
                f.notice("STATUES!", 0xFF3030);
            }
            if (t == turn[2]) f.sound("block.bell.use", 0, 2, AT, 3f, 1.6f);
        }
        f.bone(cabinet).at(0, y, AT);
        f.bone(record).at(-0.3f, y + 1.95f, AT).rotY(spun * 0.2);
        f.bone(arm).at(1.1f, y + 2.05f + (stopped ? 0.45f : 0), AT + 0.8f).rotY(0.9);
        f.bone(horn).at(0, y, AT);
        hide(f, go, stop);
        reveal(f, stopped ? stop : go).at(0, y, AT);
        if (t > stage.warn() && !stopped) {
            if (t % 4 == 0) f.sound("block.note_block.xylophone", 0, 2, AT, 2.5f, TUNE[t / 4 % TUNE.length]);
            if (t % 16 == 0) f.sound("block.note_block.basedrum", 0, 2, AT, 1.5f, 1f);
            if (t % 5 == 0) f.particle("NOTE", sin(t * 0.3) * 2, 4.6f, AT - 2, 1, 0.5f);
        }
        if (t == stage.warn() - 30) f.notice("Musical statues!", 0xFFD040);
        if (t % 5 == 0) Kit.circle(f, stopped ? 0xFF4040 : 0x50E050, 0, 0, 8.3f, 0.2f, 36);
        cheer(t, f);
    }
}
