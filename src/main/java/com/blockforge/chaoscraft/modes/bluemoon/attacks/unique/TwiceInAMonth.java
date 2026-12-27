package com.blockforge.chaoscraft.modes.bluemoon.attacks.unique;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

import static com.blockforge.chaoscraft.modes.bluemoon.attacks.display.MoonKit.*;

/**
 * A blue moon is the second full moon in one month, and it remembers the first. The pale moon strikes
 * the yard piece by piece with time to spare; then the blue one does it all again, faster, barely
 * saying where. Sit out both and it takes some of the sickness back.
 */
final class TwiceInAMonth extends MoonDodge {
    private static final float YARD = 7;
    private static final float CORE = 3.2f;
    private static final int PAUSE = 44;
    private static final int CENTRE = 0, OUTER = 1, EAST = 2, WEST = 3, NORTH = 4, SOUTH = 5;

    private final Bone[] slabs = new Bone[6];
    private Bone pale, blue;
    private int[] order;
    private int count, gap, quick, clock;
    private boolean paid;

    @Override
    protected void build() {
        count = Math.round(stage.option("strikes"));
        gap = ticks(stage.option("gap-ticks"), 28);
        quick = Math.max(28, Math.round(gap * 0.8f));
        order = new int[count];
        // The middle, then the rim, so neither standing nor running out to the chain will serve
        order[0] = CENTRE;
        order[1] = OUTER;
        for (int i = 2; i < count; i++) {
            do order[i] = stage.random.nextInt(6);
            while (order[i] == order[i - 1]);
        }
        for (int kind = 0; kind < 6; kind++) slabs[kind] = bone();
        for (int k = 0; k < 4; k++) {
            slabs[CENTRE].add(box("sea_lantern", 0, 0.05f + k * 0.004f, 0, CORE * 1.8f, 0.08f, CORE * 0.76f)
                    .rotY(k * PI / 4));
        }
        for (int k = 0; k < 20; k++) {
            float a = TAU * k / 20, r = (CORE + YARD) / 2;
            slabs[OUTER].add(box("sea_lantern", sin(a) * r, 0.05f, cos(a) * r, 1.75f, 0.08f, YARD - CORE - 0.3f).rotY(a));
        }
        half(slabs[EAST], 1, 0);
        half(slabs[WEST], -1, 0);
        half(slabs[NORTH], 0, 1);
        half(slabs[SOUTH], 0, -1);
        pale = bone();
        UniqueKit.greatMoon(pale, "white_concrete", "light_gray_concrete", 2.2f * stage.size(), 2);
        blue = bone();
        UniqueKit.greatMoon(blue, "blue_ice", "lapis_block", 2.6f * stage.size(), 2);
        rail(Fence.circle(0, 0, YARD));
    }

    private static void half(Bone bone, int x, int z) {
        for (int k = 0; k < 7; k++) {
            float deep = 0.5f + k;
            float wide = 2 * (float) Math.sqrt(YARD * YARD - deep * deep * 0.9f);
            if (x != 0) bone.add(box("sea_lantern", x * deep, 0.05f, 0, 0.8f, 0.08f, wide));
            else bone.add(box("sea_lantern", 0, 0.05f, z * deep, wide, 0.08f, 0.8f));
        }
    }

    @Override
    public Fence fence(int t) {
        return t < duration() - 20 ? Fence.circle(0, 0, YARD) : null;
    }

    private int first(int i) {
        return stage.warn() + 20 + i * gap;
    }

    private int second(int i) {
        return first(count - 1) + PAUSE + i * quick;
    }

    @Override
    public int duration() {
        return second(count - 1) + 40;
    }

