package com.blockforge.chaoscraft.modes.bluemoon.attacks.reflex;

import com.blockforge.chaoscraft.api.rig.*;

import static com.blockforge.chaoscraft.modes.bluemoon.attacks.display.MoonKit.*;

/**
 * You stand on a small reef ringed with fangs of ice, and the moon hauls on you like the tide. Lean
 * against it. It lets go without warning, swings round and hauls from somewhere else, and in the lull it
 * drops a stone on your head.
 */
final class TideYank extends Snap {
    private static final int SWING = 14, FANGS = 26;

    private static final class Haul {
        int at, pulls, stops, lands;
        float a, x, z;
        boolean aimed;
    }

    private Haul[] hauls;
    private float reef, pull, radius;
    private final Bone[] fangs = new Bone[FANGS];
    private Bone floor, moon, stone, marks;

    @Override
    protected void build() {
        reef = 2.8f + 0.7f * stage.size();
        pull = clamp(stage.option("pull") * (float) Math.sqrt(stage.speed()), 0.13f, 0.165f);
        radius = 1.0f * stage.size();
        int held = beat(stage.option("yank-ticks"), 20);
        int fall = beat(16, 13);
        hauls = new Haul[Math.round(stage.option("yanks"))];
        int t = stage.warn() - SWING;
        float a = stage.random.nextFloat() * TAU;
        for (int i = 0; i < hauls.length; i++) {
            Haul haul = new Haul();
            a += (stage.random.nextBoolean() ? 1 : -1) * (1.7f + stage.random.nextFloat() * 1.4f);
            haul.a = a;
            haul.at = t;
            haul.pulls = t + SWING;
            haul.stops = haul.pulls + held - 6 + stage.random.nextInt(13);
            haul.lands = haul.stops + 2 + fall;
            t = haul.lands + 2;
            hauls[i] = haul;
        }
        sweep(stage.warn(), stage.warn(), duration() - stage.warn() - 8, null, at -> Hit.outside(0, 0, reef, 0, 2));
        floor = bone();
        for (int k = 0; k < 4; k++) floor.add(box("dark_prismarine", 0, 0.02f + k * 0.003f, 0, reef * 1.5f, 0.04f, reef * 1.5f).rotY(PI * k / 8));
        ring(floor, "blue_stained_glass", reef + 1.6f, 24, 1.8f, 0.04f, 0.03f);
        for (int i = 0; i < FANGS; i++) {
            fangs[i] = bone();
            spike(fangs[i], i % 3 == 0 ? "blue_ice" : "packed_ice", "light_blue_stained_glass", 0, 0, 0, 1.2f + 0.5f * (i % 2), 0.5f);
        }
        moon = moon(bone(), "sea_lantern", "blue_ice", 1.2f, 0, 0, 0);
        stone = bone();
        orb(stone, "prismarine", 0.6f * stage.size(), 0, 0, 0);
        stone.add(box("dead_brain_coral_block", 0.2f, 0.4f * stage.size(), 0, 0.45f, 0.45f, 0.45f).rotY(0.7).rotX(0.5));
        marks = bone();
        for (int k = 0; k < 3; k++) {
            for (int side = -1; side <= 1; side += 2) {
                marks.add(box("sea_lantern", side * 0.25f, 0.09f, -1.2f + k * 1.2f, 0.7f, 0.05f, 0.14f).rotY(side * 0.7));
            }
        }
        rail(fence(0));
    }

    @Override
    public Fence fence(int t) {
        return Fence.circle(0, 0, reef + 0.9f);
    }

    @Override
    public int duration() {
        return hauls[hauls.length - 1].lands + 20;
    }

    private Haul current(int t) {
        Haul found = null;
        for (Haul haul : hauls) {
            if (t >= haul.at) found = haul;
        }
        return found;
    }

