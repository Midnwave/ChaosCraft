package com.blockforge.chaoscraft.modes.corruption.attacks.scenery;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.corruption.attacks.display.BlightJob;
import com.blockforge.chaoscraft.modes.corruption.attacks.display.Rot;

import java.util.ArrayList;
import java.util.List;

/**
 * End crystals feed a rift overhead and string beams between each other: low ones to hop, high ones to
 * duck, and one that comes for you. Shatter every crystal; each one gone takes its beams with it.
 */
public class SiphonWeb extends BlightJob {
    private static final class Beam {
        float x1, z1, x2, z2, height;
        int fires;
    }

    private final Tasks.WeakPoints crystals = new Tasks.WeakPoints();
    private final List<Beam> beams = new ArrayList<>();
    private float[][] spot;
    private Bone rift;
    private Bone[] plinths, rods;
    private int count, health, every, pulse;

    @Override
    protected void make() {
        count = Math.round(stage.option("crystals"));
        health = Math.round(stage.option("crystal-health"));
        every = Math.max(20, ticks(stage.option("pulse-ticks")));
        spot = new float[count][];
        plinths = new Bone[count];
        float turn = stage.random.nextFloat() * 6.283f;
        for (int i = 0; i < count; i++) {
            spot[i] = around(i, count, 7.8f, turn);
            crystals.add("crystal" + i, spot[i][0], 1.4f, spot[i][1], 0.9f, health);
            plinths[i] = bone();
            plinths[i].add(Rot.box("obsidian", 0, 0.25f, 0, 1.4f, 0.5f, 1.4f));
            plinths[i].add(Rot.box("crying_obsidian", 0, 0.55f, 0, 0.9f, 0.15f, 0.9f).rotY(0.78));
            for (int k = 0; k < 3; k++) {
                double a = 2.1 * k;
                plinths[i].add(Rot.beam("purpur_pillar", sin(a) * 1.1f, 0, cos(a) * 1.1f, sin(a) * 0.75f, 2.3f, cos(a) * 0.75f, 0.18f));
            }
        }
        rift = bone();
        Rot.orb(rift, "black_concrete", 0, 0, 0, 1.3f);
        for (int i = 0; i < 10; i++) {
            double a = Math.PI / 5 * i;
            rift.add(Rot.box("crying_obsidian", sin(a) * 2.3f, (i % 3 - 1) * 0.3f, cos(a) * 2.3f, 0.3f, 0.3f, 1.1f).rotY(a + 1.57));
        }
        rods = new Bone[8];
        for (int i = 0; i < rods.length; i++) {
            rods[i] = bone();
            rods[i].add(Rot.box(i % 2 == 0 ? "magenta_stained_glass" : "purple_stained_glass", 0, 0, 0, 0.3f, 0.3f, 1));
        }
    }

    @Override
    protected int window() {
        return 120 + count * (health * 10 + 65);
    }

    @Override
    protected String task() {
        return "Shatter every crystal. Hop, duck and dodge the beams.";
    }

    private void beam(int fires, float x1, float z1, float x2, float z2, float height) {
        Beam b = new Beam();
        b.x1 = x1;
        b.z1 = z1;
        b.x2 = x2;
        b.z2 = z2;
        b.height = height;
        b.fires = fires;
        beams.add(b);
        plan(fires, 3, hit(b));
    }

    private Hit hit(Beam b) {
        float width = 0.45f * stage.size();
        float low = b.height > 1.5f ? 1.55f : 0;
        float high = b.height < 0.5f ? 0.4f : b.height > 1.5f ? 3 : 2.4f;
        return new Hit.Lane(b.x1, b.z1, b.x2, b.z2, b.height == 1 ? width * 2.6f : width, low, high);
    }

    @Override
    protected void work(int t, Frame f) {
        int since = t - stage.warn();
        if (since < 0 || since % every != 0 || t + notice() >= deadline()) return;
        List<Integer> left = new ArrayList<>();
        for (int i = 0; i < count; i++) if (!crystals.broken("crystal" + i)) left.add(i);
        if (left.isEmpty()) return;
        int fires = t + notice();
        beams.removeIf(b -> b.fires < t - 4);
        int kind = pulse++ % 3;
        if (kind == 2) {
            // One through where you stand
            float[] from = spot[left.get(stage.random.nextInt(left.size()))];
            float dx = stage.target.pos.x - from[0], dz = stage.target.pos.z - from[1];
            float length = Math.max(0.5f, (float) Math.hypot(dx, dz));
            beam(fires, from[0], from[1], from[0] + dx / length * (length + 6), from[1] + dz / length * (length + 6), 1);
        }
        float height = kind == 1 ? 2 : 0.2f;
        int strands = kind == 2 ? 1 : 3;
        for (int i = 0; i < strands; i++) {
            float[] a = spot[left.get((pulse + i) % left.size())];
            float[] b = left.size() > 1 ? spot[left.get((pulse + i + 1 + i % 2) % left.size())] : new float[]{0, 0};
            if (a == b) b = new float[]{0, 0};
            beam(fires, a[0], a[1], b[0], b[1], height);
        }
        f.sound("block.beacon.ambient", 0, 6, 0, 4f, kind == 1 ? 1.6f : 0.6f);
    }

