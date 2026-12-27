package com.blockforge.chaoscraft.modes.corruption.attacks.scenery;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.corruption.attacks.display.BlightJob;
import com.blockforge.chaoscraft.modes.corruption.attacks.display.Rot;

import java.util.ArrayList;
import java.util.List;

/**
 * Sick ghasts ring the field and spit. Punch an orange fireball back and it burns the ghast that
 * threw it. A green one bursts in your face if you touch it: let it land, somewhere you are not.
 */
public class RotGhasts extends BlightJob {
    private final List<Boolean> shots = new ArrayList<>();
    private float[][] ghast;
    private int[] died;
    private Bone trees;
    private Tasks.Volley volley;
    private int count, flight, pause, shot, shooter, fired = -1000;
    private boolean rotten, popped;
    private float spotX, spotZ, dripX, dripZ;
    private int dripAt = -1000;

    @Override
    protected void make() {
        count = Math.round(stage.option("ghasts"));
        flight = Math.max(32, ticks(52));
        pause = Math.max(8, ticks(14));
        int bad = Math.round(stage.option("rotten"));
        for (int i = 0; i < count; i++) shots.add(false);
        for (int i = 0; i < bad; i++) shots.add(stage.random.nextInt(shots.size() + 1), true);
        ghast = new float[count][];
        died = new int[count];
        float turn = stage.random.nextFloat() * 6.283f;
        for (int i = 0; i < count; i++) {
            ghast[i] = around(i, count, 11.5f, turn);
            died[i] = -1;
        }
        trees = bone();
        for (int i = 0; i < 9; i++) {
            float[] at = around(i, 9, 13.6f, turn + 0.3f);
            Rot.deadTree(trees, at[0], at[1], i);
        }
    }

    @Override
    protected int window() {
        return 140 + (count * 2 + Math.round(stage.option("rotten"))) * 68;
    }

    @Override
    protected float yardRadius() {
        return 12;
    }

    @Override
    protected String task() {
        return "Punch the orange fireballs back. Never the green.";
    }

    private int alive() {
        int n = 0;
        for (int d : died) if (d < 0) n++;
        return n;
    }

    private void launch(int t) {
        rotten = shot < shots.size() && shots.get(shot);
        popped = false;
        shot++;
        int pick = stage.random.nextInt(Math.max(1, alive()));
        for (int i = 0; i < count; i++) {
            if (died[i] < 0 && pick-- == 0) shooter = i;
        }
        // Green ones are dropped on you; orange ones have to be gone to
        if (rotten) {
            spotX = stage.target.pos.x;
            spotZ = stage.target.pos.z;
        } else {
            double a = stage.random.nextDouble() * Math.PI * 2;
            float r = 2 + stage.random.nextFloat() * 4;
            spotX = sin(a) * r;
            spotZ = cos(a) * r;
        }
        volley = new Tasks.Volley(ghast[shooter][0], 5.5f, ghast[shooter][1], spotX, spotZ, t, flight, 0);
        fired = t;
        if (rotten) plan(t + flight, 3, new Hit.Circle(spotX, spotZ, 2.5f * stage.size(), 0, 2.6f));
    }

    @Override
    protected void work(int t, Frame f) {
        if (volley == null) {
            if (t >= stage.warn() && t >= fired + pause && alive() > 0) launch(t);
        } else {
            int back = volley.returned();
            if (volley.update(f, t)) {
                if (!rotten) {
                    f.hit(new Hit.Circle(spotX, spotZ, 2f * stage.size(), 0, 2.6f));
                    plan(t + 1, 44, new Hit.Circle(spotX, spotZ, 1.6f * stage.size(), 0, 2));
                }
                Rot.boom(f, spotX, 0.5f, spotZ);
                f.particle(rotten ? "ITEM_SLIME" : "FLAME", spotX, 0.6f, spotZ, 50, 1.5f);
                volley = null;
                fired = t;
            } else if (volley.returned() > back) {
                died[shooter] = t;
                f.sound("entity.ghast.death", ghast[shooter][0], 5, ghast[shooter][1], 4f, 0.8f);
                f.particle("EXPLOSION", ghast[shooter][0], 5.5f, ghast[shooter][1], 8, 1.5f);
                volley = null;
                fired = t;
            }
        }
        int weep = Math.max(notice() + 14, ticks(stage.option("drip-ticks")));
        if (t >= stage.warn() && (t - stage.warn()) % weep == weep / 2 && t + notice() < deadline()) {
            dripX = stage.target.pos.x;
            dripZ = stage.target.pos.z;
            dripAt = t + notice();
            plan(dripAt, 3, new Hit.Circle(dripX, dripZ, 1.5f * stage.size(), 0, 2.4f));
        }
    }

