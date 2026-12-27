package com.blockforge.chaoscraft.modes.fluffy.attacks.scenery;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.fluffy.attacks.dodge.FluffyShapes;
import com.blockforge.chaoscraft.modes.fluffy.attacks.kit.FluffyYard;
import com.blockforge.chaoscraft.modes.fluffy.attacks.kit.Rehearsal;

/**
 * You are standing in the popcorn pan and the heat is on. Kernels rattle before they burst into great
 * fluffy puffs, and now and then somebody shakes the pan.
 */
final class PopcornPan extends FluffyYard {
    private static final int POOL = 40;

    private Bone pan, butter;
    private Bone[] kernels, puffs;
    private final float[][] pops = new float[POOL][];
    private int per, every, end, rattle, used, volleys;

    @Override
    protected float yard() {
        return 10;
    }

    @Override
    protected void make() {
        per = Math.round(stage.option("per-volley"));
        every = Math.max(12, beat(stage.option("every")));
        end = stage.warn() + beat(stage.option("active-ticks"));
        rattle = Math.max(22, beat(28));

        pan = bone();
        FluffyShapes.ring(pan, "black_concrete", 0, 0.6f, 0, 10.6f, 32, 0.5f, 1.3f);
        FluffyShapes.ring(pan, "iron_block", 0, 1.3f, 0, 10.65f, 32, 0.65f, 0.16f);
        FluffyShapes.add(pan, "black_concrete", 0, 1.0f, -13.6f, 1.3f, 0.45f, 5.6f);
        FluffyShapes.add(pan, "dark_oak_planks", 0, 1.0f, -17.4f, 1.6f, 0.7f, 2.4f);
        butter = bone();
        FluffyShapes.disc(butter, "yellow_concrete", 0, 0.03f, 0, 1.5f, 0.06f);
        FluffyShapes.add(butter, "yellow_wool", 0.2f, 0.35f, -0.2f, 1.1f, 0.6f, 0.8f);

        kernels = new Bone[POOL];
        puffs = new Bone[POOL];
        for (int i = 0; i < POOL; i++) {
            kernels[i] = bone();
            FluffyShapes.add(kernels[i], "gold_block", 0, 0.2f, 0, 0.36f, 0.4f, 0.36f);
            FluffyShapes.add(kernels[i], "white_concrete", 0, 0.45f, 0, 0.18f, 0.12f, 0.18f);
            // Lumpy popcorn: a few cubes turned every which way
            puffs[i] = bone();
            String fluff = i % 3 == 0 ? "bone_block" : "white_wool";
            puffs[i].add(FluffyShapes.box(fluff, 0, 0.8f, 0, 1.05f, 1.05f, 1.05f).rotY(0.4));
            puffs[i].add(FluffyShapes.box(fluff, 0, 0.8f, 0, 1.0f, 1.0f, 1.0f).rotX(0.8).rotZ(0.8));
            puffs[i].add(FluffyShapes.box("white_wool", 0.55f, 1.25f, 0.2f, 0.7f, 0.7f, 0.7f).rotZ(0.7));
            puffs[i].add(FluffyShapes.box("white_wool", -0.5f, 1.1f, -0.3f, 0.75f, 0.75f, 0.75f).rotX(0.6));
            FluffyShapes.add(puffs[i], "yellow_terracotta", 0.1f, 0.15f, 0.1f, 0.5f, 0.3f, 0.5f);
        }
    }

    private Rehearsal roomy;

    /** The shake shoves you about, so the dodge keeps a little to spare round every kernel. */
    @Override
    public Coach coach(int t, Actor me) {
        if (roomy == null) {
            roomy = new Rehearsal(k -> at(k).stream().map(hit -> hit instanceof Hit.Circle c
                    ? new Hit.Circle(c.x(), c.z(), c.radius() + 0.25f, c.yMin(), c.yMax()) : hit).toList());
        }
        return roomy.coach(t, me, fence(t));
    }

    /** The pan's own rim is the edge. */
    @Override
    protected void edge(Bone bone) {}

