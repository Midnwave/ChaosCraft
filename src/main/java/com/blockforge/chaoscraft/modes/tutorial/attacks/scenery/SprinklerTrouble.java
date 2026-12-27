package com.blockforge.chaoscraft.modes.tutorial.attacks.scenery;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.tutorial.attacks.display.Toy;
import com.blockforge.chaoscraft.modes.tutorial.attacks.display.ToyJob;

import java.util.ArrayList;
import java.util.List;

/**
 * The sports field sprinklers have gone wild and the pitch is flooding. Jump the low jets, sneak under
 * the high ones and bash each red valve until it shuts.
 */
class SprinklerTrouble extends ToyJob {
    private static final float YARD = 13f;
    private static final float RING = 7.4f;
    private static final float STAND = 3.1f;

    private final Tasks.WeakPoints valves = new Tasks.WeakPoints();
    private Bone[] posts, taps, jets, puddles;
    private float[][] at;
    private int count, hits, struckAt = -100, shutAt = -100, last = -1;
    private float spin, length;

    @Override
    protected void make() {
        count = Math.round(stage.option("sprinklers"));
        hits = Math.round(stage.option("hits"));
        spin = stage.option("jet-speed") * Math.min(1.35f, stage.speed());
        length = stage.option("jet-length") * stage.size();
        at = new float[count][];
        double turn = stage.random.nextDouble() * Math.PI * 2;
        posts = new Bone[count];
        taps = new Bone[count];
        jets = new Bone[count];
        for (int i = 0; i < count; i++) {
            float[] p = around(i, count, RING, (float) turn);
            at[i] = new float[]{p[0], p[1], stage.random.nextFloat() * 6.28f, i % 2 == 0 ? 1 : -1};
            valves.add("v" + i, p[0], 1.6f, p[1], 0.7f, hits);
            posts[i] = bone();
            Toy.round(posts[i], "polished_andesite", 0, 0, 0, 0.6f, 0.25f);
            posts[i].add(Toy.box("iron_block", 0, 1.0f, 0, 0.35f, 2.0f, 0.35f));
            posts[i].add(Toy.box("waxed_copper_block", 0, 2.1f, 0, 0.55f, 0.3f, 0.55f));
            taps[i] = bone();
            Toy.ring(taps[i], "red_concrete", 0, 0, 0, 0.5f, 10, 0.14f, 0.12f);
            taps[i].add(Toy.box("red_concrete", 0, 0, 0, 0.95f, 0.1f, 0.12f));
            taps[i].add(Toy.box("red_concrete", 0, 0, 0, 0.12f, 0.1f, 0.95f));
            jets[i] = bone();
            jets[i].add(Toy.box(i % 2 == 0 ? "blue_stained_glass" : "light_blue_stained_glass", 0, 0, length / 2, 0.3f, 0.3f, length));
            jets[i].add(Toy.box("blue_stained_glass", 0, 0, length, 0.5f, 0.5f, 0.5f));
        }
        puddles = new Bone[5];
        for (int i = 0; i < puddles.length; i++) {
            puddles[i] = bone();
            Toy.disc(puddles[i], "light_blue_stained_glass", 0, 0.04f, 0, 1.0f, 0.05f);
        }
    }

    private boolean high(int i) {
        return i % 2 == 1;
    }

    private float angle(int i, int t) {
        return at[i][2] + at[i][3] * spin * Math.max(0, t - stage.warn());
    }

    @Override
    protected float yardRadius() {
        return YARD;
    }

    @Override
    protected int window() {
        return count * (hits * 14 + 120) + 100;
    }

    @Override
    protected String task() {
        return "Bash the red valves shut";
    }

    @Override
    protected void work(int t, Frame f) {
        valves.declare(f);
    }

    @Override
    public void onStrike(String id, Actor by) {
        if (succeeded() || now < stage.warn() || !valves.strike(id, now)) return;
        struckAt = now;
        last = Integer.parseInt(id.substring(1));
        if (valves.broken(id)) shutAt = now;
    }

