package com.blockforge.chaoscraft.modes.devilsdream.attacks.display;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

import static com.blockforge.chaoscraft.modes.devilsdream.attacks.display.Toys.*;

/**
 * A giant music box whose ballerina trails two long ribbons, one along the floor and one at head height.
 * Wind it down by standing at its key while the ribbons come round: jump the red one, duck the white one.
 */
final class WindingKey extends NightTask {
    private static final float CZ = 4.5f;
    private static final float INNER = 1.9f;
    private static final float OUTER = 14;
    private static final int LINKS = 9;

    private Bone box, lid, dancer, key, pad;
    private Bone[] low, high, dial;
    private Tasks.Charge charge;
    private float omega, phase;
    private final List<Integer> flips = new ArrayList<>();

    @Override
    protected void make() {
        double a = PI + (stage.random.nextBoolean() ? 1 : -1) * roll(0.5f, 1.2f);
        float[] at = polar(a, 6.5f);
        float reach = 1.8f * Math.max(0.85f, Math.min(1.3f, stage.size()));
        charge = new Tasks.Charge(at[0], at[1], reach, Math.round(stage.option("wind-ticks")));
        float turn = Math.min(0.09f, 0.05f * stage.speed() * stage.option("ribbon-speed"));
        omega = stage.random.nextBoolean() ? turn : -turn;
        phase = roll(0, TAU);
        int reversals = Math.round(stage.option("reversals"));
        int gap = Math.max(50, (deadline() - stage.warn()) / (reversals + 2));
        for (int i = 1; i <= reversals; i++) flips.add(stage.warn() + i * gap + stage.random.nextInt(20));

        float s = stage.size();
        box = bone();
        box(box, "dark_oak_planks", 0, 0.65f * s, 0, 3.6f * s, 1.3f * s, 3.0f * s);
        box(box, "gold_block", 0, 1.32f * s, 0, 3.75f * s, 0.14f, 3.15f * s);
        box(box, "gold_block", 0, 0.1f, 0, 3.75f * s, 0.2f, 3.15f * s);
        box(box, "red_wool", 0, 1.42f * s, 0, 3.2f * s, 0.1f, 2.6f * s);
        for (int i = -1; i <= 1; i++) {
            box(box, "polished_blackstone", i * 1.1f * s, 0.65f * s, -1.53f * s, 0.55f * s, 0.55f * s, 0.06f);
            box(box, "gold_block", i * 1.1f * s, 0.65f * s, -1.57f * s, 0.2f * s, 0.2f * s, 0.05f);
        }
        lid = bone();
        box(lid, "dark_oak_planks", 0, 1.5f * s, 0, 3.6f * s, 3.0f * s, 0.25f);
        box(lid, "light_blue_stained_glass", 0, 1.5f * s, -0.15f, 2.6f * s, 2.2f * s, 0.06f);
        box(lid, "gold_block", 0, 3.05f * s, 0, 3.75f * s, 0.14f, 0.34f);
        dancer = ballerina(s);
        low = ribbon("red_wool", "red_concrete");
        high = ribbon("white_wool", "pink_concrete");
        key = bone();
        box(key, "gold_block", 0, 1.0f, 0, 0.22f, 1.2f, 0.22f);
        for (int side = -1; side <= 1; side += 2) {
            box(key, "gold_block", side * 0.55f, 2.0f, 0, 0.7f, 0.18f, 0.18f);
            box(key, "gold_block", side * 0.55f, 1.4f, 0, 0.7f, 0.18f, 0.18f);
            box(key, "gold_block", side * 0.88f, 1.7f, 0, 0.18f, 0.75f, 0.18f);
        }
        box(key, "polished_blackstone", 0, 0.2f, 0, 0.8f, 0.4f, 0.8f);
        pad = ring(bone(), "yellow_stained_glass", reach, 18, 0.18f, 0.06f, 0);
        dial = bones(16);
        for (Bone lamp : dial) box(lamp, "shroomlight", 0, 0, 0, 0.3f, 0.3f, 0.3f);
    }

    private Bone ballerina(float s) {
        Bone b = bone();
        box(b, "smooth_quartz", 0, 0.8f * s, 0, 0.18f * s, 1.6f * s, 0.18f * s);
        beam(b, "smooth_quartz", 0, 1.6f * s, 0, 0.9f * s, 1.2f * s, 0, 0.18f * s);
        disc(b, "pink_stained_glass", 0.95f * s, 0.14f, 1.65f * s, 4);
        disc(b, "pink_concrete", 0.55f * s, 0.2f, 1.8f * s, 4);
        box(b, "pink_concrete", 0, 2.25f * s, 0, 0.45f * s, 0.8f * s, 0.3f * s);
        box(b, "stripped_birch_wood", 0, 2.9f * s, 0, 0.48f * s, 0.48f * s, 0.48f * s);
        box(b, "black_concrete", 0.11f * s, 2.95f * s, -0.25f * s, 0.08f * s, 0.08f * s, 0.03f);
        box(b, "black_concrete", -0.11f * s, 2.95f * s, -0.25f * s, 0.08f * s, 0.08f * s, 0.03f);
        box(b, "brown_wool", 0, 3.22f * s, 0.05f * s, 0.55f * s, 0.2f * s, 0.55f * s);
        box(b, "brown_wool", 0, 3.45f * s, 0.12f * s, 0.26f * s, 0.26f * s, 0.26f * s);
        beam(b, "stripped_birch_wood", 0.2f * s, 2.55f * s, 0, 0.85f * s, 3.4f * s, 0, 0.12f * s);
        beam(b, "stripped_birch_wood", -0.2f * s, 2.55f * s, 0, -0.85f * s, 3.4f * s, 0, 0.12f * s);
        return b;
    }

