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

    public final Actor actor = new Actor(new UUID(0, 1));
    private float rise;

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
        actor.velocity.set(move);
        actor.pos.add(move);

        // Eyes go where the coach says, or else the way you are walking
        Vector3f eyes = coach.look() == null ? new Vector3f(move)
                : new Vector3f(coach.look()[0] - actor.pos.x, 0, coach.look()[1] - actor.pos.z);
        eyes.y = 0;
        if (eyes.lengthSquared() > 1e-4f) actor.facing.set(eyes.normalize());

        if (coach.jump() && actor.air <= 0.001f) rise = JUMP;
        if (rise != 0 || actor.air > 0) {
            actor.air = Math.max(0, actor.air + rise);
            rise = actor.air == 0 ? 0 : (rise - 0.08f) * 0.98f;
        }
        actor.pos.y = actor.air;
    }

    /** Has been inside the fence, so the chain has hold of them. */
    private boolean held;

    /** What the chain does in the game: once inside a fence, you stay inside it. */
    public void hold(Fence fence) {
        if (fence == null) return;
        if (fence.contains(actor.pos.x, actor.pos.z, 0.05f)) held = true;
        else if (held) fence.hold(actor.pos);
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
            sim.apply(dodging && t >= reaction ? script.coach(t, sim.actor) : Coach.NONE);
            if (!play.step(t, List.of(sim.actor)).touched().isEmpty()) {
                hits++;
                if (first < 0) first = t;
            }
            sim.hold(script.fence(t));
        }
        return new Result(hits, first);
    }
}
