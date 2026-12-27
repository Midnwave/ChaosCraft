package com.blockforge.chaoscraft.modes.freezingice.attacks.display;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

import static com.blockforge.chaoscraft.modes.freezingice.attacks.display.IceShapes.*;

/**
 * Two drowned children of the lake turn a long chain and make you skip it. Jump every turn, and do not
 * step out of the game: the water takes whoever stops playing.
 */
public class DrownedSkipping extends ZoneScript {
    private static final float HANDS = 6.9f, HIGH = 2.8f, SWING = 2.7f, EDGE = 2.0f;
    private static final int LEAD = 36, LINKS = 12;

    private int period, turns;
    private int[] starts;
    private float[] rows;
    private boolean[] placed;
    private Bone left, right, rim;
    private final Bone[] links = new Bone[LINKS];
    private final Bone[] edges = new Bone[2];

    @Override
    protected void build() {
        period = Math.max(26, Math.round(stage.option("turn-ticks") / stage.speed()));
        turns = Math.round(stage.option("turns"));
        int verses = Math.round(stage.option("verses"));
        starts = new int[verses];
        rows = new float[verses];
        placed = new boolean[verses];
        for (int v = 0; v < verses; v++) starts[v] = stage.warn() + LEAD + v * (turns * period + LEAD + 6);
        float s = clamp(stage.size(), 0.85f, 1.2f);

        left = drowned(s);
        right = drowned(s);
        for (int i = 0; i < LINKS; i++) bar(links[i] = bone(), i % 2 == 0 ? "iron_block" : "dark_prismarine", 0.2f);
        for (int side = 0; side < 2; side++) {
            edges[side] = bone();
            for (float x = -6; x <= 6; x += 1.5f) {
                box(edges[side], "blue_stained_glass", x, 0.06f, 0, 1.3f, 0.08f, 0.35f);
                spike(edges[side], x + 0.7f, 0, 0, 0.45f, 0.18f);
            }
        }
        rim = bone();
        IceShapes.rimBox(rim, 5.8f, 7.3f);
    }

    private Bone drowned(float s) {
        Bone body = bone();
        box(body, "dark_prismarine", 0, 0.55f * s, 0, 0.7f * s, 1.1f * s, 0.6f * s);
        box(body, "prismarine_bricks", 0, 1.6f * s, 0, 1.0f * s, 1.0f * s, 0.6f * s);
        box(body, "prismarine", 0, 2.5f * s, 0, 0.75f * s, 0.75f * s, 0.75f * s);
        box(body, "sea_lantern", -0.18f * s, 2.55f * s, 0.39f * s, 0.16f, 0.12f, 0.05f).glow(0x66FFEE);
        box(body, "sea_lantern", 0.18f * s, 2.55f * s, 0.39f * s, 0.16f, 0.12f, 0.05f).glow(0x66FFEE);
        box(body, "black_concrete", 0, 2.3f * s, 0.39f * s, 0.3f, 0.14f, 0.05f);
        for (int i = 0; i < 5; i++) {
            float x = (i - 2) * 0.18f * s;
            box(body, "dried_kelp_block", x, 2.55f * s - (i % 2) * 0.2f, -0.38f * s, 0.12f, 0.8f * s, 0.08f);
            icicle(body, x * 2, 1.15f * s, 0.25f * s, 0.4f + (i % 3) * 0.15f, 0.14f);
        }
        beam(body, "prismarine", 0.5f * s, 2.0f * s, 0, 0, HIGH, 0.8f * s, 0.26f);
        beam(body, "prismarine", -0.5f * s, 2.0f * s, 0, 0, HIGH, 0.8f * s, 0.26f);
        box(body, "snow_block", 0, 2.95f * s, 0, 0.8f * s, 0.14f, 0.8f * s);
        return body;
    }

    private int end(int v) {
        return starts[v] + turns * period;
    }

    @Override
    public int duration() {
        return end(starts.length - 1) + 20;
    }

    @Override
    public Fence fence(int t) {
        return Fence.box(0, 0, 5.5f, 7);
    }

    @Override
    protected int lead() {
        return LEAD;
    }

    /** The angle of the chain: nothing is overhead, half a turn is on the floor. */
    private float angle(int v, int t) {
        return (float) (Math.PI * 2 * (t - starts[v]) / period);
    }