    @Override
    protected void look(int t, Frame f) {
        hazards(t, f);
        if (!succeeded()) crystals.declare(f);
        float rise = smooth(t / 24f);
        Rot.pose(f, rift).at(0, 7.5f + (1 - rise) * 6, 0).rotY(t * 0.05).scale(succeeded()
                ? Math.max(0.05f, 1 - (t - succeededAt()) / 24f) : rise * (1 + 0.08f * sin(t * 0.2)));
        for (int i = 0; i < count; i++) {
            boolean broken = crystals.broken("crystal" + i);
            Rot.pose(f, plinths[i]).at(spot[i][0], -3 * (1 - rise) - (broken ? 0.3f : 0), spot[i][1]).rotZ(broken ? 0.12 : 0);
            if (broken) {
                if (t % 7 == 0) f.particle("LARGE_SMOKE", spot[i][0], 0.8f, spot[i][1], 3, 0.3f);
                continue;
            }
            f.prop("crystal" + i, "end_crystal", spot[i][0], 0.6f - 3 * (1 - rise), spot[i][1], 0, 1.2f);
            // The siphon up into the rift
            if (t % 4 == i % 4) {
                for (int k = 1; k < 9; k++) {
                    float p = (k + (t % 8) / 8f) / 10f;
                    f.dust(Rot.PURPLE, spot[i][0] * (1 - p), 1.6f + 5.9f * p, spot[i][1] * (1 - p), 1, 0.05f, 1.2f);
                }
            }
        }
        int used = 0;
        for (Beam beam : beams) {
            if (succeeded() || used >= rods.length) break;
            int until = beam.fires - t;
            if (until > notice() || until < -2) continue;
            float dx = beam.x2 - beam.x1, dz = beam.z2 - beam.z1;
            float length = (float) Math.hypot(dx, dz);
            float y = beam.height < 0.5f ? 0.2f : beam.height > 1.5f ? 2 : 1;
            float thick = until <= 0 ? (beam.height == 1 ? 2.6f : 1.4f) : 0.3f;
            Rot.pose(f, rods[used++]).at((beam.x1 + beam.x2) / 2, y, (beam.z1 + beam.z2) / 2)
                    .rotY((float) Math.atan2(dx, dz)).scale(thick, thick, length);
            if (until > 0 && t % 5 == 0) {
                Rot.trail(f, beam.height > 1.5f ? Rot.SOUL : beam.height < 0.5f ? Rot.AMBER : Rot.BLOOD,
                        beam.x1, beam.z1, beam.x2, beam.z2, y, 16);
            }
            if (until == 0) {
                f.sound("block.respawn_anchor.deplete", 0, 1, 0, 3f, 1.4f);
                Rot.trail(f, Rot.WHITE, beam.x1, beam.z1, beam.x2, beam.z2, y, 24);
            }
        }
        for (int i = used; i < rods.length; i++) f.bone(rods[i]).hide();
        if (t % 6 == 0) f.particle("REVERSE_PORTAL", 0, 7.5f, 0, 30, 1.5f);
        if (t == 1) f.sound("block.end_portal.spawn", 0, 6, 0, 2f, 1.3f);
    }

    @Override
    public void onStrike(String id, Actor by) {
        if (!crystals.strike(id, now) || !crystals.broken(id)) return;
        float[] at = spot[Integer.parseInt(id.substring(7))];
        beams.removeIf(b -> Math.hypot(b.x1 - at[0], b.z1 - at[1]) < 0.1 || Math.hypot(b.x2 - at[0], b.z2 - at[1]) < 0.1);
        // Lay the timetable again without the beams that went with it
        calm(now + 1);
        for (Beam b : beams) {
            int from = Math.max(b.fires, now + 1);
            if (from < b.fires + 3) plan(from, b.fires + 3 - from, hit(b));
        }
    }

    @Override
    protected boolean done() {
        return crystals.allBroken();
    }

    @Override
    protected Coach job(int t, Actor me) {
        return crystals.coach(me, "Shatter the crystal");
    }
}
