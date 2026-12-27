package com.blockforge.chaoscraft.modes.doom.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * What Doom's ModelEngine bosses share: a running order of moves they walk between, turning, the figure
 * and the yard. A move is aimed when the boss commits to it and never before, and it always commits a
 * warning ahead of the first thing that can hurt.
 */
abstract class DoomBoss extends DoomZones {

    /** One move: walk from {@code start}, aim at {@code commit}, animate from {@code go}. */
    static final class Act {
        final String kind;
        final int start, commit, go, end;
        boolean begun, set;
        final float[] origin = new float[2];
        float[] stand, aim;
        float[][] spots;
        float yaw, fromYaw;
        int variant;

        Act(String kind, int start, int commit, int go, int end) {
            this.kind = kind;
            this.start = start;
            this.commit = commit;
            this.go = go;
            this.end = end;
        }
    }

    protected final List<Act> acts = new ArrayList<>();
    protected float x, z, yaw = Kit.PI, height, size = 1, speed = 1;
    private String animation = "idle";
    private int since;
    private Dodger wary;
    private Bone[] lowRings, highRings;

    /** The moves it knows; each is used at least once. */
    protected abstract String[] kinds();

    /** Seconds spent walking there, seconds into the animation of the first hit (0 for none), seconds it lasts. */
    protected abstract float[] timing(String kind);

    protected abstract void blocks();

    protected abstract float yard();

    /** Extra choices made as the boss commits, after it has been aimed. */
    protected void commit(Act act) {}

    /** How far from its target the boss likes to be for a move. */
    protected float reach(String kind) {
        return 6;
    }

    /** What hurts during tick {@code t} because of one committed move. */
    protected abstract void zones(Act act, int t, List<Hit> hits);

    /** Poses every block, and moves or animates the boss once a move has started. */
    protected abstract void perform(Act act, int t, Frame f);

    /** The model's scale at size one. */
    protected abstract float bulk();

    /** How many low and high rings can be out at once; they are drawn from the zones themselves. */
    protected int[] rings() {
        return new int[]{0, 0};
    }

    /** An arc of blocks at radius one, to be scaled out to the size of a ring or crescent. */
    protected final Bone arc(String block, float y, float thick, float half, int count) {
        Bone bone = bone();
        float width = 2 * half / count;
        for (int i = 0; i < count; i++) {
            double a = -half + width * (i + 0.5f);
            bone.add(Kit.block(block, sin(a), y, cos(a), width * 1.02f, thick, 0.05f).rotY(a));
        }
        return bone;
    }

    protected String standing() {
        return "idle";
    }

    protected String walking() {
        return "walk";
    }

    @Override
    protected final void build() {
        size = Math.max(0.85f, Math.min(1.2f, stage.size()));
        speed = stage.speed();
        z = Math.min(8, yard() - 3);
        blocks();
        List<String> order = new ArrayList<>(List.of(kinds()));
        Collections.shuffle(order, stage.random);
        int count = Math.round(stage.option("attacks"));
        for (int i = 0; i < count; i++) {
            float[] time = timing(order.get(i % order.size()));
            append(order.get(i % order.size()), seconds(time[0]) + (i == 0 ? 10 : 0), time[1], seconds(time[2]));
        }
        append("fall", 8, 0, seconds(2.6f));
        lowRings = new Bone[rings()[0]];
        highRings = new Bone[rings()[1]];
        for (int i = 0; i < lowRings.length; i++) lowRings[i] = arc("magma_block", 0.3f, 0.5f, Kit.PI, 36);
        for (int i = 0; i < highRings.length; i++) highRings[i] = arc("purple_stained_glass", 2.05f, 0.7f, Kit.PI, 36);
        rail(fence(0));
    }

    private void append(String kind, int travel, float firstHit, int length) {
        int start = duration();
        int commit = start + Math.max(1, travel);
        int wait = firstHit > 0 ? Math.max(6, stage.warn() + 2 - seconds(firstHit)) : 0;
        acts.add(new Act(kind, start, commit, commit + wait, commit + wait + length));
    }

    @Override
    public final int duration() {
        return acts.isEmpty() ? 0 : acts.getLast().end;
    }

    @Override
    public Fence fence(int t) {
        return Fence.circle(0, 0, yard());
    }

    /** Ticks a stretch of an animation takes at the tuned speed. */
    protected final int seconds(float s) {
        return Math.max(0, Math.round(s * 20 / speed));
    }

    /** The tick a moment of a move's animation happens. */
    protected final int when(Act act, float s) {
        return act.go + seconds(s);
    }

    protected final void play(String name, int from) {
        animation = name;
        since = from;
    }

    /** A spot given in blocks to the right and front of a point that faces {@code facing}. */
    protected static float[] local(float fromX, float fromZ, float facing, float right, float forward) {
        return new float[]{fromX + sin(facing) * forward - cos(facing) * right,
                fromZ + cos(facing) * forward + sin(facing) * right};
    }

    protected final float[] inside(float px, float pz, float margin) {
        return Kit.within(px, pz, 0, 0, yard() - margin);
    }

