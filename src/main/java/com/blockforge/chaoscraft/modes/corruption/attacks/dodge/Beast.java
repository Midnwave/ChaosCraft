package com.blockforge.chaoscraft.modes.corruption.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * The shared body of this mode's bosses: it walks up, turns to face, winds up where it stands and
 * strikes where the animation shows it. Every zone is drawn on the floor in blocks first: magenta,
 * get off it; lime, jump it; cyan, duck under it.
 */
abstract class Beast extends Planned {
    protected static final float YARD = 11;

    /**
     * One kind of attack. impact and length are the animation's, in ticks at normal speed; after is
     * how many more real ticks it needs for whatever it left behind.
     */
    protected record Blow(String animation, int impact, int length, float stop, int after) {}

    private record Turn(int kind, int begin, int lock, int go, int end) {}
    private record Mark(Hit hit, int from, int until) {}

    protected final Vector3f pos = new Vector3f(0, 0, 5);
    protected float yaw = (float) Math.PI;
    /** How much the size knob scales the model and everything it does. */
    protected float grow = 1;
    /** How far the model is off its usual height this tick: a leap, or under the floor. */
    protected float lift;
    private final List<Turn> turns = new ArrayList<>();
    private final List<Mark> marks = new ArrayList<>();
    private String animation = "idle";
    private int since, clock, over;
    private Blow[] blows;
    private Bone[] rounds, strips;
    private final Bone[][] arcs = new Bone[3][];

    protected abstract Blow[] blows();

    /** The size the model is shown at. */
    protected abstract float modelScale();

    /** Its own blocks. */
    protected abstract void dress();

    /** It has turned on you: aim and plan. {@code hit} is the tick the animation lands. */
    protected abstract void aim(int kind, int hit, Frame f);

    /** Every tick of an attack; {@code into} counts from the start of the animation, negative before. */
    protected void act(int kind, int into, int t, Frame f) {}

    /** Every tick, for blocks that outlive a single attack. */
    protected void linger(int t, Frame f) {}

    protected float hover() { return 0; }

    protected String entrance() { return "idle"; }

    protected String gait() { return "walk"; }

    @Override
    protected final void build() {
        grow = Math.max(0.85f, Math.min(1.2f, stage.size()));
        blows = blows();
        int count = Math.round(stage.option("attacks"));
        List<Integer> order = new ArrayList<>();
        for (int i = 0; i < blows.length; i++) order.add(i);
        Collections.shuffle(order, stage.random);
        while (order.size() < count) {
            int kind = stage.random.nextInt(blows.length);
            if (kind != order.getLast()) order.add(kind);
        }
        int at = ticks(56);
        for (int kind : order.subList(0, count)) {
            Blow blow = blows[kind];
            int lock = at + ticks(26);
            int go = lock + Math.max(0, stage.warn() - ticks(blow.impact()));
            int end = go + ticks(Math.max(blow.length(), blow.impact() + 6)) + blow.after() + 1;
            turns.add(new Turn(kind, at, lock, go, end));
            at = end;
        }
        over = at;
        rounds = new Bone[7];
        for (int i = 0; i < rounds.length; i++) {
            rounds[i] = bone();
            Glitch.hoop(rounds[i], "magenta_concrete", 1, 14, 0.1f, 0.08f);
        }
        strips = new Bone[10];
        for (int i = 0; i < strips.length; i++) {
            strips[i] = bone();
            for (int side = -1; side <= 1; side += 2) {
                strips[i].add(Glitch.box("magenta_concrete", side * 0.5f, 0.08f, 0.5f, 0.07f, 0.08f, 1));
            }
        }
        String[] colours = {"magenta_concrete", "lime_concrete", "cyan_concrete"};
        for (int c = 0; c < 3; c++) {
            arcs[c] = new Bone[40];
            for (int i = 0; i < arcs[c].length; i++) {
                arcs[c][i] = bone();
                arcs[c][i].add(Glitch.box(colours[c], 0, 0.09f, 0, 1, 0.1f, 0.16f));
            }
        }
        dress();
        yard(Fence.circle(0, 0, YARD));
    }

    @Override
    public Fence fence(int t) {
        return t >= over ? null : yard;
    }

    @Override
    public int duration() {
        return over + ticks(60);
    }

    // ---- What a boss strikes with ----

    /** A length at the model's scale: blocks at scale 1 turned into blocks on the floor. */
    protected final float m(float atScaleOne) {
        return atScaleOne * modelScale() * grow;
    }

    /** A spot so many blocks to its own right and in front of it. */
    protected final Vector3f spot(float right, float forward) {
        return new Vector3f(pos.x - right * cos(yaw) + forward * sin(yaw), 0,
                pos.z + right * sin(yaw) + forward * cos(yaw));
    }

