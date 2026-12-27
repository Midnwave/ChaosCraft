package com.blockforge.chaoscraft.modes.freezingice.attacks.display;

import com.blockforge.chaoscraft.api.rig.*;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

import static com.blockforge.chaoscraft.modes.freezingice.attacks.display.IceShapes.*;

/**
 * A banshee haunts a frozen graveyard. Put a tomb between you and her before she screams; the tomb
 * that shielded you crumbles. Between screams the dead grab up through the snow.
 */
public class WailingGraves extends DodgeScript {
    private static final float RING = 5.5f, EYE = 9.2f, EYE_Y = 3.4f;
    private static final int INHALE = 46, HAND = 28;

    private float[] angles;
    private Bone[] tombs, rubble;
    private boolean[] fallen;
    private float[] screams;
    private int period;
    private final List<float[]> hands = new ArrayList<>();
    private Bone wraith, rim;
    private final Bone[] claws = new Bone[2];

    @Override
    protected void build() {
        int count = Math.round(stage.option("screams"));
        period = Math.max(100, Math.round(116 / stage.speed()));
        screams = new float[count];
        for (int i = 0; i < count; i++) screams[i] = Float.NaN;
        int stones = count + 2;
        angles = new float[stones];
        tombs = new Bone[stones];
        rubble = new Bone[stones];
        fallen = new boolean[stones];
        float turn = (float) (stage.random.nextDouble() * Math.PI * 2);
        float s = clamp(stage.size(), 0.9f, 1.2f);
        for (int i = 0; i < stones; i++) {
            angles[i] = wrap(turn + i * Math.PI * 2 / stones);
            Bone tomb = tombs[i] = bone();
            box(tomb, "deepslate_bricks", 0, 1.3f, 0, 1.8f * s, 2.6f, 1.8f * s);
            box(tomb, "polished_deepslate", 0, 2.75f, 0, 1.55f * s, 0.3f, 1.55f * s);
            box(tomb, "stone_bricks", 0, 3.35f, 0, 0.25f, 1.0f, 0.25f);
            box(tomb, "stone_bricks", 0, 3.5f, 0, 0.75f, 0.22f, 0.22f);
            box(tomb, "snow_block", 0, 2.93f, 0, 1.3f * s, 0.1f, 1.3f * s);
            for (int side = 0; side < 4; side++) {
                double a = side * Math.PI / 2;
                box(tomb, "cracked_deepslate_bricks", sin(a) * 0.92f * s, 1.4f, cos(a) * 0.92f * s, 0.9f, 1.3f, 0.06f).rotY(a);
                icicle(tomb, sin(a) * 0.8f * s + cos(a) * 0.5f, 2.6f, cos(a) * 0.8f * s - sin(a) * 0.5f, 0.6f, 0.18f);
            }
            Bone heap = rubble[i] = bone();
            for (int k = 0; k < 6; k++) {
                box(heap, k % 2 == 0 ? "cobbled_deepslate" : "deepslate_bricks", sin(k * 1.9) * 0.7f, 0.18f + (k % 3) * 0.07f,
                        cos(k * 1.9) * 0.7f, 0.6f, 0.36f, 0.5f).rotY(k).rotZ(0.25 * k);
            }
        }
        wraith = bone();
        box(wraith, "white_wool", 0, 0.85f, -0.1f, 0.9f, 0.85f, 0.85f);
        box(wraith, "black_concrete", 0, 0.8f, 0.34f, 0.62f, 0.6f, 0.06f);
        box(wraith, "sea_lantern", -0.17f, 0.92f, 0.39f, 0.16f, 0.1f, 0.05f).glow(0x88FFFF);
        box(wraith, "sea_lantern", 0.17f, 0.92f, 0.39f, 0.16f, 0.1f, 0.05f).glow(0x88FFFF);
        box(wraith, "white_concrete", 0, 0.1f, 0, 1.2f, 0.75f, 0.6f);
        for (int i = 0; i < 7; i++) {
            float x = (i - 3) * 0.2f;
            box(wraith, "white_stained_glass", x, -0.75f - (i % 3) * 0.2f, -0.15f - Math.abs(i - 3) * 0.05f, 0.18f,
                    1.2f + (i % 3) * 0.35f, 0.14f).rotZ(x * 0.25);
            box(wraith, "light_gray_stained_glass", x * 1.4f, 0.2f, -0.55f - (i % 2) * 0.25f, 0.2f, 1.0f, 0.12f).rotX(0.6);
        }
        for (int side = 0; side < 2; side++) {
            Bone arm = claws[side] = bone();
            float m = side == 0 ? -1 : 1;
            beam(arm, "white_wool", 0, 0, 0, m * 0.8f, -0.1f, 0.6f, 0.22f);
            for (int k = -1; k <= 1; k++) {
                beam(arm, "bone_block", m * 0.8f, -0.1f, 0.6f, m * (0.95f + k * 0.18f), -0.45f, 1.0f, 0.08f);
            }
        }
        rail(Fence.circle(0, 0, 11));
        rim = bone();
        ring(rim, "coarse_dirt", RING, 36, 0.3f, 0.04f, 0.03f);
    }

