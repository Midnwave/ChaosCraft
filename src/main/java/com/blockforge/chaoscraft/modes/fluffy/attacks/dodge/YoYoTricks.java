package com.blockforge.chaoscraft.modes.fluffy.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

/**
 * A cat with a yo-yo, showing off. Walk the dog rolls it out at you and back again (hop it twice), around
 * the world whips it round your ankles (hop every lap), and the slammer drops it on your head.
 */
public class YoYoTricks extends ZoneScript {
    private static final float YARD = 9;
    private static final int READY = 26;
    private static final float HAND = 7;

    private enum Trick { WALK, WORLD, SLAM }

    private record Lock(float x, float z, float distance, float angle) {}

    private Bone yoyo, string, paw, mark, fence;
    private final List<Trick> tricks = new ArrayList<>();
    private Lock[] locks;
    private int[] starts;
    private float size;

    @Override
    protected void build() {
        size = stage.size();
        int count = Math.round(stage.option("tricks"));
        Trick last = null;
        for (int i = 0; i < count; i++) {
            Trick next;
            if (i < 3) {
                next = Trick.values()[i];
            } else {
                do {
                    next = Trick.values()[stage.random.nextInt(3)];
                } while (next == last);
            }
            tricks.add(next);
            last = next;
        }
        java.util.Collections.shuffle(tricks, stage.random);
        starts = new int[count];
        locks = new Lock[count];
        int at = stage.warn();
        for (int i = 0; i < count; i++) {
            starts[i] = at;
            at += length(tricks.get(i));
        }
        yoyo = bone();
        for (int side = -1; side <= 1; side += 2) {
            yoyo.addAll(FluffyShapes.turnZ(Shapes.disc("red_concrete", 0.45f, 0.2f, side * 0.17f, 5), Math.PI / 2));
            yoyo.addAll(FluffyShapes.turnZ(Shapes.disc("yellow_concrete", 0.2f, 0.1f, side * 0.3f, 4), Math.PI / 2));
        }
        yoyo.parts.forEach(Part::ghost);
        string = bone().add(FluffyShapes.box("white_wool", 0, 0, 0.5f, 0.09f, 0.09f, 1));
        paw = bone();
        FluffyShapes.paw(paw, 1.1f * size, "black_wool", "pink_concrete");
        paw.add(FluffyShapes.box("black_wool", 0, 3.2f, -1.2f, 1.7f, 4.5f, 1.5f));
        mark = bone();
        FluffyShapes.ring(mark, "red_concrete", 0, 0.06f, 0, 2.1f * size, 22, 0.18f, 0.08f);
        fence = bone();
        FluffyShapes.candyFence(fence, YARD);
    }

    private int length(Trick trick) {
        return READY + switch (trick) {
            case WALK -> 2 * (int) Math.ceil(YARD * 1.5f / pace()) + 14;
            case WORLD -> laps() * lapTicks() + 10;
            case SLAM -> 30;
        };
    }

    private float pace() {
        return 0.42f * stage.speed();
    }

    private int laps() {
        return Math.round(stage.option("laps"));
    }

    private int lapTicks() {
        return Math.max(20, Math.round(30 / stage.speed()));
    }

    @Override
    public Fence fence(int t) {
        return Fence.circle(0, 0, YARD);
    }

    @Override
    public int duration() {
        int last = starts.length - 1;
        return starts[last] + length(tricks.get(last)) + 6;
    }

    private int phase(int t) {
        int i = 0;
        while (i + 1 < starts.length && t >= starts[i + 1]) i++;
        return i;
    }

    /** Where the yo-yo is on the floor during trick i, {x, z, height}, or null when it is not striking. */
    private float[] spot(int i, int t) {
        Lock lock = locks[i];
        int into = t - starts[i] - READY;
        if (lock == null || into < 0) return null;
        switch (tricks.get(i)) {
            case WALK -> {
                float far = lock.distance() + 3;
                int out = (int) Math.ceil(far / pace());
                float gone = into <= out ? into * pace() : into <= out + 8 ? far : far - (into - out - 8) * pace();
                if (gone < 0 || into > out * 2 + 8) return null;
                gone = Math.min(far, gone);
                return new float[]{lock.x() * gone / lock.distance(), lock.z() * gone / lock.distance() + 0, 0.4f};
            }
            case WORLD -> {
                if (into >= laps() * lapTicks()) return null;
                float angle = lock.angle() + 1.3f + (float) (Math.PI * 2) * into / lapTicks();
                return new float[]{sin(angle) * (YARD - 0.5f), cos(angle) * (YARD - 0.5f), 0.4f};
            }
            default -> {
                if (into > 30) return null;
                float fall = smooth((into - 16) / 8f);
                return new float[]{lock.x(), lock.z(), lerp(8, 0.6f, fall)};
            }
        }
    }

