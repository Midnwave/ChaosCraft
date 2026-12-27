package com.blockforge.chaoscraft.modes.bluemoon.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

/**
 * A moon henge rises round you and its standing stones come down like felled trees. Read which one
 * leans and where. It topples alone, then in threes, and at the end they all go round one by one.
 */
final class HengeFall extends ZoneScript {
    private static final int STONES = 10;
    private static final float RING = 8.2f, TALL = 8, FALL = 9;

    private static final class Topple {
        int lock, lands, stone;
        boolean aimed, atPlayer;
        float heading;
    }

    private final Bone[] stones = new Bone[STONES];
    private final Bone[] shadows = new Bone[STONES];
    private Bone altar, lintelMoon;
    private final List<Topple> falls = new ArrayList<>();
    private int end;

    @Override
    protected void build() {
        int singles = Math.round(stage.option("single-falls"));
        int gap = Math.max(18, Math.round(stage.option("gap-ticks") / stage.speed()));
        int at = 10;
        int last = -1;
        for (int i = 0; i < singles; i++) {
            int stone;
            do stone = stage.random.nextInt(STONES);
            while (stone == last);
            last = stone;
            add(at, stone, true);
            at += gap;
        }
        at += stage.warn() + 20;
        for (int wave = 0; wave < 2; wave++) {
            int from = stage.random.nextInt(STONES);
            add(at, from, true);
            add(at, (from + 3) % STONES, true);
            add(at, (from + 7) % STONES, true);
            at += stage.warn() + 40;
        }
        // The round: one after the other, each falling on the middle
        int from = stage.random.nextInt(STONES);
        int way = stage.random.nextBoolean() ? 1 : STONES - 1;
        for (int i = 0; i < STONES; i++) add(at + i * Math.max(6, gap / 3), (from + i * way) % STONES, false);
        end = falls.getLast().lands + 30;

        float s = stage.size();
        for (int i = 0; i < STONES; i++) {
            stones[i] = bone();
            float y = 0;
            for (int k = 0; k < 4; k++) {
                float w = (1.5f - k * 0.12f) * s, h = TALL / 4;
                stones[i].add(Lunar.box(k % 2 == 0 ? "tuff" : "cobbled_deepslate", 0, y + h / 2, 0, w, h, w * 0.7f)
                        .rotY((i + k) % 3 * 0.09f - 0.09f));
                y += h;
            }
            stones[i].add(Lunar.box("chiseled_tuff", 0, TALL + 0.2f, 0, 1.3f * s, 0.4f, 0.9f * s));
            stones[i].add(Lunar.box("sea_lantern", 0, TALL * 0.66f, -0.5f * s, 0.34f, 1.1f, 0.12f));
            stones[i].add(Lunar.box("sea_lantern", 0, TALL * 0.66f, -0.5f * s, 0.9f, 0.16f, 0.12f));
            shadows[i] = bone();
            shadows[i].add(Lunar.box("red_stained_glass", 0, 0.05f, TALL / 2, 1.5f * s, 0.06f, TALL));
        }
        altar = bone();
        Lunar.ghosts(altar, Shapes.disc("polished_tuff", 1.6f, 0.14f, 0.05f, 4));
        lintelMoon = bone();
        Lunar.crescent(lintelMoon, "sea_lantern", "blue_ice", 2.2f, 0.9f, 0, 11);
        rail(fence(0));
    }

    private void add(int lock, int stone, boolean atPlayer) {
        Topple topple = new Topple();
        topple.lock = lock;
        topple.stone = stone;
        topple.atPlayer = atPlayer;
        topple.lands = lock + stage.warn();
        falls.add(topple);
    }

    @Override
    public Fence fence(int t) {
        return Fence.circle(0, 0, RING - 0.6f);
    }

    @Override
    public int duration() {
        return end;
    }

    private float[] base(int stone) {
        float a = Lunar.TAU * stone / STONES;
        return new float[]{sin(a) * RING, cos(a) * RING};
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        for (Topple topple : falls) {
            if (!topple.aimed || t < topple.lands || t > topple.lands + 3) continue;
            float[] b = base(topple.stone);
            hits.add(new Hit.Lane(b[0], b[1], b[0] + sin(topple.heading) * FALL, b[1] + cos(topple.heading) * FALL,
                    1.7f * stage.size(), 0, 3));
        }
        return hits;
    }

    @Override
    protected void show(int t, Frame f) {
        for (Topple topple : falls) {
            if (t != topple.lock || topple.aimed) continue;
            float[] b = base(topple.stone);
            float tx = topple.atPlayer ? stage.target.pos.x : 0, tz = topple.atPlayer ? stage.target.pos.z : 0;
            topple.heading = Lunar.heading(tx - b[0], tz - b[1]);
            topple.aimed = true;
            replan();
            f.sound("block.deepslate.break", b[0], 3, b[1], 3f, 0.5f);
        }
        float rise = smooth(t / 26f);
        for (int i = 0; i < STONES; i++) {
            Topple now = null;
            for (Topple topple : falls) {
                if (topple.stone == i && topple.aimed && t >= topple.lock && t < topple.lands + 24) now = topple;
            }
            float[] b = base(i);
            Frame.State stone = f.bone(stones[i]);
            Frame.State shadow = f.bone(shadows[i]);
            float y = -(TALL + 1) * (1 - rise);
            float face = Lunar.heading(-b[0], -b[1]);
            if (now == null) {
                stone.at(b[0], y, b[1]).rotY(face);
                shadow.hide();
                continue;
            }
            // Lean and shudder, crash, then heave upright again
            float lean = 0.16f * smooth((t - now.lock) / 10f) + (t > now.lands - 14 ? 0.03f * sin(t * 2.4) : 0);
            float drop = clamp01((t - now.lands + 7) / 7f);
            float back = smooth((t - now.lands - 9) / 15f);
            float angle = lerp(lerp(lean, Lunar.PI / 2 - 0.08f, drop * drop), 0, back);
            stone.at(b[0], y + 0.35f * drop * (1 - back), b[1]).rotY(now.heading).rotX(angle);
            if (t < now.lands) shadow.at(b[0], 0, b[1]).rotY(now.heading);
            else shadow.hide();
            if (t == now.lands) {
                float mx = b[0] + sin(now.heading) * 5, mz = b[1] + cos(now.heading) * 5;
                Lunar.impact(f, mx, mz, 3f);
                f.sound("item.mace.smash_ground_heavy", mx, 0.5f, mz, 3f, 0.6f);
                for (int k = 1; k <= 8; k++) {
                    f.particle("CLOUD", b[0] + sin(now.heading) * k, 0.3f, b[1] + cos(now.heading) * k, 5, 0.6f);
                }
            }
        }
        f.bone(altar).at(0, 0, 0).scale(1, rise, 1);
        f.bone(lintelMoon).at(0, 12, 0).rotY(t * 0.02).rotX(-0.9).scale(rise);
        if (t == 2) f.sound("entity.warden.dig", 0, 1, 0, 2f, 0.7f);
    }

    @Override
    protected int warningColour() {
        return 0xFF5050;
    }
}