    /** The latest move of a kind that has been aimed and is under way or recently over, or null. */
    protected final Act recent(String kind, int t, int after) {
        Act found = null;
        for (Act act : acts) {
            if (act.set && act.kind.equals(kind) && t < act.end + after) found = act;
        }
        return found;
    }

    private Act current(int t) {
        for (Act act : acts) {
            if (t < act.end) return act;
        }
        return acts.getLast();
    }

    @Override
    protected final void draw(int t, Frame f) {
        Act act = current(t);
        Actor who = stage.target;
        if (!act.begun) {
            act.begun = true;
            act.origin[0] = x;
            act.origin[1] = z;
            if (act.kind.equals("fall")) {
                act.stand = new float[]{x, z};
            } else {
                // Towards where it already is from the target, a little to one side
                double from = Math.atan2(x - who.pos.x, z - who.pos.z) + stage.random.nextFloat() * 1.4 - 0.7;
                float far = reach(act.kind);
                act.stand = inside(who.pos.x + sin(from) * far, who.pos.z + cos(from) * far, 2.5f);
            }
        }
        if (!act.set && t >= act.commit) {
            act.set = true;
            x = act.stand[0];
            z = act.stand[1];
            act.fromYaw = yaw;
            act.aim = inside(who.pos.x, who.pos.z, 0.6f);
            act.yaw = act.kind.equals("fall") ? yaw : Kit.angle(act.aim[0] - x, act.aim[1] - z);
            act.variant = stage.random.nextInt(2);
            commit(act);
            replan();
        }
        height = 0;
        if (t < act.commit) {
            float k = smooth((t + 1 - act.start) / (float) (act.commit - act.start));
            float dx = act.stand[0] - act.origin[0], dz = act.stand[1] - act.origin[1];
            x = act.origin[0] + dx * k;
            z = act.origin[1] + dz * k;
            boolean moving = dx * dx + dz * dz > 0.6f && !act.kind.equals("fall");
            if (moving) yaw = turned(yaw, Kit.angle(dx, dz), 0.25f);
            keep(moving ? walking() : standing(), t);
        } else if (t < act.go) {
            float k = smooth((t + 1 - act.commit) / (float) Math.max(1, act.go - act.commit));
            yaw = wrap(act.fromYaw + wrap(act.yaw - act.fromYaw) * k);
            keep(standing(), t);
        } else {
            yaw = act.yaw;
        }
        if (act.kind.equals("fall")) {
            if (t == act.go) {
                play(deathAnimation(), t);
                sound(f, "entity.wither.death", x, z, 2f, 0.6f);
            }
            if (t >= act.go && t % 4 == 0) burst(f, "LARGE_SMOKE", x, 1.5f, z, 16, 1.6f);
        } else if (t == act.commit) {
            sound(f, "entity.ravager.roar", x, z, 1.6f, 0.7f);
        }
        perform(act, t, f);
        sweep(t, f);
        f.figure = new Frame.Figure(x, height + ground, z, yaw, animation, since, speed, bulk() * size);
    }

    /** Puts a ring of blocks wherever a ring is hurting this tick. */
    private void sweep(int t, Frame f) {
        int low = 0, high = 0;
        for (Hit hit : at(t)) {
            if (!(hit instanceof Hit.Ring ring)) continue;
            boolean up = ring.yMin() >= 1.5f;
            Bone[] pool = up ? highRings : lowRings;
            int i = up ? high++ : low++;
            if (i < pool.length) put(f, pool[i], ring.x(), 0, ring.z()).scale(ring.radius(), 1, ring.radius());
        }
        for (int i = low; i < lowRings.length; i++) put(f, lowRings[i], 0, 0, 0).hide();
        for (int i = high; i < highRings.length; i++) put(f, highRings[i], 0, 0, 0).hide();
    }

    private void keep(String name, int t) {
        if (!animation.equals(name)) play(name, t);
    }

    private static float turned(float from, float to, float most) {
        return wrap(from + Math.max(-most, Math.min(most, wrap(to - from))));
    }

    @Override
    protected final List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        for (Act act : acts) {
            if (act.set && !act.kind.equals("fall")) zones(act, t, hits);
        }
        return hits;
    }

    @Override
    public Coach coach(int t, Actor me) {
        if (wary == null) wary = new Dodger(this::at, lead());
        Coach coach = wary.coach(t, me, fence(t));
        // Stay ducked until a high sweep is wholly past
        List<Hit> now = at(t), before = at(t - 1);
        for (int i = 0; i < now.size(); i++) {
            Hit hit = now.get(i);
            float low = hit instanceof Hit.Ring ring ? ring.yMin() : hit instanceof Hit.Sector sector ? sector.yMin()
                    : hit instanceof Hit.Lane lane ? lane.yMin() : 0;
            if (low < 1.5f) continue;
            Actor upright = new Actor(me.id);
            upright.pos.set(me.pos);
            Hit earlier = i < before.size() && before.get(i).getClass() == hit.getClass() ? before.get(i) : null;
            if (HitMath.touches(hit, earlier, upright, List.of())) return coach.andSneak();
        }
        return coach;
    }

    @Override
    public int immunityTicks() {
        return 14;
    }
}
