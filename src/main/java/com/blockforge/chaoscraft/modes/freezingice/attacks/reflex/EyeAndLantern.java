package com.blockforge.chaoscraft.modes.freezingice.attacks.reflex;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import static com.blockforge.chaoscraft.modes.freezingice.attacks.display.IceShapes.*;

/**
 * Two things appear in the whiteout. The great frozen eye opens: look away from it. The lost lantern
 * flares: look straight at it. Sometimes both at once, on opposite sides of you.
 */
final class EyeAndLantern extends Reflex {
    private static final float AWAY = 6;
    private static final int ACTIVE = 6;

    private boolean[] eye, lamp;
    private float[][] eyeAt, lampAt;
    private int read, gap;
    private Bone ball, upper, lower, post, flame;

    @Override
    protected float yard() {
        return 6;
    }

    @Override
    protected void make() {
        int n = count("signs"), both = Math.min(count("both"), n - 2);
        eye = new boolean[n];
        lamp = new boolean[n];
        eyeAt = new float[n][];
        lampAt = new float[n][];
        for (int i = 0; i < n; i++) {
            eye[i] = i == 0 || i != 1 && stage.random.nextBoolean();
            lamp[i] = !eye[i];
        }
        List<Integer> places = new ArrayList<>();
        for (int i = 2; i < n; i++) places.add(i);
        Collections.shuffle(places, stage.random);
        for (int i = 0; i < both; i++) eye[places.get(i)] = lamp[places.get(i)] = true;
        read = paced(stage.option("read-ticks"), 18);
        gap = read + paced(14, 10);

        ball = bone();
        orb(ball, "snow_block", 0, 0, 0, 1.3f);
        box(ball, "blue_ice", 0, 0, 1.3f, 1.2f, 1.2f, 0.2f);
        box(ball, "blue_ice", 0, 0, 1.3f, 1.2f, 1.2f, 0.19f).rotZ(Math.PI / 4);
        box(ball, "black_concrete", 0, 0, 1.45f, 0.5f, 0.9f, 0.12f).glow(0xFF3355);
        for (int i = 0; i < 8; i++) {
            double a = Math.PI * 2 * i / 8;
            beam(ball, "packed_ice", sin(a) * 1.3f, cos(a) * 1.3f, 0, sin(a) * 2.4f, cos(a) * 2.4f, -0.4f, 0.28f);
        }
        upper = bone();
        box(upper, "packed_ice", 0, 0.65f, 1.55f, 2.5f, 1.3f, 0.2f);
        box(upper, "snow_block", 0, 0.05f, 1.62f, 2.6f, 0.2f, 0.2f);
        lower = bone();
        box(lower, "packed_ice", 0, -0.65f, 1.55f, 2.5f, 1.3f, 0.2f);
        box(lower, "snow_block", 0, -0.05f, 1.62f, 2.6f, 0.2f, 0.2f);
        post = bone();
        box(post, "spruce_log", 0, 1.5f, 0, 0.4f, 3.0f, 0.4f);
        box(post, "spruce_planks", 0, 3.05f, 0.45f, 0.24f, 0.24f, 1.2f);
        box(post, "iron_chain[axis=y]", 0, 2.75f, 0.9f, 0.3f, 0.5f, 0.3f);
        box(post, "lantern", 0, 2.2f, 0.9f, 1.0f, 1.0f, 1.0f);
        box(post, "snow_block", 0, 3.25f, 0.45f, 0.36f, 0.14f, 1.3f);
        flame = bone();
        orb(flame, "glowstone", 0, 2.25f, 0.9f, 0.55f);
    }

    private int appears(int i) {
        return stage.warn() + 4 + i * gap;
    }

    private int flare(int i) {
        return appears(i) + read;
    }

    @Override
    public int duration() {
        return flare(eye.length - 1) + ACTIVE + 14;
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        for (int i = 0; i < eye.length; i++) {
            if (t < flare(i) || t >= flare(i) + ACTIVE) continue;
            if (eyeAt[i] != null) hits.add(new Hit.Stare(eyeAt[i][0], eyeAt[i][1], 0, 0, 24));
            if (lampAt[i] != null) hits.add(new Hit.Unseen(lampAt[i][0], lampAt[i][1], 0, 0, 24));
        }
        return hits;
    }

