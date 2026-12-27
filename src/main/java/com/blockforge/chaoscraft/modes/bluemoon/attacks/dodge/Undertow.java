package com.blockforge.chaoscraft.modes.bluemoon.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

/**
 * The tide comes in and drags everything toward a jaw of frost fangs. Wade against it, step round the
 * ice floes it carries, and jump the breakers that roll down with it.
 */
final class Undertow extends ZoneScript {
    private static final float HALF = 5.5f, BACK = -10, JAWS = 8.5f;
    private static final float FLOE_SPEED = 0.16f;

    private Bone fangs, lip, moon;
    private final List<Bone> streaks = new ArrayList<>();
    private final Bone[] floes = new Bone[6];
    private final Bone[] breakers = new Bone[3];
    private int active, breakEvery, floeEvery;
    private float wave, drag;
    private float[] floeX;

    @Override
    protected void build() {
        active = Math.round(stage.option("active-ticks"));
        breakEvery = Math.max(34, Math.round(stage.option("breaker-ticks") / stage.speed()));
        floeEvery = Math.max(14, Math.round(20 / stage.speed()));
        // Never so slow that it cannot be jumped
        wave = 0.4f * Math.max(0.92f, Math.min(1.3f, stage.speed()));
        drag = 0.2f * Math.min(1.4f, stage.speed());
        floeX = new float[active / floeEvery + 2];
        for (int i = 0; i < floeX.length; i++) floeX[i] = (stage.random.nextFloat() - 0.5f) * (HALF * 2 - 2);

        fangs = bone();
        for (int i = 0; i < 12; i++) {
            float x = -HALF + i * HALF * 2 / 11;
            float high = 2.2f + (i % 3) * 0.7f;
            Lunar.spike(fangs, "blue_ice", "sea_lantern", x, JAWS + 0.6f + (i % 2) * 0.5f, high, 0.95f);
            // Hanging fangs from above, so the jaw reads as a mouth
            fangs.add(Lunar.box("packed_ice", x + 0.45f, 4.6f, JAWS + 1.4f, 0.55f, 1.2f, 0.55f).rotY(i));
            fangs.add(Lunar.box("light_blue_stained_glass", x + 0.45f, 3.7f, JAWS + 1.4f, 0.28f, 0.8f, 0.28f).rotY(i));
            fangs.add(Lunar.box("prismarine", x, 5.5f, JAWS + 1.5f, 1f, 0.7f, 1f));
        }
        lip = bone();
        for (int i = 0; i < 11; i++) {
            lip.add(Lunar.box("dark_prismarine", -HALF + 0.5f + i, 0.12f, JAWS, 1f, 0.24f, 0.5f));
        }
        for (int i = 0; i < 28; i++) {
            Bone streak = bone();
            streak.add(Lunar.box("blue_stained_glass", 0, 0.05f, 0, 0.2f, 0.08f, 1.6f));
            streaks.add(streak);
        }
        for (int i = 0; i < floes.length; i++) {
            floes[i] = bone();
            float s = stage.size();
            floes[i].add(Lunar.box("packed_ice", 0, 0.35f, 0, 1.5f * s, 0.6f, 1.3f * s).rotY(0.3));
            floes[i].add(Lunar.box("snow_block", 0.15f, 0.75f, -0.1f, 1f * s, 0.3f, 0.9f * s).rotY(0.9));
            Lunar.spike(floes[i], "blue_ice", "white_stained_glass", -0.3f, 0.2f, 1.9f, 0.45f);
            Lunar.spike(floes[i], "blue_ice", "white_stained_glass", 0.35f, -0.25f, 1.3f, 0.4f);
        }
        for (int i = 0; i < breakers.length; i++) {
            breakers[i] = bone();
            for (int k = 0; k < 11; k++) {
                float x = -HALF + 0.5f + k;
                breakers[i].add(Lunar.box("light_blue_stained_glass", x, 0.25f, 0, 1f, 0.5f, 0.55f));
                breakers[i].add(Lunar.box("snow_block", x, 0.52f, 0.22f, 0.9f, 0.18f, 0.3f).rotY((k % 3) * 0.15));
            }
        }
        moon = bone();
        Lunar.moon(moon, "sea_lantern", "light_blue_concrete", 2.4f, 34);
        rail(fence(0));
    }

    @Override
    public Fence fence(int t) {
        return Fence.box(0, 0.25f, HALF, 9.75f);
    }

    @Override
    public int duration() {
        return stage.warn() + active + 6;
    }

    private float breakerAt(int t, int index) {
        return BACK + (t - stage.warn() - index * breakEvery) * wave;
    }

    private float floeZ(int t, int index) {
        return BACK + (t - stage.warn() - index * floeEvery) * FLOE_SPEED;
    }

    @Override
    protected List<Hit> danger(int t) {
        // Once the tide stops, what it carried is gone from sight and must not hurt either
        if (t >= stage.warn() + active) return List.of();
        List<Hit> hits = new ArrayList<>();
        hits.add(new Hit.Rect(0, JAWS + 1, HALF + 2, 1.2f, 0, 0, 5));
        for (int i = 0; i * breakEvery < active; i++) {
            float z = breakerAt(t, i);
            boolean running = z >= BACK && z < JAWS;
            hits.add(running ? new Hit.Rect(0, z, HALF, 0.3f, 0, 0, 0.6f) : new Hit.Rect(0, -1000, 0, 0, 0, 0, 0));
        }
        for (int i = 0; i < floeX.length; i++) {
            float z = floeZ(t, i);
            boolean running = z >= BACK && z < JAWS && i * floeEvery < active;
            hits.add(running ? new Hit.Circle(floeX[i], z, 0.95f * Math.min(1.1f, stage.size()), 0, 2)
                    : new Hit.Circle(0, -1000, 0, 0, 0));
        }
        return hits;
    }

