package com.blockforge.chaoscraft.modes.corruption.attacks.scenery;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.corruption.attacks.display.BlightJob;
import com.blockforge.chaoscraft.modes.corruption.attacks.display.Rot;

/**
 * A rot storm hunts you with lightning: it marks the ground you stand on, then strikes it. Be on a
 * blighted nest when it takes aim, then be gone, and the sky burns the nest out for you.
 */
public class SkyBait extends BlightJob {
    private static final float CLOUD = 11;

    private float[][] nest;
    private int[] burnt;
    private Bone[] live, dead, clouds, waves;
    private int count, every, burned, strikeAt = -1000;
    private float markX, markZ;

    @Override
    protected void make() {
        count = Math.round(stage.option("nests"));
        every = Math.max(notice() + 12, ticks(stage.option("strike-ticks")));
        nest = new float[count][];
        burnt = new int[count];
        live = new Bone[count];
        dead = new Bone[count];
        float turn = stage.random.nextFloat() * 6.283f;
        for (int i = 0; i < count; i++) {
            nest[i] = around(i, count, 7.5f, turn);
            burnt[i] = -1;
            live[i] = bone();
            Rot.disc(live[i], "nether_wart_block", 1.7f, 0.18f, 0.09f);
            for (int k = 0; k < 6; k++) {
                double a = Math.PI / 3 * k;
                live[i].add(Rot.beam("crimson_stem", sin(a) * 1.4f, 0, cos(a) * 1.4f, sin(a) * 0.4f, 1.9f, cos(a) * 0.4f, 0.22f));
            }
            Rot.orb(live[i], "shroomlight", 0, 1.6f, 0, 0.5f);
            dead[i] = bone();
            Rot.disc(dead[i], "black_concrete", 1.7f, 0.1f, 0.05f);
            for (int k = 0; k < 4; k++) {
                double a = Math.PI / 2 * k + 0.5;
                dead[i].add(Rot.beam("basalt", sin(a) * 1.1f, 0, cos(a) * 1.1f, sin(a) * 0.6f, 0.9f, cos(a) * 0.6f, 0.2f));
            }
        }
        clouds = new Bone[5];
        for (int i = 0; i < clouds.length; i++) {
            clouds[i] = bone();
            clouds[i].add(Rot.box("black_wool", 0, 0, 0, 5.5f, 1.1f, 4f));
            clouds[i].add(Rot.box("gray_wool", 1.8f, 0.6f, 0.6f, 3.2f, 0.9f, 2.8f).rotY(0.5));
            clouds[i].add(Rot.box("crying_obsidian", -0.6f, -0.55f, 0, 1.4f, 0.2f, 1.1f).rotY(1));
        }
        waves = new Bone[2];
        for (int w = 0; w < 2; w++) {
            waves[w] = bone();
            Rot.hoop(waves[w], "nether_wart_block", 1, 26, 0.06f, 0.35f, 0.18f);
        }
    }

    @Override
    protected int window() {
        return 140 + count * 3 * Math.round(stage.option("strike-ticks"));
    }

    @Override
    protected String task() {
        return "Lead the lightning onto the nests.";
    }

    @Override
    protected void work(int t, Frame f) {
        int since = t - stage.warn() - 8;
        if (since >= 0 && since % every == 0 && t + notice() + 3 < deadline()) {
            markX = stage.target.pos.x;
            markZ = stage.target.pos.z;
            strikeAt = t + notice();
            plan(strikeAt, 3, new Hit.Circle(markX, markZ, 2f * stage.size(), 0, 6));
            f.sound("item.trident.thunder", markX, 6, markZ, 2f, 1.6f);
        }
        if (t != strikeAt) return;
        for (int i = 0; i < count; i++) {
            if (burnt[i] >= 0 || Math.hypot(markX - nest[i][0], markZ - nest[i][1]) > 2.3f) continue;
            burnt[i] = t;
            burned++;
            f.sound("entity.blaze.death", nest[i][0], 1, nest[i][1], 3f, 0.6f);
            f.particle("FLAME", nest[i][0], 1, nest[i][1], 60, 1.4f);
            float speed = 0.3f * stage.speed();
            for (int k = 0; k * speed < 14; k++) {
                plan(t + 12 + k, 1, new Hit.Ring(nest[i][0], nest[i][1], 2 + k * speed, 0.5f, 0, 0.4f));
            }
        }
    }