    @Override
    public Coach coach(int t, Actor me) {
        for (int i = 0; i < eye.length; i++) {
            if (t < flare(i) - 8 || t >= flare(i) + ACTIVE) continue;
            // With both up they are on opposite sides, so facing the lantern also turns from the eye
            if (lampAt[i] != null) {
                return new Coach(null, null, false, false, false, "Look at the lantern!")
                        .lookingAt(lampAt[i][0], lampAt[i][1]);
            }
            if (eyeAt[i] != null) {
                return new Coach(null, null, false, false, false, "Look away from the eye!")
                        .lookingAt(me.pos.x * 2 - eyeAt[i][0], me.pos.z * 2 - eyeAt[i][1]);
            }
        }
        return Coach.NONE;
    }

    @Override
    protected void pose(int t, Frame f) {
        Frame.State orb = f.bone(ball), top = f.bone(upper), bottom = f.bone(lower);
        Frame.State pole = f.bone(post), light = f.bone(flame);
        orb.hide();
        top.hide();
        bottom.hide();
        pole.hide();
        light.hide();
        Actor prey = stage.target;
        for (int i = 0; i < eye.length; i++) {
            if (t == appears(i)) {
                float front = heading(prey.facing.x, prey.facing.z);
                if (eye[i]) {
                    float a = front + random(-0.3f, 0.3f);
                    eyeAt[i] = new float[]{prey.pos.x + sin(a) * AWAY, prey.pos.z + cos(a) * AWAY};
                    f.sound("entity.elder_guardian.ambient", eyeAt[i][0], 2, eyeAt[i][1], 4f, 0.7f);
                }
                if (lamp[i]) {
                    float a = front + (float) Math.PI + random(-0.3f, 0.3f);
                    lampAt[i] = new float[]{prey.pos.x + sin(a) * AWAY, prey.pos.z + cos(a) * AWAY};
                    f.sound("block.bell.resonate", lampAt[i][0], 2, lampAt[i][1], 4f, 1.6f);
                }
                replan();
            }
            int u = t - appears(i);
            if (u < 0 || t >= flare(i) + ACTIVE + 6) continue;
            float up = smooth(u / 8f) * (1 - smooth((t - flare(i) - ACTIVE) / 6f));
            if (eyeAt[i] != null) {
                float x = eyeAt[i][0], z = eyeAt[i][1], y = 2.6f - 6 * (1 - up);
                float yaw = heading(prey.pos.x - x, prey.pos.z - z);
                // The lids part as the gaze gathers
                float part = smooth((u - read * 0.35f) / (read * 0.65f));
                orb.at(x, y, z).rotY(yaw);
                top.at(x, y + part * 1.1f, z).rotY(yaw).scale(1, 1 - part * 0.6f, 1);
                bottom.at(x, y - part * 1.1f, z).rotY(yaw).scale(1, 1 - part * 0.6f, 1);
                if (t >= flare(i) && t < flare(i) + ACTIVE) f.dust(0xFF3355, x, y, z, 30, 1.2f, 2.0f);
                if (t == flare(i)) f.sound("entity.elder_guardian.curse", x, 2, z, 3f, 1.6f);
                if (t == flare(i) - 10) f.notice("Look away!", 0xFF4466);
            }
            if (lampAt[i] != null) {
                float x = lampAt[i][0], z = lampAt[i][1];
                float yaw = heading(prey.pos.x - x, prey.pos.z - z);
                pole.at(x, -4 * (1 - up), z).rotY(yaw);
                boolean bright = t >= flare(i) - 8;
                if (bright) light.at(x, -4 * (1 - up), z).rotY(yaw);
                f.particle("FLAME", x + sin(yaw) * 0.9f, 2.2f, z + cos(yaw) * 0.9f, bright ? 12 : 2, bright ? 0.6f : 0.2f);
                if (t == flare(i) - 8) {
                    f.sound("entity.blaze.shoot", x, 2, z, 3f, 0.8f);
                    if (eyeAt[i] == null) f.notice("Look at the lantern!", 0xFFBB33);
                }
            }
        }
        if (t % 4 == 0) f.particle("WHITE_ASH", prey.pos.x, 2.5f, prey.pos.z, 30, 4);
    }
}
