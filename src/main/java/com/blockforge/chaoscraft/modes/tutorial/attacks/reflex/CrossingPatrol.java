package com.blockforge.chaoscraft.modes.tutorial.attacks.reflex;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.tutorial.attacks.display.Toy;
import org.joml.Vector3f;

import java.util.List;

/**
 * Road safety lesson. A zebra crossing paints itself under you just before the school bus comes down
 * it: get off. Then the patrol turns the STOP sign on you, and you stand stock still.
 */
class CrossingPatrol extends Drill {
    private static final float FROM = 12;
    private static final int WAIT = 24, CLEAR = 14, REST = 8;

    private Bone bus, stripes, patrol, stop, go;
    private int buses, freeze, drive, cycle;
    private float speed;
    private double[] headings;
    private float[] lanes;

    @Override
    protected void build() {
        buses = Math.round(stage.option("buses"));
        freeze = beat(stage.option("freeze-ticks"), 18);
        speed = Math.max(0.3f, Math.min(0.8f, stage.option("bus-speed") * stage.speed()));
        drive = (int) Math.ceil((FROM * 2 + 4) / speed);
        cycle = WAIT + drive + CLEAR + freeze + REST;
        headings = new double[buses];
        lanes = new float[buses];
        for (int i = 0; i < buses; i++) {
            headings[i] = stage.random.nextInt(4) * Math.PI / 2;
            lanes[i] = Float.NaN;
        }
        // Built facing +z with its middle at the bone
        bus = bone();
        float wide = 2 * Math.max(0.85f, Math.min(1.2f, stage.size()));
        bus.add(Kit.box("yellow_concrete", 0, 1.45f, -0.3f, wide, 1.7f, 3.4f));
        bus.add(Kit.box("yellow_concrete", 0, 1.0f, 1.75f, wide * 0.9f, 0.8f, 0.8f));
        bus.add(Kit.box("black_concrete", 0, 1.85f, -0.35f, wide + 0.04f, 0.55f, 2.9f));
        for (float z : new float[]{-1.5f, -0.6f, 0.3f}) {
            bus.add(Kit.box("yellow_concrete", 0, 1.85f, z, wide + 0.08f, 0.6f, 0.14f));
        }
        bus.add(Kit.box("light_blue_stained_glass", 0, 1.85f, 1.42f, wide * 0.85f, 0.65f, 0.1f));
        bus.add(Kit.box("white_concrete", 0, 2.38f, -0.3f, wide * 0.92f, 0.18f, 3.2f));
        for (int side = -1; side <= 1; side += 2) {
            bus.add(Kit.box("sea_lantern", side * wide * 0.3f, 1.05f, 2.17f, 0.28f, 0.24f, 0.06f));
            for (float z : new float[]{-1.35f, 1.3f}) {
                bus.add(Kit.box("black_concrete", side * wide * 0.5f, 0.45f, z, 0.28f, 0.8f, 0.8f));
                bus.add(Kit.box("iron_block", side * (wide * 0.5f + 0.16f), 0.45f, z, 0.05f, 0.3f, 0.3f));
            }
        }
        stripes = bone();
        for (int i = -7; i <= 7; i++) stripes.add(Kit.box("white_concrete", 0, 0.02f + (i & 1) * 0.001f, i * 0.95f, 2.1f, 0.03f, 0.5f));
        patrol = Kit.buddy(bone(), 1f, "yellow_wool", "white_wool");
        patrol.add(Kit.box("iron_block", 0.82f, 1.7f, 0.1f, 0.1f, 3.4f, 0.1f));
        stop = bone();
        Toy.wheel(stop, "red_concrete", 0, 0, 0, 0.75f, 0.16f);
        stop.add(Kit.box("white_concrete", 0, 0, 0.11f, 0.95f, 0.22f, 0.04f));
        go = bone();
        Toy.wheel(go, "lime_concrete", 0, 0, 0, 0.75f, 0.16f);
        go.add(Kit.box("white_concrete", 0, 0, 0.11f, 0.24f, 0.24f, 0.04f));
        yard(Fence.box(0, 0, 6, 6));
    }

    private int begins(int i) {
        return stage.warn() - 10 + i * cycle;
    }

    private int freezes(int i) {
        return begins(i) + WAIT + drive + CLEAR;
    }

