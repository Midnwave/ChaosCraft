package com.blockforge.chaoscraft.modes.tutorial.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.List;

/**
 * Patches, the practice zombie that keeps coming apart. A two-handed smash (step aside), a swipe at
 * head height (sneak), and its arm dropping off to thump a ring across the floor (jump).
 */
class PatchesZombie extends Teacher {
    private static final float SWEEP = 1.6f;

    private Bone mat, chalk, tufts, broom;
    private Bone[] ring;

    @Override
    public String model() {
        return "ero_zombie";
    }

    @Override
    protected float baseScale() {
        return 1.5f;
    }

    @Override
    protected Act[] acts() {
        return new Act[]{
                new Act("attack", 20, 0.7f, 17, 46, 2.4f),
                new Act("attack2", 20, 0.7f, 15, 44, 3f),
                new Act("left_arm_missing", 35, 1f, 22, 66, 3.5f)};
    }

    @Override
    protected void props() {
        mat = bone();
        for (Part part : Shapes.ring("white_wool", ARENA + 0.2f, 48, 0.3f, 0.1f, 0.05f)) mat.add(part.ghost());
        for (int i = 0; i < 4; i++) {
            double a = Math.PI / 4 + Math.PI / 2 * i;
            float x = sin(a) * (ARENA + 1.2f);
            float z = cos(a) * (ARENA + 1.2f);
            mat.add(Props.box("hay_block", x, 0.6f, z, 1.2f, 1.2f, 1.2f).rotY(a));
            mat.add(Props.box("hay_block", x, 1.7f, z, 0.9f, 0.9f, 0.9f).rotY(a + 0.4));
            mat.add(Props.box("target", x, 2.6f, z, 0.9f, 0.9f, 0.9f).rotY(a));
        }
        chalk = effect();
        for (Part part : Shapes.ring("red_concrete", 2.2f, 24, 0.22f, 0.08f, 0.06f)) chalk.add(part.ghost());
        tufts = effect();
        for (int i = 0; i < 14; i++) {
            double a = i * 2.4;
            float r = 0.4f + i % 4 * 0.45f;
            tufts.add(Props.box(i % 3 == 0 ? "coarse_dirt" : "hay_block", cos(a) * r, 0.3f, sin(a) * r, 0.55f,
                    0.6f, 0.45f).rotY(a));
        }
        // A broomstick arm of straw, pointing along +z
        broom = effect();
        broom.add(Props.box("stripped_oak_log[axis=z]", 0, 2.1f, 2.4f, 0.24f, 0.24f, 3.4f));
        broom.add(Props.box("hay_block[axis=z]", 0, 2.1f, 4.4f, 0.55f, 0.75f, 1.2f));
        broom.add(Props.box("red_wool", 0, 2.1f, 3.8f, 0.6f, 0.8f, 0.16f));
        ring = wave("hay_block", "yellow_wool", 36);
    }

    @Override
    protected void scenery(int t, Frame f) {
        f.bone(mat).at(0, -4 * (1 - smooth(t / 20f)), 0);
    }

    private Hit sweep(Turn turn, int t) {
        int i = t - turn.strike();
        if (i < 0 || i > 7) return null;
        float now = turn.yaw - SWEEP + 2 * SWEEP * i / 7f;
        float before = turn.yaw - SWEEP + 2 * SWEEP * Math.max(0, i - 1) / 7f;
        return new Hit.Sector(turn.stand.x, turn.stand.z, 0.5f, 5f * size, before, now, 1.65f, 2.6f);
    }

    private float radius(Turn turn, int t) {
        return 1.5f + (t - turn.strike()) * stage.option("thump-speed");
    }

    @Override
    protected List<Hit> blow(Turn turn, int t) {
        if (turn.kind == 0 && t >= turn.strike() && t < turn.strike() + 3) {
            return List.of(new Hit.Circle(turn.aim.x, turn.aim.z, 2.2f * size, 0, 2.5f));
        }
        if (turn.kind == 1) {
            Hit hit = sweep(turn, t);
            if (hit != null) return List.of(hit);
        }
        if (turn.kind == 2 && t >= turn.strike() && radius(turn, t) <= 10) {
            return List.of(new Hit.Ring(turn.stand.x, turn.stand.z, radius(turn, t), 0.45f, 0, 0.5f));
        }
        return List.of();
    }

    @Override
    protected void perform(Turn turn, int into, Frame f) {
        int after = into - turn.hit;
        float x = turn.stand.x;
        float z = turn.stand.z;
        if (turn.kind == 0) {
            if (after < 3) put(f, chalk).at(turn.aim.x, 0, turn.aim.z).scale(size, 1, size);
            if (into == 0) f.sound("entity.zombie.ambient", x, 2, z, 3f, 0.7f);
            if (after >= 0 && after < 14) {
                put(f, tufts).at(turn.aim.x, after < 8 ? 0 : -(after - 8) * 0.12f, turn.aim.z).scale(size);
            }
            if (after == 0) {
                f.sound("block.grass.break", turn.aim.x, 0, turn.aim.z, 3f, 0.5f);
                f.sound("entity.zombie.attack_wooden_door", turn.aim.x, 0, turn.aim.z, 2f, 0.8f);
                f.particle("CLOUD", turn.aim.x, 0.3f, turn.aim.z, 25, 1.4f);
            }
        } else if (turn.kind == 1) {
            float u = clamp01(after / 7f);
            if (after < 10) put(f, broom).at(x, 0, z).rotY(turn.yaw - SWEEP + 2 * SWEEP * u).scale(1, 1, size);
            if (into == 0) {
                f.sound("entity.zombie.ambient", x, 2, z, 3f, 1.2f);
                f.notice("Head-high swipe: sneak!", 0xFFD040);
            }
            if (after == 0) f.sound("entity.player.attack.sweep", x, 2, z, 3f, 0.6f);
        } else {
            if (into == 0) f.sound("entity.zombie.break_wooden_door", x, 2, z, 1.5f, 1.4f);
            if (into == 8) {
                f.sound("entity.skeleton.death", x, 1, z, 2f, 1.3f);
                f.notice("Its arm fell off... jump the thump!", 0xFFD040);
            }
            if (after == 0) {
                f.sound("block.wood.fall", x, 0, z, 3f, 0.5f);
                f.sound("entity.zombie.attack_iron_door", x, 0, z, 2f, 0.6f);
                f.particle("POOF", x, 0.3f, z, 30, 1.2f);
            }
            float r = after >= 0 ? radius(turn, turn.go() + into) : 0;
            if (after >= 0 && r <= 10) ringOf(f, ring, x, 0.2f, z, r, 0.45f, 0.4f);
        }
    }
}
