package com.blockforge.chaoscraft.modes.chain.attacks.unique;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.List;

/**
 * You are sentenced to stand in the ring until the sand runs through. Step out and it starts again, so
 * hop the low flail, duck the high one and shuffle from under the falling irons without leaving. Every
 * shackle you carry counts as time already served.
 */
public class ServeYourTime extends CellTask {
    private Bone ring, post, low, high, glass, sandTop, sandBottom, irons;
    private float cx, cz, radius, from, spin, served, sentence;
    private int nextFall;
    private boolean inside;

    @Override
    protected void make() {
        double a = stage.random.nextDouble() * Math.PI * 2;
        cx = sin(a) * 5;
        cz = cos(a) * 5;
        radius = 2.8f * Math.max(0.95f, Math.min(1.25f, stage.size()));
        sentence = stage.option("sentence-ticks");
        from = stage.random.nextFloat() * 6.283f;
        // A flail slower than this would outlast a hop
        spin = Math.max(0.07f, stage.option("flail-speed") * Math.min(1.25f, stage.speed()))
                * (stage.random.nextBoolean() ? 1 : -1);
        nextFall = stage.warn() + pace(80);

        ring = bone();
        Irons.ring(ring, "iron_block", radius, 32, 0.18f, 0.16f, 0.08f);
        for (int i = 0; i < 8; i++) {
            double b = Math.PI / 4 * i;
            Irons.box(ring, "polished_blackstone", sin(b) * radius, 0.3f, cos(b) * radius, 0.2f, 0.6f, 0.2f);
        }
        post = bone();
        Irons.post(post, 0, 0, 2.6f, 0.4f);
        low = bone();
        high = bone();
        float length = radius + 0.4f;
        Irons.box(low, "iron_chain[axis=z]", 0, 0.22f, length / 2, 0.36f, 0.36f, length - 0.6f);
        Irons.orb(low, "netherite_block", 0, 0.24f, length, 0.24f);
        Irons.box(high, "iron_chain[axis=z]", 0, 1.85f, length / 2, 0.36f, 0.36f, length - 0.6f);
        Irons.orb(high, "netherite_block", 0, 1.85f, length, 0.3f);
        for (int i = 0; i < 4; i++) Irons.box(high, "iron_block", 0, 1.68f, 0.8f + i * 0.55f, 0.08f, 0.24f, 0.08f);
        glass = bone();
        for (int y = -1; y <= 1; y += 2) Irons.box(glass, "dark_oak_planks", 0, y * 0.95f, 0, 1.2f, 0.16f, 1.2f);
        for (int i = 0; i < 4; i++) {
            double b = Math.PI / 4 + Math.PI / 2 * i;
            Irons.box(glass, "iron_block", sin(b) * 0.7f, 0, cos(b) * 0.7f, 0.1f, 1.9f, 0.1f);
        }
        sandTop = bone();
        Irons.box(sandTop, "ochre_froglight", 0, 0.4f, 0, 0.8f, 0.8f, 0.8f);
        sandBottom = bone();
        Irons.box(sandBottom, "ochre_froglight", 0, 0.4f, 0, 0.8f, 0.8f, 0.8f);
        irons = bone();
        Irons.ball(irons, 0.55f);
        Irons.chain(irons, 0, 0.6f, 0, 0, 2.2f, 0, 0.14f);
    }

    @Override
    protected int window() {
        return real(130 + sentence * 2.2f);
    }

    @Override
    protected String task() {
        return "Stand in the ring until your time is served!";
    }

    @Override
    protected float yardRadius() {
        return 10;
    }

    private float needed(Actor actor) {
        return sentence - 30 * Math.min(2, stage.stacks(actor));
    }

    @Override
    protected void work(int t, Frame f) {
        inside = false;
        if (t < stage.warn()) return;
        float needed = sentence;
        for (Actor actor : stage.actors) {
            if (actor.distanceXZ(cx, cz) > radius) continue;
            inside = true;
            needed = needed(actor);
            break;
        }
        if (inside) served++;
        else {
            if (served > 10) f.sound("block.chain.break", cx, 2, cz, 3f, 0.5f);
            served = 0;
        }
        if (served >= needed) served = sentence;
        if (t >= nextFall) {
            strike(new Hit.Circle(stage.target.pos.x, stage.target.pos.z, 0.8f, 0, 2.4f), t, lead(), 4);
            nextFall = t + pace(stage.option("iron-ticks"));
        }
    }

    @Override
    protected boolean done() {
        return served >= sentence;
    }

    private float angle(int t) {
        return from + spin * Math.max(0, t - stage.warn());
    }

    private Hit.Lane arm(float a, float yMin, float yMax) {
        float length = radius + 0.4f;
        return new Hit.Lane(cx + sin(a) * 0.5f, cz + cos(a) * 0.5f, cx + sin(a) * length, cz + cos(a) * length,
                0.3f, yMin, yMax);
    }

    @Override
    protected void sweeps(int t, List<Hit> out) {
        float a = angle(t);
        out.add(arm(a, 0, 0.45f));
        out.add(arm(a + (float) Math.PI, 1.55f, 2.4f));
    }

