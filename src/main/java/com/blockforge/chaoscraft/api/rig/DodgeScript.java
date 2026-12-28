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
    private Bone rail;
    /** Other scenery that marks the edge of the held area. */
    private final List<Bone> boundaries = new ArrayList<>(2);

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
        stage.aim(leash(tick));
        frame(tick, frame);
        boolean walled = walled();
        if (!walled) {
            for (Bone bone : boundaries) frame.bone(bone).hide();
        }
        if (rail != null) {
            Fence fence = walled ? fence(tick) : null;
            Frame.State state = frame.bone(rail);
            if (fence == null) state.hide();
            else {
                // Shown even if the script hid all of its blocks before posing them
                state.visible = true;
                // It rises out of the floor as the attack arrives
                state.at(fence.x(), -1.5f * (1 - smooth(tick / 10f)), fence.z());
            }
        }
        return frame;
    }

    protected abstract void build();

    /** Length of the whole attack in ticks. */
    public abstract int duration();

    /**
     * How long it keeps its players too busy for anything else to be sent at them. Shorter than
     * {@link #duration} for something that stays behind once they are out of it.
     */
    public int engagedTicks() {
        return duration();
    }

    /** Asked to go early, to make room for something else: the ticks it needs for that, or -1 if it stays. */
    public int leave() {
        return -1;
    }

    /** Poses the bones for one tick. Called once per tick, in order. */
    protected abstract void frame(int tick, Frame f);

    public Coach coach(int tick, Actor me) {
        return Coach.NONE;
    }

    /** A player punched one of this tick's targets. */
    public void onStrike(String id, Actor by) {
    }

    /**
     * True when a chain edge keeps players in {@link #fence}. Otherwise nothing drags them back and
     * no edge is drawn: they go where they like, and the attack {@link #follows() comes along}.
     */
    public final boolean walled() {
        return stage.walled();
    }

    /** True when the attack goes after players who walk out of {@link #fence}. */
    public final boolean follows() {
        return stage.follows();
    }

    /** True when it goes after them by coming up again ahead, not by sliding along. */
    public final boolean cutsOff() {
        return stage.cutsOff();
    }

    /** Marks scenery that draws the edge players are held to, so it only shows when they are. */
    protected final void boundary(Bone bone) {
        boundaries.add(bone);
    }

    /** The floor this attack plays out on during a tick, or null for no particular patch. */
    public Fence fence(int tick) {
        return null;
    }

    /**
     * The part of {@link #fence} players can move about in before the attack comes along. Smaller than
     * the whole of it for attacks that hardly reach their own edge, so that it is no place to hide.
     */
    public final Fence leash(int tick) {
        Fence fence = fence(tick);
        return fence == null || walled() || !follows() ? fence : fence.drawnIn(stage.room());
    }

    /**
     * Draws the chain rail along a fence, so players can see where they are held. Call from build()
     * with a fence of the right size; where it stands each tick comes from {@link #fence}.
     */
    protected final void rail(Fence shape) {
        rail = bone();
        if (shape instanceof Fence.Circle circle) {
            railCircle(circle.radius());
            if (circle.inner() > 0) railCircle(circle.inner());
        } else if (shape instanceof Fence.Box box) {
            for (int side = -1; side <= 1; side += 2) {
                railLine(side * box.halfX(), box.halfZ(), false);
                railLine(side * box.halfZ(), box.halfX(), true);
            }
            for (float x : new float[]{-box.halfX(), box.halfX()}) {
                for (float z : new float[]{-box.halfZ(), box.halfZ()}) post(x, z);
            }
        }
    }

    private void railCircle(float radius) {
        int links = Math.max(8, Math.round((float) (2 * Math.PI) * radius / 1.8f));
        float length = (float) (2 * Math.PI) * radius / links * 1.05f;
        for (int i = 0; i < links; i++) {
            double a = 2 * Math.PI * i / links;
            rail.add(Part.box("iron_chain[axis=z]", cos(a) * radius, 0.95f, sin(a) * radius, 0.55f, 0.55f, length)
                    .rotY(-a).ghost());
            if (i % 4 == 0) post(cos(a) * radius, sin(a) * radius);
        }
    }

    /** One straight side of a box rail, centred, running along z (or along x). */
    private void railLine(float offset, float half, boolean alongX) {
        int links = Math.max(1, Math.round(half * 2 / 1.8f));
        float length = half * 2 / links;
        for (int i = 0; i < links; i++) {
            float along = -half + (i + 0.5f) * length;
            Part link = Part.box("iron_chain[axis=z]", alongX ? along : offset, 0.95f, alongX ? offset : along,
                    0.55f, 0.55f, length * 1.05f);
            if (alongX) link.rotY(Math.PI / 2);
            rail.add(link.ghost());
            if (i > 0 && i % 4 == 0) post(alongX ? -half + i * length : offset, alongX ? offset : -half + i * length);
        }
    }

    private void post(float x, float z) {
        rail.add(Part.box("polished_blackstone", x, 0.6f, z, 0.26f, 1.2f, 0.26f).ghost());
    }

    /** The ModelEngine blueprint this attack wears, or null when it is made of blocks alone. */
    public String model() {
        return null;
    }

    /** The animation the model plays when players kill it; blueprints do not all call it the same. */
    public String deathAnimation() {
        return "death";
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

    /** A test of one spot on the floor. */
    protected interface Spot {
        boolean is(float x, float z);
    }

    /** The nearest spot that passes, searched outward from the player; null when none is within reach. */
    protected static float[] nearest(Actor me, Spot spot, float reach) {
        if (spot.is(me.pos.x, me.pos.z)) return new float[]{me.pos.x, me.pos.z};
        for (float r = 0.5f; r <= reach; r += 0.5f) {
            int around = Math.max(12, Math.round(r * 8));
            for (int i = 0; i < around; i++) {
                double a = Math.PI * 2 * i / around;
                float x = me.pos.x + (float) Math.sin(a) * r;
                float z = me.pos.z + (float) Math.cos(a) * r;
                if (spot.is(x, z)) return new float[]{x, z};
            }
        }
        return null;
    }

    /** Distance from a floor point to the line between two others. */
    protected static float fromLine(float px, float pz, float ax, float az, float bx, float bz) {
        float dx = bx - ax;
        float dz = bz - az;
        float length = dx * dx + dz * dz;
        float t = length < 1e-6f ? 0 : clamp01(((px - ax) * dx + (pz - az) * dz) / length);
        return (float) Math.hypot(px - ax - dx * t, pz - az - dz * t);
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
