package com.blockforge.chaoscraft.modes.tutorial.attacks.reflex;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

/**
 * The music room metronome swings its paddle from side to side, faster and faster. Be on the other
 * side every time it lands, and duck the chime bar that sails past in between.
 */
class Metronome extends Drill {
    private static final float BACK = 1.9f, PIVOT = 0.7f, BAR = 0.35f;

    private Bone body, arm, chime;
    private int[] beats, sides, chimes;

    @Override
    protected void build() {
        int count = Math.round(stage.option("beats"));
        float gap = stage.option("gap-ticks");
        float speedUp = stage.option("speed-up");
        int every = Math.round(stage.option("bell-every"));
        beats = new int[count];
        sides = new int[count];
        List<Integer> bells = new ArrayList<>();
        int side = stage.random.nextBoolean() ? 1 : -1;
        int at = stage.warn() + 24;
        for (int i = 0; i < count; i++) {
            beats[i] = at;
            sides[i] = side;
            side = -side;
            int next = beat(gap * (1 - speedUp * (count > 1 ? i / (float) (count - 1) : 0)), 24);
            // The chime comes late in the gap, once you should already be across
            if (i < count - 1 && i % every == every - 1) bells.add(at + Math.round(next * 0.65f));
            at += next;
        }
        chimes = bells.stream().mapToInt(Integer::intValue).toArray();

        body = bone();
        for (int i = 0; i < 9; i++) {
            float w = 2.6f - i * 0.22f;
            body.add(Kit.box(i % 2 == 0 ? "stripped_dark_oak_wood" : "stripped_spruce_wood", 0, 0.35f + i * 0.7f, 0, w,
                    0.7f, w * 0.6f));
        }
        body.add(Kit.box("gold_block", 0, 6.55f, 0, 0.5f, 0.4f, 0.5f));
        body.add(Kit.box("white_concrete", 0, 2.8f, -0.66f, 0.16f, 3.6f, 0.05f));
        // Upright it points straight up; tipped right over, the paddle lies across half the floor
        arm = bone();
        arm.add(Kit.box("iron_block", 0, 2.2f, 0, 0.18f, 4.4f, 0.18f));
        arm.add(Kit.box("iron_block", 0, 2.3f, -BACK / 2, 0.14f, 0.14f, BACK));
        arm.add(Kit.box("gold_block", 0, 2.3f, -BACK, 0.46f, 3.6f, 2.3f));
        arm.add(Kit.box("black_concrete", 0, 2.3f, -BACK, 0.5f, 0.3f, 2.34f));
        arm.add(Kit.box("gold_block", 0, 0, -0.3f, 0.6f, 0.6f, 0.3f));
        chime = bone();
        chime.add(Kit.box("copper_block", 0, 1.98f, 0, 8.4f, 0.16f, 0.16f));
        for (int i = -4; i <= 4; i++) {
            chime.add(Kit.box("gold_block", i * 0.95f, 1.82f, 0, 0.3f, 0.3f, 0.3f));
        }
        yard(Fence.box(0, 0, 4.0f, 0.9f));
    }

    @Override
    public int duration() {
        return beats[beats.length - 1] + 30;
    }

    @Override
    protected int lead() {
        return 22;
    }

    private Hit half(int side) {
        return new Hit.Rect(side * 2.2f, 0, 2.2f, 1.3f, 0, 0, 2.2f);
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        for (int i = 0; i < beats.length; i++) {
            if (t >= beats[i] && t < beats[i] + 3) hits.add(half(sides[i]));
        }
        for (int ring : chimes) {
            float z = (ring - t) * BAR;
            if (Math.abs(z) < 2.2f) hits.add(new Hit.Lane(-4.2f, z, 4.2f, z, 0.4f, 1.6f, 2.4f));
        }
        return hits;
    }

    @Override
    protected void show(int t, Frame f) {
        countIn(t, f);
        float y = -sunk(t);
        int i = 0;
        while (i < beats.length - 1 && t >= beats[i] + 3) i++;
        // Swings like a metronome: slow at the ends, quick through the middle
        float from = i == 0 ? 0 : -sides[i - 1], to = -sides[i];
        int since = i == 0 ? beats[0] - 24 : beats[i - 1] + 3;
        float u = clamp01((t - since) / (float) Math.max(1, beats[i] - since));
        float lean = lerp(from, to, (1 - cos(u * Math.PI)) / 2);
        if (t > beats[beats.length - 1] + 8) lean *= 1 - smooth((t - beats[beats.length - 1] - 8) / 12f);
        f.bone(body).at(0, y, BACK + 1.1f);
        f.bone(arm).at(0, y + PIVOT, BACK).rotZ(lean * 1.66);
        hide(f, chime);
        for (int ring : chimes) {
            float z = (ring - t) * BAR;
            if (Math.abs(z) < 6) reveal(f, chime).at(0, 0, z);
            if (t == ring - 18) f.sound("block.bell.use", 0, 2, 4, 3f, 1.8f);
            if (t == ring - 8) f.sound("block.bell.use", 0, 2, 2, 3f, 1.8f);
        }
        if (t == stage.warn() - 30) f.notice("Swap sides on every tick. Duck the chime.", 0xFFD040);
        if (t >= beats[i] - 16 && t < beats[i]) mark(f, t, half(sides[i]));
        if (t == beats[i] - 10) f.sound("block.note_block.hat", sides[i] * 2, 1, 0, 3f, 0.8f);
        if (t == beats[i]) {
            f.sound("block.note_block.basedrum", sides[i] * 2, 0, 0, 3f, 1.2f);
            f.sound("block.wood.place", sides[i] * 2, 0, 0, 3f, 0.5f);
            f.particle("DUST_PLUME", sides[i] * 2.4f, 0.2f, 0, 20, 0.9f);
        }
        cheer(t, f);
    }

    @Override
    public int immunityTicks() {
        return 12;
    }
}
