package com.blockforge.chaoscraft.modes.freezingice.attacks.reflex;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

import static com.blockforge.chaoscraft.modes.freezingice.attacks.display.IceShapes.*;

/**
 * A music box with an ice dancer. While it plays you must dance too and never rest. When the tune runs
 * down, everything has to be still. A single sour note means nothing: keep going.
 */
final class MusicBox extends Reflex {
    /** Ticks the tune takes to run down, long enough to stop sliding. */
    private static final int WIND = 24, AGAIN = 16;
    private static final float[] TUNE = {1.0f, 1.26f, 1.5f, 1.26f, 1.68f, 1.5f, 1.12f, 1.26f};

    private int[] dance, wind, stop, end;
    private int[] sour;
    private Bone box, lid, dancer, key;

    @Override
    protected float yard() {
        return 7.5f;
    }

    @Override
    protected void make() {
        int n = count("rounds"), hiccups = count("hiccups");
        dance = new int[n];
        wind = new int[n];
        stop = new int[n];
        end = new int[n];
        sour = new int[hiccups];
        int at = stage.warn();
        for (int i = 0; i < n; i++) {
            dance[i] = at;
            wind[i] = at + paced(stage.option("dance-ticks") + stage.random.nextInt(24), 30);
            stop[i] = wind[i] + WIND;
            end[i] = stop[i] + paced(stage.option("freeze-ticks"), 20);
            at = end[i] + AGAIN;
        }
        for (int h = 0; h < hiccups; h++) {
            int i = stage.random.nextInt(n);
            sour[h] = dance[i] + (int) random(10, Math.max(11, wind[i] - dance[i] - 8));
        }
        box = bone();
        box(box, "dark_oak_planks", 0, 1.1f, 0, 6.0f, 2.2f, 3.2f);
        box(box, "gold_block", 0, 2.25f, 0, 6.2f, 0.14f, 3.4f);
        box(box, "gold_block", 0, 0.15f, 0, 6.2f, 0.3f, 3.4f);
        for (int side = -1; side <= 1; side += 2) {
            box(box, "gold_block", side * 3.0f, 1.2f, -1.6f, 0.24f, 2.2f, 0.24f);
            box(box, "packed_ice", side * 1.5f, 1.2f, -1.62f, 1.6f, 1.2f, 0.06f);
            box(box, "gold_block", side * 1.5f, 1.2f, -1.66f, 0.5f, 0.5f, 0.06f).rotZ(Math.PI / 4);
        }
        lid = bone();
        box(lid, "dark_oak_planks", 0, 1.9f, 0, 6.2f, 3.8f, 0.3f);
        box(lid, "light_blue_stained_glass", 0, 1.9f, -0.2f, 5.2f, 3.0f, 0.1f);
        box(lid, "gold_block", 0, 3.85f, 0, 6.3f, 0.2f, 0.4f);
        dancer = bone();
        disc(dancer, "gold_block", 0.7f, 0.14f, 0.07f, 3);
        box(dancer, "packed_ice", 0, 0.9f, 0, 0.22f, 1.5f, 0.22f);
        beam(dancer, "packed_ice", 0, 1.1f, 0, 0.9f, 0.8f, -0.3f, 0.18f);
        disc(dancer, "white_wool", 0.85f, 0.1f, 1.6f, 4);
        box(dancer, "light_blue_wool", 0, 2.1f, 0, 0.5f, 0.9f, 0.34f);
        orb(dancer, "snow_block", 0, 2.85f, 0, 0.27f);
        box(dancer, "blue_ice", 0, 3.2f, 0, 0.34f, 0.2f, 0.34f);
        for (int side = -1; side <= 1; side += 2) beam(dancer, "snow_block", side * 0.2f, 2.3f, 0, side * 0.8f, 3.1f, 0.1f, 0.14f);
        key = bone();
        beam(key, "iron_block", 0, 0, 0, 1.0f, 0, 0, 0.24f);
        for (int side = -1; side <= 1; side += 2) box(key, "iron_block", 1.3f, side * 0.45f, 0, 0.5f, 0.7f, 0.2f);
    }

