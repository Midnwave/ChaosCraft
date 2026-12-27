package com.blockforge.chaoscraft.modes.tutorial.attacks.display;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.List;

/**
 * A donkey piñata whirls round a party pole, trailing a long crepe streamer along the floor. Stand
 * where it passes, whack it, and jump the streamer. Every third whack sends it the other way.
 */
class PinataParty extends ToyJob {
    private static final float MAST_Z = 4.8f;

    private final Tasks.WeakPoints pinata = new Tasks.WeakPoints();
    private Bone pole, arm, donkey, streamer;
    private Bone[] candy;
    private float orbit, spin, angleAt;
    private int since, dir = 1, hits, needed, burstAt = -1;
    private boolean whacked;

    @Override
    protected void make() {
        needed = Math.round(stage.option("hits"));
        orbit = stage.option("orbit");
        spin = 0.045f * stage.option("spin") * stage.speed();
        since = stage.warn();
        dir = stage.random.nextBoolean() ? 1 : -1;
        pinata.add("pinata", 0, 1.3f, MAST_Z + orbit, 0.8f, needed);

        pole = bone();
        for (int i = 0; i < 6; i++) {
            pole.add(Toy.box(i % 2 == 0 ? "red_concrete" : "white_concrete", 0, 0.35f + i * 0.7f, MAST_Z, 0.4f, 0.7f, 0.4f));
        }
        Toy.disc(pole, "stripped_oak_wood", 0, 0.05f, MAST_Z, 1, 0.2f);
        Toy.ball(pole, "gold_block", 0, 4.5f, MAST_Z, 0.3f);
        // The arm and rope turn with the piñata; built along +z from the pole
        arm = bone();
        arm.add(Toy.beam("stripped_dark_oak_log", 0, 4.3f, 0, 0, 4.3f, orbit, 0.22f));
        for (int i = 0; i < 3; i++) {
            arm.add(Toy.box("iron_chain[axis=y]", 0, 3.9f - i * 0.7f, orbit, 0.3f, 0.7f, 0.3f));
        }
        // The donkey faces +x of its own bone, which is the way it is swung
        donkey = bone();
        String[] stripes = {"pink_wool", "yellow_wool", "lime_wool", "light_blue_wool", "orange_wool"};
        for (int i = 0; i < 5; i++) {
            donkey.add(Toy.box(stripes[i], -0.6f + i * 0.3f, 0, 0, 0.3f, 0.75f, 0.7f));
        }
        donkey.add(Toy.box("magenta_wool", 0.8f, 0.45f, 0, 0.45f, 0.75f, 0.45f));
        donkey.add(Toy.box("yellow_wool", 1.0f, 0.85f, 0, 0.75f, 0.45f, 0.46f));
        donkey.add(Toy.box("pink_wool", 1.42f, 0.8f, 0, 0.14f, 0.36f, 0.4f));
        for (int k = -1; k <= 1; k += 2) {
            donkey.add(Toy.box("orange_wool", 0.8f, 1.25f, k * 0.17f, 0.14f, 0.42f, 0.14f));
            donkey.add(Toy.box("black_wool", 1.1f, 0.98f, k * 0.24f, 0.12f, 0.12f, 0.04f));
            donkey.add(Toy.box("light_blue_wool", -0.55f, -0.62f, k * 0.24f, 0.2f, 0.55f, 0.2f));
            donkey.add(Toy.box("lime_wool", 0.55f, -0.62f, k * 0.24f, 0.2f, 0.55f, 0.2f));
        }
        donkey.add(Toy.beam("pink_wool", -0.75f, 0.2f, 0, -1.2f, -0.45f, 0, 0.14f));
        // A streamer on the floor from the pole out past the piñata, along +z
        streamer = bone();
        float end = orbit + 2.8f;
        int pieces = 14;
        for (int i = 0; i < pieces; i++) {
            float from = 0.5f + i * (end - 0.5f) / pieces;
            float to = from + (end - 0.5f) / pieces;
            String colour = i % 2 == 0 ? "pink_wool" : "white_wool";
            streamer.add(Toy.beam(colour, (i % 2) * 0.14f - 0.07f, 0.2f, from, ((i + 1) % 2) * 0.14f - 0.07f, 0.2f, to, 0.2f));
        }
        candy = new Bone[10];
        for (int i = 0; i < candy.length; i++) {
            candy[i] = bone().add(Toy.box(Toy.BRIGHT[i % Toy.BRIGHT.length], 0, 0, 0, 0.3f, 0.3f, 0.3f));
        }
    }

    @Override
    protected float yardRadius() {
        return 10;
    }

    @Override
    protected int window() {
        return 240 + needed * 50;
    }

