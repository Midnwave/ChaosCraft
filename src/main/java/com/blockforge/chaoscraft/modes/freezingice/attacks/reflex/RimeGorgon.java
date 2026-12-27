package com.blockforge.chaoscraft.modes.freezingice.attacks.reflex;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import static com.blockforge.chaoscraft.modes.freezingice.attacks.display.IceShapes.*;

/**
 * The gorgon of the rime. Her snakes lash across the floor and have to be hopped, and when she opens her
 * eyes you must hop them without looking at her.
 */
final class RimeGorgon extends Reflex {
    private static final float Z = 8.5f, FROM = 6.8f;
    private static final int GAZE = 22, SEGMENTS = 14;

    private int[] lash, gaze;
    private float speed;
    private Bone face, lids;
    private Bone[] snakes, hair;

    @Override
    protected float yard() {
        return 6.5f;
    }

    @Override
    protected void make() {
        int n = count("lashes"), looks = Math.min(count("stares"), n);
        speed = fast(0.42f, 0.32f, 0.7f);
        int gap = paced(stage.option("gap"), 22);
        lash = new int[n];
        for (int i = 0; i < n; i++) lash[i] = stage.warn() + 10 + i * gap;
        List<Integer> places = new ArrayList<>();
        for (int i = 1; i < n; i++) places.add(i);
        Collections.shuffle(places, stage.random);
        places.add(0, 0);
        gaze = new int[looks];
        // Her eyes are widest as that lash reaches the middle of the floor
        for (int i = 0; i < looks; i++) gaze[i] = lash[places.get(i)] + Math.round(FROM / speed) - 12;

        face = bone();
        box(face, "cyan_terracotta", 0, 3.0f, 0, 3.2f, 3.6f, 1.6f);
        box(face, "packed_ice", 0, 1.0f, 0, 1.8f, 0.8f, 1.4f);
        box(face, "cyan_terracotta", 0, 2.8f, -0.95f, 0.5f, 1.1f, 0.4f);
        box(face, "black_concrete", 0, 1.8f, -0.82f, 1.5f, 0.35f, 0.1f);
        for (int side = -1; side <= 1; side += 2) {
            box(face, "quartz_block", side * 0.45f, 1.85f, -0.9f, 0.18f, 0.5f, 0.1f).rotZ(side * 0.15);
            box(face, "black_concrete", side * 0.78f, 3.7f, -0.82f, 0.95f, 0.7f, 0.1f);
            box(face, "sea_lantern", side * 0.78f, 3.7f, -0.9f, 0.6f, 0.45f, 0.08f).glow(0x66FFCC);
            box(face, "packed_ice", side * 0.8f, 4.3f, -0.85f, 1.2f, 0.28f, 0.3f).rotZ(side * -0.2);
        }
        lids = bone();
        for (int side = -1; side <= 1; side += 2) box(lids, "cyan_terracotta", side * 0.78f, 3.7f, -0.98f, 1.0f, 0.75f, 0.08f);
        hair = new Bone[9];
        for (int i = 0; i < hair.length; i++) {
            Bone snake = hair[i] = bone();
            beam(snake, "ice", 0, 0, 0, 0.3f, 1.0f, 0, 0.42f);
            beam(snake, "packed_ice", 0.3f, 1.0f, 0, -0.1f, 1.8f, -0.3f, 0.34f);
            box(snake, "blue_ice", -0.15f, 2.0f, -0.45f, 0.45f, 0.35f, 0.6f);
            box(snake, "redstone_block", -0.15f, 2.08f, -0.75f, 0.3f, 0.08f, 0.06f);
        }
        snakes = new Bone[n];
        for (int i = 0; i < n; i++) {
            Bone snake = snakes[i] = bone();
            for (int k = 0; k < SEGMENTS; k++) {
                float x = -7 + k;
                float wave = 0.16f * sin(k * 1.4 + i), next = 0.16f * sin((k + 1) * 1.4 + i);
                beam(snake, k % 2 == 0 ? "packed_ice" : "blue_ice", x, 0.32f, wave, x + 1, 0.32f, next, 0.4f);
            }
            box(snake, "blue_ice", 7.2f, 0.4f, 0, 0.8f, 0.45f, 0.6f);
            box(snake, "redstone_block", 7.62f, 0.46f, 0, 0.08f, 0.14f, 0.4f);
        }
    }

    @Override
    public int duration() {
        return lash[lash.length - 1] + Math.round((FROM + yard() + 1) / speed) + 10;
    }

    private float z(int i, int t) {
        return FROM - (t - lash[i]) * speed;
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        for (int i = 0; i < lash.length; i++) {
            float z = z(i, t);
            if (t >= lash[i] && z >= -yard() - 0.5f) hits.add(new Hit.Lane(-7, z, 7.4f, z, 0.4f, 0, 0.6f));
        }
        for (int at : gaze) {
            if (t >= at && t < at + GAZE) hits.add(new Hit.Stare(0, Z, 0, 0, 24));
        }
        return hits;
    }

    @Override
    protected void pose(int t, Frame f) {
        float rise = smooth(t / 20f);
        float y = -6 * (1 - rise);
        f.bone(face).at(0, y, Z);
        float shut = 1;
        for (int at : gaze) {
            if (t >= at - 20 && t < at + GAZE + 8) {
                shut = t < at ? 1 - smooth((t - at + 20) / 20f) * 0.85f : t < at + GAZE ? 0 : smooth((t - at - GAZE) / 8f);
                if (t == at - 20) {
                    f.sound("block.respawn_anchor.charge", 0, 4, Z, 4f, 1.4f);
                    f.notice("Her eyes are opening!", 0x66FFCC);
                }
                if (t == at) f.sound("entity.elder_guardian.curse", 0, 4, Z, 3f, 1.4f);
                if (t >= at && t < at + GAZE && t % 2 == 0) {
                    for (int side = -1; side <= 1; side += 2) f.particle("END_ROD", side * 0.78f, 3.7f + y, Z - 1.2f, 6, 0.3f);
                }
            }
        }
        Frame.State lid = f.bone(lids);
        if (shut > 0.05f) lid.at(0, y + (1 - shut) * 0.55f, Z).scale(1, 1, 1);
        else lid.hide();
        for (int i = 0; i < hair.length; i++) {
            double a = -1.9 + 3.8 * i / (hair.length - 1);
            f.bone(hair[i]).at(sin(a) * 1.6f, 4.2f + cos(a) * 0.7f + y, Z)
                    .rotZ(-a * 0.8 + 0.18 * sin(t * 0.17 + i * 1.7)).rotX(0.15 * sin(t * 0.11 + i));
        }
        for (int i = 0; i < lash.length; i++) {
            Frame.State snake = f.bone(snakes[i]);
            float z = z(i, t);
            if (t < lash[i] - 12 || z < -yard() - 1.5f) {
                snake.hide();
                continue;
            }
            float up = smooth((t - lash[i] + 12) / 10f);
            snake.at(0.25f * sin(t * 0.5 + i), -0.9f * (1 - up), Math.min(z, FROM)).scale(1, 1, 1);
            if (t == lash[i] - 10) f.sound("entity.player.attack.sweep", 0, 1, FROM, 3f, 0.5f);
            if (t == lash[i]) f.sound("block.glass.break", 0, 1, FROM, 3f, 1.4f);
            if (t >= lash[i] && t % 3 == 0) {
                for (int k = -2; k <= 2; k++) f.particle("SNOWFLAKE", k * 2.6f, 0.2f, z + 0.4f, 2, 0.3f);
            }
        }
    }
}