    @Override
    protected void look(int t, Frame f) {
        hazards(t, f);
        float rise = smooth(t / 30f);
        float away = succeeded() ? smooth((t - succeededAt()) / 26f) : 0;
        for (int i = 0; i < clouds.length; i++) {
            double a = i * 1.26 + t * 0.008;
            float r = i == 0 ? 0 : 7.5f;
            Rot.pose(f, clouds[i]).at(sin(a) * r, CLOUD + (i % 2) * 0.8f + (1 - rise) * 8 + away * 9, cos(a) * r).rotY(a);
        }
        for (int i = 0; i < count; i++) {
            boolean gone = burnt[i] >= 0;
            float sink = -3 * (1 - rise);
            if (gone) {
                f.bone(live[i]).hide();
                Rot.pose(f, dead[i]).at(nest[i][0], 0, nest[i][1]);
                if (t % 5 == 0) f.particle("CAMPFIRE_COSY_SMOKE", nest[i][0], 0.8f, nest[i][1], 2, 0.6f);
            } else {
                f.bone(dead[i]).hide();
                Rot.pose(f, live[i]).at(nest[i][0], sink, nest[i][1]).scale(1 + 0.04f * sin(t * 0.3 + i));
                if (t % 6 == i % 6) f.particle("CRIMSON_SPORE", nest[i][0], 1.8f, nest[i][1], 8, 0.8f);
            }
        }
        boolean locked = t < strikeAt && !succeeded();
        float x = locked ? markX : stage.target.pos.x, z = locked ? markZ : stage.target.pos.z;
        for (int i = 0; i < 3; i++) {
            float a = t * 0.14f + i * 2.094f;
            f.prop("phantom" + i, "mob:phantom", x + sin(a) * 2.6f, (locked ? 5.2f : 7) + away * 8, z + cos(a) * 2.6f,
                    -a * 57.3f - 90, 1.1f);
        }
        if (!succeeded() && t % 4 == 0) {
            if (locked) {
                Rot.ringDust(f, Rot.WHITE, markX, markZ, 2f * stage.size() * (strikeAt - t) / notice(), 0.2f, 20);
                f.particle("ELECTRIC_SPARK", markX, 3, markZ, 14, 0.4f);
                if (t % 8 == 0) f.sound("block.note_block.bit", markX, 1, markZ, 2.5f, 1.9f - (strikeAt - t) / (float) notice());
            } else {
                Rot.ringDust(f, 0x604080, x, z, 1, 0.1f, 8);
            }
        }
        if (t == strikeAt && !succeeded()) {
            f.lightning(markX, 0, markZ);
            f.sound("entity.lightning_bolt.thunder", markX, 2, markZ, 4f, 0.8f);
            Rot.boom(f, markX, 0.3f, markZ);
        }
        for (int w = 0; w < 2; w++) f.bone(waves[w]).hide();
        int slot = 0;
        if (!succeeded()) {
            for (Hit hit : planned(t)) {
                if (hit instanceof Hit.Ring ring && slot < waves.length) {
                    Rot.pose(f, waves[slot++]).at(ring.x(), 0, ring.z()).scale(ring.radius(), 1, ring.radius());
                }
            }
        }
        if (t % 6 == 0) f.particle("RAIN", 0, 7, 0, 60, 8f);
        if (t == 1) f.sound("entity.lightning_bolt.thunder", 0, 8, 0, 4f, 0.5f);
    }

    @Override
    protected boolean done() {
        return burned >= count;
    }

    @Override
    protected Coach job(int t, Actor me) {
        int best = -1;
        for (int i = 0; i < count; i++) {
            // One already under a falling strike is as good as burnt
            if (burnt[i] >= 0 || t < strikeAt && Math.hypot(markX - nest[i][0], markZ - nest[i][1]) <= 2.3f) continue;
            if (best < 0 || me.distanceXZ(nest[i][0], nest[i][1]) < me.distanceXZ(nest[best][0], nest[best][1])) best = i;
        }
        return best < 0 ? Coach.NONE : Coach.run(nest[best][0], nest[best][1], "Draw it onto the nest");
    }
}
