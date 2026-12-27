package com.blockforge.chaoscraft.modes.devilsdream.attacks.scenery;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.devilsdream.attacks.display.NightScript;

import java.util.ArrayList;
import java.util.List;

import static com.blockforge.chaoscraft.modes.devilsdream.attacks.display.Toys.*;

/**
 * The cold thing at the window breathes in, and only what is under the one blanket is spared. The blanket
 * drifts between breaths, and hands come up through the floor to drive you out from under it.
 */
final class OneBlanket extends NightScript {
    private static final String[] PATCH = {"red_wool", "blue_wool", "yellow_wool", "green_wool", "purple_wool"};

    private Bone blanket, window;
    private Bone[] hands;
    private int bursts, grabs, period, first;
    private float cover;
    private float[][] spots;
    private float[][][] grabAt;

    @Override
    protected void build() {
        bursts = Math.round(stage.option("bursts"));
        grabs = Math.round(stage.option("grabs"));
        cover = stage.option("blanket") * Math.max(0.85f, Math.min(1.2f, stage.size()));
        period = Math.max(lead() + 36, ticks(96));
        first = stage.warn() + lead() + 10;
        spots = new float[bursts][];
        grabAt = new float[bursts][grabs][];
        float[] last = {0, 0};
        for (int i = 0; i < bursts; i++) {
            float[] spot = {0, 4.5f};
            for (int tries = 0; tries < 60; tries++) {
                float[] at = polar(roll(0, TAU), roll(1, 5.4f));
                double gone = Math.hypot(at[0] - last[0], at[1] - last[1]);
                if (gone > 4.2 && gone < 7) {
                    spot = at;
                    break;
                }
            }
            spots[i] = last = spot;
        }
        for (int i = 0; i < bursts; i++) {
            for (int k = 0; k < grabs; k++) {
                // The first comes for you under the blanket you have just sheltered in
                float[] off = polar(roll(0, TAU), k == 0 ? roll(0, 0.8f) : roll(2, 6));
                float[] base = k == 0 ? spots[Math.max(0, i - 1)] : spots[i];
                grabAt[i][k] = within(base[0] + off[0], base[1] + off[1], 9);
            }
        }
        blanket = bone();
        float cell = cover * 2 / 5;
        for (int x = -2; x <= 2; x++) {
            for (int z = -2; z <= 2; z++) {
                float droop = (Math.abs(x) == 2 ? 0.45f : 0) + (Math.abs(z) == 2 ? 0.45f : 0);
                box(blanket, PATCH[Math.floorMod(x * 3 + z, PATCH.length)], x * cell, -droop, z * cell,
                        cell * 1.02f, 0.2f, cell * 1.02f);
                box(blanket, "white_wool", x * cell, -droop + 0.12f, z * cell, 0.16f, 0.06f, 0.16f);
            }
        }
        window = bone();
        box(window, "spruce_planks", 0, 8.4f, 0, 9, 0.6f, 0.5f);
        box(window, "spruce_planks", 0, 0.4f, 0, 9, 0.8f, 0.9f);
        box(window, "spruce_planks", -4.3f, 4.4f, 0, 0.6f, 8, 0.5f);
        box(window, "spruce_planks", 4.3f, 4.4f, 0, 0.6f, 8, 0.5f);
        box(window, "spruce_planks", 0, 4.4f, 0, 0.3f, 8, 0.3f);
        box(window, "spruce_planks", 0, 4.4f, 0, 8.4f, 0.3f, 0.3f);
        box(window, "black_stained_glass", 0, 4.4f, 0.2f, 8.4f, 7.8f, 0.1f);
        box(window, "sea_lantern", -1.6f, 5.6f, 0.05f, 0.9f, 0.45f, 0.1f);
        box(window, "sea_lantern", 1.6f, 5.6f, 0.05f, 0.9f, 0.45f, 0.1f);
        hands = bones(Math.max(1, grabs));
        for (Bone hand : hands) {
            box(hand, "gray_concrete", 0, 0.7f, 0, 0.7f, 1.4f, 0.5f);
            box(hand, "gray_concrete", 0, 1.6f, 0, 1.3f, 0.6f, 0.5f);
            for (int i = 0; i < 4; i++) {
                box(hand, "gray_concrete", -0.5f + i * 0.33f, 2.2f + (i % 2) * 0.15f, 0, 0.24f, 0.8f, 0.3f);
                box(hand, "black_concrete", -0.5f + i * 0.33f, 2.75f + (i % 2) * 0.15f, 0, 0.14f, 0.3f, 0.18f);
            }
        }
        hold(Fence.circle(0, 0, 10));
    }

    private int burst(int i) {
        return first + i * period;
    }

    private int grab(int i) {
        return burst(i) - period / 2;
    }

