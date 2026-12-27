package com.blockforge.chaoscraft.modes.fluffy.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.fluffy.attacks.kit.Rehearsal;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * A big pet with moves of its own and one job that stops it. It walks into place, commits to a move and
 * every so often starts to charge up: finish the job in time and it reels, wide open; fail and the whole
 * yard goes. A move's zones only exist once the boss has committed, at least a warning ahead. Its model
 * plays spawn, idle, walk, its moves, channel, blast, stunned and death.
 */
abstract class PetBoss extends ZoneScript {
    protected static final float YARD = 11.5f;
    protected static final float PI = (float) Math.PI;
    /** Seconds into the blast animation the yard goes up. */
    private static final float BLAST_AT = 1.0f;

    /** One stretch of the fight: the boss walks from {@code start}, commits, and animates from {@code go}. */
    static final class Act {
        final String kind;
        final int start, commit, go, end;
        boolean started, set;
        /** Heading it turns from and to, where it walks to, the spot it aimed at and where it committed. */
        float from, yaw;
        final Vector3f at = new Vector3f(), aim = new Vector3f(), origin = new Vector3f();
        /** Choices a move made as it committed. */
        final float[] v = new float[24];

        Act(String kind, int start, int commit, int go, int end) {
            this.kind = kind;
            this.start = start;
            this.commit = commit;
            this.go = go;
            this.end = end;
        }
    }

    /** A move: the animation it plays, when in it something can first hurt, and how long it lasts. */
    protected record Move(String name, float first, float seconds) {}

    protected final List<Act> acts = new ArrayList<>();
    protected final Vector3f pos = new Vector3f();
    protected float yaw = PI, size = 1, speed = 1, height;
    /** The tick being played. */
    protected int now;
    private String animation = "spawn";
    private int since;
    private String own;
    private int ownSince;
    private int doneAt = -1;
    private int window;
    private Act begun;
    private Rehearsal rehearsal;
    private final List<Bone> props = new ArrayList<>();
    private Bone alarm;

    // ---- what a boss says about itself ----

    protected abstract List<Move> moves();

    /** Seconds allowed for the job at normal speed. */
    protected abstract float jobSeconds();

    /** Words put up when the job starts. */
    protected abstract String task();

    protected abstract String stepSound();

    /** Builds the blocks: telegraphs and props, all made with {@link #prop} so they hide themselves. */
    protected abstract void blocks();

    /** A move has just been committed to: choose its spots. */
    protected void aim(Act act) {}

    /** Sets the job up, the tick it starts. */
    protected abstract void begin(Act act, Frame f);

    /** One tick of the job while it is not done: update, draw and offer things to punch. */
    protected abstract void work(Act act, int t, Frame f);

    protected abstract boolean done();

    protected abstract Coach jobCoach(Act act, int t, Actor me);

    /** Sounds, particles and movement of an ordinary move. */
    protected abstract void attack(Act act, int t, float u, Frame f);

    /** What hurts during a move, or during the job while it is being done. Worked out from t alone. */
    protected abstract void hazards(Act act, int t, float u, List<Hit> hits);

    /** Poses the blocks, every tick. */
    protected abstract void pose(Act act, int t, Frame f);

    protected void struck(String id, Actor by) {}

    /** Where to stand to make a move; by default a few blocks off you, toward the middle. */
    protected Vector3f spot(Act act) {
        if (act.kind.equals("job")) return new Vector3f();
        return beside(5);
    }

    /** The dodge for an ordinary move. */
    protected Coach moveCoach(Act act, int t, Actor me) {
        return super.coach(t, me);
    }

    /** True for a danger the job has to walk right up to, such as a shot to be punched back. */
    protected boolean meet(Hit hit) {
        return false;
    }

    // ---- the running order ----

