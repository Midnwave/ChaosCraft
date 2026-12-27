package com.blockforge.chaoscraft.modes.tutorial.attacks.scenery;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.tutorial.attacks.display.Toy;
import com.blockforge.chaoscraft.modes.tutorial.attacks.display.ToyJob;

import java.util.ArrayList;
import java.util.List;

/**
 * A storm drill: thunderclouds roll over and one little shelter pops up. Everyone has to be under it
 * together to earth the storm, then it hops somewhere else.
 */
class StormDrill extends ToyJob {
    private static final float YARD = 13f;

    private Bone shelter, mat;
    private Bone[] clouds;
    private float[][] places;
    private int rounds, round, hold, gap, progress, movedAt, earthedAt = -100;
    private float size;
    private final List<float[]> strikes = new ArrayList<>();

    @Override
    protected void make() {
        rounds = Math.round(stage.option("rounds"));
        hold = beat(stage.option("hold-ticks"), 26);
        size = stage.option("shelter-size");
        gap = beat(stage.option("strike-gap"), 22);
        places = new float[rounds][];
        double a = stage.random.nextDouble() * Math.PI * 2;
        for (int i = 0; i < rounds; i++) {
            float r = 6.8f + stage.random.nextFloat();
            places[i] = new float[]{sin(a) * r, cos(a) * r};
            a += Math.PI * (0.55 + stage.random.nextDouble() * 0.5) * (stage.random.nextBoolean() ? 1 : -1);
        }

        shelter = bone();
        float leg = size * 0.72f;
        for (int k = -1; k <= 1; k += 2) {
            for (int j = -1; j <= 1; j += 2) {
                shelter.add(Toy.box("stripped_oak_log", k * leg, 1.5f, j * leg, 0.22f, 3.0f, 0.22f));
            }
        }
        shelter.add(Toy.box("red_concrete", 0, 3.1f, 0, size * 1.9f, 0.22f, size * 1.9f));
        shelter.add(Toy.box("white_concrete", 0, 3.34f, 0, size * 1.35f, 0.26f, size * 1.35f));
        shelter.add(Toy.box("red_concrete", 0, 3.6f, 0, size * 0.8f, 0.28f, size * 0.8f));
        shelter.add(Toy.box("waxed_copper_block", 0, 4.3f, 0, 0.14f, 1.2f, 0.14f));
        Toy.ball(shelter, "waxed_copper_block", 0, 5.0f, 0, 0.22f);
        mat = bone();
        Toy.ring(mat, "yellow_concrete", 0, 0.08f, 0, size, 24, 0.2f, 0.08f);
        clouds = new Bone[7];
        for (int i = 0; i < clouds.length; i++) {
            clouds[i] = bone();
            String dark = i % 2 == 0 ? "gray_wool" : "light_gray_wool";
            clouds[i].add(Toy.box(dark, 0, 0, 0, 3.6f, 1.1f, 2.4f));
            clouds[i].add(Toy.box(dark, -1.5f, -0.2f, 0.6f, 2.0f, 0.9f, 1.8f));
            clouds[i].add(Toy.box(dark, 1.4f, 0.2f, -0.5f, 2.2f, 1.2f, 1.9f));
            clouds[i].add(Toy.box("gray_stained_glass", 0.2f, 0.7f, 0.2f, 2.4f, 0.8f, 1.8f));
        }
    }

    @Override
    protected float yardRadius() {
        return YARD;
    }

    @Override
    protected int window() {
        return Math.round(rounds * (stage.option("hold-ticks") + 120)) + 80;
    }

    @Override
    protected String task() {
        return "Everyone under the shelter together";
    }

    private float[] place() {
        return places[Math.min(rounds - 1, round)];
    }

    /** A strike that would land on the shelter is pushed out to beside it. */
    private void strike(float x, float z, int land) {
        float[] p = place();
        float dx = x - p[0];
        float dz = z - p[1];
        float away = (float) Math.hypot(dx, dz);
        float least = size + 1.9f;
        if (away < least) {
            if (away < 0.1f) {
                dx = -p[0];
                dz = -p[1];
                away = (float) Math.max(0.1, Math.hypot(dx, dz));
            }
            x = p[0] + dx / away * least;
            z = p[1] + dz / away * least;
        }
        strikes.add(new float[]{x, z, land});
    }

