package com.blockforge.chaoscraft.modes.corruption.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.corruption.attacks.display.Nimble;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.IntFunction;

/**
 * An infected creature with moves of its own and one weakness. It stalks into place and strikes, and every
 * so often stops to fester: do its job in time and it reels, wide open; fail and the whole yard goes up.
 * Every zone is drawn on the floor in blocks first: magenta, get off it; lime, jump it; cyan, duck under it.
 */
abstract class Strain extends ZoneScript {
    protected static final float YARD = 11.5f;
    /** Heights of hits: one that must be left, one that can be hopped, one that can be ducked. */
    protected static final float FULL = 2.4f, LOW = 0.4f, HEAD = 1.55f, TOP = 3f;
    /** Seconds into the blast animation the yard goes up. */
    private static final float BLAST_AT = 1.0f;
    private static final int TRAVEL = 20;

    /** A move: its animation, when in it something can first hurt, and how long it lasts. */
    protected record Move(String name, float first, float seconds) {}

    /** One move: it walks from {@code start}, commits at {@code commit} and animates from {@code go}. */
    protected static final class Act {
        final String kind;
        final int start, commit, go, end;
        private boolean started, set;
        private float from;
        /** The heading it committed to. */
        float yaw;
        /** Where it walks to, the spot it aimed at and where it stood when it committed. */
        final Vector3f at = new Vector3f(), aim = new Vector3f(), origin = new Vector3f();

        private Act(String kind, int start, int commit, int go, int end) {
            this.kind = kind;
            this.start = start;
            this.commit = commit;
            this.go = go;
            this.end = end;
        }
    }

    private record Timed(int from, int until, Hit hit, Act owner) {}
    private record Mark(Hit hit, int from, int until, Act owner) {}

    private final List<Act> acts = new ArrayList<>();
    private final List<Timed> timeline = new ArrayList<>();
    private final List<Mark> marks = new ArrayList<>();
    protected final Vector3f pos = new Vector3f(0, 0, 6);
    protected float yaw = (float) Math.PI, size = 1, speed = 1;
    /** How far off the floor the model is this tick. */
    protected float lift;
    /** The tick being played. */
    protected int now;
    private Act current, begun;
    private String animation = "spawn", own;
    private int since, ownSince, doneAt = -1, window;
    private final Nimble nimble = new Nimble();
    private Bone border;
    private final Bone[][] hoops = new Bone[3][], strips = new Bone[3][], arcs = new Bone[3][];
    private final Bone[][] tiles = new Bone[3][];

    // ---- what a creature says about itself ----

    protected abstract List<Move> moves();

    /** Seconds allowed for the job at normal speed. */
    protected abstract float jobSeconds();

    /** Words put up when the job starts. */
    protected abstract String task();

    /** Builds its own blocks. */
    protected abstract void dress();

    /** A move has just been committed to: plan what it will hurt. */
    protected abstract void plot(Act act);

    /** Sounds and particles of a move, and anything it does besides hurting. {@code u} is seconds in. */
    protected abstract void perform(Act act, int t, float u, Frame f);

    /** Sets the job up, the tick it starts. */
    protected abstract void begin(Act act, Frame f);

    /** One tick of the job while it is not done. */
    protected abstract void work(Act act, int t, Frame f);

    protected abstract boolean done();

    protected abstract Coach jobCoach(Act act, int t, Actor me);

    /** Poses its blocks, every tick. {@code job} is true while its job is being done. */
    protected abstract void pose(Act act, int t, boolean job, Frame f);

    protected void struck(String id, Actor by) {}

    /** The job has just been finished: reward whoever did it. */
    protected void beaten(Act act, Frame f) {}

    /** Where to stand to make a move; by default a few blocks off you, on the side of the middle. */
    protected Vector3f spot(Act act) {
        return act.kind.equals("job") ? new Vector3f() : beside(5);
    }

    /** Who it aims its moves at. */
    protected Actor prey() {
        return stage.target;
    }

    /** True for a zone the job has to walk right up to, such as a shot to be punched where it lands. */
    protected boolean meet(Hit hit) {
        return false;
    }

    // ---- the running order ----