    @Override
    protected List<Hit> danger(int t) {
        int i = phase(t);
        Lock lock = locks[i];
        float[] at = spot(i, t);
        if (lock == null) return List.of();
        int into = t - starts[i] - READY;
        List<Hit> hits = new ArrayList<>();
        switch (tricks.get(i)) {
            case WALK -> {
                if (at != null) hits.add(new Hit.Circle(at[0], at[1], 0.55f, 0, 0.75f));
            }
            case WORLD -> {
                if (at != null) {
                    float now = lock.angle() + 1.3f + (float) (Math.PI * 2) * into / lapTicks();
                    float before = now - (float) (Math.PI * 2) / lapTicks();
                    hits.add(new Hit.Sector(0, 0, 0, YARD + 0.3f, before, now, 0, 0.7f));
                }
            }
            case SLAM -> {
                if (into >= 23 && into <= 26) hits.add(new Hit.Circle(lock.x(), lock.z(), 2.1f * size, 0, 3));
                // A ripple runs out from where it landed
                if (into >= 30 && into <= 29 + 14) {
                    hits.add(new Hit.Ring(lock.x(), lock.z(), 2.1f * size + (into - 30) * 0.3f, 0.3f, 0, 0.5f));
                }
            }
        }
        return hits;
    }

    private void aim(int i) {
        float x = stage.target.pos.x, z = stage.target.pos.z;
        float out = (float) Math.hypot(x, z);
        if (out > YARD - 0.3f) {
            x *= (YARD - 0.3f) / out;
            z *= (YARD - 0.3f) / out;
            out = YARD - 0.3f;
        }
        if (out < 2.5f) {
            // Too near the middle: throw it past them
            double a = out < 0.2f ? stage.random.nextDouble() * Math.PI * 2 : Math.atan2(x, z);
            x = sin(a) * 2.5f;
            z = cos(a) * 2.5f;
            out = 2.5f;
        }
        float angle = (float) Math.atan2(x, z);
        locks[i] = new Lock(x, z, out, angle);
        replan();
    }

    @Override
    protected void show(int t, Frame f) {
        int i = phase(t);
        Trick trick = tricks.get(i);
        if (t == starts[i]) {
            aim(i);
            f.sound(trick == Trick.WALK ? "block.note_block.banjo" : trick == Trick.WORLD ? "block.note_block.flute"
                    : "block.note_block.didgeridoo", 0, HAND, 0, 4f, 1.2f);
            f.notice(trick == Trick.WALK ? "Walk the dog! Hop it, twice" : trick == Trick.WORLD
                    ? "Around the world! Hop every lap" : "Slammer! Move, then hop", 0xFF6644);
        }
        Lock lock = locks[i];
        float rise = smooth(t / 14f);
        float[] at = spot(i, t);
        int into = t - starts[i];
        // For around the world the paw comes down, so the whole string whips round at ankle height
        float low = trick == Trick.WORLD ? smooth(into / 18f) * smooth((length(trick) - into) / 8f) : 0;
        float hx = 0, hz = 0, hy = lerp(HAND + 0.2f * sin(t * 0.15), 0.4f, low);
        f.bone(paw).at(hx, hy + 6 * (1 - rise), hz).rotY(lock == null ? 0 : lock.angle()).rotX(0.2);
        Frame.State ball = f.bone(yoyo);
        Vector3f held;
        if (at == null) {
            // Wound up in the paw, spinning while it gets ready
            float swing = into < READY ? 1.4f * smooth(into / (float) READY) : 0.4f;
            float a = lock == null ? 0 : lock.angle();
            held = new Vector3f(sin(a) * swing, hy - 1.6f - swing * sin(t * 0.7) * 0.4f, cos(a) * swing);
            ball.at(held.x, held.y, held.z).rotY(a).rotX(t * 0.8);
        } else {
            held = new Vector3f(at[0], at[2], at[1]);
            float heading = trick == Trick.WORLD ? (float) Math.atan2(at[1], -at[0]) : lock.angle();
            float roll = trick == Trick.SLAM ? t * 0.9f : (float) Math.hypot(at[0], at[1]) / 0.45f + into * 0.5f;
            ball.at(at[0], at[2], at[1]).rotY(heading).rotX(roll).scale(trick == Trick.SLAM ? 3.6f * size : 1);
            if (trick != Trick.SLAM && t % 2 == 0) f.particle("CRIT", at[0], 0.3f, at[1], 3, 0.2f);
        }
        Vector3f top = new Vector3f(hx, hy + 0.4f * (1 - low) + 6 * (1 - rise), hz);
        Vector3f line = new Vector3f(held).sub(top);
        float length = line.length();
        Frame.State cord = f.bone(string).at(top.x, top.y, top.z);
        if (length > 0.1f) cord.rot.rotationTo(new Vector3f(0, 0, 1), line.div(length));
        cord.scale(1 + 2.5f * low, 1 + 2.5f * low, length);
        Frame.State circle = f.bone(mark);
        if (trick == Trick.SLAM && lock != null && into < READY + 24) circle.at(lock.x(), 0, lock.z());
        else circle.hide();
        if (trick == Trick.SLAM && lock != null && into == READY + 23) {
            f.sound("item.mace.smash_ground_heavy", lock.x(), 0, lock.z(), 3f, 1.2f);
            f.particle("CLOUD", lock.x(), 0.3f, lock.z(), 40, 1.6f);
        }
        if (trick == Trick.SLAM && lock != null && into >= READY + 30 && into <= READY + 43) {
            float r = 2.1f * size + (into - READY - 30) * 0.3f;
            for (int k = 0; k < 28; k++) {
                double a = Math.PI * 2 * k / 28;
                f.dust(0xFF4466, lock.x() + sin(a) * r, 0.25f, lock.z() + cos(a) * r, 1, 0.05f, 1.6f);
            }
        }
        f.bone(fence).at(0, -1.4f * (1 - rise), 0);
    }

    @Override
    public int immunityTicks() {
        return 12;
    }
}