    @Override
    protected final void build() {
        // Jump and sneak heights are fixed, so a boss only grows a little
        size = Math.max(0.9f, Math.min(1.1f, stage.size()));
        speed = stage.speed();
        pos.set(0, 0, 6);
        int count = Math.round(stage.option("attacks"));
        List<Move> order = new ArrayList<>(moves());
        Collections.shuffle(order, stage.random);
        window = Math.max(stage.warn() + 60, Math.round(jobSeconds() * 20 / speed));

        add("spawn", 0, 0, 2.4f);
        int walk = Math.round(28 / speed);
        int next = 0;
        for (int i = 0; i < count; i++) {
            // Its job comes second, then after every three moves
            if (i == 1 || i > 1 && (i - 1) % 4 == 0) add("job", walk, 0, (window + 30) * speed / 20f);
            else {
                Move move = order.get(next++ % order.size());
                add(move.name(), walk, move.first(), move.seconds());
            }
        }
        add("death", 0, 0, 2.4f);
        alarm = ringBone("red_concrete");
        blocks();
        rail(Fence.circle(0, 0, YARD));
    }

    private void add(String kind, int travel, float firstHit, float seconds) {
        int start = duration();
        int commit = start + travel;
        int wait = firstHit > 0 ? Math.max(6, stage.warn() + 2 - ticks(firstHit)) : 0;
        acts.add(new Act(kind, start, commit, commit + wait, commit + wait + ticks(seconds)));
    }

    protected final Act act(int t) {
        for (Act act : acts) {
            if (t < act.end) return act;
        }
        return acts.getLast();
    }

    @Override
    public final int duration() {
        return acts.isEmpty() ? 0 : acts.getLast().end;
    }

    @Override
    public Fence fence(int t) {
        return act(t).kind.equals("death") ? null : Fence.circle(0, 0, YARD);
    }

    // ---- time ----

    /** Ticks a moment of an animation takes at the current speed. */
    protected final int ticks(float seconds) {
        return Math.max(1, Math.round(seconds * 20 / speed));
    }

    /** Seconds into a move's animation, as the model counts them. */
    protected final float seconds(Act act, int t) {
        return (t - act.go) * speed / 20f;
    }

    /** True from one moment of an animation to another, never shorter than a tick. */
    protected final boolean during(Act act, int t, float from, float to) {
        int into = t - act.go;
        int first = Math.round(from * 20 / speed);
        return into >= first && into < Math.max(first + 1, Math.round(to * 20 / speed));
    }

    /** True on the one tick an animation moment happens. */
    protected final boolean moment(Act act, int t, float at) {
        return t - act.go == Math.round(at * 20 / speed);
    }

    // ---- the job ----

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

    /** During the job, plays another animation from a tick on instead of charging up; null goes back. */
    protected final void animate(String name, int from) {
        own = name;
        ownSince = from;
    }

    @Override
    public final void onStrike(String id, Actor by) {
        Act act = act(now);
        if (act.kind.equals("job") && act.set && now >= act.go && now < failAt(act) && !finished(act)) struck(id, by);
    }

    // ---- what hurts ----

    @Override
    protected final List<Hit> danger(int t) {
        Act act = act(t);
        List<Hit> hits = new ArrayList<>();
        if (!act.set || t < act.go || act.kind.equals("spawn") || act.kind.equals("death")) return hits;
        if (!act.kind.equals("job")) {
            hazards(act, t, seconds(act, t), hits);
        } else if (!finished(act) || t < doneAt) {
            if (t >= failAt(act) && t < failAt(act) + 6) hits.add(new Hit.Circle(0, 0, YARD + 2, -1, 30));
            else if (t >= act.go + stage.warn() && t < failAt(act)) hazards(act, t, seconds(act, t), hits);
        }
        return hits;
    }

    // ---- playing it ----

    protected final void play(String name, int from) {
        animation = name;
        since = from;
    }

    protected final boolean playing(String name) {
        return animation.equals(name);
    }

