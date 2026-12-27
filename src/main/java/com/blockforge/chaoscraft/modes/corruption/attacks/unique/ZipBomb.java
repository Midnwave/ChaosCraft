package com.blockforge.chaoscraft.modes.corruption.attacks.unique;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

/**
 * A tiny archive that will not stop unpacking itself. Every punch zips one layer back up and it jumps
 * away; every so often it grows another. Zip it to nothing. The more infected you are, the further it has
 * to unpack.
 */
public class ZipBomb extends SysJob {
    private static final int MOST = 10;

    private int layers, grows, growEvery, fileEvery;
    private int zipped, grown, struckAt = -100, movedAt = -100;
    private float x, z, fromX, fromZ;
    private double angle;
    private Bone core, zip;
    private Bone[] shells, files;
    private final float[][] file = new float[3][3];
    private int dropped;

    @Override
    protected void make() {
        layers = Math.round(stage.option("layers"));
        grows = 2 + Math.min(2, stage.stacks(stage.target));
        growEvery = Math.max(50, ticks(stage.option("grow-ticks")));
        fileEvery = Math.max(36, ticks(stage.option("file-ticks")));
        angle = stage.random.nextDouble() * Math.PI * 2;
        x = sin(angle) * 5.5f;
        z = cos(angle) * 5.5f;
        fromX = x;
        fromZ = z;
        core = bone();
        core.add(Sys.box("chest", 0, 0.8f, 0, 0.8f, 0.8f, 0.8f));
        zip = bone();
        for (int i = 0; i < 6; i++) zip.add(Sys.box("yellow_concrete", (i % 2) * 0.12f - 0.06f, 0.15f * i, 0, 0.2f, 0.12f, 0.2f));
        zip.add(Sys.box("iron_block", 0, 1f, 0, 0.3f, 0.4f, 0.14f));
        shells = new Bone[MOST];
        String[] looks = {"purple_concrete", "magenta_concrete", "cyan_concrete"};
        for (int i = 0; i < MOST; i++) {
            shells[i] = bone();
            float s = 1.1f + i * 0.46f;
            for (int a = -1; a <= 1; a += 2) {
                for (int b = -1; b <= 1; b += 2) {
                    shells[i].add(Sys.box(looks[i % 3], 0, 0.8f + a * s / 2, b * s / 2, s, 0.09f, 0.09f));
                    shells[i].add(Sys.box(looks[i % 3], a * s / 2, 0.8f, b * s / 2, 0.09f, s, 0.09f));
                    shells[i].add(Sys.box(looks[i % 3], a * s / 2, 0.8f + b * s / 2, 0, 0.09f, 0.09f, s));
                }
            }
        }
        files = new Bone[file.length];
        for (int i = 0; i < files.length; i++) {
            files[i] = bone();
            files[i].add(Sys.box("white_concrete", 0, 0.6f, 0, 0.9f, 1.2f, 0.3f));
            files[i].add(Sys.box("light_gray_concrete", 0.3f, 1.06f, -0.01f, 0.3f, 0.3f, 0.34f));
            files[i].add(Sys.box("red_concrete", 0, 0.45f, 0, 0.7f, 0.22f, 0.34f));
            file[i][2] = -1000;
        }
        // Every time it unpacks, the drive it sits on sends a wave out
        float speed = 0.3f * stage.speed();
        for (int from = stage.warn() + growEvery; from < deadline(); from += growEvery) {
            for (int k = 0; k * speed < 12 && from + k < deadline(); k++) {
                plan(from + k, 1, new Hit.Ring(0, 0, 0.6f + k * speed, 0.5f, 0, Sys.LOW));
            }
        }
    }

    @Override
    protected float yardRadius() {
        return 10;
    }

    @Override
    protected int window() {
        return 100 + (layers + 4) * 70;
    }

    @Override
    protected String task() {
        return "Punch the archive to zip it up, a layer at a time, until nothing is left.";
    }

    private int size() {
        return Math.min(MOST, layers + grown - zipped);
    }

    private float reach(int size) {
        return (0.5f + size * 0.23f) * stage.size();
    }

