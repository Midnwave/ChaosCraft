package com.blockforge.chaoscraft.modes.freezingice.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * A boss with moves of its own and one job that stops its worst. It walks into place, strikes, and every so
 * often starts to draw in the cold: finish its job in time and it reels, wide open; fail and the whole yard
 * freezes over. A move's zones only exist once the boss has committed to it, so it is aimed at where you are
 * then, always at least a warning ahead. Its model plays spawn, idle, walk, its moves, channel, blast,
 * stunned and death.
 */
abstract class FiBoss extends ZoneScript {
    static final float YARD = 11.5f;
    /** How far out a moving body goes. */
    static final float EDGE = 9.8f;
    /** Seconds into the blast animation the yard goes up. */
    private static final float BLAST_AT = 1.0f;

    /** A move: the animation it plays, when in it something can first hurt, and how long it lasts. */
    protected record Move(String name, float first, float seconds) {}

    /** One stretch of the fight: the boss walks from start, commits, then animates from go. */
    static final class Act {
        final String kind;
        final int start, commit, go, end;
        boolean started, set;
        /** Heading it turns from and to, where it walks to, the spot aimed at and where it stood. */
        float from, yaw;
        final Vector3f at = new Vector3f(), aim = new Vector3f(), origin = new Vector3f();

        Act(String kind, int start, int commit, int go, int end) {
            this.kind = kind;
            this.start = start;
            this.commit = commit;
            this.go = go;
            this.end = end;
        }
    }

    protected final Vector3f pos = new Vector3f(0, 0, 6);
    protected float yaw = (float) Math.PI, size = 1, speed = 1;
    /** How far off the floor the figure is this tick. */
    protected float height;
    /** The tick being played. */
    protected int now;

    private final List<Act> acts = new ArrayList<>();
    private String animation = "spawn", own;
    private int since, ownSince, window, doneAt = -1;
    private Act begun;
    private FiSteer steer;
    private Bone rim;

    // Things that come down, and rings that spread, while a job is being done
    private final List<Hit.Circle> drops = new ArrayList<>();
    private final List<Integer> dropAt = new ArrayList<>();
    private final List<float[]> pulses = new ArrayList<>();
    private final Bone[] pulseRings = new Bone[3];

    // ---- what a boss says about itself ----

    protected abstract List<Move> moves();

    /** Seconds allowed for the job at normal speed. */
    protected abstract float jobSeconds();

    /** The fewest ticks the job may be given however fast the fight runs: legs do not speed up. */
    protected abstract int jobFloor();

    /** Words put up when the job starts. */
    protected abstract String task();

    /** Builds the blocks: telegraphs and props. */
    protected abstract void blocks();

    /** Sets the job up, the tick it starts. */
    protected abstract void begin(Act act, Frame f);

    /** One tick of the job while it is not done: update, draw and offer things to punch. */
    protected abstract void work(Act act, int t, Frame f);

    protected abstract boolean done();

    protected abstract Coach jobCoach(Act act, int t, Actor me);

    /** Sounds and particles of an ordinary move, and anything it does besides hurting. */
    protected abstract void attack(Act act, int t, float u, Frame f);

    /** What hurts during a move, or during the job while it is being done. */
    protected abstract void hazards(Act act, int t, float u, List<Hit> hits);

    /** Poses the blocks, every tick. */
    protected abstract void pose(Act act, int t, Frame f);

    protected void struck(String id, Actor by) {}

    /** The figure while the job is on and nothing else has been asked of it. */
    protected void jobStance(Act act, int t, Frame f) {
        play("channel", act.go);
    }

    /** Where to stand to make a move; by default a few blocks off its prey, on the side of the middle. */
    protected Vector3f spot(Act act) {
        if (act.kind.equals("job")) return new Vector3f(0, 0, 0);
        return beside(5);
    }

    /** Who the move is for. */
    protected Actor prey(Act act) {
        return stage.target;
    }

    // ---- the running order ----

