package com.blockforge.chaoscraft.modes.doom.attacks.unique;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.doom.attacks.display.DoomFree;
import com.blockforge.chaoscraft.modes.doom.attacks.display.DoomParts;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

import static com.blockforge.chaoscraft.modes.doom.attacks.display.DoomParts.*;

/**
 * The eye on the horizon is about to flare and there is nothing to hide behind, until the volcano
 * throws you something. Its rocks land glowing hot; only once they turn black can you shelter there.
 */
class CoolingBombs extends DoomFree {
    private static final float YARD = 12;
    private static final float EYE = 20;
    private static final float HIGH = 6;
    private static final int FALL = 26;
    private static final float SPLASH = 1.7f;

    private Bone eye, pupil;
    private Bone[] hot, cool;
    private int flashes;
    private float[][][] rocks;
    private float[][] splash;

    @Override
    protected void build() {
        flashes = Math.round(stage.option("flashes"));
        rocks = new float[flashes][][];
        splash = new float[flashes][];
        eye = bone();
        eye.add(block("blackstone", 0, 0, 0.9f, 5.2f, 3.4f, 1.0f));
        eye.add(block("blackstone", 0, 0, 0.9f, 3.4f, 5.2f, 0.9f));
        eye.add(block("orange_stained_glass", 0, 0, 0.2f, 3.6f, 3.0f, 0.3f));
        eye.add(block("shroomlight", 0, 0, 0.35f, 2.8f, 2.2f, 0.3f).glow(0xFF6600));
        for (int i = 0; i < 8; i++) {
            float a = TAU * i / 8;
            eye.add(block("polished_blackstone", sin(a) * 3.2f, cos(a) * 3.2f, 0.9f, 0.6f, 1.6f, 0.6f).rotZ(-a));
        }
        pupil = bone();
        pupil.add(block("black_concrete", 0, 0, 0, 0.6f, 2.0f, 0.2f));
        hot = new Bone[2];
        cool = new Bone[2];
        for (int i = 0; i < 2; i++) {
            hot[i] = rock("orange_terracotta", "shroomlight", "red_terracotta");
            cool[i] = rock("blackstone", "basalt", "coal_block");
        }
        rail(fence(0));
    }

    /** Broad side toward -z, so it faces the eye once turned. */
    private Bone rock(String main, String top, String side) {
        Bone bone = bone();
        bone.add(block(main, 0, 1.2f, 0, 2.2f, 2.4f, 1.3f));
        bone.add(block(top, 0.2f, 2.45f, 0, 1.1f, 0.4f, 1.0f).rotZ(0.25));
        bone.add(block(side, -1.05f, 0.5f, 0.1f, 0.6f, 1.0f, 1.0f).rotZ(0.4));
        bone.add(block(side, 1.0f, 0.4f, -0.1f, 0.7f, 0.8f, 1.1f).rotZ(-0.3));
        bone.add(block(main, 0, 0.3f, -0.55f, 1.7f, 0.6f, 0.6f).rotY(0.3));
        return bone;
    }

    @Override
    public Fence fence(int t) {
        return Fence.circle(0, 0, YARD);
    }

    private int cooling() {
        return Math.max(20, ticks(stage.option("cool-ticks")));
    }

    private int shelter() {
        return Math.max(34, ticks(44));
    }

    private int every() {
        return FALL + cooling() + shelter() + 18;
    }

    private int throwAt(int k) {
        return stage.warn() + k * every();
    }

    private int lands(int k) {
        return throwAt(k) + FALL;
    }

    private int cooled(int k) {
        return lands(k) + cooling();
    }

    private int flash(int k) {
        return cooled(k) + shelter();
    }

    private int splashAt(int k) {
        return flash(k) - 32;
    }

    @Override
    public int duration() {
        return flash(flashes - 1) + 30;
    }

    @Override
    public boolean givesCover(Bone bone) {
        return bone == cool[0] || bone == cool[1];
    }

    private Vector3f eyeAt() {
        return new Vector3f(0, HIGH, EYE);
    }

    /** Where to stand to have a rock between you and the eye. */
    private static float[] behind(float[] rock) {
        float dx = rock[0], dz = rock[1] - EYE;
        float far = (float) Math.hypot(dx, dz);
        return new float[]{rock[0] + dx / far * 1.9f, rock[1] + dz / far * 1.9f};
    }

