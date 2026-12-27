package com.blockforge.chaoscraft.modes.chain.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * A boss with moves of its own and one thing it can be stopped from doing. It stalks into place, strikes,
 * and every so often starts to charge up: finish its job in time and it reels, wide open; fail and it
 * blasts the whole yard. Its model plays spawn, idle, walk, its moves, channel, blast, stunned and death.
 */
abstract class JailBoss extends ChainBossScript {
    protected static final float YARD = 11.5f;
    /** Seconds into the blast animation the yard goes up. */
    private static final float BLAST_AT = 1.0f;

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

    /** During the job, plays one of the moves from a tick on instead of charging up; null goes back. */
    protected final void animate(String name, int since) {
        own = name;
        ownSince = since;
    }

    // ---- what a boss says about itself ----

    protected abstract List<Move> moves();

    /** Seconds allowed for the job at normal speed. */
    protected abstract float jobSeconds();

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

    /** Where to stand to make a move; by default a few blocks off you, on the side of the middle. */
    protected Vector3f spot(Act act) {
        if (act.kind.equals("job")) return new Vector3f(0, 0, 0);
        return beside(5);
    }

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

    // ---- the running order ----

    @Override
    protected final void plan() {
        pos.set(0, 0, 6);
        int count = Math.round(stage.option("attacks"));
        List<Move> moves = new ArrayList<>(moves());
        List<Move> order = new ArrayList<>(moves);
        Collections.shuffle(order, stage.random);
        window = Math.max(stage.warn() + 60, Math.round(jobSeconds() * 20 / speed));

        add("spawn", 0, 0, 2.4f);
        int walk = Math.round(30 / speed);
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
        blocks();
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
    }

    @Override
    public Fence fence(int t) {
        return act(t).kind.equals("death") ? null : Fence.circle(0, 0, YARD);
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
        switch (act.kind) {
            case "spawn" -> {
                face(stage.target.pos, 9);
                play("spawn", act.go);
                if (moment(act, t, 0.2f)) f.sound("block.chain.break", pos.x, 3, pos.z, 3f, 0.5f);
                if (moment(act, t, 1.5f)) {
                    f.sound("block.anvil.land", pos.x, 1, pos.z, 2f, 0.6f);
                    f.particle("LARGE_SMOKE", pos.x, 0.5f, pos.z, 30, 1.5f);
                }
            }
            case "death" -> {
                play("death", act.go);
                if (t == act.go) f.sound("entity.wither.death", pos.x, 3, pos.z, 1.5f, 0.8f);
                if (moment(act, t, 1.4f)) {
                    f.sound("block.anvil.land", pos.x, 0, pos.z, 2f, 0.5f);
                    f.particle("LARGE_SMOKE", pos.x, 1.5f, pos.z, 40, 1.4f);
                }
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
        pose(act, t, f);
    }

    private void job(Act act, int t, Frame f) {
        int fail = failAt(act);
        if (begun != act) {
            begun = act;
            begin(act, f);
            f.notice(task(), 0xFFB030);
            f.sound("block.respawn_anchor.charge", pos.x, 3, pos.z, 3f, 0.6f);
        }
        face(stage.target.pos, 5);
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
                f.notice("It's reeling: hit it now!", 0x60FF80);
                f.sound("block.anvil.destroy", pos.x, 3, pos.z, 3f, 0.6f);
                f.sound("entity.player.levelup", pos.x, 3, pos.z, 2f, 0.6f);
                return;
            }
        }
        int tell = ticks(BLAST_AT);
        if (t < fail - tell) {
            // The job may put on a move of its own for a while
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
                    f.particle("LARGE_SMOKE", sin(a) * 7, 0.6f, cos(a) * 7, 6, 1);
                }
            }
        } else if (!playing("idle")) play("idle", t);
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
        if (t % 8 == 0) f.sound("entity.iron_golem.step", pos.x, 0, pos.z, 1.8f, 0.6f);
    }

    // ---- the dodge ----

    @Override
    public Coach coach(int t, Actor me) {
        Act act = act(t);
        if (!act.kind.equals("job") || !act.set || t >= failAt(act)) return super.coach(t, me);
        if (steer == null) steer = new Steer(this::avoid, lead());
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

    // ---- shapes the moves share ----

    /** A wedge in front of a heading, so many radians to each side. */
    protected static Hit.Sector wedge(Vector3f from, float heading, float half, float inner, float outer,
                                      float yMin, float yMax) {
        return new Hit.Sector(from.x, from.z, inner, outer, heading - half, heading + half, yMin, yMax);
    }

    /** A straight strip from a spot along a heading. */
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
}
