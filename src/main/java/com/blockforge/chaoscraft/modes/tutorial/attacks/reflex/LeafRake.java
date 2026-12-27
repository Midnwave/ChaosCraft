package com.blockforge.chaoscraft.modes.tutorial.attacks.reflex;

import com.blockforge.chaoscraft.api.rig.*;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

/**
 * The caretaker's rake comes through the yard, and you are standing right under one of its teeth.
 * Shift half a step so that you pass between two of them.
 */
class LeafRake extends Drill {
    private static final float FAR = 8;
    private static final int TEETH = 9, WAIT = 18;

    private final Bone[] teeth = new Bone[TEETH];
    private Bone head, leaves;
    private int passes, cycle;
    private float gap, speed, size;
    private double[] headings;
    private float[][] offsets;

    @Override
    protected void build() {
        passes = Math.round(stage.option("passes"));
        gap = stage.option("tine-gap");
        speed = Math.min(0.32f, stage.option("rake-speed") * stage.speed());
        size = stage.size();
        cycle = WAIT + (int) Math.ceil(FAR * 2 / speed) + 10;
        headings = new double[passes];
        offsets = new float[passes][];
        int quarter = stage.random.nextInt(4);
        for (int i = 0; i < passes; i++) {
            headings[i] = quarter * Math.PI / 2;
            quarter = (quarter + 1 + stage.random.nextInt(3)) % 4;
        }
        for (int k = 0; k < TEETH; k++) {
            Bone tooth = bone();
            tooth.add(Kit.box("iron_block", 0, 1.1f, 0, 0.3f * size, 1.9f, 0.22f * size));
            tooth.add(Kit.box("light_gray_concrete", 0, 0.18f, 0.06f, 0.2f * size, 0.36f, 0.3f * size));
            teeth[k] = tooth;
        }
        // Built with the handle reaching forward, toward -z, the way it is pulled
        head = bone();
        head.add(Kit.box("red_concrete", 0, 2.2f, 0, TEETH * gap, 0.3f, 0.34f));
        head.add(Kit.beam("stripped_oak_log", 0, 2.3f, 0, 0, 5.2f, -6.5f, 0.34f));
        head.add(Kit.beam("iron_block", -1.6f, 2.3f, 0, 0, 3.1f, -1.8f, 0.14f));
        head.add(Kit.beam("iron_block", 1.6f, 2.3f, 0, 0, 3.1f, -1.8f, 0.14f));
        head.add(Kit.box("green_concrete", 0, 5.0f, -6.0f, 0.5f, 0.5f, 0.9f).rotX(0.42));
        leaves = bone();
        String[] colours = {"orange_concrete", "yellow_concrete", "brown_concrete", "red_terracotta"};
        for (int i = 0; i < 46; i++) {
            double a = stage.random.nextDouble() * Math.PI * 2;
            float r = 1 + stage.random.nextFloat() * 5.5f;
            leaves.add(Kit.box(colours[i % colours.length], sin(a) * r, 0.02f + i * 0.001f, cos(a) * r,
                    0.34f, 0.03f, 0.24f).rotY(a * 3));
        }
        yard(Fence.circle(0, 0, 4));
    }

    @Override
    public int duration() {
        return stage.warn() + passes * cycle + 14;
    }

    private int start(int i) {
        return stage.warn() + i * cycle;
    }

    /** How far the rake still is from the middle on pass i; it goes from FAR to -FAR. */
    private float along(int i, int t) {
        return FAR - Math.max(0, t - start(i) - WAIT) * speed;
    }

    private float[] tooth(int i, int k, float along) {
        double h = headings[i];
        float off = offsets[i][k];
        return new float[]{sin(h) * along + cos(h) * off, cos(h) * along - sin(h) * off};
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        for (int i = 0; i < passes; i++) {
            if (offsets[i] == null || t < start(i) + WAIT) continue;
            float along = along(i, t);
            if (along < -FAR) continue;
            for (int k = 0; k < TEETH; k++) {
                if (Math.abs(offsets[i][k]) > 7) continue;
                float[] at = tooth(i, k, along);
                hits.add(new Hit.Circle(at[0], at[1], 0.26f * Math.min(1.25f, size), 0, 2.2f));
            }
        }
        return hits;
    }

    @Override
    protected void show(int t, Frame f) {
        countIn(t, f);
        hide(f, head);
        for (Bone tooth : teeth) hide(f, tooth);
        f.bone(leaves).at(0, -sunk(t), 0);
        if (t == stage.warn() - 30) f.notice("Stand between the teeth", 0xFFD040);
        for (int i = 0; i < passes; i++) {
            if (t == start(i)) {
                // Lined up so that a tooth is heading for where the player is going
                Vector3f aim = heading(WAIT + Math.round(FAR / speed));
                double h = headings[i];
                float side = (float) (aim.x * Math.cos(h) - aim.z * Math.sin(h));
                float first = side - Math.round(side / gap) * gap;
                offsets[i] = new float[TEETH];
                for (int k = 0; k < TEETH; k++) offsets[i][k] = first + (k - TEETH / 2) * gap;
                replan();
                f.sound("block.chain.place", sin(h) * FAR, 2, cos(h) * FAR, 4f, 0.7f);
            }
            if (offsets[i] == null || t < start(i) || t >= start(i) + cycle - 2) continue;
            float along = along(i, t);
            float rise = 7 * (1 - smooth((t - start(i)) / 12f)) + 7 * smooth((-along - FAR + 1) / 1.5f);
            double h = headings[i];
            reveal(f, head).at(sin(h) * along, rise, cos(h) * along).rotY(h);
            for (int k = 0; k < TEETH; k++) {
                if (Math.abs(offsets[i][k]) > 7) continue;
                float[] at = tooth(i, k, along);
                reveal(f, teeth[k]).at(at[0], rise, at[1]).rotY(h);
                if (t < start(i) + WAIT && t % 4 == 0) {
                    float[] end = tooth(i, k, -FAR * 0.6f);
                    Kit.line(f, 0xC08040, at[0], at[1], end[0], end[1], 0.15f, 8);
                }
            }
            if (t > start(i) + WAIT && t % 4 == 0 && along > -FAR) {
                f.sound("block.grindstone.use", sin(h) * along, 0, cos(h) * along, 0.7f, 1.4f);
                f.particle("DUST_PLUME", sin(h) * along, 0.2f, cos(h) * along, 14, 2f);
            }
        }
        cheer(t, f);
    }
}