    /** A circle around a spot in front of it. */
    protected final Hit.Circle stomp(float right, float forward, float radius) {
        Vector3f at = spot(right, forward);
        return new Hit.Circle(at.x, at.z, radius, 0, 3);
    }

    /** A slice in front of it, from so many degrees on its right to so many on its left. */
    protected final Hit.Sector slice(float near, float far, float right, float left, float low, float high) {
        return new Hit.Sector(pos.x, pos.z, near, far, yaw - (float) Math.toRadians(right),
                yaw + (float) Math.toRadians(left), low, high);
    }

    /** A straight line from it, turned so many degrees off its facing (positive is to its left). */
    protected final Hit.Lane line(float degrees, float length, float width, float low, float high) {
        float a = yaw + (float) Math.toRadians(degrees);
        return new Hit.Lane(pos.x, pos.z, pos.x + sin(a) * length, pos.z + cos(a) * length, width, low, high);
    }

    /** Hurts from tick {@code at} for a few ticks, and is drawn on the floor from now until then. */
    protected final void strike(int at, int length, Hit... hits) {
        plan(at, length, hits);
        for (Hit hit : hits) marks.add(new Mark(hit, clock, at + length));
    }

    /** Drawn on the floor until then, without hurting: the path of something on its way. */
    protected final void draw(int until, Hit... hits) {
        for (Hit hit : hits) marks.add(new Mark(hit, clock, until));
    }

    /** A spot kept inside the yard, a little in from the edge. */
    protected static Vector3f inside(float x, float z, float most) {
        float out = (float) Math.hypot(x, z);
        float k = out > most ? most / out : 1;
        return new Vector3f(x * k, 0, z * k);
    }

    /** A ring rolling outward from a spot, to be jumped. */
    protected final void shockwave(int from, float x, float z, float start, float reach, float speed) {
        float pace = speed * stage.speed();
        for (int i = 0; start + i * pace <= reach; i++) {
            plan(from + i, 1, new Hit.Ring(x, z, start + i * pace, 0.45f, 0, 0.55f));
        }
    }

    /** The crack and boom where something lands. */
    protected final void impact(Frame f, float x, float z) {
        Glitch.boom(f, x, 0.4f, z);
        f.particle("LARGE_SMOKE", x, 0.3f, z, 16, 1.2f);
    }

    // ---- Walking and timing ----

    /** The tick being painted. */
    protected final int now() {
        return clock;
    }

    protected final String animation() {
        return animation;
    }

    protected final void play(String name, int from) {
        animation = name;
        since = from;
    }

    protected final void face(float x, float z, float degrees) {
        float wanted = (float) Math.atan2(x - pos.x, z - pos.z);
        float most = (float) Math.toRadians(degrees);
        yaw = wrap(yaw + Math.max(-most, Math.min(most, wrap(wanted - yaw))));
    }

    private void walk(Blow blow, int t, Frame f) {
        Vector3f target = stage.target.pos;
        face(target.x, target.z, 14);
        float away = stage.target.distanceXZ(pos.x, pos.z) - blow.stop() * modelScale() * grow;
        if (away > 0.05f) {
            float step = Math.min(stage.option("walk-speed") * stage.speed(), away);
            pos.x += sin(yaw) * step;
            pos.z += cos(yaw) * step;
            float out = (float) Math.hypot(pos.x, pos.z);
            if (out > YARD - 3) pos.mul((YARD - 3) / out);
            if (!animation.equals(gait())) play(gait(), t);
            if (t % 9 == 0) f.sound("entity.warden.step", pos.x, 0, pos.z, 1.5f, 0.8f);
        } else if (!animation.equals("idle")) {
            play("idle", t);
        }
    }

    @Override
    protected final void paint(int t, Frame f) {
        clock = t;
        float speed = stage.speed();
        Turn turn = null;
        for (Turn each : turns) {
            if (t >= each.begin() && t < each.end()) turn = each;
        }
        float y = hover();
        if (t < turns.getFirst().begin()) {
            if (t == 0) play(entrance(), 0);
            face(stage.target.pos.x, stage.target.pos.z, 9);
            float rise = smooth(t / (float) ticks(34));
            y -= (1 - rise) * 3;
            if (t % 3 == 0) Glitch.burst(f, pos.x, 0.4f, pos.z, 1.6f);
            if (t == 4) f.sound("entity.warden.emerge", pos.x, 1, pos.z, 2f, 0.7f);
            if (t == ticks(40)) f.sound("entity.wither.spawn", pos.x, 2, pos.z, 0.7f, 1.4f);
        } else if (turn != null) {
            Blow blow = blows[turn.kind()];
            if (t < turn.lock()) {
                walk(blow, t, f);
            } else {
                if (t == turn.lock()) {
                    face(stage.target.pos.x, stage.target.pos.z, 180);
                    if (turn.go() > t) play("idle", t);
                    f.sound("block.respawn_anchor.charge", pos.x, 2, pos.z, 2f, 0.6f);
                    aim(turn.kind(), turn.go() + ticks(blow.impact()), f);
                }
                if (t == turn.go()) play(blow.animation(), t);
                if (t > turn.go() + ticks(blow.length()) && animation.equals(blow.animation())) play("idle", t);
            }
            if (t >= turn.lock()) act(turn.kind(), t - turn.go(), t, f);
        } else {
            if (t == over) {
                play("death", t);
                f.sound("entity.wither.death", pos.x, 2, pos.z, 1f, 0.8f);
            }
            if (t % 4 == 0) Glitch.burst(f, pos.x, 1, pos.z, 1.4f);
        }
        linger(t, f);
        telegraph(t, f);
        f.figure = new Frame.Figure(pos.x, y + lift, pos.z, yaw, animation, since, speed, modelScale() * grow);
    }

