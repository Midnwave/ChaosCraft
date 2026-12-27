package com.blockforge.chaoscraft.api.rig;

import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

/** How the structure looks and what hurts during one tick. */
public final class Frame {

    public static final class State {
        public final Vector3f pos = new Vector3f();
        public final Quaternionf rot = new Quaternionf();
        public final Vector3f scale = new Vector3f(1, 1, 1);
        public boolean visible = true;
        public boolean danger;

        public State at(float x, float y, float z) { pos.set(x, y, z); return this; }
        public State rotX(double a) { rot.rotateX((float) a); return this; }
        public State rotY(double a) { rot.rotateY((float) a); return this; }
        public State rotZ(double a) { rot.rotateZ((float) a); return this; }
        public State scale(float s) { scale.set(s, s, s); return this; }
        public State scale(float x, float y, float z) { scale.set(x, y, z); return this; }
        public State hide() { visible = false; return this; }
        public State danger() { danger = true; return this; }
    }

    /** A sound or particle burst, in the attack's own coordinates. */
    public record Cue(Kind kind, String key, float x, float y, float z, int count, float spread,
                      float volume, float pitch, int color) {
        public enum Kind { SOUND, PARTICLE, DUST, NOTICE }
    }

    /**
     * The ModelEngine figure that goes with the blocks during this tick.
     *
     * @param yaw       which way its front faces, as a heading in the attack's coordinates (0 = +z)
     * @param animation the animation it is playing
     * @param since     the tick that animation started
     * @param speed     playback speed of the animation
     * @param scale     size of the model
     */
    public record Figure(float x, float y, float z, float yaw, String animation, int since, float speed,
                         float scale) {}

    private final State[] states;
    /** Null when there is nothing but blocks, or the figure is not on stage yet. */
    public Figure figure;
    public final List<Hit> hits = new ArrayList<>();
    public final List<Cue> cues = new ArrayList<>();

    public Frame(int bones) {
        states = new State[bones];
        for (int i = 0; i < bones; i++) states[i] = new State();
    }

    public State bone(Bone bone) {
        return states[bone.index];
    }

    public void hit(Hit hit) {
        hits.add(hit);
    }

    public void sound(String key, float x, float y, float z, float volume, float pitch) {
        cues.add(new Cue(Cue.Kind.SOUND, key, x, y, z, 1, 0, volume, pitch, 0));
    }

    /** @param key a Bukkit Particle name that needs no extra data, e.g. CRIT or FLAME */
    public void particle(String key, float x, float y, float z, int count, float spread) {
        cues.add(new Cue(Cue.Kind.PARTICLE, key, x, y, z, count, spread, 0, 0, 0));
    }

    /** Words put in front of the players the attack is for, for something they must not miss. */
    public void notice(String text, int rgb) {
        cues.add(new Cue(Cue.Kind.NOTICE, text, 0, 0, 0, 1, 0, 0, 0, rgb));
    }

    public void dust(int rgb, float x, float y, float z, int count, float spread, float size) {
        cues.add(new Cue(Cue.Kind.DUST, "", x, y, z, count, spread, size, 0, rgb));
    }
}
