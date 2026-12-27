package com.blockforge.chaoscraft.modes.corruption.attacks.display;

import com.blockforge.chaoscraft.api.rig.*;

/**
 * A pipe organ grown out of sculk plays a tune on its floor keys. Strike the keys back in the same
 * order, while its low notes roll over the floor and its high ones pass at head height.
 */
public class ShriekOrgan extends BlightJob {
    private static final float OZ = 9;
    private static final String[] COLOURS = {"crying_obsidian", "warped_wart_block", "nether_wart_block",
            "ochre_froglight", "verdant_froglight", "pearlescent_froglight"};
    private static final int[] GLOW = {0x9B30FF, 0x30C0A0, 0xE0203C, 0xFFB030, 0x9CE03C, 0xFFB0FF};

    private int keys, notes, step, progress, struckAt = -100, wrongAt = -100, rung;
    private int[] tune;
    private float[][] key;
    private Bone[] pads, pipes, lamps, waves;
    private Bone cabinet;

    @Override
    protected void make() {
        keys = Math.round(stage.option("keys"));
        notes = Math.round(stage.option("notes"));
        step = Math.max(8, ticks(13));
        tune = new int[notes];
        for (int i = 0; i < notes; i++) {
            int k = stage.random.nextInt(keys - (i > 0 ? 1 : 0));
            if (i > 0 && k >= tune[i - 1]) k++;
            tune[i] = k;
        }
        cabinet = bone();
        cabinet.add(Rot.box("sculk", 0, 0.9f, 0, 7.4f, 1.8f, 1.6f));
        cabinet.add(Rot.box("purpur_block", 0, 1.9f, -0.3f, 7.8f, 0.24f, 2.2f));
        cabinet.add(Rot.box("bone_block[axis=x]", 0, 2.1f, -1.1f, 6.6f, 0.2f, 0.45f));
        for (int i = -7; i <= 7; i++) cabinet.add(Rot.box("black_concrete", i * 0.42f, 2.24f, -1.15f, 0.18f, 0.1f, 0.3f));
        for (int side = -1; side <= 1; side += 2) {
            cabinet.add(Rot.box("polished_blackstone", side * 3.9f, 2.8f, 0.2f, 0.6f, 5.6f, 0.8f));
            cabinet.add(Rot.box("soul_lantern", side * 3.9f, 5.9f, 0.2f, 0.5f, 0.6f, 0.5f));
        }
        pipes = new Bone[keys];
        pads = new Bone[keys];
        lamps = new Bone[keys];
        key = new float[keys][];
        for (int i = 0; i < keys; i++) {
            float x = -2.9f + 5.8f * i / (keys - 1f);
            float tall = 3 + 2.6f * sin(Math.PI * (i + 0.5f) / keys);
            pipes[i] = bone();
            for (int side = -1; side <= 1; side += 2) {
                pipes[i].add(Rot.box(COLOURS[i], x + side * 0.22f, 2 + tall / 2, 0.2f + side * 0.1f, 0.42f, tall - side * 0.5f, 0.42f));
                pipes[i].add(Rot.box("sculk_shrieker", x + side * 0.22f, 2 + tall - side * 0.25f, 0.2f + side * 0.1f, 0.55f, 0.4f, 0.55f));
            }
            double a = Math.toRadians(-105 + 210.0 * i / (keys - 1));
            key[i] = new float[]{sin(a) * 6.2f, cos(a) * 6.2f};
            pads[i] = bone();
            pads[i].add(Rot.box("polished_deepslate", 0, 0.15f, 0, 1.5f, 0.3f, 1.5f));
            pads[i].add(Rot.box(COLOURS[i], 0, 0.34f, 0, 1.15f, 0.1f, 1.15f));
            pads[i].add(Rot.box("sculk_sensor", 0, 0.65f, 0, 0.6f, 0.4f, 0.6f));
            lamps[i] = bone();
            Rot.orb(lamps[i], COLOURS[i], 0, 1.5f, 0, 0.35f);
        }
        waves = new Bone[3];
        for (int w = 0; w < waves.length; w++) {
            waves[w] = bone();
            Rot.hoop(waves[w], w == 0 ? "purpur_block" : "sculk", 1, 28, 0.06f, 0.3f, 0);
        }

        int beat = Math.max(20, ticks(stage.option("pulse-ticks")));
        float speed = 0.3f * stage.speed();
        int n = 0;
        for (int start = demoEnd() + 10; start < deadline(); start += beat, n++) {
            boolean high = n % 3 == 2;
            for (int t = 0; t < 18 / speed && start + t < deadline(); t++) {
                plan(start + t, 1, new Hit.Ring(0, OZ, 1 + t * speed, 0.5f * stage.size(), high ? 1.55f : 0, high ? 2.6f : 0.4f));
            }
        }
    }

    /** When the tune has been played twice and the keys can be struck. */
    private int demoEnd() {
        return Math.max(stage.warn(), 10 + 2 * notes * step + step);
    }

    @Override
    protected int window() {
        return notes * 26 + notes * 60 + 130;
    }

