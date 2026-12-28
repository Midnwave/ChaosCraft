package com.blockforge.chaoscraft.modes.chain.attacks.scenery;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.chain.attacks.dodge.Steer;

import java.util.ArrayList;
import java.util.List;

/**
 * A storm charges the collar on every prisoner. Each crackle marks the floor where you stand; a moment
 * later lightning finds the mark. Stand close to someone else and both marks swell, so spread out. All the
 * while a live chain sweeps round the yard at ankle height.
 */
public class CollarStorm extends ZoneScript {
    private static final float YARD = 11, REACH = 8.6f;
    private static final int COLLARS = 8;

    private record Mark(float x, float z, float radius, int from) {}

    private final List<Mark> marks = new ArrayList<>();
    private final Bone[] collars = new Bone[COLLARS];
    private final Bone[] rings = new Bone[COLLARS * 2];
    private final Bone[] rods = new Bone[4];
    private Bone wire;
    private float spin, angle0;
    private int cycles, cycle;
    private Steer steer;

    @Override
    protected void build() {
        cycles = Math.round(stage.option("bolts"));
        cycle = Math.round(50 / stage.speed());
        spin = stage.option("wire-speed") * stage.speed() * (stage.random.nextBoolean() ? 1 : -1);
        angle0 = stage.random.nextFloat() * 6.283f;
        for (int i = 0; i < COLLARS; i++) {
            collars[i] = bone();
            Yard.ring(collars[i], "iron_block", 0.42f, 8, 0.1f, 0.14f, 0);
            Yard.part(collars[i], "sea_lantern", 0, -0.02f, 0.45f, 0.14f, 0.14f, 0.1f).glow(0x66DDFF);
        }
        for (int i = 0; i < rings.length; i++) {
            rings[i] = bone();
            Yard.ring(rings[i], "light_blue_concrete", 1, 20, 0.07f, 0.04f, 0.07f);
            Yard.ring(rings[i], "yellow_concrete", 0.5f, 10, 0.06f, 0.04f, 0.08f);
        }
        for (int i = 0; i < rods.length; i++) {
            rods[i] = bone();
            Yard.box(rods[i], "polished_blackstone", 0, 0.3f, 0, 0.9f, 0.6f, 0.9f);
            Yard.box(rods[i], "iron_block", 0, 2.4f, 0, 0.26f, 4.2f, 0.26f);
            for (float y = 1.4f; y < 4; y += 0.8f) Yard.box(rods[i], "exposed_copper", 0, y, 0, 0.6f, 0.14f, 0.6f);
            Yard.part(rods[i], "lightning_rod", 0, 5.1f, 0, 1.2f, 1.2f, 1.2f);
        }
        wire = bone();
        for (int side = -1; side <= 1; side += 2) {
            for (float d = 3.8f; d < REACH - 0.2f; d += 0.9f) {
                Yard.part(wire, "iron_chain[axis=z]", 0, 0.23f, side * d, 0.44f, 0.44f, 0.95f);
            }
            Yard.part(wire, "waxed_copper_block", 0, 0.24f, side * REACH, 0.42f, 0.42f, 0.42f).glow(0x66DDFF);
        }
        Yard.box(wire, "netherite_block", 0, 0.22f, 0, 0.8f, 0.44f, 0.8f);
        rail(fence(0));
    }

    @Override
    public Coach coach(int t, Actor me) {
        if (steer == null) steer = new Steer(this::at, lead());
        return steer.steer(t, me, super.coach(t, me), leash(t));
    }

    private int lockAt(int k) {
        return stage.warn() + 8 + k * cycle;
    }

    private int strikeDelay() {
        return Math.max(20, Math.round(28 / stage.speed()));
    }

    @Override
    public int duration() {
        return lockAt(cycles - 1) + strikeDelay() + 24;
    }

    @Override
    public Fence fence(int t) {
        return Fence.circle(0, 0, YARD);
    }

    private float wireAngle(int t) {
        return angle0 + spin * Math.max(0, t - stage.warn());
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        for (Mark mark : marks) {
            if (t >= mark.from() && t < mark.from() + 4) hits.add(new Hit.Circle(mark.x(), mark.z(), mark.radius(), 0, 3));
        }
        if (t >= stage.warn() + 20 && t < duration() - 16) {
            float a = wireAngle(t);
            for (int side = -1; side <= 1; side += 2) {
                hits.add(new Hit.Lane(side * sin(a) * 3.8f, side * cos(a) * 3.8f, side * sin(a) * REACH,
                        side * cos(a) * REACH, 0.3f, 0, 0.45f));
            }
        }
        return hits;
    }

