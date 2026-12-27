package com.blockforge.chaoscraft.modes.bluemoon.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

/**
 * Ice crescents thrown like boomerangs: each flies out along a loop that runs through where you stood
 * and comes home by the other side. Read the loop, and do not dodge into the way back.
 */
final class CrescentReturn extends ZoneScript {
    private static final float LONG = 12, WIDE = 3.6f, YARD = 8;
    /** How far round the loop the spot it is aimed at lies. */
    private static final float AIM = 0.3f;

    private static final class Throw {
        int lock, start;
        float angle, side;
        float sx, sz;
        boolean aimed;
        Bone blade;
    }

    private final List<Throw> list = new ArrayList<>();
    private int flight;

    @Override
    protected void build() {
        int count = Math.round(stage.option("throws"));
        flight = Math.max(20, Math.round(40 / stage.speed()));
        int gap = Math.max(18, Math.round(stage.option("gap-ticks") / stage.speed()));
        float radius = 1.5f * stage.size();
        for (int i = 0; i <= count; i++) {
            // The last throw is a mirrored pair
            boolean twin = i == count;
            Throw next = new Throw();
            next.lock = (twin ? i - 1 : i) * gap;
            next.start = next.lock + stage.warn();
            next.angle = twin ? list.getLast().angle : Lunar.PI + (stage.random.nextFloat() - 0.5f) * 2.4f;
            next.side = twin ? -list.getLast().side : stage.random.nextBoolean() ? 1 : -1;
            next.blade = bone();
            Lunar.crescent(next.blade, "blue_ice", "sea_lantern", radius, 0.9f, 0, 11);
            next.blade.add(Lunar.box("light_blue_stained_glass", 0, 0, -radius * 0.2f, radius, 0.12f, 0.2f));
            Lunar.star(next.blade, "pearlescent_froglight", 0, 0.1f, 0, 0.45f);
            list.add(next);
        }
        rail(fence(0));
    }

    @Override
    public Fence fence(int t) {
        return Fence.circle(0, 0, YARD);
    }

    @Override
    public int duration() {
        return list.getLast().start + flight + 8;
    }

    /** Where a crescent is at a share of its loop. */
    private float[] at(Throw thrown, float s) {
        float along = LONG * (1 - cos(Lunar.TAU * s)) / 2;
        float across = WIDE * sin(Lunar.TAU * s) * thrown.side;
        float dx = sin(thrown.angle), dz = cos(thrown.angle);
        return new float[]{thrown.sx + dx * along + dz * across, thrown.sz + dz * along - dx * across};
    }

    private void aim(Throw thrown) {
        thrown.sx = 0;
        thrown.sz = 0;
        float[] through = at(thrown, AIM);
        thrown.sx = stage.target.pos.x - through[0];
        thrown.sz = stage.target.pos.z - through[1];
        thrown.aimed = true;
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        for (Throw thrown : list) {
            if (!thrown.aimed || t < thrown.start || t > thrown.start + flight) continue;
            float[] p = at(thrown, (t - thrown.start) / (float) flight);
            hits.add(new Hit.Circle(p[0], p[1], 1.25f * stage.size(), 0, 2));
        }
        return hits;
    }

    @Override
    protected void show(int t, Frame f) {
        for (Throw thrown : list) {
            if (t == thrown.lock) {
                aim(thrown);
                replan();
                f.sound("item.trident.return", thrown.sx, 1, thrown.sz, 2.5f, 0.6f);
            }
            Frame.State blade = f.bone(thrown.blade);
            if (!thrown.aimed || t > thrown.start + flight) {
                blade.hide();
                continue;
            }
            if (t < thrown.start) {
                float grow = smooth((t - thrown.lock) / 14f);
                blade.at(thrown.sx, 1f + 0.2f * sin(t * 0.3), thrown.sz).rotY(t * 0.25).scale(grow);
                if (t % 4 == 0) {
                    for (int i = 0; i < 26; i++) {
                        float[] p = at(thrown, i / 26f);
                        f.dust(i < 13 ? Lunar.FROST : Lunar.TIDE, p[0], 0.2f, p[1], 1, 0.05f, 1.2f);
                    }
                }
                continue;
            }
            float[] p = at(thrown, (t - thrown.start) / (float) flight);
            blade.at(p[0], 1f, p[1]).rotY(t * 0.9);
            f.particle("SNOWFLAKE", p[0], 1f, p[1], 6, 0.6f);
            if (t == thrown.start) f.sound("item.trident.throw", p[0], 1, p[1], 3f, 0.5f);
            if ((t - thrown.start) % 8 == 0) f.sound("entity.player.attack.sweep", p[0], 1, p[1], 2f, 0.6f);
            if (t == thrown.start + flight) Lunar.frost(f, p[0], 1, p[1], 2f);
        }
    }

    @Override
    protected int warningColour() {
        return Lunar.FROST;
    }
}