    // ---- Drawing the zones ----

    private void telegraph(int t, Frame f) {
        for (Bone b : rounds) f.bone(b).hide();
        for (Bone b : strips) f.bone(b).hide();
        for (Bone[] set : arcs) for (Bone b : set) f.bone(b).hide();
        marks.removeIf(mark -> t >= mark.until());
        List<Hit> drawn = new ArrayList<>();
        // The ring that hurts now comes first, so the other outlines can never leave it without blocks
        for (Hit hit : at(t)) {
            if (hit instanceof Hit.Ring) drawn.add(hit);
        }
        for (Mark mark : marks) {
            if (t >= mark.from() && !drawn.contains(mark.hit())) drawn.add(mark.hit());
        }
        for (Hit hit : at(t + 6)) {
            if (hit instanceof Hit.Ring) drawn.add(hit);
        }
        int[] used = new int[3];
        int round = 0, strip = 0;
        for (Hit hit : drawn) {
            switch (hit) {
                case Hit.Circle c -> {
                    if (round < rounds.length && c.radius() > 0.1f) {
                        Glitch.pose(f, rounds[round++]).at(c.x(), 0, c.z()).rotY(t * 0.03)
                                .scale(c.radius(), 1, c.radius());
                    }
                }
                case Hit.Lane l -> {
                    if (strip < strips.length) {
                        float length = (float) Math.hypot(l.x2() - l.x1(), l.z2() - l.z1());
                        Glitch.pose(f, strips[strip++]).at(l.x1(), 0, l.z1())
                                .rotY(Math.atan2(l.x2() - l.x1(), l.z2() - l.z1())).scale(l.width(), 1, length);
                    }
                }
                case Hit.Sector s -> {
                    int colour = colour(s.yMin(), s.yMax());
                    // The inner edge first: on a hollow zone it is the one that matters
                    if (s.rMin() > 1) arc(f, colour, used, s.x(), s.z(), s.rMin(), s.from(), s.to());
                    arc(f, colour, used, s.x(), s.z(), s.rMax(), s.from(), s.to());
                    // The straight sides of the slice
                    if (s.to() - s.from() < 6) {
                        spoke(f, colour, used, s, s.from());
                        spoke(f, colour, used, s, s.to());
                    }
                }
                case Hit.Ring r -> arc(f, colour(r.yMin(), r.yMax()), used, r.x(), r.z(), r.radius(), 0,
                        (float) (Math.PI * 2));
                default -> {
                }
            }
        }
    }

    private static int colour(float low, float high) {
        return high <= 0.9f ? 1 : low >= 1.5f ? 2 : 0;
    }

    private void arc(Frame f, int colour, int[] used, float x, float z, float radius, float from, float to) {
        float length = Math.abs(to - from) * radius;
        int most = Math.min(20, arcs[colour].length - used[colour]);
        int pieces = Math.max(1, Math.min(most, (int) Math.ceil(length / 1.2f)));
        if (used[colour] >= arcs[colour].length) return;
        for (int i = 0; i < pieces; i++) {
            float a = from + (to - from) * (i + 0.5f) / pieces;
            Glitch.pose(f, arcs[colour][used[colour]++]).at(x + sin(a) * radius, 0, z + cos(a) * radius).rotY(a)
                    .scale(length / pieces * 0.8f, 1, 1);
        }
    }

    private void spoke(Frame f, int colour, int[] used, Hit.Sector s, float a) {
        if (used[colour] >= arcs[colour].length) return;
        float middle = (s.rMin() + s.rMax()) / 2;
        Glitch.pose(f, arcs[colour][used[colour]++]).at(s.x() + sin(a) * middle, 0, s.z() + cos(a) * middle)
                .rotY(a - Math.PI / 2).scale(s.rMax() - s.rMin(), 1, 1);
    }
}
