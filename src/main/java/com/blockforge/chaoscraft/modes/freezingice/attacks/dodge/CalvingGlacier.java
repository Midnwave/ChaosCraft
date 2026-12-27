package com.blockforge.chaoscraft.modes.freezingice.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

import static com.blockforge.chaoscraft.modes.freezingice.attacks.dodge.FrostKit.*;

/**
 * A wall of glacier calves. Three of its six pillars crack and come crashing down, then the wave they
 * throw up rolls back across the floor: read the cracks, stand in a clear gap, hop the wave.
 */
public class CalvingGlacier extends ZoneScript {
    private static final float WIDE = 2.5f, WALL = 8, TALL = 10, BACK = -6;
    private static final int COLUMNS = 6;

    private boolean[][] falls;
    private final Bone[] slabs = new Bone[COLUMNS], cracks = new Bone[COLUMNS];
    private Bone wall, wave, rim;

    @Override
    protected void build() {
        falls = new boolean[Math.round(stage.option("calvings"))][COLUMNS];
        int count = Math.round(stage.option("pillars"));
        for (int i = 0; i < falls.length; i++) {
            int chosen = 0;
            while (chosen < count) {
                int c = stage.random.nextInt(COLUMNS);
                if (!falls[i][c]) {
                    falls[i][c] = true;
                    chosen++;
                }
            }
        }
        for (int c = 0; c < COLUMNS; c++) {
            // Hinged at the foot, standing up; it swings down toward -z
            Bone slab = slabs[c] = bone();
            box(slab, "packed_ice", 0, TALL / 2, 0.5f, WIDE - 0.12f, TALL, 1.0f);
            box(slab, c % 2 == 0 ? "blue_ice" : "ice", 0, TALL * 0.55f, -0.08f, WIDE * 0.6f, TALL * 0.8f, 0.2f);
            box(slab, "snow_block", 0, TALL + 0.15f, 0.45f, WIDE - 0.1f, 0.3f, 1.15f);
            box(slab, "light_blue_stained_glass", WIDE * 0.28f, TALL * 0.3f, -0.15f, 0.3f, TALL * 0.4f, 0.2f).rotZ(0.12);
            icicle(slab, -0.6f, TALL * 0.7f, -0.2f, 1.6f, 0.3f);
            icicle(slab, 0.5f, TALL * 0.95f, -0.2f, 1.1f, 0.25f);
            Bone crack = cracks[c] = bone();
            float y = 0.1f;
            for (int k = 0; k < 6; k++) {
                box(crack, "black_concrete", (k % 2 == 0 ? 0.25f : -0.25f), y + 0.6f, -0.2f, 0.16f, 1.5f, 0.06f)
                        .rotZ(k % 2 == 0 ? 0.45 : -0.45);
                y += 1.25f;
            }
            box(crack, "redstone_block", 0, TALL * 0.82f, -0.25f, 0.55f, 0.55f, 0.06f).rotZ(Math.PI / 4).glow(0xFF4040);
        }
        wall = bone();
        for (int side = -1; side <= 1; side += 2) {
            box(wall, "packed_ice", side * (WIDE * 3 + 1), 4.5f, WALL + 0.6f, 2, 9, 2);
            cluster(wall, side * (WIDE * 3 + 1), WALL - 1, 3.2f, 1);
        }
        for (int i = -7; i <= 7; i++) {
            box(wall, "snow_block", i * 1.1f, 1.4f + Math.abs(i % 3) * 0.6f, WALL + 2,
                    1.3f, 2.8f + Math.abs(i % 3) * 1.2f, 1.6f);
        }
        wave = bone();
        for (int i = -7; i <= 7; i++) {
            orb(wave, i % 2 == 0 ? "snow_block" : "white_concrete_powder", i * 1.05f, 0.2f, 0, 0.45f);
            box(wave, "powder_snow", i * 1.05f, 0.3f, 0.2f, 0.9f, 0.5f, 0.4f).rotY(i);
        }
        rim = bone();
        rimBox(rim, WIDE * 3 + 0.2f, 7);
        for (var part : rim.parts) part.center.z += 1;
    }