    @Override
    public int duration() {
        return end + rattle + 30;
    }

    private void volley(int t, Frame f) {
        float r = 1.35f * size;
        int burst = t + rattle;
        for (int i = 0; i < per; i++) {
            float x, z;
            if (i < stage.actors.size()) {
                float[] you = aim(stage.actors.get(i), 0.4f);
                x = you[0];
                z = you[1];
            } else {
                double a = stage.random.nextDouble() * Math.PI * 2;
                float far = (float) Math.sqrt(stage.random.nextDouble()) * (yard() - 1);
                x = sin(a) * far;
                z = cos(a) * far;
            }
            pops[used++ % POOL] = new float[]{x, z, burst + (i % 3) * 2};
            plan(burst + (i % 3) * 2, burst + (i % 3) * 2 + 3, new Hit.Circle(x, z, r, 0, 3));
        }
        // Every fourth go the whole pan gets a shake
        if (++volleys % 4 == 0) {
            f.notice("Pan shake!", 0xFFC000);
            f.sound("block.anvil.land", 0, 1, -12, 2f, 0.6f);
        }
    }

    @Override
    protected void play(int t, Frame f) {
        float rise = smooth(t / 16f);
        boolean shaking = volleys > 0 && volleys % 4 == 0 && (t - stage.warn()) % every < 8;
        float jolt = shaking ? sin(t * 2.6) * 0.5f : 0;
        f.bone(pan).at(jolt, -2 * (1 - rise), 0);
        f.bone(butter).at(sin(t * 0.02) * 5, 0, cos(t * 0.027) * 5).rotY(t * 0.01).scale(rise);
        if (shaking) {
            float side = volleys % 8 == 0 ? 0.11f : -0.11f;
            for (Actor actor : stage.actors) f.push(actor.pos.x, actor.pos.z, 0.5f, side, 0, 0);
        }
        int since = t - stage.warn();
        if (since >= -12 && (since + 12) % every == 0 && t + rattle < end + rattle / 2) volley(t, f);

        for (int i = 0; i < POOL; i++) {
            float[] pop = pops[i];
            if (pop == null || t > pop[2] + 24) {
                f.bone(kernels[i]).hide();
                f.bone(puffs[i]).hide();
                continue;
            }
            float left = pop[2] - t;
            Frame.State kernel = f.bone(kernels[i]);
            Frame.State puff = f.bone(puffs[i]);
            if (left > 0) {
                puff.hide();
                float urge = 1 - left / rattle;
                kernel.at(pop[0] + sin(t * 2.3 + i) * 0.14f * urge, Math.abs(sin(t * 1.4 + i)) * 0.5f * urge,
                        pop[1]).rotY(t * 0.3 * urge).scale(1 + urge);
                if (t % 4 == 0) {
                    f.warn(new Hit.Circle(pop[0], pop[1], 1.35f * size, 0, 3), 0xFF9000);
                    f.particle("SMOKE", pop[0], 0.2f, pop[1], 2, 0.2f);
                }
            } else {
                kernel.hide();
                float grow = -left < 4 ? 0.5f + -left * 0.3f : -left < 14 ? 1.25f : 1.25f - (-left - 14) * 0.11f;
                puff.at(pop[0], 0, pop[1]).rotY(i).scale(Math.max(0.05f, grow * size));
                if (t == (int) pop[2]) {
                    f.sound("entity.firework_rocket.blast", pop[0], 1, pop[1], 2f, 1.5f + (i % 4) * 0.1f);
                    f.particle("FIREWORK", pop[0], 1.2f, pop[1], 14, 0.3f);
                }
            }
        }
        if (t % 5 == 0 && t < end) {
            double a = t * 2.3;
            f.particle("SMOKE", sin(a) * 6, 0.2f, cos(a) * 6, 5, 1.6f);
            if (t % 20 == 0) f.sound("block.fire.ambient", 0, 0, 0, 3f, 1.4f);
        }
    }
}