    @Override
    protected final void show(int t, Frame f) {
        Act act = act(t);
        now = t;
        if (!act.started) {
            act.started = true;
            act.origin.set(pos);
            act.at.set(spot(act));
        }
        if (!act.set && t >= act.commit) {
            act.set = true;
            act.from = yaw;
            act.origin.set(pos);
            Vector3f target = stage.target.pos;
            act.yaw = pos.distanceSquared(target.x, 0, target.z) < 0.04f ? yaw : heading(pos, target);
            act.aim.set(target.x, 0, target.z);
            aim(act);
            replan();
        }
        for (Bone bone : props) f.bone(bone).hide();
        switch (act.kind) {
            case "spawn" -> {
                face(stage.target.pos, 9);
                play("spawn", act.go);
                if (t == 2) {
                    f.sound("entity.illusioner.cast_spell", pos.x, 1, pos.z, 3f, 1.4f);
                    f.particle("POOF", pos.x, 1, pos.z, 40, 1.8f);
                    FluffyShapes.confetti(f, pos.x, 2.5f, pos.z, 2, 10);
                }
            }
            case "death" -> {
                play("death", act.go);
                if (t == act.go) {
                    height = 0;
                    f.sound("entity.firework_rocket.large_blast", pos.x, 2, pos.z, 3f, 1.2f);
                    FluffyShapes.confetti(f, pos.x, 2.5f, pos.z, 2.5f, 24);
                }
                if (moment(act, t, 1.7f)) {
                    f.sound("block.wool.fall", pos.x, 0, pos.z, 3f, 0.6f);
                    f.particle("POOF", pos.x, 0.8f, pos.z, 40, 1.6f);
                }
            }
            default -> {
                if (t < act.commit) walk(act, t, f);
                else if (t < act.go) {
                    float k = smooth((t + 1 - act.commit) / (float) Math.max(1, act.go - act.commit));
                    yaw = wrap(act.from + wrap(act.yaw - act.from) * k);
                    if (!playing("idle")) play("idle", t);
                } else if (act.kind.equals("job")) {
                    job(act, t, f);
                } else {
                    yaw = act.yaw;
                    play(act.kind, act.go);
                    attack(act, t, seconds(act, t), f);
                }
            }
        }
        pose(act, t, f);
        f.figure = new Frame.Figure(pos.x, height, pos.z, yaw, animation, since, speed, size);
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
        if (t % 8 == 0) f.sound(stepSound(), pos.x, 0, pos.z, 1.8f, 0.8f);
    }

    private void job(Act act, int t, Frame f) {
        int fail = failAt(act);
        if (begun != act) {
            begun = act;
            own = null;
            begin(act, f);
            replan();
            f.notice(task(), 0xFF80C0);
            f.sound("block.note_block.chime", pos.x, 3, pos.z, 3f, 0.8f);
            f.sound("entity.fox.sniff", pos.x, 2, pos.z, 3f, 0.8f);
        }
        if (finished(act)) {
            face(stage.target.pos, 5);
            height = 0;
            play("stunned", doneAt);
            if (t % 6 == 0) f.particle("CRIT", pos.x, 4, pos.z, 8, 1.2f);
            return;
        }
        if (t < fail) {
            work(act, t, f);
            if (done()) {
                doneAt = t;
                replan();
                height = 0;
                play("stunned", doneAt);
                f.notice("It's dizzy: hit it now!", 0x60FF80);
                f.sound("entity.player.levelup", pos.x, 3, pos.z, 2f, 1.2f);
                FluffyShapes.confetti(f, pos.x, 3, pos.z, 2, 16);
                return;
            }
            // The ring on the floor closes in on the edge of the yard as the time runs out
            ring(f, alarm, 0, 0, Math.max(0.5f, YARD * urgency(act, t)));
        }
        int tell = ticks(BLAST_AT);
        if (t < fail - tell) {
            face(stage.target.pos, 5);
            if (own != null && t >= ownSince) play(own, ownSince);
            else play("channel", act.go);
            if (t % 20 == 0) f.sound("block.note_block.bass", pos.x, 3, pos.z, 3f, 0.5f + urgency(act, t));
        } else if (t < fail + ticks(0.5f)) {
            height = 0;
            play("blast", fail - tell);
            if (t == fail - tell) f.sound("entity.puffer_fish.blow_up", pos.x, 3, pos.z, 3f, 0.5f);
            if (t == fail) {
                f.sound("entity.generic.explode", pos.x, 2, pos.z, 4f, 1.3f);
                f.particle("EXPLOSION_EMITTER", pos.x, 2, pos.z, 1, 0);
                for (int i = 0; i < 24; i++) {
                    double a = Math.PI * 2 * i / 24;
                    f.particle("POOF", sin(a) * 7, 0.6f, cos(a) * 7, 6, 1);
                }
            }
        } else if (!playing("idle")) {
            play("idle", t);
        }
    }