    private void choose(int k) {
        Actor who = stage.target;
        float px = who.pos.x, pz = who.pos.z;
        rocks[k] = new float[2][];
        for (int i = 0; i < 2; i++) {
            float[] best = null;
            float score = -1000;
            for (int tries = 0; tries < 200; tries++) {
                double a = stage.random.nextDouble() * TAU;
                float r = 4.5f + stage.random.nextFloat() * 3;
                float x = px + sin(a) * r, z = pz + cos(a) * r;
                float[] hide = behind(new float[]{x, z});
                float s = 0;
                if (Math.hypot(x, z) > YARD - 2) s -= 100;
                if (Math.hypot(hide[0], hide[1]) > YARD - 0.8f) s -= 100;
                // Not on the line between the eye and you, or you would be covered already
                if (fromLine(x, z, 0, EYE, px, pz - 3) < 3) s -= 50;
                for (Actor actor : stage.actors) if (actor.distanceXZ(x, z) < 3.5f) s -= 40;
                if (i == 1) s += Math.min(6, (float) Math.hypot(x - rocks[k][0][0], z - rocks[k][0][1]));
                s += stage.random.nextFloat();
                if (s > score) {
                    score = s;
                    best = new float[]{x, z};
                }
            }
            rocks[k][i] = best;
        }
    }

    /** Everything on the floor that hurts, the eye aside. */
    private List<Hit> zones(int t) {
        List<Hit> hits = new ArrayList<>();
        for (int k = 0; k < flashes; k++) {
            if (rocks[k] == null) continue;
            for (float[] rock : rocks[k]) {
                if (t >= lands(k) && t < lands(k) + 3) hits.add(new Hit.Circle(rock[0], rock[1], 1.8f, 0, 3));
                if (t >= lands(k) && t < cooled(k)) hits.add(new Hit.Circle(rock[0], rock[1], 1.25f, 0, 2.6f));
            }
            if (splash[k] != null && t >= splashAt(k) + 18 && t < splashAt(k) + 21) {
                hits.add(new Hit.Circle(splash[k][0], splash[k][1], SPLASH, 0, 3));
            }
        }
        return hits;
    }

    private int volley(int t) {
        int k = 0;
        while (k < flashes - 1 && t > flash(k) + 6) k++;
        return k;
    }

