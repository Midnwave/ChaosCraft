package com.blockforge.chaoscraft.modes.corruption.attacks.unique;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

/**
 * The antivirus cannot tell you from the virus: it deletes whatever is most infected. Stand so that a real
 * virus is between it and you, or right behind you, and get out of the way once it locks on.
 */
public class FalsePositive extends SysJob {
    private static final float TZ = 11.5f;
    private static final float LENGTH = 25;

    private int count, track, lock, pulse;
    private float[][] node;
    private boolean[] deleted;
    private int since, fireAt = -1;
    private float aimX, aimZ, endX, endZ;
    private Bone base, head, thin, thick;
    private Bone[] nodes;

    @Override
    protected void make() {
        count = Math.round(stage.option("nodes"));
        track = Math.max(30, ticks(stage.option("track-ticks")));
        lock = Math.max(16, ticks(stage.option("lock-ticks")));
        pulse = Math.max(50, ticks(70));
        since = stage.warn();
        node = new float[count][];
        deleted = new boolean[count];
        float turn = stage.random.nextFloat() * 6.283f;
        for (int i = 0; i < count; i++) node[i] = around(i, count, 4.2f + stage.random.nextFloat() * 2.2f, turn);
        base = bone();
        base.add(Sys.box("iron_block", 0, 0.4f, TZ, 2.2f, 0.8f, 1.6f));
        base.add(Sys.box("light_gray_concrete", 0, 1.3f, TZ, 0.8f, 1.2f, 0.8f));
        head = bone();
        head.add(Sys.box("white_concrete", 0, 0, 0, 1.6f, 1.6f, 0.9f));
        head.add(Sys.box("lime_concrete", 0, 0.15f, 0.48f, 1.1f, 0.8f, 0.08f));
        head.add(Sys.box("lime_concrete", 0, -0.35f, 0.48f, 0.7f, 0.7f, 0.08f).rotZ(0.78));
        head.add(Sys.box("white_concrete", -0.16f, -0.1f, 0.54f, 0.16f, 0.5f, 0.06f).rotZ(0.78));
        head.add(Sys.box("white_concrete", 0.14f, 0.05f, 0.54f, 0.16f, 0.85f, 0.06f).rotZ(-0.78));
        head.add(Sys.box("iron_block", 0, 0, 0.95f, 0.4f, 0.4f, 1.1f));
        head.add(Sys.box("sea_lantern", 0, 0, 1.55f, 0.5f, 0.5f, 0.16f));
        thin = bone();
        thin.add(Sys.box("lime_stained_glass", 0, 0, 0.5f, 1, 1, 1));
        thick = bone();
        thick.add(Sys.box("lime_stained_glass", 0, 0, 0.5f, 1, 1, 1));
        thick.add(Sys.box("sea_lantern", 0, 0, 0.5f, 0.4f, 0.4f, 1));
        nodes = new Bone[count];
        for (int i = 0; i < count; i++) {
            nodes[i] = bone();
            Sys.virus(nodes[i], 0, 1.2f, 0, 0.45f);
            nodes[i].add(Sys.box("purpur_pillar", 0, 0.35f, 0, 0.3f, 0.7f, 0.3f));
        }
    }

    @Override
    protected float yardRadius() {
        return 10;
    }

    @Override
    protected int window() {
        return 130 + count * (Math.round(stage.option("track-ticks")) + Math.round(stage.option("lock-ticks")) + 40);
    }

    @Override
    protected String task() {
        return "Put a virus in line with the antivirus and you, then step aside when it locks.";
    }

    @Override
    protected List<Hit> hazardsAt(int t) {
        List<Hit> hits = new ArrayList<>(planned(t));
        if (t >= stage.warn() && (t - stage.warn()) % pulse < 3) {
            for (int i = 0; i < count; i++) {
                if (!deleted[i]) hits.add(new Hit.Circle(node[i][0], node[i][1], 1.6f * stage.size(), 0, Sys.LOW));
            }
        }
        return hits;
    }

    private boolean locked(int t) {
        return fireAt >= 0 && t < fireAt;
    }

