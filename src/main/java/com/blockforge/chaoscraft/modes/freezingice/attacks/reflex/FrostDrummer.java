package com.blockforge.chaoscraft.modes.freezingice.attacks.reflex;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import static com.blockforge.chaoscraft.modes.freezingice.attacks.display.IceShapes.*;

/**
 * A war drum of ice and hide, beaten by a figure of frost. Every beat sends a ring of shards across the
 * floor, the beat quickens, and now and then a mallet stops short of the skin: a bluff.
 */
final class FrostDrummer extends Reflex {
    private static final float DRUM = 8.8f, EDGE = 1.9f, SWING = 1.0f;
    private static final int RINGS = 4, SHARDS = 20;

    private int[] beats;
    private boolean[] fake;
    private float speed, band;
    private Bone drum, drummer;
    private final Bone[] arms = new Bone[2];
    private final Bone[][] shards = new Bone[RINGS][SHARDS];

    @Override
    protected float yard() {
        return 7;
    }

    @Override
    protected void make() {
        int real = count("beats"), bluffs = count("fakes"), total = real + bluffs;
        beats = new int[total];
        fake = new boolean[total];
        List<Integer> places = new ArrayList<>();
        for (int i = 1; i < total; i++) places.add(i);
        Collections.shuffle(places, stage.random);
        for (int i : places) {
            if (bluffs > 0 && !fake[i - 1] && !(i + 1 < total && fake[i + 1])) {
                fake[i] = true;
                bluffs--;
            }
        }
        int quickest = paced(stage.option("quickest"), 15);
        int slowest = paced(32, quickest + 4);
        int at = stage.warn() + 18;
        for (int i = 0; i < total; i++) {
            beats[i] = at;
            at += Math.round(lerp(slowest, quickest, i / (float) Math.max(1, total - 1)));
        }
        speed = fast(0.45f, 0.32f, 0.75f);
        band = clamp(0.35f * stage.size(), 0.25f, 0.5f);

        drum = bone();
        ring(drum, "spruce_planks", 1.55f, 14, 0.3f, 1.8f, 1.35f);
        ring(drum, "packed_ice", 1.7f, 16, 0.3f, 0.3f, 0.45f);
        ring(drum, "packed_ice", 1.7f, 16, 0.3f, 0.3f, 2.25f);
        disc(drum, "white_wool", 1.6f, 0.1f, 2.35f, 3);
        for (int i = 0; i < 12; i++) {
            double a = Math.PI * 2 * i / 12, b = Math.PI * 2 * (i + 1) / 12;
            beam(drum, "iron_chain[axis=y]", sin(a) * 1.75f, i % 2 == 0 ? 0.5f : 2.2f, cos(a) * 1.75f,
                    sin(b) * 1.75f, i % 2 == 0 ? 2.2f : 0.5f, cos(b) * 1.75f, 0.14f);
        }
        drummer = bone();
        box(drummer, "packed_ice", 0, 2.6f, 0, 1.7f, 2.4f, 1.0f);
        box(drummer, "blue_ice", 0, 0.8f, 0, 2.0f, 1.6f, 1.2f);
        orb(drummer, "snow_block", 0, 4.6f, 0, 0.7f);
        for (int side = -1; side <= 1; side += 2) {
            box(drummer, "black_concrete", side * 0.25f, 4.75f, -0.68f, 0.22f, 0.22f, 0.08f).glow(0x66DDFF);
            spike(drummer, side * 0.6f, 4.9f, 0, 1.0f, 0.34f);
            box(drummer, "snow_block", side * 1.05f, 3.6f, 0, 0.8f, 0.6f, 0.9f);
        }
        for (int a = 0; a < 2; a++) {
            arms[a] = bone();
            beam(arms[a], "packed_ice", 0, 0, 0, 0, 0, -1.9f, 0.4f);
            beam(arms[a], "stripped_spruce_log", 0, 0, -1.8f, 0, 0, -2.7f, 0.18f);
            orb(arms[a], "snow_block", 0, 0, -2.85f, 0.34f);
        }
        for (Bone[] ring : shards) {
            for (int i = 0; i < SHARDS; i++) {
                ring[i] = bone();
                beam(ring[i], i % 2 == 0 ? "packed_ice" : "light_blue_stained_glass", 0, 0, 0, 0, 0.55f, 0, 0.22f);
            }
        }
    }

