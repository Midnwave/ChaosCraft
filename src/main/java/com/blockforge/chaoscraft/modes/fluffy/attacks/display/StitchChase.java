package com.blockforge.chaoscraft.modes.fluffy.attacks.display;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.fluffy.attacks.dodge.FluffyShapes;
import com.blockforge.chaoscraft.modes.fluffy.attacks.kit.FluffyYard;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

/**
 * A runaway sewing machine stitches its way after you across the floor. Keep ahead of the needle, and
 * when the thread is about to be pulled tight, hop it or get off the seam.
 */
final class StitchChase extends FluffyYard {
    private static final int AHEAD = 6;
    private static final float REACH = 1.15f;

    private record Stitch(int at, float x, float z, float yaw) {}

    private Bone[] machines, needles, threads, stitchBones, taut;
    private final List<List<Stitch>> seams = new ArrayList<>();
    private final List<float[]> pulled = new ArrayList<>();
    private float[][] homes;
    private int count, gap, end, pullEvery, nextPull;

    @Override
    protected float yard() {
        return 9.5f;
    }

    @Override
    protected void make() {
        count = Math.round(stage.option("needles"));
        gap = Math.max(3, beat(5));
        end = stage.warn() + beat(stage.option("active-ticks"));
        pullEvery = Math.max(36, beat(stage.option("pull-every")));
        nextPull = stage.warn() + pullEvery;
        machines = new Bone[count];
        needles = new Bone[count];
        threads = new Bone[count];
        homes = new float[count][];
        double a = stage.random.nextDouble() * Math.PI * 2;
        for (int n = 0; n < count; n++) {
            double b = a + n * Math.PI;
            homes[n] = new float[]{sin(b) * 9, cos(b) * 9};
            seams.add(new ArrayList<>());

            // The machine, built facing +z with its arm reaching forward
            Bone m = machines[n] = bone();
            FluffyShapes.add(m, "stripped_spruce_log", 0, 0.4f, -0.3f, 4.6f, 0.8f, 2.2f);
            FluffyShapes.add(m, "pink_concrete", -1.5f, 2.2f, -0.3f, 1.2f, 2.8f, 1.2f);
            FluffyShapes.add(m, "pink_concrete", 0, 3.6f, -0.3f, 4.2f, 1.0f, 1.0f);
            FluffyShapes.add(m, "pink_concrete", 1.7f, 2.7f, -0.3f, 0.9f, 0.9f, 0.9f);
            FluffyShapes.add(m, "gold_block", 0, 3.65f, 0.24f, 3.4f, 0.16f, 0.06f);
            FluffyShapes.ring(m, "black_concrete", -2.3f, 2.9f, -0.3f, 0.01f, 4, 0.5f, 0.5f);
            for (int i = 0; i < 8; i++) {
                m.add(FluffyShapes.box("black_concrete", -2.3f, 2.9f, -0.3f, 0.2f, 0.25f, 1.9f)
                        .rotX(i * Math.PI / 4));
            }
            FluffyShapes.yarnBall(m, 4.6f, 0.55f, n == 0 ? "red_wool" : "blue_wool", "white_wool");
            FluffyShapes.add(m, "iron_block", 0, 4.15f, -0.3f, 0.15f, 0.3f, 0.15f);

            Bone needle = needles[n] = bone();
            FluffyShapes.add(needle, "iron_block", 0, 1.9f, 0, 0.18f, 3.2f, 0.18f);
            FluffyShapes.add(needle, "iron_block", 0, 0.2f, 0, 0.09f, 0.5f, 0.09f);
            FluffyShapes.add(needle, "light_gray_concrete", 0, 3.7f, 0, 0.7f, 0.5f, 0.7f);
            FluffyShapes.ring(needle, "iron_block", 0, 0.45f, 0, 0.6f, 10, 0.16f, 0.14f);
            threads[n] = bone();
            FluffyShapes.add(threads[n], n == 0 ? "red_wool" : "blue_wool", 0, 0, 0.5f, 0.09f, 0.09f, 1);
        }
        stitchBones = new Bone[44];
        for (int i = 0; i < stitchBones.length; i++) {
            stitchBones[i] = bone();
            FluffyShapes.add(stitchBones[i], i % 2 == 0 ? "red_wool" : "pink_wool", 0, 0, 0, 0.2f, 0.12f, 0.8f);
        }
        taut = new Bone[16];
        for (int i = 0; i < taut.length; i++) {
            taut[i] = bone();
            FluffyShapes.add(taut[i], "red_wool", 0, 0, 0.5f, 0.14f, 0.14f, 1);
        }
    }

    @Override
    public int duration() {
        return end + 30;
    }

    private void sew(int t) {
        for (int n = 0; n < count; n++) {
            List<Stitch> seam = seams.get(n);
            while (true) {
                int at = stage.warn() + seam.size() * gap + (n * gap / 2);
                if (at > end || at - AHEAD * gap > Math.max(1, t)) break;
                float fromX = seam.isEmpty() ? homes[n][0] : seam.get(seam.size() - 1).x();
                float fromZ = seam.isEmpty() ? homes[n][1] : seam.get(seam.size() - 1).z();
                float[] you = aim(stage.actors.get(n % stage.actors.size()), 0.3f);
                float dx = you[0] - fromX, dz = you[1] - fromZ, far = (float) Math.hypot(dx, dz);
                float yaw = far < 0.05f ? seam.size() * 0.9f : (float) Math.atan2(dx, dz);
                float step = Math.max(0.6f, Math.min(REACH, far));
                float x = fromX + sin(yaw) * step, z = fromZ + cos(yaw) * step;
                Stitch stitch = new Stitch(at, x, z, yaw);
                seam.add(stitch);
                plan(at, at + 2, new Hit.Circle(x, z, 0.85f * size, 0, 3));
            }
        }
    }