    @Override
    protected final void build() {
        // Jump and sneak heights are fixed, so it only grows a little
        size = Math.max(0.9f, Math.min(1.1f, stage.size()));
        speed = stage.speed();
        window = Math.max(stage.warn() + 80, Math.round(jobSeconds() * 20 / speed) + 40);
        List<Move> order = new ArrayList<>(moves());
        Collections.shuffle(order, stage.random);
        int count = Math.round(stage.option("attacks"));
        add("spawn", 0, 0, 2.4f);
        int next = 0;
        for (int i = 0; i < count; i++) {
            // Its job comes second, then after every three moves
            if (i == 1 || i > 1 && (i - 1) % 4 == 0) add("job", TRAVEL, 0, (window + 36) * speed / 20f);
            else {
                Move move = order.get(next++ % order.size());
                add(move.name(), TRAVEL, move.first(), move.seconds());
            }
        }
        add("death", 0, 0, 2.4f);
        pools();
        border = bone();
        Glitch.border(border, Fence.circle(0, 0, YARD));
        boundary(border);
        dress();
    }

    private void add(String kind, int travel, float firstHit, float seconds) {
        int start = duration();
        int commit = start + travel;
        // The wait after committing always covers the warning
        int wait = firstHit > 0 ? Math.max(6, stage.warn() + 2 - ticks(firstHit)) : 0;
        acts.add(new Act(kind, start, commit, commit + wait, commit + wait + ticks(seconds)));
    }