    @Override
    protected void scene(int t, Frame f) {
        float rise = smooth(t / (stage.warn() * 0.8f));
        float sink = -3 * (1 - rise);
        f.bone(ring).at(cx, sink, cz);
        f.bone(post).at(cx, sink, cz);
        float a = angle(t);
        f.bone(low).at(cx, sink, cz).rotY(a);
        f.bone(high).at(cx, sink, cz).rotY(a + Math.PI);
        float u = Math.min(1, served / sentence);
        f.bone(glass).at(cx, 4.1f + sink, cz).rotY(t * 0.03);
        f.bone(sandTop).at(cx, 4.1f + sink, cz).scale(1, Math.max(0.03f, 1 - u), 1);
        f.bone(sandBottom).at(cx, 3.25f + sink, cz).scale(1, Math.max(0.03f, u), 1);
        if (inside && !succeeded()) {
            if (t % 3 == 0) f.particle("END_ROD", cx, 4.1f, cz, 1, 0.05f);
            if (t % 20 == 0) f.sound("block.note_block.hat", cx, 3, cz, 3f, 0.6f + u);
        }
        Strike falling = null;
        for (Strike strike : strikes) {
            if (t < strike.from && strike.from - t <= 14) falling = strike;
        }
        if (falling != null && falling.zone instanceof Hit.Circle c) {
            f.bone(irons).at(c.x(), 0.55f + (falling.from - t) * 0.55f, c.z()).rotY(t * 0.2);
        } else {
            f.bone(irons).hide();
        }
        if (t >= stage.warn() && t % 2 == 0 && !succeeded()) {
            float length = radius + 0.4f;
            f.particle("CRIT", cx + sin(a) * length, 0.25f, cz + cos(a) * length, 2, 0.15f);
            f.particle("SMOKE", cx - sin(a) * length, 1.85f, cz - cos(a) * length, 2, 0.15f);
        }
    }

    /**
     * Whether a flail arm reaches a spot within some ticks: where you stand, or where walking towards
     * (toX, toZ) takes you.
     */
    private boolean coming(int t, Actor me, float toX, float toZ, boolean low, int within) {
        float dx = toX - me.pos.x, dz = toZ - me.pos.z;
        float far = (float) Math.hypot(dx, dz);
        for (int k = 0; k <= within; k++) {
            if (t + k < stage.warn()) continue;
            Hit.Lane arm = arm(angle(t + k) + (low ? 0 : (float) Math.PI), 0, 1);
            float u = far < 1e-4f ? 0 : Math.min(far, Sim.SPRINT * (k + 1)) / far;
            if (fromLine(me.pos.x + dx * u, me.pos.z + dz * u, arm.x1(), arm.z1(), arm.x2(), arm.z2()) <= 0.5f) {
                return true;
            }
        }
        return false;
    }

    /** Ticks left before an iron lands on a spot; large when none is coming. */
    private int iron(int t, float x, float z, float slack) {
        int soonest = 1000;
        for (Strike strike : strikes) {
            if (strike.to > t && strike.zone instanceof Hit.Circle c
                    && Math.hypot(x - c.x(), z - c.z()) < c.radius() + slack) soonest = Math.min(soonest, strike.from - t);
        }
        return soonest;
    }

    /** A place in the ring that nothing is about to fall on, best reached against the turn of the flails. */
    private float[] place(int t, Actor me) {
        if (me.distanceXZ(cx, cz) <= radius - 0.4f && iron(t, me.pos.x, me.pos.z, 0.45f) == 1000) {
            return new float[]{me.pos.x, me.pos.z};
        }
        float[] best = {cx, cz};
        float least = 1e9f;
        for (int i = 0; i < 24; i++) {
            double a = Math.PI * 2 * i / 24;
            float x = cx + sin(a) * (radius - 0.8f), z = cz + cos(a) * (radius - 0.8f);
            if (iron(t, x, z, 0.6f) < 1000) continue;
            // Walking the way an arm turns keeps you in front of it for longer
            float along = (float) ((me.pos.z - cz) * (x - me.pos.x) - (me.pos.x - cx) * (z - me.pos.z)) * spin;
            float score = me.distanceXZ(x, z) + (along > 0 ? 1.2f : 0);
            if (score < least) {
                least = score;
                best = new float[]{x, z};
            }
        }
        return best;
    }

    /** Stand fast while an arm goes by: hop or duck where you are, and move between them. */
    @Override
    public Coach coach(int t, Actor me) {
        if (succeeded() || t < stage.warn() - 24) return Coach.NONE;
        float[] to = place(t, me);
        float x = me.pos.x, z = me.pos.z;
        boolean walking = me.distanceXZ(to[0], to[1]) > 0.05f;
        Coach go = Coach.run(to[0], to[1], "Serve your time in the ring");
        Coach stay = Coach.run(x, z, "Stand fast");
        if (me.air > 0.001f && coming(t, me, x, z, true, 8)) return stay;
        boolean duck = coming(t, me, x, z, false, 4);
        if (duck) stay = stay.andSneak();
        // Only an iron close overhead is worth walking under an arm for
        boolean pressed = iron(t, x, z, 0.35f) <= 12;
        if (coming(t, me, x, z, true, 2)) {
            return pressed && !coming(t, me, to[0], to[1], true, 2) ? go.andJump() : stay.andJump();
        }
        if (walking && !pressed && (duck || coming(t, me, to[0], to[1], true, 8)
                || coming(t, me, to[0], to[1], false, 8))) return stay;
        // Walking into an arm meets it sooner than standing, so hop earlier
        if (walking && coming(t, me, to[0], to[1], true, 5)) go = go.andJump();
        if (walking && (duck || coming(t, me, to[0], to[1], false, 4))) go = go.andSneak();
        return walking ? go : stay;
    }

    @Override
    protected Coach job(int t, Actor me) {
        return Coach.NONE;
    }
}
