package com.blockforge.chaoscraft.modes.chain.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * The second warren of the gaol's creatures. Each comes in its own way (walking, hopping, rolling,
 * flying, or not moving at all), fights with moves of its own and has one job that opens it up: do it and
 * it reels and your irons loosen, fail and the whole yard goes. Every danger that sits still is painted
 * on the floor before it lands: orange to jump, purple to duck, red to leave.
 */
abstract class Fiend extends ChainBossScript {
    protected static final float YARD = 11.5f;
    /** Nothing walks or leaps further from the middle than this. */
    protected static final float ROAM = 8.5f;
    /** Seconds into the blast animation the yard goes up. */
    private static final float BLAST_AT = 1.0f;

    protected static final int RED = 0, HOP = 1, DUCK = 2, SAFE = 3;
    private static final String[] PAINT = {"red_concrete", "orange_concrete", "purple_concrete", "lime_concrete"};

    /** A move: the animation it plays, when in it something can first hurt, and how long it lasts. */
    protected record Move(String name, float first, float seconds) {}

    /** The tick being played. */
    protected int now;
    private int doneAt = -1;
    private int window;
    private Act begun;
    private Steer steer;
    private String own;
    private int ownSince;
    private final Bone[][] loops = new Bone[4][], strips = new Bone[4][];
    private final int[] loopsUsed = new int[4], stripsUsed = new int[4];

    // ---- what a creature says about itself ----

    protected abstract List<Move> moves();

    /** Seconds allowed for the job at normal speed. */
    protected abstract float jobSeconds();

    /** Words put up when the job starts. */
    protected abstract String task();

    /** Builds its own blocks. */
    protected abstract void blocks();

    /** Sets the job up, the tick it starts. */
    protected abstract void begin(Act act, Frame f);

    /** One tick of the job while it is not done. */
    protected abstract void work(Act act, int t, Frame f);

    protected abstract boolean done();

    protected abstract Coach jobCoach(Act act, int t, Actor me);

    /** Movement, sounds and particles of an ordinary move. */
    protected abstract void attack(Act act, int t, float u, Frame f);

    /** What hurts during a move, or during the job while it is being done. */
    protected abstract void hazards(Act act, int t, float u, List<Hit> hits);

    /** Poses its blocks, every tick. {@code u} is seconds into the move, or -99 before it is committed. */
    protected abstract void pose(Act act, int t, float u, Frame f);

    protected void struck(String id, Actor by) {}

    /** Where it starts. */
    protected Vector3f home() {
        return new Vector3f(0, 0, 6);
    }

    /** How high off the floor it sits when nothing lifts it further. */
    protected float hover(int t) {
        return 0;
    }

    /** Where to stand to make a move; by default a few blocks off you, on the side of the middle. */
    protected Vector3f spot(Act act) {
        if (act.kind.equals("job")) return new Vector3f();
        return beside(5);
    }

    /** Floor rings kept ready, by colour: red, hop, duck, safe. */
    protected int[] loopCount() {
        return new int[]{7, 2, 0, 0};
    }

    /** Floor strips kept ready, by colour: red, hop, duck, safe. */
    protected int[] stripCount() {
        return new int[]{8, 0, 0, 0};
    }

    /** True for a danger that has its own look and needs no paint. */
    protected boolean unmarked(Hit hit) {
        return false;
    }

    protected final Vector3f beside(float range) {
        Vector3f target = stage.target.pos;
        Vector3f way = new Vector3f(-target.x, 0, -target.z);
        if (way.lengthSquared() < 1) way.set(pos.x - target.x, 0, pos.z - target.z);
        if (way.lengthSquared() < 0.1f) way.set(0, 0, 1);
        way.normalize().mul(range);
        Vector3f spot = new Vector3f(target.x + way.x, 0, target.z + way.z);
        if (spot.length() > ROAM) spot.normalize().mul(ROAM);
        return spot;
    }

