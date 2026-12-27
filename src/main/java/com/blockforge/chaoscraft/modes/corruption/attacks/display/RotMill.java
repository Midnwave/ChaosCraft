package com.blockforge.chaoscraft.modes.corruption.attacks.display;

import com.blockforge.chaoscraft.api.rig.*;

/**
 * A village mill that grinds rot. Its axles sweep round at knee height, and a millstone rolls in and
 * out along each one. Hop the axle and be at a distance the stone is not.
 */
public class RotMill extends Blight {
    private static final float CZ = 6;

    private final Nimble nimble = new Nimble();
    private Bone post, gear;
    private Bone[] axles, stones;
    private int arms, active;
    private float omega, start, slide;

    @Override
    protected void build() {
        arms = Math.round(stage.option("axles"));
        active = Math.round(stage.option("grind-ticks"));
        omega = (float) (2 * Math.PI) / stage.option("turn-ticks") * stage.speed() * (stage.random.nextBoolean() ? 1 : -1);
        slide = 110 / stage.speed();
        // The first axle starts a little behind the player and comes toward them
        start = (float) Math.PI - Math.signum(omega) * 1.5f;

        post = bone();
        post.add(Rot.box("mossy_cobblestone", 0, 0.7f, 0, 3.2f, 1.4f, 3.2f));
        post.add(Rot.box("mossy_cobblestone", 0, 0.7f, 0, 3.2f, 1.4f, 3.2f).rotY(0.78));
        post.add(Rot.box("stripped_dark_oak_log", 0, 3.4f, 0, 0.9f, 4.4f, 0.9f));
        for (int i = 0; i < 4; i++) {
            double a = Math.PI / 2 * i;
            post.add(Rot.beam("dark_oak_log", sin(a) * 1.3f, 1.4f, cos(a) * 1.3f, sin(a) * 0.2f, 4.2f, cos(a) * 0.2f, 0.28f));
        }
        post.add(Rot.box("sculk", 0.9f, 1.5f, 0.9f, 1f, 0.7f, 1f).rotY(0.5));
        gear = bone();
        for (int i = 0; i < 10; i++) {
            double a = Math.PI / 5 * i;
            gear.add(Rot.box("spruce_planks", sin(a) * 1.3f, 0, cos(a) * 1.3f, 0.5f, 0.35f, 0.7f).rotY(a));
            gear.add(Rot.box("dark_oak_planks", sin(a) * 1.8f, 0, cos(a) * 1.8f, 0.25f, 0.25f, 0.4f).rotY(a));
        }
        gear.add(Rot.box("crying_obsidian", 0, 0.7f, 0, 0.7f, 1.0f, 0.7f).rotY(0.78));

        axles = new Bone[arms];
        stones = new Bone[arms];
        float size = stage.size();
        for (int k = 0; k < arms; k++) {
            axles[k] = bone();
            axles[k].add(Rot.box("stripped_oak_log[axis=z]", 0, 0.3f, 5.6f, 0.34f, 0.34f, 9f));
            for (int i = 0; i < 4; i++) {
                axles[k].add(Rot.box("iron_chain[axis=y]", 0, 0.55f, 2.4f + i * 2.2f, 0.5f, 0.3f, 0.5f));
            }
            // A wheel standing on edge, built round the axle
            stones[k] = bone();
            float r = 1.15f * size;
            for (int i = 0; i < 4; i++) {
                double turn = Math.PI / 4 * i;
                stones[k].add(Rot.box(i % 2 == 0 ? "cobblestone" : "mossy_cobblestone", 0, 0, i * 0.004f,
                        r * 1.72f, r * 0.75f, 0.8f * size).rotZ(turn));
            }
            stones[k].add(Rot.box("dark_oak_log[axis=z]", 0, 0, 0, 0.55f, 0.55f, 1.3f * size));
            stones[k].add(Rot.box("sculk", r * 0.6f, r * 0.3f, 0, 0.4f, 0.4f, 0.9f * size));
            stones[k].add(Rot.box("nether_wart_block", -r * 0.3f, -r * 0.6f, 0, 0.5f, 0.3f, 0.9f * size));
        }

        int warn = stage.warn();
        for (int t = warn; t < warn + active; t++) {
            for (int k = 0; k < arms; k++) {
                float a = angle(k, t);
                float dx = sin(a), dz = cos(a);
                float r = reach(k, t);
                plan(t, 1,
                        new Hit.Lane(dx * 2.6f, CZ + dz * 2.6f, dx * 10f, CZ + dz * 10f, 0.4f, 0, 0.4f),
                        new Hit.Circle(dx * r, CZ + dz * r, 1.15f * size, 0, 2.6f));
            }
        }
        yard(Fence.ring(0, CZ, 2.7f, 9.6f));
    }

    private float angle(int k, int t) {
        return start + (t - stage.warn()) * omega + (float) (2 * Math.PI * k / arms);
    }

    /** How far out along its axle a stone is. */
    private float reach(int k, int t) {
        return 6.3f + 2.6f * sin(2 * Math.PI * (t - stage.warn()) / slide + 2.1 * k + 1);
    }

    @Override
    public int duration() {
        return stage.warn() + active + 20;
    }

    @Override
    protected void paint(int t, Frame f) {
        float rise = smooth(t / 20f);
        float leave = smooth((t - stage.warn() - active) / 16f);
        float sink = -8 * (1 - rise) - 8 * leave;
        boolean running = t >= stage.warn() && t < stage.warn() + active;
        Rot.pose(f, post).at(0, sink, CZ);
        int still = Math.max(t, stage.warn());
        Rot.pose(f, gear).at(0, 5.6f + sink, CZ).rotY(angle(0, still) * 2);
        for (int k = 0; k < arms; k++) {
            float a = angle(k, still);
            float r = reach(k, still);
            Rot.pose(f, axles[k]).at(0, sink * 0.25f, CZ).rotY(a).scale(1, 1, Math.max(0.05f, rise));
            Rot.pose(f, stones[k]).at(sin(a) * r, 1.15f * stage.size() + sink, CZ + cos(a) * r).rotY(a)
                    .rotZ(-(still * omega * r) / (1.15f * stage.size()));
            if (running && t % 4 == 0) {
                f.particle("DUST_PLUME", sin(a) * r, 0.2f, CZ + cos(a) * r, 8, 0.6f);
                f.particle("CRIMSON_SPORE", sin(a) * r, 1, CZ + cos(a) * r, 10, 1f);
            }
            if (running && t % 16 == k * 5 % 16) f.sound("block.stone.break", sin(a) * r, 0, CZ + cos(a) * r, 2f, 0.5f);
        }
        if (t == 2) f.notice("HOP THE AXLE, DODGE THE STONE", Rot.AMBER);
        if (running && t % 40 == 0) f.sound("block.piston.contract", 0, 3, CZ, 3f, 0.5f);
        if (t == stage.warn() + active) Rot.boom(f, 0, 2, CZ);
    }

    @Override
    public Coach coach(int t, Actor me) {
        return nimble.advise(t, me, this::at, fence(t), Coach.NONE);
    }

    @Override
    public int immunityTicks() {
        return 16;
    }
}