    @Override
    public int duration() {
        return begins(buses) + 24;
    }

    /** How far the middle of the bus is from the yard's middle line, along its way. */
    private float along(int i, int t) {
        return -FROM + Math.max(0, t - begins(i) - WAIT) * speed;
    }

    private float[] place(int i, float along) {
        double h = headings[i];
        float lane = lanes[i];
        return new float[]{sin(h) * along + cos(h) * lane, cos(h) * along - sin(h) * lane};
    }

    @Override
    protected List<Hit> danger(int t) {
        for (int i = 0; i < buses; i++) {
            if (Float.isNaN(lanes[i])) continue;
            int u = t - begins(i);
            if (u >= WAIT && u < WAIT + drive) {
                float[] at = place(i, along(i, t));
                return List.of(new Hit.Rect(at[0], at[1], Math.max(0.85f, Math.min(1.2f, stage.size())), 2.1f,
                        (float) headings[i], 0, 3));
            }
            if (t >= freezes(i) && t < freezes(i) + freeze) return List.of(new Hit.Motion(0, 0, 14));
        }
        return List.of();
    }

    @Override
    protected void show(int t, Frame f) {
        countIn(t, f);
        float y = -sunk(t);
        hide(f, bus, stripes, stop, go);
        int i = Math.max(0, Math.min(buses - 1, (t - begins(0)) / cycle));
        boolean halted = t >= freezes(i) - 8 && t < freezes(i) + freeze;
        if (t == begins(i)) {
            double h = headings[i];
            Vector3f aim = heading(WAIT + Math.round(FROM / speed));
            lanes[i] = (float) (aim.x * Math.cos(h) - aim.z * Math.sin(h));
            replan();
            f.sound("block.note_block.didgeridoo", sin(h) * -FROM, 2, cos(h) * -FROM, 5f, 1.6f);
        }
        if (!Float.isNaN(lanes[i]) && t >= begins(i) && t < begins(i) + WAIT + drive) {
            double h = headings[i];
            float[] middle = place(i, 0);
            reveal(f, stripes).at(middle[0], y, middle[1]).rotY(h);
            float[] at = place(i, along(i, t));
            float rise = 5 * (1 - smooth((t - begins(i)) / 10f)) + 5 * smooth((along(i, t) - FROM + 2) / 4f);
            reveal(f, bus).at(at[0], -rise, at[1]).rotY(h);
            if (t == begins(i) + WAIT - 8) {
                f.sound("block.note_block.didgeridoo", at[0], 2, at[1], 5f, 1.2f);
                f.sound("block.note_block.didgeridoo", at[0], 2, at[1], 5f, 1.5f);
            }
            if (t > begins(i) + WAIT && t % 4 == 0) {
                f.sound("entity.minecart.riding", at[0], 1, at[1], 1.5f, 0.8f);
                f.particle("CAMPFIRE_COSY_SMOKE", at[0] - sin(h) * 2.3f, 0.5f, at[1] - cos(h) * 2.3f, 2, 0.2f);
            }
        }
        float yaw = (float) Math.atan2(stage.target.pos.x - 7.4f, stage.target.pos.z - 1);
        f.bone(patrol).at(7.4f, y, 1).rotY(yaw);
        // The sign swings round to face you when it means stop
        float turn = halted ? smooth((t - freezes(i) + 8) / 6f) : 1;
        float px = 7.4f + cos(yaw) * 0.82f + sin(yaw) * 0.1f, pz = 1 - sin(yaw) * 0.82f + cos(yaw) * 0.1f;
        reveal(f, halted ? stop : go).at(px, y + 3.7f, pz).rotY(yaw + (1 - turn) * Math.PI / 2);
        if (t == freezes(i) - 8) {
            f.sound("block.note_block.flute", 7.4f, 3, 1, 4f, 0.7f);
            f.notice("STOP!", 0xFF3030);
        }
        if (t == freezes(i) + freeze) {
            f.sound("block.note_block.flute", 7.4f, 3, 1, 3f, 1.4f);
            f.notice("Go on", 0x50E050);
        }
        if (t == stage.warn() - 30) f.notice("Get off the crossing, and stop for the sign", 0xFFD040);
        cheer(t, f);
    }
}
