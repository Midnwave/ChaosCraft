package com.blockforge.chaoscraft.modes.devilsdream.attacks.display;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import static com.blockforge.chaoscraft.modes.devilsdream.attacks.display.Toys.*;

/**
 * A grandfather clock chimes a handful of hours, one after another: punch the numerals in that order.
 * Its giant pendulum swings through the room all the while, and moves its line to where you are.
 */
final class StrikeTheHours extends NightTask {
    private static final float CLOCK = 11;
    private static final float REACH = 9;
    private static final String[] ROMAN = {"I", "II", "III", "IV", "V", "VI", "VII", "IX", "X", "XI"};

    private Bone clock, hand, rod, bob, spark;
    private Bone[] numerals, beacons;
    private final Tasks.WeakPoints hours = new Tasks.WeakPoints();
    private final List<float[]> spots = new ArrayList<>();
    private final List<Integer> turnOf = new ArrayList<>();
    private final List<Float> lines = new ArrayList<>();
    private int count, period, shown;
    private float weight;

    @Override
    protected void make() {
        count = Math.round(stage.option("numerals"));
        period = Math.max(58, ticks(stage.option("swing-ticks")));
        weight = stage.option("bob-size") * Math.max(0.85f, Math.min(1.2f, stage.size()));

        float s = stage.size();
        clock = bone();
        box(clock, "dark_oak_planks", 0, 0.8f * s, 0, 3.2f * s, 1.6f * s, 2.0f * s);
        box(clock, "polished_blackstone", 0, 0.15f, 0, 3.6f * s, 0.3f, 2.3f * s);
        box(clock, "dark_oak_planks", -0.95f * s, 4.1f * s, 0, 0.4f * s, 5.0f * s, 1.4f * s);
        box(clock, "dark_oak_planks", 0.95f * s, 4.1f * s, 0, 0.4f * s, 5.0f * s, 1.4f * s);
        box(clock, "black_concrete", 0, 4.1f * s, 0.4f * s, 1.5f * s, 5.0f * s, 0.2f);
        box(clock, "dark_oak_planks", 0, 8.2f * s, 0, 3.4f * s, 3.2f * s, 1.8f * s);
        wheel(clock, "smooth_quartz", 0, 8.2f * s, -0.92f * s, 1.35f * s, 0.1f);
        for (int i = 0; i < 12; i++) {
            double a = TAU * i / 12;
            box(clock, "black_concrete", sin(a) * 1.05f * s, 8.2f * s + cos(a) * 1.05f * s, -1.0f * s,
                    0.14f, 0.14f, 0.06f);
        }
        box(clock, "gold_block", 0, 10.0f * s, 0, 3.8f * s, 0.35f, 2.1f * s);
        box(clock, "gold_block", 0, 10.5f * s, 0, 1.6f * s, 0.6f, 1.0f * s);
        box(clock, "gold_block", -1.5f * s, 10.5f * s, 0, 0.35f, 0.8f, 0.35f);
        box(clock, "gold_block", 1.5f * s, 10.5f * s, 0, 0.35f, 0.8f, 0.35f);
        hand = bone();
        box(hand, "polished_blackstone", 0, 0.45f * s, 0, 0.13f, 0.9f * s, 0.06f);
        rod = bone();
        box(rod, "gold_block", 0, -0.5f, 0, 0.22f, 1, 0.22f);
        bob = bone();
        wheel(bob, "gold_block", 0, 0, 0, weight, 0.6f);
        wheel(bob, "raw_gold_block", 0, 0, 0, weight * 0.55f, 0.8f);
        spark = ring(bone(), "yellow_stained_glass", weight, 12, 0.2f, 0.05f, 0);

        List<Integer> values = new ArrayList<>();
        for (int i = 0; i < ROMAN.length; i++) values.add(i);
        Collections.shuffle(values, stage.random);
        List<Integer> order = new ArrayList<>();
        for (int i = 0; i < count; i++) order.add(i);
        Collections.shuffle(order, stage.random);
        numerals = bones(count);
        beacons = bones(count);
        float[][] places = new float[count][];
        for (int i = 0; i < count; i++) {
            places[i] = polar(PI + (i - (count - 1) / 2f) * 0.72f, 6.8f);
            box(numerals[i], "polished_blackstone", 0, 0.3f, 0, 1.3f, 0.6f, 0.7f);
            box(numerals[i], "dark_oak_planks", 0, 1.35f, 0.14f, 1.6f, 1.5f, 0.16f);
            glyph(numerals[i], ROMAN[values.get(i)]);
            box(beacons[i], "yellow_stained_glass", 0, 3.6f, 0, 0.35f, 3.0f, 0.35f);
            box(beacons[i], "shroomlight", 0, 2.45f, 0, 0.4f, 0.4f, 0.4f);
        }
        for (int step = 0; step < count; step++) {
            int which = order.get(step);
            turnOf.add(which);
            spots.add(places[which]);
            hours.add("hour" + which, places[which][0], 1.3f, places[which][1], 0.7f, 1);
        }
    }