    @Override
    public void onStrike(String id, Actor by) {
        if (!id.equals(Tasks.Volley.ID) || volley == null) return;
        if (!rotten) {
            volley.strike(now);
        } else if (!popped) {
            // It splits: some on you, the rest still on its way down
            popped = true;
            plan(now + 1, 3, new Hit.Circle(by.pos.x, by.pos.z, 2f, 0, 3));
        }
    }

    @Override
    protected void look(int t, Frame f) {
        hazards(t, f);
        float rise = smooth(t / 26f);
        Rot.pose(f, trees).at(0, -8 * (1 - rise), 0);
        for (int i = 0; i < count; i++) {
            float x = ghast[i][0], z = ghast[i][1];
            float fall = died[i] < 0 ? 0 : (t - died[i]) / 26f;
            if (fall >= 1) continue;
            boolean angry = volley != null && shooter == i && t - fired < 14;
            float y = 4.4f + 0.5f * sin(t * 0.09 + i * 2) + (1 - rise) * 10 - fall * fall * 5;
            float yaw = (float) Math.toDegrees(Math.atan2(x, -z));
            f.prop("ghast" + i, "mob:ghast", x, y, z, yaw + fall * 500, (angry ? 0.72f : 0.6f) * (1 - fall * 0.6f));
            if (t % 6 == i % 6) f.particle("WARPED_SPORE", x, y + 1.5f, z, 10, 1.4f);
            if (died[i] >= 0) f.particle("LARGE_SMOKE", x, y + 1, z, 5, 0.6f);
        }
        if (volley != null && !succeeded() && t < deadline() && volley.flying(t)) {
            float[] at = volley.at(t);
            f.prop("shot", rotten ? "item:slime_ball" : "item:fire_charge", at[0], at[1] - 0.4f, at[2], t * 0.5f, 2.6f);
            f.dust(rotten ? Rot.SICK : Rot.AMBER, at[0], at[1], at[2], 8, 0.4f, 1.8f);
            f.particle(rotten ? "SNEEZE" : "FLAME", at[0], at[1], at[2], 4, 0.25f);
            if (t % 4 == 0 && !volley.returning()) {
                Rot.ringDust(f, rotten ? Rot.SICK : Rot.AMBER, spotX, spotZ, (rotten ? 2.5f : 2f) * stage.size(), 0.1f, 18);
            }
            if (t == fired) {
                f.sound("entity.ghast.warn", ghast[shooter][0], 5, ghast[shooter][1], 4f, rotten ? 0.5f : 1.1f);
                f.sound("entity.ghast.shoot", ghast[shooter][0], 5, ghast[shooter][1], 4f, rotten ? 0.6f : 1f);
            }
        }
        if (!succeeded() && t < dripAt && t % 3 == 0) {
            // A gob of rot coming down on the marked spot
            float y = 1 + 7f * (dripAt - t) / notice();
            f.particle("DRIPPING_OBSIDIAN_TEAR", dripX, y, dripZ, 6, 0.5f);
            f.dust(Rot.PURPLE, dripX, y, dripZ, 6, 0.35f, 1.6f);
        }
        if (!succeeded() && t == dripAt) {
            f.particle("ITEM_SLIME", dripX, 0.4f, dripZ, 30, 1.2f);
            f.sound("block.slime_block.break", dripX, 0, dripZ, 3f, 0.6f);
        }
        if (t % 8 == 0) f.particle("ASH", 0, 4, 0, 60, 8f);
        if (t == 1) f.sound("entity.ghast.scream", 0, 6, 0, 4f, 0.6f);
    }

    @Override
    protected boolean done() {
        return alive() == 0;
    }

    @Override
    protected Coach job(int t, Actor me) {
        if (volley == null || rotten) return Coach.NONE;
        return volley.coach(me, t, "Punch it back!");
    }
}
