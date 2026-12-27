package com.blockforge.chaoscraft.modes.bluemoon.attacks.reflex;

import com.blockforge.chaoscraft.api.rig.*;

import static com.blockforge.chaoscraft.modes.bluemoon.attacks.display.MoonKit.*;

/**
 * A music box the size of a cart, with an ice dancer on top. While it plays, frost takes any foot that
 * rests: keep dancing. When the tune jams, stop dead until it picks up again. Some jams are only a skip.
 */
final class FrostMusicBox extends Snap {
    private static final float YARD = 5, BOX_AT = 6.6f;
    /** Quiet before a jam bites, and after it, so there is time to stop and to start again. */
    private static final int HUSH = 14, REST = 15;

    private static final class Verse {
        int plays, stops, until, skip;
    }

    private Verse[] verses;
    private Bone box, lid, drum, dancer, arms;

    @Override
    protected void build() {
        int count = Math.round(stage.option("verses"));
        float play = stage.option("play-ticks") / stage.speed();
        int hold = beat(stage.option("stop-ticks"), 14);
        verses = new Verse[count];
        int t = stage.warn();
        for (int i = 0; i < count; i++) {
            Verse verse = new Verse();
            verse.plays = t;
            verse.stops = t + Math.max(26, Math.round(play * (0.75f + stage.random.nextFloat() * 0.6f))) + HUSH;
            verse.until = verse.stops + hold;
            verse.skip = stage.random.nextBoolean() ? t + 8 + stage.random.nextInt(8) : -1;
            t = verse.until + REST;
            verses[i] = verse;
            blow(verse.plays, verse.plays, verse.stops - HUSH - verse.plays, new Hit.Idle(0, 0, YARD + 1));
            blow(verse.stops - HUSH, verse.stops, hold, new Hit.Motion(0, 0, YARD + 1));
        }
        box = bone();
        box.add(box("dark_oak_planks", 0, 0.65f, 0, 3, 1.1f, 2.2f));
        for (int sx = -1; sx <= 1; sx += 2) {
            box.add(box("gold_block", sx * 1.5f, 0.65f, -1.1f, 0.18f, 1.25f, 0.18f));
            box.add(box("gold_block", sx * 1.5f, 0.65f, 1.1f, 0.18f, 1.25f, 0.18f));
            box.add(box("gold_block", sx * 1.2f, 0.08f, 0, 0.4f, 0.16f, 2.3f));
        }
        box.add(box("gold_block", 0, 1.23f, -1.1f, 3.1f, 0.14f, 0.16f));
        box.add(box("gold_block", 0, 0.65f, -1.13f, 0.4f, 0.4f, 0.08f).rotZ(PI / 4));
        lid = bone();
        lid.add(box("dark_oak_planks", 0, 1.05f, 0, 3, 2.1f, 0.22f));
        lid.add(box("light_blue_stained_glass", 0, 1.05f, -0.13f, 2.5f, 1.65f, 0.06f));
        lid.add(box("gold_block", 0, 2.15f, 0, 3.1f, 0.16f, 0.3f));
        drum = bone();
        drum.add(box("stripped_dark_oak_log[axis=x]", 0, 0, 0, 2.4f, 0.42f, 0.42f));
        for (int k = 0; k < 14; k++) {
            float a = k * 2.4f;
            drum.add(box("raw_gold_block", -1.1f + k * 0.17f, sin(a) * 0.25f, cos(a) * 0.25f, 0.09f, 0.1f, 0.1f));
        }
        dancer = bone();
        for (int k = 0; k < 4; k++) {
            float w = 1.15f - k * 0.24f;
            dancer.add(box(k % 2 == 0 ? "light_blue_stained_glass" : "white_stained_glass", 0, 0.55f + k * 0.14f, 0, w, 0.14f, w).rotY(k * PI / 4));
        }
        dancer.add(box("quartz_block", 0.05f, 0.25f, 0, 0.12f, 0.55f, 0.12f));
        dancer.add(box("quartz_block", -0.18f, 0.42f, -0.14f, 0.1f, 0.1f, 0.42f).rotX(0.5));
        dancer.add(box("white_stained_glass", 0, 1.35f, 0, 0.3f, 0.48f, 0.2f));
        dancer.add(box("smooth_quartz", 0, 1.78f, 0, 0.32f, 0.34f, 0.32f));
        dancer.add(box("sea_lantern", 0, 2.01f, 0, 0.18f, 0.12f, 0.18f));
        arms = bone();
        for (int side = -1; side <= 1; side += 2) {
            arms.add(box("quartz_block", side * 0.4f, 0, 0, 0.55f, 0.09f, 0.09f).rotZ(side * 0.25));
            arms.add(box("packed_ice", side * 0.68f, 0.09f, 0, 0.14f, 0.14f, 0.14f));
        }
        rail(fence(0));
    }

