package com.blockforge.chaoscraft.modes.corruption.attacks.unique;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

/**
 * A swarm of zombie drones traces every step you have taken. Never stop: drag the whole tail through the
 * honeypots until every drone is stuck in one. A pot only holds so many, and a sick player draws more.
 */
public class Botnet extends SysJob {
    private static final float RZ = 8.5f;

    private int drones, pots, capacity, taken;
    private float[][] pot, drone, past;
    private int[] stuck, held, lag;
    private Bone router;
    private Bone[] jars, fills;
    private int[] next = new int[8];

    @Override
    protected void make() {
        drones = Math.round(stage.option("drones")) + 2 * Math.min(3, stage.stacks(stage.target));
        pots = Math.round(stage.option("pots"));
        capacity = (drones + pots - 1) / pots + 1;
        pot = new float[pots][];
        float turn = (float) Math.PI / 3;
        for (int i = 0; i < pots; i++) pot[i] = around(i, pots, 6, turn);
        drone = new float[drones][];
        stuck = new int[drones];
        lag = new int[drones];
        held = new int[pots];
        for (int i = 0; i < drones; i++) {
            drone[i] = new float[]{0, RZ};
            stuck[i] = -1;
            lag[i] = 16 + i * 5;
        }
        past = new float[deadline() + 2][];
        router = bone();
        router.add(Sys.box("black_concrete", 0, 0.6f, RZ + 0.6f, 2f, 1.2f, 0.8f));
        for (int s = -1; s <= 1; s += 2) router.add(Sys.box("iron_block", s * 0.8f, 1.9f, RZ + 0.8f, 0.12f, 1.5f, 0.12f));
        for (int i = -2; i <= 2; i++) router.add(Sys.box("redstone_block", i * 0.35f, 0.8f, RZ + 0.18f, 0.16f, 0.16f, 0.06f));
        jars = new Bone[pots];
        fills = new Bone[pots];
        for (int i = 0; i < pots; i++) {
            jars[i] = bone();
            for (int k = 0; k < 8; k++) {
                double a = Sys.TAU * k / 8;
                jars[i].add(Sys.box("orange_stained_glass", sin(a) * 1.15f, 0.45f, cos(a) * 1.15f, 0.92f, 0.9f, 0.1f).rotY(a));
                jars[i].add(Sys.box("honeycomb_block", sin(a) * 1.15f, 0.96f, cos(a) * 1.15f, 0.96f, 0.14f, 0.18f).rotY(a));
            }
            fills[i] = bone();
            fills[i].add(Sys.box("honey_block", 0, 0.5f, 0, 1.6f, 1, 1.6f));
        }
    }

    @Override
    protected float yardRadius() {
        return 10;
    }

    @Override
    protected int window() {
        return 380 + drones * 7;
    }

    @Override
    protected String task() {
        return "Never stop. Drag the drones through the honeypots until all of them are stuck.";
    }

    @Override
    protected List<Hit> hazardsAt(int t) {
        List<Hit> hits = new ArrayList<>(planned(t));
        for (int i = 0; i < drones; i++) {
            if (stuck[i] < 0 && t >= stage.warn() + lag[i]) {
                hits.add(new Hit.Circle(drone[i][0], drone[i][1], 0.45f * stage.size(), 0, Sys.ROOF));
            }
        }
        return hits;
    }

    @Override
    protected void work(int t, Frame f) {
        Actor hunted = Sys.heaviest(stage);
        past[t] = new float[]{hunted.pos.x, hunted.pos.z};
        if (t < stage.warn()) return;
        for (int i = 0; i < drones; i++) {
            if (stuck[i] >= 0) continue;
            int then = t - lag[i];
            // Each flies to where you stood as it woke, then treads exactly where you trod
            if (then < stage.warn()) {
                float p = clamp01((t - stage.warn()) / (float) lag[i]);
                drone[i][0] = lerp(0, past[stage.warn()][0], p);
                drone[i][1] = lerp(RZ, past[stage.warn()][1], p);
                continue;
            }
            drone[i][0] = past[then][0];
            drone[i][1] = past[then][1];
            for (int p = 0; p < pots; p++) {
                if (held[p] < capacity && Sys.dist(drone[i][0], drone[i][1], pot[p][0], pot[p][1]) < 1.2f) {
                    stuck[i] = p;
                    held[p]++;
                    taken++;
                    f.sound("block.honey_block.fall", pot[p][0], 1, pot[p][1], 2f, 0.8f + held[p] * 0.1f);
                    f.particle("LANDING_HONEY", pot[p][0], 1.2f, pot[p][1], 8, 0.6f);
                    break;
                }
            }
        }
        if (taken >= drones) stage.release(hunted);
    }

    @Override
    protected boolean done() {
        return taken >= drones;
    }

    @Override
    protected void look(int t, Frame f) {
        hazards(t, f);
        float grow = smooth(t / 14f);
        Sys.pose(f, router).at(0, -2.6f * (1 - grow), 0);
        for (int i = 0; i < pots; i++) {
            Sys.pose(f, jars[i]).at(pot[i][0], -1.1f * (1 - grow), pot[i][1]);
            float full = held[i] / (float) capacity;
            if (held[i] == 0) f.bone(fills[i]).hide();
            else Sys.pose(f, fills[i]).at(pot[i][0], 0, pot[i][1]).scale(1, 0.1f + full * 0.75f, 1);
            if (t % 7 == i % 7) f.dust(held[i] < capacity ? Sys.GOLD : Sys.BAD, pot[i][0], 1.5f, pot[i][1], 3, 0.4f, 1.3f);
        }
        if (succeeded()) return;
        for (int i = 0; i < drones && i < 40; i++) {
            float x = drone[i][0], z = drone[i][1], y = 1.1f + 0.12f * sin(t * 0.4 + i);
            float yaw = 0;
            if (stuck[i] >= 0) {
                double a = i * 2.4;
                x = pot[stuck[i]][0] + sin(a) * 0.55f;
                z = pot[stuck[i]][1] + cos(a) * 0.55f;
                y = 0.5f;
                yaw = (float) a;
            } else if (past[Math.max(0, Math.min(t, past.length - 1))] != null) {
                float[] at = past[Math.min(t, past.length - 1)];
                yaw = (float) Math.atan2(at[0] - x, at[1] - z);
            }
            f.prop("drone" + i, "mob:bee", x, y, z, yaw, 0.9f * stage.size());
            if (stuck[i] < 0 && t % 6 == i % 6) f.dust(Sys.VIRUS, x, 1f, z, 2, 0.15f, 1.2f);
        }
    }

    @Override
    protected Coach job(int t, Actor me) {
        if (taken >= drones || t < 10) return Coach.NONE;
        int who = Math.floorMod(me.id.hashCode(), next.length);
        float[] to = pot[next[who] % pots];
        if (me.distanceXZ(to[0], to[1]) < 1.1f) {
            next[who]++;
            to = pot[next[who] % pots];
        }
        return Coach.run(to[0], to[1], "Keep moving: through the pots");
    }
}
