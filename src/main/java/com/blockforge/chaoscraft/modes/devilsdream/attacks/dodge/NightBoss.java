package com.blockforge.chaoscraft.modes.devilsdream.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.devilsdream.attacks.display.Steer;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * A boss out of the dream. It walks into place and strikes with moves of its own, and once in a while
 * does the one thing it can be stopped from doing: get the job done and it reels, wide open, and dread
 * lifts; fail and it goes off over the whole yard and frightens everyone. It goes for whoever carries
 * the most dread. Its model plays spawn, idle, walk, its moves, channel, blast, stunned and death.
 */
abstract class NightBoss extends DreamScript {
    protected static final float YARD = 11.5f;
    /** Seconds into the blast animation the yard goes up. */
    private static final float BLAST_AT = 1.0f;
    private static final int MOST_FRIGHTS = 2;

    /** A move: its animation, when in it something can first hurt (0 for never), and how long it lasts. */
    protected record Move(String name, float first, float seconds) {}

    /** One move: the boss walks from {@code start}, picks its aim at {@code commit}, animates from {@code go}. */
    protected static final class Act {
        final String kind;
        final int start, commit, go, end;
        boolean set;
        private boolean started;
        private float from;
        float yaw;
        /** Where it walks to, where it stood when it committed and the spot the move was aimed at. */
        final Vector3f at = new Vector3f(), origin = new Vector3f(), aim = new Vector3f();

        private Act(String kind, int start, int commit, int go, int end) {
            this.kind = kind;
            this.start = start;
            this.commit = commit;
            this.go = go;
            this.end = end;
        }
    }

    private final List<Act> acts = new ArrayList<>();
    private final Map<UUID, Integer> frights = new HashMap<>();
    private Steer steer = new Steer();
    private final Map<UUID, float[]> goals = new HashMap<>();
    protected final Vector3f pos = new Vector3f();
    protected float yaw = PI, size = 1, speed = 1, height;
    /** The tick being played. */
    protected int now;
    private String animation = "spawn";
    private int since, doneAt = -1, window;
    private Act begun;

    // ---- what a boss says about itself ----

    protected abstract List<Move> moves();

    /** Seconds allowed for the job at normal speed. */
    protected abstract float jobSeconds();

    /** Words put up when the job starts. */
    protected abstract String task();

    /** Builds the bones. */
    protected abstract void blocks();

    /** Sets the job up, the tick it starts. */
    protected abstract void begin(Act act, Frame f);

    /** One tick of the job while it is not done: update, draw and offer things to punch. */
    protected abstract void work(Act act, int t, Frame f);

    protected abstract boolean done();

    protected abstract Coach jobCoach(Act act, int t, Actor me);

    /** Looks and sounds of an ordinary move, and anything it does besides hurting. */
    protected abstract void attack(Act act, int t, float u, Frame f);

    /** What hurts during a move, or during the job while it is being done. */
    protected abstract void hazards(Act act, int t, float u, List<Hit> hits);

    /** Blocks that stay on show whatever it is doing. */
    protected void pose(Act act, int t, Frame f) {}

    /** Anything left to choose as a move is committed to. */
    protected void aim(Act act) {}

    protected void struck(String id, Actor by) {}

    /** Which way it turns while its job is on; by default it watches you. */
    protected void jobFacing(Act act) {
        face(stage.target.pos, 5);
    }

    /** What its body does while the job runs; a boss that moves about for its job says so here. */
    protected void jobPose(Act act, int t) {
        play("channel", act.go);
    }

    protected Coach moveCoach(Act act, int t, Actor me, Coach usual) {
        return usual;
    }

    /** Where to stand to make a move; by default a few blocks off you, on the side of the middle. */
    protected Vector3f spot(Act act) {
        return beside(5);
    }

    /** The sound it speaks with. */
    protected String voice() {
        return "entity.warden.roar";
    }

    // ---- the running order ----

