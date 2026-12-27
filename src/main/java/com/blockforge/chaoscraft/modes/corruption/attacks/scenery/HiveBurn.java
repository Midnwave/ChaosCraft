package com.blockforge.chaoscraft.modes.corruption.attacks.scenery;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.corruption.attacks.display.BlightJob;
import com.blockforge.chaoscraft.modes.corruption.attacks.display.Rot;

import java.util.UUID;

/**
 * A rotten hive the size of a house hangs from a dead tree. Carry fire from the brazier to it. The
 * flame gutters out if you stand still with it, and the swarm keeps coming down the line at you.
 */
public class HiveBurn extends BlightJob {
    private static final class Swarm {
        float x, z, dx, dz;
        int strikes = -1000;
        boolean low;
    }

    private final Swarm[] swarms = {new Swarm(), new Swarm()};
    private float brazierX, brazierZ, hiveX, hiveZ, flameX, flameZ;
    private Bone tree, brazier, trees;
    private Bone[] combs;
    private UUID holder;
    private int loads, burned, snuff, waves, snuffed = -100;

    @Override
    protected void make() {
        loads = Math.round(stage.option("loads"));
        snuff = Math.round(stage.option("gutter-ticks"));
        float mirror = stage.random.nextBoolean() ? 1 : -1;
        brazierX = -6.8f * mirror;
        brazierZ = -3;
        hiveX = 6 * mirror;
        hiveZ = 6.5f;
        flameX = brazierX;
        flameZ = brazierZ;
        tree = bone();
        tree.add(Rot.box("dark_oak_log", 1.8f, 3.6f, 1.4f, 1.2f, 7.2f, 1.2f).rotY(0.5));
        tree.add(Rot.beam("dark_oak_log", 1.8f, 6.6f, 1.4f, -0.4f, 6.2f, -0.2f, 0.6f));
        tree.add(Rot.box("iron_chain[axis=y]", 0, 5.3f, 0, 0.5f, 1.4f, 0.5f));
        for (int i = 0; i < 5; i++) {
            double a = 1.26 * i;
            tree.add(Rot.beam("muddy_mangrove_roots", 1.8f, 0.8f, 1.4f, 1.8f + sin(a) * 1.8f, 0, 1.4f + cos(a) * 1.8f, 0.5f));
        }
        combs = new Bone[3];
        float[][] layers = {{4.4f, 2.2f}, {3.4f, 2.8f}, {2.4f, 1.9f}};
        for (int i = 0; i < 3; i++) {
            combs[i] = bone();
            float y = layers[i][0], w = layers[i][1];
            combs[i].add(Rot.box("honeycomb_block", 0, y, 0, w, 1.0f, w));
            combs[i].add(Rot.box("bee_nest", 0, y, 0, w * 0.95f, 0.96f, w * 0.95f).rotY(0.78));
            combs[i].add(Rot.box("black_concrete", 0, y, -w * 0.62f, 0.45f, 0.45f, 0.1f));
            combs[i].add(Rot.box("sculk", w * 0.35f, y + 0.4f, -w * 0.3f, 0.7f, 0.5f, 0.7f).rotY(i));
        }
        brazier = bone();
        brazier.add(Rot.box("polished_blackstone", 0, 0.35f, 0, 0.7f, 0.7f, 0.7f));
        brazier.add(Rot.box("polished_blackstone_bricks", 0, 0.85f, 0, 1.5f, 0.3f, 1.5f));
        brazier.add(Rot.box("campfire", 0, 1.2f, 0, 1.2f, 0.45f, 1.2f));
        for (int i = 0; i < 4; i++) {
            double a = Math.PI / 2 * i + 0.78;
            brazier.add(Rot.beam("iron_bars", sin(a) * 0.9f, 0.8f, cos(a) * 0.9f, sin(a) * 1.0f, 1.9f, cos(a) * 1.0f, 0.2f));
        }
        trees = bone();
        for (int i = 0; i < 10; i++) {
            float[] at = around(i, 10, 13.8f, 0.3f);
            Rot.deadTree(trees, at[0], at[1], i);
        }
    }

    @Override
    protected int window() {
        return 120 + loads * 180;
    }

    @Override
    protected float yardRadius() {
        return 12;
    }

    @Override
    protected String task() {
        return "Carry fire to the hive. Keep moving with it.";
    }