    @Override
    public int duration() {
        return startOf(screams.length - 1) + INHALE + 40;
    }

    @Override
    public Fence fence(int t) {
        return Fence.circle(0, 0, 11);
    }

    @Override
    public boolean givesCover(Bone bone) {
        for (Bone tomb : tombs) if (tomb == bone) return true;
        return false;
    }

    private int startOf(int i) {
        return stage.warn() + i * period;
    }

    private float[] stone(int i) {
        return new float[]{sin(angles[i]) * RING, cos(angles[i]) * RING};
    }

    private float[] eye(float a) {
        return new float[]{sin(a) * EYE, cos(a) * EYE};
    }

    /** Where to stand behind a tomb, seen from a place she screams from. */
    private float[] behind(int i, float a) {
        float[] p = stone(i), e = eye(a);
        float dx = p[0] - e[0], dz = p[1] - e[1];
        float d = Math.max(0.1f, length(dx, dz));
        return new float[]{p[0] + dx / d * 1.6f, p[1] + dz / d * 1.6f};
    }

    /** Somewhere between two tombs, well away from last time, where you are not already covered. */
    private float pick(int number, Actor prey) {
        List<Float> standing = new ArrayList<>();
        for (int i = 0; i < angles.length; i++) if (!fallen[i]) standing.add(angles[i]);
        standing.sort(Float::compare);
        float last = number == 0 ? Float.NaN : screams[number - 1];
        float best = 0;
        float score = -Float.MAX_VALUE;
        for (int i = 0; i < standing.size(); i++) {
            float a = standing.get(i), b = standing.get((i + 1) % standing.size());
            float mid = wrap(a + wrap(b - a + Math.PI) / 2 + Math.PI / 2);
            float[] e = eye(mid);
            float cover = 100;
            for (int k = 0; k < angles.length; k++) {
                if (fallen[k]) continue;
                float[] p = stone(k);
                cover = Math.min(cover, fromLine(p[0], p[1], e[0], e[1], prey.pos.x, prey.pos.z));
            }
            float away = Float.isNaN(last) ? 2 : Math.abs(wrap(mid - last));
            float value = (cover > 1.4f ? 10 : 0) + Math.min(2, away) + stage.random.nextFloat() * 1.5f;
            if (value > score) {
                score = value;
                best = mid;
            }
        }
        return best;
    }

