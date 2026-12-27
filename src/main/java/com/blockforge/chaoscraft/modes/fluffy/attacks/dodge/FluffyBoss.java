package com.blockforge.chaoscraft.modes.fluffy.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

/**
 * The shared body of the big cute creatures: they arrive, waddle up to someone, do one of their moves
 * and waddle on. Everything about a move is fixed the moment it starts, so it can be read and dodged.
 */
abstract class FluffyBoss extends ZoneScript {
    protected static final float ARENA = 11;
    protected static final int SPAWN = -1, WALK = -2, DEATH = -3;

    /** One stretch of the fight. */
    protected static final class Act {
        int kind, start, length, number;
        /** Choices a move has locked so far, for moves that keep following someone. */
        int step;
        boolean locked;
        /** Where the creature stood as it began, and the spot it was after. */
        float fromX, fromZ, x, z, yaw;
        /** Spots a move picked for itself, two numbers each. */
        float[] spots = new float[0];
    }

    private final List<Act> acts = new ArrayList<>();
    private Bone fence;
    private int current;
    /** Where each player was last told to be, while something is dragging them about. */
    private final Map<Actor, float[]> anchors = new IdentityHashMap<>();

    /** How many different moves it has. */
    protected abstract int moveCount();

    /** How long a move lasts, in ticks at normal speed. */
    protected abstract int moveLength(int kind);

    /** How big the model is shown. */
    protected abstract float modelScale();

    /** Its own blocks. */
    protected abstract void props();

    /** Picks anything else a move needs as it starts. */
    protected void aim(Act act, Actor prey) {}

    /** Where the creature is during an act: by default where it began. */
    protected void place(Act act, float into, Vector3f out) {
        out.set(act.fromX, restHeight(), act.fromZ);
    }

    /** How far off the floor the model sits when it has nothing to do. */
    protected float restHeight() {
        return 0;
    }

    /** Lift while it walks, for creatures that hop along. */
    protected float walkBounce(float into) {
        return 0;
    }

    /** Whether a move drags players about. */
    protected boolean drags(Act act) {
        return false;
    }

    /** Who a move is after. */
    protected Actor prey(Act act) {
        return stage.actors.get(Math.max(0, act.number) % stage.actors.size());
    }

    /** The danger of a move at a tick into it. Must depend only on the act and the tick. */
    protected abstract void attack(Act act, int into, List<Hit> hits);

    /** Sounds, particles and warnings of a move. */
    protected abstract void effects(Act act, int into, Frame f);

    /** Poses every prop, every tick. Props with nothing to do must be hidden here. */
    protected abstract void draw(int t, Frame f);

    /** The animation during a move and the tick it started on. */
    protected abstract Frame.Figure figure(Act act, int t, Vector3f at, float yaw);

    protected String walkAnimation() {
        return "walk";
    }

    protected String idleAnimation() {
        return "idle";
    }

    protected String spawnAnimation() {
        return idleAnimation();
    }

    @Override
    public String deathAnimation() {
        return "death";
    }

    /** How big it is shown through its death, as a share of its size. */
    protected float deathScale(float progress) {
        return 1;
    }

    protected int spawnLength() {
        return 40;
    }

    protected int deathLength() {
        return 60;
    }

    protected float walkSpeed() {
        return 0.16f;
    }

    /** How close it likes to get before a move. */
    protected float standOff() {
        return 5;
    }

    /** Scales a moment of an animation or a move by the speed setting. */
    protected int ticks(float atNormalSpeed) {
        return Math.max(1, Math.round(atNormalSpeed / stage.speed()));
    }

    /** Ticks into a move, expressed at normal speed. */
    protected float normal(int into) {
        return into * stage.speed();
    }

    protected Frame.Figure shown(Vector3f at, float yaw, String animation, int since) {
        return new Frame.Figure(at.x, at.y, at.z, yaw, animation, since, stage.speed(), modelScale());
    }

    protected float scale(float base) {
        return base * Math.max(0.8f, Math.min(1.25f, stage.size()));
    }

    protected List<Act> acts() {
        return acts;
    }

    @Override
    protected final void build() {
        int count = Math.round(stage.option("moves"));
        List<Integer> order = new ArrayList<>();
        while (order.size() < count) {
            List<Integer> round = new ArrayList<>();
            for (int i = 0; i < moveCount(); i++) round.add(i);
            Collections.shuffle(round, stage.random);
            if (!order.isEmpty() && moveCount() > 1 && round.get(0).equals(order.get(order.size() - 1))) {
                Collections.swap(round, 0, 1);
            }
            order.addAll(round);
        }
        int at = add(SPAWN, 0, ticks(spawnLength()), 0);
        for (int i = 0; i < count; i++) {
            at = add(WALK, at, ticks(i == 0 ? 16 : 24), i);
            at = add(order.get(i), at, ticks(moveLength(order.get(i))), i);
        }
        add(DEATH, at, ticks(deathLength()), count);
        fence = bone();
        FluffyShapes.candyFence(fence, ARENA);
        props();
    }

    private int add(int kind, int start, int length, int number) {
        Act act = new Act();
        act.kind = kind;
        act.start = start;
        act.length = length;
        act.number = number;
        acts.add(act);
        return start + length;
    }

    @Override
    public Fence fence(int t) {
        return Fence.circle(0, 0, ARENA);
    }