    @Override
    protected final void build() {
        // Jump and sneak heights are fixed, so a boss only grows a little
        size = Math.max(0.9f, Math.min(1.1f, stage.size()));
        speed = stage.speed();
        pos.set(0, 0, 6);
        // Legs are no faster when the rest of it is, so the job's time hardly shrinks with speed
        window = Math.max(stage.warn() + 80, Math.round(jobSeconds() * 20 / Math.min(1.15f, speed)));
        List<Move> order = new ArrayList<>(moves());
        Collections.shuffle(order, stage.random);
        int count = Math.round(stage.option("attacks"));

        add("spawn", 0, 0, 2.4f);
        int walk = secs(1.3f);
        int next = 0;
        for (int i = 0; i < count; i++) {
            // Its job comes second, then after every four moves
            if (i == 1 || i > 1 && (i - 1) % 5 == 0) add("job", walk, 0, (window + 30) * speed / 20f);
            else {
                Move move = order.get(next++ % order.size());
                add(move.name(), walk, move.first(), move.seconds());
            }
        }
        add("death", 0, 0, 2.4f);
        marks();
        blocks();
        hold(Fence.circle(0, 0, YARD));
    }

    // ---- where it is about to hurt, laid out on the floor in blocks ----

    private Bone[] rounds, squares, strips;

    private void marks() {
        rounds = bones(8);
        for (Bone bone : rounds) Dream.ring(bone, "red_concrete", 1, 18, 0.07f, 0.04f, 0);
        squares = bones(4);
        for (Bone bone : squares) {
            for (int side = -1; side <= 1; side += 2) {
                Dream.box(bone, "red_concrete", side, 0, 0, 0.06f, 0.04f, 2);
                Dream.box(bone, "red_concrete", 0, 0, side, 2, 0.04f, 0.06f);
            }
        }
        strips = bones(6);
        for (Bone bone : strips) Dream.box(bone, "red_stained_glass", 0, 0, 0, 1, 0.03f, 1);
    }

    /** Marks every patch that holds still for a moment, from the moment players are warned of it. */
    private void marks(int t, Frame f) {
        int circles = 0, rects = 0, lanes = 0;
        List<Hit> seen = new ArrayList<>();
        for (int k = 0; k <= lead(); k++) {
            List<Hit> next = at(t + k + 1);
            for (Hit hit : at(t + k)) {
                if (!next.contains(hit) || seen.contains(hit)) continue;
                seen.add(hit);
                if (hit instanceof Hit.Circle c && c.radius() < YARD && circles < rounds.length) {
                    on(f, rounds[circles++], c.x(), Math.max(0.08f, c.yMin()), c.z()).scale(c.radius(), 1, c.radius());
                } else if (hit instanceof Hit.Rect r && rects < squares.length) {
                    on(f, squares[rects++], r.x(), Math.max(0.08f, r.yMin()), r.z()).rotY(r.yaw())
                            .scale(r.halfX(), 1, r.halfZ());
                } else if (hit instanceof Hit.Lane l && lanes < strips.length) {
                    float dx = l.x2() - l.x1(), dz = l.z2() - l.z1();
                    float length = (float) Math.hypot(dx, dz);
                    on(f, strips[lanes++], (l.x1() + l.x2()) / 2, Math.max(0.05f, l.yMin()), (l.z1() + l.z2()) / 2)
                            .rotY(Math.atan2(dx, dz)).scale(l.width(), 1, Math.max(0.2f, length));
                }
            }
        }
    }

    private void add(String kind, int travel, float first, float seconds) {
        int start = acts.isEmpty() ? 0 : acts.getLast().end;
        int commit = start + travel;
        // The wait before a move always covers the warning
        int wait = first > 0 ? Math.max(6, stage.warn() + 2 - secs(first)) : 0;
        acts.add(new Act(kind, start, commit, commit + wait, commit + wait + secs(seconds)));
    }

    protected final Act act(int t) {
        for (Act act : acts) {
            if (t < act.end) return act;
        }
        return acts.getLast();
    }

    @Override
    public int duration() {
        return acts.isEmpty() ? 0 : acts.getLast().end;
    }

    @Override
    public Fence fence(int t) {
        return act(t).kind.equals("death") ? null : super.fence(t);
    }

    // ---- what it does ----