    /** Pulls the last stretch of every seam tight: a low whip along it. */
    private void pull(int at) {
        for (List<Stitch> seam : seams) {
            List<Stitch> part = new ArrayList<>();
            for (Stitch s : seam) if (s.at() >= at - 70 && s.at() <= at - 14) part.add(s);
            for (int i = 0; i + 1 < part.size(); i += 2) {
                Stitch from = part.get(i), to = part.get(Math.min(part.size() - 1, i + 2));
                pulled.add(new float[]{at, from.x(), from.z(), to.x(), to.z()});
                plan(at, at + 3, new Hit.Lane(from.x(), from.z(), to.x(), to.z(), 0.4f, 0, 0.55f));
            }
        }
    }

    @Override
    protected void play(int t, Frame f) {
        sew(t);
        if (t >= nextPull - 30 && nextPull <= end) {
            pull(nextPull);
            nextPull += pullEvery;
        }
        float rise = smooth(t / 18f);
        float gone = t > end ? smooth((t - end) / 20f) : 0;
        int used = 0;
        for (int n = 0; n < count; n++) {
            float mx = homes[n][0] * 1.33f, mz = homes[n][1] * 1.33f;
            float facing = (float) Math.atan2(-mx, -mz);
            f.bone(machines[n]).at(mx, -5 * (1 - rise) - 6 * gone, mz).rotY(facing);
            List<Stitch> seam = seams.get(n);
            float x = homes[n][0], z = homes[n][1], bob = 1.2f;
            for (int i = 0; i < seam.size(); i++) {
                Stitch s = seam.get(i);
                if (s.at() > t) {
                    float before = i == 0 ? stage.warn() - 10 : seam.get(i - 1).at();
                    float k = clamp01((t - before) / Math.max(1f, s.at() - before));
                    x = lerp(i == 0 ? homes[n][0] : seam.get(i - 1).x(), s.x(), smooth(k));
                    z = lerp(i == 0 ? homes[n][1] : seam.get(i - 1).z(), s.z(), smooth(k));
                    bob = sin(k * Math.PI) * 1.6f;
                    break;
                }
                x = s.x();
                z = s.z();
                bob = 0;
                if (t == s.at()) {
                    f.sound("block.wood.hit", s.x(), 0, s.z(), 1.6f, 1.9f);
                    f.particle("CRIT", s.x(), 0.2f, s.z(), 5, 0.3f);
                }
            }
            f.bone(needles[n]).at(x, bob + 6 * gone, z).rotY(t * 0.1);
            Vector3f spool = new Vector3f(mx, 4.6f - 5 * (1 - rise) - 6 * gone, mz);
            Vector3f top = new Vector3f(x, 3.9f + bob + 6 * gone, z);
            Vector3f way = top.sub(spool, new Vector3f());
            float length = way.length();
            Frame.State thread = f.bone(threads[n]).at(spool.x, spool.y, spool.z).scale(1, 1, length);
            thread.rot.set(new Quaternionf().rotationTo(new Vector3f(0, 0, 1), way.normalize()));
        }
        List<Stitch> recent = new ArrayList<>();
        for (List<Stitch> seam : seams) {
            int shown = 0;
            for (int i = seam.size() - 1; i >= 0 && shown < stitchBones.length / count; i--) {
                if (seam.get(i).at() > t) continue;
                recent.add(seam.get(i));
                shown++;
            }
        }
        for (int i = 0; i < stitchBones.length; i++) {
            Frame.State bone = f.bone(stitchBones[i]);
            if (i >= recent.size() || t > end) bone.hide();
            else bone.at(recent.get(i).x(), 0.08f, recent.get(i).z()).rotY(recent.get(i).yaw());
        }
        for (float[] line : pulled) {
            int before = (int) line[0] - t;
            if (before < -6 || before > 26 || used >= taut.length) continue;
            float dx = line[3] - line[1], dz = line[4] - line[2];
            float y = before > 0 ? 0.1f : before > -3 ? 0.4f : 0.1f;
            float shake = before > 0 ? sin(t * 2.5) * 0.06f : 0;
            f.bone(taut[used++]).at(line[1] + shake, y, line[2]).rotY(Math.atan2(dx, dz))
                    .scale(1, 1, (float) Math.hypot(dx, dz));
            if (before > 0 && before % 4 == 0) f.dust(0xFFE04A, line[1] + dx / 2, 0.4f, line[2] + dz / 2, 2, 0.3f, 1.2f);
            if (before == 0) f.particle("SWEEP_ATTACK", line[1] + dx / 2, 0.4f, line[2] + dz / 2, 1, 0.1f);
        }
        for (int i = used; i < taut.length; i++) f.bone(taut[i]).hide();
        for (float[] line : pulled) {
            if (t == (int) line[0] - 22) {
                f.sound("block.note_block.guitar", 0, 1, 0, 3f, 0.6f);
                f.notice("The thread's pulling tight: hop!", 0xFFE04A);
                break;
            }
            if (t == (int) line[0]) {
                f.sound("block.note_block.guitar", 0, 1, 0, 3f, 2f);
                break;
            }
        }
        if (t > stage.warn() && t <= end && t % 3 == 0) {
            f.sound("block.tripwire.click_on", homes[0][0] * 1.2f, 2, homes[0][1] * 1.2f, 1f, 1.6f);
        }
    }
}
