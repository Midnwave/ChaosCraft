package com.blockforge.chaoscraft.modes.tutorial.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.List;

/**
 * Tumbles plays with building blocks. A tower of them pushed over on you (step aside), a spinning halo
 * of them at head height (sneak), and a fizzing one to punch before it goes off.
 */
class TumblesGolem extends Teacher {
    private static final float TOWER = 7.5f;
    private static final float BLAST = 6.5f;
    private static final String[] COLOURS = {"red_concrete", "blue_concrete", "lime_concrete", "yellow_concrete",
            "purple_concrete"};

    private Bone nursery, tower, shadow, brick, fuse;
    private Bone[] halo;
    private boolean popped;

    @Override
    public String model() {
        return "mob_stacker_golem";
    }

    @Override
    protected float baseScale() {
        return 1.35f;
    }

    @Override
    protected Act[] acts() {
        return new Act[]{
                new Act("melee", 33, 0.8f, 22, 54, 3.5f),
                new Act("walk", 2000, 1.6f, 26, 60, 4f),
                new Act("melee", 33, 1f, 18 + Math.round(stage.option("fuse-ticks")), 34 + Math.round(stage.option("fuse-ticks")), 5f)};
    }

    @Override
    protected void props() {
        nursery = bone();
        for (Part part : Shapes.ring("stripped_birch_wood", ARENA + 0.3f, 48, 0.3f, 0.1f, 0.05f)) nursery.add(part.ghost());
        for (int i = 0; i < 6; i++) {
            double a = Math.PI * 2 * i / 6;
            float x = sin(a) * (ARENA + 1.6f);
            float z = cos(a) * (ARENA + 1.6f);
            for (int k = 0; k <= i % 3; k++) {
                nursery.add(Props.box(COLOURS[(i + k) % 5], x, 0.6f + k * 1.15f, z, 1.2f, 1.15f, 1.2f).rotY(a + k * 0.3));
                nursery.add(Props.box("white_concrete", x, 0.6f + k * 1.15f, z, 1.22f, 0.3f, 0.3f).rotY(a + k * 0.3));
            }
        }
        // Stands on its own foot; falls toward +z
        tower = effect();
        float tall = TOWER / 5;
        for (int k = 0; k < 5; k++) {
            tower.add(Props.box(COLOURS[k], 0, tall / 2 + k * tall, 0, 1.5f, tall * 0.96f, 1.2f));
            tower.add(Props.box("white_concrete", 0, tall / 2 + k * tall, 0, 1.52f, tall * 0.3f, 1.22f));
        }
        shadow = effect();
        for (int k = -1; k <= 1; k += 2) {
            shadow.add(Props.box("red_concrete", k * 0.85f, 0.05f, TOWER / 2, 0.16f, 0.08f, TOWER));
        }
        shadow.add(Props.box("red_concrete", 0, 0.05f, TOWER, 1.86f, 0.08f, 0.16f));
        halo = new Bone[24];
        for (int i = 0; i < halo.length; i++) {
            halo[i] = effect().add(Props.box(COLOURS[i % 5], 0, 0, 0, 0.55f, 0.55f, 0.55f));
            halo[i].add(Props.box("white_concrete", 0, 0, 0, 0.57f, 0.16f, 0.16f));
        }
        brick = effect();
        brick.add(Props.box("tnt", 0, 0.55f, 0, 1.1f, 1.1f, 1.1f));
        brick.add(Props.box("glowstone", 0, 1.25f, 0, 0.3f, 0.3f, 0.3f));
        brick.add(Props.box("black_wool", 0, 1.55f, 0, 0.1f, 0.4f, 0.1f));
        fuse = effect();
        for (Part part : Shapes.ring("red_concrete", BLAST, 44, 0.24f, 0.08f, 0.05f)) fuse.add(part.ghost());
    }

    @Override
    protected void scenery(int t, Frame f) {
        f.bone(nursery).at(0, -5 * (1 - smooth(t / 20f)), 0);
    }

    @Override
    protected void plan(Turn turn) {
        if (turn.kind != 2) return;
        // The brick lands a few steps from the target, inside the yard
        double a = stage.random.nextDouble() * Math.PI * 2;
        turn.other.set(turn.aim.x + sin(a) * 2.5f, 0, turn.aim.z + cos(a) * 2.5f);
        Fence.circle(0, 0, ARENA - 1.5f).hold(turn.other);
    }

    private float radius(Turn turn, int t) {
        return 1.6f + (t - turn.strike()) * 0.28f;
    }

    @Override
    protected List<Hit> blow(Turn turn, int t) {
        int after = t - turn.strike();
        if (turn.kind == 0 && after >= 0 && after < 3) {
            return List.of(new Hit.Lane(turn.stand.x + sin(turn.yaw), turn.stand.z + cos(turn.yaw),
                    turn.stand.x + sin(turn.yaw) * TOWER, turn.stand.z + cos(turn.yaw) * TOWER, 1.7f, 0, 2.5f));
        }
        if (turn.kind == 1 && after >= 0 && radius(turn, t) <= 9.5f) {
            // A full circle of a band: it moves slowly enough to leave no gaps
            float r = radius(turn, t);
            return List.of(new Hit.Sector(turn.stand.x, turn.stand.z, r - 0.25f, r + 0.25f, -(float) Math.PI,
                    (float) Math.PI, 1.65f, 2.4f));
        }
        if (turn.kind == 2 && !turn.done && after >= 0 && after < 3) {
            return List.of(new Hit.Circle(turn.other.x, turn.other.z, BLAST, 0, 3));
        }
        return List.of();
    }

