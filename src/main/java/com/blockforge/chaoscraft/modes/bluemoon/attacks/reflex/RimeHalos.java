package com.blockforge.chaoscraft.modes.bluemoon.attacks.reflex;

import com.blockforge.chaoscraft.api.rig.*;

import static com.blockforge.chaoscraft.modes.bluemoon.attacks.display.MoonKit.*;

/**
 * Halos of rime form wide around you and snap shut: a low one to hop, a high one to duck. Some stop
 * half way, breathe out again and only then rush in.
 */
final class RimeHalos extends Snap {
    private static final float START = 6.5f, STALL_AT = 4.2f, OUT = 5.4f;
    private static final int FORM = 8, STALL = 14, PIECES = 20, POOL = 4;

    private static final class Halo {
        int at;
        boolean high, stalls, aimed;
        float x, z;
    }

    private Halo[] halos;
    private float v;
    private final Bone[][] low = new Bone[POOL][PIECES], high = new Bone[POOL][PIECES];

    @Override
    protected void build() {
        v = clamp(0.3f * stage.speed(), 0.24f, 0.46f);
        int count = Math.round(stage.option("halos"));
        int gap = beat(stage.option("gap-ticks"), 20);
        float chance = stage.option("stall-chance");
        halos = new Halo[count];
        int t = stage.warn() - FORM;
        for (int i = 0; i < count; i++) {
            Halo halo = new Halo();
            halo.high = i == 1 || i > 1 && stage.random.nextBoolean();
            halo.stalls = i > 1 && stage.random.nextFloat() < chance;
            // A stalling one arrives late, so the one after it gets the same room
            halo.at = t;
            t += gap + (halo.stalls ? STALL + 6 : 0) - i / 3;
            halos[i] = halo;
        }
        for (int k = 0; k < POOL; k++) {
            for (int i = 0; i < PIECES; i++) {
                low[k][i] = bone();
                low[k][i].add(box("packed_ice", 0, 0, 0, 1, 0.34f, 0.24f));
                low[k][i].add(box("sea_lantern", 0, 0.24f, 0, 0.12f, 0.16f, 0.12f));
                high[k][i] = bone();
                high[k][i].add(box("purple_stained_glass", 0, 0, 0, 1, 0.34f, 0.24f));
                high[k][i].add(box("amethyst_block", 0, -0.26f, 0, 0.14f, 0.22f, 0.14f).rotZ(PI / 4));
            }
        }
        rail(fence(0));
    }

    private float radius(Halo halo, int t) {
        float u = t - halo.at - FORM;
        if (u < 0) return START;
        if (!halo.stalls) return START - v * u;
        float there = (START - STALL_AT) / v;
        if (u < there) return START - v * u;
        if (u < there + STALL) return STALL_AT + (OUT - STALL_AT) * sin(PI * 0.5f * (u - there) / STALL);
        return OUT - v * 1.15f * (u - there - STALL);
    }

    private int life(Halo halo) {
        for (int u = halo.at + FORM; ; u++) {
            if (radius(halo, u) < 0) return u - halo.at;
        }
    }

    @Override
    public Fence fence(int t) {
        return Fence.circle(0, 0, 3);
    }

    @Override
    public int duration() {
        Halo last = halos[halos.length - 1];
        return last.at + life(last) + 16;
    }

    @Override
    protected void play(int t, Frame f) {
        for (int n = 0; n < halos.length; n++) {
            Halo halo = halos[n];
            if (t == halo.at && !halo.aimed) {
                halo.aimed = true;
                halo.x = tx();
                halo.z = tz();
                sweep(halo.at, halo.at + FORM, life(halo) - FORM, null, u -> new Hit.Ring(halo.x, halo.z, radius(halo, u), 0.4f,
                        halo.high ? 1.55f : 0, halo.high ? 2.6f : 0.55f));
                f.sound(halo.high ? "block.note_block.bell" : "block.note_block.bass", halo.x, 2, halo.z, 2.5f, halo.high ? 1.5f : 0.6f);
            }
            if (!halo.aimed || t < halo.at || t >= halo.at + life(halo)) continue;
            float r = Math.max(0.1f, radius(halo, t));
            Bone[] ring = (halo.high ? high : low)[n % POOL];
            float grow = smooth((t - halo.at) / (float) FORM);
            float y = halo.high ? 1.85f : 0.2f;
            float length = TAU * r / PIECES * 0.82f;
            for (int i = 0; i < PIECES; i++) {
                float a = TAU * i / PIECES + n * 0.4f;
                on(f, ring[i]).at(halo.x + sin(a) * r, y, halo.z + cos(a) * r).rotY(a).scale(Math.min(length, 1.4f) * grow, grow, grow);
            }
            if (t % 3 == 0) dustRing(f, halo.high ? VIOLET : FROST, halo.x, y, halo.z, r, 16);
            if (halo.stalls && t == halo.at + FORM + Math.round((START - STALL_AT) / v)) {
                f.sound("block.amethyst_block.resonate", halo.x, 1, halo.z, 2.5f, 0.6f);
            }
            if (halo.stalls && t == halo.at + FORM + Math.round((START - STALL_AT) / v) + STALL - 4) {
                f.sound("item.trident.riptide_1", halo.x, 1, halo.z, 2, 1.5f);
            }
        }
    }
}