    @Override
    protected void work(int t, Frame f) {
        if (fireAt < 0 && t >= since) {
            Actor hunted = Sys.heaviest(stage);
            aimX = hunted.pos.x;
            aimZ = hunted.pos.z;
            if (t >= since + track) {
                float dx = aimX, dz = aimZ - TZ;
                float length = Math.max(0.5f, (float) Math.hypot(dx, dz));
                endX = dx / length * LENGTH;
                endZ = TZ + dz / length * LENGTH;
                fireAt = t + lock;
                plan(fireAt, 4, new Hit.Lane(0, TZ, endX, endZ, 1.2f * stage.size(), 0, Sys.ROOF));
                f.sound("block.beacon.activate", 0, 2, TZ, 4f, 1.8f);
            } else if ((t - since) % 10 == 0) {
                f.sound("block.note_block.pling", 0, 2, TZ, 2f, 0.6f + (t - since) / (float) track);
            }
        }
        if (fireAt >= 0 && t == fireAt) {
            f.sound("entity.warden.sonic_boom", 0, 2, TZ, 3f, 1.6f);
            for (int i = 0; i < count; i++) {
                if (deleted[i] || Sys.segment(node[i][0], node[i][1], 0, TZ, endX, endZ) > 1.3f * stage.size()) continue;
                deleted[i] = true;
                stage.release(Sys.heaviest(stage));
                Sys.boom(f, node[i][0], 1.2f, node[i][1]);
                Sys.ding(f, node[i][0], 2, node[i][1]);
            }
        }
        if (fireAt >= 0 && t >= fireAt + 16) {
            since = t;
            fireAt = -1;
        }
    }

    @Override
    protected boolean done() {
        for (boolean d : deleted) if (!d) return false;
        return true;
    }

    @Override
    protected void look(int t, Frame f) {
        hazards(t, f);
        float grow = smooth(t / 14f);
        Sys.pose(f, base).at(0, -2.4f * (1 - grow), 0);
        boolean firing = fireAt >= 0 && t >= fireAt && t < fireAt + 6 && !succeeded();
        float tx = locked(t) || firing ? endX : aimX, tz = locked(t) || firing ? endZ : aimZ;
        float yaw = (float) Math.atan2(tx, tz - TZ);
        Sys.pose(f, head).at(0, 2.6f - 2.4f * (1 - grow), TZ).rotY(yaw);
        Sys.hide(f, thin, thick);
        if (firing) {
            float w = 1.2f * stage.size() * (1 - (t - fireAt) / 8f);
            Sys.pose(f, thick).at(0, 1.1f, TZ).rotY(yaw).scale(w, w, LENGTH);
        } else if (locked(t) && !succeeded()) {
            Sys.pose(f, thin).at(0, 1.1f, TZ).rotY(yaw).scale(0.14f, 0.14f, LENGTH);
        } else if (t >= since && !succeeded() && t % 2 == 0) {
            float dx = aimX, dz = aimZ - TZ;
            float length = Math.max(0.5f, (float) Math.hypot(dx, dz));
            for (float d = 1; d < LENGTH; d += 1.1f) {
                f.dust(Sys.CLEAN, dx / length * d, 1.1f, TZ + dz / length * d, 1, 0, 1f);
            }
        }
        for (int i = 0; i < count; i++) {
            if (deleted[i]) {
                f.bone(nodes[i]).hide();
                continue;
            }
            float beat = t >= stage.warn() && (t - stage.warn()) % pulse > pulse - 8 ? 1.25f : 1;
            Sys.pose(f, nodes[i]).at(node[i][0], 0, node[i][1]).rotY(t * 0.04 + i).scale(grow * beat);
            if (t % 8 == i * 2 % 8) f.particle("WITCH", node[i][0], 1.2f, node[i][1], 3, 0.5f);
        }
    }

    @Override
    protected Coach job(int t, Actor me) {
        int pick = -1;
        float best = 1000;
        float[] spot = null;
        for (int i = 0; i < count; i++) {
            if (deleted[i]) continue;
            float dx = node[i][0], dz = node[i][1] - TZ;
            float length = Math.max(0.5f, (float) Math.hypot(dx, dz));
            float[] behind = {node[i][0] + dx / length * 2.6f, node[i][1] + dz / length * 2.6f};
            float far = (float) Math.hypot(behind[0], behind[1]);
            if (far > 9.4f) {
                behind[0] *= 9.4f / far;
                behind[1] *= 9.4f / far;
            }
            float d = me.distanceXZ(behind[0], behind[1]);
            if (d < best) {
                best = d;
                pick = i;
                spot = behind;
            }
        }
        if (pick < 0) return Coach.NONE;
        return Coach.run(spot[0], spot[1], locked(t) ? "Step aside!" : "Line the virus up");
    }
}