    @Override
    public Coach coach(int t, Actor me) {
        Haul haul = current(t);
        if (haul == null) return Coach.NONE;
        if (haul.aimed && t <= haul.lands + 2) {
            // Away from the stone, toward the middle
            float a = far(haul.x, haul.z, 0, 0) < 0.3f ? haul.a + PI / 2 : heading(-haul.x, -haul.z);
            float go = radius + 0.9f;
            return Coach.run(haul.x + sin(a) * go, haul.z + cos(a) * go, "Step out from under it!");
        }
        if (t >= haul.pulls - 2 && t < haul.stops) return Coach.run(-sin(haul.a) * 0.8f, -cos(haul.a) * 0.8f, "Lean against it!");
        return Coach.run(0, 0, "Hold the middle!");
    }

    @Override
    protected void play(int t, Frame f) {
        float up = smooth(t / 16f);
        on(f, floor).at(0, -0.3f * (1 - up), 0);
        for (int i = 0; i < FANGS; i++) {
            float a = TAU * i / FANGS;
            on(f, fangs[i]).at(sin(a) * (reef + 0.45f), -2 * (1 - up), cos(a) * (reef + 0.45f)).rotY(a);
        }
        Haul haul = current(t);
        float a = hauls[0].a;
        if (haul != null) {
            float from = haul.a - 2;
            for (int i = 1; i < hauls.length; i++) {
                if (hauls[i] == haul) from = hauls[i - 1].a;
            }
            a = from + wrap(haul.a - from) * smooth((t - haul.at) / (float) (SWING - 3));
            boolean hauling = t >= haul.pulls && t < haul.stops;
            if (hauling) {
                float ramp = Math.min(1, (t - haul.pulls + 1) / 4f);
                f.push(0, 0, reef + 1.2f, sin(haul.a) * pull * ramp, 0, cos(haul.a) * pull * ramp);
                for (int k = -2; k <= 2; k++) {
                    float u = ((t * 0.09f + k * 0.37f) % 1 + 1) % 1;
                    float side = k * 1.1f;
                    float x = sin(haul.a) * (u - 0.5f) * 6 + cos(haul.a) * side, z = cos(haul.a) * (u - 0.5f) * 6 - sin(haul.a) * side;
                    f.particle("SPLASH", x, 0.3f, z, 3, 0.15f);
                    f.dust(TIDE, x, 0.4f, z, 1, 0.05f, 1.6f);
                }
                if (t % 9 == 0) f.sound("entity.dolphin.splash", 0, 0.5f, 0, 1.4f, 0.6f);
                on(f, marks).at(0, 0, 0).rotY(haul.a);
            }
            if (t == haul.pulls) f.sound("block.conduit.attack.target", sin(haul.a) * 4, 2, cos(haul.a) * 4, 3, 0.7f);
            if (t == haul.stops) f.sound("block.glass.break", 0, 1, 0, 1.6f, 1.7f);
            if (t >= haul.stops + 2 && !haul.aimed) {
                haul.aimed = true;
                haul.x = tx();
                haul.z = tz();
                blow(t, haul.lands, 3, new Hit.Circle(haul.x, haul.z, radius, 0, 2.5f));
                f.sound("block.deepslate.break", haul.x, 4, haul.z, 2.5f, 0.7f);
            }
            if (haul.aimed && t >= haul.stops + 2 && t < haul.lands + 6) {
                float u = clamp((t - haul.stops - 2) / (float) (haul.lands - haul.stops - 2), 0, 1);
                on(f, stone).at(haul.x, 8 * (1 - u * u) + 0.5f, haul.z).rotX(u * 4);
                if (t == haul.lands) burst(f, haul.x, 0.3f, haul.z, 1.8f);
            }
        }
        float high = 3.2f + 5 * (1 - up);
        on(f, moon).at(sin(a) * (reef + 2.5f), high, cos(a) * (reef + 2.5f)).rotY(a + PI);
        if (haul != null && t >= haul.pulls && t < haul.stops && t % 3 == 0) {
            dustLine(f, FROST, sin(a) * (reef + 1.8f), 2.8f, cos(a) * (reef + 1.8f), sin(a) * 1.0f, 1.2f, cos(a) * 1.0f, 8);
        }
    }
}
