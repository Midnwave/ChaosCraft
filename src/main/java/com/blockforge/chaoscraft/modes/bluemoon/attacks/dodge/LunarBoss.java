package com.blockforge.chaoscraft.modes.bluemoon.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * What the Blue Moon's ModelEngine bosses share: it comes down on a moonbeam, then works through a
 * running order of moves (walk, commit to an aim, wind up, strike) and dies at the end. A move's zones
 * only exist once the boss has committed to it, at least a warning ahead of the first thing that hurts.
 */
abstract class LunarBoss extends ZoneScript {
    protected static final float YARD = 10.5f;
    private static final int ARRIVE = 44;

    static final class Act {
        final String kind;
        final int start, commit, go, end;
        boolean started, set;
        /** Heading it turned from and the one it strikes along. */
        float turn, yaw;
        /** Where it walks to, where it stood when it committed, and what it aimed at. */
        final Vector3f walk = new Vector3f(), from = new Vector3f(), aim = new Vector3f();

        Act(String kind, int start, int commit, int go, int end) {
            this.kind = kind;
            this.start = start;
            this.commit = commit;
            this.go = go;
            this.end = end;
        }
    }

    private final List<Act> acts = new ArrayList<>();
    protected final Vector3f pos = new Vector3f(0, 0, 7);
    protected float yaw = Lunar.PI, size = 1, speed = 1, height = 12;
    private String animation = "idle";
    private int since;
    private Bone beam;

    @Override
    protected final void build() {
        // Jump and sneak heights are fixed, so a boss only grows a little
        size = Math.max(0.9f, Math.min(1.15f, stage.size()));
        speed = stage.speed();
        acts.add(new Act("arrive", 0, 0, 0, ARRIVE));
        beam = bone();
        for (int i = 0; i < 8; i++) {
            float a = Lunar.TAU * i / 8;
            beam.add(Lunar.box(i % 2 == 0 ? "light_blue_stained_glass" : "white_stained_glass",
                    sin(a) * 1.8f, 7, cos(a) * 1.8f, 0.25f, 14, 0.25f).rotY(a));
        }
        plan(Math.round(stage.option("attacks")));
        rail(fence(0));
    }

    /** Builds the blocks and appends {@code count} moves and then the death with {@link #add}. */
    protected abstract void plan(int count);

    /** A move order with every kind in it early and no kind twice running. */
    protected final List<String> order(int count, String... kinds) {
        List<String> order = new ArrayList<>();
        List<String> bag = new ArrayList<>(List.of(kinds));
        Collections.shuffle(bag, stage.random);
        order.addAll(bag.subList(0, Math.min(count, bag.size())));
        while (order.size() < count) {
            String next = kinds[stage.random.nextInt(kinds.length)];
            if (kinds.length < 2 || !next.equals(order.getLast())) order.add(next);
        }
        return order;
    }

    /** Ticks a moment of an animation takes at the current speed. */
    protected final int ticks(float atNormalSpeed) {
        return Math.max(1, Math.round(atNormalSpeed / speed));
    }

    /**
     * Appends a move. {@code firstHit} is how far into its animation something can first hurt, so that
     * the wind-up before it covers the warning; {@code length} is how long the whole move plays.
     */
    protected final void add(String kind, int travel, float firstHit, float length) {
        addWaiting(kind, travel, Math.max(4, stage.warn() + 4 - ticks(firstHit)), length);
    }

    protected final void addWaiting(String kind, int travel, int wait, float length) {
        int start = duration();
        int commit = start + travel + Math.round(stage.option("rest-ticks"));
        acts.add(new Act(kind, start, commit, commit + wait, commit + wait + ticks(length)));
    }

    protected final void dies(float length) {
        int start = duration();
        acts.add(new Act("death", start, start, start, start + ticks(length)));
    }

    @Override
    public final int duration() {
        return acts.isEmpty() ? 0 : acts.getLast().end;
    }

    protected final Act act(int t) {
        for (Act act : acts) {
            if (t < act.end) return act;
        }
        return acts.getLast();
    }

    protected final void play(String name, int from) {
        if (!animation.equals(name)) {
            animation = name;
            since = from;
        }
    }

    protected final static float heading(Vector3f from, Vector3f to) {
        return (float) Math.atan2(to.x - from.x, to.z - from.z);
    }

    /** The point so far from another along a heading. */
    protected final static Vector3f ahead(Vector3f from, float heading, float distance) {
        return new Vector3f(from.x + sin(heading) * distance, 0, from.z + cos(heading) * distance);
    }

    /** A spot pulled back inside the arena. */
    protected final static Vector3f inside(Vector3f spot, float radius) {
        float far = (float) Math.hypot(spot.x, spot.z);
        if (far > radius) spot.mul(radius / far);
        return spot;
    }

    protected final void face(Vector3f point, float degrees) {
        if (point.distanceSquared(pos.x, point.y, pos.z) < 0.04f) return;
        float most = (float) Math.toRadians(degrees);
        yaw = wrap(yaw + Math.max(-most, Math.min(most, wrap(heading(pos, point) - yaw))));
    }

