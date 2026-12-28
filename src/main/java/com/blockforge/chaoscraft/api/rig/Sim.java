package com.blockforge.chaoscraft.api.rig;

import org.joml.Vector3f;

import java.util.List;
import java.util.UUID;

/** A stand-in player with Minecraft's walking and jumping speeds. */
public final class Sim {
    public static final float WALK = 0.216f;
    public static final float SPRINT = 0.280f;
    public static final float SNEAK = 0.065f;
    private static final float JUMP = 0.42f;
    /** How far a stand-in can reach to punch a target. */
    private static final float REACH = 3.5f;

    public final Actor actor;
    private float rise;
    /** Speed left over from being shoved. */
    private final Vector3f shove = new Vector3f();

    public Sim() {
        this(1);
    }

    public Sim(int id) {
        actor = new Actor(new UUID(0, id));
    }

    /** Moves one tick toward what the coach says. */
    public void apply(Coach coach) {
        actor.sneaking = coach.sneak() && actor.air <= 0.001f;
        float speed = actor.sneaking ? SNEAK : coach.sprint() ? SPRINT : WALK;

        Vector3f move = new Vector3f();
        if (coach.x() != null) {
            move.set(coach.x() - actor.pos.x, 0, coach.z() - actor.pos.z);
            float distance = move.length();
            if (distance > speed) move.mul(speed / distance);
        }

        // Eyes go where the coach says, or else the way you are walking
        Vector3f eyes = coach.look() == null ? new Vector3f(move)
                : new Vector3f(coach.look()[0] - actor.pos.x, 0, coach.look()[1] - actor.pos.z);
        eyes.y = 0;
        if (eyes.lengthSquared() > 1e-4f) actor.facing.set(eyes.normalize());

        move.add(shove);
        shove.mul(actor.air > 0.001f ? 0.91f : 0.6f);
        if (shove.lengthSquared() < 1e-5f) shove.zero();
        actor.velocity.set(move);
        actor.pos.add(move);

        if (coach.jump() && actor.air <= 0.001f) rise = JUMP;
        if (rise != 0 || actor.air > 0) {
            actor.air = Math.max(0, actor.air + rise);
            rise = actor.air == 0 ? 0 : (rise - 0.08f) * 0.98f;
        }
        actor.pos.y = actor.air;
        actor.settle();
    }

    /** What a push does to the stand-in, from the next tick on. */
    public void push(Frame.Push push) {
        if (actor.distanceXZ(push.x(), push.z()) > push.radius()) return;
        shove.set(push.vx(), 0, push.vz());
        if (push.vy() > 0 && actor.air <= 0.001f) rise = push.vy();
    }

    /** Has been inside the fence, so the chain has hold of them. */
    private boolean held;
    /** With company the attack stays for whoever is still inside, so nobody gets cut off alone. */
    public boolean alone = true;
    private int cuts;
    private int outside;

    /**
     * What a chain edge or a following attack does in the game: once inside the area, you stay inside
     * it. An attack that slides along is the same thing seen from the attack.
     */
    public void hold(Fence fence) {
        if (fence == null) return;
        if (fence.contains(actor.pos.x, actor.pos.z, 0.05f)) held = true;
        else if (held) fence.hold(actor.pos);
    }

    /** The attack comes up again ahead: they are back inside its near edge, still going. */
    private boolean cutOff(Fence fence) {
        if (fence == null) return false;
        if (fence.contains(actor.pos.x, actor.pos.z, 0.15f)) {
            held = true;
            outside = 0;
            return false;
        }
        if (!held || !CutOff.due(fence, actor.pos, ++outside)) return false;
        cuts++;
        outside = 0;
        Vector3f before = new Vector3f(actor.pos).sub(new Vector3f(actor.velocity).mul(CutOff.FOLD));
        Vector3f spot = CutOff.landing(fence, before, actor.pos);
        actor.pos.x = spot.x + actor.velocity.x * (CutOff.MOVE + CutOff.RISE);
        actor.pos.z = spot.z + actor.velocity.z * (CutOff.MOVE + CutOff.RISE);
        return true;
    }

    /**
     * Everything that happens to the stand-in after a tick has been checked for hits.
     *
     * @return true when the attack has just cut it off, so nothing should hurt for a moment
     */
    public boolean after(Play.Step step, Coach coach, DodgeScript script, int tick) {
        for (Frame.Push push : step.frame().pushes) push(push);
        if (coach.strike() != null) {
            for (Frame.Target target : step.frame().targets) {
                if (target.id().equals(coach.strike())
                        && actor.distanceXZ(target.x(), target.z()) <= REACH + target.radius()) {
                    script.onStrike(target.id(), actor);
                    break;
                }
            }
        }
        if (!script.walled() && script.cutsOff() && alone && cuts < CutOff.MOST) return cutOff(script.fence(tick));
        if (script.walled() || script.follows()) hold(script.fence(tick));
        return false;
    }

    /** How a run went. */
    public record Result(int hits, int firstHitTick) {}

    /**
     * @param dodging    follow the coach, or stand perfectly still
     * @param reaction   ticks before the stand-in starts to react
     */
    public static Result run(DodgeScript script, Sim sim, boolean dodging, int reaction) {
        Play play = new Play(script, script.immunityTicks());
        int hits = 0;
        int first = -1;
        for (int t = 0; t < script.duration(); t++) {
            Coach coach = dodging && t >= reaction ? script.coach(t, sim.actor) : Coach.NONE;
            sim.apply(coach);
            Play.Step step = play.step(t, List.of(sim.actor));
            if (!step.touched().isEmpty()) {
                hits++;
                if (first < 0) first = t;
            }
            if (sim.after(step, coach, script, t)) play.spare(t + 1 + CutOff.GRACE);
        }
        return new Result(hits, first);
    }
}