    /** Whoever near the yard is dragging the most iron; the one it was sent for when nobody is. */
    protected final Actor prey() {
        Actor best = stage.target;
        int most = stage.stacks(best);
        for (Actor actor : stage.actors) {
            int irons = stage.stacks(actor);
            if (irons > most && actor.distanceXZ(0, 0) <= YARD + 2) {
                best = actor;
                most = irons;
            }
        }
        return best;
    }

    /** During the job, plays an animation from a tick on instead of charging up; null goes back. */
    protected final void animate(String name, int since) {
        own = name;
        ownSince = since;
    }

    // ---- the running order ----

    @Override
    protected final void plan() {
        pos.set(home());
        int count = Math.round(stage.option("attacks"));
        List<Move> order = new ArrayList<>(moves());
        Collections.shuffle(order, stage.random);
        window = Math.max(stage.warn() + 60, Math.round(jobSeconds() * 20 / speed));

        add("spawn", 0, 0, 2.4f);
        int walk = Math.round(22 / speed);
        for (int i = 0, next = 0; i < count; i++) {
            // Its job comes second, then after every three moves
            if (i == 1 || i > 1 && (i - 1) % 4 == 0) {
                add("job", walk, 0, (window + 30) * speed / 20f);
            } else {
                Move move = order.get(next++ % order.size());
                add(move.name(), walk, move.first(), move.seconds());
            }
        }
        add("death", 0, 0, 2.2f);
        blocks();
        for (int colour = 0; colour < 4; colour++) {
            loops[colour] = new Bone[loopCount()[colour]];
            strips[colour] = new Bone[stripCount()[colour]];
            for (int i = 0; i < loops[colour].length; i++) {
                Bone loop = loops[colour][i] = bone();
                loop.addAll(Shapes.ring(PAINT[colour], 1, 16, 0.11f, 0.05f, 0.04f));
                loop.parts.forEach(Part::ghost);
            }
            for (int i = 0; i < strips[colour].length; i++) {
                Bone strip = strips[colour][i] = bone();
                strip.add(Part.box(PAINT[colour], -0.5f, 0.035f, 0.5f, 0.07f, 0.05f, 1).ghost());
                strip.add(Part.box(PAINT[colour], 0.5f, 0.035f, 0.5f, 0.07f, 0.05f, 1).ghost());
                strip.add(Part.box(PAINT[colour], 0, 0.033f, 0.99f, 1, 0.04f, 0.02f).ghost());
            }
        }
        rail(Fence.circle(0, 0, YARD));
    }

    @Override
    protected void leave(Act act) {
        act.at.set(spot(act));
    }

    @Override
    protected void commit(Act act) {
        Vector3f target = stage.target.pos;
        act.yaw = pos.distanceSquared(target.x, 0, target.z) < 0.04f ? yaw : heading(pos, target);
        act.aim.set(target.x, 0, target.z);
        act.origin.set(pos.x, 0, pos.z);
    }

    @Override
    public Fence fence(int t) {
        return act(t).kind.equals("death") ? null : Fence.circle(0, 0, YARD);
    }

    /** True from the moment the job of this move is finished. */
    protected final boolean finished(Act act) {
        return act.kind.equals("job") && doneAt >= act.go;
    }

    /** True while the job is on and still to be done. */
    protected final boolean working(Act act, int t) {
        return act.kind.equals("job") && act.set && t >= act.go && t < failAt(act) && !finished(act);
    }

    /** The tick the job gives up and the yard goes up. */
    protected final int failAt(Act act) {
        return act.go + window;
    }

    /** 0 to 1 through the job's time. */
    protected final float urgency(Act act, int t) {
        return clamp01((t - act.go) / (float) window);
    }

