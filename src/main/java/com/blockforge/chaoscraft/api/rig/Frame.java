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
        public enum Kind { SOUND, PARTICLE, DUST, NOTICE, LIGHTNING, SIGN, TALLY }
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

    /**
     * An outline on the floor showing where danger is about to be. Never hurts.
     *
     * @param y how far above (or below) the attack's own floor it is drawn
     */
    public record Warning(Hit zone, int color, float y) {}

    /** Shoves whoever stands inside the circle this tick; a positive vy throws them up. */
    public record Push(float x, float z, float radius, float vx, float vy, float vz) {}

    /** Something only the mode knows how to do (frostbite, corruption...) to whoever is inside. */
    public record Affect(String key, double value, float x, float z, float radius) {}

    /** A floor block that looks like something else for a while, only on the client. */
    public record Ground(String block, float x, float z, int ticks) {}

    /** A real mob called into the fight: "mythicmobs:Id", "vanilla:ZOMBIE" or "custom:id". */
    public record Summon(String mob, float x, float y, float z, int ticks) {}

    /** Something players can punch this tick; the script hears of it through onStrike. */
    public record Target(String id, float x, float y, float z, float radius) {}

    /**
     * A real thing from the game, for show: "item:fire_charge" (any item), "mob:blaze" (one of
     * {@link #PROP_MOBS}, frozen and harmless) or "end_crystal". It is wherever the script puts it, never
     * hurts by itself, drops nothing and is gone as soon as the script stops naming it.
     */
    public record Prop(String id, String what, float x, float y, float z, float yaw, float scale) {}

    /** Creatures that stay put and do nothing on their own when frozen. */
    public static final java.util.Set<String> PROP_MOBS = java.util.Set.of("blaze", "vex", "allay", "bee", "bat",
            "phantom", "ghast", "breeze", "iron_golem", "wolf", "cat", "rabbit", "fox", "parrot", "frog",
            "axolotl", "sheep", "panda", "armor_stand");

    /** Most props one attack may show at once. */
    public static final int MOST_PROPS = 40;

    private final State[] states;
    /** Null when there is nothing but blocks, or the figure is not on stage yet. */
    public Figure figure;
    public final List<Hit> hits = new ArrayList<>();
    public final List<Cue> cues = new ArrayList<>();
    public final List<Warning> warnings = new ArrayList<>();
    public final List<Push> pushes = new ArrayList<>();
    public final List<Affect> affects = new ArrayList<>();
    public final List<Ground> grounds = new ArrayList<>();
    public final List<Summon> summons = new ArrayList<>();
    public final List<Target> targets = new ArrayList<>();
    public final List<Prop> props = new ArrayList<>();

    public void prop(String id, String what, float x, float y, float z, float yaw, float scale) {
        props.add(new Prop(id, what, x, y, z, yaw, scale));
    }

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

    public void warn(Hit zone, int rgb) {
        warn(zone, rgb, 0);
    }

    public void warn(Hit zone, int rgb, float y) {
        warnings.add(new Warning(zone, rgb, y));
    }

    public void sound(String key, float x, float y, float z, float volume, float pitch) {
        cues.add(new Cue(Cue.Kind.SOUND, key, x, y, z, 1, 0, volume, pitch, 0));
    }

    /** @param key a Bukkit Particle name that needs no extra data, e.g. CRIT or FLAME */
    public void particle(String key, float x, float y, float z, int count, float spread) {
        cues.add(new Cue(Cue.Kind.PARTICLE, key, x, y, z, count, spread, 0, 0, 0));
    }

    /** A tip on what to do to survive, above the hotbar of the players the attack is for. Only with coaching on. */
    public void notice(String text, int rgb) {
        cues.add(new Cue(Cue.Kind.NOTICE, text, 0, 0, 0, 1, 0, 0, 0, rgb));
    }

    /**
     * A caption for the panel's preview: how far along someone is, or what just changed. Players never
     * see it, so anything they need to know to survive goes on a {@link #sign}.
     */
    public void tally(String text, int rgb) {
        cues.add(new Cue(Cue.Kind.TALLY, text, 0, 0, 0, 1, 0, 0, 0, rgb));
    }

    /**
     * Words that are part of the puzzle itself, floating over the attack. Unlike a notice they are there
     * whether or not coaching is on: without them nobody could know what to do.
     */
    public void sign(String text, float y, int rgb) {
        cues.add(new Cue(Cue.Kind.SIGN, text, 0, y, 0, 1, 0, 0, 0, rgb));
    }

    public void dust(int rgb, float x, float y, float z, int count, float spread, float size) {
        cues.add(new Cue(Cue.Kind.DUST, "", x, y, z, count, spread, size, 0, rgb));
    }

    /** A lightning strike for show: it does no damage and starts no fire. */
    public void lightning(float x, float y, float z) {
        cues.add(new Cue(Cue.Kind.LIGHTNING, "", x, y, z, 1, 0, 0, 0, 0));
    }

    public void push(float x, float z, float radius, float vx, float vy, float vz) {
        pushes.add(new Push(x, z, radius, vx, vy, vz));
    }

    public void affect(String key, double value, float x, float z, float radius) {
        affects.add(new Affect(key, value, x, z, radius));
    }

    public void ground(String block, float x, float z, int ticks) {
        grounds.add(new Ground(block, x, z, ticks));
    }

    public void summon(String mob, float x, float y, float z, int ticks) {
        summons.add(new Summon(mob, x, y, z, ticks));
    }

    public void target(String id, float x, float y, float z, float radius) {
        targets.add(new Target(id, x, y, z, radius));
    }
}
