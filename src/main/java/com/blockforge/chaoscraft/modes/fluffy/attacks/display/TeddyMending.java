package com.blockforge.chaoscraft.modes.fluffy.attacks.display;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.fluffy.attacks.dodge.FluffyShapes;
import com.blockforge.chaoscraft.modes.fluffy.attacks.kit.FluffyJob;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

/**
 * A giant teddy has split its seam and its stuffing is all over the floor. Gather every tuft before it
 * bursts, while the runaway sewing needle stabs down where you are standing.
 */
final class TeddyMending extends FluffyJob {
    private static final float BEAR_Z = 10;

    private record Stab(int at, float x, float z) {}

    private Bone body, head, puffs, button;
    private Bone[] tufts, needles;
    private final Tasks.Pickups stuffing = new Tasks.Pickups();
    private final List<Stab> stabs = new ArrayList<>();
    private int[] takenAt;
    private int next, every, extra;

    @Override
    protected void make() {
        size = stage.size();
        int count = Math.round(stage.option("tufts"));
        every = beat(stage.option("stab-every"));
        extra = Math.round(stage.option("needles")) - 1;
        next = stage.warn() - beat(28) + 8;

        body = bone();
        FluffyShapes.ball(body, "brown_wool", 0, 2.3f, 0, 2.2f);
        FluffyShapes.ball(body, "white_wool", 0, 2.2f, -1.3f, 1.1f);
        for (int side = -1; side <= 1; side += 2) {
            FluffyShapes.ball(body, "brown_wool", side * 2.3f, 2.7f, -0.6f, 0.75f);
            FluffyShapes.ball(body, "brown_wool", side * 1.5f, 0.75f, -1.7f, 0.85f);
            FluffyShapes.ball(body, "white_wool", side * 1.5f, 0.75f, -2.45f, 0.5f);
        }
        for (int i = 0; i < 7; i++) {
            body.add(FluffyShapes.box("red_wool", 0, 1.0f + i * 0.4f, -2.45f, 0.7f, 0.1f, 0.1f)
                    .rotZ(i % 2 == 0 ? 0.6 : -0.6));
        }
        head = bone();
        FluffyShapes.teddyHead(head, 0, 1.5f, "brown_wool", "white_wool");
        button = bone();
        FluffyShapes.disc(button, "black_concrete", 0, 0, 0, 0.3f, 0.1f);
        puffs = bone();
        for (int i = 0; i < 5; i++) {
            FluffyShapes.ball(puffs, "white_wool", (i % 2 == 0 ? -0.25f : 0.25f), -1.0f + i * 0.5f, 0, 0.3f);
        }

        float turn = stage.random.nextFloat() * 6.28f;
        tufts = new Bone[count];
        takenAt = new int[count];
        for (int i = 0; i < count; i++) {
            float[] at = around(i, count, i % 2 == 0 ? 5.6f : 7.6f, turn);
            stuffing.add(at[0], at[1]);
            tufts[i] = bone();
            FluffyShapes.ball(tufts[i], "white_wool", 0, 0, 0, 0.45f);
            FluffyShapes.ball(tufts[i], "white_wool", 0.35f, -0.2f, 0.1f, 0.3f);
            FluffyShapes.ball(tufts[i], "white_wool", -0.3f, -0.15f, -0.2f, 0.28f);
        }
        needles = new Bone[9];
        for (int i = 0; i < needles.length; i++) {
            needles[i] = bone();
            FluffyShapes.add(needles[i], "iron_block", 0, 2.4f, 0, 0.28f, 4.8f, 0.28f);
            FluffyShapes.add(needles[i], "iron_block", 0, 0.1f, 0, 0.14f, 0.4f, 0.14f);
            FluffyShapes.add(needles[i], "iron_block", -0.25f, 5.1f, 0, 0.18f, 0.9f, 0.28f);
            FluffyShapes.add(needles[i], "iron_block", 0.25f, 5.1f, 0, 0.18f, 0.9f, 0.28f);
            FluffyShapes.add(needles[i], "iron_block", 0, 5.6f, 0, 0.68f, 0.2f, 0.28f);
            needles[i].add(Shapes.beam("red_wool", new Vector3f(0, 5.1f, 0), new Vector3f(1.6f, 7.4f, 0), 0.14f)
                    .ghost());
        }
    }

    @Override
    protected float yardRadius() {
        return 10;
    }

    @Override
    protected int window() {
        return stuffing.size() * 52 + 150;
    }

    @Override
    protected String task() {
        return "Gather the stuffing before the seam bursts";
    }

