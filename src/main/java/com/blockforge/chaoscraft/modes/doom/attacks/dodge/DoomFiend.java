package com.blockforge.chaoscraft.modes.doom.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Doom's bosses with a job. One walks into place and strikes, and every so often starts to stoke itself up:
 * do its job in time and it reels, wide open, and everyone's scorch cools; fail and it sets the whole yard
 * alight. A move is aimed when the boss commits to it, at least a warning ahead of the first thing that can
 * hurt. Every danger is drawn on the floor in blocks before it lands. The yard rides up with the lava.
 */
abstract class DoomFiend extends DoomZones {
    static final float YARD = 11.5f;
    /** Seconds into the blast animation the yard goes up. */
    private static final float BLAST_AT = 1.0f;

    /** A move: the animation it plays, when in it something can first hurt, and how long it lasts. */
    record Move(String name, float first, float seconds) {}

    /** One move: walk from {@code start}, aim at {@code commit}, animate from {@code go}. */
    static final class Act {
        final String kind;
        final int start, commit, go, end;
        boolean started, set;
        /** Heading it turns from and to, where it walks to and stands, and the spot the move was aimed at. */
        float from, yaw;
        final float[] at = new float[2], aim = new float[2];
        float[][] spots;
        int variant;

        Act(String kind, int start, int commit, int go, int end) {
            this.kind = kind;
            this.start = start;
            this.commit = commit;
            this.go = go;
            this.end = end;
        }
    }

    /** One danger booked for later, such as something already thrown. */
    private record Booked(Act act, int from, int to, Hit hit) {}

    private final List<Act> acts = new ArrayList<>();
    private final List<Booked> booked = new ArrayList<>();
    protected float x, z = 6, yaw = Kit.PI, height, size = 1, speed = 1;
    /** The tick being played. */
    protected int now;
    private String animation = "spawn";
    private int since;
    private int doneAt = -1, window, brands;
    private Act begun;
    private String own;
    private int ownSince, ownUntil;
    private Dodger wary;
    private FiendSteer steer;
    private Bone[] hot, soon, high;

    // ---- what a boss says about itself ----

    protected abstract List<Move> moves();

    /** Seconds allowed for the job at normal speed. */
    protected abstract float jobSeconds();

    /** Words put up when the job starts. */
    protected abstract String task();

    /** Builds the job's props. */
    protected abstract void blocks();

    /** Sets the job up, the tick it starts. */
    protected abstract void begin(Act act, int t, Frame f);

    /** One tick of the job while it is not done. */
    protected abstract void work(Act act, int t, Frame f);

    protected abstract boolean done();

    protected abstract Coach jobCoach(Act act, int t, Actor me);

    /** What hurts during an ordinary move, {@code u} seconds into its animation. */
    protected abstract void hazards(Act act, int t, float u, List<Hit> hits);

    /** Sounds, particles and travel of an ordinary move. */
    protected void attack(Act act, int t, float u, Frame f) {}

    /** Extra choices made as the boss commits to a move. */
    protected void aimed(Act act) {}

    /** Poses the job's props and anything a move throws, every tick. */
    protected void pose(Act act, int t, Frame f) {}

    protected void struck(String id, Actor by) {}

    /** True for a danger the job has to walk right up to. */
    protected boolean meet(Hit hit) {
        return false;
    }

    /** How far from its target the boss likes to stand for a move. */
    protected float reach(String kind) {
        return 5;
    }

    /** How far from its target it stands for its job; 0 to take the middle of the yard. */
    protected float jobReach() {
        return 0;
    }

    /** Whether it keeps turning to face its target while the job is on. */
    protected boolean watches() {
        return true;
    }

    /** What it plays once the job has floored it, from the tick that happened. */
    protected void reel(int t, int done, Frame f) {
        play("stunned", done);
    }

    // ---- the running order ----