    // ---- the dodge ----

    @Override
    public final Coach coach(int t, Actor me) {
        Act act = act(t);
        if (!act.set || t >= act.end) return super.coach(t, me);
        if (!act.kind.equals("job")) return moveCoach(act, t, me);
        if (t >= failAt(act)) return super.coach(t, me);
        if (rehearsal == null) rehearsal = new Rehearsal(this::avoid);
        Coach job = t < act.go || finished(act) ? Coach.NONE : jobCoach(act, t, me);
        if (job.x() != null) return rehearsal.toward(t, me, fence(t), job);
        Coach way = rehearsal.coach(t, me, fence(t));
        if (way.x() == null && !way.jump() && !way.sneak()) return job;
        return new Coach(way.x(), way.z(), way.jump(), way.sneak(), true, way.tip(), job.look(), job.strike());
    }

    /** What to keep out of the way of while working: everything but the blast, which only the job stops. */
    private List<Hit> avoid(int t) {
        List<Hit> out = new ArrayList<>(at(t));
        out.removeIf(hit -> hit instanceof Hit.Circle c && c.radius() > YARD || meet(hit));
        return out;
    }

    // ---- where things are ----

    protected static float heading(Vector3f from, Vector3f to) {
        return (float) Math.atan2(to.x - from.x, to.z - from.z);
    }

    /** The point so far from another along a heading. */
    protected static Vector3f ahead(Vector3f from, float heading, float distance) {
        return new Vector3f(from.x + sin(heading) * distance, 0, from.z + cos(heading) * distance);
    }

    /** A spot given in blocks to the right and front of someone facing {@code facing}. */
    protected static Vector3f local(Vector3f from, float facing, float right, float forward) {
        return new Vector3f(from.x + sin(facing) * forward - cos(facing) * right, 0,
                from.z + cos(facing) * forward + sin(facing) * right);
    }

    protected static float flat(Vector3f a, Vector3f b) {
        return (float) Math.hypot(a.x - b.x, a.z - b.z);
    }

    /** Pulls a spot in to within so far of the middle. */
    protected static Vector3f within(Vector3f spot, float radius) {
        float out = (float) Math.hypot(spot.x, spot.z);
        if (out > radius) spot.mul(radius / out);
        return spot;
    }

    protected final Vector3f beside(float range) {
        Vector3f target = stage.target.pos;
        Vector3f way = new Vector3f(-target.x, 0, -target.z);
        if (way.lengthSquared() < 1) way.set(pos.x - target.x, 0, pos.z - target.z);
        if (way.lengthSquared() < 0.1f) way.set(0, 0, 1);
        way.normalize().mul(range);
        return within(new Vector3f(target.x + way.x, 0, target.z + way.z), 8.5f);
    }

    /**
     * So many spots round a circle, turned so the nearest of them is as far as can be from where the
     * target stands: what a job needs never starts under anyone's feet.
     */
    protected final Vector3f[] around(int count, float radius) {
        float best = 0, turn = 0;
        float start = stage.random.nextFloat() * 2 * PI;
        for (int k = 0; k < 16; k++) {
            float candidate = start + 2 * PI * k / (16 * count);
            float least = Float.MAX_VALUE;
            for (int i = 0; i < count; i++) {
                float a = candidate + 2 * PI * i / count;
                least = Math.min(least, stage.target.distanceXZ(sin(a) * radius, cos(a) * radius));
            }
            if (least > best) {
                best = least;
                turn = candidate;
            }
        }
        Vector3f[] spots = new Vector3f[count];
        for (int i = 0; i < count; i++) {
            float a = turn + 2 * PI * i / count;
            spots[i] = new Vector3f(sin(a) * radius, 0, cos(a) * radius);
        }
        return spots;
    }