    @Override
    public int duration() {
        return end[end.length - 1] + 16;
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        for (int i = 0; i < dance.length; i++) {
            if (t >= dance[i] && t < wind[i]) hits.add(new Hit.Idle(0, 0, yard() + 1));
            if (t >= stop[i] && t < end[i]) hits.add(new Hit.Motion(0, 0, yard() + 1));
        }
        return hits;
    }

    @Override
    public Coach coach(int t, Actor me) {
        for (int i = 0; i < dance.length; i++) {
            if (t >= wind[i] && t < end[i]) return new Coach(null, null, false, false, false, "Freeze!");
        }
        double a = Math.atan2(me.pos.x, me.pos.z) + 0.45;
        return Coach.go(sin(a) * 3.2f, cos(a) * 3.2f, "Keep moving!");
    }

    @Override
    protected void pose(int t, Frame f) {
        float rise = smooth(t / 20f);
        float z = yard() + 2.4f;
        // How fast the works turn: full while it plays, running down to nothing before each stop
        float turned = 0;
        float now = 0;
        for (int i = 0; i < dance.length; i++) {
            int from = i == 0 ? 0 : end[i - 1];
            turned += Math.max(0, Math.min(t, wind[i]) - from);
            float u = clamp(t - wind[i], 0, WIND);
            turned += u - u * u / (2 * WIND);
            if (t >= from && t < wind[i]) now = 1;
            else if (t >= wind[i] && t < stop[i]) now = 1 - (t - wind[i]) / (float) WIND;
        }
        if (t >= end[end.length - 1]) turned += t - end[end.length - 1];
        f.bone(box).at(0, -4.5f * (1 - rise), z);
        f.bone(lid).at(0, 2.3f - 6 * (1 - rise), z + 1.6f).rotX(0.35 * smooth((t - 6) / 16f));
        f.bone(dancer).at(0, 2.35f - 6 * (1 - rise), z - 0.4f).rotY(turned * 0.16f);
        f.bone(key).at(3.1f, 1.2f - 4.5f * (1 - rise), z).rotX(turned * 0.22f);
        boolean off = false;
        for (int at : sour) {
            if (t == at) {
                f.sound("block.note_block.bass", 0, 3, z, 4f, 0.7f);
                off = true;
            }
            off |= t > at && t < at + 5;
        }
        if (now > 0 && !off) {
            int beat = Math.round(6 / Math.max(0.3f, now));
            if (t % beat == 0) {
                float note = TUNE[(t / beat) % TUNE.length] * (0.7f + 0.3f * now);
                f.sound("block.note_block.chime", 0, 3, z, 4f, note);
                f.sound("block.note_block.harp", 0, 3, z, 2f, note / 2 + 0.2f);
                f.particle("NOTE", 0, 5.8f, z - 0.4f, 2, 1f);
            }
        }
        for (int i = 0; i < dance.length; i++) {
            if (t == dance[i]) f.notice("Dance!", 0xFFDD66);
            if (t == wind[i]) f.sound("block.iron_trapdoor.close", 0, 2, z, 4f, 0.5f);
            if (t == stop[i] - 14) f.notice("It is running down...", 0xAADDFF);
            if (t == stop[i]) {
                f.notice("Freeze!", 0x55AAFF);
                f.sound("block.glass.break", 0, 2, 0, 3f, 1.8f);
            }
            if (t >= stop[i] && t < end[i] && t % 6 == 0) {
                for (int k = 0; k < 20; k++) {
                    double a = Math.PI * 2 * k / 20;
                    f.dust(0x99DDFF, sin(a) * yard(), 0.3f, cos(a) * yard(), 2, 0.3f, 1.8f);
                }
            }
        }
    }
}