    @Override
    protected void frame(int t, Frame f) {
        float rise = smooth(t / 24f);
        f.bone(rim).at(0, 0, 0).scale(rise, 1, rise);
        int now = -1;
        for (int i = 0; i < screams.length; i++) {
            Actor prey = stage.actors.get(i % stage.actors.size());
            if (t == startOf(i)) {
                screams[i] = pick(i, prey);
                f.sound("entity.ghast.warn", sin(screams[i]) * EYE, 3, cos(screams[i]) * EYE, 4f, 0.6f);
                if (i == 0) f.notice("Get behind a tomb before she screams", 0x9FE8FF);
            }
            if (t >= startOf(i)) now = i;
            int strike = startOf(i) + INHALE;
            if (Float.isNaN(screams[i])) continue;
            float[] e = eye(screams[i]);
            if (t > startOf(i) + 16 && t < strike) {
                for (int k = 1; k <= 6; k++) {
                    float u = 1 - ((t * 0.07f + k / 6f) % 1f);
                    f.particle("SOUL", e[0] * u, EYE_Y, e[1] * u, 2, 0.6f);
                }
                if ((strike - t) % 8 == 0) f.sound("block.note_block.bass", e[0], 3, e[1], 3f, 0.5f);
            }
            if (t >= strike && t < strike + 3) f.hit(new Hit.Gaze(new Vector3f(e[0], EYE_Y, e[1]), 0, 0, 13));
            if (t == strike) {
                f.sound("entity.ghast.scream", e[0], 3, e[1], 4f, 0.5f);
                f.sound("entity.warden.sonic_boom", e[0], 3, e[1], 3f, 1.3f);
                for (int k = 0; k < 20; k++) {
                    float a = screams[i] + (float) Math.PI + (k % 5 - 2) * 0.3f;
                    float r = 3 + (k / 5) * 3.5f;
                    f.particle("SONIC_BOOM", e[0] + sin(a) * r, 2.2f, e[1] + cos(a) * r, 1, 0.1f);
                    frost(f, e[0] + sin(a) * r, 1, e[1] + cos(a) * r, 12, 0.8f);
                }
                chill(f, 2, 0, 0, 13);
            }
            if (t == strike + 5) {
                // The tomb that was used gives way
                int used = -1;
                for (int k = 0; k < angles.length; k++) {
                    if (fallen[k]) continue;
                    if (used < 0 || prey.distanceXZ(stone(k)[0], stone(k)[1]) < prey.distanceXZ(stone(used)[0],
                            stone(used)[1])) used = k;
                }
                if (used >= 0) {
                    fallen[used] = true;
                    float[] p = stone(used);
                    f.sound("block.deepslate_bricks.break", p[0], 1, p[1], 4f, 0.6f);
                    f.particle("POOF", p[0], 1.4f, p[1], 40, 0.9f);
                    shatter(f, p[0], 2, p[1]);
                }
            }
            if (t == strike + 6 && i < screams.length) hands.add(new float[]{prey.pos.x, prey.pos.z, t + HAND});
        }

        for (int i = 0; i < angles.length; i++) {
            float[] p = stone(i);
            Frame.State tomb = f.bone(tombs[i]).at(p[0], -4 * (1 - rise), p[1]).rotY(angles[i]);
            Frame.State heap = f.bone(rubble[i]).at(p[0], 0, p[1]);
            if (fallen[i]) tomb.hide();
            else heap.hide();
        }
        float a = now < 0 || Float.isNaN(screams[now]) ? 0 : screams[now];
        float before = now > 0 ? screams[now - 1] : a + 2;
        float u = now < 0 ? 0 : smooth((t - startOf(now)) / 24f);
        float at = before + wrap(a - before) * u;
        float wx = sin(at) * EYE, wz = cos(at) * EYE;
        float wy = EYE_Y - 0.9f + 0.3f * sin(t * 0.15) + 7 * (1 - rise);
        boolean screaming = now >= 0 && t >= startOf(now) + INHALE && t < startOf(now) + INHALE + 12;
        float face = heading(-wx, -wz);
        f.bone(wraith).at(wx, wy, wz).rotY(face).scale(screaming ? 1.6f : 1 + (now >= 0 ? 0.3f * u : 0));
        for (int side = 0; side < 2; side++) {
            float m = side == 0 ? -1 : 1;
            f.bone(claws[side]).at(wx + cos(face) * m * 0.6f, wy + 0.3f + (screaming ? 0.8f : 0), wz - sin(face) * m * 0.6f)
                    .rotY(face).rotZ(m * (screaming ? 0.8 : 0.1 * sin(t * 0.1)));
        }
        if (t % 4 == 0) f.particle("WHITE_ASH", wx, wy, wz, 8, 0.6f);

        for (float[] hand : hands) {
            int left = (int) hand[2] - t;
            if (left > 0 && left < HAND && t % 3 == 0) {
                dustRing(f, hand[0], hand[1], 1.3f, 0x88CCAA, 14);
                f.particle("DUST_PLUME", hand[0], 0.2f, hand[1], 4, 0.5f);
            }
            if (left <= 0 && left > -3) f.hit(new Hit.Circle(hand[0], hand[1], 1.3f, 0, 3));
            if (left <= 0 && left > -14) {
                for (int k = 0; k < 5; k++) {
                    double r = k * Math.PI * 2 / 5;
                    f.particle("SCULK_SOUL", hand[0] + sin(r) * 0.7f, 0.3f + (-left) * 0.05f, hand[1] + cos(r) * 0.7f, 1, 0.1f);
                }
            }
            if (left == 0) {
                f.sound("entity.zombie.attack_wooden_door", hand[0], 0.5f, hand[1], 3f, 0.6f);
                f.particle("POOF", hand[0], 0.5f, hand[1], 20, 0.6f);
                chill(f, 2, hand[0], hand[1], 1.6f);
            }
        }
        if (t % 40 == 0) f.sound("ambient.soul_sand_valley.mood", 0, 3, 0, 3f, 0.7f);
    }

    @Override
    public Coach coach(int t, Actor me) {
        for (float[] hand : hands) {
            int left = (int) hand[2] - t;
            if (left <= -3 || left > HAND) continue;
            float d = me.distanceXZ(hand[0], hand[1]);
            if (d > 2.1f) continue;
            float dx = d < 0.1f ? 1 : (me.pos.x - hand[0]) / d, dz = d < 0.1f ? 0 : (me.pos.z - hand[1]) / d;
            return Coach.run(hand[0] + dx * 2.6f, hand[1] + dz * 2.6f, "Step off the grave");
        }
        for (int i = 0; i < screams.length; i++) {
            if (Float.isNaN(screams[i]) || t >= startOf(i) + INHALE + 3 || t < startOf(i)) continue;
            int best = -1;
            for (int k = 0; k < angles.length; k++) {
                if (fallen[k]) continue;
                float[] spot = behind(k, screams[i]);
                if (length(spot[0], spot[1]) > 10.6f) continue;
                if (best < 0 || me.distanceXZ(spot[0], spot[1]) < me.distanceXZ(behind(best, screams[i])[0],
                        behind(best, screams[i])[1])) best = k;
            }
            if (best < 0) return Coach.NONE;
            float[] spot = behind(best, screams[i]);
            return Coach.run(spot[0], spot[1], "Hide behind the tomb");
        }
        return Coach.NONE;
    }
}