    @Override
    protected List<Hit> hazards(int t) {
        List<Hit> list = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            // A jet stays on until its valve is shut; the first moment builds up the pressure
            if (valves.broken("v" + i) || t < stage.warn() + 16) continue;
            float a = angle(i, t);
            float x = at[i][0];
            float z = at[i][1];
            list.add(new Hit.Lane(x, z, x + sin(a) * length, z + cos(a) * length, 0.35f,
                    high(i) ? 1.55f : 0, high(i) ? 2.4f : 0.55f));
        }
        return list;
    }

    @Override
    protected boolean done() {
        return valves.allBroken();
    }

    @Override
    protected void show(int t, Frame f) {
        float down = sunk(t);
        for (int i = 0; i < count; i++) {
            float x = at[i][0];
            float z = at[i][1];
            boolean shut = valves.broken("v" + i);
            float shake = i == last && t - struckAt < 6 ? sin(t * 3) * 0.1f : 0;
            f.bone(posts[i]).at(x + shake, -down, z);
            f.bone(taps[i]).at(x + shake, 1.6f - down, z).rotY((hits - valves.health("v" + i)) * 1.3);
            if (shut || succeeded() || t >= deadline()) {
                f.bone(jets[i]).hide();
                if (shut && t % 12 == i * 4 && !succeeded()) f.particle("DRIPPING_WATER", x, 2.2f, z, 4, 0.3f);
                continue;
            }
            float a = angle(i, t);
            float y = high(i) ? 1.95f : 0.3f;
            float out = smooth((t - stage.warn()) / 16f);
            f.bone(jets[i]).at(x, y - down, z).rotY(a).scale(1, 1, Math.max(0.15f, out));
            if (t >= stage.warn() + 16) {
                for (int k = 2; k <= 5; k += 1) {
                    float d = length * k / 5f;
                    f.particle(k == 5 ? "SPLASH" : "DRIPPING_WATER", x + sin(a) * d, y, z + cos(a) * d, 3, 0.2f);
                }
            } else if (t >= stage.warn() - 20 && t % 4 == 0) {
                f.warn(new Hit.Circle(x, z, length, 0, 0.6f), 0x50A0FF);
                f.particle("SPLASH", x, 2.3f, z, 12, 0.3f);
            }
            if (t % 20 == i * 6) f.sound("block.water.ambient", x, 1, z, 3f, 1.6f);
        }
        float flood = succeeded() ? 1 - smooth((t - succeededAt()) / 24f) : clamp01((t - stage.warn()) / (float) (deadline() - stage.warn()));
        for (int i = 0; i < puddles.length; i++) {
            float[] p = around(i, puddles.length, i == 0 ? 0 : 6, 0.9f);
            float wide = i == 0 ? 2 + flood * 4 : 1 + flood * 3;
            if (t < stage.warn() || flood <= 0.01f) f.bone(puddles[i]).hide();
            else f.bone(puddles[i]).at(p[0], flood * 0.08f + i * 0.004f, p[1]).scale(wide, 1, wide);
        }
        if (t == struckAt && last >= 0) {
            float x = at[last][0];
            float z = at[last][1];
            f.sound("block.anvil.land", x, 1.6f, z, 1f, 1.9f);
            f.particle("CRIT", x, 1.8f, z, 14, 0.3f);
        }
        if (t == shutAt && last >= 0) {
            f.sound("block.iron_trapdoor.close", at[last][0], 1.6f, at[last][1], 3f, 0.8f);
            f.particle("SPLASH", at[last][0], 2.4f, at[last][1], 40, 0.6f);
            f.notice(succeeded() ? "The pitch is saved!" : "Valve shut!", 0x80FF80);
        }
    }

    @Override
    protected Coach goal(int t, Actor me) {
        int pick = -1;
        for (int i = 0; i < count && pick < 0; i++) if (!valves.broken("v" + i)) pick = i;
        if (pick < 0) return Coach.NONE;
        float x = at[pick][0];
        float z = at[pick][1];
        float back = STAND / RING;
        Coach go = Coach.run(x - x * back, z - z * back, "Bash the red valve").lookingAt(x, z);
        return me.distanceXZ(x, z) <= 3.9f ? go.striking("v" + pick) : go;
    }
}
