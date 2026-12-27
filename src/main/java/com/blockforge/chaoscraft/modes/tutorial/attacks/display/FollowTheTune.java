package com.blockforge.chaoscraft.modes.tutorial.attacks.display;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.List;

/**
 * A giant xylophone. The floating mallet plays a little tune; then you punch the bars in the same
 * order, hopping the rings from the big drum in the middle. A wrong note and it plays it again.
 */
class FollowTheTune extends ToyJob {
    private static final float ARC = 6.2f;
    /** Behind the bars, so a ring is never born under anyone's feet. */
    private static final float DRUM_Z = 9.2f;
    private static final int NOTE_TICKS = 16;

    private Bone frame, mallet, drum;
    private Bone[] keys, glows;
    private int bars, notes, tunes, gap;
    private int[][] tune;
    private int playing, progress, listenFrom, turnFrom, struck = -100;
    private int cue;
    private int cueBar;

    @Override
    protected void make() {
        bars = Math.round(stage.option("bars"));
        notes = Math.round(stage.option("notes"));
        tunes = Math.round(stage.option("tunes"));
        gap = beat(stage.option("ring-gap"), 34);
        tune = new int[tunes][];
        for (int n = 0; n < tunes; n++) {
            tune[n] = new int[notes + n];
            int last = -1;
            for (int i = 0; i < tune[n].length; i++) {
                int bar = stage.random.nextInt(bars);
                if (bar == last) bar = (bar + 1 + stage.random.nextInt(bars - 1)) % bars;
                tune[n][i] = last = bar;
            }
        }
        listen(Math.max(8, stage.warn() - 24));

        frame = bone();
        keys = new Bone[bars];
        glows = new Bone[bars];
        for (int i = 0; i < bars; i++) {
            float[] p = bar(i);
            double a = Math.atan2(p[0], p[1]);
            float length = 2.3f - i * 1.1f / bars;
            float wide = 6.2f * 1.9f / bars;
            Bone key = bone();
            // Built facing +z, turned to face the middle
            key.add(Toy.box(Toy.BRIGHT[i], 0, 0.95f, 0, Math.min(1.7f, wide), 0.3f, length));
            key.add(Toy.box("iron_block", 0, 1.12f, length * 0.36f, 0.18f, 0.08f, 0.18f));
            key.add(Toy.box("iron_block", 0, 1.12f, -length * 0.36f, 0.18f, 0.08f, 0.18f));
            keys[i] = key;
            glows[i] = bone().add(Toy.box("sea_lantern", 0, 1.13f, 0, 0.55f, 0.06f, length * 0.5f));
            for (int k = -1; k <= 1; k += 2) {
                frame.add(Toy.box("dark_oak_planks", sin(a) * (ARC + k * 0.6f), 0.4f, cos(a) * (ARC + k * 0.6f), 0.3f, 0.8f, 0.3f)
                        .rotY(a));
            }
        }
        for (int i = 0; i < bars - 1; i++) {
            float[] p = bar(i);
            float[] q = bar(i + 1);
            for (int k = -1; k <= 1; k += 2) {
                float s = 1 + k * 0.6f / ARC;
                frame.add(Toy.beam("stripped_oak_log", p[0] * s, 0.72f, p[1] * s, q[0] * s, 0.72f, q[1] * s, 0.18f));
            }
        }
        mallet = bone();
        mallet.add(Toy.beam("stripped_birch_log", 0, 0.5f, 0, 0, 2.4f, -1.2f, 0.22f));
        Toy.ball(mallet, "red_wool", 0, 0.45f, 0, 0.45f);
        drum = bone();
        Toy.disc(drum, "red_concrete", 0, 0.12f, 0, 1.1f, 0.24f);
        Toy.disc(drum, "white_concrete", 0, 0.27f, 0, 0.85f, 0.06f);
    }

    private void listen(int from) {
        listenFrom = from;
        turnFrom = from + 12 + tune[playing].length * beat(NOTE_TICKS, 11);
        progress = 0;
    }

    private float[] bar(int i) {
        double a = Math.toRadians(-70 + 140.0 * i / (bars - 1));
        return new float[]{sin(a) * ARC, cos(a) * ARC};
    }

    @Override
    protected float yardRadius() {
        return 9.5f;
    }

    @Override
    protected int window() {
        int total = 100;
        for (int[] one : tune) total += one.length * 55 + 60;
        return total;
    }

    @Override
    protected String task() {
        return "Play the tune back";
    }

    @Override
    protected List<Hit> hazards(int t) {
        int first = stage.warn() + 4;
        if (t < first) return List.of();
        // Well over a sprint, so it cannot run along at your heels
        float speed = 0.44f * stage.speed();
        float radius = 0.8f + ((t - first) % gap) * speed;
        return radius > 20 ? List.of() : List.of(new Hit.Ring(0, DRUM_Z, radius, 0.45f, 0, 0.45f));
    }

