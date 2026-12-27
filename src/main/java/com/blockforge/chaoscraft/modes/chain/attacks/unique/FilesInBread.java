package com.blockforge.chaoscraft.modes.chain.attacks.unique;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

/**
 * A friend lobs loaves over the prison wall, each with a file baked inside. Be under one as it comes down
 * or it is lost, and keep clear of the guards' crossbows. Enough files and your irons come off.
 */
public class FilesInBread extends CellTask {
    private static final float WALL = 11;

    private static final class Loaf {
        float x, z, fromX;
        int thrown, lands;
        boolean caught, gone;
    }

    private final List<Loaf> loaves = new ArrayList<>();
    private Bone wall, friend, tower;
    private Bone[] marks;
    private int needed, got, interval, flight, nextThrow, nextBolt;
    private float lastX, lastZ;

    @Override
    protected void make() {
        needed = Math.round(stage.option("files"));
        interval = Math.max(36, pace(stage.option("throw-ticks")));
        flight = Math.max(36, pace(44));
        nextThrow = stage.warn();
        nextBolt = stage.warn() + pace(75);

        wall = bone();
        for (int i = -4; i <= 4; i++) {
            Irons.box(wall, "deepslate_bricks", i * 2.2f, 2, WALL + 0.8f, 2.2f, 4, 0.8f);
            Irons.box(wall, "iron_block", i * 2.2f, 4.3f, WALL + 0.8f, 0.14f, 0.7f, 0.14f);
        }
        friend = bone();
        new FriendShape().build(friend);
        tower = bone();
        Irons.post(tower, 0, 0, 3.4f, 0.8f);
        Irons.box(tower, "spruce_planks", 0, 3.6f, 0, 2.0f, 0.2f, 2.0f);
        Irons.box(tower, "polished_blackstone", 0, 4.2f, 0, 0.8f, 1.0f, 0.5f);
        Irons.box(tower, "iron_block", 0, 4.95f, 0, 0.5f, 0.5f, 0.5f);
        Irons.box(tower, "dark_oak_planks", 0.55f, 4.35f, 0, 0.9f, 0.18f, 0.18f);
        marks = new Bone[3];
        for (int i = 0; i < marks.length; i++) {
            marks[i] = bone();
            Irons.ring(marks[i], "lime_concrete", 1.3f, 16, 0.14f, 0.06f, 0.05f);
            Irons.box(marks[i], "hay_block", 0, 0.05f, 0, 0.5f, 0.08f, 0.5f).rotY(Math.PI / 4);
        }
    }

    /** The friend is a hooded head and shoulders peeping over the wall. */
    private static final class FriendShape {
        void build(Bone bone) {
            Irons.box(bone, "brown_wool", 0, 0, 0, 1.2f, 0.9f, 0.6f);
            Irons.box(bone, "terracotta", 0, 0.75f, 0, 0.56f, 0.56f, 0.5f);
            Irons.box(bone, "brown_wool", 0, 1.08f, 0.05f, 0.7f, 0.16f, 0.64f);
        }
    }

    @Override
    protected int window() {
        return real((needed + 3) * interval + flight);
    }

    @Override
    protected String task() {
        return "Catch the loaves as they land!";
    }

    @Override
    protected float yardRadius() {
        return 10;
    }

    private void lob(int t) {
        Loaf loaf = new Loaf();
        for (int tries = 0; tries < 60; tries++) {
            double a = stage.random.nextDouble() * Math.PI * 2;
            float r = 4.6f + stage.random.nextFloat() * 3;
            loaf.x = sin(a) * r;
            loaf.z = cos(a) * r;
            float hop = loaves.isEmpty() ? 0 : (float) Math.hypot(loaf.x - lastX, loaf.z - lastZ);
            if (loaves.isEmpty() || hop >= 3.5f && hop <= 7) break;
        }
        lastX = loaf.x;
        lastZ = loaf.z;
        loaf.fromX = stage.random.nextFloat() * 14 - 7;
        loaf.thrown = t;
        loaf.lands = t + flight;
        loaves.add(loaf);
    }

