package com.blockforge.chaoscraft.modes.tutorial.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * The bigger pupils. Each has moves of its own and one lesson that tires it out: finish it in time and it
 * reels, wide open, and everyone earns a gold star; run out of time and it goes off all over the yard.
 * A move is aimed where you are once the boss commits to it, always a full warning before it can hurt,
 * and its footprint is laid out in orange blocks. The model plays spawn, idle, walk, its moves,
 * channel, blast, stunned and death.
 */
abstract class ClassBoss extends ZoneScript {
    protected static final float YARD = 10.5f;
    /** Seconds into the blast animation the yard goes up. */
    private static final float BLAST_AT = 1.0f;
    private static final int DASHES = 120;
    private static final float TAU = (float) (Math.PI * 2);

    /** A move: the animation it plays, when in it something can first hurt, and how long it lasts. */
    protected record Move(String name, float first, float seconds) {}

    /** One stretch of the lesson: the boss walks from {@code start}, commits, and animates from {@code go}. */
    protected static final class Act {
        final String kind;
        final int start, commit, go, end;
        boolean started, set;
        float from, yaw;
        final Vector3f at = new Vector3f(), aim = new Vector3f(), origin = new Vector3f();

        private Act(String kind, int start, int commit, int go, int end) {
            this.kind = kind;
            this.start = start;
            this.commit = commit;
            this.go = go;
            this.end = end;
        }
    }

    private final List<Act> acts = new ArrayList<>();
    protected final Vector3f pos = new Vector3f(0, 0, 6);
    protected float yaw = (float) Math.PI, size = 1, speed = 1, height;
    private String animation = "spawn";
    private int since;
    /** The tick being played. */
    protected int now;
    private int doneAt = -1, window;
    private Act begun;
    private String own;
    private int ownSince;
    private Bone[] dashes;
    private int drawn;
    private Dodger around;
    /** When the job coach last told each player to jump. */
    private final Map<UUID, Integer> jumpedAt = new HashMap<>();

    // ---- what a boss says about itself ----

    protected abstract List<Move> moves();

    /** Seconds allowed for the lesson at normal speed. */
    protected abstract float jobSeconds();

    /** Words put up when the lesson starts. */
    protected abstract String task();

    /** Builds its own blocks. */
    protected abstract void blocks();

    /** Sets the lesson up, the tick it starts. */
    protected abstract void begin(Act act, Frame f);

    /** One tick of the lesson while it is not done: update and offer things to punch. */
    protected abstract void work(Act act, int t, Frame f);

    protected abstract boolean done();

    protected abstract Coach jobCoach(Act act, int t, Actor me);

    /** Sounds, particles and movement of an ordinary move. */
    protected abstract void attack(Act act, int t, float u, Frame f);

    /** What hurts during an ordinary move. */
    protected abstract void hazards(Act act, int t, float u, List<Hit> hits);

    /** What hurts while the lesson is on. */
    protected abstract void jobHazards(Act act, int t, List<Hit> hits);

    /** The floor to mark in orange this tick. */
    protected abstract void footprint(Act act, int t, List<Hit> out);

    /** Poses its own blocks, every tick. */
    protected abstract void pose(Act act, int t, Frame f);

    protected void struck(String id, Actor by) {}

    /** Settles anything more about a move once it has been aimed. */
    protected void aimed(Act act) {}

    /** Where to walk to before a move; by default a few blocks off you, on the side of the middle. */
    protected Vector3f spot(Act act) {
        if (act.kind.equals("job")) return new Vector3f(0, 0, 0);
        return beside(5);
    }

    /** True for a danger the lesson has to walk right up to, such as a shot to be punched back. */
    protected boolean meet(Hit hit) {
        return false;
    }

    /** How big the model is, times the attack's size. */
    protected float modelScale() {
        return 1;
    }

    // ---- the running order ----

