package com.blockforge.chaoscraft.modes.freezingice.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

import static com.blockforge.chaoscraft.modes.freezingice.attacks.dodge.FrostKit.*;

/**
 * How a Freezing Ice boss fights: it stalks into range, takes aim, holds for a beat so the floor
 * warnings can be read, then plays the move's animation. Zones are placed by animation moment, so the
 * damage lands when the model shows it.
 */
abstract class FrostBoss extends ZoneScript {
    static final float YARD = 12;

    /** One move of the fight. Position and aim are filled in when it takes aim. */
    static final class Act {
        int kind, number, start, walk, hold, length, tail;
        boolean locked;
        float x, z, yaw, px, pz;
        final List<float[]> spots = new ArrayList<>();

        int strikeAt() {
            return start + walk + hold;
        }

        int end() {
            return strikeAt() + length;
        }
    }

    private Act[] acts;
    final Vector3f pos = new Vector3f(0, 0, 8);
    float yaw = (float) Math.PI, lift, scale, speed;
    private String playing = "idle";
    private int since, intro, death;
    private Bone rim;

    /** The model's height at this scale comes from here. */
    abstract float baseScale();

    abstract int kinds();

    /** Ticks between taking aim and starting the animation. */
    abstract int hold(int kind);

    /** Length of the move's animation at normal speed, plus how long its zones carry on after it. */
    abstract int span(int kind);

    abstract int tail(int kind);

    /** How far from its prey it wants to be when it takes aim. */
    abstract float standoff(int kind);

    /** The animation to show this many ticks into the move. */
    abstract String animation(Act act, int into);

    /** When that animation started, in ticks into the move. */
    int animationStart(Act act, int into) {
        return 0;
    }

    /** What hurts this many ticks after the animation starts. */
    abstract void zones(Act act, int into, List<Hit> hits);

    /** Blocks, sounds and particles for a move, from the moment it takes aim (into is negative then). */
    abstract void effects(Act act, int into, Frame f);

    /** Builds the blocks the moves use. */
    abstract void props();

    /** Records anything a move needs at the moment it takes aim. */
    void aim(Act act) {}

    /** Lets a move carry the body somewhere: a lunge, a leap or a vanishing trick. */
    void carry(Act act, int into) {}

    String walking() {
        return "walk";
    }

    /** Called each tick of walking, for a body that has no walk of its own. */
    void stride(int t, Frame f) {}

    String waiting() {
        return "idle";
    }

    int introTicks() {
        return 40;
    }

    String introAnimation() {
        return "idle";
    }

    @Override
    public String deathAnimation() {
        return "death";
    }

    int deathTicks() {
        return 50;
    }

    /** Ticks an animation moment takes at the current speed. */
    final int ticks(float moment) {
        return Math.max(1, Math.round(moment / speed));
    }

    @Override
    protected void build() {
        speed = clamp(stage.speed(), 0.7f, 1.5f);
        scale = baseScale() * clamp(stage.size(), 0.9f, 1.15f);
        int count = Math.round(stage.option("attacks"));
        acts = new Act[count];
        intro = Math.max(stage.warn(), ticks(introTicks()));
        death = ticks(deathTicks());
        int at = intro;
        int last = -1;
        for (int i = 0; i < count; i++) {
            Act act = acts[i] = new Act();
            int kind;
            if (i < kinds()) kind = i;
            else do kind = stage.random.nextInt(kinds());
            while (kind == last);
            last = kind;
            act.kind = kind;
            act.number = i;
            act.start = at;
            act.walk = i == 0 ? 20 : ticks(26);
            act.hold = Math.max(8, Math.round(hold(kind) / speed));
            act.length = ticks(span(kind));
            act.tail = ticks(tail(kind));
            at = act.end() + Math.max(8, act.tail);
        }
        playing = waiting();
        props();
        rim = bone();
        FrostKit.rim(rim, YARD + 0.4f);
    }

    @Override
    public final int duration() {
        return acts[acts.length - 1].end() + acts[acts.length - 1].tail + death;
    }

    @Override
    public Fence fence(int t) {
        return Fence.circle(0, 0, YARD);
    }

    @Override
    protected int lead() {
        return 30;
    }