    @Override
    public void onStrike(String id, Actor by) {
        if (playing >= tunes || now < turnFrom || now - struck < 9 || !id.startsWith("bar")) return;
        struck = now;
        int bar = Integer.parseInt(id.substring(3));
        cueBar = bar;
        if (bar != tune[playing][progress]) {
            cue = -1;
            listen(now + 10);
            return;
        }
        cue = 1;
        progress++;
        if (progress == tune[playing].length) {
            playing++;
            cue = 2;
            if (playing < tunes) listen(now + 20);
        }
    }

    @Override
    protected boolean done() {
        return playing >= tunes;
    }

    private static float pitch(int bar) {
        return 0.7f + bar * 0.2f;
    }

    @Override
    protected void show(int t, Frame f) {
        float down = sunk(t);
        f.bone(frame).at(0, -down, 0);
        int lit = -1;
        boolean demo = !succeeded() && t >= listenFrom && t < turnFrom && playing < tunes;
        int beats = beat(NOTE_TICKS, 11);
        if (demo) {
            int u = t - listenFrom - 6;
            int i = u < 0 ? 0 : Math.min(tune[playing].length - 1, u / beats);
            float[] p = bar(tune[playing][i]);
            int into = u - i * beats;
            float bounce = u < 0 ? 1 : clamp01(Math.abs(into - beats / 2f) / (beats / 2f));
            f.bone(mallet).at(p[0], 1.2f + bounce * 1.3f, p[1]).rotY(Math.atan2(p[0], p[1]));
            if (u >= 0 && into == beats / 2 && u < tune[playing].length * beats) {
                f.sound("block.note_block.xylophone", p[0], 1, p[1], 3f, pitch(tune[playing][i]));
                f.particle("NOTE", p[0], 2, p[1], 3, 0.3f);
            }
            if (u >= 0 && Math.abs(into - beats / 2) <= 3 && u < tune[playing].length * beats) lit = tune[playing][i];
        } else {
            // Waiting over the drum, and coming down on it for each ring
            int since = t - stage.warn() - 4;
            float raise = !succeeded() && since >= 0 ? clamp01(Math.min(since % gap, gap - since % gap) / 10f) : 1;
            f.bone(mallet).at(0, 0.3f + raise * 2.6f - down, DRUM_Z);
        }
        if (!succeeded() && t - struck < 8 && struck >= 0) lit = cueBar;
        if (succeeded()) lit = ((t - succeededAt()) / 3) % bars;
        int since = t - stage.warn() - 4;
        float thump = !succeeded() && since >= 0 && since % gap < 4 ? 0.7f : 1;
        f.bone(drum).at(0, -down, DRUM_Z).scale(1, thump, 1);
        if (!succeeded() && since >= 0 && since % gap == 0 && t < deadline()) {
            f.sound("block.note_block.basedrum", 0, 0, DRUM_Z, 3f, 0.6f);
            f.particle("CLOUD", 0, 0.3f, DRUM_Z, 8, 0.8f);
        }
        for (int i = 0; i < bars; i++) {
            float[] p = bar(i);
            double a = Math.atan2(p[0], p[1]);
            float press = lit == i ? -0.14f : 0;
            f.bone(keys[i]).at(p[0], press - down, p[1]).rotY(a);
            if (lit == i) f.bone(glows[i]).at(p[0], press - down, p[1]).rotY(a);
            else hide(f, glows[i]);
            if (!succeeded() && !demo && t >= turnFrom && t < deadline()) f.target("bar" + i, p[0], 1.1f, p[1], 0.8f);
        }
        if (!succeeded() && t == listenFrom) f.notice("Listen...", 0x80C0FF);
        if (!succeeded() && t == turnFrom) {
            f.notice("Your turn!", 0x80FF80);
            f.sound("block.note_block.chime", 0, 2, ARC, 3f, 1.6f);
        }
        if (cue != 0) {
            float[] p = bar(cueBar);
            if (cue > 0) {
                f.sound("block.note_block.xylophone", p[0], 1, p[1], 3f, pitch(cueBar));
                f.particle("NOTE", p[0], 1.8f, p[1], 5, 0.4f);
                if (cue == 2) Toy.confetti(f, 0, 3, ARC - 1, 15);
            } else {
                f.sound("block.note_block.didgeridoo", p[0], 1, p[1], 3f, 0.6f);
                f.particle("SMOKE", p[0], 1.5f, p[1], 20, 0.4f);
                f.notice("Not quite, listen again", 0xFF9060);
            }
            cue = 0;
        }
    }

    @Override
    protected Coach goal(int t, Actor me) {
        if (playing >= tunes || t < turnFrom) return Coach.go(0, -0.5f, "Listen to the tune");
        int bar = tune[playing][progress];
        float[] p = bar(bar);
        Coach go = Coach.run(p[0] * 0.66f, p[1] * 0.66f, "Play the next note");
        return me.distanceXZ(p[0], p[1]) <= 3f ? go.lookingAt(p[0], p[1]).striking("bar" + bar) : go;
    }
}