    @Override
    protected String task() {
        return "Whack the piñata, jump the streamer";
    }

    private float angle(int t) {
        return angleAt + dir * spin * Math.max(0, t - since);
    }

    private float[] at(int t) {
        float a = angle(t);
        return new float[]{sin(a) * orbit, MAST_Z + cos(a) * orbit};
    }

    @Override
    protected List<Hit> hazards(int t) {
        float a = angle(t);
        float[] p = at(t);
        float end = orbit + 2.8f;
        Hit bonk = new Hit.Circle(p[0], p[1], 0.75f, 0.5f, 2.3f);
        // While it wobbles before turning back, the streamer hangs clear of the floor
        if (t < since) return List.of(bonk);
        return List.of(bonk,
                new Hit.Lane(sin(a) * 0.6f, MAST_Z + cos(a) * 0.6f, sin(a) * end, MAST_Z + cos(a) * end, 0.35f, 0, 0.45f));
    }

    @Override
    public void onStrike(String id, Actor by) {
        if (pinata.strike(id, now)) {
            whacked = true;
            hits++;
            if (hits % 3 == 0 && hits < needed) {
                // It stops and wobbles, then swings back the other way
                angleAt = angle(now);
                since = Math.max(now, stage.warn()) + 24;
                dir = -dir;
            }
        }
    }

    @Override
    protected boolean done() {
        return pinata.allBroken();
    }

    @Override
    protected void show(int t, Frame f) {
        float a = angle(t);
        float[] p = at(t);
        float y = 1.3f + sin(t * 0.2) * 0.1f - sunk(t);
        pinata.move("pinata", p[0], 1.3f, p[1]);
        f.bone(pole).at(0, -sunk(t), 0);
        if (succeeded()) {
            if (burstAt < 0) {
                burstAt = t;
                f.sound("entity.firework_rocket.large_blast", p[0], 2, p[1], 3f, 1.2f);
                Toy.confetti(f, p[0], 1.6f, p[1], 25);
            }
            hide(f, donkey, streamer);
            f.bone(arm).at(0, 0, MAST_Z).rotY(a);
            int fall = t - burstAt;
            for (int i = 0; i < candy.length; i++) {
                double c = Math.PI * 2 * i / candy.length;
                float u = Math.min(1, fall / 18f);
                f.bone(candy[i]).at(p[0] + sin(c) * u * 2.5f, Math.max(0.15f, 1.4f + 3 * u - 4.4f * u * u), p[1] + cos(c) * u * 2.5f)
                        .rotY(c + fall * 0.1);
            }
            if (fall < 20) f.prop("cookie", "item:cookie", p[0], 1.6f + fall * 0.05f, p[1], fall * 20, 1.2f);
            return;
        }
        hide(f, candy);
        if (t < deadline()) pinata.declare(f);
        f.bone(arm).at(0, -sunk(t), MAST_Z).rotY(a);
        float yaw = (float) a;
        f.bone(donkey).at(p[0], y, p[1]).rotY(dir > 0 ? yaw : yaw + Math.PI).rotZ(sin(t * 0.3) * 0.1f);
        float lifted = t < since && since > stage.warn() ? 0.9f : 0;
        f.bone(streamer).at(0, lifted - sunk(t), MAST_Z).rotY(a);
        if (whacked) {
            whacked = false;
            f.sound("entity.armor_stand.hit", p[0], 1.3f, p[1], 3f, 0.9f);
            f.sound("block.note_block.xylophone", p[0], 1.3f, p[1], 3f, 0.8f + hits * 0.08f);
            Toy.confetti(f, p[0], 1.5f, p[1], 6);
            f.notice(hits >= needed ? "It bursts!" : "Whacks left: " + (needed - hits), 0x80FF80);
        }
        if (t == 2) f.sound("block.note_block.flute", 0, 3, MAST_Z, 3f, 1.2f);
        if (t >= stage.warn() && t % 12 == 0 && t < deadline()) {
            f.sound("block.wool.step", p[0], 1, p[1], 2f, 0.8f);
            f.dust(Toy.SPARKS[(t / 12) % 8], p[0], 0.5f, p[1], 4, 0.4f, 1.2f);
        }
    }

    @Override
    protected Coach goal(int t, Actor me) {
        float radius = orbit + 1.9f;
        float x = 0;
        float z = MAST_Z - radius;
        Coach go = Coach.run(x, z, "Stand by the piñata's path");
        float[] p = at(t);
        if (t >= stage.warn() && me.distanceXZ(p[0], p[1]) <= 3.6f) {
            return go.lookingAt(p[0], p[1]).striking("pinata").saying("Whack it!");
        }
        return go;
    }
}