    private int period() {
        return lead() + Math.max(46, Math.round(56 / stage.speed()));
    }

    private int fallAt(int i) {
        return stage.warn() + lead() + i * period();
    }

    @Override
    public int duration() {
        return fallAt(falls.length - 1) + 68;
    }

    @Override
    public Fence fence(int t) {
        return Fence.box(0, 1, WIDE * 3, 6.8f);
    }

    private float x(int c) {
        return (c - (COLUMNS - 1) / 2f) * WIDE;
    }

    private float waveAt(int i, int t) {
        return WALL - 0.4f - (t - fallAt(i) - 14) * 0.3f * Math.max(1, stage.speed());
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        for (int i = 0; i < falls.length; i++) {
            int since = t - fallAt(i);
            if (since >= 0 && since < 3) {
                for (int c = 0; c < COLUMNS; c++) {
                    if (falls[i][c]) hits.add(new Hit.Rect(x(c), WALL - TALL / 2, WIDE / 2 - 0.1f, TALL / 2, 0, 0, 3));
                }
            }
            float z = waveAt(i, t);
            if (since >= 14 && z > BACK) hits.add(new Hit.Lane(-WIDE * 3 - 1, z, WIDE * 3 + 1, z, 0.7f, 0, 0.6f));
        }
        return hits;
    }

    @Override
    protected void show(int t, Frame f) {
        float rise = smooth(t / 24f);
        f.bone(rim).at(0, -1.2f * (1 - rise), 0);
        f.bone(wall).at(0, -10 * (1 - rise), 0);
        boolean waving = false;
        for (int c = 0; c < COLUMNS; c++) {
            float lean = 0, sink = 10 * (1 - rise);
            boolean cracked = false;
            for (int i = 0; i < falls.length; i++) {
                if (!falls[i][c]) continue;
                int since = t - fallAt(i);
                if (since >= -lead() && since < -6) cracked = true;
                if (since >= -8 && since < 14) {
                    float u = clamp01((since + 8) / 8f);
                    lean = u * u * (float) (Math.PI / 2 - 0.05);
                }
                if (since >= 14 && since < 34) {
                    // The broken slab sinks and a fresh one pushes up behind it
                    lean = since < 22 ? (float) (Math.PI / 2 - 0.05) : 0;
                    sink = since < 22 ? (since - 14) / 8f * 1.6f : 10 * (1 - smooth((since - 22) / 12f));
                }
                if (since == 0) {
                    thud(f, x(c), 1);
                    thud(f, x(c), 5);
                    f.sound("block.glass.break", x(c), 1, 2, 4f, 0.5f);
                    chill(f, 3, x(c), 3, 4);
                }
                if (since == -lead()) {
                    f.sound("block.deepslate.break", x(c), 5, WALL, 4f, 0.5f);
                    f.sound("block.glass.hit", x(c), 5, WALL, 3f, 0.6f);
                }
                if (cracked && t % 4 == 0) f.particle("SNOWFLAKE", x(c), 6, WALL - 0.4f, 4, 0.6f);
            }
            f.bone(slabs[c]).at(x(c), -sink, WALL).rotX(-lean);
            Frame.State crack = f.bone(cracks[c]);
            if (cracked) crack.at(x(c) + sin(t * 2.1) * 0.05f, -sink, WALL);
            else crack.hide();
        }
        for (int i = 0; i < falls.length; i++) {
            float z = waveAt(i, t);
            if (t - fallAt(i) >= 14 && z > BACK) {
                waving = true;
                f.bone(wave).at(0, 0, z).scale(1, 0.9f + 0.1f * sin(t), 1);
                if (t % 3 == 0) frost(f, stage.random.nextFloat() * 14 - 7, 0.5f, z, 10, 2);
                if (t % 6 == 0) f.sound("block.snow.break", 0, 0.5f, z, 3f, 0.6f);
            }
        }
        if (!waving) f.bone(wave).hide();
        if (t == 4) f.notice("Watch for the cracks", 0x9FE8FF);
    }
}
