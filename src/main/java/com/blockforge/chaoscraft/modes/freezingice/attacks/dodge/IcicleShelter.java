package com.blockforge.chaoscraft.modes.freezingice.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;
import org.joml.Vector3f;

import static com.blockforge.chaoscraft.modes.freezingice.attacks.dodge.FrostKit.*;

/**
 * Build your own shelter. Giant icicles hunt you from above and stay standing where they land; then a
 * killing gale blows through, and only the lee of one of those pillars will keep you alive.
 */
public class IcicleShelter extends DodgeScript {
    private static final int LOCK = 18, WARNING = 50;
    private static final float YARD = 8;

    private int follow, period;
    private Vector3f[] spots;
    private float[] winds;
    private Bone[] hanging, pillars;
    private Bone shadow, wall, rim;

    @Override
    protected void build() {
        int icicles = Math.round(stage.option("icicles"));
        follow = Math.max(20, Math.round(30 / stage.speed()));
        period = follow + LOCK + 8;
        spots = new Vector3f[icicles];
        winds = new float[Math.round(stage.option("gales"))];
        java.util.Arrays.fill(winds, Float.NaN);
        hanging = new Bone[icicles];
        pillars = new Bone[icicles];
        float s = stage.size();
        for (int i = 0; i < icicles; i++) {
            hanging[i] = bone();
            icicle(hanging[i], 0, 3.4f, 0, 3.4f * s, 1.5f * s);
            icicle(hanging[i], 0.7f, 3.4f, 0.4f, 1.8f * s, 0.6f);
            icicle(hanging[i], -0.6f, 3.4f, -0.5f, 2.2f * s, 0.7f);
            Bone pillar = pillars[i] = bone();
            box(pillar, "packed_ice", 0, 2, 0, 1.6f, 4, 1.6f);
            box(pillar, "ice", 0, 1.7f, 0, 1.75f, 3.0f, 1.0f).rotY(Math.PI / 4);
            box(pillar, "blue_ice", 0, 0.35f, 0, 2.1f, 0.7f, 2.1f);
            box(pillar, "snow_block", 0, 4.1f, 0, 1.8f, 0.25f, 1.8f);
            spike(pillar, 0.3f, 4.2f, 0.2f, 1.1f, 0.5f);
            spike(pillar, -0.4f, 4.2f, -0.3f, 0.7f, 0.4f);
        }
        shadow = bone();
        ring(shadow, "black_concrete", 1.5f, 18, 0.22f, 0.06f, 0.05f);
        disc(shadow, "gray_stained_glass", 1.4f, 0.04f, 0.04f, 3);
        wall = bone();
        for (int i = -5; i <= 5; i++) {
            for (int row = 0; row < 3; row++) {
                box(wall, row == 1 ? "white_stained_glass" : "light_blue_stained_glass",
                        i * 1.7f, 0.7f + row * 1.3f, (i + row) % 2 * 0.5f, 1.5f, 1.0f, 0.12f).rotZ((i * row) % 3 * 0.15);
            }
        }
        rim = bone();
        FrostKit.rim(rim, YARD + 0.5f);
    }

    private int startOf(int i) {
        return stage.warn() + i * period;
    }

    private int lands(int i) {
        return startOf(i) + follow + LOCK;
    }

    private int gale(int g) {
        return lands(spots.length - 1) + WARNING + 6 + g * (WARNING + 24);
    }

    @Override
    public int duration() {
        return gale(winds.length - 1) + 24;
    }

    @Override
    public Fence fence(int t) {
        return Fence.circle(0, 0, YARD);
    }

    @Override
    public boolean givesCover(Bone bone) {
        for (Bone pillar : pillars) if (pillar == bone) return true;
        return false;
    }

    /** The sheltered spot behind a pillar for a wind blowing along this heading. */
    private float[] lee(Vector3f pillar, float wind) {
        return new float[]{pillar.x + sin(wind) * 1.8f, pillar.z + cos(wind) * 1.8f};
    }

    private float pickWind() {
        float wind = 0;
        for (int tries = 0; tries < 24; tries++) {
            wind = (float) (stage.random.nextDouble() * Math.PI * 2);
            for (Vector3f spot : spots) {
                if (spot == null) continue;
                float[] lee = lee(spot, wind);
                if (length(lee[0], lee[1]) < YARD - 0.5f) return wind;
            }
        }
        return wind;
    }