    @Override
    protected void work(int t, Frame f) {
        if (t >= nextThrow) {
            lob(t);
            nextThrow = t + interval;
            f.sound("entity.player.attack.sweep", 0, 4, WALL, 3f, 1.3f);
        }
        for (Loaf loaf : loaves) {
            if (loaf.caught || loaf.gone || t < loaf.lands - 2) continue;
            if (t > loaf.lands + 6) {
                loaf.gone = true;
                continue;
            }
            for (Actor actor : stage.actors) {
                if (actor.distanceXZ(loaf.x, loaf.z) > 1.35f || actor.air > 1.3f) continue;
                loaf.caught = true;
                got++;
                f.sound("entity.generic.eat", loaf.x, 1, loaf.z, 2f, 1.2f);
                f.sound("block.grindstone.use", loaf.x, 1, loaf.z, 2f, 1.3f);
                f.particle("WAX_OFF", loaf.x, 1.2f, loaf.z, 18, 0.5f);
                break;
            }
        }
        if (t >= nextBolt) {
            double a = stage.random.nextDouble() * Math.PI * 2;
            float x = stage.target.pos.x, z = stage.target.pos.z;
            strike(new Hit.Lane(x - sin(a) * 9, z - cos(a) * 9, x + sin(a) * 9, z + cos(a) * 9, 1.0f * size(), 0, 2.4f),
                    t, lead(), 3);
            nextBolt = t + pace(stage.option("bolt-ticks"));
        }
    }

    @Override
    protected boolean done() {
        return got >= needed;
    }

    @Override
    protected void succeed(Frame f) {
        super.succeed(f);
        for (Actor actor : stage.actors) stage.release(actor);
        f.sound("block.grindstone.use", 0, 1, 0, 3f, 0.7f);
    }

    @Override
    protected void scene(int t, Frame f) {
        float rise = smooth(t / (stage.warn() * 0.8f));
        f.bone(wall).at(0, -5 * (1 - rise), 0);
        float fromX = loaves.isEmpty() ? 0 : loaves.get(loaves.size() - 1).fromX;
        boolean heaving = !loaves.isEmpty() && t - loaves.get(loaves.size() - 1).thrown < 8;
        f.bone(friend).at(fromX, (heaving ? 4.8f : 4.2f) - 6 * (1 - rise), WALL + 0.8f);
        f.bone(tower).at(-9, -5 * (1 - rise), 0);
        int shown = 0;
        for (int i = 0; i < loaves.size(); i++) {
            Loaf loaf = loaves.get(i);
            if (loaf.caught || loaf.gone) continue;
            float u = clamp01((t - loaf.thrown) / (float) flight);
            float x = lerp(loaf.fromX, loaf.x, u), z = lerp(WALL, loaf.z, u);
            float y = lerp(4.8f, 0.8f, u) + sin(Math.PI * u) * 4;
            f.prop("loaf" + i, "item:bread", x, y, z, t * 0.3f, 1.8f);
            if (t % 3 == 0) f.particle("WAX_ON", x, y, z, 2, 0.15f);
            if (shown < marks.length) f.bone(marks[shown++]).at(loaf.x, 0, loaf.z).rotY(t * 0.1)
                    .scale(1.6f - 0.6f * u, 1, 1.6f - 0.6f * u);
        }
        while (shown < marks.length) f.bone(marks[shown++]).hide();
        for (Strike strike : strikes) {
            if (strike.zone instanceof Hit.Lane lane && t < strike.from && strike.from - t <= 8) {
                float u = 1 - (strike.from - t) / 8f;
                f.prop("bolt" + strike.from, "item:arrow", lerp(lane.x1(), lane.x2(), u), 1.1f,
                        lerp(lane.z1(), lane.z2(), u), (float) Math.atan2(lane.x2() - lane.x1(), lane.z2() - lane.z1()), 1.6f);
            }
            if (t == strike.from - 6) f.sound("entity.arrow.shoot", -9, 4, 0, 3f, 0.6f);
        }
    }

    @Override
    protected Coach job(int t, Actor me) {
        for (Loaf loaf : loaves) {
            if (!loaf.caught && !loaf.gone && t <= loaf.lands + 4) return Coach.run(loaf.x, loaf.z, "Catch the loaf");
        }
        return Coach.NONE;
    }
}
