package com.blockforge.chaoscraft.modes.tutorial.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

/**
 * The yard is a clock face and its hand sweeps round at ankle height: jump it. Every so often the
 * cuckoo rattles its doors; look at it when it pops out, or it shrieks at your back.
 */
class CuckooClock extends Lesson {
    private static final float Z = 4f;
    private static final float INNER = 1.6f;
    private static final float HOUSE = 11f;

    private Bone face, hand, house, doorLeft, doorRight, bird, pendulum;
    private float reach, step;
    private int[] pops;
    private float[] angles;
    private int turnAt, pause;

    @Override
    protected void build() {
        reach = stage.option("face-size") * stage.size();
        step = (float) (Math.PI * 2 / beat(stage.option("turn-ticks"), 62));
        int count = Math.round(stage.option("pops"));
        int every = beat(90, 62);
        pops = new int[count];
        for (int i = 0; i < count; i++) pops[i] = stage.warn() + 30 + i * every + stage.random.nextInt(16);

        // The hand stops with a clunk partway through and comes back the other way
        turnAt = stage.warn() + (duration() - stage.warn()) / 2;
        pause = beat(24, 16);
        float way = stage.random.nextBoolean() ? 1 : -1;
        float angle = way * -1.9f;
        angles = new float[duration() + 2];
        for (int t = 0; t < angles.length; t++) {
            angles[t] = angle;
            if (t >= stage.warn() && !stopped(t)) angle += t < turnAt ? way * step : -way * step;
        }

        face = bone();
        for (Part part : Shapes.ring("gold_block", reach + 0.35f, 40, 0.3f, 0.06f, 0.03f)) face.add(part.ghost());
        for (int i = 0; i < 12; i++) {
            double a = Math.PI * 2 * i / 12;
            float r = reach - 0.7f;
            face.add(Props.box("black_concrete", sin(a) * r, 0.03f, Z + cos(a) * r, 0.22f, 0.05f, 0.9f).rotY(a));
        }
        face.parts.stream().limit(40).forEach(p -> p.center.z += Z);
        // Points along +z
        hand = bone();
        float length = reach - INNER;
        hand.add(Props.box("dark_oak_planks", 0, 0.22f, INNER + length / 2, 0.3f, 0.3f, length));
        hand.add(Props.box("red_concrete", 0, 0.22f, reach - 0.3f, 0.7f, 0.32f, 0.5f).rotY(Math.PI / 4));
        for (int i = 0; i < 4; i++) {
            hand.add(Props.box("gold_block", 0, 0.38f, INNER + (i + 0.5f) * length / 4, 0.34f, 0.08f, 0.2f));
        }
        for (Part part : Shapes.disc("polished_blackstone", INNER - 0.5f, 0.6f, 0.3f, 4)) hand.add(part.ghost());

        float hz = Z - HOUSE;
        house = bone();
        house.add(Props.box("spruce_planks", 0, 3.4f, hz, 5f, 4.4f, 1.2f));
        house.add(Props.box("stripped_spruce_log", -2.5f, 3.4f, hz, 0.4f, 4.6f, 1.4f));
        house.add(Props.box("stripped_spruce_log", 2.5f, 3.4f, hz, 0.4f, 4.6f, 1.4f));
        for (int k = -1; k <= 1; k += 2) {
            house.add(Props.beam("dark_oak_planks", k * 3.1f, 5.3f, hz, 0, 7.8f, hz, 0.55f));
            house.add(Props.box("dark_oak_leaves", k * 2.9f, 4.8f, hz + 0.5f, 0.9f, 0.9f, 0.6f));
            house.add(Props.beam("iron_chain[axis=z]", k * 1.4f, 1.2f, hz + 0.4f, k * 1.4f, 0.4f, hz + 0.4f, 0.4f));
            house.add(Props.box("spruce_log", k * 1.4f, 0.35f, hz + 0.4f, 0.55f, 0.7f, 0.55f));
        }
        house.add(Props.box("white_concrete", 0, 2.6f, hz + 0.62f, 1.9f, 1.9f, 0.08f));
        house.add(Props.box("black_concrete", 0, 2.9f, hz + 0.7f, 0.12f, 0.8f, 0.05f));
        house.add(Props.box("black_concrete", 0.3f, 2.6f, hz + 0.7f, 0.7f, 0.12f, 0.05f));
        house.add(Props.box("black_concrete", 0, 4.6f, hz + 0.58f, 1.6f, 1.4f, 0.1f));
        doorLeft = bone().add(Props.box("stripped_oak_wood", 0.4f, 0, 0, 0.8f, 1.4f, 0.12f));
        doorRight = bone().add(Props.box("stripped_oak_wood", -0.4f, 0, 0, 0.8f, 1.4f, 0.12f));
        bird = bone();
        bird.add(Props.box("yellow_wool", 0, 0, 0, 0.9f, 0.8f, 1.0f));
        bird.add(Props.box("yellow_wool", 0, 0.55f, 0.3f, 0.65f, 0.55f, 0.65f));
        bird.add(Props.box("orange_concrete", 0, 0.5f, 0.75f, 0.24f, 0.2f, 0.36f));
        for (int k = -1; k <= 1; k += 2) {
            bird.add(Props.box("black_concrete", k * 0.18f, 0.66f, 0.64f, 0.12f, 0.14f, 0.05f));
            bird.add(Props.box("orange_wool", k * 0.55f, 0.05f, -0.1f, 0.2f, 0.45f, 0.7f));
        }
        pendulum = bone();
        pendulum.add(Props.box("stripped_spruce_log", 0, -0.5f, 0, 0.14f, 1f, 0.14f));
        pendulum.add(Props.box("gold_block", 0, -1.1f, 0, 0.7f, 0.7f, 0.2f));
        rail(fence(0));
    }

