package com.blockforge.chaoscraft.modes.devilsdream.attacks.reflex;

import com.blockforge.chaoscraft.api.rig.*;

import static com.blockforge.chaoscraft.modes.devilsdream.attacks.display.Toys.*;

/**
 * Your own trail wakes behind you as a snake that bites wherever you have just been. Keep going, never
 * cross your own tail, and weave round the bad apples dropped in your path.
 */
final class OwnTail extends ReflexHunt {
    private static final int EVERY = 2;
    private static final float YARD = 9;

    private Bone head;
    private Bone[] links, apples;
    private float[][] trail;
    private final float[][] apple = new float[10][];
    private int length, delay, active, first, fruit, samples;

    @Override
    protected void build() {
        length = count("length-ticks");
        delay = span(stage.option("delay-ticks"), 18);
        active = count("active-ticks");
        fruit = count("apples");
        first = Math.max(2, stage.warn() - delay);
        samples = active / EVERY + 1;
        trail = new float[samples][];
        links = bones((length + delay) / EVERY + 2);
        for (int i = 0; i < links.length; i++) {
            box(links[i], i % 3 == 0 ? "yellow_terracotta" : "green_concrete", 0, 0.32f, 0, 0.6f, 0.55f, 0.66f);
            box(links[i], "lime_concrete", 0, 0.66f, 0, 0.22f, 0.14f, 0.4f);
        }
        head = bone();
        box(head, "green_concrete", 0, 0.55f, 0, 0.85f, 0.6f, 1.0f);
        box(head, "red_concrete", 0, 0.35f, 0.6f, 0.14f, 0.08f, 0.5f);
        for (int side = -1; side <= 1; side += 2) {
            box(head, "shroomlight", side * 0.3f, 0.82f, 0.35f, 0.22f, 0.2f, 0.22f);
            box(head, "bone_block", side * 0.2f, 0.18f, 0.45f, 0.1f, 0.25f, 0.1f);
        }
        apples = bones(Math.max(1, fruit));
        for (Bone apple : apples) {
            orb(apple, "red_concrete", 0, 0.8f, 0, 0.75f);
            box(apple, "spruce_log", 0, 1.65f, 0, 0.14f, 0.35f, 0.14f);
            box(apple, "green_wool", 0.25f, 1.68f, 0, 0.4f, 0.08f, 0.22f);
            box(apple, "black_concrete", 0.3f, 1.0f, 0.68f, 0.22f, 0.22f, 0.1f);
        }
        hold(Fence.circle(0, 0, YARD));
    }

    @Override
    public int duration() {
        return first + active + delay + length + 8;
    }

    private int appleEvery() {
        return Math.max(30, (active - 40) / Math.max(1, fruit));
    }

    @Override
    protected void step(int t, Frame f) {
        Actor prey = stage.target;
        int since = t - first;
        if (since >= 0 && since < active && since % EVERY == 0) {
            float[] spot = {prey.pos.x, prey.pos.z};
            trail[since / EVERY] = spot;
            threats.addUnmarked(new Hit.Circle(spot[0], spot[1], 0.45f * Math.min(1.1f, big()), -1, 2.6f), t + delay,
                    Math.min(length, first + active + delay - t + 10));
        }
        int newest = since / EVERY;
        float[] nose = null, neck = null;
        for (int i = 0; i < links.length; i++) f.bone(links[i]).hide();
        for (int n = Math.min(samples - 1, newest); n >= 0 && since >= 0; n--) {
            int age = since - n * EVERY;
            if (age > delay + length) break;
            float[] spot = trail[n];
            if (spot == null) continue;
            float up = smooth((age - delay + 8) / 8f);
            if (up <= 0) {
                if (t % 4 == 0 && n % 3 == 0) f.dust(0x70C040, spot[0], 0.15f, spot[1], 1, 0.05f, 1.2f);
                continue;
            }
            if (nose == null) nose = spot;
            else if (neck == null && Math.hypot(nose[0] - spot[0], nose[1] - spot[1]) > 0.1) neck = spot;
            float wither = 1 - smooth((age - delay - length + 8) / 8f);
            float[] before = n > 0 && trail[n - 1] != null ? trail[n - 1] : spot;
            put(f, links[n % links.length], spot[0], 0, spot[1]).rotY(bearing(before[0], before[1], spot[0], spot[1]))
                    .scale(Math.min(up, 0.4f + 0.6f * wither));
        }
        Frame.State top = f.bone(head);
        if (nose == null) top.hide();
        else {
            float[] back = neck == null ? new float[]{nose[0], nose[1] - 1} : neck;
            top.at(nose[0], 0.1f, nose[1]).rotY(bearing(back[0], back[1], nose[0], nose[1]));
            if (t % 16 == 0) f.sound("entity.cat.hiss", nose[0], 0.5f, nose[1], 2, 1.6f);
        }

        int every = appleEvery();
        for (int i = 0; i < apples.length; i++) {
            int drop = first + 40 + i * every;
            if (i < fruit && t == drop) {
                // It lands a little way down the path you are on
                float[] at = ahead(prey, 22, YARD - 1);
                apple[i] = at;
                threats.add(new Hit.Circle(at[0], at[1], 1.2f, -1, 3), t + 22, 40);
                f.sound("entity.witch.throw", at[0], 4, at[1], 4, 0.8f);
            }
            float[] at = apple[i];
            Frame.State state = f.bone(apples[i]);
            if (at == null || t >= drop + 62) state.hide();
            else {
                float fall = clamp01((t - drop) / 22f);
                state.at(at[0], (1 - fall * fall) * 9, at[1]).rotY(t * 0.05f).scale(1.2f);
                if (t == drop + 22) {
                    f.sound("entity.slime.squish", at[0], 1, at[1], 4, 0.6f);
                    f.dust(0xC01020, at[0], 0.6f, at[1], 30, 1.0f, 1.8f);
                }
            }
        }
        if (t == 4) f.notice("Your tail bites where you have been. Keep moving", 0x80E040);
    }

    @Override
    protected Coach wish(int t, Actor me) {
        if (t < 6) return Coach.NONE;
        float out = (float) Math.hypot(me.pos.x, me.pos.z);
        float a = out < 0.5f ? 0 : (float) Math.atan2(me.pos.x, me.pos.z) + (out > 3.5f ? 0.6f : 0.15f);
        float[] next = polar(a, 6.5f);
        return Coach.run(next[0], next[1], "Keep moving, mind your tail");
    }

    @Override
    public int immunityTicks() {
        return 20;
    }
}
