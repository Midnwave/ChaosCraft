package com.blockforge.chaoscraft.modes.freezingice.attacks.display;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

import static com.blockforge.chaoscraft.modes.freezingice.attacks.display.IceShapes.*;

/**
 * The skull of a great frost wyrm wakes in the snow. It spits orbs of cold that can be punched back
 * down its throat, and between them it breathes a long cone of frost.
 */
public class HoarfrostSkull extends FrostJob {
    private static final float SKULL = 11, MOUTH = 9, BREATH = 28;

    private int need, flight, cycle;
    private int returns, landedAt = -100;
    private float[] landed = new float[2];
    private Tasks.Volley orb;
    private final List<float[]> cones = new ArrayList<>();
    private Bone skull, jaw, mound, shot;

    @Override
    protected void make() {
        need = Math.round(stage.option("returns"));
        flight = Math.max(24, Math.round(stage.option("flight-ticks") / stage.speed()));
        cycle = flight + (int) BREATH + 24;
        float s = clamp(stage.size(), 0.85f, 1.25f);

        skull = bone();
        box(skull, "bone_block", 0, 3.6f, 0.4f, 3.4f * s, 2.0f * s, 2.6f * s);
        box(skull, "bone_block", 0, 3.3f, -1.6f * s, 2.0f * s, 1.0f * s, 2.0f * s);
        box(skull, "bone_block", 0, 3.05f, -3.0f * s, 1.5f * s, 0.6f * s, 1.0f * s);
        box(skull, "calcite", 0, 4.7f * s, 0.6f, 2.4f * s, 0.6f, 1.8f * s);
        for (int side = -1; side <= 1; side += 2) {
            box(skull, "black_concrete", side * 1.0f * s, 4.0f, -0.93f * s, 0.85f, 0.7f, 0.15f);
            box(skull, "sea_lantern", side * 1.0f * s, 3.95f, -1.02f * s, 0.34f, 0.34f, 0.1f).glow(0x66FFFF);
            box(skull, "black_concrete", side * 0.45f * s, 3.65f, -2.63f * s, 0.25f, 0.2f, 0.1f);
            beam(skull, "packed_ice", side * 1.3f * s, 4.6f * s, 0.8f, side * 2.9f * s, 6.2f * s, 1.8f, 0.6f);
            beam(skull, "blue_ice", side * 2.9f * s, 6.2f * s, 1.8f, side * 3.2f * s, 7.6f * s, 1.2f, 0.34f);
            beam(skull, "packed_ice", side * 1.7f * s, 3.3f, 0.6f, side * 3.0f * s, 3.0f, 1.8f, 0.34f);
            for (float tooth = -3.3f; tooth < -0.7f; tooth += 0.55f) {
                icicle(skull, side * 0.75f * s, 2.82f, tooth * s, 0.5f, 0.2f);
            }
        }
        for (int i = 0; i < 6; i++) spike(skull, 0, 4.9f * s, -0.2f + i * 0.45f, 1.0f - i * 0.1f, 0.3f);

        jaw = bone();
        box(jaw, "bone_block", 0, -0.2f, -1.8f * s, 1.8f * s, 0.45f, 3.0f * s);
        for (int side = -1; side <= 1; side += 2) {
            box(jaw, "bone_block", side * 1.2f * s, -0.1f, -0.2f, 0.45f, 0.6f, 1.6f * s);
            for (float tooth = -3.1f; tooth < -0.7f; tooth += 0.55f) {
                spike(jaw, side * 0.7f * s, 0, tooth * s, 0.45f, 0.19f);
            }
        }
        mound = bone();
        disc(mound, "snow_block", 3.2f, 0.5f, 0.25f, 4);
        disc(mound, "snow_block", 2.2f, 0.6f, 0.75f, 4);
        for (int i = 0; i < 7; i++) {
            double a = i * 0.95 + 2.2;
            beam(mound, "bone_block", sin(a) * 2.6f, 0, cos(a) * 2.6f, sin(a) * 3.3f, 1.8f, cos(a) * 3.3f, 0.28f);
        }

        shot = bone();
        orb(shot, "blue_ice", 0, 0, 0, 0.5f);
        orb(shot, "light_blue_stained_glass", 0, 0, 0, 0.75f);
        box(shot, "sea_lantern", 0, 0, 0, 0.4f, 0.4f, 0.4f).glow(0x99F0FF);
    }

    @Override
    protected int window() {
        return (need + 3) * cycle;
    }

    @Override
    protected String task() {
        return "Punch the frost orbs back into the skull";
    }

    @Override
    protected float yardRadius() {
        return 10;
    }

    @Override
    protected List<Hit> hazards(int t) {
        List<Hit> zones = new ArrayList<>();
        for (float[] cone : cones) {
            if (t >= cone[1] && t < cone[1] + 3) {
                zones.add(new Hit.Sector(0, SKULL, 0, 22, cone[0] - 0.2f, cone[0] + 0.2f, 0, 3));
            }
        }
        return zones;
    }

