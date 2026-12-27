package com.blockforge.chaoscraft.modes.devilsdream.attacks.unique;

import com.blockforge.chaoscraft.api.rig.*;

import static com.blockforge.chaoscraft.modes.devilsdream.attacks.display.Toys.*;

/**
 * Your thoughts drift off round you in bubbles, some low enough to walk into, some you must leap for.
 * Pins come down after you, and a pin that lands by a bubble pops it away.
 */
final class PassingThoughts extends Vigil {
    private static final String[] MEMORY = {"item:clock", "item:book", "item:compass", "item:red_bed", "item:apple",
            "item:feather", "item:name_tag"};
    private static final float HIGH = 2.9f;
    private static final float LOW = 1.2f;

    private Bone[] bubbles, shadows, pins;
    private int thoughts, high, every, beats;
    private float[] radius, angle, speed;
    private boolean[] caught;
    private int[] popped;
    private final float[][] pinAt = new float[4][];
    private final int[] pinTick = new int[4];
    private int dropped;

    @Override
    protected void make() {
        thoughts = count("thoughts");
        high = Math.min(thoughts, count("high"));
        every = timed(stage.option("pin-ticks"), 34);
        radius = new float[thoughts];
        angle = new float[thoughts];
        speed = new float[thoughts];
        caught = new boolean[thoughts];
        popped = new int[thoughts];
        float turn = roll(0, TAU);
        for (int i = 0; i < thoughts; i++) {
            radius[i] = roll(3.6f, 7.5f);
            angle[i] = turn + TAU * i / thoughts;
            speed[i] = (i % 2 == 0 ? 1 : -1) * roll(0.0035f, 0.0065f);
        }
        bubbles = bones(thoughts);
        for (Bone bubble : bubbles) {
            for (int i = 0; i < 4; i++) {
                float a = TAU * i / 4;
                box(bubble, "light_blue_stained_glass", sin(a) * 0.65f, 0, cos(a) * 0.65f,
                        i % 2 == 0 ? 0.9f : 0.08f, 0.9f, i % 2 == 0 ? 0.08f : 0.9f);
            }
            box(bubble, "white_stained_glass", 0, 0.65f, 0, 0.9f, 0.08f, 0.9f);
            box(bubble, "white_stained_glass", 0, -0.65f, 0, 0.9f, 0.08f, 0.9f);
        }
        shadows = bones(thoughts);
        for (Bone shadow : shadows) ring(shadow, "cyan_stained_glass", 1.1f, 12, 0.12f, 0.04f, 0);
        pins = bones(4);
        for (Bone pin : pins) {
            box(pin, "iron_block", 0, 2.2f, 0, 0.18f, 4.4f, 0.18f);
            orb(pin, "red_concrete", 0, 4.7f, 0, 0.55f);
        }
    }

    @Override
    protected int window() {
        return thoughts * 70 + 220;
    }

    @Override
    protected String task() {
        return "Catch your thoughts: leap for the high ones";
    }

    @Override
    protected float yardRadius() {
        return 10;
    }

    private boolean isHigh(int i) {
        return i < high;
    }

    private float[] bubble(int i, int t) {
        return polar(angle[i] + speed[i] * t, radius[i]);
    }

    @Override
    protected void work(int t, Frame f) {
        if (t < stage.warn()) return;
        for (int i = 0; i < thoughts; i++) {
            if (caught[i] || t < popped[i]) continue;
            float[] at = bubble(i, t);
            for (Actor actor : stage.actors) {
                boolean right = isHigh(i) ? actor.air >= 0.6f : actor.air < 0.7f;
                if (right && actor.distanceXZ(at[0], at[1]) <= 1.2f) {
                    caught[i] = true;
                    f.sound("block.amethyst_block.chime", at[0], 2, at[1], 3f, 0.8f + 0.12f * i);
                    f.particle("BUBBLE_POP", at[0], isHigh(i) ? HIGH : LOW, at[1], 30, 0.7f);
                    break;
                }
            }
        }
        if (t >= stage.warn() - lead() && t + lead() + 8 < deadline() && (t - stage.warn() + lead()) % every == 0) {
            for (Actor actor : stage.actors) {
                threats.add(new Hit.Circle(actor.pos.x, actor.pos.z, 1.2f * big(), 0, 4), t + lead(), 4);
                int slot = dropped++ % pins.length;
                pinAt[slot] = new float[]{actor.pos.x, actor.pos.z};
                pinTick[slot] = t + lead();
            }
            if (++beats % 2 == 0) {
                for (int k = 0; k < 28; k++) {
                    threats.addUnmarked(new Hit.Ring(0, 0, 0.5f + k * 0.42f, 0.5f, 0, ANKLE), t + lead() + 6 + k, 1);
                }
            }
        }
        for (int slot = 0; slot < pins.length; slot++) {
            if (pinAt[slot] == null || pinTick[slot] != t) continue;
            for (int i = 0; i < thoughts; i++) {
                if (caught[i] || t < popped[i]) continue;
                float[] at = bubble(i, t);
                if (Math.hypot(at[0] - pinAt[slot][0], at[1] - pinAt[slot][1]) > 1.1f) continue;
                popped[i] = t + 30;
                radius[i] = roll(3.6f, 7.5f);
                angle[i] += roll(1.5f, 4.5f);
                f.sound("entity.puffer_fish.blow_out", at[0], 2, at[1], 3f, 1.5f);
                f.particle("SQUID_INK", at[0], isHigh(i) ? HIGH : LOW, at[1], 14, 0.4f);
                fear().frighten(f, fear().prey());
            }
        }
    }