    @Override
    protected float yardRadius() {
        return 10;
    }

    @Override
    protected String task() {
        return "Learn the tune, then strike the keys in order.";
    }

    /** The key playing at a tick of the two demonstrations, or -1. */
    private int playing(int t) {
        int since = t - 10;
        if (since < 0) return -1;
        int round = since / (notes * step + step);
        int into = since % (notes * step + step);
        if (round > 1 || into / step >= notes) return -1;
        return into % step < step - 3 ? tune[into / step] : -1;
    }

    @Override
    protected void look(int t, Frame f) {
        hazards(t, f);
        boolean open = !succeeded() && t >= demoEnd();
        if (open) {
            for (int i = 0; i < keys; i++) f.target("key" + i, key[i][0], 0.8f, key[i][1], 0.8f);
        }
        float rise = smooth(t / 20f);
        float sink = -7 * (1 - rise);
        Rot.pose(f, cabinet).at(0, sink, OZ);
        int lit = playing(t);
        if (t - rung < 6 && t >= demoEnd()) lit = -1;
        for (int i = 0; i < keys; i++) {
            boolean on = i == lit || (t - struckAt < 8 && progress > 0 && tune[progress - 1] == i);
            Rot.pose(f, pipes[i]).at(0, sink + (on ? 0.6f : 0), OZ).scale(1, 1, 1);
            Rot.pose(f, pads[i]).at(key[i][0], -1 * (1 - rise) + (on ? -0.12f : 0), key[i][1]);
            Rot.pose(f, lamps[i]).at(key[i][0], on ? 0.4f : 0, key[i][1]).scale(on ? 1.4f : 0.5f).rotY(t * 0.1);
            if (on && t % 2 == 0) {
                f.dust(GLOW[i], key[i][0], 1.9f, key[i][1], 6, 0.4f, 1.6f);
                f.particle("NOTE", key[i][0], 2.4f, key[i][1], 1, 0.3f);
            }
        }
        if (lit >= 0 && t < demoEnd() && (t - 10) % step == 0) {
            f.sound("block.note_block.bit", key[lit][0], 1, key[lit][1], 3f, 0.6f + lit * 0.2f);
            f.sound("block.note_block.bass", 0, 3, OZ, 3f, 0.6f + lit * 0.2f);
        }
        // Dots on the organ's ledge count the notes got right
        for (int i = 0; i < notes; i++) {
            if (t % 5 == 0) {
                f.dust(i < progress || succeeded() ? Rot.SICK : 0x505060, -1.6f + i * 0.65f, 2.7f, OZ - 1.6f, 2, 0, 1.6f);
            }
        }
        float speed = 0.3f * stage.speed();
        for (int w = 0; w < waves.length; w++) f.bone(waves[w]).hide();
        if (!succeeded()) {
            int slot = 0;
            for (Hit hit : planned(t)) {
                if (hit instanceof Hit.Ring ring && slot < waves.length) {
                    boolean high = ring.yMin() > 1;
                    Rot.pose(f, waves[slot++]).at(0, high ? 1.8f : 0.2f, OZ).scale(ring.radius(), 1, ring.radius());
                    if (ring.radius() < 1 + speed * 1.5f) {
                        f.sound(high ? "block.sculk_shrieker.shriek" : "block.note_block.basedrum", 0, 2, OZ, 3f, high ? 1.4f : 0.6f);
                    }
                }
            }
        }
        if (t == demoEnd()) {
            f.notice("YOUR TURN", Rot.SICK);
            f.sound("block.note_block.chime", 0, 2, 0, 3f, 1f);
        }
        if (t == wrongAt + 1) {
            f.sound("block.sculk_shrieker.shriek", 0, 3, OZ, 3f, 0.6f);
            f.particle("SONIC_BOOM", 0, 3, OZ - 1, 1, 0f);
            f.notice("WRONG NOTE", Rot.BLOOD);
        }
        if (succeeded() && t - succeededAt() < 40 && t % 4 == 0) {
            f.sound("block.note_block.harp", 0, 2, OZ, 3f, 0.5f + (t - succeededAt()) / 30f);
        }
    }

    @Override
    public void onStrike(String id, Actor by) {
        int i = Integer.parseInt(id.substring(3));
        if (now - struckAt < 8 || now - wrongAt < 10 || succeeded()) return;
        if (tune[progress] == i) {
            progress++;
            struckAt = now;
        } else {
            progress = 0;
            wrongAt = now;
        }
        rung = now;
    }

    @Override
    protected boolean done() {
        return progress >= notes;
    }

    @Override
    protected Coach job(int t, Actor me) {
        if (t < demoEnd() || progress >= notes) return Coach.NONE;
        int i = tune[progress];
        float x = key[i][0], z = key[i][1];
        float length = (float) Math.hypot(x, z);
        Coach go = Coach.run(x * (1 - 2f / length), z * (1 - 2f / length), "Strike the next note").lookingAt(x, z);
        return t - struckAt >= 10 && me.distanceXZ(x, z) <= 3.5f ? go.striking("key" + i) : go;
    }
}
