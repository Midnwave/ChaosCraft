package com.blockforge.chaoscraft.modes.bluemoon.attacks.display;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

import static com.blockforge.chaoscraft.modes.bluemoon.attacks.display.MoonKit.*;

/**
 * A harp taller than a house plays itself. Every pluck rolls a curved wave down the yard: gold ones skim
 * the floor, violet ones fly at head height, and blue ones are solid but for one gap.
 */
final class MoonHarp extends ZoneScript {
    private static final float HARP = 12;
    private static final int LOW = 0, HIGH = 1, GAP = 2;
    private static final int PIECES = 22;
    private static final String[] BLOCKS = {"gold_block", "amethyst_block", "blue_ice"};
    private static final int[] COLOURS = {GOLD, VIOLET, TIDE};

    private Bone harp;
    private final Bone[] strings = new Bone[9];
    private final Bone[][] waves = new Bone[3][PIECES * 2];
    private int[] kind, born;
    private float[] gap;
    private float speed;

    @Override
    protected void build() {
        int count = Math.round(stage.option("plucks"));
        int every = Math.max(22, Math.round(stage.option("gap-ticks") / stage.speed()));
        speed = 0.32f * clamp(stage.speed(), 0.8f, 1.35f);
        kind = new int[count];
        born = new int[count];
        gap = new float[count];
        float last = PI;
        for (int i = 0; i < count; i++) {
            born[i] = stage.warn() + i * every;
            kind[i] = i < 3 ? i : stage.random.nextInt(3);
            float next = PI + (stage.random.nextFloat() - 0.5f) * 0.9f;
            // Near enough the last one to be walked to in time
            gap[i] = clamp(next, last - 0.32f, last + 0.32f);
            last = gap[i];
        }

        float s = stage.size();
        harp = bone();
        harp.add(box("gold_block", -3.6f * s, 3.6f * s, 0, 0.7f, 7.2f * s, 0.7f));
        harp.add(box("chiseled_quartz_block", -3.6f * s, 7.4f * s, 0, 1f, 0.5f, 1f));
        orb(harp, "sea_lantern", 0.45f, -3.6f * s, 8f * s, 0);
        for (int i = 0; i < 9; i++) {
            float x = -3.2f * s + i * 0.8f * s, y = 7f * s - sin(i / 8f * PI) * 0.9f - i * 0.28f;
            float nx = x + 0.8f * s, ny = 7f * s - sin((i + 1) / 8f * PI) * 0.9f - (i + 1) * 0.28f;
            beam(harp, "gold_block", x, y, 0, nx, ny, 0, 0.45f);
        }
        beam(harp, "dark_oak_planks", -3.6f * s, 0.4f, 0, 3.8f * s, 4.8f * s, 0, 0.9f);
        beam(harp, "gold_block", -3.6f * s, 0.9f, 0, 3.8f * s, 5.3f * s, 0, 0.25f);
        for (int i = 0; i < strings.length; i++) {
            float x = -2.8f * s + i * 0.75f * s;
            float foot = 0.6f + (x + 3.6f * s) * (4.4f * s / (7.4f * s)), head = 6.8f * s - i * 0.3f;
            strings[i] = bone();
            strings[i].add(box("end_rod", x, (foot + head) / 2, 0, 0.45f, Math.max(0.5f, head - foot), 0.45f));
        }
        for (int k = 0; k < 3; k++) {
            float y = k == HIGH ? 2.05f : k == LOW ? 0.3f : 1.1f;
            for (int i = 0; i < PIECES * 2; i++) {
                waves[k][i] = bone();
                waves[k][i].add(box(BLOCKS[k], 0, y, 0, 1f, k == GAP ? 2.1f : 0.5f, 0.3f));
            }
        }
        rail(fence(0));
    }

    @Override
    public Fence fence(int t) {
        return Fence.box(0, 0, 6.5f, 8);
    }

    @Override
    public int duration() {
        return born[born.length - 1] + Math.round(22 / speed) + 10;
    }

    private float radius(int i, int t) {
        return (t - born[i]) * speed;
    }

    /** The stretches of arc a wave covers, as headings from the harp. */
    private List<float[]> arcs(int i, float r) {
        if (kind[i] != GAP) return List.of(new float[]{PI - 1.25f, PI + 1.25f});
        float half = 1.35f / Math.max(4, r);
        return List.of(new float[]{PI - 1.25f, gap[i] - half}, new float[]{gap[i] + half, PI + 1.25f});
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        for (int i = 0; i < kind.length; i++) {
            float r = radius(i, t);
            if (r < 1 || r > 22) continue;
            float low = kind[i] == HIGH ? 1.6f : 0, top = kind[i] == LOW ? 0.55f : kind[i] == HIGH ? 2.6f : 2.2f;
            for (float[] arc : arcs(i, r)) hits.add(new Hit.Sector(0, HARP, r - 0.3f, r + 0.3f, arc[0], arc[1], low, top));
        }
        return hits;
    }

