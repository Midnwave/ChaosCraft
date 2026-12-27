package com.blockforge.chaoscraft.modes.freezingice.attacks.unique;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.freezingice.attacks.display.FrostJob;

import java.util.ArrayList;
import java.util.List;

import static com.blockforge.chaoscraft.modes.freezingice.attacks.display.IceShapes.*;

/**
 * Supper is under the ice. Fish burst out of the holes in turn, flop for a moment and freeze solid. Grab
 * them while they still move, each one warming you, and do not be standing on a hole when it blows.
 */
public class IceFishing extends FrostJob {
    private static final int HOLES = 5, NOTICE = 30, FLIGHT = 16;

    private int need, caught, period, flop;
    private float turn;
    /** For each leap: where it lands, and whether it has been taken. */
    private final List<float[]> lands = new ArrayList<>();
    private final List<Boolean> taken = new ArrayList<>();
    private final Bone[] holes = new Bone[HOLES], spouts = new Bone[HOLES];
    private Bone wave;

    @Override
    protected void make() {
        need = Math.round(stage.option("fish"));
        period = Math.max(24, Math.round(stage.option("leap-gap") / stage.speed()));
        flop = Math.max(70, Math.round(stage.option("flop-ticks") / stage.speed()));
        turn = (float) (stage.random.nextDouble() * Math.PI * 2);
        for (int i = 0; i < 40; i++) {
            int hole = hole(i);
            float a = (float) (stage.random.nextDouble() * Math.PI * 2);
            float x = hx(hole) + sin(a) * 3, z = hz(hole) + cos(a) * 3;
            float out = length(x, z);
            if (out > 10) {
                x *= 10 / out;
                z *= 10 / out;
            }
            // Nothing lands at your feet
            if (length(x, z) < 3.5f) {
                x = hx(hole) - sin(a) * 3;
                z = hz(hole) - cos(a) * 3;
            }
            lands.add(new float[]{x, z});
            taken.add(false);
        }
        for (int i = 0; i < HOLES; i++) {
            Bone hole = holes[i] = bone();
            disc(hole, "blue_concrete", 1.2f, 0.06f, 0.02f, 4);
            for (int k = 0; k < 10; k++) {
                double a = k * Math.PI / 5;
                box(hole, "packed_ice", sin(a) * 1.4f, 0.12f, cos(a) * 1.4f, 0.8f, 0.24f, 0.4f).rotY(a);
            }
            beam(hole, "spruce_log", 1.6f, 0, 0, 1.0f, 1.3f, 0, 0.12f);
            beam(hole, "iron_chain", 1.0f, 1.3f, 0, 0.3f, 0.1f, 0, 0.06f);
            Bone spout = spouts[i] = bone();
            box(spout, "light_blue_stained_glass", 0, 1.3f, 0, 1.3f, 2.6f, 1.3f).rotY(0.5);
            box(spout, "white_stained_glass", 0, 2.7f, 0, 1.9f, 0.5f, 1.9f).rotY(1.1);
        }
        wave = bone();
        ring(wave, "packed_ice", 1, 30, 0.1f, 0.4f, 0.2f);
    }

    @Override
    protected int window() {
        return Math.round((120 + need * (period + 26)) * Math.max(1, stage.speed()));
    }

    @Override
    protected String task() {
        return "Catch the leaping fish before they freeze";
    }

    @Override
    protected float yardRadius() {
        return 13;
    }

    private int hole(int leap) {
        return leap * 2 % HOLES;
    }

    private float hx(int i) {
        return sin(turn + i * Math.PI * 2 / HOLES) * 6.5f;
    }

    private float hz(int i) {
        return cos(turn + i * Math.PI * 2 / HOLES) * 6.5f;
    }

    private int leapAt(int i) {
        return stage.warn() + NOTICE + i * period;
    }

    @Override
    protected List<Hit> hazards(int t) {
        List<Hit> zones = new ArrayList<>();
        for (int i = 0; i < lands.size(); i++) {
            int age = t - leapAt(i);
            if (age >= 0 && age < 5) zones.add(new Hit.Circle(hx(hole(i)), hz(hole(i)), 1.5f, 0, 3));
        }
        int age = t - stage.warn() - 50;
        if (age >= 0 && age % 72 < 44) zones.add(new Hit.Ring(0, 0, 0.5f + (age % 72) * 0.25f, 0.5f, 0, 0.55f));
        return zones;
    }

    private boolean flopping(int i, int t) {
        int age = t - leapAt(i) - FLIGHT;
        return age >= 0 && age < flop && !taken.get(i);
    }