    private static Hit strike(int kind) {
        return switch (kind) {
            case CENTRE -> new Hit.Circle(0, 0, CORE, 0, 4);
            case OUTER -> Hit.outside(0, 0, CORE, 0, 4);
            case EAST -> new Hit.Rect(YARD / 2 + 0.1f, 0, YARD / 2 - 0.1f, YARD, 0, 0, 4);
            case WEST -> new Hit.Rect(-YARD / 2 - 0.1f, 0, YARD / 2 - 0.1f, YARD, 0, 0, 4);
            case NORTH -> new Hit.Rect(0, YARD / 2 + 0.1f, YARD, YARD / 2 - 0.1f, 0, 0, 4);
            default -> new Hit.Rect(0, -YARD / 2 - 0.1f, YARD, YARD / 2 - 0.1f, 0, 0, 4);
        };
    }

    @Override
    protected List<Hit> hazards(int t) {
        for (int i = 0; i < count; i++) {
            for (int start : new int[]{first(i), second(i)}) {
                if (t >= start && t < start + 3) return List.of(strike(order[i]));
            }
        }
        return List.of();
    }

    @Override
    protected void work(int t, Frame f) {
        clock = t;
    }

    /** The blue moon gives away far less. */
    @Override
    protected int lead() {
        return clock < first(count - 1) + 8 ? 26 : 10;
    }

    @Override
    protected int colour() {
        return clock < first(count - 1) + 8 ? FROST : TIDE;
    }

    @Override
    protected void pose(int t, Frame f) {
        boolean again = t >= first(count - 1) + 14;
        float rise = smooth(t / 24f);
        float swap = smooth((t - first(count - 1) - 14) / 24f);
        f.bone(pale).at(-9 * swap, 9 * rise + 5 * swap, 9).scale(1 - swap * 0.999f);
        if (again) f.bone(blue).at(0, 9 + 6 * (1 - swap), 9).scale(Math.max(0.05f, swap)).rotY(t * 0.02);
        else f.bone(blue).hide();
        if (t == first(count - 1) + 20) {
            f.sound("block.bell.resonate", 0, 8, 0, 8f, 0.5f);
            f.notice("Now the blue one. Remember!", TIDE);
        }
        int lit = -1;
        for (int i = 0; i < count; i++) {
            for (int start : new int[]{first(i), second(i)}) {
                int since = t - start;
                if (since >= 0 && since < 8) lit = order[i];
                int tell = start == first(i) ? 20 : 8;
                if (since == -tell) {
                    f.sound("block.note_block.chime", 0, 4, 0, 5f, 0.6f + order[i] * 0.2f);
                }
                if (since == 0) {
                    f.sound("entity.generic.explode", 0, 1, 0, 3f, 1.6f);
                    flare(f, order[i]);
                }
            }
        }
        for (int kind = 0; kind < 6; kind++) {
            if (kind == lit) f.bone(slabs[kind]).at(0, 0, 0);
            else f.bone(slabs[kind]).hide();
        }
        if (!paid && t >= second(count - 1) + 12) {
            paid = true;
            UniqueKit.relieve(stage);
            chime(f, 0, 3, 0, 5f, 1.6f);
        }
        if (t % 4 == 0) UniqueKit.motes(f, stage.random, 7, 4);
        if (t % 10 == 0) dustRing(f, SILVER, 0, 0.1f, 0, CORE, 28);
    }

    /** Sparks standing up out of whatever was just struck. */
    private void flare(Frame f, int kind) {
        for (int i = 0; i < 60; i++) {
            float a = stage.random.nextFloat() * TAU, r = (float) Math.sqrt(stage.random.nextFloat()) * YARD;
            float x = sin(a) * r, z = cos(a) * r;
            boolean in = switch (kind) {
                case CENTRE -> r <= CORE;
                case OUTER -> r > CORE;
                case EAST -> x > 0;
                case WEST -> x < 0;
                case NORTH -> z > 0;
                default -> z < 0;
            };
            if (in) f.particle("END_ROD", x, 0.3f + stage.random.nextFloat() * 2.5f, z, 2, 0.15f);
        }
    }
}
