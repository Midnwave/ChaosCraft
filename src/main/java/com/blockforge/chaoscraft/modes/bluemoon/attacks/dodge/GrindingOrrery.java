package com.blockforge.chaoscraft.modes.bluemoon.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

/**
 * A clockwork of moons grinds across the floor on three circles, neighbours turning against each
 * other. Now and then the whole machine winds in on its middle and back out again.
 */
final class GrindingOrrery extends ZoneScript {
    private static final float[] RADIUS = {3.2f, 6, 8.8f};
    private static final int[] MOONS = {2, 3, 4};
    private static final float[] SIZE = {1f, 0.9f, 0.8f};
    private static final String[] BODY = {"sea_lantern", "calcite", "blue_ice"};

    private final List<Bone> moons = new ArrayList<>();
    private final Bone[] tracks = new Bone[3];
    private final Bone[] arms = new Bone[9];
    private Bone hub, cog;
    private int active, windEvery;
    private float[] phase, speed;

    @Override
    protected void build() {
        active = Math.round(stage.option("active-ticks"));
        windEvery = Math.max(80, Math.round(stage.option("wind-ticks") / stage.speed()));
        phase = new float[3];
        speed = new float[3];
        float way = stage.random.nextBoolean() ? 1 : -1;
        float[] pace = {0.052f, 0.036f, 0.022f};
        for (int r = 0; r < 3; r++) {
            phase[r] = stage.random.nextFloat() * Lunar.TAU;
            speed[r] = pace[r] * stage.speed() * (r % 2 == 0 ? way : -way);
            for (int i = 0; i < MOONS[r]; i++) {
                Bone moon = bone();
                Lunar.moon(moon, BODY[r], "deepslate", SIZE[r] * stage.size(), 22);
                moons.add(moon);
            }
            tracks[r] = bone();
            Lunar.floorRing(tracks[r], "oxidized_copper", RADIUS[r], 24 + r * 8);
        }
        for (int i = 0; i < arms.length; i++) arms[i] = Lunar.link(bone(), "weathered_copper", 0.22f);
        hub = bone();
        Lunar.orb(hub, "ochre_froglight", 0.9f, 0, 1.4f, 0);
        hub.add(Lunar.box("copper_block", 0, 0.35f, 0, 1.2f, 0.7f, 1.2f));
        cog = bone();
        Lunar.ghosts(cog, Shapes.ring("exposed_copper", 1.7f, 18, 0.3f, 0.3f, 0.2f));
        for (int i = 0; i < 9; i++) {
            float a = Lunar.TAU * i / 9;
            cog.add(Lunar.box("exposed_copper", sin(a) * 2f, 0.2f, cos(a) * 2f, 0.4f, 0.3f, 0.5f).rotY(a));
        }
        rail(fence(0));
    }

    @Override
    public Fence fence(int t) {
        return Fence.circle(0, 0, 9.4f);
    }

    @Override
    public int duration() {
        return stage.warn() + active + 6;
    }

    /** How far each circle is drawn in: 1 at rest, small at the middle of a winding. */
    private float wound(int t) {
        int since = t - stage.warn() - windEvery / 2;
        if (since < 0) return 1;
        int in = since % windEvery;
        if (in >= 56) return 1;
        return 1 - 0.72f * sin(Math.PI * in / 56);
    }

    private float[] moon(int ring, int i, int t) {
        float a = phase[ring] + Lunar.TAU * i / MOONS[ring] + speed[ring] * (t - stage.warn());
        float r = RADIUS[ring] * wound(t);
        return new float[]{sin(a) * r, cos(a) * r};
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        if (t >= stage.warn() + active) return hits;
        for (int r = 0; r < 3; r++) {
            for (int i = 0; i < MOONS[r]; i++) {
                float[] p = moon(r, i, t);
                hits.add(new Hit.Circle(p[0], p[1], SIZE[r] * stage.size() + 0.15f, 0, 2.5f));
            }
        }
        // The hub itself is hot
        hits.add(new Hit.Circle(0, 0, 1.3f, 0, 3));
        return hits;
    }

    @Override
    protected void show(int t, Frame f) {
        float rise = smooth(t / Math.max(10f, stage.warn()));
        float wound = wound(t);
        int index = 0;
        for (int r = 0; r < 3; r++) {
            f.bone(tracks[r]).at(0, 0, 0).scale(wound, 1, wound);
            for (int i = 0; i < MOONS[r]; i++) {
                float[] p = moon(r, i, Math.max(stage.warn(), t));
                float y = SIZE[r] * stage.size() + (1 - rise) * (8 + r * 2);
                float roll = (t - stage.warn()) * speed[r] * RADIUS[r];
                f.bone(moons.get(index)).at(p[0], y, p[1]).rotY(Lunar.heading(p[0], p[1])).rotZ(-roll);
                Lunar.stretch(f.bone(arms[index]), 0, 1.4f + r * 0.5f, 0, p[0], y, p[1]);
                if (t >= stage.warn() && t % 4 == 0) f.particle("CRIT", p[0], 0.2f, p[1], 4, 0.3f);
                index++;
            }
        }
        f.bone(hub).at(0, 0, 0).rotY(t * 0.06).scale(rise);
        f.bone(cog).at(0, 0, 0).rotY(-t * 0.04).scale(rise);
        if (t >= stage.warn() && t % 20 == 0) f.sound("block.grindstone.use", 0, 1, 0, 1.6f, 0.5f);
        int since = t - stage.warn() - windEvery / 2;
        if (since >= -30 && (since + 30) % windEvery == 0) {
            f.notice("The orrery is winding in!", Lunar.FROST);
            f.sound("block.bell.resonate", 0, 3, 0, 3f, 0.6f);
        }
        if (since >= 0 && since % windEvery == 0) f.sound("entity.breeze.wind_burst", 0, 2, 0, 3f, 0.6f);
        if (t == stage.warn()) f.sound("block.anvil.land", 0, 1, 0, 2f, 0.5f);
    }

    @Override
    public Coach coach(int t, Actor me) {
        if (t >= duration()) return Coach.NONE;
        return Lunar.plan(this::at, t, me, fence(t), me.pos.x, me.pos.z, "Weave between the moons");
    }

    @Override
    protected int warningColour() {
        return Lunar.FROST;
    }
}