    /** How close it likes to get before it strikes. */
    protected float reach() {
        return 4.5f;
    }

    /** Where to walk before a move. */
    protected void leave(Act act) {
        Vector3f target = stage.target.pos;
        float away = heading(target, pos);
        act.walk.set(inside(ahead(target, away, reach()), 8.5f));
    }

    /** The move has just been committed to: aim it. Its from, aim and yaw are already filled in. */
    protected void commit(Act act) {}

    /** The animation a move plays once its wind-up is over. */
    protected abstract String animation(Act act);

    /** Moves the boss and poses the move's blocks for one tick. Called for every act but arrive and death. */
    protected abstract void run(Act act, int t, Frame f);

    /** Puts every block of the moves away. */
    protected abstract void tidy(Frame f);

    /** What hurts during tick {@code t} of a committed move. */
    protected abstract void zones(Act act, int t, List<Hit> hits);

    protected abstract float modelScale();

    @Override
    protected final List<Hit> danger(int t) {
        Act act = act(t);
        List<Hit> hits = new ArrayList<>();
        if (act.set) zones(act, t, hits);
        return hits;
    }

    @Override
    protected final void show(int t, Frame f) {
        Act act = act(t);
        if (!act.started) {
            act.started = true;
            leave(act);
        }
        tidy(f);
        if (!act.kind.equals("arrive")) f.bone(beam).hide();
        if (act.kind.equals("arrive")) {
            float down = smooth(t / 34f);
            height = 12 * (1 - down);
            float thin = Math.max(0.01f, 1 - smooth((t - 32) / 12f));
            f.bone(beam).at(pos.x, 0, pos.z).rotY(t * 0.1).scale(thin, 1, thin);
            face(stage.target.pos, 8);
            play("idle", 0);
            if (t == 1) f.sound("block.beacon.activate", pos.x, 4, pos.z, 3f, 0.6f);
            if (t == 34) {
                Lunar.impact(f, pos.x, pos.z, 3f);
                f.sound("entity.warden.emerge", pos.x, 1, pos.z, 2f, 1.2f);
            }
        } else if (act.kind.equals("death")) {
            play("death", act.start);
            if (t == act.start) {
                f.sound("entity.wither.death", pos.x, 2, pos.z, 2f, 1.2f);
                f.particle("SOUL", pos.x, 2, pos.z, 40, 1.5f);
            }
            if (t == act.end - 12) Lunar.impact(f, pos.x, pos.z, 2f);
        } else {
            if (t < act.commit) walk(act, t, f);
            if (!act.set && t >= act.commit) {
                act.set = true;
                act.from.set(pos);
                act.aim.set(stage.target.pos.x, 0, stage.target.pos.z);
                act.turn = yaw;
                act.yaw = pos.distanceSquared(act.aim) < 0.04f ? yaw : heading(pos, act.aim);
                commit(act);
                replan();
                f.sound("block.amethyst_block.resonate", pos.x, 2, pos.z, 2f, 0.6f);
            }
            if (act.set && t < act.go) {
                float k = smooth((t + 1 - act.commit) / (float) Math.max(1, act.go - act.commit));
                yaw = wrap(act.turn + wrap(act.yaw - act.turn) * k);
                play("idle", t);
            }
            if (t == act.go) {
                yaw = act.yaw;
                animation = animation(act);
                since = t;
            }
            run(act, t, f);
        }
        f.figure = new Frame.Figure(pos.x, height, pos.z, yaw, animation, since, speed, modelScale() * size);
    }

    private void walk(Act act, int t, Frame f) {
        height = 0;
        float away = (float) Math.hypot(act.walk.x - pos.x, act.walk.z - pos.z);
        if (away > 0.1f) {
            float step = Math.min(0.24f * speed, away);
            face(act.walk, 20);
            pos.x += (act.walk.x - pos.x) / away * step;
            pos.z += (act.walk.z - pos.z) / away * step;
            play("walk", t);
            if (t % 9 == 0) f.sound("entity.ravager.step", pos.x, 0, pos.z, 1.5f, 0.6f);
        } else {
            face(stage.target.pos, 12);
            play("idle", t);
        }
    }

    @Override
    public Fence fence(int t) {
        return Fence.circle(0, 0, YARD);
    }

    /** Stays within sword's reach of the boss while keeping clear of what it does. */
    @Override
    public Coach coach(int t, Actor me) {
        if (t >= duration()) return Coach.NONE;
        float a = Lunar.heading(me.pos.x - pos.x, me.pos.z - pos.z);
        Vector3f wish = inside(ahead(pos, a, 4.5f), YARD - 1);
        float[] still = {0, 0};
        return Lunar.plan(this::at, t, me, fence(t), wish.x, wish.z, (x, z) -> still, 6, tip(act(t)));
    }

    protected String tip(Act act) {
        return "Watch what it does";
    }

    @Override
    protected int warningColour() {
        return Lunar.VIOLET;
    }
}
