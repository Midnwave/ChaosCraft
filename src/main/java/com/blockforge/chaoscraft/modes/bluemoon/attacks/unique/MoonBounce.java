package com.blockforge.chaoscraft.modes.bluemoon.attacks.unique;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

import static com.blockforge.chaoscraft.modes.bluemoon.attacks.display.MoonKit.*;

/**
 * The moon has come down and, weighing next to nothing, bounces. It favours whoever is most moonsick.
 * Get out from under, duck beneath its belly, then jump the shock. A pearl sits where only the duck
 * can reach.
 */
final class MoonBounce extends MoonDodge {
    private static final float YARD = 12;
    private static final float WAVE = 0.3f;
    private static final int SIT = 9;

    private final List<float[]> lands = new ArrayList<>();
    private Bone moon, shadow, pearl;
    private int bounces, period, taken = -1;
    private float size;

    @Override
    protected void build() {
        bounces = Math.round(stage.option("bounces"));
        period = ticks(stage.option("bounce-ticks"), 46);
        size = clamp(stage.size(), 0.85f, 1.3f);
        moon = bone();
        UniqueKit.greatMoon(moon, "white_concrete", "light_gray_concrete", 3f * size, 3);
        shadow = ring(bone(), "black_stained_glass", 2.2f * size, 24, 0.3f, 0.08f, 0.05f);
        pearl = bone();
        orb(pearl, "pearlescent_froglight", 0.3f, 0, 0, 0);
        // {x, z, the pearl's bearing}: the first comes down where the target stands
        lands.add(new float[]{0, 0, stage.random.nextFloat() * TAU});
        rail(Fence.circle(0, 0, YARD));
    }

    @Override
    public Fence fence(int t) {
        return t < duration() - 20 ? Fence.circle(0, 0, YARD) : null;
    }

    private int down(int i) {
        return stage.warn() + 8 + i * period;
    }

    @Override
    public int duration() {
        return down(bounces - 1) + 56;
    }

    @Override
    protected void work(int t, Frame f) {
        int i = lands.size();
        if (i < bounces && t >= down(i - 1) + 6) {
            Actor heavy = UniqueKit.heaviest(stage);
            float x = heavy.pos.x + stage.random.nextFloat() * 2 - 1;
            float z = heavy.pos.z + stage.random.nextFloat() * 2 - 1;
            float out = (float) Math.hypot(x, z);
            if (out > YARD - 2) {
                x *= (YARD - 2) / out;
                z *= (YARD - 2) / out;
            }
            lands.add(new float[]{x, z, stage.random.nextFloat() * TAU});
            replan();
        }
    }

    @Override
    protected List<Hit> hazards(int t) {
        List<Hit> hits = new ArrayList<>();
        for (int i = 0; i < lands.size(); i++) {
            float x = lands.get(i)[0], z = lands.get(i)[1];
            int since = t - down(i);
            if (since < 0) continue;
            if (since < 3) hits.add(new Hit.Circle(x, z, 2.2f * size, 0, 5));
            // The belly settles a moment after the blow
            if (since >= 3 && since < SIT) {
                hits.add(new Hit.Sector(x, z, 2.2f * size, 3.4f * size, -PI, PI, 1.55f, 3.5f));
            }
            float radius = since * WAVE;
            // The shock only finds its feet beyond the moon's own belly
            if (radius >= 4.2f * size && radius < 13) hits.add(new Hit.Ring(x, z, radius, 0.75f, 0, 0.55f));
        }
        return hits;
    }

    private float[] jewel(int i) {
        float[] land = lands.get(i);
        return new float[]{land[0] + sin(land[2]) * 2.8f * size, land[1] + cos(land[2]) * 2.8f * size};
    }

    @Override
    protected void pose(int t, Frame f) {
        int i = 0;
        while (i < lands.size() - 1 && t >= down(i) + SIT) i++;
        float[] to = lands.get(i);
        float rest = 3.4f * size;
        float x = to[0], z = to[1], y;
        float squash = 1;
        if (t < down(0)) {
            y = rest + 12 * (1 - smooth(t / (float) down(0)) * smooth(t / (float) down(0)));
        } else if (t >= down(i) && t < down(i) + SIT) {
            y = rest;
            float u = (t - down(i)) / (float) SIT;
            squash = 1 - 0.12f * sin(PI * u);
        } else if (t >= down(i)) {
            // After the last it drifts away
            float u = (t - down(i) - SIT) / 40f;
            y = rest + u * u * 14 + u * 3;
        } else {
            float[] from = lands.get(Math.max(0, i - 1));
            float u = clamp((t - down(i - 1) - SIT) / (float) (period - SIT), 0, 1);
            x = lerp(from[0], to[0], smooth(u));
            z = lerp(from[1], to[1], smooth(u));
            y = rest + 9 * 4 * u * (1 - u);
        }
        f.bone(moon).at(x, y, z).scale(1 + (1 - squash), squash, 1 + (1 - squash)).rotY(t * 0.015);
        f.bone(shadow).at(to[0], 0, to[1]).rotY(t * 0.05);
        int since = t - down(i);
        if (since < 0 && t % 4 == 0) {
            dustRing(f, BLOOD, to[0], 0.15f, to[1], 2.2f * size, 20);
            dustRing(f, GOLD, to[0], 0.15f, to[1], 3.4f * size, 28);
        }
        if (since == 0) {
            burst(f, to[0], 0.5f, to[1], 3.4f);
            f.sound("entity.slime.squish", to[0], 1, to[1], 6f, 0.5f);
            f.sound("block.anvil.land", to[0], 1, to[1], 5f, 0.5f);
        }
        for (int k = 0; k < lands.size(); k++) {
            float radius = (t - down(k)) * WAVE;
            if (t >= down(k) && radius >= 3.5f * size && radius < 12 && t % 2 == 0) {
                dustRing(f, FROST, lands.get(k)[0], 0.2f, lands.get(k)[1], radius,
                        Math.min(40, Math.round(radius * 4) + 8));
            }
        }
        float[] at = jewel(i);
        if (taken != i && t >= down(i) - 20 && t < down(i) + SIT + 6) {
            f.bone(pearl).at(at[0], 0.6f, at[1]).rotY(t * 0.1);
            if (since >= 0) {
                for (Actor actor : stage.actors) {
                    if (actor.sneaking && actor.distanceXZ(at[0], at[1]) <= 1f) {
                        taken = i;
                        stage.release(actor);
                        chime(f, at[0], 0.6f, at[1], 3f, 1.7f);
                        break;
                    }
                }
            }
        } else {
            f.bone(pearl).hide();
        }
        if (t % 4 == 0) UniqueKit.motes(f, stage.random, 11, 4);
    }
}
