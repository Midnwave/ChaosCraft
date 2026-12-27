package com.blockforge.chaoscraft.modes.tutorial.attacks.scenery;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.tutorial.attacks.display.Toy;
import com.blockforge.chaoscraft.modes.tutorial.attacks.display.ToyJob;

import java.util.ArrayList;
import java.util.List;

/**
 * A giant sunflower is fast asleep. Stand in the one wandering sunbeam to wake it, while a sulky cloud
 * pelts the garden with hail.
 */
class WakeTheSunflower extends ToyJob {
    private static final int PETALS = 12;
    private static final int STONES = 10;
    private static final float HEAD = 6.2f;

    private Bone stem, head, beam, ring, cloud;
    private Bone[] petals, stones, grass;
    private int need, lit, gap, fuse, wokeAt = -100;
    private float beamSize, drift, phaseX, phaseZ;
    private boolean shining;
    private final List<float[]> hail = new ArrayList<>();

    @Override
    protected void make() {
        need = Math.round(stage.option("sun-ticks"));
        beamSize = stage.option("beam-size") * stage.size();
        drift = stage.option("drift") * stage.speed();
        gap = beat(stage.option("hail-gap"), 20);
        fuse = beat(30, 24);
        phaseX = stage.random.nextFloat() * 6.28f;
        phaseZ = stage.random.nextFloat() * 6.28f;

        stem = bone();
        stem.add(Toy.beam("green_concrete", 0, 0, 0, 0.3f, 3.2f, 0, 0.55f));
        stem.add(Toy.beam("green_concrete", 0.3f, 3.2f, 0, 0, HEAD - 0.6f, -0.2f, 0.5f));
        stem.add(Toy.box("lime_concrete", 1.4f, 2.4f, 0, 2.2f, 0.18f, 1.0f).rotZ(0.35));
        stem.add(Toy.box("lime_concrete", -1.1f, 3.8f, 0, 2.0f, 0.18f, 0.9f).rotZ(-0.4));
        head = bone();
        Toy.wheel(head, "brown_wool", 0, 0, 0, 1.5f, 0.5f);
        Toy.wheel(head, "brown_concrete", 0, 0, -0.2f, 1.1f, 0.3f);
        for (int k = -1; k <= 1; k += 2) head.add(Toy.box("black_concrete", k * 0.55f, 0.35f, -0.42f, 0.45f, 0.12f, 0.08f));
        head.add(Toy.box("black_concrete", 0, -0.4f, -0.42f, 0.8f, 0.14f, 0.08f));
        petals = new Bone[PETALS];
        for (int i = 0; i < PETALS; i++) {
            petals[i] = bone();
            petals[i].add(Toy.box(i % 2 == 0 ? "yellow_concrete" : "orange_concrete", 0, 0.75f, 0, 0.7f, 1.5f, 0.16f));
            petals[i].add(Toy.box("yellow_concrete", 0, 1.65f, 0, 0.4f, 0.45f, 0.14f));
        }
        ring = bone();
        Toy.ring(ring, "yellow_concrete", 0, 0.09f, 0, beamSize, 20, 0.2f, 0.08f);
        beam = bone();
        beam.add(Toy.box("yellow_stained_glass", 0, 5.5f, 0, 0.35f, 11, 0.35f));
        cloud = bone();
        cloud.add(Toy.box("light_gray_wool", 0, 0, 0, 4.0f, 1.2f, 2.6f));
        cloud.add(Toy.box("gray_wool", -1.6f, -0.2f, 0.4f, 2.2f, 1.0f, 1.8f));
        cloud.add(Toy.box("gray_wool", 1.7f, 0.1f, -0.3f, 2.2f, 1.3f, 2.0f));
        for (int k = -1; k <= 1; k += 2) {
            cloud.add(Toy.box("black_concrete", k * 0.8f, -0.05f, -1.32f, 0.4f, 0.4f, 0.08f));
            cloud.add(Toy.box("black_concrete", k * 0.8f, 0.35f, -1.33f, 0.8f, 0.14f, 0.08f).rotZ(k * 0.4));
        }
        stones = new Bone[STONES];
        for (int i = 0; i < STONES; i++) {
            stones[i] = bone();
            Toy.ball(stones[i], "packed_ice", 0, 0, 0, 0.6f);
        }
        grass = new Bone[10];
        for (int i = 0; i < grass.length; i++) {
            grass[i] = bone();
            grass[i].add(Toy.box("short_grass", 0, 0.5f, 0, 1, 1, 1));
            grass[i].add(Toy.box(i % 2 == 0 ? "dandelion" : "cornflower", 0.8f, 0.4f, 0.3f, 0.8f, 0.8f, 0.8f));
        }
    }

    @Override
    protected float yardRadius() {
        return 13;
    }

    @Override
    protected int window() {
        // The time in the sun does not shrink with speed, so the time allowed barely does either
        return Math.round((need * 2.2f + 160) * stage.speed());
    }

    @Override
    protected String task() {
        return "Stand in the sunbeam";
    }

    /** Where the sunbeam is. */
    private float[] sun(int t) {
        float u = Math.max(0, t - stage.warn()) * drift;
        return new float[]{4.8f * sin(phaseX + u * 0.7f), -0.5f + 4f * sin(phaseZ + u)};
    }