    @Override
    protected final void build() {
        // Jump and sneak heights are fixed, so a boss only grows a little
        size = FrostKit.clamp(stage.size(), 0.9f, 1.1f);
        speed = stage.speed();
        int count = Math.round(stage.option("attacks"));
        List<Move> moves = new ArrayList<>(moves());
        Collections.shuffle(moves, stage.random);
        window = Math.max(stage.warn() + 60, Math.max(jobFloor(), Math.round(jobSeconds() * 20 / speed)));

        add("spawn", 0, 0, 2.4f);
        int walk = Math.round(24 / speed);
        int next = 0;
        for (int i = 0; i < count; i++) {
            // Its job comes second, then after every three moves
            if (i == 1 || i > 1 && (i - 1) % 4 == 0) add("job", walk, 0, (window + 30) * speed / 20f);
            else {
                Move move = moves.get(next++ % moves.size());
                add(move.name(), walk, move.first(), move.seconds());
            }
        }
        add("death", 0, 0, 2.2f);
        blocks();
        for (int i = 0; i < pulseRings.length; i++) pulseRings[i] = ringBone("packed_ice");
        rim = bone();
        FrostKit.rim(rim, YARD + 0.4f);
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

    @Override
    public String deathAnimation() {
        return "death";
    }

    /** Ticks a moment of an animation takes at the current speed. */
    protected final int ticks(float seconds) {
        return Math.max(1, Math.round(seconds * 20 / speed));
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

    /** During the job, plays one of the moves from a tick on instead of its job stance; null goes back. */
    protected final void animate(String name, int from) {
        own = name;
        ownSince = from;
    }

    /** True from the moment the job of this move is finished. */
    protected final boolean finished(Act act) {
        return act.kind.equals("job") && doneAt >= act.go;
    }

    /** The tick the job gives up and the yard freezes. */
    protected final int failAt(Act act) {
        return act.go + window;
    }

    /** 0 to 1 through the job's time. */
    protected final float urgency(Act act, int t) {
        return clamp01((t - act.go) / (float) window);
    }

    /** True while the job is on and there is still something to do. */
    protected final boolean working(Act act, int t) {
        return act.kind.equals("job") && act.set && t >= act.go && t < failAt(act) && !finished(act);
    }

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
        if (t >= failAt(act) && t < failAt(act) + 6) {
            hits.add(new Hit.Circle(0, 0, YARD + 2, -1, 30));
        } else if (t >= act.go + stage.warn() && t < failAt(act)) {
            hazards(act, t, seconds(act, t), hits);
            for (int i = 0; i < drops.size(); i++) {
                if (t >= dropAt.get(i) && t < dropAt.get(i) + 5) hits.add(drops.get(i));
            }
            for (float[] pulse : pulses) {
                float r = pulseRadius(pulse, t);
                if (r > 0) hits.add(new Hit.Ring(pulse[0], pulse[1], r, 0.45f, 0, 0.6f));
            }
        }
        return hits;
    }

    // ---- what it does ----

    @Override
    protected final void show(int t, Frame f) {
        Act act = act(t);
        if (!act.started) {
            act.started = true;
            act.origin.set(pos);
            act.at.set(spot(act));
        }
        if (!act.set && t >= act.commit) {
            act.set = true;
            act.from = yaw;
            act.yaw = yaw;
            commit(act);
            replan();
        }
        now = t;
        height = 0;
        f.bone(rim).at(0, -1.2f * (1 - smooth(t / 20f)), 0);
        run(act, t, f);
        pose(act, t, f);
        showPulses(act, t, f);
        f.figure = new Frame.Figure(pos.x, height, pos.z, yaw, animation, since, speed, size);
    }

    /** A move has just been committed to: aim it. */
    protected void commit(Act act) {
        Vector3f target = prey(act).pos;
        act.yaw = pos.distanceSquared(target.x, 0, target.z) < 0.04f ? yaw : heading(pos, target);
        act.aim.set(target.x, 0, target.z);
        act.origin.set(pos);
    }

    private void run(Act act, int t, Frame f) {
        switch (act.kind) {
            case "spawn" -> {
                face(stage.target.pos, 9);
                play("spawn", act.go);
                if (moment(act, t, 0.2f)) {
                    f.sound("entity.player.hurt_freeze", pos.x, 2, pos.z, 3f, 0.5f);
                    f.particle("SNOWFLAKE", pos.x, 1, pos.z, 80, 1.6f);
                }
                if (moment(act, t, 1.5f)) {
                    f.sound("block.glass.break", pos.x, 1, pos.z, 3f, 0.5f);
                    f.particle("ITEM_SNOWBALL", pos.x, 0.5f, pos.z, 40, 1.5f);
                }
            }
            case "death" -> {
                play("death", act.go);
                if (t == act.go) f.sound("entity.wither.death", pos.x, 3, pos.z, 1.5f, 1.2f);
                if (moment(act, t, 1.4f)) {
                    f.sound("block.glass.break", pos.x, 0, pos.z, 3f, 0.4f);
                    f.particle("ITEM_SNOWBALL", pos.x, 1.5f, pos.z, 60, 1.5f);
                }
            }
            default -> {
                if (t < act.commit) walk(act, t, f);
                else if (t < act.go) {
                    float k = smooth((t + 1 - act.commit) / (float) Math.max(1, act.go - act.commit));
                    yaw = wrap(act.from + wrap(act.yaw - act.from) * k);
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
            own = null;
            drops.clear();
            dropAt.clear();
            pulses.clear();
            begin(act, f);
            f.notice(task(), 0x8FE4FF);
            f.sound("block.respawn_anchor.charge", pos.x, 3, pos.z, 3f, 1.4f);
        }
        face(stage.target.pos, 5);
        if (finished(act)) {
            play("stunned", doneAt);
            if (t % 6 == 0) f.particle("CRIT", pos.x, 2.5f, pos.z, 8, 1.2f);
            return;
        }
        if (t < fail) {
            work(act, t, f);
            showDrops(t, f);
            if (done()) {
                doneAt = t;
                replan();
                f.notice("It's reeling: hit it now!", 0x60FF80);
                f.sound("block.glass.break", pos.x, 3, pos.z, 3f, 0.6f);
                f.sound("entity.player.levelup", pos.x, 3, pos.z, 2f, 0.6f);
                thawAll(f, 20);
                return;
            }
        }
        int tell = ticks(BLAST_AT);
        if (t < fail - tell) {
            // The job may put on a move of its own for a while
            if (own != null && t >= ownSince) play(own, ownSince);
            else jobStance(act, t, f);
            if (t % 20 == 0) {
                f.sound("block.note_block.chime", pos.x, 3, pos.z, 3f, 0.5f + urgency(act, t));
                f.particle("SNOWFLAKE", pos.x, 2, pos.z, 30, 2.5f);
            }
        } else if (t < fail + ticks(0.5f)) {
            height = 0;
            play("blast", fail - tell);
            if (t == fail - tell) f.sound("entity.warden.sonic_charge", pos.x, 3, pos.z, 3f, 1.1f);
            if (t == fail) {
                f.sound("entity.generic.explode", pos.x, 2, pos.z, 4f, 0.5f);
                f.sound("block.glass.break", pos.x, 2, pos.z, 4f, 0.4f);
                f.particle("EXPLOSION_EMITTER", pos.x, 2, pos.z, 1, 0);
                for (int i = 0; i < 24; i++) {
                    double a = Math.PI * 2 * i / 24;
                    f.particle("SNOWFLAKE", sin(a) * 7, 0.8f, cos(a) * 7, 16, 1);
                }
                chill(f, 25, 0, 0, YARD + 2);
            }
        } else if (!playing("idle")) play("idle", t);
    }

    @Override
    public final void onStrike(String id, Actor by) {
        Act act = act(now);
        if (working(act, now)) struck(id, by);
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
        if (t % 8 == 0) f.sound("block.powder_snow.step", pos.x, 0, pos.z, 2.5f, 0.6f);
    }

    // ---- the dodge ----

    @Override
    public Coach coach(int t, Actor me) {
        Act act = act(t);
        if (!act.kind.equals("job") || !act.set || t >= failAt(act)) return super.coach(t, me);
        if (steer == null) steer = new FiSteer(this::avoid, lead());
        Coach job = t < act.go || finished(act) ? Coach.NONE : jobCoach(act, t, me);
        return steer.steer(t, me, job, fence(t));
    }

    /** What there is to keep out of the way of while working: everything but the blast, which only the job stops. */
    private List<Hit> avoid(int t) {
        List<Hit> out = new ArrayList<>(at(t));
        out.removeIf(hit -> hit instanceof Hit.Circle c && c.radius() > YARD || meet(hit));
        return out;
    }

    /** True for a danger the job has to walk right up to, such as a shot to be punched back where it lands. */
    protected boolean meet(Hit hit) {
        return false;
    }

    // ---- things that come down and rings that spread, during a job ----

    /** Something falls on a spot a warning from now. */
    protected final void drop(Act act, int t, float x, float z, float radius) {
        int land = t + Math.max(26, lead());
        if (land + 6 >= failAt(act)) return;
        drops.add(new Hit.Circle(x, z, radius * size, 0, 2.6f));
        dropAt.add(land);
        replan();
    }

    private void showDrops(int t, Frame f) {
        for (int i = 0; i < drops.size(); i++) {
            Hit.Circle c = drops.get(i);
            int left = dropAt.get(i) - t;
            if (left > 0 && left <= 12) {
                f.prop("drop" + dropAt.get(i) + "_" + i, "item:packed_ice", c.x(), left * 0.75f + 0.4f, c.z(),
                        left * 0.3f, 2.4f);
            }
            if (left == 0) {
                FrostKit.shatter(f, c.x(), 0.4f, c.z());
                chill(f, 5, c.x(), c.z(), c.radius());
            }
        }
    }

    /** A low ring that spreads from a spot, to be hopped. */
    protected final void pulse(Act act, int t, float x, float z) {
        int first = t + Math.max(20, lead());
        if (first + 40 >= failAt(act)) return;
        pulses.add(new float[]{x, z, first});
        replan();
    }

    /** How wide a ring is at a tick, or 0 when it is not there. */
    private float pulseRadius(float[] pulse, int t) {
        float into = (t - pulse[2]) * speed / 20f;
        if (into < 0 || into > 1.5f) return 0;
        return 1.8f + into * 7;
    }

    private void showPulses(Act act, int t, Frame f) {
        int used = 0;
        if (working(act, t)) {
            for (float[] pulse : pulses) {
                float r = pulseRadius(pulse, t);
                if (r <= 0 || used >= pulseRings.length) continue;
                if (t == (int) pulse[2]) f.sound("block.amethyst_block.chime", pulse[0], 0, pulse[1], 3f, 0.6f);
                f.bone(pulseRings[used++]).at(pulse[0], 0, pulse[1]).scale(r, 1, r);
            }
        }
        for (int i = used; i < pulseRings.length; i++) f.bone(pulseRings[i]).hide();
    }

    // ---- frostbite, as a percentage of the meter ----

    protected final void chill(Frame f, int percent, float x, float z, float radius) {
        f.affect("frostbite", percent, x, z, radius);
    }

    protected final void thaw(Frame f, Actor actor, int percent) {
        f.affect("frostbite", -percent, actor.pos.x, actor.pos.z, 0.05f);
    }

    protected final void thawAll(Frame f, int percent) {
        for (Actor actor : stage.actors) thaw(f, actor, percent);
    }

    /** Whoever in the yard carries the most frostbite. */
    protected final Actor coldest() {
        Actor best = stage.target;
        for (Actor actor : stage.actors) {
            if (inYard(actor) && stage.stacks(actor) > stage.stacks(best)) best = actor;
        }
        return best;
    }

    /** Whoever in the yard carries the least. */
    protected final Actor warmest() {
        Actor best = stage.target;
        for (Actor actor : stage.actors) {
            if (inYard(actor) && stage.stacks(actor) < stage.stacks(best)) best = actor;
        }
        return best;
    }

    private static boolean inYard(Actor actor) {
        return Math.hypot(actor.pos.x, actor.pos.z) <= YARD + 2;
    }

    // ---- places and shapes the moves share ----

    /** A spot so far from the prey, toward the middle of the yard. */
    protected final Vector3f beside(float range) {
        Vector3f target = stage.target.pos;
        Vector3f way = new Vector3f(-target.x, 0, -target.z);
        if (way.lengthSquared() < 1) way.set(pos.x - target.x, 0, pos.z - target.z);
        if (way.lengthSquared() < 0.1f) way.set(0, 0, 1);
        way.normalize().mul(range);
        Vector3f spot = new Vector3f(target.x + way.x, 0, target.z + way.z);
        if (spot.length() > 8.5f) spot.normalize().mul(8.5f);
        return spot;
    }

    protected static float heading(Vector3f from, Vector3f to) {
        return (float) Math.atan2(to.x - from.x, to.z - from.z);
    }

    /** The point so far from another along a heading. */
    protected static Vector3f ahead(Vector3f from, float heading, float distance) {
        return new Vector3f(from.x + sin(heading) * distance, 0, from.z + cos(heading) * distance);
    }

    /** A spot given in blocks to the boss's own right and front when it faces {@code facing}. */
    protected static Vector3f local(Vector3f from, float facing, float right, float forward) {
        return new Vector3f(from.x + sin(facing) * forward - cos(facing) * right, 0,
                from.z + cos(facing) * forward + sin(facing) * right);
    }

    /** How far something can travel along a heading before the edge of the yard. */
    protected static float reach(Vector3f start, float heading) {
        float dx = sin(heading), dz = cos(heading);
        float along = start.x * dx + start.z * dz;
        float inside = EDGE * EDGE - (start.x * start.x + start.z * start.z);
        return Math.max(0, -along + (float) Math.sqrt(Math.max(0, along * along + inside)));
    }

    /** Turns toward a point, at most so many degrees. */
    protected final void face(Vector3f point, float degrees) {
        if (point.distanceSquared(pos.x, point.y, pos.z) < 0.04f) return;
        float most = (float) Math.toRadians(degrees);
        yaw = wrap(yaw + Math.max(-most, Math.min(most, wrap(heading(pos, point) - yaw))));
    }

    /** A wedge in front of a heading, so many radians to each side. */
    protected static Hit.Sector wedge(Vector3f from, float heading, float half, float inner, float outer,
                                      float yMin, float yMax) {
        return new Hit.Sector(from.x, from.z, inner, outer, heading - half, heading + half, yMin, yMax);
    }

    /** A straight strip from a spot along a heading, head high. */
    protected static Hit.Lane strip(Vector3f from, float heading, float start, float end, float width) {
        Vector3f a = ahead(from, heading, start), b = ahead(from, heading, end);
        return new Hit.Lane(a.x, a.z, b.x, b.z, width, 0, 2.4f);
    }

    /** Particles round a circle on the floor. */
    protected static void burst(Frame f, String particle, float x, float z, float radius, int points) {
        for (int i = 0; i < points; i++) {
            double a = Math.PI * 2 * i / points;
            f.particle(particle, x + sin(a) * radius, 0.3f, z + cos(a) * radius, 3, 0.2f);
        }
    }

    /** A flat ring of one block and radius 1, to be scaled out as a wave. */
    protected final Bone ringBone(String block) {
        Bone bone = bone();
        bone.addAll(Shapes.ring(block, 1, 32, 0.05f, 0.3f, 0.18f));
        bone.parts.forEach(Part::ghost);
        return bone;
    }

    /** Shows a wave ring at a radius, or puts it away when the radius is 0. */
    protected static void ringAt(Frame f, Bone bone, Vector3f at, float radius) {
        if (radius <= 0) f.bone(bone).hide();
        else f.bone(bone).at(at.x, 0, at.z).scale(radius, 1, radius);
    }
}