    @Override
    protected final void build() {
        // Jump and sneak heights are fixed, so a boss only grows a little
        size = Math.max(0.9f, Math.min(1.1f, stage.size()));
        speed = stage.speed();
        window = Math.max(stage.warn() + 60, Math.round(jobSeconds() * 20 / speed));
        blocks();
        List<Move> order = new ArrayList<>(moves());
        Collections.shuffle(order, stage.random);
        add("spawn", 0, 0, 2.2f);
        int walk = Math.round(24 / speed);
        int count = Math.round(stage.option("attacks"));
        int next = 0;
        for (int i = 0; i < count; i++) {
            // Its job comes second, then after every three moves
            if (i == 1 || i > 1 && (i - 1) % 4 == 0) add("job", walk, 0, (window + 30) * speed / 20f);
            else {
                Move move = order.get(next++ % order.size());
                add(move.name(), walk, move.first(), move.seconds());
            }
        }
        add("death", 0, 0, 2.2f);
        hot = dashes(90, "magma_block", 0.36f, 0.1f);
        soon = dashes(90, "orange_stained_glass", 0.3f, 0.07f);
        high = dashes(44, "purple_stained_glass", 0.4f, 0.22f);
        rail(Fence.circle(0, 0, YARD));
    }

    private Bone[] dashes(int count, String block, float width, float thick) {
        Bone[] pool = new Bone[count];
        for (int i = 0; i < count; i++) pool[i] = bone().add(Kit.block(block, 0, 0, 0, width, thick, width));
        return pool;
    }