    @Override
    protected boolean done() {
        for (boolean one : caught) if (!one) return false;
        return true;
    }

    @Override
    protected void succeed(Frame f) {
        super.succeed(f);
        fear().sootheAll();
    }

    @Override
    protected void blast(Frame f) {
        super.blast(f);
        fear().frightenAll(f);
    }

    @Override
    protected void scene(int t, Frame f) {
        float rise = smooth(t / 24f);
        for (int i = 0; i < thoughts; i++) {
            if (caught[i] || t < popped[i] || t >= deadline()) {
                hide(f, bubbles[i], shadows[i]);
                continue;
            }
            float[] at = bubble(i, t);
            float y = (isHigh(i) ? HIGH : LOW) * rise + sin(t * 0.09f + i) * 0.1f;
            put(f, bubbles[i], at[0], y, at[1]).rotY(t * 0.03 + i);
            put(f, shadows[i], at[0], 0.07f, at[1]).scale(isHigh(i) ? 0.6f : 1);
            f.prop("thought" + i, MEMORY[i % MEMORY.length], at[0], y, at[1], t * 0.05f, 0.9f);
            if (isHigh(i) && t % 8 == i) f.particle("END_ROD", at[0], 0.4f, at[1], 2, 0.1f);
        }
        for (int slot = 0; slot < pins.length; slot++) {
            float[] at = pinAt[slot];
            int since = t - pinTick[slot];
            if (at == null || since < -10 || since > 12 || succeeded()) {
                hide(f, pins[slot]);
                continue;
            }
            put(f, pins[slot], at[0], since < 0 ? -since * 1.1f : 0, at[1]);
            if (since == 0) {
                f.sound("entity.arrow.hit", at[0], 0, at[1], 3f, 0.6f);
                f.particle("CRIT", at[0], 0.3f, at[1], 14, 0.6f);
            }
        }
        if (playing(t)) {
            for (Hit hit : threats.at(t)) {
                if (!(hit instanceof Hit.Ring ring)) continue;
                int dots = Math.min(60, Math.round(ring.radius() * 7) + 6);
                for (int i = 0; i < dots; i++) {
                    float a = TAU * i / dots;
                    f.dust(0x60D0FF, sin(a) * ring.radius(), 0.25f, cos(a) * ring.radius(), 1, 0.05f, 1.4f);
                }
            }
        }
    }

    /** The next thought to go after, or -1. */
    private int wanted(int t, Actor me) {
        int best = -1;
        float nearest = Float.MAX_VALUE;
        for (int i = 0; i < thoughts; i++) {
            if (caught[i] || t < popped[i]) continue;
            float[] at = bubble(i, t);
            float far = me.distanceXZ(at[0], at[1]);
            if (far < nearest) {
                nearest = far;
                best = i;
            }
        }
        return best;
    }

    @Override
    protected Coach job(int t, Actor me) {
        int i = t < stage.warn() ? -1 : wanted(t, me);
        if (i < 0) return Coach.NONE;
        float[] at = bubble(i, t + 3);
        return Coach.run(at[0], at[1], isHigh(i) ? "Leap into it" : "Walk into it");
    }

    @Override
    public Coach coach(int t, Actor me) {
        Coach coach = super.coach(t, me);
        if (succeeded() || t < stage.warn() || t >= deadline() || me.air > 0.001f) return coach;
        int i = wanted(t, me);
        if (i < 0 || !isHigh(i)) return coach;
        float[] at = bubble(i, t + 3);
        return me.distanceXZ(at[0], at[1]) <= 1.0f && !landsInWave(t, me) ? coach.andJump() : coach;
    }

    /** Whether a hop now would come down just as a wave arrives. */
    private boolean landsInWave(int t, Actor me) {
        float away = (float) Math.hypot(me.pos.x, me.pos.z);
        for (int k = 8; k <= 17; k++) {
            for (Hit hit : threats.at(t + k)) {
                if (hit instanceof Hit.Ring ring && Math.abs(away - ring.radius()) < 2) return true;
            }
        }
        return false;
    }
}