    /** Hold the middle of the yard, shifting only to meet the next gap, and hop or duck as waves arrive. */
    @Override
    public Coach coach(int t, Actor me) {
        float x = me.pos.x, z = -1;
        for (int i = 0; i < kind.length; i++) {
            if (kind[i] != GAP || radius(i, t) > Math.hypot(me.pos.x, me.pos.z - HARP) + 0.8f) continue;
            x = sin(gap[i]) * 13;
            z = HARP + cos(gap[i]) * 13;
            break;
        }
        boolean jump = false, duck = false;
        float dx = x - me.pos.x, dz = z - me.pos.z, left = (float) Math.hypot(dx, dz);
        float step = left > 0.001f ? Math.min(0.28f, left) / left : 0;
        Actor probe = new Actor(me.id);
        for (int k = 0; k <= 2; k++) {
            probe.pos.set(me.pos.x + dx * step * (k + 1), 0, me.pos.z + dz * step * (k + 1));
            for (Hit hit : at(t + k)) {
                if (!(hit instanceof Hit.Sector wave) || wave.yMax() > 0.6f && wave.yMin() < 1.5f) continue;
                if (!HitMath.touches(wave, null, probe, List.of())) continue;
                if (wave.yMin() >= 1.5f) duck = true;
                else if (k > 0) jump = me.air <= 0.001f;
            }
        }
        return new Coach(x, z, jump, duck, true, jump ? "Jump!" : duck ? "Duck!" : "Line up with the next gap");
    }

    @Override
    protected void show(int t, Frame f) {
        float rise = smooth(t / 24f);
        f.bone(harp).at(0, -9 * (1 - rise), HARP);
        for (int i = 0; i < strings.length; i++) {
            float shake = 0;
            for (int k = 0; k < born.length; k++) {
                int since = t - born[k];
                if (since >= -8 && since < 10 && (k * 4 + 1) % strings.length == i) shake = 0.25f * sin(t * 2.8) * (1 - since / 10f);
            }
            f.bone(strings[i]).at(shake, -9 * (1 - rise), HARP);
        }
        int[] used = new int[3];
        for (int i = 0; i < kind.length; i++) {
            int k = kind[i];
            if (t == born[i] - 8) {
                f.sound("block.note_block.harp", 0, 4, HARP, 5f, 0.6f + k * 0.45f);
                f.particle("NOTE", -2.8f + (i * 4 + 1) % 9 * 0.75f, 4, HARP - 0.6f, 6, 0.5f);
                dustRing(f, COLOURS[k], 0, 4, HARP - 0.7f, 1.4f, 16);
            }
            float r = radius(i, t);
            if (r < 1 || r > 22) continue;
            for (float[] arc : arcs(i, r)) {
                float span = arc[1] - arc[0];
                int pieces = Math.max(1, Math.min(PIECES * 2 - used[k], Math.round(span * r / 1.1f)));
                for (int p = 0; p < pieces && used[k] < PIECES * 2; p++) {
                    float a = arc[0] + span * (p + 0.5f) / pieces;
                    float x = sin(a) * r, z = HARP + cos(a) * r;
                    // Only as far as the yard: beyond it there is nobody to see it
                    if (Math.abs(x) > 8.5f || z < -10) continue;
                    on(f, waves[k][used[k]++]).at(x, 0, z).rotY(a).scale(span * r / pieces, 1, 1);
                }
                if (t % 6 == 0) {
                    for (int p = 0; p < 5; p++) {
                        float a = arc[0] + span * (p + 0.5f) / 5;
                        f.dust(COLOURS[k], sin(a) * r, k == HIGH ? 2.1f : 0.5f, HARP + cos(a) * r, 2, 0.2f, 1.3f);
                    }
                }
            }
        }
        for (int k = 0; k < 3; k++) {
            for (int i = used[k]; i < PIECES * 2; i++) f.bone(waves[k][i]).hide();
        }
        if (t == 2) f.sound("block.note_block.harp", 0, 4, HARP, 5f, 0.5f);
    }

    @Override
    protected int warningColour() {
        return SILVER;
    }
}