    @Override
    protected final void build() {
        // Jump and sneak heights are fixed, so a boss only grows a little
        size = Math.max(0.9f, Math.min(1.1f, stage.size()));
        // Any faster and two waves in a row come closer together than one jump lasts
        speed = Math.max(0.6f, Math.min(1.25f, stage.speed()));
        // A faster boss moves faster, but you walk no quicker, so the lesson's time never shrinks
        window = Math.max(stage.warn() + 60, Math.round(jobSeconds() * 20 / Math.min(1, speed)));
        List<Move> order = new ArrayList<>(moves());
        Collections.shuffle(order, stage.random);

        add("spawn", 0, 0, ticks(2.4f));
        int walk = Math.round(24 / speed);
        int count = Math.round(stage.option("attacks"));
        for (int i = 0, next = 0; i < count; i++) {
            // The lesson comes second, then after every four moves
            if (i == 1 || i > 1 && (i - 1) % 5 == 0) {
                add("job", walk, 6, window + 30);
            } else {
                Move move = order.get(next++ % order.size());
                // Never less than a full warning before the first thing that can hurt
                int wait = Math.max(6, stage.warn() + 2 - ticks(move.first()));
                add(move.name(), walk, wait, ticks(move.seconds()));
            }
        }
        add("death", 0, 0, ticks(2.2f));

        dashes = new Bone[DASHES];
        for (int i = 0; i < DASHES; i++) {
            dashes[i] = bone();
            dashes[i].add(Part.box("orange_concrete", 0, 0, 0, 1, 1, 1).ghost());
        }
        blocks();
        rail(Fence.circle(0, 0, YARD));
    }