    private void add(String kind, int travel, float firstHit, float length) {
        int start = duration();
        int commit = start + travel;
        int wait = firstHit > 0 ? Math.max(6, stage.warn() + 2 - seconds(firstHit)) : 0;
        acts.add(new Act(kind, start, commit, commit + wait, commit + wait + seconds(length)));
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

    /** Ticks a stretch of an animation takes at the tuned speed. */
    protected final int seconds(float s) {
        return Math.max(0, Math.round(s * 20 / speed));
    }

    /** Seconds into a move's animation, as the model counts them. */
    protected final float into(Act act, int t) {
        return (t - act.go) * speed / 20f;
    }

    /** True during the ticks of an animation from one moment to another. */
    protected final boolean during(Act act, int t, float from, float to) {
        int i = t - act.go;
        return i >= seconds(from) && i < Math.max(seconds(from) + 1, seconds(to));
    }

    /** True on the one tick an animation moment happens. */
    protected final boolean moment(Act act, int t, float at) {
        return t - act.go == seconds(at);
    }

    protected final void play(String name, int from) {
        animation = name;
        since = from;
    }

    protected final void keep(String name, int t) {
        if (!animation.equals(name)) play(name, t);
    }

    /** During the job, plays something else from one tick to another instead of stoking up. */
    protected final void animate(String name, int from, int to) {
        // Asked for again while it still runs, it carries on rather than starting over
        if (!name.equals(own) || from > ownUntil) ownSince = from;
        own = name;
        ownUntil = to;
    }

    // ---- where things are ----

    /** A spot given in blocks to the right and front of a point that faces {@code facing}. */
    protected static float[] local(float fromX, float fromZ, float facing, float right, float forward) {
        return new float[]{fromX + sin(facing) * forward - cos(facing) * right,
                fromZ + cos(facing) * forward + sin(facing) * right};
    }

    protected final float[] inside(float px, float pz, float margin) {
        return Kit.within(px, pz, 0, 0, YARD - margin);
    }

    protected static float far(float ax, float az, float bx, float bz) {
        return (float) Math.hypot(ax - bx, az - bz);
    }

    /** A spot so far from the target, on the side of the middle of the yard. */
    protected final float[] beside(float range) {
        float px = stage.target.pos.x, pz = stage.target.pos.z;
        float dx = -px, dz = -pz;
        if (dx * dx + dz * dz < 1) {
            dx = x - px;
            dz = z - pz;
        }
        float length = (float) Math.hypot(dx, dz);
        if (length < 0.3f) {
            dx = 0;
            dz = 1;
            length = 1;
        }
        return Kit.within(px + dx / length * range, pz + dz / length * range, 0, 0, 8.5f);
    }

    /** Whoever carries the most scorch and is in the yard: what a hunting move goes for. */
    protected final Actor quarry() {
        Actor best = stage.target;
        int most = stage.stacks(best);
        for (Actor actor : stage.actors) {
            if (actor.distanceXZ(0, 0) > YARD + 1) continue;
            int stacks = stage.stacks(actor);
            if (stacks > most) {
                best = actor;
                most = stacks;
            }
        }
        return best;
    }

    /** One brand on top of what the hit gives, at most twice in a fight. */
    protected final void brand(Frame f, float px, float pz, float radius) {
        if (brands >= 2) return;
        brands++;
        f.affect("scorch", 1, px, pz, radius);
    }

    /** Books a danger for later in the move being played; it is drawn until it lands. */
    protected final void book(int from, int length, Hit hit) {
        booked.add(new Booked(act(now), from, from + Math.max(1, length), hit));
        replan();
    }

    /** Takes back everything booked that has not landed yet and matches. */
    protected final void unbook(java.util.function.Predicate<Hit> which) {
        if (booked.removeIf(b -> b.from() > now && which.test(b.hit()))) replan();
    }

    /** A wedge in front of a heading, so many radians to each side. */
    protected static Hit.Sector wedge(float fromX, float fromZ, float heading, float half, float inner, float outer,
                                      float yMin, float yMax) {
        return new Hit.Sector(fromX, fromZ, inner, outer, heading - half, heading + half, yMin, yMax);
    }

    /** A straight strip from a spot along a heading. */
    protected static Hit.Lane strip(float fromX, float fromZ, float heading, float start, float end, float width,
                                    float yMin, float yMax) {
        return Kit.lane(fromX, fromZ, heading, start, end, width, yMin, yMax);
    }

    /** A value that runs straight through the points {time, value} given in order. */
    protected static float track(float u, float... points) {
        if (u <= points[0]) return points[1];
        for (int i = 2; i < points.length; i += 2) {
            if (u <= points[i]) {
                return lerp(points[i - 1], points[i + 1], (u - points[i - 2]) / (points[i] - points[i - 2]));
            }
        }
        return points[points.length - 1];
    }

    // ---- what hurts ----

    /** True from the moment the job of this move is finished. */
    protected final boolean finished(Act act) {
        return act.kind.equals("job") && doneAt >= act.go;
    }

    /** The tick the job gives up and the yard goes up. */
    protected final int failAt(Act act) {
        return act.go + window;
    }

    @Override
    protected final List<Hit> danger(int t) {
        Act act = act(t);
        List<Hit> hits = new ArrayList<>();
        if (!act.set || t < act.go || act.kind.equals("spawn") || act.kind.equals("death")) return hits;
        if (act.kind.equals("job")) {
            if (finished(act) && t >= doneAt) return hits;
            int fail = failAt(act);
            if (t >= fail && t < fail + 6) hits.add(new Hit.Circle(0, 0, YARD + 2, -1, 30));
            if (t < act.go + stage.warn() || t >= fail) return hits;
        } else {
            hazards(act, t, into(act, t), hits);
        }
        for (Booked b : booked) {
            if (b.act() == act && t >= b.from() && t < b.to()) hits.add(b.hit());
        }
        return hits;
    }

    // ---- what it does ----

    @Override
    protected final void draw(int t, Frame f) {
        Act act = act(t);
        now = t;
        height = 0;
        if (!act.started) {
            act.started = true;
            float[] spot = !act.kind.equals("job") ? beside(reach(act.kind))
                    : jobReach() > 0 ? beside(jobReach()) : new float[]{0, 0};
            if (act.kind.equals("spawn") || act.kind.equals("death")) spot = new float[]{x, z};
            act.at[0] = spot[0];
            act.at[1] = spot[1];
        }
        if (!act.set && t >= act.commit) {
            act.set = true;
            Actor who = stage.target;
            float[] aim = inside(who.pos.x, who.pos.z, 0.6f);
            act.aim[0] = aim[0];
            act.aim[1] = aim[1];
            act.from = yaw;
            act.yaw = far(x, z, aim[0], aim[1]) < 0.2f ? yaw : Kit.angle(aim[0] - x, aim[1] - z);
            act.variant = stage.random.nextInt(2);
            aimed(act);
            replan();
        }
        run(act, t, f);
        pose(act, t, f);
        marks(t, f);
        f.figure = new Frame.Figure(x, ground + height, z, yaw, animation, since, speed, size);
    }

    private void run(Act act, int t, Frame f) {
        switch (act.kind) {
            case "spawn" -> {
                face(stage.target.pos.x, stage.target.pos.z, 0.16f);
                play("spawn", act.go);
                if (t == act.go + 2) {
                    sound(f, "block.lava.pop", x, z, 3f, 0.6f);
                    burst(f, "LAVA", x, 0.5f, z, 30, 1.6f);
                }
                if (t == act.go + seconds(1.4f)) {
                    sound(f, "entity.ravager.roar", x, z, 2f, 0.6f);
                    burst(f, "LARGE_SMOKE", x, 1, z, 30, 1.8f);
                }
            }
            case "death" -> {
                play("death", act.go);
                if (t == act.go) sound(f, "entity.wither.death", x, z, 1.5f, 0.7f);
                if (t % 4 == 0) burst(f, "LARGE_SMOKE", x, 1.5f, z, 14, 1.5f);
            }
            default -> {
                if (t < act.commit) walk(act, t, f);
                else if (t < act.go) {
                    float k = smooth((t + 1 - act.commit) / (float) Math.max(1, act.go - act.commit));
                    yaw = wrap(act.from + wrap(act.yaw - act.from) * k);
                    keep("idle", t);
                } else if (act.kind.equals("job")) job(act, t, f);
                else {
                    yaw = act.yaw;
                    play(act.kind, act.go);
                    attack(act, t, into(act, t), f);
                }
            }
        }
    }

    private void walk(Act act, int t, Frame f) {
        float away = far(x, z, act.at[0], act.at[1]);
        if (away < 0.05f) {
            face(stage.target.pos.x, stage.target.pos.z, 0.18f);
            keep("idle", t);
            return;
        }
        face(act.at[0], act.at[1], 0.5f);
        float step = away / Math.max(1, act.commit - t);
        x += (act.at[0] - x) / away * step;
        z += (act.at[1] - z) / away * step;
        keep("walk", t);
        if (t % 8 == 0) sound(f, "entity.iron_golem.step", x, z, 1.6f, 0.6f);
    }

    private void job(Act act, int t, Frame f) {
        int fail = failAt(act);
        if (begun != act) {
            begun = act;
            begin(act, t, f);
            f.notice(task(), 0xFFB030);
            sound(f, "block.respawn_anchor.charge", x, z, 3f, 0.6f);
        }
        if (watches()) face(stage.target.pos.x, stage.target.pos.z, 0.09f);
        if (finished(act)) {
            reel(t, doneAt, f);
            if (t % 6 == 0) burst(f, "CRIT", x, 3, z, 8, 1.2f);
            return;
        }
        if (t < fail) {
            work(act, t, f);
            if (done()) {
                doneAt = t;
                replan();
                f.notice("It's reeling: hit it now!", 0x60FF80);
                sound(f, "block.anvil.destroy", x, z, 3f, 0.6f);
                sound(f, "entity.player.levelup", x, z, 2f, 0.6f);
                f.affect("scorch", -1, 0, 0, YARD + 2);
                return;
            }
        }
        int tell = seconds(BLAST_AT);
        if (t < fail - tell) {
            if (own != null && t >= ownSince && t < ownUntil) play(own, ownSince);
            else keep("channel", t);
            if (t % 20 == 0) {
                float urgency = clamp01((t - act.go) / (float) window);
                sound(f, "block.note_block.bass", x, z, 3f, 0.5f + urgency);
            }
        } else if (t < fail + seconds(0.5f)) {
            play("blast", fail - tell);
            if (t == fail - tell) sound(f, "entity.warden.sonic_charge", x, z, 3f, 0.7f);
            if (t == fail) {
                sound(f, "entity.generic.explode", x, z, 4f, 0.5f);
                burst(f, "EXPLOSION_EMITTER", x, 2, z, 1, 0);
                for (int i = 0; i < 24; i++) {
                    double a = Math.PI * 2 * i / 24;
                    burst(f, "FLAME", sin(a) * 8, 0.6f, cos(a) * 8, 8, 1);
                }
                brand(f, 0, 0, YARD + 2);
            }
        } else keep("idle", t);
    }

    /** Turns toward a point, at most so many radians. */
    protected final void face(float px, float pz, float most) {
        if (far(x, z, px, pz) < 0.2f) return;
        yaw = wrap(yaw + Math.max(-most, Math.min(most, wrap(Kit.angle(px - x, pz - z) - yaw))));
    }

    /** Draws what hurts now, and what is about to, as blocks along its edges. */
    private void marks(int t, Frame f) {
        List<Hit> current = at(t);
        List<Hit> next = new ArrayList<>();
        for (int k = 3; k <= lead() / 2 + 3; k += 3) {
            for (Hit hit : at(t + k)) {
                if (current.contains(hit) || next.contains(hit)) continue;
                // One circle is enough to show where a ring will start from
                if (hit instanceof Hit.Ring ring && next.stream().anyMatch(o -> o instanceof Hit.Ring q
                        && q.x() == ring.x() && q.z() == ring.z() && q.yMin() == ring.yMin())) continue;
                next.add(hit);
            }
        }
        int[] used = new int[3];
        for (Hit hit : current) mark(f, hit, hot, 0, used);
        for (Hit hit : next) mark(f, hit, soon, 1, used);
        hide(f, hot, used[0]);
        hide(f, soon, used[1]);
        hide(f, high, used[2]);
        if (t % 3 == 0) {
            List<Hit> before = at(t - 1);
            int puffs = 0;
            for (Hit hit : current) {
                if (before.contains(hit) || !drawn(hit)) continue;
                List<float[]> points = Outline.points(hit);
                for (int i = 0; i < points.size() && puffs < 90; i += 3, puffs++) {
                    float[] p = points.get(i);
                    burst(f, "FLAME", p[0], p[1] + 0.2f, p[2], 2, 0.2f);
                }
            }
        }
    }

    private static boolean drawn(Hit hit) {
        return hit instanceof Hit.Ring || hit instanceof Hit.Circle || hit instanceof Hit.Sector
                || hit instanceof Hit.Lane || hit instanceof Hit.Rect;
    }

    private void mark(Frame f, Hit hit, Bone[] floor, int slot, int[] used) {
        if (!drawn(hit)) return;
        for (float[] p : Outline.points(hit)) {
            boolean up = p[1] >= 1.5f;
            Bone[] pool = up ? high : floor;
            int i = up ? 2 : slot;
            if (used[i] >= pool.length) continue;
            put(f, pool[used[i]++], p[0], p[1], p[2]);
        }
    }

    private void hide(Frame f, Bone[] pool, int from) {
        for (int i = from; i < pool.length; i++) f.bone(pool[i]).hide();
    }

    // ---- the dodge ----

    @Override
    public final void onStrike(String id, Actor by) {
        Act act = act(now);
        if (act.kind.equals("job") && act.set && now >= act.go && now < failAt(act) && !finished(act)) struck(id, by);
    }

    @Override
    public Fence fence(int t) {
        return act(t).kind.equals("death") ? null : Fence.circle(0, 0, YARD);
    }

    @Override
    public final Coach coach(int t, Actor me) {
        Act act = act(t);
        if (act.kind.equals("job") && act.set && t < failAt(act)) {
            if (steer == null) steer = new FiendSteer(this::avoid, lead());
            // Not before the job has been set out: a coach is asked about a tick before it is drawn
            Coach job = begun != act || finished(act) ? Coach.NONE : jobCoach(act, t, me);
            return steer.steer(t, me, job, fence(t));
        }
        if (wary == null) wary = new Dodger(this::at, lead());
        Coach coach = wary.coach(t, me, fence(t));
        // Stay ducked until a high sweep is wholly past
        List<Hit> current = at(t), before = at(t - 1);
        for (int i = 0; i < current.size(); i++) {
            Hit hit = current.get(i);
            float low = hit instanceof Hit.Sector sector ? sector.yMin()
                    : hit instanceof Hit.Lane lane ? lane.yMin() : 0;
            if (low < 1.5f) continue;
            Actor upright = new Actor(me.id);
            upright.pos.set(me.pos);
            Hit earlier = i < before.size() && before.get(i).getClass() == hit.getClass() ? before.get(i) : null;
            if (HitMath.touches(hit, earlier, upright, List.of())) return coach.andSneak();
        }
        return coach;
    }

    /** What there is to keep out of the way of while working: everything but the blast, which only the job stops. */
    private List<Hit> avoid(int t) {
        List<Hit> out = new ArrayList<>(at(t));
        out.removeIf(hit -> hit instanceof Hit.Circle c && c.radius() > YARD || meet(hit));
        return out;
    }

    @Override
    public int immunityTicks() {
        return 14;
    }
}