    @Override
    protected final void show(int t, Frame f) {
        now = t;
        height = 0;
        for (Bone bone : bones()) f.bone(bone).hide();
        Act act = act(t);
        if (!act.started) {
            act.started = true;
            boolean stays = act.kind.equals("spawn") || act.kind.equals("death");
            act.at.set(stays ? pos : act.kind.equals("job") ? new Vector3f() : spot(act));
        }
        if (!act.set && t >= act.commit) {
            act.set = true;
            act.from = yaw;
            Actor prey = prey();
            act.aim.set(prey.pos.x, 0, prey.pos.z);
            act.yaw = pos.distanceSquared(act.aim) < 0.04f ? yaw : heading(pos, act.aim);
            act.origin.set(pos);
            aim(act);
            replan();
        }
        run(act, t, f);
        pose(act, t, f);
        marks(t, f);
        f.figure = new Frame.Figure(pos.x, height, pos.z, yaw, animation, since, speed, size);
    }

    private void run(Act act, int t, Frame f) {
        switch (act.kind) {
            case "spawn" -> {
                face(stage.target.pos, 9);
                play("spawn", act.go);
                if (moment(act, t, 0.2f)) f.sound("entity.evoker.cast_spell", pos.x, 3, pos.z, 3f, 0.5f);
                if (moment(act, t, 1.5f)) {
                    f.sound(voice(), pos.x, 3, pos.z, 2.5f, 0.8f);
                    f.particle("LARGE_SMOKE", pos.x, 0.5f, pos.z, 40, 1.5f);
                }
                if (t % 5 == 0) f.particle("REVERSE_PORTAL", pos.x, 1.5f, pos.z, 30, 1.4f);
            }
            case "death" -> {
                play("death", act.go);
                if (t == act.go) f.sound("entity.wither.death", pos.x, 3, pos.z, 1.5f, 0.8f);
                if (moment(act, t, 1.6f)) f.particle("LARGE_SMOKE", pos.x, 1.5f, pos.z, 60, 1.6f);
                if (t % 4 == 0) f.particle("SOUL", pos.x, 1.5f, pos.z, 8, 1.2f);
            }
            default -> {
                if (t < act.commit) walk(act, t, f);
                else if (t < act.go) {
                    turn(act, t);
                    if (!playing("idle")) play("idle", t);
                } else if (act.kind.equals("job")) job(act, t, f);
                else {
                    yaw = act.yaw;
                    play(act.kind, act.go);
                    attack(act, t, seconds(act, t), f);
                }
            }
        }
    }

    private void job(Act act, int t, Frame f) {
        int fail = failAt(act);
        if (begun != act) {
            begun = act;
            begin(act, f);
            replan();
            f.notice(task(), 0xFFB030);
            f.sound("block.respawn_anchor.charge", pos.x, 3, pos.z, 3f, 0.6f);
        }
        jobFacing(act);
        if (finished(act)) {
            play("stunned", doneAt);
            if (t % 6 == 0) f.particle("CRIT", pos.x, 4, pos.z, 8, 1.2f);
            return;
        }
        if (t < fail) {
            work(act, t, f);
            if (done()) {
                doneAt = t;
                replan();
                for (Actor actor : stage.actors) stage.release(actor);
                f.notice("It's reeling: hit it now!", 0x60FF80);
                f.sound("block.beacon.deactivate", pos.x, 3, pos.z, 3f, 1.4f);
                f.sound("entity.player.levelup", pos.x, 3, pos.z, 2f, 0.6f);
                return;
            }
            countdown(act, t, f);
        }
        int tell = secs(BLAST_AT);
        if (t < fail - tell) {
            jobPose(act, t);
            if (t % 20 == 0) f.sound("entity.warden.heartbeat", pos.x, 3, pos.z, 3f, 0.6f + urgency(act, t));
        } else if (t < fail + secs(0.5f)) {
            play("blast", fail - tell);
            if (t == fail - tell) f.sound("entity.warden.sonic_charge", pos.x, 3, pos.z, 3f, 0.7f);
            if (t == fail) {
                f.sound("entity.generic.explode", pos.x, 2, pos.z, 4f, 0.5f);
                f.particle("EXPLOSION_EMITTER", pos.x, 2, pos.z, 1, 0);
                for (int i = 0; i < 24; i++) {
                    double a = TAU * i / 24;
                    f.particle("LARGE_SMOKE", sin(a) * 7, 0.6f, cos(a) * 7, 6, 1);
                }
                for (Actor actor : stage.actors) frighten(f, actor);
            }
        } else if (!playing("idle")) play("idle", t);
    }

