package com.blockforge.chaoscraft.modes.tutorial.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;
import org.joml.Vector3f;

import java.util.List;

/**
 * An old-fashioned camera on three legs keeps hopping round in front of you to take your picture. Count
 * its three lamps, and look the other way when it flashes.
 */
class ClassPhoto extends Lesson {
    private Bone legs, box, flash;
    private final Bone[] lamps = new Bone[3];
    private int count, hop, countdown, rest;
    private float distance;
    private final Vector3f[] spots = new Vector3f[13];

    @Override
    protected void build() {
        count = Math.round(stage.option("photos"));
        hop = beat(16, 12);
        countdown = beat(stage.option("count-ticks"), 24);
        rest = beat(22, 16);
        distance = stage.option("distance");
        spots[0] = new Vector3f(0, 0, distance);

        legs = bone();
        for (int i = 0; i < 3; i++) {
            double a = Math.PI * 2 * i / 3;
            legs.add(Props.beam("stripped_dark_oak_log", sin(a) * 1.1f, 0, cos(a) * 1.1f, 0, 2.3f, 0, 0.22f));
            legs.add(Props.box("gold_block", sin(a) * 1.1f, 0.08f, cos(a) * 1.1f, 0.34f, 0.16f, 0.34f));
        }
        // The lens looks along +z of this bone
        box = bone();
        box.add(Props.box("dark_oak_planks", 0, 0, -0.55f, 1.5f, 1.3f, 0.8f));
        for (int i = 0; i < 4; i++) {
            float s = 1.15f - i * 0.12f;
            box.add(Props.box(i % 2 == 0 ? "black_wool" : "brown_wool", 0, 0, -0.05f + i * 0.2f, s, s * 0.9f, 0.2f));
        }
        for (Part part : Shapes.ring("gold_block", 0.42f, 12, 0.14f, 0.3f, 0)) {
            part.rotX(Math.PI / 2);
            part.center.z += 0.85f;
            box.add(part.ghost());
        }
        box.add(Props.box("light_blue_stained_glass", 0, 0, 0.85f, 0.62f, 0.62f, 0.2f));
        box.add(Props.box("black_concrete", 0, 0, 0.82f, 0.3f, 0.3f, 0.14f));
        box.add(Props.box("black_wool", 0, 0.1f, -1.2f, 1.7f, 1.6f, 0.5f));
        box.add(Props.box("iron_block", 0.9f, 0.95f, -0.3f, 0.12f, 0.9f, 0.12f));
        box.add(Props.box("iron_block", 0.9f, 1.45f, -0.3f, 0.9f, 0.2f, 0.4f));
        for (int i = 0; i < 3; i++) {
            lamps[i] = bone().add(Props.box("glowstone", -0.45f + i * 0.45f, 0.82f, -0.2f, 0.3f, 0.3f, 0.3f));
        }
        flash = bone();
        for (Part part : Shapes.orb("sea_lantern", 0.45f)) {
            part.center.set(0.9f, 1.75f, -0.3f);
            flash.add(part.ghost());
        }
        rail(fence(0));
    }

    /** The class stays together on the field, so nobody just walks out of the picture. */
    @Override
    public Fence fence(int t) {
        return Fence.circle(0, 0, 9);
    }

    private int cycle() {
        return hop + countdown + rest;
    }

    private int lock(int i) {
        return Math.max(4, stage.warn() + 4 - hop - countdown) + i * cycle();
    }

    private int snap(int i) {
        return lock(i) + hop + countdown;
    }

    @Override
    public int duration() {
        return snap(count - 1) + rest + 16;
    }

    @Override
    protected List<Hit> danger(int t) {
        for (int i = 0; i < count; i++) {
            Vector3f at = spots[i + 1];
            if (at != null && t >= snap(i) && t < snap(i) + 3) {
                return List.of(new Hit.Stare(at.x, at.z, 0, 0, 40));
            }
        }
        return List.of();
    }

    @Override
    protected void show(int t, Frame f) {
        int i = 0;
        while (i < count - 1 && t >= lock(i + 1)) i++;
        if (t == lock(i)) {
            // Right where you are looking, and a little to one side
            Actor p = stage.target;
            Vector3f there = ahead(p, hop + countdown, fence(t));
            double a = Math.atan2(p.facing.x, p.facing.z) + (i == 0 ? 0 : stage.random.nextDouble() * 0.5 - 0.25);
            spots[i + 1] = there.add(sin(a) * distance, 0, cos(a) * distance);
            replan();
            f.sound("block.wool.step", spots[i + 1].x, 1, spots[i + 1].z, 3f, 1.2f);
        }
        Vector3f from = spots[i];
        Vector3f to = spots[i + 1] == null ? from : spots[i + 1];
        float u = smooth((t - lock(i)) / (float) hop);
        float x = lerp(from.x, to.x, u);
        float z = lerp(from.z, to.z, u);
        float y = 4 * 1.6f * u * (1 - u) - 4 * (1 - smooth(t / 14f));
        y -= 5 * smooth((t - snap(count - 1) - rest) / 16f);
        float yaw = (float) Math.atan2(stage.target.pos.x - x, stage.target.pos.z - z);
        f.bone(legs).at(x, y, z).rotY(t * 0.01);
        f.bone(box).at(x, y + 2.85f, z).rotY(yaw);
        int into = t - lock(i) - hop;
        for (int k = 0; k < 3; k++) {
            boolean lit = into >= k * countdown / 3 && into <= countdown + 2;
            Frame.State lamp = f.bone(lamps[k]);
            if (lit) lamp.at(x, y + 2.85f, z).rotY(yaw);
            else lamp.hide();
            if (into == k * countdown / 3) {
                f.sound("block.note_block.pling", x, 3, z, 3f, 0.8f + k * 0.4f);
                if (k == 2) f.notice("Look away!", 0xFFD040);
            }
        }
        boolean popping = t >= snap(i) && t < snap(i) + 5;
        Frame.State pop = f.bone(flash);
        if (popping) {
            pop.at(x, y + 2.85f, z).rotY(yaw).scale(1);
            if (t == snap(i)) {
                f.sound("entity.firework_rocket.blast", x, 4, z, 3f, 1.2f);
                f.sound("block.dispenser.dispense", x, 3, z, 3f, 1.8f);
                f.particle("END_ROD", x, 4.6f, z, 60, 0.3f);
                f.particle("FIREWORK", x, 4.6f, z, 40, 0.5f);
            }
        } else {
            pop.hide();
        }
        if (t == duration() - 14) f.sound("entity.player.levelup", 0, 1, 0, 1.5f, 1.4f);
    }
}
