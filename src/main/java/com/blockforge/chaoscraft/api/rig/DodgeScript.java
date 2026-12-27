package com.blockforge.chaoscraft.api.rig;

import java.util.ArrayList;
import java.util.List;

/**
 * One attack: what it is built from, how it moves, what hurts and how it is beaten.
 * Coordinates: the origin is the floor where the targeted player stood, +y is up and the
 * attack's "forward" is +z. The game turns the whole thing to a random or chosen heading.
 */
public abstract class DodgeScript {
    protected Stage stage;
    private final List<Bone> bones = new ArrayList<>();

    public final void init(Stage stage) {
        this.stage = stage;
        build();
    }

    protected final Bone bone() {
        Bone bone = new Bone(bones.size());
        bones.add(bone);
        return bone;
    }

    public final List<Bone> bones() {
        return bones;
    }

    public final Frame frame(int tick) {
        Frame frame = new Frame(bones.size());
        frame(tick, frame);
        return frame;
    }

    protected abstract void build();

    /** Length of the whole attack in ticks. */
    public abstract int duration();

    /** Poses the bones for one tick. Called once per tick, in order. */
    protected abstract void frame(int tick, Frame f);

    public Coach coach(int tick, Actor me) {
        return Coach.NONE;
    }

    /** The ModelEngine blueprint this attack wears, or null when it is made of blocks alone. */
    public String model() {
        return null;
    }

    /** Which side it arrives from, as a heading in its own space: 0 = from +z, PI = from -z. */
    public float entry() {
        return 0;
    }

    /** Ticks after a hit before the same attack can hit the same player again. */
    public int immunityTicks() {
        return 20;
    }

    /** True while the blocks themselves can be hidden behind. */
    public boolean givesCover(Bone bone) {
        return false;
    }

    // Small maths helpers shared by the scripts

    protected static float clamp01(float v) {
        return v < 0 ? 0 : Math.min(v, 1);
    }

    protected static float smooth(float v) {
        float t = clamp01(v);
        return t * t * (3 - 2 * t);
    }

    protected static float lerp(float a, float b, float t) {
        return a + (b - a) * t;
    }

    protected static float sin(double a) {
        return (float) Math.sin(a);
    }

    protected static float cos(double a) {
        return (float) Math.cos(a);
    }

    /** Wraps an angle to -PI..PI. */
    protected static float wrap(double angle) {
        double a = angle % (Math.PI * 2);
        if (a > Math.PI) a -= Math.PI * 2;
        if (a < -Math.PI) a += Math.PI * 2;
        return (float) a;
    }
}