    /** Turns toward a point, at most so many degrees. */
    protected final void face(Vector3f point, float degrees) {
        if (point.distanceSquared(pos.x, point.y, pos.z) < 0.04f) return;
        float most = (float) Math.toRadians(degrees);
        yaw = wrap(yaw + Math.max(-most, Math.min(most, wrap(heading(pos, point) - yaw))));
    }

    // ---- shapes the moves share ----

    /** A wedge around a heading, so many radians to each side. */
    protected static Hit.Sector wedge(Vector3f from, float heading, float half, float inner, float outer,
                                      float yMin, float yMax) {
        return new Hit.Sector(from.x, from.z, inner, outer, heading - half, heading + half, yMin, yMax);
    }

    /** A straight strip from a spot along a heading. */
    protected static Hit.Lane lane(Vector3f from, float heading, float start, float end, float width, float yMax) {
        Vector3f a = ahead(from, heading, start), b = ahead(from, heading, end);
        return new Hit.Lane(a.x, a.z, b.x, b.z, width, 0, yMax);
    }

    protected static Hit.Circle circle(Vector3f at, float radius) {
        return new Hit.Circle(at.x, at.z, radius, 0, 2.4f);
    }

    // ---- blocks ----

    /** A bone that stays hidden on every tick it is not placed. */
    protected final Bone prop() {
        Bone bone = bone();
        props.add(bone);
        return bone;
    }

    protected final Bone discBone(String block) {
        Bone bone = prop();
        for (Part part : Shapes.disc(block, 1, 0.05f, 0.03f, 3)) bone.add(part.ghost());
        return bone;
    }

    protected final Bone ringBone(String block) {
        Bone bone = prop();
        for (Part part : Shapes.ring(block, 1, 28, 0.06f, 0.07f, 0.06f)) bone.add(part.ghost());
        return bone;
    }

    protected final Bone stripBone(String block) {
        Bone bone = prop();
        bone.add(FluffyShapes.box(block, 0, 0.025f, 0.5f, 1, 0.04f, 1));
        return bone;
    }

    /** A flat fan of strips round +z, so many radians to each side. */
    protected final Bone wedgeBone(String block, float half, float inner, float outer) {
        Bone bone = prop();
        int strips = Math.max(2, (int) Math.ceil(half * 2 / 0.22f) + 1);
        float step = half * 2 / (strips - 1);
        float width = Math.min(1.6f, outer * step * 0.75f);
        for (int i = 0; i < strips; i++) {
            float a = -half + i * step;
            float middle = (inner + outer) / 2;
            bone.add(FluffyShapes.box(block, sin(a) * middle, 0.02f + (i % 3) * 0.004f, cos(a) * middle, width, 0.04f,
                    outer - inner).rotY(a));
        }
        return bone;
    }

    /** Shows a prop this tick. */
    protected static Frame.State put(Frame f, Bone bone) {
        Frame.State state = f.bone(bone);
        state.visible = true;
        return state;
    }

    protected static void disc(Frame f, Bone bone, float x, float z, float radius) {
        put(f, bone).at(x, 0, z).scale(radius, 1, radius);
    }

    protected static void ring(Frame f, Bone bone, float x, float z, float radius) {
        put(f, bone).at(x, 0, z).scale(radius, 1, radius);
    }

    protected static void strip(Frame f, Bone bone, Vector3f from, float heading, float start, float end,
                                float width) {
        Vector3f a = ahead(from, heading, start);
        put(f, bone).at(a.x, 0, a.z).rotY(heading).scale(width, 1, end - start);
    }

    protected static void fan(Frame f, Bone bone, Vector3f from, float heading) {
        put(f, bone).at(from.x, 0, from.z).rotY(heading);
    }

    /** Particles round a circle on the floor. */
    protected static void burst(Frame f, String particle, float x, float z, float radius, int points) {
        for (int i = 0; i < points; i++) {
            double a = Math.PI * 2 * i / points;
            f.particle(particle, x + sin(a) * radius, 0.3f, z + cos(a) * radius, 3, 0.2f);
        }
    }
}