    @Override
    protected void show(int t, Frame f) {
        int since = t - stage.warn();
        boolean flowing = since >= 0 && since < active;
        float rise = smooth(t / 24f);
        f.bone(fangs).at(0, -4 * (1 - rise) + (flowing && since % 40 < 6 ? 0.25f : 0), 0);
        f.bone(lip).at(0, 0, 0).scale(1, rise, 1);
        f.bone(moon).at(sin(t * 0.012f) * 4, 11 + sin(t * 0.03f), BACK).rotY(t * 0.01).scale(rise);
        for (int i = 0; i < streaks.size(); i++) {
            float x = -HALF + 0.4f + (i * 37 % 28) * (HALF * 2 - 0.8f) / 27;
            float z = BACK + ((i * 13 % 28) * 0.65f + t * 0.22f) % (JAWS - BACK);
            f.bone(streaks.get(i)).at(x, 0, z).scale(1, rise, flowing ? 1 : 0.4f);
        }
        for (int i = 0; i < floes.length; i++) f.bone(floes[i]).hide();
        for (int i = 0; i < floeX.length; i++) {
            float z = floeZ(t, i);
            if (!flowing || z < BACK || z >= JAWS || i * floeEvery >= active) continue;
            float grow = smooth((z - BACK) / 2f);
            Lunar.on(f, floes[i % floes.length]).at(floeX[i], 0.08f * sin(t * 0.2 + i), z).rotY(t * 0.03 + i).scale(grow);
        }
        for (int i = 0; i < breakers.length; i++) f.bone(breakers[i]).hide();
        for (int i = 0; i * breakEvery < active; i++) {
            float z = breakerAt(t, i);
            if (!flowing || z < BACK || z >= JAWS) continue;
            Lunar.on(f, breakers[i % breakers.length]).at(0, 0, z);
            if (t % 4 == 0) {
                for (int k = -4; k <= 4; k += 2) f.particle("SPLASH", k, 0.6f, z, 8, 0.5f);
                f.sound("block.powder_snow.step", 0, 0.5f, z, 2f, 0.6f);
            }
        }
        // The drag itself, a tug every few ticks
        if (flowing && t % 6 == 0) f.push(0, 0, 16, 0, 0, drag);
        if (flowing && t % 30 == 0) f.sound("ambient.soul_sand_valley.mood", 0, 2, 0, 1.5f, 1.4f);
        if (flowing && t % 20 == 10) f.sound("entity.breeze.whirl", 0, 1, JAWS, 2.5f, 0.6f);
        if (t == 4) {
            f.notice("The tide drags you to the fangs: wade against it", Lunar.TIDE);
            f.sound("block.conduit.activate", 0, 3, 0, 3f, 0.6f);
        }
    }

    @Override
    public Coach coach(int t, Actor me) {
        if (t >= duration()) return Coach.NONE;
        // Hold a spot well upstream of the fangs
        // The tide tugs in bursts, so give the floes a wider berth than they need
        Coach way = Lunar.plan(k -> {
            List<Hit> wide = new ArrayList<>();
            for (Hit hit : at(k)) {
                // Only further off: up close the true size must still tell the ways apart
                wide.add(hit instanceof Hit.Circle c && c.radius() > 0
                        ? new Hit.Circle(c.x(), c.z(), c.radius() + (k > t + 6 ? 0.3f : 0.08f), c.yMin(), c.yMax())
                        : hit);
            }
            return wide;
        }, t, me, Fence.box(0, -3.5f, HALF, 5), Math.max(-4, Math.min(4, me.pos.x)), -2f,
                t >= stage.warn() ? drag * 0.4f : 0, "Against the tide!");
        // The plan only sees a jump a tick ahead: leave the ground while the breaker is still a stride off
        if (me.air <= 0.001f && t >= stage.warn() && t < stage.warn() + active && !way.jump()) {
            for (int i = 0; i * breakEvery < active; i++) {
                float z = breakerAt(t, i), gap = me.pos.z - 0.6f - z;
                if (z >= BACK && gap > 0 && gap < 1.9f) return new Coach(way.x(), way.z(), true, false, true, "Jump!");
            }
        }
        if (me.air < 0.7f) return way;
        // Up in the air, press upstream so the breaker passes beneath, if no floe is in the way
        for (int k = 0; k <= 10; k += 2) {
            for (Hit hit : at(t + k)) {
                if (hit instanceof Hit.Circle c && c.radius() > 0
                        && fromLine(c.x(), c.z(), me.pos.x, me.pos.z, me.pos.x, me.pos.z - 1.5f) < c.radius() + 0.45f) {
                    return way;
                }
            }
        }
        return new Coach(me.pos.x, me.pos.z - 1.5f, way.jump(), false, true, way.tip());
    }

    @Override
    protected int warningColour() {
        return Lunar.TIDE;
    }
}