    private float radius(int i, int t) {
        return EDGE + (t - beats[i]) * speed;
    }

    private boolean alive(int i, int t) {
        return !fake[i] && t >= beats[i] && radius(i, t) <= DRUM + yard() + 1;
    }

    @Override
    public int duration() {
        return beats[beats.length - 1] + Math.round((DRUM + yard() + 1 - EDGE) / speed) + 8;
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        for (int i = 0; i < beats.length; i++) {
            if (alive(i, t)) hits.add(new Hit.Ring(0, DRUM, radius(i, t), band, 0, 0.6f));
        }
        return hits;
    }

    @Override
    protected void pose(int t, Frame f) {
        float up = smooth(t / 18f);
        f.bone(drum).at(0, -3.2f * (1 - up), DRUM);
        f.bone(drummer).at(0, -6 * (1 - up), DRUM + 2.4f);
        int slot = 0;
        for (int i = 0; i < beats.length; i++) {
            int u = t - beats[i];
            if (u == -12) f.sound("block.wool.hit", 0, 4, DRUM, 2f, 0.6f);
            if (u == 0) {
                if (fake[i]) {
                    f.sound("block.note_block.hat", 0, 3, DRUM, 3f, 0.6f);
                } else {
                    f.sound("block.note_block.basedrum", 0, 3, DRUM, 4f, 0.6f);
                    f.sound("entity.warden.heartbeat", 0, 2, DRUM, 3f, 1.2f);
                    f.particle("SNOWFLAKE", 0, 2.6f, DRUM, 30, 1.2f);
                }
            }
            if (alive(i, t) && slot < RINGS) show(f, shards[slot++], radius(i, t), t);
        }
        while (slot < RINGS) {
            for (Bone bone : shards[slot]) f.bone(bone).hide();
            slot++;
        }
        for (int a = 0; a < 2; a++) {
            float lift = 0.8f;
            for (int i = a; i < beats.length; i += 2) {
                int u = t - beats[i];
                if (u > 8 || u < -14) continue;
                float down = fake[i] ? 0.35f : -0.5f;
                if (u < -4) lift = lerp(0.8f, 1.35f, smooth((u + 14) / 10f));
                else if (u <= 0) lift = lerp(1.35f, down, (u + 4) / 4f);
                else lift = lerp(down, 0.8f, smooth(u / 8f));
            }
            f.bone(arms[a]).at((a == 0 ? -1 : 1) * 0.9f, 3.6f - 6 * (1 - up), DRUM + 2.3f).rotX(lift);
        }
        if (t % 8 == 0) f.particle("SNOWFLAKE", 0, 3, DRUM, 6, 1.5f);
    }

    /** Lays one ring of shards along the arc that faces the floor. */
    private void show(Frame f, Bone[] ring, float radius, int t) {
        for (int i = 0; i < SHARDS; i++) {
            float a = -SWING + 2 * SWING * i / (SHARDS - 1);
            float x = sin(a) * radius, z = DRUM - cos(a) * radius;
            Frame.State state = f.bone(ring[i]);
            if (Math.hypot(x, z) > yard() + 0.6f) {
                state.hide();
                continue;
            }
            state.at(x, 0, z).scale(1, 1 + 0.2f * sin(i * 2 + t * 0.7), 1);
            if (i % 5 == 0 && t % 2 == 0) f.particle("SNOWFLAKE", x, 0.3f, z, 2, 0.2f);
        }
    }
}
