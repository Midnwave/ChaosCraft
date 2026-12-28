package com.blockforge.chaoscraft.api.rig;

import org.joml.Vector3f;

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

    /** How much of its area players may use before it moves with them: 1 = all of it. */
    public float room() {
        return options.getOrDefault("keep-up-room", 1.0).floatValue();
    }

    // ---- Aiming ----

    /** The real player behind {@link #target} while it stands ahead of them. */
    private Actor followed;
    private final Vector3f lastSeen = new Vector3f();
    private final Vector3f drift = new Vector3f();
    /** Which way their last step went, and how much their run bends each tick. Radians. */
    private float heading;
    private float bend;

    /**
     * Puts the target ahead of a player on the run, where they will be in "aim-ahead" ticks if they
     * keep on the way they are going, bends included, so that sprinting in circles does not beat what
     * is aimed at them. Someone standing still is aimed at as they are. Call once a tick, before the
     * script plays it.
     *
     * @param room the floor they can get to, or null
     */
    final void aim(Fence room) {
        float ticks = options.getOrDefault("aim-ahead", 0.0).floatValue();
        if (ticks <= 0) return;
        if (followed == null) {
            followed = target;
            target = new Actor(followed.id);
            lastSeen.set(followed.pos);
        }
        // Measured from where they were in the attack: when it slides along with them, they stand still
        float dx = followed.pos.x - lastSeen.x;
        float dz = followed.pos.z - lastSeen.z;
        lastSeen.set(followed.pos);
        double step = Math.hypot(dx, dz);
        if (step > FASTEST) drift.zero();
        else drift.lerp(new Vector3f(dx, 0, dz), 0.25f);
        if (step >= STROLL && step <= FASTEST) {
            float now = (float) Math.atan2(dx, dz);
            float turned = DodgeScript.wrap(now - heading);
            // Turning on the spot is a change of mind, not a bend
            bend = Math.abs(turned) > SHARPEST ? 0 : bend + (turned - bend) * 0.15f;
            heading = now;
        }

        target.copy(followed);
        float pace = drift.length();
        if (pace < STROLL) return;
        double way = Math.atan2(drift.x, drift.z);
        for (int i = 0; i < Math.round(ticks); i++) {
            way += bend;
            target.pos.add((float) Math.sin(way) * pace, 0, (float) Math.cos(way) * pace);
        }
        if (room != null) room.hold(target.pos);
    }

    /** Blocks a tick: below this someone is not running from anything, above it they were teleported. */
    private static final float STROLL = 0.1f;
    private static final float FASTEST = 1.2f;
    /** Radians a tick. */
    private static final float SHARPEST = 0.7f;

    private boolean isOn(String name) {
        Double value = options.get(name);
        return value != null && value >= 0.5;
    }

    /**
     * How high the ground is at a spot, measured from the attack's own floor.
     *
     * @param near about how high to look for it
     */
    public float floor(float x, float z, float near) { return 0; }

    /** Takes one shackle, or one stack of the mode's status, off a player. */
    public void release(Actor actor) {}

    /** How many stacks of the mode's status a player carries. */
    public int stacks(Actor actor) { return 0; }
}