    @Override
    protected void work(int t, Frame f) {
        for (int i = 0; i < lands.size(); i++) {
            if (!flopping(i, t)) continue;
            float[] at = lands.get(i);
            for (Actor actor : stage.actors) {
                if (actor.distanceXZ(at[0], at[1]) > 1.3f || actor.air > 1.3f) continue;
                taken.set(i, true);
                caught++;
                ColdKit.warm(f, actor, 6);
                f.sound("entity.player.levelup", at[0], 1, at[1], 1.5f, 1.8f);
                f.particle("HEART", actor.pos.x, 2.2f, actor.pos.z, 4, 0.3f);
                break;
            }
        }
    }

    @Override
    protected boolean done() {
        return caught >= need;
    }

    @Override
    protected void pose(int t, Frame f) {
        float rise = smooth(t / 16f);
        for (int i = 0; i < HOLES; i++) {
            f.bone(holes[i]).at(hx(i), -0.4f * (1 - rise), hz(i)).rotY(i);
            f.bone(spouts[i]).hide();
        }
        for (int i = 0; i < lands.size(); i++) {
            int hole = hole(i);
            int age = t - leapAt(i);
            float[] at = lands.get(i);
            if (succeeded() || age < -NOTICE || age > FLIGHT + flop + 20) continue;
            if (age < 0) {
                if (t % 2 == 0) f.particle("BUBBLE_POP", hx(hole), 0.3f, hz(hole), 10, 0.7f);
                if (t % 4 == 0) dustRing(f, hx(hole), hz(hole), 1.5f, 0x55AAFF, 12);
                continue;
            }
            if (age < 8) {
                f.bone(spouts[hole]).visible = true;
                f.bone(spouts[hole]).at(hx(hole), 0, hz(hole)).scale(1, smooth((age + 1) / 3f) * (1 - smooth((age - 5) / 3f)), 1);
            }
            if (age == 0) {
                f.sound("entity.dolphin.splash", hx(hole), 1, hz(hole), 4f, 0.8f);
                f.particle("SPLASH", hx(hole), 1.5f, hz(hole), 50, 0.9f);
            }
            if (taken.get(i)) continue;
            if (age < FLIGHT) {
                float u = age / (float) FLIGHT;
                f.prop("fish" + i, "item:cod", lerp(hx(hole), at[0], u), 0.6f + sin(u * Math.PI) * 4, lerp(hz(hole), at[1], u),
                        t * 0.5f, 2.2f);
            } else if (age < FLIGHT + flop) {
                int left = FLIGHT + flop - age;
                f.prop("fish" + i, "item:cod", at[0], 0.45f + Math.abs(sin(t * 0.5 + i)) * 0.5f, at[1], i + sin(t * 0.6) * 0.8f, 2.2f);
                if (t % 4 == 0) f.dust(left < 24 ? 0x66CCFF : 0xFFCC44, at[0], 1.6f, at[1], 3, 0.2f, 1.3f);
                if (age == FLIGHT) f.sound("entity.cod.flop", at[0], 0.5f, at[1], 4f, 1);
                if (age % 16 == 0) f.sound("entity.cod.flop", at[0], 0.5f, at[1], 2f, 1.2f);
            } else {
                // Frozen solid where it lay
                f.prop("fish" + i, "item:cod", at[0], 0.4f, at[1], i, 2.2f);
                if (age == FLIGHT + flop) shatter(f, at[0], 0.4f, at[1]);
            }
        }
        int age = t - stage.warn() - 50;
        Frame.State circle = f.bone(wave);
        if (age >= 0 && age % 72 < 44 && !succeeded()) {
            float r = 0.5f + (age % 72) * 0.25f;
            circle.at(0, 0, 0).scale(r, 1, r);
            if (age % 72 == 0) f.sound("block.glass.break", 0, 1, 0, 3f, 0.6f);
        } else circle.hide();
        if (t % 20 == 0 && !succeeded() && t > stage.warn()) f.notice("Fish: " + caught + " of " + need, 0xFFD84A);
    }

    @Override
    protected Coach wish(int t, Actor me) {
        int best = -1;
        float nearest = 1e9f;
        for (int i = 0; i < lands.size(); i++) {
            int age = t - leapAt(i);
            if (taken.get(i) || age < 0 || age >= FLIGHT + flop) continue;
            float[] at = lands.get(i);
            float d = me.distanceXZ(at[0], at[1]);
            // One that will have frozen before you get there is left
            if (FLIGHT + flop - age < d / 0.25f) continue;
            if (d < nearest) {
                nearest = d;
                best = i;
            }
        }
        return best < 0 ? Coach.NONE : Coach.run(lands.get(best)[0], lands.get(best)[1], "Grab that fish");
    }
}
