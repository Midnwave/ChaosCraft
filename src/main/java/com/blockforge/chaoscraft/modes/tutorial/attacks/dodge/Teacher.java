package com.blockforge.chaoscraft.modes.tutorial.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * A gentle boss that takes turns: it walks up slowly, winds up where you can see it, strikes, and goes
 * again until it tires itself out. Its health, and hitting it, are the framework's business.
 *
 * Where a turn's blow will land is settled as the turn starts, so it is on show all the way through
 * the walk and the wind-up.
 */
abstract class Teacher extends Lesson {
    protected static final float ARENA = 8.5f;

    /**
     * One thing the boss does. Times are ticks at normal speed, counted from the wind-up.
     *
     * @param clip  how long the animation is at rate 1
     * @param hit   when the blow lands
     * @param reach how far from its target it likes to stand
     */
    protected record Act(String animation, int clip, float rate, int hit, int length, float reach) {}

    protected static final class Turn {
        final int number, kind, start, walk, hit, length;
        final Act act;
        final Vector3f from = new Vector3f(), stand = new Vector3f(), aim = new Vector3f();
        /** Somewhere else the turn needs to remember. */
        final Vector3f other = new Vector3f();
        float yaw;
        boolean locked, done;

        private Turn(int number, int kind, int start, int walk, int hit, int length, Act act) {
            this.number = number;
            this.kind = kind;
            this.start = start;
            this.walk = walk;
            this.hit = hit;
            this.length = length;
            this.act = act;
        }

        int go() {
            return start + walk;
        }

        int strike() {
            return go() + hit;
        }

        int end() {
            return go() + length;
        }
    }

    private final List<Turn> turns = new ArrayList<>();
    private final List<Bone> effects = new ArrayList<>();
    protected final Vector3f pos = new Vector3f(0, 0, 5);
    protected float yaw = (float) Math.PI;
    protected float size, scale;
    private String animation = "idle";
    private int since;
    private float rate = 1;
    private int over;

    protected abstract float baseScale();

    protected abstract Act[] acts();

    /** Builds the scenery and the blocks that show each blow. */
    protected abstract void props();

    /** Settles anything more about a turn once it is known where the boss is going. */
    protected void plan(Turn turn) {}

    /** What hurts on one tick of a turn. */
    protected abstract List<Hit> blow(Turn turn, int t);

    /** Poses the blocks and makes the noises for one tick of a turn, into ticks after the wind-up began. */
    protected abstract void perform(Turn turn, int into, Frame f);

    /** Scenery that is always there. */
    protected abstract void scenery(int t, Frame f);

    @Override
    protected final void build() {
        size = Math.max(0.85f, Math.min(1.2f, stage.size()));
        scale = baseScale() * size;
        Act[] acts = acts();
        int count = Math.max(acts.length, Math.round(stage.option("turns")));
        List<Integer> order = new ArrayList<>();
        for (int i = 0; i < acts.length; i++) order.add(i);
        Collections.shuffle(order, stage.random);
        while (order.size() < count) {
            int next = stage.random.nextInt(acts.length);
            if (next != order.getLast()) order.add(next);
        }
        int walk = beat(34, 24);
        int at = Math.max(6, stage.warn() - walk);
        for (int i = 0; i < count; i++) {
            Act act = acts[order.get(i)];
            int hit = Math.max(10, Math.round(act.hit() / stage.speed()));
            int length = Math.max(hit + 16, Math.round(act.length() / stage.speed()));
            Turn turn = new Turn(i, order.get(i), at, walk, hit, length, act);
            turns.add(turn);
            at = turn.end();
        }
        over = at;
        props();
        rail(Fence.circle(0, 0, ARENA));
    }

    /** A bone that is only seen on the ticks perform puts it somewhere. */
    protected final Bone effect() {
        Bone bone = bone();
        effects.add(bone);
        return bone;
    }

    protected static Frame.State put(Frame f, Bone bone) {
        Frame.State state = f.bone(bone);
        state.visible = true;
        return state;
    }

    protected final void play(String name, int from, float speed) {
        animation = name;
        since = from;
        rate = speed * stage.speed();
    }

    private void idle(int t) {
        if (!animation.equals("idle")) play("idle", t, 1);
    }

    /** The turn going on at a tick, or null before the first and after the last. */
    protected final Turn turn(int t) {
        for (Turn turn : turns) {
            if (t >= turn.start && t < turn.end()) return turn;
        }
        return null;
    }