    @Override
    public void onStrike(String id, Actor by) {
        if (id.startsWith("brick")) popped = true;
    }

    @Override
    protected void perform(Turn turn, int into, Frame f) {
        int after = into - turn.hit;
        float x = turn.stand.x;
        float z = turn.stand.z;
        int t = turn.go() + into;
        if (turn.kind == 0) {
            if (after < 0) put(f, shadow).at(x, 0, z).rotY(turn.yaw);
            if (into == 0) {
                f.sound("block.wood.place", x, 1, z, 3f, 0.6f);
                f.notice("The tower's coming down: step aside!", 0xFFD040);
            }
            if (after < 14) {
                float build = smooth(into / 8f);
                float fall = clamp01((after + 9) / 9f);
                put(f, tower).at(x + sin(turn.yaw), after > 7 ? -(after - 7) * 0.2f : 0, z + cos(turn.yaw))
                        .rotY(turn.yaw).rotX(fall * fall * Math.PI / 2).scale(1, Math.max(0.05f, build), 1);
            }
            if (after == -9) f.sound("block.wooden_door.open", x, 3, z, 3f, 0.5f);
            if (after == 0) {
                f.sound("block.wood.break", x, 0, z, 3f, 0.5f);
                f.sound("entity.generic.explode", x, 0, z, 1.5f, 1.8f);
                for (int i = 2; i < 8; i++) {
                    f.particle("POOF", x + sin(turn.yaw) * i, 0.4f, z + cos(turn.yaw) * i, 6, 0.6f);
                }
            }
        } else if (turn.kind == 1) {
            if (into == 0) {
                f.sound("block.note_block.xylophone", x, 2, z, 3f, 0.8f);
                f.notice("Spinning blocks: sneak!", 0xFFD040);
            }
            float r = after < 0 ? 1.6f : radius(turn, t);
            if (r <= 9.5f) {
                float up = smooth(into / 14f);
                for (int i = 0; i < halo.length; i++) {
                    double a = Math.PI * 2 * i / halo.length + into * 0.12;
                    put(f, halo[i]).at(x + cos(a) * r, 0.4f + 1.65f * up, z + sin(a) * r).rotY(-a);
                }
                if (into % 5 == 0) f.sound("entity.player.attack.sweep", x, 2, z, 2f, after < 0 ? 0.8f : 1.3f);
            }
            yaw = turn.yaw + into * 0.3f;
            if (after > 30) yaw = turn.yaw;
        } else {
            float bx = turn.other.x;
            float bz = turn.other.z;
            int landing = Math.max(8, Math.round(18 / stage.speed()));
            if (into == 0) {
                popped = false;
                f.sound("entity.tnt.primed", x, 2, z, 3f, 1.2f);
                f.notice("Punch the fizzing block!", 0xFF5040);
            }
            if (popped && !turn.done && into >= landing) {
                turn.done = true;
                replan();
                f.sound("block.fire.extinguish", bx, 1, bz, 3f, 1f);
                f.sound("entity.player.levelup", bx, 1, bz, 2f, 1.5f);
                f.particle("HAPPY_VILLAGER", bx, 1.2f, bz, 25, 0.7f);
            }
            popped = false;
            if (turn.done) return;
            if (into < landing) {
                float u = into / (float) landing;
                put(f, brick).at(lerp(x, bx, u), 3 * (1 - u) + sin(u * Math.PI) * 3, lerp(z, bz, u)).rotX(u * 6);
            } else if (after < 0) {
                float left = -after / (float) Math.max(1, turn.hit - landing);
                float swell = 1 + (1 - left) * 0.4f + sin(into * (1.6 - left)) * 0.08f;
                put(f, brick).at(bx, 0, bz).scale(swell);
                put(f, fuse).at(bx, 0, bz);
                f.target("brick" + turn.number, bx, 0.8f, bz, 0.8f);
                if (into % Math.max(3, Math.round(left * 12)) == 0) f.sound("block.note_block.hat", bx, 1, bz, 3f, 2f - left);
                f.particle("CAMPFIRE_COSY_SMOKE", bx, 1.8f, bz, 1, 0.1f);
            }
            if (after == 0) {
                f.sound("entity.generic.explode", bx, 1, bz, 3f, 0.9f);
                f.particle("EXPLOSION", bx, 1, bz, 8, 2.5f);
                for (int i = 0; i < 20; i++) {
                    double a = Math.PI * 2 * i / 20;
                    f.particle("POOF", bx + sin(a) * 4, 0.6f, bz + cos(a) * 4, 4, 1f);
                }
            }
        }
    }

    @Override
    public Coach coach(int t, Actor me) {
        Turn turn = turn(t);
        if (turn == null || turn.kind != 2 || !turn.locked || turn.done || t < turn.go() || t >= turn.strike()) {
            return super.coach(t, me);
        }
        Coach coach = me.distanceXZ(turn.other.x, turn.other.z) > 2.6f
                ? Coach.run(turn.other.x, turn.other.z, "Run to the fizzing block")
                : new Coach(null, null, false, false, false, "Punch it!").lookingAt(turn.other.x, turn.other.z);
        return coach.striking("brick" + turn.number);
    }
}