    /** Roman figures made of bars, on the face toward the middle of the room. */
    private static void glyph(Bone bone, String text) {
        float total = 0;
        for (char c : text.toCharArray()) total += c == 'I' ? 0.28f : 0.6f;
        float x = -total / 2;
        for (char c : text.toCharArray()) {
            float w = c == 'I' ? 0.28f : 0.6f;
            float mid = x + w / 2;
            if (c == 'I') {
                box(bone, "gold_block", mid, 1.35f, -0.02f, 0.14f, 1.05f, 0.14f);
            } else if (c == 'V') {
                beam(bone, "gold_block", mid - 0.23f, 1.87f, -0.02f, mid, 0.83f, -0.02f, 0.14f);
                beam(bone, "gold_block", mid + 0.23f, 1.87f, -0.02f, mid, 0.83f, -0.02f, 0.14f);
            } else {
                beam(bone, "gold_block", mid - 0.23f, 1.87f, -0.02f, mid + 0.23f, 0.83f, -0.02f, 0.14f);
                beam(bone, "gold_block", mid + 0.23f, 1.87f, -0.02f, mid - 0.23f, 0.83f, -0.04f, 0.14f);
            }
            x += w;
        }
    }

    @Override
    protected int window() {
        return count * 100 + 240;
    }

    @Override
    protected String task() {
        return "Punch the hours in the order they chimed";
    }

    @Override
    protected float yardRadius() {
        return 10.5f;
    }

    private int swingAt(int t) {
        return Math.max(0, (t - stage.warn()) / Math.max(1, period / 2));
    }

    private float bobX(int t) {
        return REACH * sin(TAU * (t - stage.warn()) / period);
    }

    private Float line(int t) {
        int swing = swingAt(t);
        return swing < lines.size() ? lines.get(swing) : null;
    }

    @Override
    protected List<Hit> zones(int t) {
        List<Hit> hits = new ArrayList<>(threats.at(t));
        Float z = line(t);
        if (z != null && t >= stage.warn() && t < deadline()) hits.add(new Hit.Circle(bobX(t), z, weight, 0, 3));
        return hits;
    }

    @Override
    public void onStrike(String id, Actor by) {
        boolean wasDown = hours.broken(id);
        if (!hours.strikeInOrder(id, now) && !wasDown) shown = now + 10;
    }

    @Override
    protected boolean done() {
        return hours.allBroken();
    }

    @Override
    protected void pose(int t, Frame f) {
        // The line of each swing is chosen two swings ahead, from where someone stands now
        while (lines.size() <= swingAt(t) + 2) {
            Actor prey = victim(lines.size());
            lines.add(lines.size() < 2 ? 0f : Math.max(-7.5f, Math.min(7.5f, prey.pos.z)));
        }
        if (t == 1) shown = 12;
        float rise = smooth(t / 20f);
        float sunk = -11 * (1 - rise);
        put(f, clock, 0, sunk, CLOCK);
        put(f, hand, 0, sunk + 8.2f * stage.size(), CLOCK - 1.08f * stage.size()).rotZ(-t * 0.07);

        boolean on = !succeeded() && t < deadline();
        float z = lines.get(Math.min(swingAt(t), lines.size() - 1));
        float x = bobX(t);
        float height = 1.2f * Math.max(1, weight * 0.9f) + Math.abs(x) * 0.08f;
        if (on && t >= 12) {
            float length = (float) Math.hypot(x, 14 - height);
            put(f, rod, 0, 14, z).rotZ(Math.atan2(x, 14 - height)).scale(1, length, 1);
            put(f, bob, x, height, z);
            put(f, spark, x, 0.06f, z);
            if (t >= stage.warn()) f.hit(new Hit.Circle(x, z, weight, 0, 3));
            if (t % 4 == 0) {
                float next = lines.get(Math.min(swingAt(t) + 1, lines.size() - 1));
                f.warn(new Hit.Lane(-REACH, z, REACH, z, weight * 2, 0, 3), 0xC08020);
                if (next != z) f.warn(new Hit.Lane(-REACH, next, REACH, next, weight * 2, 0, 3), 0x806020);
            }
            if (t % 3 == 0) f.particle("CRIT", x, 0.3f, z, 4, 0.4f);
            if (t >= stage.warn() && (t - stage.warn()) % Math.max(1, period / 2) == 0) {
                f.sound("block.bell.use", x, 2, z, 2, 0.5f);
            }
        } else {
            hide(f, rod, bob, spark);
        }

        for (int i = 0; i < count; i++) {
            // i is the turn in the chimed order, which is the numeral that has it
            float[] at = spots.get(i);
            int which = turnOf.get(i);
            boolean down = hours.broken("hour" + which);
            put(f, numerals[which], at[0], -2.5f * (1 - rise) - (down ? 0.55f : 0), at[1])
                    .rotY(Math.atan2(at[0], at[1]));
            int since = t - shown - i * 14;
            if (on && since >= 0 && since < 12) {
                put(f, beacons[which], at[0], 0, at[1]).rotY(t * 0.2);
                if (since == 0) {
                    f.sound("block.note_block.bell", at[0], 2, at[1], 3, 0.7f + i * 0.16f);
                    f.particle("END_ROD", at[0], 2.6f, at[1], 16, 0.4f);
                }
            } else {
                hide(f, beacons[which]);
            }
            if (down && t % 10 == 0) f.dust(0xFFD84A, at[0], 2.4f, at[1], 6, 0.4f, 1.3f);
        }
        if (on && t >= stage.warn()) hours.declare(f);
        if (succeeded() && t == succeededAt()) {
            f.sound("block.bell.resonate", 0, 8, CLOCK, 3, 0.6f);
            f.particle("END_ROD", 0, 8, CLOCK - 1, 60, 1.5f);
        }
    }

    @Override
    protected Coach job(int t, Actor me) {
        if (t < stage.warn()) return Coach.NONE;
        return hours.coach(me, "Punch the next hour");
    }
}
