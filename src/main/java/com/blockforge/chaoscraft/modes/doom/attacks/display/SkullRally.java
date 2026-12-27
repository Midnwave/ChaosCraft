package com.blockforge.chaoscraft.modes.doom.attacks.display;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

import static com.blockforge.chaoscraft.modes.doom.attacks.display.DoomParts.*;

/**
 * A colossal horned skull plays catch with fire. Punch its fireball back and it swats it to another
 * spot, faster each time, rolling a low ring of heat as it does. Win the rally to crack it.
 */
public class SkullRally extends DoomJob {
    private static final float Z = 13;
    private static final float MOUTH = 11;

    private Bone skull, jaw, leftHorn, rightHorn;
    private int need, returned;
    private float spotX, spotZ, turnedX, turnedY, turnedZ;
    private int launched, punched = -1, missed = -100;
    private final List<Integer> swats = new ArrayList<>();

    @Override
    protected void make() {
        need = Math.round(stage.option("returns"));
        skull = bone();
        skull.add(block("bone_block[axis=x]", 0, 2.2f, 0.3f, 5.6f, 3.2f, 3.6f));
        skull.add(block("bone_block[axis=z]", 0, 3.9f, 0.5f, 4.4f, 0.9f, 3));
        skull.add(block("bone_block[axis=z]", 0, 1.1f, -2.1f, 3.2f, 1.2f, 1.8f));
        for (float x : new float[]{-1.45f, 1.45f}) {
            skull.add(block("black_concrete", x, 2.6f, -1.52f, 1.4f, 1.2f, 0.2f));
            skull.add(block("shroomlight", x, 2.5f, -1.6f, 0.6f, 0.5f, 0.2f).glow(0xFF4411));
            skull.add(block("bone_block", x, 3.45f, -1.6f, 1.8f, 0.4f, 0.5f).rotZ(x * 0.16));
            skull.add(block("black_concrete", x * 0.35f, 1.45f, -3.02f, 0.3f, 0.45f, 0.1f));
        }
        for (float x = -1.35f; x <= 1.4f; x += 0.54f) skull.add(block("white_concrete", x, 0.35f, -2.9f, 0.26f, 0.55f, 0.26f));
        jaw = bone();
        jaw.add(block("bone_block[axis=z]", 0, -0.55f, -1.7f, 3.4f, 0.7f, 3.2f));
        for (float x = -1.35f; x <= 1.4f; x += 0.54f) jaw.add(block("white_concrete", x, 0, -3.1f, 0.26f, 0.5f, 0.26f));
        for (float x : new float[]{-1.75f, 1.75f}) jaw.add(block("bone_block", x, 0.1f, -0.2f, 0.5f, 1.6f, 0.6f));
        leftHorn = horn(-1);
        rightHorn = horn(1);
        launched = stage.warn();
        pick(0, 0);
    }

    private Bone horn(int side) {
        Bone horn = bone();
        float x = 0, y = 0;
        for (int i = 0; i < 6; i++) {
            float size = 1.3f - i * 0.17f;
            horn.add(block(i < 4 ? "polished_basalt" : "gilded_blackstone", side * x, y, 0, size, 1.1f, size)
                    .rotZ(-side * (1.25 - i * 0.22)));
            x += 0.85f - i * 0.1f;
            y += 0.25f + i * 0.17f;
        }
        return horn;
    }

    /** A landing place a fair run from where the player is. */
    private void pick(float fromX, float fromZ) {
        for (int i = 0; i < 40; i++) {
            double a = stage.random.nextDouble() * TAU;
            float r = stage.random.nextFloat() * 6.5f;
            spotX = sin(a) * r;
            spotZ = cos(a) * r;
            float far = (float) Math.hypot(spotX - fromX, spotZ - fromZ);
            if (far >= 4 && far <= 7) return;
        }
    }

    @Override
    protected float yardRadius() {
        return 9.5f;
    }

    private int flight() {
        float base = stage.option("flight-ticks") - returned * stage.option("speed-up");
        return Math.max(26, ticks(Math.max(32, base)));
    }

    @Override
    protected int window() {
        return 100 + need * (Math.round(stage.option("flight-ticks")) * 3 / 2 + 40);
    }

    @Override
    protected String task() {
        return "Punch the fire back!";
    }

    private float radius() {
        return stage.option("blast-radius") * stage.size();
    }

    private float[] shot(int t) {
        if (punched >= 0) {
            float u = clamp01((t - punched) / (flight() / 2f));
            return new float[]{lerp(turnedX, 0, u), lerp(turnedY, 3, u) + 2 * u * (1 - u), lerp(turnedZ, MOUTH, u)};
        }
        float u = clamp01((t - launched) / (float) flight());
        return new float[]{lerp(0, spotX, u), lerp(3, 1.3f, u) + 7 * u * (1 - u), lerp(MOUTH, spotZ, u)};
    }