    /** A ring of violet sparks closing in on the middle while there is still time. */
    private void countdown(Act act, int t, Frame f) {
        if (t % 6 != 0) return;
        float radius = lerp(YARD, 1.5f, urgency(act, t));
        int dots = Math.min(48, Math.max(12, Math.round(radius * 4)));
        for (int i = 0; i < dots; i++) {
            double a = TAU * i / dots;
            f.dust(0xA050FF, sin(a) * radius, 0.15f, cos(a) * radius, 1, 0, 1.1f);
        }
    }

    @Override
    public final void onStrike(String id, Actor by) {
        Act act = act(now);
        if (act.kind.equals("job") && act.set && now >= act.go && now < failAt(act) && !finished(act)) struck(id, by);
    }

    /** Walks to where the move starts, arriving as it commits. */
    private void walk(Act act, int t, Frame f) {
        float away = (float) Math.hypot(act.at.x - pos.x, act.at.z - pos.z);
        if (away < 0.05f) {
            face(stage.target.pos, 10);
            if (!playing("idle")) play("idle", t);
            return;
        }
        face(act.at, 30);
        float step = away / Math.max(1, act.commit - t);
        pos.x += (act.at.x - pos.x) / away * step;
        pos.z += (act.at.z - pos.z) / away * step;
        if (!playing("walk")) play("walk", t);
        if (t % 8 == 0) f.sound("entity.ravager.step", pos.x, 0, pos.z, 1.5f, 0.6f);
    }

    // ---- what hurts ----

    @Override
    protected final List<Hit> danger(int t) {
        Act act = act(t);
        List<Hit> hits = new ArrayList<>();
        if (!act.set || t < act.go || act.kind.equals("spawn") || act.kind.equals("death")) return hits;
        if (!act.kind.equals("job")) {
            hazards(act, t, seconds(act, t), hits);
            return hits;
        }
        if (finished(act) && t >= doneAt) return hits;
        int fail = failAt(act);
        if (t >= fail && t < fail + 6) hits.add(new Hit.Circle(0, 0, YARD + 2, -1, 30));
        else if (begun == act && t >= act.go + stage.warn() && t < fail) hazards(act, t, seconds(act, t), hits);
        return hits;
    }

    // ---- the dodge ----

    @Override
    public Coach coach(int t, Actor me) {
        Act act = act(t);
        if (!act.kind.equals("job") || !act.set || t >= failAt(act)) {
            Coach usual = super.coach(t, me);
            return act.set && !act.kind.equals("job") ? moveCoach(act, t, me, usual) : usual;
        }
        Coach job = t < act.go || begun != act || finished(act) ? Coach.NONE : jobCoach(act, t, me);
        if (job.x() != null && me.air <= 0.001f) {
            // Somewhere new to be: forget the old way round
            float[] goal = goals.get(me.id);
            if (goal == null || Math.hypot(job.x() - goal[0], job.z() - goal[1]) > 1.5) {
                if (goal != null) steer = new Steer();
                goals.put(me.id, new float[]{job.x(), job.z()});
            }
        }
        return steer.coach(t, me, job, this::avoid, lead(), fence(t));
    }

    /** Everything to keep out of the way of while working: all but the blast, which only the job stops. */
    private List<Hit> avoid(int t) {
        List<Hit> out = new ArrayList<>(at(t));
        out.removeIf(hit -> hit instanceof Hit.Circle c && c.radius() > YARD);
        return out;
    }

    // ---- helpers for the bosses ----

    /** Ticks a stretch of animation takes at the current speed. */
    protected final int secs(float seconds) {
        return Math.max(1, Math.round(seconds * 20 / stage.speed()));
    }

    /** Seconds into a move's animation, as the model counts them. */
    protected final float seconds(Act act, int t) {
        return (t - act.go) * speed / 20f;
    }

    /** True during the ticks of an animation from one moment to another. */
    protected final boolean during(Act act, int t, float from, float to) {
        int into = t - act.go;
        int first = Math.round(from * 20 / speed);
        return into >= first && into < Math.max(first + 1, Math.round(to * 20 / speed));
    }