    private float height(float angle) {
        return HIGH + SWING * cos(angle);
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        for (int v = 0; v < starts.length; v++) {
            if (!placed[v] || t < starts[v] || t >= end(v)) continue;
            float a = angle(v, t);
            float y = height(a);
            float z = rows[v] + SWING * sin(a);
            if (y < 0.7f) hits.add(new Hit.Lane(-6.4f, z, 6.4f, z, 0.4f, 0, Math.max(0.25f, Math.min(0.65f, y + 0.3f))));
            for (int side = -1; side <= 1; side += 2) {
                hits.add(new Hit.Rect(0, rows[v] + side * (EDGE + 6), 8, 6, 0, 0, 3));
            }
        }
        return hits;
    }

    @Override
    protected void show(int t, Frame f) {
        float rise = smooth(t / 20f);
        f.bone(rim).at(0, -1.2f * (1 - rise), 0);
        int verse = 0;
        for (int v = 0; v < starts.length; v++) {
            if (t == starts[v] - LEAD) {
                Actor prey = stage.actors.get(v % stage.actors.size());
                rows[v] = clamp(prey.pos.z, -4.5f, 4.5f);
                placed[v] = true;
                replan();
                f.sound("entity.drowned.ambient", 0, 2, rows[v], 4f, 0.6f);
                f.sound("block.note_block.chime", 0, 2, rows[v], 3f, 0.7f);
            }
            if (t >= starts[v] - LEAD) verse = v;
        }
        if (t < starts[0] - LEAD) {
            rows[0] = 0;
        }
        // The players walk to their new places
        float walk = smooth((t - starts[verse] + LEAD) / 20f);
        float zc = verse == 0 ? rows[0] : lerp(rows[verse - 1], rows[verse], walk);
        f.bone(left).at(-HANDS, -3.2f * (1 - rise), zc - 0.8f * clamp(stage.size(), 0.85f, 1.2f)).rotY(0);
        f.bone(right).at(HANDS, -3.2f * (1 - rise), zc + 0.8f * clamp(stage.size(), 0.85f, 1.2f)).rotY(Math.PI);

        boolean turning = t >= starts[verse] && t < end(verse);
        float a = turning ? angle(verse, t) : 0;
        float low = turning ? height(a) : HIGH + SWING;
        float swayZ = turning ? SWING * sin(a) : 0;
        float px = -HANDS, py = HIGH, pz = zc;
        for (int i = 0; i < LINKS; i++) {
            float x = -HANDS + (i + 1) * HANDS * 2 / LINKS;
            float bow = 1 - (float) Math.pow(x / HANDS, 10);
            float y = lerp(HIGH, low, bow), z = zc + swayZ * bow;
            stretch(f, links[i], px, py, pz, x, y, z);
            if (turning && low < 0.7f && i % 2 == 0) frost(f, x, 0.2f, z, 3, 0.3f);
            px = x;
            py = y;
            pz = z;
        }
        for (int side = 0; side < 2; side++) {
            Frame.State edge = f.bone(edges[side]).at(0, 0, zc + (side == 0 ? -EDGE : EDGE));
            if (!turning) edge.scale(1, 0.15f, 1);
            if (turning && t % 6 == 0) {
                for (float x = -5; x <= 5; x += 2.5f) {
                    f.particle("BUBBLE_POP", x, 0.3f, zc + (side == 0 ? -EDGE - 1 : EDGE + 1), 3, 0.5f);
                    f.particle("SPLASH", x, 0.2f, zc + (side == 0 ? -EDGE - 2 : EDGE + 2), 4, 0.6f);
                }
            }
        }
        if (turning) {
            int beat = (t - starts[verse]) % period;
            if (beat == period / 2) {
                f.sound("block.chain.hit", 0, 0.5f, zc, 4f, 0.6f);
                f.sound("block.note_block.hat", 0, 1, zc, 3f, 0.8f);
                chill(f, 1, 0, zc, 6);
            }
            if (beat == 0) f.sound("entity.player.attack.sweep", 0, 4, zc, 2f, 0.6f);
        }
        if (t == 4) f.notice("Skip the chain. Stay between the ice", 0x9FE8FF);
    }
}