    @Override
    protected void show(int t, Frame f) {
        float rise = smooth(t / (stage.warn() * 0.8f));
        for (int k = 0; k < cycles; k++) {
            if (t != lockAt(k)) continue;
            for (Actor actor : stage.actors) {
                boolean crowded = stage.actors.stream()
                        .anyMatch(o -> o != actor && o.distanceXZ(actor.pos.x, actor.pos.z) < 4.5f);
                float r = stage.option("mark-radius") * stage.size() * (crowded ? 1.45f : 1);
                marks.add(new Mark(actor.pos.x, actor.pos.z, r, t + strikeDelay()));
                f.sound("block.beacon.power_select", actor.pos.x, 2, actor.pos.z, 3f, 2);
                if (crowded) f.notice("Your collars are arcing: spread out!", 0x66DDFF);
            }
            replan();
        }

        for (int i = 0; i < rods.length; i++) {
            double a = Math.PI / 2 * i + Math.PI / 4;
            f.bone(rods[i]).at(sin(a) * 9.6f, -6 * (1 - rise), cos(a) * 9.6f).rotY(a);
            if (t >= stage.warn() && t % 6 == i) f.particle("ELECTRIC_SPARK", sin(a) * 9.6f, 5.2f, cos(a) * 9.6f, 8, 0.5f);
        }
        f.bone(wire).at(0, -1.2f * (1 - rise), 0).rotY(wireAngle(t));
        if (t >= stage.warn() && t % 2 == 0) {
            float a = wireAngle(t);
            for (int side = -1; side <= 1; side += 2) {
                float d = 4 + stage.random.nextFloat() * 4.4f;
                f.particle("ELECTRIC_SPARK", side * sin(a) * d, 0.35f, side * cos(a) * d, 4, 0.2f);
            }
        }

        for (int i = 0; i < COLLARS; i++) {
            if (i >= stage.actors.size()) {
                f.bone(collars[i]).hide();
                continue;
            }
            Actor actor = stage.actors.get(i);
            f.bone(collars[i]).at(actor.pos.x, actor.air + 1.35f, actor.pos.z).rotY(t * 0.12);
            if (t % 8 == 0) f.particle("ELECTRIC_SPARK", actor.pos.x, actor.air + 1.4f, actor.pos.z, 3, 0.3f);
        }

        int used = 0;
        for (Mark mark : marks) {
            int left = mark.from() - t;
            if (left < -6 || used >= rings.length) continue;
            if (left >= 0) {
                f.bone(rings[used++]).at(mark.x(), 0, mark.z()).rotY(t * 0.08).scale(mark.radius(), 1, mark.radius());
                if (left % 6 == 0) f.particle("ELECTRIC_SPARK", mark.x(), 0.4f, mark.z(), 10, mark.radius() * 0.5f);
                if (left < 14) f.particle("END_ROD", mark.x(), left * 0.6f, mark.z(), 2, 0.1f);
            }
            if (left == 0) {
                f.lightning(mark.x(), 0, mark.z());
                f.sound("entity.lightning_bolt.impact", mark.x(), 0, mark.z(), 2f, 1.1f);
                f.particle("ELECTRIC_SPARK", mark.x(), 1, mark.z(), 60, mark.radius() * 0.6f);
                f.particle("FLASH", mark.x(), 1.5f, mark.z(), 1, 0);
            }
        }
        while (used < rings.length) f.bone(rings[used++]).hide();

        if (t == 2) f.notice("The storm wants your collar. Move off your mark!", 0x66DDFF);
        if (t % 26 == 0) f.sound("entity.lightning_bolt.thunder", 0, 10, 0, 0.7f, 0.6f);
        if (t % 6 == 0) {
            for (int i = 0; i < 6; i++) {
                double a = Math.PI * 2 * i / 6 + t * 0.02;
                f.particle("LARGE_SMOKE", sin(a) * 6, 9.5f, cos(a) * 6, 4, 2.2f);
            }
        }
    }
}
