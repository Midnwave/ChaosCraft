package com.blockforge.chaoscraft.modes.doom.attacks.reflex;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

import static com.blockforge.chaoscraft.modes.doom.attacks.display.DoomParts.*;

/**
 * The floor is a clock face and its two hands are blades, back to back: the long one scrapes your
 * shins, the short one your throat. Jump, duck, jump, duck, faster, and backwards after each chime.
 */
class DoomsdayClock extends Dart {
    private static final float CZ = 6, LONG = 11;

    private Bone face, hub, low, high, pendulum;
    private float[] angles;
    private final List<Integer> chimes = new ArrayList<>();

    @Override
    protected void build() {
        angles = new float[duration() + 2];
        int n = count("passes");
        float a = PI / 2;
        int t = stage.warn() + 6;
        int way = stage.random.nextBoolean() ? 1 : -1;
        int until = 3 + stage.random.nextInt(2);
        java.util.Arrays.fill(angles, a);
        for (int i = 0; i < n; i++) {
            int half = half(i);
            for (int k = 0; k < half && t < angles.length; k++, t++) {
                angles[t] = a + way * PI * (k + 1) / half;
            }
            a += way * PI;
            if (--until == 0 && i < n - 1) {
                chimes.add(t);
                for (int k = 0; k < rest() && t < angles.length; k++, t++) angles[t] = a;
                way = -way;
                until = 3 + stage.random.nextInt(2);
            }
        }
        for (; t < angles.length; t++) angles[t] = a;

        face = bone();
        band(face, "polished_blackstone_bricks", LONG + 0.4f, 40, 0.7f, 0.2f, 0.06f);
        band(face, "gold_block", 2.4f, 20, 0.2f, 0.1f, 0.06f);
        for (int hour = 0; hour < 12; hour++) {
            double h = TAU * hour / 12;
            int bars = hour % 3 == 0 ? 3 : 1;
            for (int b = 0; b < bars; b++) {
                float side = (b - (bars - 1) / 2f) * 0.35f;
                face.add(block("chiseled_quartz_block", sin(h) * 9.6f + cos(h) * side, 0.08f,
                        cos(h) * 9.6f - sin(h) * side, 0.18f, 0.08f, 1.3f).rotY(h));
            }
        }
        hub = bone();
        hub.add(block("gold_block", 0, 1.1f, 0, 1.4f, 2.2f, 1.4f));
        hub.add(block("gold_block", 0, 1.1f, 0, 1.38f, 2.2f, 1.38f).rotY(PI / 4));
        hub.add(block("redstone_block", 0, 2.45f, 0, 0.7f, 0.5f, 0.7f).glow(0xFF2200));
        low = bone();
        low.add(block("polished_blackstone", 0, 0.22f, LONG / 2, 0.3f, 0.24f, LONG));
        low.add(block("redstone_block", 0, 0.45f, LONG / 2 + 0.5f, 0.12f, 0.22f, LONG - 1.6f).glow(0xFF3322));
        low.add(block("redstone_block", 0, 0.3f, LONG - 0.3f, 0.6f, 0.3f, 0.6f).rotY(PI / 4));
        high = bone();
        high.add(block("iron_block", 0, 1.85f, LONG / 2, 0.3f, 0.28f, LONG));
        high.add(block("light_blue_concrete", 0, 2.08f, LONG / 2 + 0.5f, 0.12f, 0.2f, LONG - 1.6f).glow(0x44BBFF));
        high.add(block("diamond_block", 0, 1.85f, LONG - 0.3f, 0.6f, 0.35f, 0.6f).rotY(PI / 4));
        pendulum = bone();
        pendulum.add(block("iron_chain[axis=y]", 0, -3, 0, 0.8f, 6, 0.8f));
        pendulum.add(block("gold_block", 0, -6.6f, 0, 2, 2, 0.4f).rotZ(PI / 4));
        pendulum.add(block("gold_block", 0, -6.6f, 0, 2, 2, 0.38f));
        rail(fence(0));
    }

    @Override
    public Fence fence(int t) {
        return Fence.ring(0, CZ, 2.8f, 10);
    }

    /** Ticks the hands take over half a turn, on their i-th pass. */
    private int half(int i) {
        float k = i / Math.max(1f, count("passes") - 1);
        return ticks(lerp(stage.option("first-pass"), stage.option("fastest"), k), 17);
    }

    private int rest() {
        return ticks(16, 14);
    }

    @Override
    public int duration() {
        int n = count("passes");
        int total = stage.warn() + 6;
        for (int i = 0; i < n; i++) total += half(i);
        // A chime comes at most every third pass
        return total + (n - 1) / 3 * rest() + 24;
    }

    private float hand(int t) {
        return angles[Math.max(0, Math.min(angles.length - 1, t))];
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        float a = hand(t);
        hits.add(along(0, CZ, a, 1, LONG, 0.6f * stage.size(), 0, LOW));
        hits.add(along(0, CZ, a + PI, 1, LONG, 0.6f * stage.size(), HIGH, 2.3f));
        return hits;
    }

    @Override
    protected void draw(int t, Frame f) {
        float rise = smooth(t / 24f);
        float a = hand(t);
        f.bone(face).at(0, -0.6f * (1 - rise), CZ);
        f.bone(hub).at(0, -3 * (1 - rise), CZ);
        f.bone(low).at(0, -2 * (1 - rise), CZ).rotY(a);
        f.bone(high).at(0, 5 * (1 - rise), CZ).rotY(a + PI);
        f.bone(pendulum).at(0, 10, CZ + LONG + 2).rotZ(0.45 * sin(t * PI / 20));
        if (t % 20 == 0) f.sound("block.note_block.hat", 0, 3, CZ, 4f, t % 40 == 0 ? 0.6f : 0.8f);
        if (t % 3 == 0 && t > stage.warn()) {
            f.particle("CRIT", sin(a) * 6, 0.3f, CZ + cos(a) * 6, 4, 0.3f);
            f.particle("END_ROD", -sin(a) * 6, 1.9f, CZ - cos(a) * 6, 2, 0.1f);
        }
        for (int chime : chimes) {
            if (t == chime) {
                f.sound("block.bell.use", 0, 3, CZ, 4f, 0.5f);
                f.sound("block.bell.resonate", 0, 3, CZ, 3f, 1);
                f.notice("The clock runs backwards!", 0xFFDD55);
            }
        }
        if (t == 0) {
            f.sound("block.bell.use", 0, 3, CZ, 4f, 0.5f);
            f.notice("Jump the red hand, duck the blue", 0xFFDD55);
        }
    }
}