    @Override
    public Fence fence(int t) {
        return Fence.circle(0, 0, YARD);
    }

    @Override
    public int duration() {
        return verses[verses.length - 1].until + REST;
    }

    @Override
    protected void play(int t, Frame f) {
        boolean playing = false, jammed = false, hushed = false;
        for (Verse verse : verses) {
            if (t >= verse.plays && t < verse.stops - HUSH) playing = true;
            if (t >= verse.stops - HUSH && t < verse.stops) hushed = true;
            if (t >= verse.stops && t < verse.until) jammed = true;
            if (t == Math.max(1, verse.plays - REST + 1)) f.notice("Dance!", SILVER);
            if (t == verse.stops - HUSH) {
                f.sound("block.note_block.bass", 0, 2, BOX_AT, 4, 0.5f);
                f.sound("block.grindstone.use", 0, 2, BOX_AT, 2, 0.6f);
                f.notice("Stop!", BLOOD);
            }
            if (t == verse.until) f.sound("block.note_block.chime", 0, 2, BOX_AT, 3, 2);
            // A stumble in the tune that means nothing
            if (t == verse.skip) f.sound("block.note_block.chime", 0, 2, BOX_AT, 3, 0.7f);
        }
        float up = smooth(t / 18f);
        float y = -4 * (1 - up);
        int beats = 0;
        for (Verse verse : verses) beats += Math.max(0, Math.min(t, verse.stops - HUSH) - verse.plays);
        float turn = beats * 0.16f;
        on(f, box).at(0, y, BOX_AT);
        on(f, lid).at(0, 1.2f + y, BOX_AT + 1.15f).rotX(0.3);
        on(f, drum).at(0, 1.42f + y, BOX_AT - 0.6f).rotX(turn);
        float wobble = jammed || hushed ? sin(t * 2.2) * 0.06f : 0;
        on(f, dancer).at(wobble, 1.2f + y, BOX_AT + 0.25f).rotY(turn).scale(1.25f);
        on(f, arms).at(wobble, 1.2f + y + 1.35f * 1.25f, BOX_AT + 0.25f).rotY(turn).rotZ(playing ? sin(t * 0.3) * 0.35f : 0).scale(1.25f);
        if (playing && t % 5 == 0) {
            float[] tune = {1.0f, 1.19f, 1.5f, 1.33f, 1.19f, 0.89f, 1.0f, 1.5f};
            f.sound("block.note_block.chime", 0, 3, BOX_AT, 2.5f, tune[(beats / 5) % tune.length]);
            f.particle("NOTE", sin(t) * 1.5f, 3.6f, BOX_AT, 3, 0.4f);
        }
        if (playing && t % 4 == 0) dustRing(f, FROST, 0, 0.12f, 0, 1.4f + (t % 24) * 0.15f, 18);
        if (jammed && t % 4 == 0) dustRing(f, BLOOD, 0, 0.2f, 0, YARD, 36);
    }
}