    @Override
    protected void work(int t, Frame f) {
        int since = t - stage.warn();
        if (since < 0) return;
        if (since % cycle == 0) {
            // Each orb is thrown near you, so there is always time to get under it
            Actor prey = stage.actors.get((since / cycle) % stage.actors.size());
            double a = stage.random.nextDouble() * Math.PI * 2;
            float x = prey.pos.x + sin(a) * 3.5f, z = prey.pos.z + cos(a) * 3.5f;
            float far = length(x, z);
            if (far > 6.5f) {
                x *= 6.5f / far;
                z *= 6.5f / far;
            }
            z = Math.min(z, 4.5f);
            orb = new Tasks.Volley(0, 3.2f, MOUTH, x, z, t, flight, 100000);
            landed = new float[]{x, z};
            f.sound("entity.ender_dragon.growl", 0, 3, MOUTH, 2.5f, 1.4f);
        }
        if (since % cycle == flight + 6) {
            Actor prey = stage.actors.get((since / cycle) % stage.actors.size());
            cones.add(new float[]{heading(prey.pos.x, prey.pos.z - SKULL), t + BREATH});
            replan();
        }
        if (orb != null) {
            if (orb.update(f, t)) {
                landedAt = t;
                orb = null;
            } else if (orb.returned() > 0) {
                returns++;
                orb = null;
                f.sound("entity.ender_dragon.hurt", 0, 3, SKULL, 3f, 1.2f);
                shatter(f, 0, 3, MOUTH);
                f.particle("EXPLOSION", 0, 3, MOUTH, 4, 0.8f);
            }
        }
    }

    @Override
    public void onStrike(String id, Actor by) {
        if (orb != null && id.equals(Tasks.Volley.ID) && orb.strike(now)) replan();
    }

    @Override
    protected boolean done() {
        return returns >= need;
    }

    @Override
    protected void pose(int t, Frame f) {
        float rise = smooth(t / 26f);
        float sink = succeeded() ? smooth((t - succeededAt()) / 24f) : 0;
        int since = t - stage.warn();
        int into = since < 0 ? -1 : since % cycle;
        float gape = 0.18f + 0.05f * sin(t * 0.1f);
        if (into >= 0 && into < 10) gape = 0.6f;
        if (into >= flight + 6 && into < flight + 6 + BREATH + 8) gape = 0.75f * smooth((into - flight - 6) / 12f) + 0.15f;
        float shake = orb != null && orb.returning() ? sin(t * 2.5) * 0.05f : 0;
        f.bone(mound).at(0, -2 * (1 - rise), SKULL);
        float y = -5 * (1 - rise) - 3 * sink;
        f.bone(skull).at(shake, y, SKULL).rotZ(sink * 0.5);
        f.bone(jaw).at(shake, y + 2.3f, SKULL + 0.4f).rotX(-gape);

        Frame.State ball = f.bone(shot);
        if (orb == null || !orb.flying(t) || succeeded()) ball.hide();
        else {
            float[] at = orb.at(t);
            ball.at(at[0], at[1], at[2]).rotY(t * 0.4).rotX(t * 0.3);
            frost(f, at[0], at[1], at[2], 5, 0.3f);
            if (orb.returning()) f.particle("END_ROD", at[0], at[1], at[2], 3, 0.2f);
            else if (t % 3 == 0) dustRing(f, landed[0], landed[1], 1.6f, 0x66CCFF, 18);
        }
        if (t >= landedAt && t < landedAt + 3 && !succeeded()) f.hit(new Hit.Circle(landed[0], landed[1], 1.7f, 0, 3));
        if (t == landedAt) {
            thud(f, landed[0], landed[1]);
            chill(f, 4, landed[0], landed[1], 2.5f);
        }
        for (float[] cone : cones) {
            int left = (int) cone[1] - t;
            if (succeeded()) break;
            if (left > 0 && left <= BREATH && t % 2 == 0) {
                for (int i = 0; i < 6; i++) {
                    float r = ((t * 0.9f + i * 3.3f) % 20);
                    float a = cone[0] + (i % 3 - 1) * 0.18f;
                    f.particle("SNOWFLAKE", sin(a) * (20 - r), 1.5f, SKULL + cos(a) * (20 - r), 2, 0.15f);
                }
                if (left == (int) BREATH) f.sound("entity.breeze.inhale", 0, 3, SKULL, 4f, 0.5f);
            }
            if (left == 0) {
                f.sound("entity.breeze.wind_burst", 0, 2, MOUTH, 4f, 0.5f);
                f.sound("entity.ender_dragon.shoot", 0, 3, MOUTH, 3f, 0.6f);
            }
            if (left <= 0 && left > -5) {
                for (float r = 3; r < 21; r += 2) {
                    for (float side = -0.14f; side <= 0.15f; side += 0.14f) {
                        float a = cone[0] + side;
                        f.particle("CLOUD", sin(a) * r, 0.8f, SKULL + cos(a) * r, 3, 0.4f);
                        f.particle("SNOWFLAKE", sin(a) * r, 1.3f, SKULL + cos(a) * r, 4, 0.5f);
                    }
                }
            }
        }
        if (t % 6 == 0) frost(f, 0, 3, SKULL - 2, 5, 1.2f);
    }

    @Override
    protected Coach wish(int t, Actor me) {
        return orb == null || !orb.flying(t) ? Coach.NONE : orb.coach(me, t, "Punch the orb back");
    }
}
