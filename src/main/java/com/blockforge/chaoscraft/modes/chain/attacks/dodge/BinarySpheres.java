package com.blockforge.chaoscraft.modes.chain.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;

/**
 * Two iron stars chained together circle a point, swinging wide apart and then crashing together in a
 * blast. Stay side-on to the chain: close in while they are wide, back off before they meet.
 */
public class BinarySpheres extends DodgeScript {
    private static final int CYCLES = 3;
    private static final int PERIOD = 84;
    private static final double TURN = 0.025;

    private final Bone[] spheres = new Bone[2];
    private Bone link, marker;
    private float cx, cz, ball;
    private double first = Double.NaN;

    @Override
    protected void build() {
        float size = stage.size();
        ball = 1.3f * size;
        double a = stage.random.nextDouble() * Math.PI * 2;
        cx = sin(a) * 2 * size;
        cz = cos(a) * 2 * size;
        for (int i = 0; i < 2; i++) {
            spheres[i] = bone().addAll(Shapes.sphere(i == 0 ? "iron_block" : "crying_obsidian", ball, 36));
            spheres[i].add(Part.box(i == 0 ? "shroomlight" : "amethyst_block", 0, 0, 0, size, size, size)
                    .glow(i == 0 ? 0xFF9933 : 0xAA55FF).rotY(Math.PI / 4).ghost());
        }
        link = bone();
        for (int i = 0; i < 10; i++) {
            link.add(Part.box("iron_chain[axis=x]", -0.9f + 0.2f * i, 0, 0, 0.2f, 0.3f, 0.3f));
        }
        marker = bone();
        for (Part part : Shapes.ring("red_concrete", 3.4f * size, 24, 0.18f, 0.08f, 0.08f)) marker.add(part.ghost());
        for (Part part : Shapes.ring("red_concrete", 5.5f * size, 36, 0.18f, 0.08f, 0.08f)) marker.add(part.ghost());
        rail(fence(0));
    }

    private int period() {
        return Math.round(PERIOD / stage.speed());
    }

    @Override
    public Fence fence(int t) {
        return Fence.circle(cx, cz, 6.6f * stage.size());
    }

    @Override
    public int duration() {
        return stage.warn() + CYCLES * period() + 10;
    }

    /** How far through the current swing, from 0 (wide apart) through 0.5 (together). */
    private float share(int t) {
        return Math.max(0, t - stage.warn()) % period() / (float) period();
    }

    private float orbit(int t) {
        return lerp(1.0f, 5.2f, 0.5f + 0.5f * cos(Math.PI * 2 * share(t))) * stage.size();
    }

    private double angle(int t) {
        return first + TURN * stage.speed() * Math.max(0, t - stage.warn());
    }

    @Override
    protected void frame(int t, Frame f) {
        if (Double.isNaN(first)) first = Math.atan2(stage.target.pos.x - cx, stage.target.pos.z - cz) + Math.PI / 3;
        int warn = stage.warn();
        boolean live = t >= warn && t < warn + CYCLES * period();
        float rise = smooth(t / (warn * 0.7f));
        float orbit = orbit(t);
        double a = angle(t);
        float share = share(t);

        for (int i = 0; i < 2; i++) {
            double side = a + Math.PI * i;
            Frame.State state = f.bone(spheres[i])
                    .at(cx + sin(side) * orbit, ball * 0.95f + 8 * (1 - rise), cz + cos(side) * orbit)
                    .rotY(t * 0.09 * (i == 0 ? 1 : -1));
            if (live) state.danger();
        }
        // The chain runs along the bone's x axis, so turn that onto the line between the two
        Frame.State chain = f.bone(link).at(cx, 0.4f + 8 * (1 - rise), cz).rotY(a - Math.PI / 2)
                .scale(orbit, 1, 1);
        if (live) chain.danger();

        boolean coming = t >= warn && share > 0.22f && share < 0.55f;
        Frame.State ring = f.bone(marker).at(cx, 0, cz);
        if (!coming || share < 0.42f && t % 4 >= 2) ring.hide();

        int cycleTick = Math.max(0, t - warn) % period();
        if (live && cycleTick == period() / 2) {
            f.hit(new Hit.Circle(cx, cz, 3.4f * stage.size(), 0, 3));
            // The shockwave runs up against the fence, so the edge of the yard is no hiding place
            f.hit(new Hit.Ring(cx, cz, 6.2f * stage.size(), 1.2f * stage.size(), 0, 3));
            for (int i = 0; i < 24; i++) {
                double around = Math.PI * 2 * i / 24;
                f.particle("CLOUD", cx + sin(around) * 6.1f * stage.size(), 0.4f,
                        cz + cos(around) * 6.1f * stage.size(), 3, 0.3f);
            }
            f.sound("entity.generic.explode", cx, 1, cz, 3f, 0.8f);
            f.particle("EXPLOSION", cx, 1.3f, cz, 10, 1.8f * stage.size());
            f.particle("FLAME", cx, 0.6f, cz, 60, 2.2f * stage.size());
        }
        if (live && cycleTick == period() / 4) f.sound("block.beacon.power_select", cx, 2, cz, 3f, 0.6f);
        if (live && t % 3 == 0) f.dust(0xFF7733, cx, 0.3f, cz, 3, 1.2f, 1.2f);
        if (t == 0) f.sound("block.beacon.activate", cx, 3, cz, 3f, 0.6f);
        if (live && t % 12 == 0) f.sound("block.chain.step", cx, 1, cz, 2f, 0.5f);
    }

    @Override
    public Coach coach(int t, Actor me) {
        if (Double.isNaN(first)) return Coach.NONE;
        double a = angle(t + 5);
        float dx = me.pos.x - cx;
        float dz = me.pos.z - cz;
        // Whichever side of the chain we are already on
        double side = a + Math.PI / 2;
        if (sin(side) * dx + cos(side) * dz < 0) side += Math.PI;
        float share = share(t);
        boolean blast = t >= stage.warn() && share >= 0.22f && share < 0.72f;
        float r = (blast ? 4.6f : 2.2f) * stage.size();
        return Coach.run(cx + sin(side) * r, cz + cos(side) * r,
                blast ? "Back away, side-on to the chain" : "Come in close, side-on to the chain");
    }
}
