package com.blockforge.chaoscraft.modes.bluemoon.attacks.unique;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

import static com.blockforge.chaoscraft.modes.bluemoon.attacks.display.MoonKit.*;

/**
 * A moon that has lost its orbit winds in round the yard: passing overhead, skimming the grass or
 * ploughing through at full height, lower each time round, until it comes down in the middle.
 */
final class OrbitalDecay extends ZoneScript {
    private static final float YARD = 12;
    private static final int HIGH = 0, LOW = 1, FULL = 2;

    private final List<float[]> path = new ArrayList<>();
    private int[] modes;
    private Bone moon, shadow;
    private int laps;
    private float round;

    @Override
    protected void build() {
        laps = Math.round(stage.option("laps"));
        float pace = 0.4f * stage.option("orbit-speed") * clamp(stage.speed(), 0.9f, 1.25f);
        float way = stage.random.nextBoolean() ? 1 : -1;
        float start = stage.random.nextFloat() * TAU;
        round = TAU * laps;
        float turned = 0;
        while (turned < round && path.size() < 1400) {
            float radius = 9 - 6.5f * turned / round;
            float a = start + way * turned;
            path.add(new float[]{sin(a) * radius, cos(a) * radius, turned});
            turned += pace / radius;
        }
        modes = new int[laps * 2 + 2];
        for (int i = 0; i < modes.length; i++) {
            modes[i] = stage.random.nextInt(3);
            if (i > 0 && modes[i] == modes[i - 1]) modes[i] = (modes[i] + 1) % 3;
        }
        moon = bone();
        UniqueKit.greatMoon(moon, "white_concrete", "light_gray_concrete", 1.3f * stage.size(), 2);
        shadow = ring(bone(), "gray_stained_glass", 1.3f, 18, 0.14f, 0.06f, 0.05f);
        rail(Fence.circle(0, 0, YARD));
    }

    @Override
    public Fence fence(int t) {
        return t < duration() - 20 ? Fence.circle(0, 0, YARD) : null;
    }

    /** The tick it comes down. */
    private int crash() {
        return stage.warn() + path.size() + 26;
    }

    @Override
    public int duration() {
        return crash() + 60;
    }

    private int mode(int i) {
        return modes[Math.min(modes.length - 1, (int) (path.get(i)[2] / PI))];
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        int i = t - stage.warn() - 8;
        // While it is rising or sinking to its new height it hits nothing: no duck runs straight into a leap
        if (i >= 0 && i < path.size() && mode(i) == mode(Math.max(0, i - 10))) {
            float x = path.get(i)[0], z = path.get(i)[1];
            switch (mode(i)) {
                case HIGH -> hits.add(new Hit.Circle(x, z, 1.2f, 1.55f, 4));
                case LOW -> hits.add(new Hit.Circle(x, z, 1f, 0, 0.55f));
                default -> hits.add(new Hit.Circle(x, z, 1.5f, 0, 3));
            }
        }
        if (t >= crash() && t < crash() + 4) hits.add(new Hit.Circle(0, 0, 5, 0, 5));
        float radius = (t - crash()) * 0.3f + 5;
        if (t >= crash() + 3 && radius < 13) hits.add(new Hit.Ring(0, 0, radius, 0.75f, 0, 0.55f));
        return hits;
    }

    private float height(int mode) {
        return (mode == HIGH ? 2.9f : mode == LOW ? 0.2f : 1.3f) * Math.max(1, stage.size() * 0.9f);
    }

    @Override
    protected void show(int t, Frame f) {
        int i = t - stage.warn() - 8;
        if (i < 0) {
            float u = smooth(t / Math.max(1f, stage.warn() + 8f));
            float[] first = path.get(0);
            f.bone(moon).at(first[0], lerp(14, height(mode(0)), u), first[1]);
            f.bone(shadow).at(first[0], 0, first[1]);
        } else if (i < path.size()) {
            float x = path.get(i)[0], z = path.get(i)[1];
            int mode = mode(i);
            // Lowers or lifts gently after each change, with the shadow naming it at once
            float y = height(mode);
            int back = i;
            while (back > 0 && i - back < 10 && mode(back - 1) == mode) back--;
            if (back > 0 && i - back < 10) y = lerp(height(mode(back - 1)), y, (i - back) / 10f);
            f.bone(moon).at(x, y, z).rotX(t * 0.12).rotZ(t * 0.05);
            f.bone(shadow).at(x, 0, z).scale(mode == FULL ? 1.15f : mode == HIGH ? 0.9f : 0.75f, 1,
                    mode == FULL ? 1.15f : mode == HIGH ? 0.9f : 0.75f);
            if (t % 3 == 0) dustRing(f, mode == HIGH ? BLOOD : mode == LOW ? TIDE : GOLD, x, 0.15f, z, 1.5f, 14);
            if (t % 12 == 0) f.sound("block.beacon.ambient", x, y, z, 4f, mode == HIGH ? 1.6f : mode == LOW ? 0.6f : 1f);
            if (mode == LOW && t % 2 == 0) f.particle("CLOUD", x, 0.2f, z, 3, 0.4f);
            if (i > 0 && mode != mode(i - 1)) f.sound("block.bell.use", x, y, z, 4f, mode == HIGH ? 1.5f : 0.7f);
        } else {
            float[] last = path.get(path.size() - 1);
            float u = clamp((t - stage.warn() - 8 - path.size()) / 18f, 0, 1);
            float fall = smooth((t - crash() + 10) / 10f);
            if (t <= crash() + 6) {
                f.bone(moon).at(last[0] * (1 - u), lerp(lerp(height(mode(path.size() - 1)), 9, u), 1.2f, fall),
                        last[1] * (1 - u)).scale(1 + u).rotY(t * 0.2);
            } else {
                f.bone(moon).hide();
            }
            f.bone(shadow).at(0, 0, 0).scale(1 + 2.8f * u, 1, 1 + 2.8f * u);
            if (t == crash()) {
                burst(f, 0, 1, 0, 5);
                f.particle("EXPLOSION_EMITTER", 0, 1, 0, 3, 1.5f);
                f.sound("entity.generic.explode", 0, 1, 0, 6f, 0.5f);
            }
        }
        // Down for good, it lets go of those it was pulling at
        if (t == crash() + 40) UniqueKit.relieve(stage);
        float radius = (t - crash()) * 0.3f + 5;
        if (t >= crash() + 3 && radius < 12 && t % 2 == 0) dustRing(f, FROST, 0, 0.2f, 0, radius, 40);
        if (t % 4 == 0) UniqueKit.motes(f, stage.random, 11, 4);
    }
}