    @Override
    protected void work(int t, Frame f) {
        int got = stuffing.take(stage.actors);
        if (got >= 0) {
            takenAt[got] = t;
            f.sound("block.wool.break", stuffing.x(got), 1, stuffing.z(got), 3f, 1.3f);
            f.sound("entity.item.pickup", stuffing.x(got), 1, stuffing.z(got), 2f, 0.8f);
            f.particle("CLOUD", stuffing.x(got), 0.8f, stuffing.z(got), 12, 0.4f);
        }
    }

    @Override
    protected boolean done() {
        return stuffing.all();
    }

    private void stab(int t, float x, float z) {
        int at = t + beat(28);
        stabs.add(new Stab(at, x, z));
        dangers.add(at, at + 4, new Hit.Circle(x, z, 1.4f * size, 0, 3));
    }

    @Override
    protected void pose(int t, Frame f) {
        if (!succeeded() && t >= next && t < deadline() - beat(28)) {
            float[] at = aim(stage.target, 0.8f);
            stab(t, at[0], at[1]);
            for (int i = 0; i < extra; i++) {
                double a = stage.random.nextDouble() * Math.PI * 2;
                float r = 3 + stage.random.nextFloat() * 5.5f;
                stab(t, sin(a) * r, cos(a) * r);
            }
            next = t + every;
        }
        float rise = smooth(t / 16f);
        float strain = succeeded() ? 0 : urgency();
        float shiver = sin(t * 1.9) * 0.05f * strain;
        f.bone(body).at(shiver, -6 * (1 - rise), BEAR_Z).scale(1 + 0.1f * strain, 1, 1 + 0.1f * strain);
        boolean mended = succeeded() && t > succeededAt() + 6;
        f.bone(head).at(shiver, 5.5f - 6 * (1 - rise), BEAR_Z - 0.3f).rotY(Math.PI)
                .rotZ(mended ? 0.25 * sin(t * 0.3) : 0.1 * sin(t * 0.07));
        Frame.State knot = f.bone(button).at(0, 3.2f, BEAR_Z - 2.5f).rotX(Math.PI / 2);
        if (!mended) knot.hide();
        Frame.State fluff = f.bone(puffs).at(shiver * 3, 2.3f - 6 * (1 - rise), BEAR_Z - 2.3f - 0.3f * strain)
                .scale(1 + strain);
        if (mended) fluff.hide();
        if (mended && t == succeededAt() + 8) {
            f.particle("HEART", 0, 5, BEAR_Z - 2, 20, 1.6f);
            f.sound("block.note_block.chime", 0, 4, BEAR_Z, 3f, 1.5f);
        }

        for (int i = 0; i < tufts.length; i++) {
            Frame.State tuft = f.bone(tufts[i]);
            if (!stuffing.taken(i)) {
                tuft.at(stuffing.x(i), (0.8f + 0.25f * sin(t * 0.15 + i)) * rise, stuffing.z(i)).rotY(t * 0.05 + i);
                if (t % 8 == i % 8) f.particle("END_ROD", stuffing.x(i), 1.5f, stuffing.z(i), 1, 0.3f);
            } else {
                float k = (t - takenAt[i]) / 12f;
                if (k >= 1) tuft.hide();
                else {
                    tuft.at(lerp(stuffing.x(i), 0, k), lerp(1, 2.5f, k) + sin(k * Math.PI) * 3,
                            lerp(stuffing.z(i), BEAR_Z - 2.3f, k)).scale(1 - 0.5f * k);
                }
            }
        }

        int used = 0;
        for (Stab stab : stabs) {
            int left = stab.at() - t;
            if (left < -12 || left > beat(28) || succeeded() || used >= needles.length) continue;
            float y = left > 7 ? 8 : left > 0 ? 8 * left / 7f : 0;
            f.bone(needles[used++]).at(stab.x(), y, stab.z()).rotY(stab.at());
            if (left == beat(28)) f.sound("item.trident.riptide_1", stab.x(), 4, stab.z(), 0.8f, 2f);
            if (left == 0) {
                f.sound("item.trident.hit_ground", stab.x(), 0, stab.z(), 3f, 0.9f);
                f.particle("CRIT", stab.x(), 0.4f, stab.z(), 20, 0.8f);
            }
        }
        for (int i = used; i < needles.length; i++) f.bone(needles[i]).hide();
        if (t == 6) f.sound("entity.sheep.shear", 0, 3, BEAR_Z, 3f, 0.5f);
    }

    @Override
    protected Coach job(int t, Actor me) {
        return stuffing.coach(me, "Gather the fluff");
    }
}