    private void add(String kind, int travel, int wait, int length) {
        int start = duration();
        int commit = start + travel;
        acts.add(new Act(kind, start, commit, commit + wait, commit + wait + length));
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
    public int immunityTicks() {
        return 16;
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

    /** During the lesson, plays one of the moves from a tick on instead of waiting; null goes back. */
    protected final void animate(String name, int from) {
        own = name;
        ownSince = from;
    }

    // ---- the lesson ----

    protected final boolean finished(Act act) {
        return act.kind.equals("job") && doneAt >= act.go;
    }

    /** The tick the lesson gives up and the yard goes up. */
    protected final int failAt(Act act) {
        return act.go + window;
    }

    /** True while the lesson can still be worked on. */
    protected final boolean open(Act act, int t) {
        return act.kind.equals("job") && act.set && t >= act.go && t < failAt(act) && !finished(act);
    }

    @Override
    protected final List<Hit> danger(int t) {
        Act act = act(t);
        List<Hit> hits = new ArrayList<>();
        if (!act.set || t < act.go || act.kind.equals("spawn") || act.kind.equals("death")) return hits;
        if (!act.kind.equals("job")) {
            hazards(act, t, seconds(act, t), hits);
        } else if (!finished(act) || t < doneAt) {
            if (t >= failAt(act) && t < failAt(act) + 6) hits.add(new Hit.Circle(0, 0, YARD + 2, -1, 30));
            else if (t >= act.go + stage.warn() && t < failAt(act)) jobHazards(act, t, hits);
        }
        return hits;
    }

    @Override
    public final void onStrike(String id, Actor by) {
        Act act = act(now);
        if (open(act, now)) struck(id, by);
    }

    @Override
    protected final void show(int t, Frame f) {
        now = t;
        Act act = act(t);
        if (!act.started) {
            act.started = true;
            act.origin.set(pos);
            if (!act.kind.equals("spawn") && !act.kind.equals("death")) act.at.set(spot(act));
        }
        if (!act.set && t >= act.commit) {
            act.set = true;
            act.from = yaw;
            Vector3f target = stage.target.pos;
            act.aim.set(target.x, 0, target.z);
            act.yaw = pos.distanceSquared(target.x, 0, target.z) < 0.04f ? yaw : heading(pos, act.aim);
            act.origin.set(pos);
            aimed(act);
            replan();
        }
        switch (act.kind) {
            case "spawn" -> {
                face(stage.target.pos, 9);
                play("spawn", act.go);
                if (moment(act, t, 0.3f)) f.sound("block.bell.use", pos.x, 3, pos.z, 2.5f, 1.2f);
                if (moment(act, t, 1.2f)) {
                    f.sound("block.wool.place", pos.x, 1, pos.z, 2f, 0.6f);
                    f.particle("CLOUD", pos.x, 0.3f, pos.z, 24, 1.4f);
                }
            }
            case "death" -> {
                height = 0;
                play("death", act.go);
                if (t == act.go) {
                    f.sound("entity.player.levelup", pos.x, 2, pos.z, 2f, 1.2f);
                    f.particle("HAPPY_VILLAGER", pos.x, 2.5f, pos.z, 40, 1.6f);
                    f.notice("Class dismissed!", 0x60FF60);
                }
                if (moment(act, t, 1.4f)) f.particle("CLOUD", pos.x, 0.5f, pos.z, 30, 1.5f);
            }
            default -> {
                if (t < act.commit) {
                    walk(act, t, f);
                } else if (t < act.go) {
                    turn(act, t);
                    if (!playing("idle")) play("idle", t);
                } else if (act.kind.equals("job")) {
                    lesson(act, t, f);
                } else {
                    yaw = act.yaw;
                    play(act.kind, act.go);
                    attack(act, t, seconds(act, t), f);
                }
            }
        }
        pose(act, t, f);
        mark(act, t, f);
        f.figure = new Frame.Figure(pos.x, height, pos.z, yaw, animation, since, speed, size * modelScale());
    }

    private void walk(Act act, int t, Frame f) {
        height = 0;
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
        if (t % 7 == 0) f.sound("block.wool.step", pos.x, 0, pos.z, 1.6f, 0.7f);
    }

    private void lesson(Act act, int t, Frame f) {
        int fail = failAt(act);
        if (begun != act) {
            begun = act;
            animate(null, 0);
            begin(act, f);
            replan();
            f.notice(task(), 0xFFD040);
            f.sound("block.note_block.chime", pos.x, 3, pos.z, 3f, 1.0f);
        }
        if (finished(act)) {
            play("stunned", doneAt);
            if (t % 8 == 0) f.particle("END_ROD", pos.x, 3, pos.z, 6, 1.4f);
            return;
        }
        face(stage.target.pos, 5);
        if (t < fail) {
            work(act, t, f);
            if (done()) {
                doneAt = t;
                replan();
                f.notice("Top marks! It's worn out: hit it now!", 0x60FF80);
                f.sound("entity.player.levelup", pos.x, 3, pos.z, 2.5f, 1.4f);
                f.particle("HAPPY_VILLAGER", pos.x, 2.5f, pos.z, 30, 1.6f);
                for (Actor actor : stage.actors) f.affect("stars", 1, actor.pos.x, actor.pos.z, 0.05f);
                return;
            }
        }
        int tell = ticks(BLAST_AT);
        if (t < fail - tell) {
            if (own != null && t >= ownSince) play(own, ownSince);
            else if (!playing("channel")) play("channel", t);
            if (t % 20 == 0) {
                float urgency = clamp01((t - act.go) / (float) window);
                f.sound("block.note_block.hat", pos.x, 3, pos.z, 3f, 0.7f + urgency);
            }
        } else if (t < fail + ticks(0.5f)) {
            play("blast", fail - tell);
            if (t == fail - tell) f.sound("block.note_block.pling", pos.x, 3, pos.z, 3f, 0.5f);
            if (t == fail) {
                f.sound("entity.generic.explode", pos.x, 2, pos.z, 3f, 1.2f);
                for (int i = 0; i < 24; i++) {
                    double a = Math.PI * 2 * i / 24;
                    f.particle("CLOUD", sin(a) * 7, 0.6f, cos(a) * 7, 6, 1);
                }
            }
        } else if (!playing("idle")) {
            play("idle", t);
        }
    }

    // ---- turning and places ----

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

    /** Turns toward a point, at most so many degrees. */
    protected final void face(Vector3f point, float degrees) {
        if (Math.hypot(point.x - pos.x, point.z - pos.z) < 0.2f) return;
        float most = (float) Math.toRadians(degrees);
        yaw = wrap(yaw + Math.max(-most, Math.min(most, wrap(heading(pos, point) - yaw))));
    }

    private void turn(Act act, int t) {
        float k = smooth((t + 1 - act.commit) / (float) Math.max(1, act.go - act.commit));
        yaw = wrap(act.from + wrap(act.yaw - act.from) * k);
    }

    protected final Vector3f beside(float range) {
        Vector3f target = stage.target.pos;
        Vector3f way = new Vector3f(-target.x, 0, -target.z);
        if (way.lengthSquared() < 1) way.set(pos.x - target.x, 0, pos.z - target.z);
        if (way.lengthSquared() < 0.1f) way.set(0, 0, 1);
        way.normalize().mul(range);
        Vector3f spot = new Vector3f(target.x + way.x, 0, target.z + way.z);
        if (spot.length() > 8f) spot.normalize().mul(8f);
        return spot;
    }

    /** A random spot in the yard between two distances from the middle, clear of every player. */
    protected final Vector3f somewhere(float near, float far, float clear) {
        Vector3f spot = new Vector3f();
        for (int tries = 0; tries < 40; tries++) {
            double a = stage.random.nextFloat() * TAU;
            float r = near + stage.random.nextFloat() * (far - near);
            spot.set(sin(a) * r, 0, cos(a) * r);
            boolean free = true;
            for (Actor actor : stage.actors) free &= actor.distanceXZ(spot.x, spot.z) >= clear;
            if (free) break;
        }
        return spot;
    }

    // ---- shapes the moves share ----

    /** A wedge in front of a heading, so many radians to each side. */
    protected static Hit.Sector wedge(Vector3f from, float heading, float half, float inner, float outer,
                                      float yMin, float yMax) {
        return new Hit.Sector(from.x, from.z, inner, outer, heading - half, heading + half, yMin, yMax);
    }

    /** A straight strip from a spot along a heading. */
    protected static Hit.Lane strip(Vector3f from, float heading, float start, float end, float width, float top) {
        Vector3f a = ahead(from, heading, start), b = ahead(from, heading, end);
        return new Hit.Lane(a.x, a.z, b.x, b.z, width, 0, top);
    }

    /** The slice an arm sweeps between two headings on one tick. */
    protected static Hit.Sector sweep(Vector3f from, float was, float is, float inner, float outer,
                                      float yMin, float yMax) {
        float turned = wrap(is - was);
        float middle = was + turned / 2;
        float half = Math.abs(turned) / 2 + 0.14f;
        return new Hit.Sector(from.x, from.z, inner, outer, middle - half, middle + half, yMin, yMax);
    }

    /** A low wave spreading from a spot: jump it. Adds nothing outside its time. */
    protected final void wave(List<Hit> hits, float x, float z, float u, float from, float to, float start) {
        if (u >= from && u <= to) hits.add(new Hit.Ring(x, z, start + (u - from) * 11, 0.4f, 0, 0.55f));
    }

    /** Blocks laid round to show the wave while it travels. */
    protected final void waveBlocks(Frame f, Bone[] pieces, float x, float z, float u, float from, float to,
                                    float start) {
        if (u < from || u > to) {
            for (Bone piece : pieces) f.bone(piece).hide();
            return;
        }
        float radius = start + (u - from) * 11;
        float length = TAU * radius / pieces.length * 0.8f;
        for (int i = 0; i < pieces.length; i++) {
            double a = Math.PI * 2 * i / pieces.length;
            f.bone(pieces[i]).at(x + cos(a) * radius, 0.18f, z + sin(a) * radius).rotY(-a).scale(0.3f, 0.32f, length);
        }
    }

    protected final Bone[] waveBones(String block) {
        Bone[] pieces = new Bone[28];
        for (int i = 0; i < pieces.length; i++) {
            pieces[i] = bone();
            pieces[i].add(Part.box(block, 0, 0, 0, 1, 1, 1).ghost());
        }
        return pieces;
    }

    // ---- the orange floor marks ----

    private void mark(Act act, int t, Frame f) {
        drawn = 0;
        if (act.set && !act.kind.equals("death") && !act.kind.equals("spawn") && !finished(act)) {
            List<Hit> out = new ArrayList<>();
            footprint(act, t, out);
            for (Hit hit : out) outline(f, hit);
        }
        for (int i = drawn; i < DASHES; i++) f.bone(dashes[i]).hide();
    }

    private void outline(Frame f, Hit hit) {
        switch (hit) {
            case Hit.Circle c -> arc(f, c.x(), c.z(), c.radius(), 0, TAU);
            case Hit.Ring r -> arc(f, r.x(), r.z(), r.radius(), 0, TAU);
            case Hit.Motion m -> arc(f, m.x(), m.z(), Math.min(m.radius(), YARD), 0, TAU);
            case Hit.Sector s -> {
                arc(f, s.x(), s.z(), s.rMax(), s.from(), s.to());
                if (s.to() - s.from() < TAU - 0.1f) {
                    for (float a : new float[]{s.from(), s.to()}) {
                        dash(f, s.x() + sin(a) * (s.rMin() + s.rMax()) / 2, s.z() + cos(a) * (s.rMin() + s.rMax()) / 2,
                                a, s.rMax() - s.rMin());
                    }
                } else if (s.rMin() > 0.5f) {
                    arc(f, s.x(), s.z(), s.rMin(), s.from(), s.to());
                }
            }
            case Hit.Lane l -> {
                float dx = l.x2() - l.x1(), dz = l.z2() - l.z1();
                float length = (float) Math.hypot(dx, dz);
                if (length < 0.05f) return;
                float way = (float) Math.atan2(dx, dz);
                float sx = dz / length * l.width() / 2, sz = -dx / length * l.width() / 2;
                float mx = (l.x1() + l.x2()) / 2, mz = (l.z1() + l.z2()) / 2;
                dash(f, mx + sx, mz + sz, way, length);
                dash(f, mx - sx, mz - sz, way, length);
                dash(f, l.x2(), l.z2(), way + TAU / 4, l.width());
            }
            case Hit.Rect r -> {
                float s = sin(r.yaw()), c = cos(r.yaw());
                for (int side = -1; side <= 1; side += 2) {
                    dash(f, r.x() + c * r.halfX() * side, r.z() - s * r.halfX() * side, r.yaw(), r.halfZ() * 2);
                    dash(f, r.x() + s * r.halfZ() * side, r.z() + c * r.halfZ() * side, r.yaw() + TAU / 4,
                            r.halfX() * 2);
                }
            }
            default -> {
            }
        }
    }

    /** Dashes round part of a circle, between two headings. */
    private void arc(Frame f, float x, float z, float radius, float from, float to) {
        float span = to - from;
        int pieces = Math.max(3, Math.min(24, Math.round(Math.abs(span) * radius / 1.2f)));
        for (int i = 0; i < pieces; i++) {
            float a = from + span * (i + 0.5f) / pieces;
            dash(f, x + sin(a) * radius, z + cos(a) * radius, a + TAU / 4, Math.abs(span) * radius / pieces * 0.7f);
        }
    }

    private void dash(Frame f, float x, float z, float heading, float length) {
        if (drawn >= DASHES || Math.hypot(x, z) > YARD + 1.5f && length < 2) return;
        f.bone(dashes[drawn++]).at(x, 0.05f, z).rotY(heading).scale(0.14f, 0.08f, length);
    }

    // ---- the dodge ----

    @Override
    public Coach coach(int t, Actor me) {
        Act act = act(t);
        if (!act.kind.equals("job") || !act.set || t >= failAt(act) || finished(act)) return super.coach(t, me);
        Coach want = jobCoach(act, t, me);
        if (around == null) around = new Dodger(this::avoid, lead());
        Coach safe = around.coach(t, me, fence(t));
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
        // Walking or stopping short: hop if either would be caught
        boolean jump = me.air <= 0.001f
                && (meets(t, me, x, z, false, 3) || meets(t, me, me.pos.x, me.pos.z, false, 3));
        boolean sneak = meets(t, me, x, z, true, 4);
        if (jump) jumpedAt.put(me.id, t);
        if (sneak) {
            plan = new Coach(null, null, false, true, false, "Sneak!", plan.look(), plan.strike());
        }
        return new Coach(plan.x(), plan.z(), jump, sneak, plan.sprint(), jump ? "Jump!" : plan.tip(), plan.look(),
                plan.strike());
    }

    /** What to keep out of the way of while working: everything but the blast, which only the lesson stops. */
    private List<Hit> avoid(int t) {
        List<Hit> out = new ArrayList<>(at(t));
        out.removeIf(hit -> hit instanceof Hit.Circle c && c.radius() > YARD || meet(hit));
        return out;
    }

    /** Height of the feet on each tick of a jump, from the tick it starts. */
    private static final float[] ARC = {0.42f, 0.753f, 1.001f, 1.166f, 1.249f, 1.252f, 1.176f, 1.024f, 0.796f,
            0.495f, 0.121f};

    private static float rise(int sinceJump) {
        return sinceJump >= 0 && sinceJump < ARC.length ? ARC[sinceJump] : 0;
    }

    /** Whether walking to a spot and staying there is untouched, jumping when this coach would. */
    private boolean clear(int t, Actor me, float toX, float toZ) {
        Actor probe = new Actor(me.id);
        float x = me.pos.x, z = me.pos.z;
        List<Hit> before = avoid(t - 1);
        int jumped = me.air > 0.001f ? jumpedAt.getOrDefault(me.id, -99) : -99;
        for (int k = 0; k < 24; k++) {
            float nx = x, nz = z;
            float dx = toX - x, dz = toZ - z;
            float away = (float) Math.hypot(dx, dz);
            if (away > 1e-4f && rise(t + k - jumped) == 0) {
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
            List<Hit> hits = avoid(t + k);
            Hit[] earlier = HitMath.pair(hits, before);
            for (int i = 0; i < hits.size(); i++) {
                Hit hit = hits.get(i);
                if (bottom(hit) >= 1.5f) continue;
                probe.pos.set(x, 0, z);
                probe.air = rise(t + k - jumped);
                if (HitMath.touches(hit, earlier[i], probe, List.of())) return false;
            }
            before = hits;
        }
        return true;
    }

    /** Whether something to jump (or to sneak under) is about to arrive on the way. */
    private boolean meets(int t, Actor me, float toX, float toZ, boolean high, int soon) {
        Actor probe = new Actor(me.id);
        float x = me.pos.x, z = me.pos.z;
        List<Hit> before = avoid(t - 1);
        for (int k = 0; k < soon; k++) {
            float dx = toX - x, dz = toZ - z;
            float away = (float) Math.hypot(dx, dz);
            if (away > 1e-4f) {
                float step = Math.min(Sim.SPRINT, away) / away;
                x += dx * step;
                z += dz * step;
            }
            List<Hit> hits = avoid(t + k);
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

    /** Walk up to a spot you can punch from, on the yard's side of it, and punch. */
    protected static Coach punch(Actor me, float x, float z, String id, String tip) {
        float length = (float) Math.hypot(x, z);
        float back = length < 0.5f ? 0 : 2f / length;
        Coach go = Coach.run(x - x * back, z - z * back, tip).lookingAt(x, z);
        return me.distanceXZ(x, z) <= 3.4f ? go.striking(id) : go;
    }
}
