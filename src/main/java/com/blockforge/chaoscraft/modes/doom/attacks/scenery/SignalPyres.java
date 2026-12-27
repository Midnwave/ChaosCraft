package com.blockforge.chaoscraft.modes.doom.attacks.scenery;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.doom.attacks.display.DoomJob;

import java.util.ArrayList;
import java.util.List;

import static com.blockforge.chaoscraft.modes.doom.attacks.display.DoomParts.*;

/**
 * Light the signal pyres one by one by standing your ground at each. A firestorm blows through in
 * gusts: duck the sheets of flame that cross at head height and hop the embers that race outward.
 */
public class SignalPyres extends DoomJob {
    private Bone[] pyres, flames;
    private float[][] spots;
    private float[] winds;
    private Tasks.Charge charge;
    private int count, lit;

    @Override
    protected void make() {
        count = Math.round(stage.option("pyres"));
        spots = new float[count][];
        pyres = new Bone[count];
        flames = new Bone[count];
        float turn = stage.random.nextFloat() * TAU;
        for (int i = 0; i < count; i++) {
            spots[i] = around(i, count, 7.5f, turn);
            pyres[i] = bone();
            for (int k = 0; k < 4; k++) {
                double a = TAU * k / 4 + PI / 4;
                pyres[i].add(block("stripped_crimson_stem", sin(a) * 2.2f, 0.9f, cos(a) * 2.2f, 0.35f, 1.8f, 0.35f));
                pyres[i].add(block("stripped_dark_oak_log[axis=z]", sin(a) * 0.9f, 0.2f, cos(a) * 0.9f, 0.4f, 0.4f, 1.8f)
                        .rotY(a));
                pyres[i].add(block("polished_blackstone_slab[type=bottom]", sin(a) * 2.2f, 2.0f, cos(a) * 2.2f, 0.7f, 0.7f, 0.7f));
            }
            add(pyres[i], Shapes.disc("coal_block", 0.6f, 0.4f, 0.2f, 3));
            flames[i] = bone();
            flames[i].add(block("fire", 0, 0.8f, 0, 1.4f, 1.6f, 1.4f));
            for (int k = 0; k < 4; k++) {
                double a = TAU * k / 4 + PI / 4;
                flames[i].add(block("fire", sin(a) * 2.2f, 2.45f, cos(a) * 2.2f, 0.7f, 0.9f, 0.7f));
            }
        }
        winds = new float[64];
        for (int i = 0; i < winds.length; i++) winds[i] = stage.random.nextFloat() * TAU;
        charge = next(0);
    }

    private Tasks.Charge next(int i) {
        return new Tasks.Charge(spots[i][0], spots[i][1], 2.3f, ticks(stage.option("pyre-ticks")));
    }

    @Override
    protected float yardRadius() {
        return 13;
    }

    @Override
    protected int window() {
        return 130 + count * (Math.round(stage.option("pyre-ticks")) + 120);
    }

    @Override
    protected String task() {
        return "Stand fast and light the pyres!";
    }

    /** A sheet of flame needs 52 ticks to cross at normal speed, so gusts never overlap. */
    private int every() {
        return ticks(58 + stage.option("gust-gap"));
    }

    private int gustStart(int g) {
        return stage.warn() + 16 + g * every();
    }

    @Override
    protected List<Hit> hazard(int t) {
        List<Hit> hits = new ArrayList<>();
        int since = t - stage.warn() - 16;
        if (since < 0) return hits;
        int g = since / every();
        int into = t - gustStart(g);
        float wind = winds[g % winds.length];
        if (g % 2 == 0) {
            float along = -14 + into * 0.55f * stage.speed();
            if (along <= 14) {
                float s = sin(wind), c = cos(wind);
                hits.add(new Hit.Lane(s * along + c * 15, c * along - s * 15, s * along - c * 15, c * along + s * 15,
                        0.8f * stage.size(), 1.55f, 2.8f));
            }
        } else {
            float radius = into * 0.36f * stage.speed();
            if (radius <= 15) hits.add(new Hit.Ring(0, 0, radius, 0.55f * stage.size(), 0, 0.7f));
        }
        return hits;
    }

