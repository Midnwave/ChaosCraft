package com.blockforge.chaoscraft.modes.freezingice.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

import static com.blockforge.chaoscraft.modes.freezingice.attacks.dodge.FrostKit.*;

/**
 * Crevasses split the floor from rim to rim, each one straight through wherever you are. They stay
 * open for a while, so where you step aside decides how much floor you have left.
 */
public class CrevasseWeb extends ZoneScript {
    private static final float RIM = 8.5f;

    private float[][] cracks;
    private Bone[] bones;
    private Bone rim;

    @Override
    protected void build() {
        int count = Math.round(stage.option("cracks"));
        cracks = new float[count][];
        bones = new Bone[count];
        for (int c = 0; c < count; c++) {
            Bone crack = bones[c] = bone();
            float side = 0;
            for (int i = 0; i < 14; i++) {
                float next = i == 13 ? 0 : (stage.random.nextFloat() - 0.5f) * 0.7f;
                float x = (side + next) / 2;
                float z = (i + 0.5f) / 14;
                box(crack, "black_concrete", x, 0.03f, z, 0.85f, 0.06f, 1f / 14 * 1.15f);
                box(crack, "blue_ice", x - 0.6f, 0.14f, z, 0.24f, 0.28f, 1f / 14);
                box(crack, i % 3 == 0 ? "snow_block" : "packed_ice", x + 0.6f, 0.12f, z, 0.24f, 0.24f, 1f / 14);
                side = next;
            }
        }
        rim = bone();
        FrostKit.rim(rim, RIM);
    }

    private int interval() {
        return Math.max(22, Math.round(28 / stage.speed()));
    }

    private int lockAt(int c) {
        return stage.warn() + c * interval();
    }

    private int opens(int c) {
        return lockAt(c) + lead();
    }

    private int closes(int c) {
        return opens(c) + interval() * 2;
    }

    @Override
    public int duration() {
        return closes(cracks.length - 1) + 14;
    }

    @Override
    public Fence fence(int t) {
        return Fence.circle(0, 0, RIM - 0.6f);
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        for (int c = 0; c < cracks.length; c++) {
            if (cracks[c] != null && t >= opens(c) && t < closes(c)) {
                float[] a = cracks[c];
                hits.add(new Hit.Lane(a[0], a[1], a[2], a[3], 1.24f, 0, 0.6f));
            }
        }
        return hits;
    }

    /**
     * A chord of the rim through the player. Directions that would leave nowhere to step are thrown
     * out, so there is always a way off the new crack without wading through an open one. A player
     * already hemmed in gets a breather instead: no crack this time.
     */
    private float[] fair(int c, float x, float z) {
        for (int tries = 0; tries < 40; tries++) {
            float[] crack = through(x, z);
            if (escape(c, crack, x, z)) return crack;
        }
        return null;
    }

    private boolean escape(int c, float[] crack, float x, float z) {
        for (float r = 1.25f; r <= 2.75f; r += 0.5f) {
            for (int i = 0; i < 16; i++) {
                float ex = x + sin(i * Math.PI / 8) * r, ez = z + cos(i * Math.PI / 8) * r;
                if (length(ex, ez) > RIM - 1.3f || fromLine(ex, ez, crack[0], crack[1], crack[2], crack[3]) < 1.3f) continue;
                boolean clear = true;
                for (int d = 0; d < c && clear; d++) {
                    float[] o = cracks[d];
                    if (o == null || closes(d) <= lockAt(c)) continue;
                    float here = fromLine(x, z, o[0], o[1], o[2], o[3]);
                    boolean standing = here < 0.95f;
                    if (standing && opens(d) <= lockAt(c)) return false;
                    // Beside a line, the way out may not lead back across it. On one that has not split yet,
                    // they walk off it anyway, so only where they end up matters
                    float keep = standing ? -1 : Math.min(1.15f, here - 0.03f);
                    for (int s = 0; s <= 8 && clear; s++) {
                        float far = fromLine(x + (ex - x) * s / 8, z + (ez - z) * s / 8, o[0], o[1], o[2], o[3]);
                        clear = far > (s == 8 ? 1.15f : keep);
                    }
                }
                if (clear) return true;
            }
        }
        return false;
    }

    /** A chord of the rim through a spot, in a random direction. */
    private float[] through(float x, float z) {
        float far = length(x, z);
        if (far > RIM - 1) {
            x *= (RIM - 1) / far;
            z *= (RIM - 1) / far;
        }
        double a = stage.random.nextDouble() * Math.PI;
        float dx = sin(a), dz = cos(a);
        float along = x * dx + z * dz;
        float half = (float) Math.sqrt(Math.max(0, along * along - (x * x + z * z - RIM * RIM)));
        float back = -along - half, on = -along + half;
        return new float[]{x + dx * back, z + dz * back, x + dx * on, z + dz * on};
    }

    @Override
    protected void show(int t, Frame f) {
        f.bone(rim).at(0, -1.2f * (1 - smooth(t / 14f)), 0);
        for (int c = 0; c < cracks.length; c++) {
            if (t == lockAt(c) && (cracks[c] = fair(c, stage.target.pos.x, stage.target.pos.z)) != null) {
                replan();
                f.sound("block.deepslate.break", cracks[c][0], 0.5f, cracks[c][1], 3f, 0.6f);
                f.sound("block.glass.hit", stage.target.pos.x, 0.5f, stage.target.pos.z, 3f, 0.5f);
            }
            Frame.State state = f.bone(bones[c]);
            if (cracks[c] == null || t >= closes(c) + 8) {
                state.hide();
                continue;
            }
            float[] a = cracks[c];
            float len = length(a[2] - a[0], a[3] - a[1]);
            float run = smooth((t - lockAt(c)) / (lead() * 0.7f));
            float wide = t < opens(c) ? 0.16f : 1 - smooth((t - closes(c)) / 8f);
            state.at(a[0], 0, a[1]).rotY(heading(a[2] - a[0], a[3] - a[1])).scale(wide, t < opens(c) ? 0.5f : 1, len * run);
            if (t == opens(c)) {
                f.sound("block.glass.break", (a[0] + a[2]) / 2, 0.5f, (a[1] + a[3]) / 2, 3f, 0.5f);
                f.sound("entity.generic.explode", (a[0] + a[2]) / 2, 0.5f, (a[1] + a[3]) / 2, 1f, 1.4f);
                for (int i = 1; i < 8; i++) {
                    shatter(f, a[0] + (a[2] - a[0]) * i / 8, 0.3f, a[1] + (a[3] - a[1]) * i / 8);
                }
                chill(f, 2, 0, 0, RIM);
            }
            if (t >= opens(c) && t < closes(c) && t % 6 == c % 6) {
                float s = stage.random.nextFloat();
                f.particle("CLOUD", a[0] + (a[2] - a[0]) * s, 0.3f, a[1] + (a[3] - a[1]) * s, 3, 0.3f);
            }
        }
    }

    @Override
    public int immunityTicks() {
        return 15;
    }
}