    @Override
    protected void draw(int t, Frame f) {
        int k = volley(t);
        if (t == throwAt(k)) {
            choose(k);
            f.sound("entity.generic.explode", 0, 8, -14, 4f, 0.5f);
            f.notice(k == 0 ? "Shelter behind a rock once it turns black" : "Another volley!", 0xFFAA33);
        }
        if (t == splashAt(k)) {
            // The late bomb hunts whoever carries the most brands
            Actor hot = Brands.hottest(stage);
            splash[k] = new float[]{hot.pos.x, hot.pos.z};
            f.sound("entity.blaze.shoot", splash[k][0], 6, splash[k][1], 3f, 0.5f);
        }
        float open = smooth(t / 20f);
        int left = flash(k) - t;
        float wide = left >= 0 && left < 30 ? 1 + (30 - left) / 60f : 1;
        f.bone(eye).at(0, HIGH, EYE).scale(open * wide);
        f.bone(pupil).at(sin(t * 0.07) * 0.5f * clamp01(left / 40f), HIGH, EYE - 0.05f)
                .scale(open * (left >= 0 && left < 20 ? Math.max(0.15f, left / 20f) : 1), open, 1);

        boolean here = rocks[k] != null && t <= flash(k) + 6;
        for (int i = 0; i < 2; i++) {
            Frame.State glowing = f.bone(hot[i]);
            Frame.State black = f.bone(cool[i]);
            glowing.hide();
            black.hide();
            if (!here) continue;
            float x = rocks[k][i][0], z = rocks[k][i][1];
            float yaw = angle(x, z - EYE) + PI;
            if (t < lands(k)) {
                float u = clamp01((t - throwAt(k)) / (float) FALL);
                glowing.visible = true;
                glowing.at(lerp(0, x, u), 9 * 4 * u * (1 - u) + 14 * (1 - u), lerp(-18, z, u))
                        .rotY(yaw + (1 - u) * 6).rotX((1 - u) * 5);
                if (t % 2 == 0) f.particle("FLAME", glowing.pos.x, glowing.pos.y + 1, glowing.pos.z, 6, 0.5f);
            } else if (t < cooled(k)) {
                glowing.visible = true;
                glowing.at(x, 0, z).rotY(yaw);
                if (t % 3 == 0) f.particle("FLAME", x, 2.4f, z, 3, 0.7f);
                if (t % 4 == 0) halo(f, Brands.HOT, x, z, 1.25f, 0.15f, 14);
            } else {
                float sink = clamp01((t - flash(k) - 2) / 5f);
                black.visible = true;
                black.at(x, -2.8f * sink, z).rotY(yaw);
                if (t % 5 == 0 && t < flash(k)) {
                    float[] hide = behind(rocks[k][i]);
                    halo(f, Brands.COOL, hide[0], hide[1], 0.6f, 0.15f, 8);
                }
            }
            if (t < lands(k) && t % 3 == 0) f.warn(new Hit.Circle(x, z, 1.8f, 0, 3), Brands.HOT);
            if (t == lands(k)) {
                f.sound("entity.generic.explode", x, 1, z, 3f, 0.9f);
                f.particle("EXPLOSION", x, 0.6f, z, 4, 1f);
            }
            if (t == cooled(k)) Brands.hiss(f, x, 2, z);
        }
        if (splash[k] != null && t < splashAt(k) + 18 && t >= splashAt(k)) {
            float u = (t - splashAt(k)) / 18f;
            f.prop("splash", "item:fire_charge", lerp(0, splash[k][0], u), lerp(16, 0.5f, u), lerp(-10, splash[k][1], u),
                    t * 0.4f, 2.4f);
            if (t % 3 == 0) f.warn(new Hit.Circle(splash[k][0], splash[k][1], SPLASH, 0, 3), 0xFF2222);
        }
        if (splash[k] != null && t == splashAt(k) + 18) {
            f.sound("entity.generic.explode", splash[k][0], 1, splash[k][1], 3f, 1.3f);
            f.particle("LAVA", splash[k][0], 0.4f, splash[k][1], 24, 1f);
        }
        zones(t).forEach(f::hit);

        if (left > 0 && left <= 40 && left % (left <= 16 ? 4 : 8) == 0) {
            f.sound("block.note_block.bit", 0, 2, 8, 4f, 0.7f + (40 - left) / 40f);
            f.particle("FLAME", 0, HIGH, EYE - 1, 30, 2);
        }
        if (left == 0 || left == -1) {
            f.hit(new Hit.Gaze(eyeAt(), 0, 0, YARD + 2));
        }
        if (left == 0) {
            f.sound("entity.generic.explode", 0, 3, 8, 4f, 0.4f);
            f.sound("entity.lightning_bolt.thunder", 0, 3, 8, 3f, 0.7f);
            f.particle("FLASH", 0, 3, 6, 1, 0);
            for (int d = -10; d <= 14; d += 4) f.particle("FLAME", 0, 1.5f, d, 20, 3);
        }
    }

    @Override
    public Coach coach(int t, Actor me) {
        int k = volley(t);
        if (rocks[k] == null || t > flash(k) + 1) return Coach.NONE;
        Coach job = Coach.NONE;
        if (t < lands(k) + 3) {
            for (float[] rock : rocks[k]) {
                if (me.distanceXZ(rock[0], rock[1]) < 2.6f) {
                    float[] off = Brands.away(me, rock[0], rock[1], 3, YARD - 0.5f);
                    job = Coach.run(off[0], off[1], "Rock incoming");
                }
            }
        } else {
            float[] best = null;
            for (float[] rock : rocks[k]) {
                float[] hide = behind(rock);
                if (best == null || me.distanceXZ(hide[0], hide[1]) < me.distanceXZ(best[0], best[1])) best = hide;
            }
            job = Coach.run(best[0], best[1], "Behind the black rock");
        }
        return DoomParts.weave(t, me, job, this::zones, fence(t));
    }
}