    @Override
    protected void work(int t, Frame f) {
        Actor carrier = null;
        for (Actor actor : stage.actors) if (actor.id.equals(holder)) carrier = actor;
        if (carrier == null) {
            holder = null;
            flameX = brazierX;
            flameZ = brazierZ;
            for (Actor actor : stage.actors) {
                if (burned < loads && t >= snuffed + 10 && actor.distanceXZ(brazierX, brazierZ) <= 1.5f) {
                    holder = actor.id;
                    f.sound("item.firecharge.use", brazierX, 1, brazierZ, 3f, 1f);
                    break;
                }
            }
        } else {
            flameX = carrier.pos.x;
            flameZ = carrier.pos.z;
            if (carrier.distanceXZ(hiveX, hiveZ) <= 2.4f) {
                burned++;
                holder = null;
                f.sound("entity.generic.burn", hiveX, 3, hiveZ, 4f, 0.7f);
                f.sound("entity.bee.death", hiveX, 3, hiveZ, 4f, 0.5f);
                f.particle("FLAME", hiveX, 3.4f, hiveZ, 90, 1.4f);
            } else if (carrier.still >= snuff) {
                holder = null;
                snuffed = t;
                f.sound("block.fire.extinguish", flameX, 1, flameZ, 3f, 1f);
                f.particle("LARGE_SMOKE", flameX, 2, flameZ, 20, 0.5f);
                f.notice("THE FLAME GUTTERED OUT", Rot.BLOOD);
            }
        }
        int every = Math.max(20, ticks(stage.option("swarm-ticks")));
        if (t >= stage.warn() && (t - stage.warn()) % every == 0 && t + notice() < deadline()) {
            Swarm s = swarms[waves % 2];
            float dx = stage.target.pos.x - hiveX, dz = stage.target.pos.z - hiveZ;
            float length = Math.max(0.5f, (float) Math.hypot(dx, dz));
            s.x = hiveX;
            s.z = hiveZ;
            s.dx = dx / length;
            s.dz = dz / length;
            s.strikes = t + notice();
            s.low = waves % 3 == 2;
            plan(s.strikes, 3, new Hit.Lane(hiveX + s.dx * 1.5f, hiveZ + s.dz * 1.5f, hiveX + s.dx * 26, hiveZ + s.dz * 26,
                    (s.low ? 0.8f : 1.8f) * stage.size(), 0, s.low ? 0.4f : 2.4f));
            waves++;
            f.sound("entity.bee.loop_aggressive", hiveX, 3, hiveZ, 4f, s.low ? 1.6f : 1f);
        }
    }

    @Override
    protected void look(int t, Frame f) {
        hazards(t, f);
        float rise = smooth(t / 24f);
        float sink = -10 * (1 - rise);
        Rot.pose(f, tree).at(hiveX, sink, hiveZ);
        Rot.pose(f, brazier).at(brazierX, sink * 0.3f, brazierZ);
        Rot.pose(f, trees).at(0, sink, 0);
        for (int i = 0; i < 3; i++) {
            // The comb burns away a third at a time
            boolean gone = burned * 3 / loads > 2 - i;
            if (gone) {
                f.bone(combs[i]).hide();
                continue;
            }
            Rot.pose(f, combs[i]).at(hiveX, sink + 0.08f * sin(t * 0.13 + i), hiveZ).rotZ(0.03 * sin(t * 0.07));
        }
        if (t % 4 == 0) f.particle("FLAME", brazierX, 1.6f, brazierZ, 4, 0.3f);
        if (t % 6 == 0) f.particle("FALLING_HONEY", hiveX, 2, hiveZ, 6, 0.9f);
        if (burned > 0 && t % 5 == 0) {
            f.particle("LARGE_SMOKE", hiveX, 3.6f, hiveZ, 4 * burned, 0.8f);
            f.particle("FLAME", hiveX, 3.2f, hiveZ, 4 * burned, 1f);
        }
        if (!succeeded()) {
            boolean held = holder != null;
            f.prop("flame", "item:fire_charge", flameX, held ? 2.3f : 1.5f, flameZ, t * 0.2f, held ? 1.5f : 1.2f);
            if (held) f.particle("SMALL_FLAME", flameX, 2.5f, flameZ, 3, 0.2f);
            if (t % 5 == 0) {
                Rot.ringDust(f, Rot.AMBER, held ? hiveX : brazierX, held ? hiveZ : brazierZ, held ? 2.4f : 1.5f, 0.15f, 18);
            }
        }
        for (int i = 0; i < 6; i++) {
            double a = t * 0.11 + i * 1.047;
            if (burned < loads) {
                f.prop("bee" + i, "mob:bee", hiveX + sin(a) * 2.4f, 3 + sin(t * 0.2 + i), hiveZ + cos(a) * 2.4f,
                        (float) -Math.toDegrees(a) - 90, 1.3f);
            }
        }
        for (int s = 0; s < swarms.length; s++) {
            Swarm swarm = swarms[s];
            int since = t - swarm.strikes;
            if (since < -notice() || since > 14 || succeeded()) continue;
            if (since < 0 && t % 5 == 0) {
                Rot.trail(f, swarm.low ? Rot.AMBER : Rot.BLOOD, swarm.x, swarm.z, swarm.x + swarm.dx * 16,
                        swarm.z + swarm.dz * 16, 0.2f, 14);
            }
            if (since < -6) continue;
            for (int i = 0; i < 8; i++) {
                float along = 2 + (since + 6) * 1.7f - i * 1.1f;
                if (along < 1 || along > 24) continue;
                float side = (i % 3 - 1) * (swarm.low ? 0.2f : 0.6f);
                f.prop("swarm" + s + "_" + i, "mob:bee", swarm.x + swarm.dx * along + swarm.dz * side,
                        swarm.low ? 0.1f : 0.6f + (i % 2) * 0.6f, swarm.z + swarm.dz * along - swarm.dx * side,
                        (float) Math.toDegrees(Math.atan2(-swarm.dx, swarm.dz)), 1.6f);
            }
        }
        if (t == 1) f.sound("entity.bee.loop_aggressive", hiveX, 4, hiveZ, 4f, 0.6f);
    }

    @Override
    protected boolean done() {
        return burned >= loads;
    }

    @Override
    protected Coach job(int t, Actor me) {
        if (burned >= loads) return Coach.NONE;
        if (holder == null) return Coach.run(brazierX, brazierZ, "Take fire from the brazier");
        if (!holder.equals(me.id)) return Coach.NONE;
        return Coach.run(hiveX, hiveZ, "Burn the hive");
    }
}