    @Override
    protected final void zones(Act act, int t, List<Hit> hits) {
        if (!act.set || t < act.go || act.kind.equals("spawn") || act.kind.equals("death")) return;
        if (!act.kind.equals("job")) {
            hazards(act, t, seconds(act, t), hits);
            return;
        }
        if (finished(act) && t >= doneAt) return;
        if (t >= failAt(act) && t < failAt(act) + 6) hits.add(new Hit.Circle(0, 0, YARD + 2, -1, 30));
        else if (t >= act.go + stage.warn() && t < failAt(act)) hazards(act, t, seconds(act, t), hits);
    }

    // ---- what it does ----

    @Override
    protected final void run(Act act, int t, Frame f) {
        now = t;
        Arrays.fill(loopsUsed, 0);
        Arrays.fill(stripsUsed, 0);
        height = hover(t);
        switch (act.kind) {
            case "spawn" -> {
                face(stage.target.pos, 9);
                play("spawn", act.go);
                arrive(act, t, f);
            }
            case "death" -> {
                play("death", act.go);
                perish(act, t, f);
            }
            default -> {
                if (t < act.commit) travel(act, t, f);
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
        pose(act, t, act.set ? seconds(act, t) : -99, f);
        if (!act.kind.equals("death")) telegraph(t, f);
        for (int colour = 0; colour < 4; colour++) {
            for (int i = loopsUsed[colour]; i < loops[colour].length; i++) f.bone(loops[colour][i]).hide();
            for (int i = stripsUsed[colour]; i < strips[colour].length; i++) f.bone(strips[colour][i]).hide();
        }
    }

    protected void arrive(Act act, int t, Frame f) {
        if (moment(act, t, 0.2f)) f.sound("block.chain.break", pos.x, 3, pos.z, 3f, 0.5f);
        if (moment(act, t, 1.5f)) {
            f.sound("block.anvil.land", pos.x, 1, pos.z, 2f, 0.6f);
            f.particle("LARGE_SMOKE", pos.x, 0.5f, pos.z, 30, 1.5f);
        }
    }

    protected void perish(Act act, int t, Frame f) {
        if (t == act.go) f.sound("entity.wither.death", pos.x, 3, pos.z, 1.5f, 0.8f);
        if (moment(act, t, 1.4f)) {
            f.sound("block.anvil.land", pos.x, 0, pos.z, 2f, 0.5f);
            f.particle("LARGE_SMOKE", pos.x, 1.5f, pos.z, 40, 1.4f);
        }
    }

    private void job(Act act, int t, Frame f) {
        int fail = failAt(act);
        if (begun != act) {
            begun = act;
            own = null;
            begin(act, f);
            replan();
            f.notice(task(), 0xFFB030);
            f.sound("block.respawn_anchor.charge", pos.x, 3, pos.z, 3f, 0.6f);
        }
        jobFacing(act, t);
        if (finished(act)) {
            play("stunned", doneAt);
            if (t % 6 == 0) f.particle("CRIT", pos.x, 3, pos.z, 8, 1.2f);
            return;
        }
        if (t < fail) {
            work(act, t, f);
            if (done()) {
                doneAt = t;
                replan();
                f.notice("It's reeling: hit it now!", 0x60FF80);
                f.sound("block.anvil.destroy", pos.x, 3, pos.z, 3f, 0.6f);
                f.sound("entity.player.levelup", pos.x, 3, pos.z, 2f, 0.6f);
                reward(f);
                return;
            }
        }
        int tell = ticks(BLAST_AT);
        if (t < fail - tell) {
            if (own != null && t >= ownSince) play(own, ownSince);
            else if (!playing("channel")) play("channel", t);
            if (t % 20 == 0) f.sound("block.note_block.bass", pos.x, 3, pos.z, 3f, 0.5f + urgency(act, t));
        } else if (t < fail + ticks(0.5f)) {
            play("blast", fail - tell);
            if (t == fail - tell) f.sound("entity.warden.sonic_charge", pos.x, 3, pos.z, 3f, 0.7f);
            if (t == fail) failShow(f);
        } else if (!playing("idle")) play("idle", t);
    }

    /** Which way it looks while the job is on. */
    protected void jobFacing(Act act, int t) {
        face(stage.target.pos, 5);
    }

    /** Doing the job shakes a shackle off everyone in the yard. */
    protected void reward(Frame f) {
        for (Actor actor : stage.actors) {
            if (actor.distanceXZ(0, 0) > YARD + 2) continue;
            stage.release(actor);
            f.particle("WAX_OFF", actor.pos.x, 0.4f, actor.pos.z, 14, 0.5f);
        }
        f.sound("block.chain.break", pos.x, 1, pos.z, 3f, 1.4f);
    }

    /** The yard going up: everyone is hurt and clapped in one more iron. */
    protected void failShow(Frame f) {
        f.sound("entity.generic.explode", pos.x, 2, pos.z, 4f, 0.5f);
        f.sound("block.anvil.land", 0, 0, 0, 3f, 0.5f);
        f.particle("EXPLOSION_EMITTER", pos.x, 2, pos.z, 1, 0);
        for (int i = 0; i < 24; i++) {
            double a = Math.PI * 2 * i / 24;
            f.particle("LARGE_SMOKE", sin(a) * 7, 0.6f, cos(a) * 7, 6, 1);
        }
        f.affect("shackles", 1, 0, 0, YARD + 1);
    }

    /** Gets it to where the next move starts, arriving as it commits. */
    protected void travel(Act act, int t, Frame f) {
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
        footfall(t, f);
    }

    protected void footfall(int t, Frame f) {
        if (t % 8 == 0) f.sound("entity.iron_golem.step", pos.x, 0, pos.z, 1.8f, 0.6f);
    }

    @Override
    public final void onStrike(String id, Actor by) {
        Act act = act(now);
        if (working(act, now)) struck(id, by);
    }

    // ---- the dodge ----

    @Override
    public Coach coach(int t, Actor me) {
        Act act = act(t);
        if (!act.kind.equals("job") || !act.set || t >= failAt(act)) return dodge(act, t, me);
        if (steer == null) steer = new Steer(this::avoid, lead());
        Coach job = t < act.go || finished(act) ? Coach.NONE : jobCoach(act, t, me);
        return steer.steer(t, me, job, fence(t));
    }

    /** Getting out of the way of an ordinary move. */
    protected Coach dodge(Act act, int t, Actor me) {
        return super.coach(t, me);
    }

    /** What there is to keep out of the way of while working: everything but the blast. */
    private List<Hit> avoid(int t) {
        List<Hit> out = new ArrayList<>(at(t));
        out.removeIf(hit -> hit instanceof Hit.Circle c && c.radius() > YARD);
        return out;
    }

    // ---- paint on the floor ----

    private void telegraph(int t, Frame f) {
        Map<Hit, Integer> coming = new LinkedHashMap<>();
        for (int k = 0; k <= lead(); k++) {
            for (Hit hit : at(t + k)) coming.merge(hit, 1, Integer::sum);
        }
        // Only what stays put for a moment is painted; things on the move are seen for themselves
        coming.forEach((hit, ticks) -> {
            if (ticks > 1 && !unmarked(hit)) mark(f, hit);
        });
        for (Hit hit : at(t)) {
            if (hit instanceof Hit.Ring r) loop(f, colour(r.yMin(), r.yMax()), r.x(), r.z(), r.radius());
        }
    }

    private static int colour(float yMin, float yMax) {
        return yMax <= 0.9f ? HOP : yMin >= 1.5f ? DUCK : RED;
    }

    private void mark(Frame f, Hit hit) {
        switch (hit) {
            case Hit.Circle c -> {
                if (c.radius() <= YARD) loop(f, colour(c.yMin(), c.yMax()), c.x(), c.z(), c.radius());
            }
            case Hit.Lane l -> strip(f, colour(l.yMin(), l.yMax()), l.x1(), l.z1(), l.x2(), l.z2(), l.width());
            case Hit.Rect r -> {
                float dx = sin(r.yaw()) * r.halfZ(), dz = cos(r.yaw()) * r.halfZ();
                strip(f, colour(r.yMin(), r.yMax()), r.x() - dx, r.z() - dz, r.x() + dx, r.z() + dz, r.halfX() * 1.85f);
            }
            case Hit.Sector s -> {
                int colour = colour(s.yMin(), s.yMax());
                if (s.to() - s.from() > 6.2f) {
                    if (s.rMin() > 0.5f) loop(f, colour, s.x(), s.z(), s.rMin());
                    if (s.rMax() <= YARD + 1) loop(f, colour, s.x(), s.z(), s.rMax());
                    return;
                }
                float far = Math.min(s.rMax(), YARD);
                for (float a : new float[]{s.from(), s.to()}) {
                    strip(f, colour, s.x() + sin(a) * s.rMin(), s.z() + cos(a) * s.rMin(), s.x() + sin(a) * far,
                            s.z() + cos(a) * far, 0.4f);
                }
            }
            default -> {
            }
        }
    }

    protected final void loop(Frame f, int colour, float x, float z, float radius) {
        if (loopsUsed[colour] >= loops[colour].length) return;
        Frame.State state = f.bone(loops[colour][loopsUsed[colour]++]);
        state.at(x, 0, z).scale(radius, 1, radius);
    }

    protected final void strip(Frame f, int colour, float x1, float z1, float x2, float z2, float width) {
        if (stripsUsed[colour] >= strips[colour].length) return;
        float length = (float) Math.hypot(x2 - x1, z2 - z1);
        if (length < 0.05f) return;
        Frame.State state = f.bone(strips[colour][stripsUsed[colour]++]);
        state.at(x1, 0, z1).rotY(Math.atan2(x2 - x1, z2 - z1)).scale(width, 1, length);
    }

    // ---- shapes the moves share ----

    /** A wedge in front of a heading, so many radians to each side. */
    protected static Hit.Sector wedge(Vector3f from, float heading, float half, float inner, float outer,
                                      float yMin, float yMax) {
        return new Hit.Sector(from.x, from.z, inner, outer, heading - half, heading + half, yMin, yMax);
    }

    /** A straight strip from a spot along a heading. */
    protected static Hit.Lane lane(Vector3f from, float heading, float start, float end, float width) {
        Vector3f a = ahead(from, heading, start), b = ahead(from, heading, end);
        return new Hit.Lane(a.x, a.z, b.x, b.z, width, 0, 2.4f);
    }

    /** A filled circle as tall as a player. */
    protected static Hit.Circle spotHit(float x, float z, float radius) {
        return new Hit.Circle(x, z, radius, 0, 2.4f);
    }

    /** A ring rolling out along the floor, to be jumped. */
    protected static Hit.Ring ripple(float x, float z, float radius) {
        return new Hit.Ring(x, z, radius, 0.45f, 0, 0.55f);
    }

    /** How far something can go along a heading before the edge of the yard. */
    protected static float reach(Vector3f start, float heading, float edge) {
        float dx = sin(heading), dz = cos(heading);
        float along = start.x * dx + start.z * dz;
        float inside = edge * edge - (start.x * start.x + start.z * start.z);
        return Math.max(0, -along + (float) Math.sqrt(Math.max(0, along * along + inside)));
    }

    /** Particles round a circle on the floor. */
    protected static void burst(Frame f, String particle, float x, float z, float radius, int points) {
        for (int i = 0; i < points; i++) {
            double a = Math.PI * 2 * i / points;
            f.particle(particle, x + sin(a) * radius, 0.3f, z + cos(a) * radius, 3, 0.2f);
        }
    }

    protected static float away(Vector3f a, Vector3f b) {
        return (float) Math.hypot(a.x - b.x, a.z - b.z);
    }
}