    @Override
    public int duration() {
        return burst(bursts - 1) + 30;
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>(grabs + 1);
        for (int i = 0; i < bursts; i++) {
            if (t >= burst(i) && t < burst(i) + 4) hits.add(Hit.outside(spots[i][0], spots[i][1], cover, -1, 6));
            for (int k = 0; k < grabs; k++) {
                int when = grab(i) + k * 3;
                if (i > 0 && t >= when && t < when + 4) {
                    hits.add(new Hit.Circle(grabAt[i][k][0], grabAt[i][k][1], 1.3f, 0, 3));
                }
            }
        }
        return hits;
    }

    @Override
    protected Coach wish(int t, Actor me) {
        if (t > burst(bursts - 1) + 4) return Coach.NONE;
        int next = next(t);
        // Stay until the breath has passed, then follow the blanket
        float[] to = spots[next];
        return Coach.run(to[0], to[1], "Under the blanket");
    }

    private int next(int t) {
        int next = 0;
        while (next < bursts - 1 && t > burst(next) + 6) next++;
        return next;
    }

    @Override
    protected void show(int t, Frame f) {
        int next = next(t);
        float[] to = spots[next];
        float[] was = next == 0 ? spots[0] : spots[next - 1];
        float drift = next == 0 ? 1 : smooth((t - burst(next - 1) - 8) / 18f);
        float x = lerp(was[0], to[0], drift), z = lerp(was[1], to[1], drift);
        float rise = smooth(t / 24f);
        float away = smooth((t - burst(bursts - 1) - 8) / 20f);
        put(f, blanket, x, 3.3f + sin(t * 0.14f) * 0.15f + 9 * (1 - rise) + 9 * away, z)
                .rotY(sin(t * 0.03f) * 0.3f);
        put(f, window, 0, -9 * (1 - rise) - 9 * away, 12);
        if (away > 0) return;

        if (t % 3 == 0) {
            for (int k = 0; k < 20; k++) {
                double a = TAU * k / 20 + t * 0.02;
                f.dust(0x70FF90, x + sin(a) * cover, 0.15f, z + cos(a) * cover, 1, 0, 1.2f);
            }
        }
        // Frost creeps thicker the nearer the breath
        int until = burst(next) - t;
        int flakes = until < 0 ? 0 : until < 20 ? 160 : until < 50 ? 70 : 24;
        for (int k = 0; k < flakes / 8; k++) {
            float[] at = polar(t * 1.7 + k * 2.39996, 2 + ((t * 7 + k * 31) % 80) / 10f);
            if (Math.hypot(at[0] - x, at[1] - z) > cover + 0.5) f.particle("SNOWFLAKE", at[0], 1.4f, at[1], 8, 1.0f);
        }
        if (t % 4 == 0) f.particle("WHITE_ASH", x, 3, z, 10, cover);
        if (until == 46) {
            f.sound("entity.warden.sonic_charge", 0, 5, 12, 4, 0.6f);
            f.notice("It breathes in: everyone under the blanket", 0xA0E0FF);
        }
        if (until > 0 && until < 46 && until % 6 == 0) f.sound("block.note_block.hat", x, 3, z, 3, 1.8f - until / 60f);
        if (until == 0) {
            f.sound("entity.warden.sonic_boom", 0, 4, 12, 4, 0.8f);
            f.sound("block.glass.break", 0, 4, 12, 4, 0.5f);
            for (int k = 0; k < 24; k++) {
                float[] at = polar(TAU * k / 24, cover + 1.5f + (k % 3) * 1.8f);
                f.particle("SNOWFLAKE", x + at[0], 1, z + at[1], 20, 0.8f);
                f.particle("POOF", x + at[0], 0.5f, z + at[1], 3, 0.6f);
            }
        }
        for (int i = 0; i < 6; i++) {
            float[] at = polar(TAU * i / 6 + t * 0.015, 11);
            f.prop("eye" + i, "mob:vex", at[0], 2.5f + sin(t * 0.1f + i) * 0.7f, at[1],
                    (float) Math.toDegrees(Math.atan2(at[0], -at[1])), 1.0f);
        }
        for (int k = 0; k < hands.length; k++) {
            f.bone(hands[k]).hide();
            if (k >= grabs) continue;
            for (int i = 1; i < bursts; i++) {
                int since = t - grab(i) - k * 3;
                if (since < -lead() || since > 12) continue;
                float up = since < -4 ? 0.12f : since < 0 ? 0.12f + 0.88f * (since + 4) / 4f : 1 - smooth((since - 5) / 7f);
                put(f, hands[k], grabAt[i][k][0], -2.9f + 2.9f * up, grabAt[i][k][1]).rotY(i + k);
                if (since == -lead()) f.sound("block.sculk.spread", grabAt[i][k][0], 0.5f, grabAt[i][k][1], 3, 0.6f);
                if (since == 0) {
                    f.sound("entity.zombie.attack_wooden_door", grabAt[i][k][0], 1, grabAt[i][k][1], 2, 0.6f);
                    f.particle("SCULK_SOUL", grabAt[i][k][0], 1, grabAt[i][k][1], 16, 0.7f);
                }
            }
        }
    }

    @Override
    public int immunityTicks() {
        return 16;
    }
}