    private boolean reachable(int t) {
        return punched < 0 && t >= launched + flight() - 14 && t < launched + flight();
    }

    @Override
    protected List<Hit> hazard(int t) {
        List<Hit> hits = new ArrayList<>();
        float speed = 0.38f * stage.speed();
        for (int swat : swats) {
            float radius = (t - swat) * speed;
            if (radius >= 0 && radius <= 24) hits.add(new Hit.Ring(0, Z - 2, radius, 0.5f * stage.size(), 0, 0.7f));
        }
        return hits;
    }

    @Override
    protected void work(int t, Frame f) {
        if (returned >= need) return;
        if (punched >= 0) {
            if (t >= punched + flight() / 2) {
                returned++;
                punched = -1;
                launched = t + 14;
                f.sound("entity.generic.explode", 0, 3, 8, 2.5f, 1.2f);
                f.particle("EXPLOSION", 0, 3, MOUTH, 4, 0.8f);
                if (returned < need) swats.add(launched);
            }
        } else if (t == launched + flight()) {
            missed = t;
            launched = t + 20;
            f.sound("entity.generic.explode", spotX, 1, spotZ, 3f, 0.6f);
            f.particle("EXPLOSION", spotX, 0.8f, spotZ, 6, 1.4f);
            f.particle("LAVA", spotX, 0.6f, spotZ, 20, 1.2f);
        } else if (t == launched - 1 && t > stage.warn()) {
            pick(stage.target.pos.x, stage.target.pos.z);
        }
    }

    @Override
    public void onStrike(String id, Actor by) {
        if (!reachable(now)) return;
        float[] at = shot(now);
        turnedX = at[0];
        turnedY = at[1];
        turnedZ = at[2];
        punched = now;
    }

    @Override
    protected boolean done() {
        return returned >= need;
    }

    @Override
    protected void draw(int t, Frame f) {
        float rise = smooth(t / 24f);
        float boom = succeeded() ? smooth((t - succeededAt()) / 20f) : 0;
        boolean spitting = t >= launched - 8 && t < launched + 6 && !succeeded();
        float y = -9 * (1 - rise) + sin(t * 0.07) * 0.2f - boom * 3;
        f.bone(skull).at(0, y + 1.6f, Z).rotZ(boom * 0.3f);
        f.bone(jaw).at(0, y + 1.6f - boom, Z).rotX(spitting ? -0.55f : -0.12f - boom * 0.8f);
        boolean half = returned * 2 >= need;
        Frame.State left = f.bone(leftHorn).at(-2.6f, y + 5, Z);
        Frame.State right = f.bone(rightHorn).at(2.6f, y + 5, Z);
        if (half) left.at(-5.5f, Math.max(0.2f, y + 5 - 5), Z - 2).rotZ(1.7f);
        if (succeeded()) right.at(5.5f, Math.max(0.2f, 5 - boom * 6), Z - 2).rotZ(-1.7f);
        if (t == 0) f.sound("entity.ender_dragon.growl", 0, 4, 8, 2f, 0.7f);
        if (succeeded() || t >= deadline()) return;
        if (t == launched) f.sound("item.firecharge.use", 0, 3, 8, 3f, 0.6f);
        if (t >= launched) {
            float[] at = shot(t);
            f.prop("shot", "item:fire_charge", at[0], at[1], at[2], 0, 2.2f);
            f.particle("FLAME", at[0], at[1], at[2], 6, 0.3f);
            f.particle("SMOKE", at[0], at[1], at[2], 3, 0.3f);
            if (reachable(t)) {
                f.target("shot", at[0], at[1], at[2], 0.9f);
                halo(f, 0x55FFFF, at[0], at[2], 0.9f, at[1], 10);
            }
            if (punched < 0 && t < launched + flight()) {
                Hit mark = new Hit.Circle(spotX, spotZ, radius(), 0, 2.5f);
                if (t % 4 == 0) f.warn(mark, 0xFF8800);
                if (t == launched + flight() - 14) f.sound("block.note_block.bell", spotX, 1, spotZ, 2f, 1.5f);
            }
        }
        if (missed == t - 1 || missed == t - 2) f.hit(new Hit.Circle(spotX, spotZ, radius(), 0, 2.5f));
    }

    @Override
    protected Coach job(int t, Actor me) {
        if (punched >= 0 || t < launched) return Coach.go(me.pos.x, me.pos.z, "Get ready");
        Coach go = Coach.run(spotX, spotZ, "Meet the fireball").lookingAt(0, MOUTH);
        float[] at = shot(t);
        return reachable(t) && me.distanceXZ(at[0], at[2]) <= 3.6f ? go.striking("shot") : go;
    }
}