    @Override
    protected void frame(int t, Frame f) {
        f.bone(rim).at(0, -1.2f * (1 - smooth(t / 14f)), 0);
        boolean marked = false;
        for (int i = 0; i < spots.length; i++) {
            int start = startOf(i), land = lands(i);
            Frame.State above = f.bone(hanging[i]);
            Frame.State pillar = f.bone(pillars[i]);
            if (t >= start && t < land) {
                Vector3f at = spots[i] != null ? spots[i] : stage.target.pos;
                if (t == start + follow) {
                    spots[i] = new Vector3f(stage.target.pos.x, 0, stage.target.pos.z);
                    at = spots[i];
                    f.sound("block.glass.hit", at.x, 4, at.z, 3f, 1.6f);
                }
                float fall = clamp01((t - (land - 6)) / 6f);
                float grow = smooth((t - start) / 10f);
                above.at(at.x, 8 - 8 * fall * fall, at.z).scale(grow);
                f.bone(shadow).at(at.x, 0, at.z).scale(t < start + follow ? 0.8f : 1.05f + 0.1f * sin(t * 1.2));
                marked = true;
                if (t % 5 == 0) f.sound("block.amethyst_block.hit", at.x, 6, at.z, 2f, 0.6f + (t - start) / (float) period);
                if (t % 3 == 0) frost(f, at.x, 7.5f - 7 * fall, at.z, 5, 0.6f);
            } else {
                above.hide();
            }
            if (t >= land && spots[i] != null) {
                pillar.at(spots[i].x, 0, spots[i].z);
                if (t == land) {
                    thud(f, spots[i].x, spots[i].z);
                    chill(f, 3, spots[i].x, spots[i].z, 3);
                }
                if (t < land + 3) f.hit(new Hit.Circle(spots[i].x, spots[i].z, 1.4f, 0, 4));
            } else {
                pillar.hide();
            }
        }
        if (!marked) f.bone(shadow).hide();

        Frame.State storm = f.bone(wall);
        boolean blowing = false;
        for (int g = 0; g < winds.length; g++) {
            int at = gale(g);
            if (t == at - WARNING) {
                winds[g] = pickWind();
                f.notice("A killing gale: get behind your ice!", 0xFFD060);
                f.sound("entity.breeze.inhale", -sin(winds[g]) * 10, 2, -cos(winds[g]) * 10, 4f, 0.5f);
            }
            float wind = winds[g];
            if (Float.isNaN(wind) || t < at - WARNING || t > at + 8) continue;
            blowing = true;
            // The wall of snow creeps in and then tears across the yard
            float along = t < at - 6 ? -12 + smooth((t - at + WARNING) / 20f) * 1.5f : -10.5f + (t - at + 6) * 1.8f;
            storm.at(sin(wind) * along, 0, cos(wind) * along).rotY(wind);
            for (int i = 0; i < 8; i++) {
                float side = stage.random.nextFloat() * 18 - 9;
                float back = stage.random.nextFloat() * 14 - 12;
                if (t >= at - 6) back += 10;
                frost(f, sin(wind) * back + cos(wind) * side, 0.4f + stage.random.nextFloat() * 2.5f,
                        cos(wind) * back - sin(wind) * side, 1, 0.1f);
            }
            if (t % 8 == 0) f.sound("entity.breeze.idle_air", -sin(wind) * 8, 2, -cos(wind) * 8, 3f, 0.7f);
            if (t == at) {
                f.sound("entity.breeze.wind_burst", 0, 1, 0, 4f, 0.5f);
                f.sound("item.elytra.flying", 0, 1, 0, 2f, 1.6f);
            }
            if (t >= at && t < at + 3) f.hit(new Hit.Gaze(new Vector3f(-sin(wind) * 40, 2.2f, -cos(wind) * 40), 0, 0, 24));
        }
        if (!blowing) storm.hide();
    }

    @Override
    public Coach coach(int t, Actor me) {
        for (int i = 0; i < spots.length; i++) {
            if (spots[i] == null || t >= lands(i) + 3) continue;
            if (t >= startOf(i) + follow) {
                // Step aside toward the middle
                float dx = -spots[i].x, dz = -spots[i].z;
                float d = length(dx, dz);
                if (d < 0.5f) {
                    dx = 1;
                    dz = 0;
                    d = 1;
                }
                return Coach.run(spots[i].x + dx / d * 2.6f, spots[i].z + dz / d * 2.6f, "Step aside");
            }
        }
        for (int g = 0; g < winds.length; g++) {
            if (Float.isNaN(winds[g]) || t >= gale(g) + 3) continue;
            float[] best = null;
            double far = Double.MAX_VALUE;
            for (Vector3f spot : spots) {
                if (spot == null) continue;
                float[] lee = lee(spot, winds[g]);
                if (length(lee[0], lee[1]) > YARD - 0.2f) continue;
                double d = Math.hypot(lee[0] - me.pos.x, lee[1] - me.pos.z);
                if (d < far) {
                    far = d;
                    best = lee;
                }
            }
            if (best != null) return Coach.run(best[0], best[1], "Put a pillar between you and the wind");
        }
        return new Coach(null, null, false, false, false, "Let it lock on, then step aside");
    }
}