    private void pools() {
        String[] solid = {"magenta_concrete", "lime_concrete", "cyan_concrete"};
        String[] glass = {"magenta_stained_glass", "lime_stained_glass", "cyan_stained_glass"};
        int[] rounds = {6, 3, 2}, lines = {10, 4, 2}, bends = {30, 30, 14}, squares = {18, 4, 4};
        for (int c = 0; c < 3; c++) {
            hoops[c] = new Bone[rounds[c]];
            for (int i = 0; i < rounds[c]; i++) {
                hoops[c][i] = bone();
                Glitch.hoop(hoops[c][i], solid[c], 1, 12, 0.1f, 0.08f);
            }
            strips[c] = new Bone[lines[c]];
            for (int i = 0; i < lines[c]; i++) {
                strips[c][i] = bone();
                for (int side = -1; side <= 1; side += 2) {
                    strips[c][i].add(Glitch.box(solid[c], side * 0.5f, 0.08f, 0.5f, 0.07f, 0.08f, 1));
                }
            }
            arcs[c] = new Bone[bends[c]];
            for (int i = 0; i < bends[c]; i++) {
                arcs[c][i] = bone();
                arcs[c][i].add(Glitch.box(solid[c], 0, 0.09f, 0, 1, 0.1f, 0.16f));
            }
            tiles[c] = new Bone[squares[c]];
            for (int i = 0; i < squares[c]; i++) {
                tiles[c][i] = bone();
                tiles[c][i].add(Glitch.box(glass[c], 0, 0.04f, 0, 1, 0.05f, 1));
            }
        }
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

    @Override
    public Fence fence(int t) {
        return act(t).kind.equals("death") ? null : Fence.circle(0, 0, YARD);
    }

    @Override
    protected int warningColour() {
        return Glitch.PURPLE;
    }

    // ---- timing ----

    /** Ticks a moment of an animation takes at the current speed. */
    protected final int ticks(float seconds) {
        return Math.max(1, Math.round(seconds * 20 / speed));
    }

    /** The tick a moment of a move's animation happens. */
    protected final int when(Act act, float seconds) {
        return act.go + Math.round(seconds * 20 / speed);
    }

    /** Seconds into a move's animation, as the model counts them. */
    protected final float seconds(Act act, int t) {
        return (t - act.go) * speed / 20f;
    }

    /** True on the one tick an animation moment happens. */
    protected final boolean moment(Act act, int t, float at) {
        return t == when(act, at);
    }

    /** True from the moment this move's job is finished. */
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

    /** During the job, plays an animation of its own from a tick on; null goes back to charging up. */
    protected final void animate(String name, int from) {
        own = name;
        ownSince = from;
    }

    // ---- what hurts ----

    /** These zones hurt from tick {@code from} for {@code length} ticks. */
    protected final void plan(int from, int length, Hit... hits) {
        for (Hit hit : hits) timeline.add(new Timed(from, from + length, hit, current));
        replan();
    }

    /** Draws a zone on the floor between two ticks without it hurting. */
    protected final void mark(int from, int until, Hit... hits) {
        for (Hit hit : hits) marks.add(new Mark(hit, from, until, current));
    }

    /** Takes one zone back out, hurting and drawn. */
    protected final void cancel(Hit hit) {
        timeline.removeIf(z -> z.hit() == hit);
        marks.removeIf(m -> m.hit() == hit);
        replan();
    }

    /** Hurts between two moments of a move's animation, and is drawn from now until then. */
    protected final void strike(Act act, float from, float to, Hit... hits) {
        later(act, from, to, -1, hits);
    }

    /** As {@link #strike}, but only drawn from a later moment of the animation. */
    protected final void later(Act act, float from, float to, float shown, Hit... hits) {
        int first = when(act, from), last = Math.max(first + 2, when(act, to));
        plan(first, last - first, hits);
        mark(shown < 0 ? act.commit : when(act, shown), last, hits);
    }

    /** A low ring rolling from one radius to another, to be jumped. {@code pace} is blocks a second. */
    protected final void roll(Act act, float from, float x, float z, float start, float end, float pace) {
        roll(when(act, from), x, z, start, end, pace);
        mark(act.commit, when(act, from), new Hit.Ring(x, z, start, 0.45f, 0, LOW));
    }

    protected final void roll(int first, float x, float z, float start, float end, float pace) {
        float step = pace * speed / 20;
        float way = Math.signum(end - start);
        int count = (int) (Math.abs(end - start) / step) + 1;
        for (int i = 0; i < count; i++) {
            plan(first + i, 1, new Hit.Ring(x, z, start + way * step * i, 0.45f, 0, LOW));
        }
    }

    /** A zone that moves: {@code at} is asked for its place from 0 to 1, between two moments. */
    protected final void sweep(Act act, float from, float to, IntFunctionOfShare at) {
        int first = when(act, from), length = Math.max(3, when(act, to) - first);
        for (int i = 0; i < length; i++) plan(first + i, 1, at.hit((i + 0.5f) / length));
        mark(act.commit, first, at.hit(0), at.hit(1));
    }

    protected interface IntFunctionOfShare {
        Hit hit(float share);
    }

    @Override
    protected final List<Hit> danger(int t) {
        List<Hit> out = new ArrayList<>();
        for (Timed zone : timeline) {
            if (t >= zone.from() && t < zone.until()) out.add(zone.hit());
        }
        return out;
    }

    // ---- what it does ----

    @Override
    protected final void show(int t, Frame f) {
        now = t;
        Act act = act(t);
        current = act;
        if (!act.started) {
            act.started = true;
            act.origin.set(pos);
            act.at.set(spot(act));
        }
        if (!act.set && t >= act.commit) {
            act.set = true;
            act.from = yaw;
            Vector3f to = prey().pos;
            act.yaw = pos.distanceSquared(to.x, 0, to.z) < 0.04f ? yaw : heading(pos, to);
            act.aim.set(to.x, 0, to.z);
            act.origin.set(pos);
            if (!act.kind.equals("spawn") && !act.kind.equals("death") && !act.kind.equals("job")) plot(act);
        }
        switch (act.kind) {
            case "spawn" -> {
                face(stage.target.pos, 9);
                play("spawn", act.go);
                if (moment(act, t, 0.2f)) f.sound("block.sculk_catalyst.bloom", pos.x, 2, pos.z, 3f, 0.6f);
                if (t % 3 == 0 && t < when(act, 1.5f)) Glitch.burst(f, pos.x, 1, pos.z, 1.6f);
                if (moment(act, t, 1.5f)) f.sound("entity.warden.emerge", pos.x, 1, pos.z, 2f, 1.2f);
            }
            case "death" -> {
                play("death", act.go);
                if (t == act.go) f.sound("entity.wither.death", pos.x, 3, pos.z, 1.2f, 1.1f);
                if (moment(act, t, 1.4f)) Glitch.boom(f, pos.x, 1, pos.z);
                if (t % 4 == 0) Glitch.burst(f, pos.x, 1, pos.z, 1.6f);
            }
            default -> {
                if (t < act.commit) walk(act, t, f);
                else if (t < act.go) {
                    turn(act, t);
                    if (t == act.commit) f.sound("block.respawn_anchor.charge", pos.x, 2, pos.z, 2f, 0.6f);
                    if (!animation.equals("idle")) play("idle", t);
                } else if (act.kind.equals("job")) job(act, t, f);
                else {
                    yaw = act.yaw;
                    play(act.kind, act.go);
                    perform(act, t, seconds(act, t), f);
                }
            }
        }
        boolean job = act.kind.equals("job") && act.set && t >= act.go && t < failAt(act) && !finished(act);
        if (fence(t) == null) f.bone(border).hide();
        else Glitch.pose(f, border).at(0, -1.6f * (1 - smooth(t / 10f)), 0);
        pose(act, t, job, f);
        telegraph(t, f);
        f.figure = new Frame.Figure(pos.x, lift, pos.z, yaw, animation, since, speed, size);
    }

    private void walk(Act act, int t, Frame f) {
        float away = (float) Math.hypot(act.at.x - pos.x, act.at.z - pos.z);
        if (away < 0.05f) {
            face(stage.target.pos, 10);
            if (!animation.equals("idle")) play("idle", t);
            return;
        }
        face(act.at, 30);
        float step = away / Math.max(1, act.commit - t);
        pos.x += (act.at.x - pos.x) / away * step;
        pos.z += (act.at.z - pos.z) / away * step;
        if (!animation.equals("walk")) play("walk", t);
        if (t % 8 == 0) f.sound("entity.ravager.step", pos.x, 0, pos.z, 1.4f, 0.7f);
    }

    private void turn(Act act, int t) {
        float k = smooth((t + 1 - act.commit) / (float) Math.max(1, act.go - act.commit));
        yaw = wrap(act.from + wrap(act.yaw - act.from) * k);
    }

    private void job(Act act, int t, Frame f) {
        int fail = failAt(act);
        if (begun != act) {
            begun = act;
            own = null;
            plan(fail, 6, new Hit.Circle(0, 0, YARD + 2, -1, 30));
            begin(act, f);
            f.notice(task(), 0xFFD84A);
            f.sound("block.respawn_anchor.charge", pos.x, 3, pos.z, 3f, 0.6f);
        }
        face(stage.target.pos, 5);
        if (finished(act)) {
            play("stunned", doneAt);
            if (t % 6 == 0) f.particle("CRIT", pos.x, 3, pos.z, 8, 1.2f);
            return;
        }
        if (t < fail) {
            work(act, t, f);
            if (done()) {
                doneAt = t;
                timeline.removeIf(z -> z.owner() == act);
                marks.removeIf(m -> m.owner() == act);
                replan();
                f.notice("It's reeling: hit it now!", 0x60FF80);
                f.sound("block.beacon.deactivate", pos.x, 3, pos.z, 3f, 1.4f);
                f.sound("entity.player.levelup", pos.x, 3, pos.z, 2f, 0.7f);
                beaten(act, f);
                return;
            }
            countdown(act, t, f);
        }
        int tell = ticks(BLAST_AT);
        if (t < fail - tell) {
            if (own != null && t >= ownSince) play(own, ownSince);
            else play("channel", act.go);
            if (t % 20 == 0) f.sound("block.note_block.bass", pos.x, 3, pos.z, 3f, 0.5f + urgency(act, t));
        } else if (t < fail + ticks(0.5f)) {
            play("blast", fail - tell);
            if (t == fail - tell) f.sound("entity.warden.sonic_charge", pos.x, 3, pos.z, 3f, 0.7f);
            if (t == fail) {
                f.sound("entity.generic.explode", pos.x, 2, pos.z, 4f, 0.5f);
                f.particle("EXPLOSION_EMITTER", pos.x, 2, pos.z, 1, 0);
                for (int i = 0; i < 24; i++) {
                    double a = Math.PI * 2 * i / 24;
                    f.particle("SCULK_SOUL", sin(a) * 7, 0.6f, cos(a) * 7, 6, 1);
                }
                // The outburst festers: one stack more on top of the hit's own
                f.affect("infection", 1, 0, 0, YARD + 1);
            }
        } else if (!animation.equals("idle")) play("idle", t);
    }

    /** A ring of sparks closing in, and a tick that quickens. */
    private void countdown(Act act, int t, Frame f) {
        int left = failAt(act) - t;
        if (t % 5 == 0) {
            float radius = lerp(YARD, 2f, urgency(act, t));
            int dots = Math.min(50, Math.max(12, Math.round(radius * 4)));
            for (int i = 0; i < dots; i++) {
                double a = Math.PI * 2 * i / dots;
                f.dust(0xFF20D0, sin(a) * radius, 0.15f, cos(a) * radius, 1, 0, 1.1f);
            }
        }
        if (left <= 100 && left % (left <= 40 ? 5 : 20) == 0) {
            f.sound("block.note_block.hat", 0, 1, 0, 3f, 1.1f + (100 - left) / 120f);
        }
    }

    @Override
    public final void onStrike(String id, Actor by) {
        Act act = act(now);
        if (act.kind.equals("job") && act.set && now >= act.go && now < failAt(act) && !finished(act)) {
            current = act;
            struck(id, by);
        }
    }

    // ---- the dodge ----

    @Override
    public Coach coach(int t, Actor me) {
        Act act = act(t);
        if (!act.kind.equals("job") || !act.set || t >= failAt(act)) return super.coach(t, me);
        Coach want = t < act.go || finished(act) ? Coach.NONE : jobCoach(act, t, me);
        IntFunction<List<Hit>> avoid = k -> {
            List<Hit> out = new ArrayList<>(at(k));
            out.removeIf(hit -> hit instanceof Hit.Circle c && c.radius() > YARD || meet(hit));
            return out;
        };
        Coach go = nimble.advise(t, me, avoid, fence(t), want);
        return want.jump() && !go.sneak() ? go.andJump() : go;
    }

    // ---- drawing the zones ----

    private void telegraph(int t, Frame f) {
        for (Bone[][] pool : new Bone[][][]{hoops, strips, arcs, tiles}) {
            for (Bone[] set : pool) for (Bone b : set) f.bone(b).hide();
        }
        marks.removeIf(m -> t >= m.until());
        List<Hit> drawn = new ArrayList<>(at(t));
        for (Mark m : marks) {
            if (t >= m.from() && !drawn.contains(m.hit())) drawn.add(m.hit());
        }
        int[] round = new int[3], line = new int[3], bend = new int[3], square = new int[3];
        for (Hit hit : drawn) {
            switch (hit) {
                case Hit.Circle c -> {
                    int k = colour(c.yMin(), c.yMax());
                    if (c.radius() > 0.1f && c.radius() <= YARD && round[k] < hoops[k].length) {
                        Glitch.pose(f, hoops[k][round[k]++]).at(c.x(), 0, c.z()).rotY(t * 0.03)
                                .scale(c.radius(), 1, c.radius());
                    }
                }
                case Hit.Lane l -> {
                    int k = colour(l.yMin(), l.yMax());
                    if (line[k] < strips[k].length) {
                        float length = (float) Math.hypot(l.x2() - l.x1(), l.z2() - l.z1());
                        Glitch.pose(f, strips[k][line[k]++]).at(l.x1(), 0, l.z1())
                                .rotY(Math.atan2(l.x2() - l.x1(), l.z2() - l.z1())).scale(l.width(), 1, length);
                    }
                }
                case Hit.Rect r -> {
                    int k = colour(r.yMin(), r.yMax());
                    if (square[k] < tiles[k].length) {
                        Glitch.pose(f, tiles[k][square[k]++]).at(r.x(), 0, r.z()).rotY(r.yaw())
                                .scale(r.halfX() * 1.9f, 1, r.halfZ() * 1.9f);
                    }
                }
                case Hit.Sector s -> {
                    int k = colour(s.yMin(), s.yMax());
                    if (s.rMin() > 1) arc(f, k, bend, s.x(), s.z(), s.rMin(), s.from(), s.to());
                    arc(f, k, bend, s.x(), s.z(), s.rMax(), s.from(), s.to());
                    if (s.to() - s.from() < 6) {
                        spoke(f, k, bend, s, s.from());
                        spoke(f, k, bend, s, s.to());
                    }
                }
                case Hit.Ring r -> arc(f, colour(r.yMin(), r.yMax()), bend, r.x(), r.z(), r.radius(), 0,
                        (float) (Math.PI * 2));
                default -> {
                }
            }
        }
    }

    private static int colour(float low, float high) {
        return high <= 0.9f ? 1 : low >= 1.5f ? 2 : 0;
    }

    private void arc(Frame f, int k, int[] used, float x, float z, float radius, float from, float to) {
        if (used[k] >= arcs[k].length || radius < 0.3f) return;
        float length = Math.abs(to - from) * radius;
        int most = Math.min(16, arcs[k].length - used[k]);
        int pieces = Math.max(1, Math.min(most, (int) Math.ceil(length / 1.3f)));
        for (int i = 0; i < pieces; i++) {
            float a = from + (to - from) * (i + 0.5f) / pieces;
            Glitch.pose(f, arcs[k][used[k]++]).at(x + sin(a) * radius, 0, z + cos(a) * radius).rotY(a)
                    .scale(length / pieces * 0.8f, 1, 1);
        }
    }

    private void spoke(Frame f, int k, int[] used, Hit.Sector s, float a) {
        if (used[k] >= arcs[k].length) return;
        float middle = (s.rMin() + s.rMax()) / 2;
        Glitch.pose(f, arcs[k][used[k]++]).at(s.x() + sin(a) * middle, 0, s.z() + cos(a) * middle)
                .rotY(a - Math.PI / 2).scale(s.rMax() - s.rMin(), 1, 1);
    }

    // ---- shapes, places and the status ----

    protected final void play(String name, int from) {
        animation = name;
        since = from;
    }

    protected static float heading(Vector3f from, Vector3f to) {
        return (float) Math.atan2(to.x - from.x, to.z - from.z);
    }

    /** The point so far from another along a heading. */
    protected static Vector3f ahead(Vector3f from, float heading, float distance) {
        return new Vector3f(from.x + sin(heading) * distance, 0, from.z + cos(heading) * distance);
    }

    /** A spot given in blocks to the creature's own right and front when it faces {@code facing}. */
    protected static Vector3f local(Vector3f from, float facing, float right, float forward) {
        return new Vector3f(from.x + sin(facing) * forward - cos(facing) * right, 0,
                from.z + cos(facing) * forward + sin(facing) * right);
    }

    /** A spot pulled in until it is no further than {@code most} from the middle. */
    protected static Vector3f inside(Vector3f spot, float most) {
        float out = (float) Math.hypot(spot.x, spot.z);
        if (out > most) spot.mul(most / out);
        return spot;
    }

    protected final Vector3f beside(float range) {
        Vector3f target = stage.target.pos;
        Vector3f way = new Vector3f(-target.x, 0, -target.z);
        if (way.lengthSquared() < 1) way.set(pos.x - target.x, 0, pos.z - target.z);
        if (way.lengthSquared() < 0.1f) way.set(0, 0, 1);
        way.normalize().mul(range);
        return inside(new Vector3f(target.x + way.x, 0, target.z + way.z), 8.5f);
    }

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

    /** A straight strip from a spot along a heading. */
    protected static Hit.Lane strip(Vector3f from, float heading, float start, float end, float width) {
        Vector3f a = ahead(from, heading, start), b = ahead(from, heading, end);
        return new Hit.Lane(a.x, a.z, b.x, b.z, width, 0, FULL);
    }

    protected static Hit.Circle circle(Vector3f at, float radius) {
        return new Hit.Circle(at.x, at.z, radius, 0, FULL);
    }

    /** Particles round a circle on the floor. */
    protected static void puff(Frame f, String particle, float x, float z, float radius, int points) {
        for (int i = 0; i < points; i++) {
            double a = Math.PI * 2 * i / points;
            f.particle(particle, x + sin(a) * radius, 0.3f, z + cos(a) * radius, 3, 0.2f);
        }
    }

    /** The player carrying the most infection; the target while nobody carries any. */
    protected final Actor heaviest() {
        Actor best = stage.target;
        int most = stage.stacks(best);
        for (Actor actor : stage.actors) {
            int stacks = stage.stacks(actor);
            if (stacks > most) {
                most = stacks;
                best = actor;
            }
        }
        return best;
    }

    /** One stack more on whoever is at this spot. */
    protected static void infect(Frame f, Actor actor) {
        f.affect("infection", 1, actor.pos.x, actor.pos.z, 0.5f);
    }
}