    @Override
    protected final List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        for (Act act : acts) {
            int into = t - act.strikeAt();
            if (act.locked && into >= 0 && into < act.length + act.tail) zones(act, into, hits);
        }
        return hits;
    }

    private Actor prey(Act act) {
        return stage.actors.get(act.number % stage.actors.size());
    }

    private void play(String name, int from) {
        if (name.equals(playing) && from < 0) return;
        playing = name;
        since = from;
    }

    private void turn(float wanted, float degrees) {
        float most = (float) Math.toRadians(degrees);
        yaw = wrap(yaw + clamp(wrap(wanted - yaw), -most, most));
    }

    /** Walks toward its prey until it is at the right range. */
    private void approach(Act act, int t, Frame f) {
        Vector3f prey = prey(act).pos;
        float dx = prey.x - pos.x, dz = prey.z - pos.z;
        float d = length(dx, dz);
        float over = d - standoff(act.kind);
        if (d > 0.3f) turn(heading(dx, dz), 14);
        if (Math.abs(over) > 0.4f && d > 0.3f) {
            float step = clamp(over, -1, 1) * stage.option("walk-speed") * speed;
            float x = pos.x + dx / d * step, z = pos.z + dz / d * step;
            float far = length(x, z);
            if (far > YARD - 1.5f) {
                x *= (YARD - 1.5f) / far;
                z *= (YARD - 1.5f) / far;
            }
            pos.x = x;
            pos.z = z;
            if (!playing.equals(walking())) play(walking(), t);
            if (t % 9 == 0) f.sound("entity.ravager.step", pos.x, 0, pos.z, 2f, 0.6f);
            stride(t, f);
        } else {
            lift = 0;
            if (!playing.equals(waiting())) play(waiting(), t);
        }
    }

    private void lock(Act act) {
        Vector3f prey = prey(act).pos;
        float dx = prey.x - pos.x, dz = prey.z - pos.z;
        if (length(dx, dz) > 0.3f) yaw = heading(dx, dz);
        act.x = pos.x;
        act.z = pos.z;
        act.yaw = yaw;
        act.px = prey.x;
        act.pz = prey.z;
        act.locked = true;
        lift = 0;
        aim(act);
        replan();
    }

    @Override
    protected final void show(int t, Frame f) {
        f.bone(rim).at(0, -1.2f * (1 - smooth(t / 20f)), 0);
        for (Act act : acts) {
            int into = t - act.start;
            if (into >= 0 && into < act.walk) approach(act, t, f);
            if (into == act.walk) lock(act);
            int strike = t - act.strikeAt();
            if (act.locked && t < act.end()) {
                if (strike < 0) {
                    if (!playing.equals(waiting())) play(waiting(), t);
                } else {
                    play(animation(act, strike), act.strikeAt() + animationStart(act, strike));
                    carry(act, strike);
                }
            }
        }
        if (t == 1) {
            play(introAnimation(), 0);
            f.sound("entity.wither.spawn", pos.x, 3, pos.z, 1.5f, 0.6f);
            f.particle("SNOWFLAKE", pos.x, 2, pos.z, 120, 2);
        }
        if (t >= duration() - death) {
            play(deathAnimation(), duration() - death);
            lift = 0;
        }
        stow(f);
        for (Act act : acts) {
            int strike = t - act.strikeAt();
            if (act.locked && strike < act.length + act.tail + 20) effects(act, strike, f);
        }
        if (t % 40 == 20) chill(f, 1, 0, 0, YARD);
        if (t % 12 == 0 && t < duration() - death) frost(f, pos.x, 1, pos.z, 8, 1.6f);
        f.figure = new Frame.Figure(pos.x, lift, pos.z, yaw, playing, since, speed, scale);
    }

    /** Puts every block away; the moves being made bring out what they use. */
    void stow(Frame f) {}

    /** A block's state this tick, brought out of hiding. */
    static Frame.State use(Frame f, Bone bone) {
        Frame.State state = f.bone(bone);
        state.visible = true;
        return state;
    }

    // ---- Shared shapes ----

    /** A point so far ahead of, and to the right of, where a move was aimed from. */
    static float[] local(Act act, float forward, float right) {
        float s = sin(act.yaw), c = cos(act.yaw);
        return new float[]{act.x + s * forward - c * right, act.z + c * forward + s * right};
    }

    static Hit lane(float[] a, float[] b, float width, float low, float high) {
        return new Hit.Lane(a[0], a[1], b[0], b[1], width, low, high);
    }

    /** The slice a swinging limb passes through between two angles, measured from the aim. */
    static Hit slice(Act act, float near, float far, float from, float to, float low, float high) {
        return new Hit.Sector(act.x, act.z, near, far, act.yaw + Math.min(from, to), act.yaw + Math.max(from, to),
                low, high);
    }

    static void dustRing(Frame f, float x, float z, float r, int colour) {
        int points = Math.max(12, Math.round(r * 5));
        for (int k = 0; k < points; k++) {
            double a = Math.PI * 2 * k / points;
            f.dust(colour, x + sin(a) * r, 0.25f, z + cos(a) * r, 1, 0.08f, 1.8f);
        }
    }

    /** Places the pieces of a row of spikes along a line, bursting up at a moment. */
    static void rise(Frame f, Bone[] row, float[] from, float[] to, int since, int lasts) {
        for (int i = 0; i < row.length; i++) {
            float u = (i + 0.5f) / row.length;
            int local = since - i / 2;
            Frame.State state = use(f, row[i]);
            if (local < 0 || local > lasts) {
                state.hide();
                continue;
            }
            float up = smooth(local / 3f) * (1 - smooth((local - lasts + 8) / 8f));
            state.at(lerp(from[0], to[0], u), -2.6f * (1 - up), lerp(from[1], to[1], u));
            if (local == 1 && i % 2 == 0) shatter(f, lerp(from[0], to[0], u), 0.5f, lerp(from[1], to[1], u));
        }
    }

    static void hide(Frame f, Bone... bones) {
        for (Bone bone : bones) f.bone(bone).hide();
    }
}
