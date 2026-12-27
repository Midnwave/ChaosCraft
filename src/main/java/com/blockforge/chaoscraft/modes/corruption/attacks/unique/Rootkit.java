package com.blockforge.chaoscraft.modes.corruption.attacks.unique;

import com.blockforge.chaoscraft.api.rig.*;

/**
 * Something is hiding in one of the racks, and it looks exactly like the others. Each virus scan that sweeps
 * out from the middle shows it for a moment: punch that rack. It moves house every time you do.
 */
public class Rootkit extends SysJob {
    private static final float R = 7.5f;
    private static final int SHOWS = 20;

    private int count, hits, scanEvery, landed, host, scanned = -1000, struckAt = -100, guessed = -1;
    private float ringSpeed;
    private boolean known;
    private Actor guesser;
    private float[][] rack;
    private Bone scanner;
    private Bone[] racks, marks;
    private Bone eye;

    @Override
    protected void make() {
        count = Math.round(stage.option("racks"));
        hits = Math.round(stage.option("hits"));
        scanEvery = Math.max(44, ticks(stage.option("scan-ticks")));
        ringSpeed = 0.3f * stage.speed();
        host = stage.random.nextInt(count);
        rack = new float[count][];
        float turn = stage.random.nextFloat() * 6.283f;
        racks = new Bone[count];
        marks = new Bone[count];
        for (int i = 0; i < count; i++) {
            rack[i] = around(i, count, R, turn);
            racks[i] = bone();
            Sys.rack(racks[i], 0, 0, "lime_concrete");
            marks[i] = bone();
            marks[i].add(Sys.box("red_stained_glass", 0, 1.25f, 0, 1.35f, 2.7f, 1.05f));
        }
        eye = bone();
        eye.add(Sys.box("black_concrete", 0, 0, 0, 0.9f, 0.6f, 0.3f));
        eye.add(Sys.box("redstone_block", 0, 0, 0.16f, 0.36f, 0.36f, 0.08f));
        eye.add(Sys.box("redstone_block", 0, 0, -0.16f, 0.36f, 0.36f, 0.08f));
        for (int s = -1; s <= 1; s += 2) {
            eye.add(Sys.beam("crying_obsidian", s * 0.4f, 0, 0, s * 1.3f, -0.7f, 0, 0.14f));
            eye.add(Sys.beam("crying_obsidian", s * 0.4f, 0.1f, 0, s * 1.2f, 0.8f, 0, 0.14f));
        }
        scanner = bone();
        scanner.add(Sys.box("iron_block", 0, 0.3f, 0, 0.9f, 0.6f, 0.9f));
        scanner.add(Sys.box("sea_lantern", 0, 0.75f, 0, 0.5f, 0.3f, 0.5f));
        for (int from = stage.warn() + 8; from < deadline(); from += scanEvery) {
            for (int k = 0; 0.8f + k * ringSpeed < yardRadius() && from + k < deadline(); k++) {
                plan(from + k, 1, new Hit.Ring(0, 0, 0.8f + k * ringSpeed, 0.5f, 0, Sys.LOW));
            }
        }
    }

    @Override
    protected float yardRadius() {
        return 12;
    }

    @Override
    protected int window() {
        return 60 + hits * (Math.round(stage.option("scan-ticks")) + 45);
    }

    @Override
    protected String task() {
        return "Jump the virus scan, watch which rack lights red, and punch it.";
    }

    /** The tick the running scan reaches the racks. */
    private int shownAt(int t) {
        int first = stage.warn() + 8;
        if (t < first) return -1000;
        int from = first + (t - first) / scanEvery * scanEvery;
        return from + Math.round((R - 0.8f) / ringSpeed);
    }

    @Override
    protected void work(int t, Frame f) {
        int shows = shownAt(t);
        if (t == shows) {
            scanned = t;
            known = true;
            f.sound("block.note_block.cow_bell", rack[host][0], 2, rack[host][1], 3f, 0.6f);
        }
        if (t >= stage.warn() && (t - stage.warn()) % 40 == 12 && t + notice() + 4 < deadline()) {
            float x = stage.target.pos.x, z = stage.target.pos.z;
            plan(t + notice(), 4, new Hit.Circle(x, z, 1.2f * stage.size(), 0, Sys.ROOF));
        }
        if (t >= stage.warn()) {
            for (int i = 0; i < count; i++) f.target("rack" + i, rack[i][0], 1.4f, rack[i][1], 0.9f);
        }
    }

    @Override
    protected boolean done() {
        return landed >= hits;
    }

    @Override
    protected void look(int t, Frame f) {
        hazards(t, f);
        if (guessed >= 0) {
            f.affect("infection", 1, guesser.pos.x, guesser.pos.z, 0.5f);
            Sys.buzz(f, rack[guessed][0], 2, rack[guessed][1]);
            guessed = -1;
        }
        float grow = smooth(t / 14f);
        Sys.pose(f, scanner).at(0, -1 * (1 - grow), 0).rotY(t * 0.1);
        boolean showing = t - scanned < SHOWS && known;
        for (int i = 0; i < count; i++) {
            float x = rack[i][0], z = rack[i][1];
            float shake = t - struckAt < 8 && i == host ? 0.1f * sin(t * 3) : 0;
            Sys.pose(f, racks[i]).at(x + shake, -2.6f * (1 - grow), z).rotY(Math.atan2(-x, -z));
            if (i == host && showing && !succeeded()) Sys.pose(f, marks[i]).at(x, 0, z).rotY(Math.atan2(-x, -z));
            else f.bone(marks[i]).hide();
        }
        if (succeeded()) {
            float up = (t - succeededAt()) / 10f;
            Sys.pose(f, eye).at(0, 2.5f + up, 0).rotZ(t * 0.6).scale(Math.max(0.05f, 1 - up * 0.3f));
        } else if (showing) {
            Sys.pose(f, eye).at(rack[host][0], 3.4f + 0.15f * sin(t * 0.5), rack[host][1])
                    .rotY(Math.atan2(-rack[host][0], -rack[host][1]));
        } else {
            f.bone(eye).hide();
        }
        for (int i = 0; i < landed; i++) f.dust(Sys.CLEAN, -0.6f + i * 0.3f, 1.5f, 0, 2, 0.02f, 1.5f);
        if (t >= stage.warn() + 8 && (t - stage.warn() - 8) % scanEvery == 0 && !succeeded()) {
            f.sound("block.beacon.power_select", 0, 1, 0, 3f, 1.8f);
        }
    }

    @Override
    public void onStrike(String id, Actor by) {
        if (!id.startsWith("rack") || now - struckAt < 10) return;
        struckAt = now;
        int i = Integer.parseInt(id.substring(4));
        if (i == host) {
            landed++;
            stage.release(by);
            known = false;
            host = (host + 1 + stage.random.nextInt(count - 1)) % count;
        } else {
            guessed = i;
            guesser = by;
        }
    }

    @Override
    protected Coach job(int t, Actor me) {
        if (!known || landed >= hits) return Coach.go(me.pos.x * 0.4f, me.pos.z * 0.4f, "Wait for the scan");
        float x = rack[host][0], z = rack[host][1];
        Coach go = Coach.run(x * 0.76f, z * 0.76f, "It's in that one").lookingAt(x, z);
        return me.distanceXZ(x, z) <= 3 ? go.striking("rack" + host) : go;
    }
}
