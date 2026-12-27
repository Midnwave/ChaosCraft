package com.blockforge.chaoscraft.modes.freezingice.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

import static com.blockforge.chaoscraft.modes.freezingice.attacks.dodge.FrostKit.*;

/**
 * Waves of snow pour across the valley from a different side each time. The only safe ground is in the
 * lee of the big boulders: get behind one before each wave arrives.
 */
public class Avalanche extends ZoneScript {
    private static final float YARD = 10, FROM = -19, TO = 14, SHADOW = 1.4f, LENGTH = 5;
    private static final int CLUMPS = 15;

    private float[] headings;
    private float[][] rocks;
    private Bone[] boulders, clumps;
    private Bone rim;

    @Override
    protected void build() {
        headings = new float[Math.round(stage.option("waves"))];
        float way = (float) (stage.random.nextDouble() * Math.PI * 2);
        for (int i = 0; i < headings.length; i++) {
            headings[i] = way;
            way = wrap(way + (stage.random.nextBoolean() ? 1 : -1) * (1.3f + stage.random.nextFloat() * 1.6f));
        }
        float turn = (float) (stage.random.nextDouble() * Math.PI * 2);
        float s = clamp(stage.size(), 0.85f, 1.2f);
        rocks = new float[5][];
        boulders = new Bone[5];
        for (int i = 0; i < 5; i++) {
            double a = turn + i * Math.PI * 2 / 5;
            rocks[i] = new float[]{sin(a) * 5.4f, cos(a) * 5.4f};
            boulders[i] = bone();
            boulder(boulders[i], 0, 0, 1.25f * s, 2.6f * s);
            spike(boulders[i], 0.4f, 2.4f * s, 0.2f, 0.9f, 0.35f);
        }
        clumps = new Bone[CLUMPS];
        for (int i = 0; i < CLUMPS; i++) {
            Bone clump = clumps[i] = bone();
            float h = 1.4f + (i * 7 % 5) * 0.22f;
            orb(clump, "snow_block", 0, h * 0.55f, -0.5f, 0.85f);
            orb(clump, "white_concrete_powder", 0.3f, h, -0.1f, 0.5f);
            box(clump, "powder_snow", 0, 0.45f, 0.25f, 1.55f, 0.9f, 0.7f).rotY(i * 0.4);
            box(clump, i % 3 == 0 ? "packed_ice" : "stone", -0.4f, h * 0.9f, -0.8f, 0.45f, 0.45f, 0.45f).rotY(i).rotX(i);
        }
        rim = bone();
        FrostKit.rim(rim, YARD + 0.5f);
    }

    private float speed() {
        return 0.45f * clamp(stage.speed(), 0.7f, 1.4f);
    }

    private int period() {
        return (int) ((TO - FROM) / speed()) + 14;
    }

    private int startOf(int i) {
        return stage.warn() + i * period();
    }

    @Override
    public int duration() {
        return startOf(headings.length) + 6;
    }

    @Override
    public Fence fence(int t) {
        return Fence.circle(0, 0, YARD);
    }

    private int wave(int t) {
        for (int i = 0; i < headings.length; i++) {
            if (t >= startOf(i) && t < startOf(i) + period()) return i;
        }
        return -1;
    }

    private float front(int wave, int t) {
        return FROM + (t - startOf(wave)) * speed();
    }

    /** The stretches across the valley that the snow covers when its front is here. */
    private List<float[]> open(float heading, float at) {
        List<float[]> shadows = new ArrayList<>();
        for (float[] rock : rocks) {
            float along = rock[0] * sin(heading) + rock[1] * cos(heading);
            float across = rock[0] * cos(heading) - rock[1] * sin(heading);
            if (at - 0.75f > along && at - 0.75f < along + LENGTH) shadows.add(new float[]{across - SHADOW, across + SHADOW});
        }
        shadows.sort((p, q) -> Float.compare(p[0], q[0]));
        List<float[]> open = new ArrayList<>();
        float from = -11.5f;
        for (float[] shadow : shadows) {
            if (shadow[0] > from) open.add(new float[]{from, shadow[0]});
            from = Math.max(from, shadow[1]);
        }
        if (from < 11.5f) open.add(new float[]{from, 11.5f});
        return open;
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        int w = wave(t);
        if (w < 0) return hits;
        float at = front(w, t);
        if (at > TO - 2) return hits;
        float heading = headings[w];
        for (float[] part : open(heading, at)) {
            float across = (part[0] + part[1]) / 2;
            float mid = at - 0.75f;
            hits.add(new Hit.Rect(sin(heading) * mid + cos(heading) * across,
                    cos(heading) * mid - sin(heading) * across, (part[1] - part[0]) / 2, 0.75f, heading, 0, 3));
        }
        return hits;
    }

    @Override
    protected void show(int t, Frame f) {
        float rise = smooth(t / 20f);
        f.bone(rim).at(0, -1.2f * (1 - rise), 0);
        for (int i = 0; i < 5; i++) f.bone(boulders[i]).at(rocks[i][0], -3.5f * (1 - rise), rocks[i][1]);

        // The next wave piles up at the edge it will come from before it sets off
        int w = wave(t);
        int next = w;
        float at = 0;
        if (w >= 0) at = front(w, t);
        boolean waiting = t < startOf(0);
        if (waiting) {
            next = 0;
            at = FROM + 5 - 5 * smooth((t - startOf(0) + 20) / 20f);
        }
        if (next < 0) {
            for (Bone clump : clumps) f.bone(clump).hide();
            return;
        }
        float heading = headings[next];
        List<float[]> open = open(heading, at);
        for (int i = 0; i < CLUMPS; i++) {
            float across = -10.5f + i * 1.5f;
            boolean covered = false;
            for (float[] part : open) covered |= across >= part[0] - 0.3f && across <= part[1] + 0.3f;
            Frame.State state = f.bone(clumps[i]);
            if (!covered || at > TO - 2 || waiting && t < startOf(0) - 20) {
                state.hide();
                continue;
            }
            float bob = sin(t * 0.5 + i) * 0.12f;
            state.at(sin(heading) * at + cos(heading) * across, bob, cos(heading) * at - sin(heading) * across)
                    .rotY(heading);
            if ((t + i) % 4 == 0 && Math.abs(at) < 12) {
                frost(f, sin(heading) * at + cos(heading) * across, 1.6f,
                        cos(heading) * at - sin(heading) * across, 4, 0.7f);
                f.particle("CLOUD", sin(heading) * (at - 1) + cos(heading) * across, 0.6f,
                        cos(heading) * (at - 1) - sin(heading) * across, 2, 0.5f);
            }
        }
        for (int i = 0; i < headings.length; i++) {
            if (t == Math.max(4, startOf(i) - 20)) {
                f.sound("entity.ravager.roar", -sin(headings[i]) * 12, 3, -cos(headings[i]) * 12, 4f, 0.5f);
                f.sound("entity.lightning_bolt.thunder", -sin(headings[i]) * 12, 3, -cos(headings[i]) * 12, 2f, 0.6f);
                f.notice("Avalanche! Get behind a boulder", 0x9FE8FF);
            }
        }
        if (w >= 0 && t % 6 == 0) {
            f.sound("block.snow.break", sin(heading) * at, 1, cos(heading) * at, 4f, 0.5f);
            f.sound("entity.breeze.wind_burst", sin(heading) * at, 1, cos(heading) * at, 1.5f, 0.5f);
        }
        if (w >= 0 && t % 20 == 0) chill(f, 1, 0, 0, YARD);
    }
}