    @Override
    public Fence fence(int t) {
        return t >= over ? null : Fence.circle(0, 0, ARENA);
    }

    @Override
    public int duration() {
        return over + beat(50, 30);
    }

    @Override
    public int immunityTicks() {
        return 14;
    }

    @Override
    protected List<Hit> danger(int t) {
        Turn turn = turn(t);
        return turn != null && turn.locked && t >= turn.go() ? blow(turn, t) : List.of();
    }

    private void lock(Turn turn) {
        turn.locked = true;
        turn.from.set(pos);
        Vector3f aim = ahead(stage.target, turn.walk + turn.hit, Fence.circle(0, 0, ARENA));
        turn.aim.set(aim.x, 0, aim.z);
        float dx = aim.x - pos.x;
        float dz = aim.z - pos.z;
        float far = (float) Math.hypot(dx, dz);
        float ux = far > 0.05f ? dx / far : sin(yaw);
        float uz = far > 0.05f ? dz / far : cos(yaw);
        float move = Math.max(-0.2f * turn.walk, Math.min(0.25f * turn.walk, far - turn.act.reach() * size));
        turn.stand.set(pos.x + ux * move, 0, pos.z + uz * move);
        Fence.circle(0, 0, ARENA - 1.5f).hold(turn.stand);
        float fx = turn.aim.x - turn.stand.x;
        float fz = turn.aim.z - turn.stand.z;
        turn.yaw = Math.hypot(fx, fz) > 0.05 ? (float) Math.atan2(fx, fz) : yaw;
        plan(turn);
        replan();
    }

    private void turnToward(float wanted, float most) {
        yaw = wrap(yaw + Math.max(-most, Math.min(most, wrap(wanted - yaw))));
    }

    @Override
    protected final void show(int t, Frame f) {
        for (Bone bone : effects) f.bone(bone).hide();
        scenery(t, f);
        Turn turn = turn(t);
        if (turn != null) {
            if (!turn.locked) lock(turn);
            int into = t - turn.go();
            if (into < 0) {
                float u = clamp01((t - turn.start + 1) / (float) turn.walk);
                pos.set(lerp(turn.from.x, turn.stand.x, u), 0, lerp(turn.from.z, turn.stand.z, u));
                if (turn.from.distance(turn.stand) > 0.5f && u < 1) {
                    if (!animation.equals("walk")) play("walk", t, 1);
                    if (t % 10 == 0) f.sound("block.gravel.step", pos.x, 0, pos.z, 2f, 0.7f);
                } else {
                    idle(t);
                }
                turnToward(turn.yaw, 0.2f);
            } else {
                pos.set(turn.stand);
                yaw = turn.yaw;
                int clip = Math.round(turn.act.clip() / (turn.act.rate() * stage.speed()));
                if (into == 0) play(turn.act.animation(), t, turn.act.rate());
                else if (into == clip && since == turn.go()) idle(t);
                perform(turn, into, f);
            }
        } else if (t >= over) {
            if (t == over) {
                play("death", t, 1);
                pos.y = 0;
                f.sound("entity.player.levelup", pos.x, 1, pos.z, 2f, 1.2f);
                f.particle("HAPPY_VILLAGER", pos.x, 2, pos.z, 25, 1.2f);
                f.notice("Class dismissed!", 0x60FF60);
            }
        } else {
            idle(t);
            turnToward((float) Math.atan2(stage.target.pos.x - pos.x, stage.target.pos.z - pos.z), 0.1f);
        }
        f.figure = new Frame.Figure(pos.x, pos.y, pos.z, yaw, animation, since, rate, scale);
    }

    /** Blocks laid round in a circle, standing in for a spreading wave. */
    protected final Bone[] wave(String first, String second, int pieces) {
        Bone[] bones = new Bone[pieces];
        for (int i = 0; i < pieces; i++) {
            bones[i] = effect().add(Props.box(i % 2 == 0 ? first : second, 0, 0, 0, 1, 1, 1));
        }
        return bones;
    }

    protected final void ringOf(Frame f, Bone[] wave, float x, float y, float z, float radius, float thick, float tall) {
        float length = (float) (Math.PI * 2 * radius / wave.length) * 1.05f;
        for (int i = 0; i < wave.length; i++) {
            double a = Math.PI * 2 * i / wave.length;
            put(f, wave[i]).at(x + cos(a) * radius, y, z + sin(a) * radius).rotY(-a).scale(thick, tall, length);
        }
    }
}
