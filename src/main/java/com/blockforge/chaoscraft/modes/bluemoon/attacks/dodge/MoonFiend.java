package com.blockforge.chaoscraft.modes.bluemoon.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * The Blue Moon's creatures with a job. Each fights with moves of its own, aimed where the moonsickest
 * player is when it commits, and has one job that opens it up: do it and it reels and the moon lets go
 * a little, fail and the whole yard goes and everyone drifts further. Every danger that sits still is
 * painted on the floor before it lands: light blue to jump, purple to duck, red to leave. A jump and a
 * duck are never asked close together, since the moonsick hang in the air.
 */
abstract class MoonFiend extends ZoneScript {
    protected static final float YARD = 11.5f;
    /** Nothing walks or leaps further from the middle than this. */
    protected static final float ROAM = 8f;
    /** Seconds into the blast animation the yard goes up. */
    private static final float BLAST_AT = 1.0f;
    protected static final float PI = (float) Math.PI, TAU = (float) (Math.PI * 2);
    protected static final String STATUS = "moonsickness";

    protected static final int RED = 0, HOP = 1, DUCK = 2, SAFE = 3;
    private static final String[] PAINT = {"red_concrete", "light_blue_concrete", "purple_concrete", "lime_concrete"};
    private static final int[] DUST = {0xFF4A55, 0x70D6FF, 0xB266FF, 0x66FF99};

    /** A move: the animation it plays, when in it something can first hurt, and how long it lasts. */
    protected record Move(String name, float first, float seconds) {}

    /** One stretch of the fight: it travels from start, commits at commit, animates from go. */
    static final class Act {
        final String kind;
        final int start, commit, go, end;
        boolean started, set;
        /** Heading it turned from and the one it strikes along. */
        float from, yaw;
        /** Where it walks to, what it aimed at, and where it stood when it committed. */
        final Vector3f at = new Vector3f(), aim = new Vector3f(), origin = new Vector3f();

        Act(String kind, int start, int commit, int go, int end) {
            this.kind = kind;
            this.start = start;
            this.commit = commit;
            this.go = go;
            this.end = end;
        }
    }

    private final List<Act> acts = new ArrayList<>();
    protected final Vector3f pos = new Vector3f();
    protected float yaw = PI, size = 1, speed = 1, height;
    private String animation = "spawn";
    private int since;
    /** The tick being played. */
    protected int now;
    private int doneAt = -1;
    private int window;
    private Act begun;
    private MoonSteer steer;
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

    /** Movement, sounds and particles of an ordinary move. {@code u} is seconds into its animation. */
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

    /** Where to stand to make a move; by default a few blocks off you, on the side of the middle. */
    protected Vector3f spot(Act act) {
        if (act.kind.equals("job")) return new Vector3f();
        return beside(5);
    }

    /** Floor rings and strips kept ready, by colour: red, hop, duck, safe. */
    protected int[] loopCount() {
        return new int[]{7, 1, 0, 0};
    }

    protected int[] stripCount() {
        return new int[]{8, 0, 0, 0};
    }

    /** True for a danger that has its own look and needs no paint. */
    protected boolean unmarked(Hit hit) {
        return false;
    }

    /** True for a danger the job has to walk right up to, such as a shot to be punched where it lands. */
    protected boolean meet(Hit hit) {
        return false;
    }

    /** Which way it looks while the job is on. */
    protected void jobFacing(Act act, int t) {
        face(stage.target.pos, 5);
    }

    // ---- helpers for the scripts ----

    protected final Vector3f beside(float range) {
        Vector3f target = prey().pos;
        Vector3f way = new Vector3f(-target.x, 0, -target.z);
        if (way.lengthSquared() < 1) way.set(pos.x - target.x, 0, pos.z - target.z);
        if (way.lengthSquared() < 0.1f) way.set(0, 0, 1);
        way.normalize().mul(range);
        return inside(new Vector3f(target.x + way.x, 0, target.z + way.z), ROAM);
    }

    /** The moonsickest player in the yard; the one it was sent for when nobody is. */
    protected final Actor prey() {
        Actor best = stage.target;
        int most = stage.stacks(best);
        for (Actor actor : stage.actors) {
            int carried = stage.stacks(actor);
            if (carried > most && actor.distanceXZ(0, 0) <= YARD + 2) {
                best = actor;
                most = carried;
            }
        }
        return best;
    }