    private Bone[] ribbon(String cloth, String knot) {
        Bone[] made = bones(LINKS);
        for (int i = 0; i < made.length; i++) {
            box(made[i], cloth, 0, 0, 0, 0.55f, 0.16f, 1);
            box(made[i], knot, 0, 0.1f, 0, 0.3f, 0.08f, 1);
        }
        return made;
    }

    @Override
    protected int window() {
        return Math.round(stage.option("wind-ticks") * 2) + 260;
    }

    @Override
    protected String task() {
        return "Stand at the golden key and wind it down";
    }

    @Override
    protected float yardRadius() {
        return 10.5f;
    }

    private float angle(int t) {
        float signed = 0;
        int last = 0;
        int way = 1;
        for (int flip : flips) {
            if (t <= flip) break;
            signed += way * (flip - last);
            way = -way;
            last = flip;
        }
        return phase + omega * (signed + way * (t - last));
    }

    private List<Hit> ribbons(int t) {
        float a = angle(t);
        List<Hit> hits = new ArrayList<>(2);
        hits.add(lane(a, 0, 0.7f));
        hits.add(lane(a + PI, 1.55f, 2.4f));
        return hits;
    }

    private Hit lane(float a, float yMin, float yMax) {
        float[] from = polar(a, INNER), to = polar(a, OUTER);
        return new Hit.Lane(from[0], CZ + from[1], to[0], CZ + to[1], 0.6f, yMin, yMax);
    }

    @Override
    protected List<Hit> zones(int t) {
        return t < stage.warn() || t >= deadline() ? List.of() : ribbons(t);
    }

    @Override
    protected void work(int t, Frame f) {
        if (t >= stage.warn() && charge.update(stage.actors) && t % 8 == 0) {
            f.sound("block.note_block.hat", charge.x, 1, charge.z, 2, 0.6f + charge.fraction() * 1.4f);
            f.particle("ENCHANT", charge.x, 2, charge.z, 12, 0.6f);
        }
    }

    @Override
    protected boolean done() {
        return charge.full();
    }

    @Override
    protected void pose(int t, Frame f) {
        float rise = smooth(t / 20f);
        float sunk = -4 * (1 - rise);
        put(f, box, 0, sunk, CZ);
        put(f, lid, 0, sunk + 1.3f * stage.size(), CZ + 1.6f * stage.size()).rotX(0.35);
        float wound = charge.fraction();
        float twirl = succeeded() ? 0 : t * (0.12f * (1 - wound * 0.8f));
        put(f, dancer, 0, sunk + 1.45f * stage.size(), CZ).rotY(twirl);
        float a = angle(t);
        boolean stilled = succeeded() || t >= deadline();
        for (int i = 0; i < LINKS; i++) {
            float from = INNER + i * (OUTER - INNER) / LINKS;
            float to = INNER + (i + 1) * (OUTER - INNER) / LINKS;
            float wave = sin(t * 0.3f - i * 0.8f) * 0.1f;
            float[] lf = polar(a, from), lt = polar(a, to), hf = polar(a + PI, from), ht = polar(a + PI, to);
            Frame.State red = span(f, low[i], lf[0], CZ + lf[1], lt[0], CZ + lt[1], 0.35f + wave);
            Frame.State white = span(f, high[i], hf[0], CZ + hf[1], ht[0], CZ + ht[1], 1.95f - wave);
            if (stilled || t < 8) {
                red.hide();
                white.hide();
            }
        }
        if (!succeeded() && t >= stage.warn() && t < deadline()) {
            for (Hit hit : ribbons(t)) f.hit(hit);
        }
        if (t < stage.warn() && t % 4 == 0) for (Hit hit : ribbons(stage.warn())) f.warn(hit, 0xFF4060);
        put(f, key, charge.x, sunk, charge.z).rotY(wound * TAU * 4);
        put(f, pad, charge.x, 0.05f, charge.z);
        int lit = Math.round(wound * dial.length);
        for (int i = 0; i < dial.length; i++) {
            double at = TAU * i / dial.length;
            Frame.State lamp = put(f, dial[i], charge.x + sin(at) * charge.radius, 0.45f, charge.z + cos(at) * charge.radius);
            if (i >= lit) lamp.hide();
        }

        if (!stilled && t % 6 == 0) {
            float[] tune = {0.9f, 1.19f, 1.34f, 1.0f, 1.5f, 1.19f, 0.8f, 0.9f};
            f.sound("block.note_block.chime", 0, 3, CZ, 2, tune[(t / 6) % tune.length]);
            f.particle("NOTE", sin(t) * 1.2f, 4.5f, CZ + cos(t) * 1.2f, 2, 0.2f);
        }
        if (!stilled && t % 3 == 0) {
            float[] tip = polar(a, 7), top = polar(a + PI, 7);
            f.dust(0xFF2040, tip[0], 0.4f, CZ + tip[1], 3, 0.2f, 1.2f);
            f.dust(0xFFFFFF, top[0], 2.0f, CZ + top[1], 3, 0.2f, 1.2f);
        }
        for (int flip : flips) {
            if (t == flip - 16) {
                f.sound("block.lever.click", 0, 3, CZ, 3, 0.5f);
                f.sound("block.note_block.bass", 0, 3, CZ, 3, 0.6f);
                f.notice("It skips! The ribbons turn back", 0xFFD84A);
            }
        }
        if (succeeded() && t == succeededAt()) {
            f.sound("block.amethyst_block.resonate", 0, 3, CZ, 3, 0.7f);
            f.particle("END_ROD", 0, 3, CZ, 40, 1.5f);
        }
    }

    @Override
    protected Coach job(int t, Actor me) {
        return Coach.run(charge.x, charge.z, "Wind the key");
    }
}
