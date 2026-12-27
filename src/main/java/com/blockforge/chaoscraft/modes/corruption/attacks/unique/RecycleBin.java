package com.blockforge.chaoscraft.modes.corruption.attacks.unique;

import com.blockforge.chaoscraft.api.rig.*;

/**
 * Infected files are lying about and the disk is filling. Drag each one to the recycle bin. A held file
 * leaks behind you, so keep going, and one held too long gets into your blood. Binning one cures a stack.
 */
public class RecycleBin extends SysJob {
    private static final float BZ = 5.5f;

    private int files, next, held, hold;
    private Tasks.Carry carry;
    private float[][] from;
    private Actor holder;
    private Bone bin, lid;
    private Bone[] disks, leaks;
    private final float[][] leak = new float[8][3];
    private int leaked;

    @Override
    protected void make() {
        files = Math.round(stage.option("files"));
        hold = Math.max(70, ticks(stage.option("hold-ticks")));
        from = new float[files][];
        float turn = stage.random.nextFloat() * 1.2f - 0.6f;
        for (int i = 0; i < files; i++) {
            // Round the back half, away from the bin
            double a = Math.PI * (0.55 + 0.9 * (files == 1 ? 0.5 : i / (files - 1.0))) + turn;
            from[i] = new float[]{sin(a) * 8.5f, cos(a) * 8.5f};
        }
        carry = new Tasks.Carry(from[0][0], from[0][1], 0, BZ);
        bin = bone();
        for (int i = 0; i < 10; i++) {
            double a = Sys.TAU * i / 10;
            bin.add(Sys.box(i % 2 == 0 ? "light_gray_concrete" : "gray_concrete", sin(a) * 1.3f, 1.1f, cos(a) * 1.3f,
                    0.86f, 2.2f, 0.16f).rotY(a));
        }
        Sys.outline(bin, "lime_concrete", 1.8f, 1.8f, 0.14f, 0.06f);
        lid = bone();
        for (int i = 0; i < 4; i++) lid.add(Sys.box("iron_block", 0, 0, 1.3f, 3f, 0.2f, 0.8f).rotY(Math.PI / 4 * i));
        lid.add(Sys.box("iron_block", 0, 0.22f, 1.3f, 0.7f, 0.24f, 0.24f));
        disks = new Bone[files];
        for (int i = 0; i < files; i++) {
            disks[i] = bone();
            disks[i].add(Sys.box("blue_concrete", 0, 0, 0, 0.9f, 0.9f, 0.2f));
            disks[i].add(Sys.box("iron_block", 0.05f, 0.27f, 0, 0.5f, 0.3f, 0.23f));
            disks[i].add(Sys.box("white_concrete", 0, -0.18f, 0, 0.62f, 0.4f, 0.23f));
            disks[i].add(Sys.box("magenta_concrete", 0.18f, -0.2f, 0, 0.24f, 0.24f, 0.26f));
        }
        leaks = new Bone[leak.length];
        for (int i = 0; i < leaks.length; i++) {
            leaks[i] = bone();
            com.blockforge.chaoscraft.modes.corruption.attacks.display.Rot.disc(leaks[i], "purple_concrete", 1, 0.08f, 0.05f);
            leak[i][2] = -1000;
        }
        int every = Math.max(60, ticks(stage.option("empty-ticks")));
        float speed = 0.28f * stage.speed();
        for (int start = stage.warn() + 36; start < deadline(); start += every) {
            for (int k = 0; k * speed < 18 && start + k < deadline(); k++) {
                plan(start + k, 1, new Hit.Ring(0, BZ, 2.2f + k * speed, 0.5f, 0, Sys.LOW));
            }
        }
    }

    @Override
    protected int window() {
        return 80 + files * 120;
    }

    @Override
    protected String task() {
        return "Drag every infected file into the bin. Keep moving while you hold one.";
    }

    @Override
    protected void work(int t, Frame f) {
        Actor before = holder;
        carry.update(stage.actors);
        holder = null;
        if (carry.held()) {
            for (Actor actor : stage.actors) {
                if (actor.distanceXZ(carry.x(), carry.z()) < 0.05f) holder = actor;
            }
        }
        if (holder != null) {
            if (before == null) f.sound("entity.item.pickup", holder.pos.x, 1, holder.pos.z, 2f, 0.7f);
            held++;
            if (held % 8 == 4 && t + 30 < deadline()) {
                float[] p = leak[leaked++ % leak.length];
                p[0] = holder.pos.x;
                p[1] = holder.pos.z;
                p[2] = t + 24;
                plan(t + 24, 5, new Hit.Circle(p[0], p[1], 0.9f * stage.size(), 0, Sys.FULL));
            }
            if (held >= hold) {
                held = 0;
                f.affect("infection", 1, holder.pos.x, holder.pos.z, 0.5f);
                Sys.buzz(f, holder.pos.x, 2, holder.pos.z);
            }
        } else {
            held = 0;
        }
        if (carry.delivered()) {
            if (before != null) stage.release(before);
            Sys.ding(f, 0, 2.6f, BZ);
            f.sound("item.armor.equip_iron", 0, 2, BZ, 3f, 0.7f);
            next++;
            if (next < files) carry = new Tasks.Carry(from[next][0], from[next][1], 0, BZ);
        }
    }

    @Override
    protected boolean done() {
        return next >= files;
    }

    @Override
    protected void look(int t, Frame f) {
        hazards(t, f);
        float grow = smooth(t / 14f);
        Sys.pose(f, bin).at(0, -2.4f * (1 - grow), BZ);
        boolean near = !succeeded() && carry.held() && Sys.dist(carry.x(), carry.z(), 0, BZ) < 4.5f;
        Sys.pose(f, lid).at(0, 2.3f - 2.4f * (1 - grow), BZ - 1.3f).rotX(near ? -1.3 : -0.08 - 0.06 * sin(t * 0.2));
        for (int i = 0; i < files; i++) {
            if (i < next || succeeded()) {
                f.bone(disks[i]).hide();
                continue;
            }
            boolean current = i == next;
            float x = current ? carry.x() : from[i][0], z = current ? carry.z() : from[i][1];
            float y = current && carry.held() ? 2.6f : 0.8f + 0.15f * sin(t * 0.2 + i);
            Sys.pose(f, disks[i]).at(x, y, z).rotY(t * 0.06).scale(grow);
            if (current && t % 5 == 0) f.particle("WITCH", x, y, z, 3, 0.3f);
        }
        for (int i = 0; i < leaks.length; i++) {
            float since = t - (leak[i][2] - 24);
            if (since < 0 || since > 32 || succeeded()) {
                f.bone(leaks[i]).hide();
                continue;
            }
            float r = (0.3f + 0.6f * smooth(since / 24f)) * stage.size();
            Sys.pose(f, leaks[i]).at(leak[i][0], 0, leak[i][1]).scale(r, t >= leak[i][2] ? 6 : 1, r);
            if (t == (int) leak[i][2]) Sys.burst(f, leak[i][0], 0.6f, leak[i][1], 0.4f);
        }
    }

    @Override
    protected Coach job(int t, Actor me) {
        return next >= files ? Coach.NONE : carry.coach(me, "Grab the file", "Bin it, and keep moving");
    }
}