    @Override
    public Fence fence(int t) {
        return Fence.ring(0, Z, INNER, reach);
    }

    private boolean stopped(int t) {
        return t >= turnAt && t < turnAt + pause;
    }

    @Override
    public int duration() {
        return pops[pops.length - 1] + 40;
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>(2);
        if (!stopped(t)) {
            hits.add(new Hit.Sector(0, Z, INNER, reach, angles[t - 1], angles[t], 0, 0.45f));
        }
        for (int pop : pops) {
            if (t >= pop && t < pop + 3) hits.add(new Hit.Unseen(0, Z - HOUSE, 0, Z, 20));
        }
        return hits;
    }

    @Override
    protected void show(int t, Frame f) {
        float rise = smooth(t / 20f);
        float hz = Z - HOUSE;
        f.bone(face).at(0, -0.1f * (1 - rise), 0);
        f.bone(house).at(0, -9 * (1 - rise), 0);
        float angle = angles[Math.min(angles.length - 1, t)];
        f.bone(hand).at(0, -1.2f * (1 - rise), Z).rotY(angle);
        float out = 0;
        float shake = 0;
        for (int pop : pops) {
            if (t >= pop - 24 && t < pop) shake = sin(t * 2) * 0.2f;
            if (t >= pop - 3 && t < pop + 18) out = clamp01((t - pop + 3) / 3f) * (1 - smooth((t - pop - 8) / 10f));
            if (t == pop - 24) {
                f.sound("block.wooden_trapdoor.open", 0, 4, hz, 3f, 0.8f);
                f.notice("Look at the cuckoo!", 0xFFD040);
            }
            if (t == pop - 12) f.sound("block.wooden_trapdoor.close", 0, 4, hz, 3f, 1.2f);
            if (t == pop) {
                f.sound("block.note_block.flute", 0, 4, hz, 3f, 2f);
                f.sound("entity.parrot.ambient", 0, 4, hz, 3f, 1.4f);
                f.particle("NOTE", 0, 6, hz + 2, 8, 1f);
            }
            if (t == pop + 8) f.sound("block.note_block.flute", 0, 4, hz, 3f, 1.5f);
        }
        f.bone(doorLeft).at(-0.8f, 4.6f - 9 * (1 - rise), hz + 0.68f + shake * 0.1f).rotY(-out * 2);
        f.bone(doorRight).at(0.8f, 4.6f - 9 * (1 - rise), hz + 0.68f - shake * 0.1f).rotY(out * 2);
        f.bone(bird).at(0, 4.4f - 9 * (1 - rise), hz + out * 2.2f).scale(Math.max(0.01f, out));
        if (out <= 0) hide(f, bird);
        f.bone(pendulum).at(0, 1.3f - 9 * (1 - rise), hz + 0.8f).rotZ(sin(t * 0.2) * 0.5f);
        if (t % 10 == 0) f.sound("block.note_block.hat", 0, 2, Z, 1.5f, t % 20 == 0 ? 1.2f : 0.9f);
        if (t == turnAt) {
            f.sound("block.iron_door.close", 0, 1, Z, 3f, 0.7f);
            f.notice("The hand is turning back!", 0xFFD040);
        }
        if (t == turnAt + pause - 8) f.sound("block.lever.click", 0, 1, Z, 3f, 0.6f);
        if (t >= stage.warn() && !stopped(t) && t % 2 == 0) {
            f.particle("WAX_ON", sin(angle) * reach, 0.3f, Z + cos(angle) * reach, 3, 0.15f);
        }
        if (t == duration() - 14) f.sound("entity.player.levelup", 0, 1, 0, 1.5f, 1.4f);
    }

    @Override
    public int immunityTicks() {
        return 14;
    }
}