    protected static Vector3f inside(Vector3f spot, float radius) {
        float far = (float) Math.hypot(spot.x, spot.z);
        if (far > radius) spot.mul(radius / far, 1, radius / far);
        return spot;
    }

    /** During the job, plays an animation from a tick on instead of charging up; null goes back. */
    protected final void animate(String name, int since) {
        own = name;
        ownSince = since;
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
        return into >= Math.round(from * 20 / speed) && into < Math.max(Math.round(from * 20 / speed) + 1,
                Math.round(to * 20 / speed));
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

    protected static float heading(Vector3f from, Vector3f to) {
        return (float) Math.atan2(to.x - from.x, to.z - from.z);
    }

    /** The point so far from another along a heading. */
    protected static Vector3f ahead(Vector3f from, float heading, float distance) {
        return new Vector3f(from.x + sin(heading) * distance, 0, from.z + cos(heading) * distance);
    }

    /** Turns toward a point, at most so many degrees. */
    protected final void face(Vector3f point, float degrees) {
        if (point.distanceSquared(pos.x, point.y, pos.z) < 0.04f) return;
        float most = (float) Math.toRadians(degrees);
        yaw = wrap(yaw + Math.max(-most, Math.min(most, wrap(heading(pos, point) - yaw))));
    }

    // ---- the running order ----

    @Override
    protected final void build() {
        // Jump and sneak heights are fixed, so a creature only grows a little
        size = Math.max(0.9f, Math.min(1.1f, stage.size()));
        speed = stage.speed();
        pos.set(home());
        int count = Math.round(stage.option("attacks"));
        List<Move> order = new ArrayList<>(moves());
        Collections.shuffle(order, stage.random);
        // A faster creature does not make anyone walk faster, so its speed never shortens the job
        window = Math.max(stage.warn() + 60, Math.round(jobSeconds() * 20 / Math.min(1, speed)));

        add("spawn", 0, 0, 2.0f);
        int walk = Math.round(20 / speed);
        for (int i = 0, next = 0; i < count; i++) {
            // Its job comes second, and once more in a long fight
            if (i == 1 || i == 6) {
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

    /** Appends a stretch, leaving at least the warning between committing and the first thing that hurts. */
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

    /** A move has just been committed to: aim it. */
    protected void commit(Act act) {
        Vector3f target = prey().pos;
        act.yaw = pos.distanceSquared(target.x, 0, target.z) < 0.04f ? yaw : heading(pos, target);
        act.aim.set(target.x, 0, target.z);
        act.origin.set(pos.x, 0, pos.z);
    }

    @Override
    public Fence fence(int t) {
        return act(t).kind.equals("death") ? null : Fence.circle(0, 0, YARD);
    }

    /** True from the moment the job of this stretch is finished. */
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

    @Override
    protected int warningColour() {
        return Lunar.VIOLET;
    }

    // ---- what it does ----

    @Override
    protected final void show(int t, Frame f) {
        Act act = act(t);
        now = t;
        if (!act.started) {
            act.started = true;
            act.origin.set(pos);
            act.at.set(act.kind.equals("spawn") || act.kind.equals("death") ? pos : spot(act));
        }
        if (!act.set && t >= act.commit) {
            act.set = true;
            act.from = yaw;
            commit(act);
            replan();
        }
        Arrays.fill(loopsUsed, 0);
        Arrays.fill(stripsUsed, 0);
        switch (act.kind) {
            case "spawn" -> {
                face(stage.target.pos, 9);
                play("spawn", act.go);
                arrive(act, t, f);
            }
            case "death" -> {
                // Whatever was flying comes down to die
                height *= 0.7f;
                play("death", act.go);
                perish(act, t, f);
            }
            default -> {
                if (t < act.commit) travel(act, t, f);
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
        pose(act, t, act.set ? seconds(act, t) : -99, f);
        if (!act.kind.equals("death")) telegraph(t, f);
        for (int colour = 0; colour < 4; colour++) {
            for (int i = loopsUsed[colour]; i < loops[colour].length; i++) f.bone(loops[colour][i]).hide();
            for (int i = stripsUsed[colour]; i < strips[colour].length; i++) f.bone(strips[colour][i]).hide();
        }
        f.figure = new Frame.Figure(pos.x, height, pos.z, yaw, animation, since, speed, size);
    }

    protected void arrive(Act act, int t, Frame f) {
        if (moment(act, t, 0.1f)) f.sound("block.beacon.activate", pos.x, 3, pos.z, 3f, 0.6f);
        if (t % 3 == 0 && t < act.go + ticks(1.2f)) f.particle("END_ROD", pos.x, 2 + (t % 12) * 0.4f, pos.z, 6, 0.9f);
        if (moment(act, t, 1.2f)) {
            Lunar.impact(f, pos.x, pos.z, 2f);
            f.sound("entity.warden.emerge", pos.x, 1, pos.z, 1.5f, 1.3f);
        }
    }

    protected void perish(Act act, int t, Frame f) {
        if (t == act.go) f.sound("entity.wither.death", pos.x, 3, pos.z, 1.5f, 1.2f);
        if (moment(act, t, 1.4f)) {
            Lunar.impact(f, pos.x, pos.z, 2f);
            f.particle("SOUL", pos.x, 1.5f, pos.z, 30, 1.4f);
        }
    }

    private void job(Act act, int t, Frame f) {
        int fail = failAt(act);
        if (begun != act) {
            begun = act;
            own = null;
            begin(act, f);
            replan();
            f.notice(task(), 0xFFD84A);
            f.sound("block.respawn_anchor.charge", pos.x, 3, pos.z, 3f, 0.8f);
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
                height = 0;
                replan();
                f.notice("It's reeling: hit it now!", 0x60FF80);
                f.sound("block.glass.break", pos.x, 3, pos.z, 3f, 0.6f);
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
            if (t == fail - tell) f.sound("entity.warden.sonic_charge", pos.x, 3, pos.z, 3f, 0.9f);
            if (t == fail) failShow(f);
        } else if (!playing("idle")) play("idle", t);
    }

    /** Doing the job brings everyone in the yard a little back down to earth. */
    protected void reward(Frame f) {
        for (Actor actor : stage.actors) {
            if (actor.distanceXZ(0, 0) > YARD + 2) continue;
            stage.release(actor);
            f.particle("WAX_OFF", actor.pos.x, 0.4f, actor.pos.z, 14, 0.5f);
        }
        f.sound("block.beacon.power_select", pos.x, 2, pos.z, 3f, 1.2f);
    }

    /** The yard going up: everyone is hurt and the moon pulls them a little further off the ground. */
    protected void failShow(Frame f) {
        f.sound("entity.generic.explode", pos.x, 2, pos.z, 4f, 0.5f);
        f.sound("entity.warden.sonic_boom", pos.x, 2, pos.z, 3f, 0.7f);
        f.particle("EXPLOSION_EMITTER", pos.x, 2, pos.z, 1, 0);
        for (int i = 0; i < 24; i++) {
            double a = Math.PI * 2 * i / 24;
            f.particle("END_ROD", sin(a) * 7, 0.6f, cos(a) * 7, 6, 1);
        }
        f.affect(STATUS, 1, 0, 0, YARD + 1);
    }

    /** Gets it to where the next move starts, arriving as it commits. */
    protected void travel(Act act, int t, Frame f) {
        float away = (float) Math.hypot(act.at.x - pos.x, act.at.z - pos.z);
        height = 0;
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
        if (t % 8 == 0) f.sound("entity.ravager.step", pos.x, 0, pos.z, 1.5f, 0.8f);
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
        if (steer == null) steer = new MoonSteer(this::avoid, lead());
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
        out.removeIf(hit -> hit instanceof Hit.Circle c && c.radius() > YARD || meet(hit));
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
            if (ticks > 1 && !unmarked(hit)) mark(f, t, hit);
        });
        for (Hit hit : at(t)) {
            if (hit instanceof Hit.Ring r) {
                int colour = colour(r.yMin(), r.yMax());
                loop(f, colour, r.x(), r.z(), r.radius());
                if (t % 2 == 0) sparks(f, colour, r.x(), r.z(), r.radius(), colour == DUCK ? 1.9f : 0.2f);
            }
        }
    }

    private static int colour(float yMin, float yMax) {
        return yMax <= 0.9f ? HOP : yMin >= 1.5f ? DUCK : RED;
    }

    private void sparks(Frame f, int colour, float x, float z, float radius, float y) {
        int dots = Math.min(16, Math.max(6, Math.round(radius * 3)));
        for (int i = 0; i < dots; i++) {
            float a = TAU * i / dots;
            float px = x + sin(a) * radius, pz = z + cos(a) * radius;
            if (Math.hypot(px, pz) <= YARD + 0.5f) f.dust(DUST[colour], px, y, pz, 1, 0, 1.1f);
        }
    }

    private void mark(Frame f, int t, Hit hit) {
        switch (hit) {
            case Hit.Circle c -> {
                if (c.radius() > YARD) return;
                int colour = colour(c.yMin(), c.yMax());
                loop(f, colour, c.x(), c.z(), c.radius());
                if (t % 5 == 0) sparks(f, colour, c.x(), c.z(), c.radius() * 0.6f, 0.2f);
            }
            case Hit.Lane l -> {
                int colour = colour(l.yMin(), l.yMax());
                strip(f, colour, l.x1(), l.z1(), l.x2(), l.z2(), l.width());
                if (t % 4 == 0) along(f, colour, l.x1(), l.z1(), l.x2(), l.z2());
            }
            case Hit.Rect r -> {
                float dx = sin(r.yaw()) * r.halfZ(), dz = cos(r.yaw()) * r.halfZ();
                int colour = colour(r.yMin(), r.yMax());
                strip(f, colour, r.x() - dx, r.z() - dz, r.x() + dx, r.z() + dz, r.halfX() * 1.9f);
                if (t % 4 == 0) along(f, colour, r.x() - dx, r.z() - dz, r.x() + dx, r.z() + dz);
            }
            case Hit.Sector s -> {
                int colour = colour(s.yMin(), s.yMax());
                float far = Math.min(s.rMax(), YARD);
                for (float a : new float[]{s.from(), s.to()}) {
                    strip(f, colour, s.x() + sin(a) * s.rMin(), s.z() + cos(a) * s.rMin(), s.x() + sin(a) * far,
                            s.z() + cos(a) * far, 0.3f);
                }
                if (t % 4 == 0) {
                    for (int i = 0; i <= 10; i++) {
                        float a = lerp(s.from(), s.to(), i / 10f);
                        f.dust(DUST[colour], s.x() + sin(a) * far, 0.2f, s.z() + cos(a) * far, 1, 0, 1.2f);
                        f.dust(DUST[colour], s.x() + sin(a) * far * 0.55f, colour == DUCK ? 1.9f : 0.2f,
                                s.z() + cos(a) * far * 0.55f, 1, 0, 1.2f);
                    }
                }
            }
            default -> {
            }
        }
    }

    private void along(Frame f, int colour, float x1, float z1, float x2, float z2) {
        int dots = Math.min(12, Math.max(3, Math.round((float) Math.hypot(x2 - x1, z2 - z1))));
        for (int i = 0; i <= dots; i++) {
            f.dust(DUST[colour], lerp(x1, x2, i / (float) dots), 0.2f, lerp(z1, z2, i / (float) dots), 1, 0, 1f);
        }
    }

    protected final void loop(Frame f, int colour, float x, float z, float radius) {
        if (loopsUsed[colour] >= loops[colour].length) return;
        Lunar.on(f, loops[colour][loopsUsed[colour]++]).at(x, 0, z).scale(radius, 1, radius);
    }

    protected final void strip(Frame f, int colour, float x1, float z1, float x2, float z2, float width) {
        if (stripsUsed[colour] >= strips[colour].length) return;
        float length = (float) Math.hypot(x2 - x1, z2 - z1);
        if (length < 0.05f) return;
        Lunar.on(f, strips[colour][stripsUsed[colour]++]).at(x1, 0, z1).rotY(Math.atan2(x2 - x1, z2 - z1))
                .scale(width, 1, length);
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
        float within = edge * edge - (start.x * start.x + start.z * start.z);
        return Math.max(0, -along + (float) Math.sqrt(Math.max(0, along * along + within)));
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