    @Override
    protected List<Hit> hazardsAt(int t) {
        List<Hit> hits = new ArrayList<>(planned(t));
        if (t >= stage.warn() && size() > 0 && t >= movedAt + 12) {
            hits.add(new Hit.Circle(x, z, reach(size()), 0, Sys.ROOF));
        }
        return hits;
    }

    @Override
    protected void work(int t, Frame f) {
        if (size() > 0 && t >= movedAt + 8) f.target("zip", x, 0.8f, z, reach(size()) + 0.1f);
        if (t > stage.warn() && (t - stage.warn()) % growEvery == 0) {
            if (grown < grows) grown++;
            f.sound("block.chest.open", x, 1, z, 3f, 0.6f);
            f.particle("REVERSE_PORTAL", x, 1, z, 30, 1f);
        }
        if (t >= stage.warn() && (t - stage.warn()) % fileEvery == 0 && t + notice() + 3 < deadline()) {
            float[] p = file[dropped++ % file.length];
            p[0] = stage.target.pos.x;
            p[1] = stage.target.pos.z;
            p[2] = t + notice();
            plan(t + notice(), 4, new Hit.Circle(p[0], p[1], 1.5f * stage.size(), 0, Sys.ROOF));
        }
    }

    @Override
    protected boolean done() {
        return size() <= 0;
    }

    @Override
    protected void look(int t, Frame f) {
        hazards(t, f);
        float p = smooth((t - movedAt) / 12f);
        float cx = lerp(fromX, x, p), cz = lerp(fromZ, z, p);
        float hop = sin(p * Math.PI) * 4;
        float grow = smooth(t / 12f);
        int size = size();
        if (size <= 0) {
            f.bone(core).hide();
            f.bone(zip).hide();
        } else {
            float wobble = t - struckAt < 8 ? 0.7f : 1;
            Sys.pose(f, core).at(cx, hop, cz).rotY(t * 0.05).scale(grow * wobble);
            Sys.pose(f, zip).at(cx, hop + 1.4f + size * 0.23f, cz).scale(grow);
        }
        for (int i = 0; i < MOST; i++) {
            if (i >= size) {
                f.bone(shells[i]).hide();
                continue;
            }
            Sys.pose(f, shells[i]).at(cx, hop, cz).rotY(t * 0.02 * (i % 2 == 0 ? 1 : -1)).scale(grow);
        }
        for (int i = 0; i < files.length; i++) {
            float since = t - (file[i][2] - 16);
            if (since < 0 || since > 30 || succeeded()) {
                f.bone(files[i]).hide();
                continue;
            }
            float drop = clamp01(since / 16f);
            Sys.pose(f, files[i]).at(file[i][0], 11 * (1 - drop * drop), file[i][1]).rotY(t * 0.15).scale(stage.size());
            if (t == (int) file[i][2]) {
                f.particle("EXPLOSION", file[i][0], 0.5f, file[i][1], 2, 0.5f);
                f.sound("item.book.page_turn", file[i][0], 0.5f, file[i][1], 3f, 0.5f);
            }
        }
        if (succeeded() && t == succeededAt()) Sys.burst(f, cx, 1, cz, 1f);
    }

    @Override
    public void onStrike(String id, Actor by) {
        if (now - struckAt < 10 || size() <= 0) return;
        struckAt = now;
        zipped++;
        if (size() <= 0) return;
        fromX = x;
        fromZ = z;
        angle += (stage.random.nextBoolean() ? 1 : -1) * 2.1;
        x = sin(angle) * 5.5f;
        z = cos(angle) * 5.5f;
        movedAt = now;
    }

    @Override
    protected Coach job(int t, Actor me) {
        if (size() <= 0) return Coach.NONE;
        float r = reach(size());
        float dx = me.pos.x - x, dz = me.pos.z - z;
        float length = Math.max(0.1f, (float) Math.hypot(dx, dz));
        Coach go = Coach.run(x + dx / length * (r + 1.4f), z + dz / length * (r + 1.4f), "Zip it up").lookingAt(x, z);
        return length <= r + 3.2f ? go.striking("zip") : go;
    }
}