    @Override
    protected void work(int t, Frame f) {
        int fuse = beat(30, 24);
        if (t >= stage.warn() - 10 && (t - stage.warn() + 10) % gap == 0) {
            for (Actor actor : stage.actors) strike(actor.pos.x, actor.pos.z, t + fuse);
            float[] r = around(stage.random.nextInt(12), 12, 3 + stage.random.nextFloat() * 7, 0.2f);
            strike(r[0], r[1], t + fuse);
        }
        if (t < stage.warn()) return;
        float[] p = place();
        boolean all = true;
        for (Actor actor : stage.actors) all &= actor.distanceXZ(p[0], p[1]) <= size;
        progress = all && t > movedAt + 16 ? progress + 1 : Math.max(0, progress - 1);
        if (progress >= hold) {
            progress = 0;
            round++;
            earthedAt = t;
            movedAt = t;
        }
    }

    @Override
    protected List<Hit> hazards(int t) {
        List<Hit> hits = new ArrayList<>();
        for (float[] s : strikes) {
            if (t >= s[2] && t < s[2] + 3) hits.add(new Hit.Circle(s[0], s[1], 1.3f, 0, 4));
        }
        return hits;
    }

    @Override
    protected boolean done() {
        return round >= rounds;
    }

    @Override
    protected void show(int t, Frame f) {
        float down = sunk(t);
        float[] p = place();
        float[] was = round == 0 ? p : places[Math.min(rounds - 1, round - 1)];
        float move = smooth((t - movedAt) / 16f);
        float x = lerp(was[0], p[0], move);
        float z = lerp(was[1], p[1], move);
        float hop = move < 1 && round > 0 ? sin(Math.PI * move) * 2.5f : 0;
        f.bone(shelter).at(x, hop - down, z);
        f.bone(mat).at(x, -down * 0.2f, z).rotY(t * 0.02);
        for (int i = 0; i < clouds.length; i++) {
            double a = Math.PI * 2 * i / clouds.length + t * 0.004;
            float r = i == 0 ? 0 : 6 + (i % 3) * 2;
            f.bone(clouds[i]).at(sin(a) * r, 10.5f + sin(t * 0.03 + i) * 0.4f + (succeeded() ? (t - succeededAt()) * 0.2f : down), cos(a) * r).rotY(a);
        }
        if (!succeeded()) {
            for (int i = 0; i < 10; i++) {
                float rx = stage.random.nextFloat() * 22 - 11;
                float rz = stage.random.nextFloat() * 22 - 11;
                f.particle("FALLING_WATER", rx, 7, rz, 3, 0.8f);
            }
            if (t % 16 == 0) f.sound("weather.rain", 0, 3, 0, 1f, 1f);
            if (progress > 0 && progress % 8 == 0) {
                f.sound("block.beacon.activate", x, 2, z, 2f, 0.6f + progress / (float) hold);
                f.particle("ELECTRIC_SPARK", x, 5, z, 15, 0.3f);
            }
        }
        for (int i = Math.max(0, strikes.size() - 24); i < strikes.size() && !succeeded(); i++) {
            float[] s = strikes.get(i);
            if (t < s[2]) {
                if (t % 4 == 0) f.warn(new Hit.Circle(s[0], s[1], 1.3f, 0, 4), 0xFFF060);
                if (t % 4 == 1) f.particle("ELECTRIC_SPARK", s[0], 0.3f, s[1], 4, 0.7f);
            } else if (t == (int) s[2]) {
                f.lightning(s[0], 0, s[1]);
                f.sound("entity.lightning_bolt.impact", s[0], 1, s[1], 2f, 1.2f);
                f.particle("FLASH", s[0], 1, s[1], 1, 0);
                f.particle("LARGE_SMOKE", s[0], 0.3f, s[1], 10, 0.6f);
            }
        }
        if (t == earthedAt && earthedAt > 0) {
            f.sound("item.trident.thunder", was[0], 4, was[1], 3f, 1.4f);
            f.lightning(was[0], 5, was[1]);
            f.particle("ELECTRIC_SPARK", was[0], 5, was[1], 80, 1.5f);
            f.notice(succeeded() ? "The storm has passed!" : "Earthed! The shelter has moved", 0x80FF80);
        }
    }

    @Override
    protected Coach goal(int t, Actor me) {
        float[] p = place();
        int index = stage.actors.indexOf(me);
        double a = index * 2.4;
        float r = stage.actors.size() < 2 ? 0 : Math.min(size - 0.9f, 1.1f);
        float x = p[0] + sin(a) * r;
        float z = p[1] + cos(a) * r;
        if (me.distanceXZ(x, z) < 0.4f) return new Coach(null, null, false, false, false, "Stay together");
        return Coach.run(x, z, "Get under the shelter");
    }
}
