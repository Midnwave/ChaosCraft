package com.blockforge.chaoscraft.api.rig;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Random;

/** Everything a script needs to know about where it is playing and how it is tuned. */
public class Stage {
    public final Random random;
    /** The player the attack is aimed at. At spawn they stand at the origin. */
    public Actor target;
    public final List<Actor> actors = new ArrayList<>();
    private final Map<String, Double> options;

    /** Heading of the next big threat, in this attack's coordinates (NaN when unknown). */
    public float nextThreat = Float.NaN;
    /** 0 at the start of a round, 1 at the end. */
    public float intensity;

    public Stage(Random random, Actor target, Map<String, Double> options) {
        this.random = random;
        this.target = target;
        this.options = options;
        actors.add(target);
    }

    public float option(String name) {
        Double value = options.get(name);
        if (value == null) throw new IllegalStateException("No option called " + name);
        return value.floatValue();
    }

    /** Warning time in ticks before anything can hurt. */
    public int warn() { return Math.max(1, Math.round(option("warning-ticks"))); }
    public float speed() { return option("speed"); }
    public float size() { return option("size"); }

    /** Whether a chain edge keeps players inside the attack's area. Off unless someone switches it on. */
    public boolean walled() {
        return isOn("chain-edge");
    }

    /** Whether the attack goes after the players it is for when they walk out of its area. */
    public boolean follows() {
        return isOn("keep-up");
    }

    /** Whether it does that by coming up again ahead of them, instead of sliding along. */
    public boolean cutsOff() {
        Double value = options.get("keep-up");
        return value != null && value >= DodgeSpec.CUTS_OFF - 0.5;
    }

    private boolean isOn(String name) {
        Double value = options.get(name);
        return value != null && value >= 0.5;
    }

    /** Takes one shackle, or one stack of the mode's status, off a player. */
    public void release(Actor actor) {}

    /** How many stacks of the mode's status a player carries. */
    public int stacks(Actor actor) { return 0; }
}