    @Override
    protected void work(int t, Frame f) {
        if (lit >= count) return;
        if (charge.update(stage.actors) && t % 8 == 0) {
            f.sound("item.firecharge.use", charge.x, 0, charge.z, 1.5f, 0.6f + charge.fraction());
            f.particle("FLAME", charge.x, 0.6f, charge.z, 10, 0.8f);
        }
        if (charge.full()) {
            lit++;
            f.sound("entity.blaze.shoot", charge.x, 2, charge.z, 4f, 0.6f);
            f.sound("block.beacon.activate", charge.x, 2, charge.z, 3f, 1.2f);
            f.particle("FIREWORK", charge.x, 3, charge.z, 40, 0.5f);
            if (lit < count) charge = next(lit);
        }
    }

    @Override
    protected boolean done() {
        return lit >= count;
    }

    @Override
    protected void draw(int t, Frame f) {
        float rise = smooth(t / 24f);
        for (int i = 0; i < count; i++) {
            float x = spots[i][0], z = spots[i][1];
            f.bone(pyres[i]).at(x, -3 * (1 - rise), z);
            Frame.State flame = f.bone(flames[i]).at(x, 0, z).scale(1, 1 + 0.15f * sin(t * 0.6 + i), 1);
            if (i >= lit) flame.hide();
            else {
                f.prop("beacon" + i, "end_crystal", x, 2.6f + sin(t * 0.1) * 0.2f, z, t * 0.1f, 1);
                if (t % 4 == 0) {
                    for (float y = 4; y < 14; y += 2.5f) f.particle("FLAME", x, y, z, 2, 0.15f);
                }
            }
        }
        if (!succeeded() && t % 4 == 0 && t < deadline()) {
            halo(f, 0xFFFFFF, charge.x, charge.z, 2.3f, 0.05f, 12);
            halo(f, 0xFFAA22, charge.x, charge.z, 2.3f, 0.25f, Math.max(1, Math.round(28 * charge.fraction())));
        }
        if (t % 3 == 0) f.particle("WHITE_ASH", 0, 3, 0, 40, 9);
        if (!succeeded() && t >= stage.warn() + 16 && t < deadline()) {
            int g = (t - stage.warn() - 16) / every();
            int into = t - gustStart(g);
            float wind = winds[g % winds.length];
            if (into == 0) {
                f.sound(g % 2 == 0 ? "entity.breeze.wind_burst" : "entity.blaze.ambient", 0, 3, 0, 4f, 0.5f);
                f.notice(g % 2 == 0 ? "Flame sheet - duck!" : "Ember wave - jump!", g % 2 == 0 ? 0xCC88FF : 0xFFAA33);
            }
            if (g % 2 == 0) {
                float along = -14 + into * 0.55f * stage.speed();
                if (along <= 14 && t % 2 == 0) {
                    for (float d = -11; d <= 11; d += 1.1f) {
                        f.particle("FLAME", sin(wind) * along + cos(wind) * d, 1.95f, cos(wind) * along - sin(wind) * d,
                                2, 0.2f);
                    }
                }
            } else {
                float radius = into * 0.36f * stage.speed();
                if (radius <= 13 && t % 2 == 0) {
                    halo(f, 0xFF6611, 0, 0, radius, 0.35f, Math.max(10, Math.round(radius * 5)));
                }
            }
        }
        if (succeeded() && (t - succeededAt()) % 8 == 0) {
            f.particle("FIREWORK", 0, 8, 0, 60, 3);
            f.sound("entity.firework_rocket.blast", 0, 8, 0, 4f, 1f);
        }
    }

    @Override
    protected Coach job(int t, Actor me) {
        return me.distanceXZ(charge.x, charge.z) <= 1.2f ? Coach.go(me.pos.x, me.pos.z, "Hold your ground")
                : charge.coach("Stand at the pyre");
    }
}
