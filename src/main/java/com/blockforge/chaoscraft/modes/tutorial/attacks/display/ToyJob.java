package com.blockforge.chaoscraft.modes.tutorial.attacks.display;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * A job to get done while something gently tries to stop you. A subclass says what hurts
 * ({@link #hazards}), how it looks ({@link #show}) and where the job wants you ({@link #goal}); the
 * warnings are drawn ahead and the coach keeps clear of the hazards on its way to the job.
 */
public abstract class ToyJob extends TaskScript {
    private static final int HORIZON = 24;
    private Dodger dodger;
    /** When the coach last told each player to jump. */
    private final Map<UUID, Integer> jumpedAt = new HashMap<>();

    /** A number of ticks at the current speed, never shorter than {@code least}. */
    protected final int beat(float ticks, int least) {
        return Math.max(least, Math.round(ticks / stage.speed()));
    }

    protected static void hide(Frame f, Bone... bones) {
        for (Bone bone : bones) f.bone(bone).hide();
    }

    /** How far below the floor a thing still is while it arrives. */
    protected static float sunk(int t) {
        return 6 * (1 - smooth(t / 18f));
    }

    /** What hurts during tick {@code t}. Must depend only on {@code t} and on choices already made. */
    protected List<Hit> hazards(int t) {
        return List.of();
    }

    /** The hazards while the job is on; none before the warning ends, after success or after time. */
    public final List<Hit> live(int t) {
        if (succeeded() || t < stage.warn() || t >= deadline()) return List.of();
        return hazards(t);
    }

    /** Poses everything and makes the noise. */
    protected abstract void show(int t, Frame f);

    /** What the job asks of this player now, with no thought for hazards. */
    protected abstract Coach goal(int t, Actor me);

    @Override
    protected final void look(int t, Frame f) {
        show(t, f);
        List<Hit> now = live(t);
        for (Hit hit : now) f.hit(hit);
        if (t % 4 != 0 || succeeded()) return;
        for (int ahead : new int[]{28, 14}) {
            for (Hit hit : live(t + ahead)) {
                if (f.warnings.size() < 30 && !now.contains(hit)
                        && f.warnings.stream().noneMatch(w -> w.zone().equals(hit))) {
                    f.warn(hit, 0xFF4030);
                }
            }
        }
    }

    @Override
    public final Coach coach(int t, Actor me) {
        Coach want = goal(t, me);
        if (dodger == null) dodger = new Dodger(this::live, 30);
        Coach safe = dodger.coach(t, me, leash(t));
        float x = want.x() == null ? me.pos.x : want.x();
        float z = want.z() == null ? me.pos.z : want.z();
        Coach plan = want;
        if (!clear(t, me, x, z)) {
            plan = safe.x() != null
                    ? new Coach(safe.x(), safe.z(), false, false, true, safe.tip(), want.look(), want.strike())
                    : new Coach(null, null, false, false, false, "Wait for it", want.look(), want.strike());
        }
        // Mid-jump, come straight down where you are
        if (me.air > 0.001f) plan = new Coach(null, null, false, false, false, plan.tip(), plan.look(), plan.strike());
        x = plan.x() == null ? me.pos.x : plan.x();
        z = plan.z() == null ? me.pos.z : plan.z();
        boolean jump = me.air <= 0.001f && meets(t, me, x, z, false, 3);
        boolean sneak = plan.sneak() || meets(t, me, x, z, true, 4);
        if (jump) jumpedAt.put(me.id, t);
        return new Coach(plan.x(), plan.z(), jump, sneak, plan.sprint(), jump ? "Jump!" : sneak ? "Sneak!" : plan.tip(),
                plan.look(), plan.strike());
    }

    /** Height of the feet on each tick of a jump, from the tick it starts. */
    private static final float[] ARC = {0.42f, 0.753f, 1.001f, 1.166f, 1.249f, 1.252f, 1.176f, 1.024f, 0.796f,
            0.495f, 0.121f};

    private static float height(int sinceJump) {
        return sinceJump >= 0 && sinceJump < ARC.length ? ARC[sinceJump] : 0;
    }

    /** Whether walking to a spot and staying there is untouched, jumping when this coach would. */
    private boolean clear(int t, Actor me, float toX, float toZ) {
        Actor probe = new Actor(me.id);
        float x = me.pos.x;
        float z = me.pos.z;
        List<Hit> before = live(t - 1);
        int jumped = me.air > 0.001f ? jumpedAt.getOrDefault(me.id, -99) : -99;
        for (int k = 0; k < HORIZON; k++) {
            float nx = x;
            float nz = z;
            float dx = toX - x;
            float dz = toZ - z;
            float away = (float) Math.hypot(dx, dz);
            if (away > 1e-4f && height(t + k - jumped) == 0) {
                float step = Math.min(Sim.SPRINT, away) / away;
                nx += dx * step;
                nz += dz * step;
            }
            if (t + k - jumped >= ARC.length) {
                Actor at = new Actor(me.id);
                at.pos.set(x, 0, z);
                if (meets(t + k, at, toX, toZ, false, 3)) jumped = t + k;
            }
            x = nx;
            z = nz;
            List<Hit> hits = live(t + k);
            Hit[] earlier = HitMath.pair(hits, before);
            for (int i = 0; i < hits.size(); i++) {
                Hit hit = hits.get(i);
                if (bottom(hit) >= 1.5f) continue;
                probe.pos.set(x, 0, z);
                probe.air = height(t + k - jumped);
                if (HitMath.touches(hit, earlier[i], probe, List.of())) return false;
            }
            before = hits;
        }
        return true;
    }

    /** Whether something to jump (or to sneak under) is about to arrive on the way. */
    private boolean meets(int t, Actor me, float toX, float toZ, boolean high, int ticks) {
        Actor probe = new Actor(me.id);
        float x = me.pos.x;
        float z = me.pos.z;
        List<Hit> before = live(t - 1);
        for (int k = 0; k < ticks; k++) {
            float dx = toX - x;
            float dz = toZ - z;
            float away = (float) Math.hypot(dx, dz);
            if (away > 1e-4f) {
                float step = Math.min(Sim.SPRINT, away) / away;
                x += dx * step;
                z += dz * step;
            }
            List<Hit> hits = live(t + k);
            Hit[] earlier = HitMath.pair(hits, before);
            for (int i = 0; i < hits.size(); i++) {
                Hit hit = hits.get(i);
                if (high ? bottom(hit) < 1.5f : top(hit) > 0.9f) continue;
                probe.pos.set(x, 0, z);
                if (HitMath.touches(hit, earlier[i], probe, List.of())) return true;
            }
            before = hits;
        }
        return false;
    }

    private static float bottom(Hit hit) {
        return switch (hit) {
            case Hit.Ring r -> r.yMin();
            case Hit.Circle c -> c.yMin();
            case Hit.Sector s -> s.yMin();
            case Hit.Lane l -> l.yMin();
            case Hit.Rect r -> r.yMin();
            default -> 0;
        };
    }

    private static float top(Hit hit) {
        return switch (hit) {
            case Hit.Ring r -> r.yMax();
            case Hit.Circle c -> c.yMax();
            case Hit.Sector s -> s.yMax();
            case Hit.Lane l -> l.yMax();
            case Hit.Rect r -> r.yMax();
            default -> 4;
        };
    }
}