    @Override
    protected void work(int t, Frame f) {
        float[] s = sun(t);
        if (t >= stage.warn() - 6 && (t - stage.warn() + 6) % gap == 0) {
            // Turn and turn about: one on a player, then one beside the path of the beam
            if (hail.size() % 2 == 0) {
                Actor p = stage.actors.get(stage.random.nextInt(stage.actors.size()));
                hail.add(new float[]{p.pos.x + p.velocity.x * fuse * 0.2f, p.pos.z + p.velocity.z * fuse * 0.2f, t + fuse});
            } else {
                float[] later = sun(t + fuse);
                double a = stage.random.nextDouble() * Math.PI * 2;
                float r = 2 + stage.random.nextFloat() * 4;
                hail.add(new float[]{later[0] + sin(a) * r, later[1] + cos(a) * r, t + fuse});
            }
        }
        shining = false;
        if (t < stage.warn()) return;
        for (Actor actor : stage.actors) shining |= actor.distanceXZ(s[0], s[1]) <= beamSize;
        if (shining) lit++;
    }

    @Override
    protected List<Hit> hazards(int t) {
        List<Hit> hits = new ArrayList<>();
        for (float[] h : hail) {
            if (t >= h[2] && t < h[2] + 3) hits.add(new Hit.Circle(h[0], h[1], 1.1f, 0, 2.5f));
        }
        return hits;
    }

    @Override
    protected boolean done() {
        return lit >= need;
    }

    @Override
    protected void show(int t, Frame f) {
        float down = sunk(t);
        float open = Math.min(1, lit / (float) need);
        float droop = (1 - open) * 0.9f;
        f.bone(stem).at(0, -down, 11.5f);
        float headY = HEAD - droop * 0.9f - down;
        float headZ = 11.3f - droop * 0.5f;
        f.bone(head).at(0, headY, headZ).rotX(droop);
        for (int i = 0; i < PETALS; i++) {
            double a = Math.PI * 2 * i / PETALS;
            float wave = succeeded() ? sin(t * 0.3 + i) * 0.1f : 0;
            f.bone(petals[i]).at(sin(a) * 1.35f, headY + cos(a) * 1.35f * cos(droop), headZ - cos(a) * 1.35f * sin(droop) + 0.1f)
                    .rotX(droop + (1 - open) * 0.7f * cos(a) + wave).rotZ(-a).scale(0.45f + open * 0.55f);
        }
        for (int i = 0; i < grass.length; i++) {
            double a = Math.PI * 2 * i / grass.length + 0.3;
            f.bone(grass[i]).at(sin(a) * 10.5f, -down * 0.3f, cos(a) * 10.5f).rotY(a).scale(1, 1 + open, 1);
        }
        float[] s = sun(t);
        float up = succeeded() ? smooth((t - succeededAt()) / 20f) * 14 : 0;
        f.bone(cloud).at(sin(t * 0.02) * 6, 10.5f + down + up, cos(t * 0.02) * 4).rotY(sin(t * 0.02) * 0.4);
        if (succeeded()) {
            f.bone(ring).hide();
            f.bone(beam).hide();
            if (t % 6 == 0) f.particle("HAPPY_VILLAGER", 0, 6, 10, 10, 2f);
        } else {
            f.bone(ring).at(s[0], 0, s[1]).rotY(t * 0.04);
            f.bone(beam).at(s[0], 0, s[1]).rotY(t * 0.1).scale(shining ? 1.8f : 1, 1, shining ? 1.8f : 1);
            f.dust(0xFFF080, s[0], 2 + sin(t * 0.2) * 1.5f, s[1], 6, 0.7f, 1.2f);
            if (shining && t % 3 == 0) f.particle("END_ROD", s[0], 0.5f, s[1], 4, beamSize * 0.5f);
            if (shining && t % 10 == 0) f.sound("block.note_block.flute", s[0], 2, s[1], 2f, 0.7f + open);
        }
        if (!succeeded() && t % 50 == 30 && open < 0.5f) f.sound("entity.fox.sleep", 0, 5, 11, 3f, 0.7f);
        for (int i = 0; i < STONES; i++) f.bone(stones[i]).hide();
        for (int i = hail.size() - 1; i >= 0 && !succeeded(); i--) {
            float[] h = hail.get(i);
            int left = (int) h[2] - t;
            if (left > fuse + 3 || left < -4) continue;
            if (left > 0) {
                f.bone(stones[i % STONES]).at(h[0], 0.5f + Math.min(left, 24) * 0.42f, h[1]).rotY(t * 0.3).rotX(t * 0.2);
                if (t % 4 == 0) f.warn(new Hit.Circle(h[0], h[1], 1.1f, 0, 2.5f), 0x90D0FF);
                if (t % 3 == 0) f.particle("SNOWFLAKE", h[0], 0.2f, h[1], 2, 0.6f);
            } else if (left == 0) {
                f.sound("block.glass.break", h[0], 0.5f, h[1], 2f, 1.2f);
                f.particle("SNOWFLAKE", h[0], 0.6f, h[1], 30, 0.9f);
                f.particle("POOF", h[0], 0.3f, h[1], 8, 0.5f);
            }
        }
        if (succeeded() && wokeAt < 0) {
            wokeAt = t;
            f.sound("entity.fox.screech", 0, 5, 11, 1f, 1.8f);
            f.sound("block.amethyst_block.chime", 0, 4, 8, 4f, 1.2f);
            f.notice("Good morning, sunshine!", 0x80FF80);
            Toy.confetti(f, 0, 6, 9, 25);
        }
    }

    @Override
    protected Coach goal(int t, Actor me) {
        float[] s = sun(t + 6);
        if (stage.actors.indexOf(me) > 0) s[0] += 0.6f;
        return Coach.run(s[0], s[1], "Follow the sunbeam");
    }
}