    /** True on the one tick an animation moment happens. */
    protected final boolean moment(Act act, int t, float at) {
        return t - act.go == Math.round(at * 20 / speed);
    }

    protected final void play(String name, int from) {
        animation = name;
        since = from;
    }

    protected final boolean playing(String name) {
        return animation.equals(name);
    }

    /** True from the moment the job of this move is finished. */
    protected final boolean finished(Act act) {
        return act.kind.equals("job") && doneAt >= act.go;
    }

    /** The tick the job gives up and the yard goes up. */
    protected final int failAt(Act act) {
        return act.go + window;
    }

    /** 0 to 1 through the job's time. */
    protected final float urgency(Act act, int t) {
        return clamp01((t - act.go) / (float) window);
    }

    /** Ticks since the job's dangers could first hurt; below zero before that. */
    protected final int jobTick(Act act, int t) {
        return t - act.go - stage.warn();
    }

    /** Who the dream smells first: the most frightened, or else the one it came for. */
    protected final Actor prey() {
        Actor prey = stage.target;
        for (Actor actor : stage.actors) if (stage.stacks(actor) > stage.stacks(prey)) prey = actor;
        return prey;
    }

    /** One stack of dread, and never more than two from one boss. */
    protected final void frighten(Frame f, Actor actor) {
        if (frights.merge(actor.id, 1, Integer::sum) > MOST_FRIGHTS) return;
        f.affect("dread", 1, actor.pos.x, actor.pos.z, 0.2f);
        f.sound("entity.warden.heartbeat", actor.pos.x, 1, actor.pos.z, 2f, 1.3f);
    }

    protected final Vector3f beside(float range) {
        Vector3f target = prey().pos;
        Vector3f way = new Vector3f(-target.x, 0, -target.z);
        if (way.lengthSquared() < 1) way.set(pos.x - target.x, 0, pos.z - target.z);
        if (way.lengthSquared() < 0.1f) way.set(0, 0, 1);
        way.normalize().mul(range);
        Vector3f spot = new Vector3f(target.x + way.x, 0, target.z + way.z);
        if (spot.length() > 8f) spot.normalize().mul(8f);
        return spot;
    }

    protected final void face(Vector3f point, float degrees) {
        if (point.distanceSquared(pos.x, point.y, pos.z) < 0.04f) return;
        float most = (float) Math.toRadians(degrees);
        yaw = wrap(yaw + Math.max(-most, Math.min(most, wrap(heading(pos, point) - yaw))));
    }

    private void turn(Act act, int t) {
        float k = smooth((t + 1 - act.commit) / (float) Math.max(1, act.go - act.commit));
        yaw = wrap(act.from + wrap(act.yaw - act.from) * k);
    }

    protected static float heading(Vector3f from, Vector3f to) {
        return (float) Math.atan2(to.x - from.x, to.z - from.z);
    }

    /** The point so far from another along a heading. */
    protected static Vector3f ahead(Vector3f from, float heading, float distance) {
        return new Vector3f(from.x + sin(heading) * distance, 0, from.z + cos(heading) * distance);
    }

    /** A wedge in front of a heading, so many radians to each side. */
    protected static Hit.Sector wedge(Vector3f from, float heading, float half, float inner, float outer,
                                      float yMin, float yMax) {
        return new Hit.Sector(from.x, from.z, inner, outer, heading - half, heading + half, yMin, yMax);
    }

    /** A straight strip from a spot along a heading. */
    protected static Hit.Lane strip(Vector3f from, float heading, float start, float end, float width,
                                    float yMin, float yMax) {
        Vector3f a = ahead(from, heading, start), b = ahead(from, heading, end);
        return new Hit.Lane(a.x, a.z, b.x, b.z, width, yMin, yMax);
    }

    /** Particles round a circle on the floor. */
    protected static void burst(Frame f, String particle, float x, float z, float radius, int points) {
        for (int i = 0; i < points; i++) {
            double a = TAU * i / points;
            f.particle(particle, x + sin(a) * radius, 0.3f, z + cos(a) * radius, 3, 0.2f);
        }
    }

    /** Puts a bone on show at a spot. */
    protected static Frame.State on(Frame f, Bone bone, float x, float y, float z) {
        Frame.State state = f.bone(bone).at(x, y, z);
        state.visible = true;
        return state;
    }
}