    @Override
    public int duration() {
        Act last = acts.get(acts.size() - 1);
        return last.start + last.length;
    }

    protected static float[] inside(float x, float z, float radius) {
        float out = (float) Math.hypot(x, z);
        return out > radius ? new float[]{x * radius / out, z * radius / out} : new float[]{x, z};
    }

    private void lock(int index) {
        Act act = acts.get(index);
        act.locked = true;
        Vector3f from = new Vector3f(0, 0, 6);
        float facing = (float) Math.PI;
        if (index > 0) {
            Act before = acts.get(index - 1);
            place(before, before.length, from);
            facing = before.yaw;
        }
        float[] kept = inside(from.x, from.z, ARENA - 2);
        act.fromX = kept[0];
        act.fromZ = kept[1];
        Actor prey = prey(act);
        float[] spot = inside(prey.pos.x, prey.pos.z, ARENA - 0.5f);
        act.x = spot[0];
        act.z = spot[1];
        float dx = act.x - act.fromX, dz = act.z - act.fromZ, far = (float) Math.hypot(dx, dz);
        act.yaw = far < 0.2f ? facing : (float) Math.atan2(dx, dz);
        if (act.kind == WALK) {
            // Stop short of them, or back off if too close
            float step = Math.max(-2, Math.min(far - standOff(), walkSpeed() * stage.speed() * act.length));
            float[] to = inside(act.fromX + sin(act.yaw) * step, act.fromZ + cos(act.yaw) * step, ARENA - 2);
            act.x = to[0];
            act.z = to[1];
        } else if (act.kind >= 0) {
            aim(act, prey);
        }
        replan();
    }

    /** Where the creature is, walking included. */
    private void where(Act act, float into, Vector3f out) {
        if (act.kind == WALK) {
            float k = clamp01(into / act.length);
            out.set(lerp(act.fromX, act.x, k), restHeight() + walkBounce(into), lerp(act.fromZ, act.z, k));
        } else {
            place(act, into, out);
        }
    }

    @Override
    protected final List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        for (Act act : acts) {
            if (act.locked && act.kind >= 0 && t >= act.start && t < act.start + act.length) attack(act, t - act.start, hits);
        }
        return hits;
    }

    @Override
    protected final void show(int t, Frame f) {
        while (current < acts.size() - 1 && t >= acts.get(current).start + acts.get(current).length) current++;
        Act act = acts.get(current);
        if (!act.locked) lock(current);
        int into = t - act.start;
        Vector3f at = new Vector3f();
        where(act, into, at);
        Frame.Figure figure;
        if (act.kind == WALK) {
            boolean moving = Math.hypot(act.x - act.fromX, act.z - act.fromZ) > 0.3;
            figure = shown(at, act.yaw, moving ? walkAnimation() : idleAnimation(), act.start);
            if (moving && into % 10 == 0) f.sound("block.wool.step", at.x, 0, at.z, 2f, 0.6f);
        } else if (act.kind == SPAWN) {
            figure = shown(at, act.yaw, spawnAnimation(), act.start);
        } else if (act.kind == DEATH) {
            figure = new Frame.Figure(at.x, at.y, at.z, act.yaw, deathAnimation(), act.start, stage.speed(),
                    modelScale() * deathScale(clamp01(into / (float) act.length)));
            if (into % 8 == 0) f.particle("POOF", at.x, 1.5f, at.z, 14, 1.6f);
            if (into == act.length - 2) {
                f.sound("entity.firework_rocket.large_blast", at.x, 2, at.z, 3f, 1.2f);
                FluffyShapes.confetti(f, at.x, 2, at.z, 2.5f, 25);
            }
        } else {
            figure = figure(act, t, at, act.yaw);
        }
        if (act.kind == SPAWN) {
            if (into == 1) {
                f.sound("entity.illusioner.cast_spell", at.x, 1, at.z, 3f, 1.4f);
                f.particle("POOF", at.x, 1, at.z, 40, 1.8f);
                FluffyShapes.confetti(f, at.x, 2, at.z, 2, 12);
            }
        } else if (act.kind >= 0) {
            effects(act, into, f);
        }
        f.figure = figure;
        draw(t, f);
        f.bone(fence).at(0, -1.4f * (1 - smooth(t / 12f)), 0);
    }

    /** The coach's reading of the zones; a boss that shoves people may want more room than usual. */
    protected Coach read(int t, Actor me) {
        return super.coach(t, me);
    }

    /** While being dragged, standing on a safe spot means leaning against the pull to stay there. */
    @Override
    public Coach coach(int t, Actor me) {
        Coach coach = read(t, me);
        Act act = moving(t);
        if (act == null || !drags(act)) {
            anchors.remove(me);
            return coach;
        }
        if (coach.x() != null) {
            anchors.put(me, new float[]{coach.x(), coach.z()});
            return coach;
        }
        float[] anchor = anchors.computeIfAbsent(me, who -> new float[]{who.pos.x, who.pos.z});
        Coach hold = Coach.go(anchor[0], anchor[1], "Lean into it");
        if (coach.sneak()) hold = hold.andSneak();
        return coach.jump() ? hold.andJump() : hold;
    }

    /** The move going on at a tick, or null. */
    protected Act moving(int t) {
        for (Act act : acts) {
            if (act.locked && act.kind >= 0 && t >= act.start && t < act.start + act.length) return act;
        }
        return null;
    }
}
