package com.blockforge.chaoscraft.modes.tutorial.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;
import org.joml.Vector3f;

import java.util.List;

/**
 * A teacher's giant rubber stamp floats over your head, picks its spot and stamps a red star there.
 * Once the yellow square is down, step out of it.
 */
class RubberStamp extends Lesson {
    private Bone stamp, frame, print;
    private float half;
    private int count, lock, rest;
    private int[] locks, slams;
    private final Vector3f[] spots = new Vector3f[16];
    private float[] turns;
    private final Vector3f hover = new Vector3f();

    @Override
    protected void build() {
        half = stage.option("pad-size") * stage.size() / 2;
        count = Math.round(stage.option("stamps"));
        lock = beat(stage.option("lock-ticks"), 20);
        rest = beat(22, 16);
        locks = new int[count];
        slams = new int[count];
        turns = new float[count];
        int at = Math.max(4, stage.warn() + 4 - lock);
        for (int i = 0; i < count; i++) {
            locks[i] = at;
            slams[i] = at + lock;
            turns[i] = stage.random.nextBoolean() ? 0 : (float) Math.PI / 4;
            at = slams[i] + rest;
        }

        float s = half * 2;
        stamp = bone();
        stamp.add(Props.box("red_concrete", 0, 0.15f, 0, s, 0.3f, s));
        stamp.add(Props.box("stripped_dark_oak_log", 0, 0.55f, 0, s * 0.96f, 0.5f, s * 0.96f));
        stamp.add(Props.box("gold_block", 0, 0.86f, 0, s * 0.7f, 0.14f, s * 0.7f));
        stamp.add(Props.box("dark_oak_planks", 0, 1.15f, 0, s * 0.5f, 0.45f, s * 0.5f));
        stamp.add(Props.box("stripped_oak_log", 0, 2.0f, 0, 0.55f, 1.3f, 0.55f));
        stamp.add(Props.box("gold_block", 0, 2.72f, 0, 0.75f, 0.18f, 0.75f));
        for (Part part : Shapes.orb("stripped_cherry_log", 0.7f)) {
            part.center.set(0, 3.35f, 0);
            stamp.add(part.ghost());
        }
        frame = bone();
        for (int side = -1; side <= 1; side += 2) {
            frame.add(Props.box("yellow_concrete", side * half, 0.04f, 0, 0.14f, 0.06f, s + 0.14f));
            frame.add(Props.box("yellow_concrete", 0, 0.04f, side * half, s + 0.14f, 0.06f, 0.14f));
        }
        print = bone();
        float r = half * 0.85f;
        for (int i = 0; i < 5; i++) {
            double a = Math.PI * 2 * i / 5;
            double b = Math.PI * 2 * (i + 2) / 5;
            print.add(Props.beam("red_concrete", sin(a) * r, 0.03f, cos(a) * r, sin(b) * r, 0.03f, cos(b) * r, 0.16f));
        }
        hover.set(0, 6, 2);
    }

    @Override
    public int duration() {
        return slams[count - 1] + rest + 20;
    }

    private Hit.Rect zone(int i) {
        return new Hit.Rect(spots[i].x, spots[i].z, half, half, turns[i], 0, 2.6f);
    }

    @Override
    protected List<Hit> danger(int t) {
        for (int i = 0; i < count; i++) {
            if (spots[i] != null && t >= slams[i] && t < slams[i] + 3) return List.of(zone(i));
        }
        return List.of();
    }

    @Override
    protected void show(int t, Frame f) {
        int i = 0;
        while (i < count - 1 && t >= slams[i] + rest) i++;
        if (t == locks[i]) {
            spots[i] = ahead(stage.target, lock, null);
            replan();
            f.sound("block.note_block.bit", spots[i].x, 1, spots[i].z, 2f, 1.4f);
        }
        Vector3f spot = spots[i];
        float y = 5.5f;
        if (spot == null) {
            // Floating along after you while it makes up its mind
            hover.x += (stage.target.pos.x - hover.x) * 0.15f;
            hover.z += (stage.target.pos.z - hover.z) * 0.15f;
        } else {
            hover.x += (spot.x - hover.x) * 0.35f;
            hover.z += (spot.z - hover.z) * 0.35f;
            float fall = clamp01((t - (slams[i] - 5)) / 5f);
            float lift = smooth((t - slams[i] - 8) / 10f);
            y = lerp(5.5f, 0, fall * fall);
            y = lerp(y, 5.5f, lift);
            if (t >= slams[i] - 1 && t <= slams[i] + 3) hover.set(spot.x, hover.y, spot.z);
        }
        boolean gone = t >= slams[count - 1] + rest;
        float away = smooth((t - slams[count - 1] - rest) / 18f);
        float wobble = spot != null && t < slams[i] - 5 ? sin(t * 1.1) * 0.08f : 0;
        Frame.State state = f.bone(stamp).at(hover.x, y + (gone ? away * 8 : 0) + (1 - smooth(t / 14f)) * 6, hover.z)
                .rotY(turns[i]).rotZ(wobble);
        if (away >= 1) state.hide();

        if (spot != null && t < slams[i]) {
            f.bone(frame).at(spot.x, 0, spot.z).rotY(turns[i]);
            mark(f, t, zone(i));
        } else {
            hide(f, frame);
        }
        // The star stays where the last stamp came down until the next one picks a spot
        int last = -1;
        for (int k = 0; k < count; k++) if (t >= slams[k]) last = k;
        if (last >= 0 && t < slams[last] + 30) {
            f.bone(print).at(spots[last].x, 0, spots[last].z).rotY(turns[last]);
        } else {
            hide(f, print);
        }
        if (spot != null && t == slams[i]) {
            f.sound("item.mace.smash_ground", spot.x, 0, spot.z, 2f, 1.1f);
            f.sound("block.slime_block.place", spot.x, 0, spot.z, 2f, 0.6f);
            f.particle("CLOUD", spot.x, 0.2f, spot.z, 24, half);
            f.dust(0xE02020, spot.x, 0.3f, spot.z, 30, half * 0.7f, 1.8f);
        }
        if (spot != null && t == slams[i] + 8) f.sound("entity.experience_orb.pickup", spot.x, 1, spot.z, 1.5f, 1.2f);
    }
}
