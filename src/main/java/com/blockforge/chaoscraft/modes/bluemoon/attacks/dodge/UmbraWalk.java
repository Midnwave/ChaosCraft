package com.blockforge.chaoscraft.modes.bluemoon.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

/**
 * An eclipse. Only its shadow is safe from the burning light, and the shadow glides, stops and then
 * hurries. Stay under it, and hop the frost rings that ripple out from its middle.
 */
final class UmbraWalk extends ZoneScript {
    private static final float REACH = 6, YARD = 9;
    private static final float RING_SPEED = 0.55f;

    private Bone eclipse, corona, sun, shade, edge;
    private final List<Bone> ripples = new ArrayList<>();
    private float[][] path;
    private int active, gap;
    private float radius;

    @Override
    protected void build() {
        radius = 2.5f * stage.size();
        active = Math.round(stage.option("active-ticks"));
        gap = Math.round(stage.option("ring-gap-ticks"));
        plan();
        eclipse = bone();
        Lunar.ghosts(eclipse, Shapes.disc("black_concrete", radius * 0.9f, 0.5f, 0, 6));
        corona = bone();
        Lunar.ghosts(corona, Shapes.ring("sea_lantern", radius * 1.05f, 24, 0.22f, 0.22f, 0));
        for (int i = 0; i < 12; i++) {
            double a = Lunar.TAU * i / 12;
            corona.add(Lunar.box("light_blue_stained_glass", sin(a) * radius * 1.5f, 0, cos(a) * radius * 1.5f,
                    0.2f, 0.14f, radius * 0.6f).rotY(a));
        }
        sun = bone();
        Lunar.orb(sun, "ochre_froglight", 1.6f, 0, 0, 0);
        shade = bone();
        Lunar.ghosts(shade, Shapes.disc("black_stained_glass", radius * 0.95f, 0.04f, 0.04f, 5));
        edge = bone();
        Lunar.floorRing(edge, "crying_obsidian", radius - 0.15f, 28);
        for (int i = 0; i < 20; i++) ripples.add(Lunar.link(bone(), "packed_ice", 0.3f));
        rail(fence(0));
    }

    /** The whole walk of the shadow, worked out at the start so it can be shown ahead. */
    private void plan() {
        path = new float[duration() + 50][2];
        float x = 0, z = 0, gx = 0, gz = 0;
        float pace = 0;
        int rest = 0, leg = 0;
        for (int t = stage.warn(); t < path.length; t++) {
            if (rest > 0) {
                rest--;
            } else {
                float dx = gx - x, dz = gz - z;
                float left = (float) Math.hypot(dx, dz);
                if (left <= pace || pace == 0) {
                    x = gx;
                    z = gz;
                    if (pace != 0) rest = 8;
                    for (int tries = 0; tries < 40; tries++) {
                        float a = stage.random.nextFloat() * Lunar.TAU;
                        float r = stage.random.nextFloat() * REACH;
                        gx = sin(a) * r;
                        gz = cos(a) * r;
                        if (Math.hypot(gx - x, gz - z) > 4.5) break;
                    }
                    // A slow glide and a hurried one take turns
                    pace = (leg++ % 2 == 0 ? 0.11f : 0.19f) * Math.min(1.3f, stage.speed());
                } else {
                    x += dx / left * pace;
                    z += dz / left * pace;
                }
            }
            path[t][0] = x;
            path[t][1] = z;
        }
    }

    @Override
    public Fence fence(int t) {
        return Fence.circle(0, 0, YARD);
    }

    @Override
    public int duration() {
        return stage.warn() + active + 6;
    }

    private float[] spot(int t) {
        return path == null ? new float[2] : path[Math.max(0, Math.min(path.length - 1, t))];
    }

    /** The ripple running at a tick, or a harmless stand-in so the list keeps its shape. */
    private Hit.Ring ripple(int t) {
        int since = t - stage.warn() - 24;
        if (since >= 0 && t < stage.warn() + active) {
            int born = stage.warn() + 24 + since / gap * gap;
            float r = (t - born) * RING_SPEED;
            if (r < 6f) return new Hit.Ring(spot(born)[0], spot(born)[1], r, 0.4f, 0, 0.55f);
        }
        return new Hit.Ring(0, -1000, 0, 0, 0, 0);
    }

    @Override
    protected List<Hit> danger(int t) {
        if (t >= stage.warn() + active) return List.of();
        float[] c = spot(t);
        return List.of(ripple(t), Hit.outside(c[0], c[1], radius, 0, 3));
    }

    @Override
    protected void show(int t, Frame f) {
        float[] c = spot(t);
        float open = smooth(t / Math.max(10f, stage.warn()));
        f.bone(sun).at(c[0], 17, c[1]).rotY(t * 0.05).scale(open);
        f.bone(eclipse).at(c[0] + (1 - open) * 9, 10, c[1]);
        f.bone(corona).at(c[0], 10.1f, c[1]).rotY(t * 0.03).scale(open);
        f.bone(shade).at(c[0], 0, c[1]);
        f.bone(edge).at(c[0], 0, c[1]).rotY(-t * 0.02);

        Hit.Ring ring = ripple(t);
        for (int i = 0; i < ripples.size(); i++) {
            Frame.State state = f.bone(ripples.get(i));
            if (t < stage.warn() || ring.width() == 0 || ring.radius() < 0.2f) {
                state.hide();
                continue;
            }
            float a = Lunar.TAU * i / ripples.size(), b = Lunar.TAU * (i + 1) / ripples.size();
            Lunar.stretch(state, ring.x() + sin(a) * ring.radius(), 0.25f, ring.z() + cos(a) * ring.radius(),
                    ring.x() + sin(b) * ring.radius(), 0.25f, ring.z() + cos(b) * ring.radius());
        }
        if (ring.width() > 0 && ring.radius() < RING_SPEED) f.sound("block.powder_snow.break", ring.x(), 0.5f, ring.z(), 3f, 0.7f);
        if (t == 2) f.sound("block.beacon.deactivate", 0, 8, 0, 3f, 0.5f);
        if (t == stage.warn()) f.sound("block.end_portal.spawn", c[0], 3, c[1], 0.8f, 1.6f);
        if (t >= stage.warn() && t % 3 == 0) {
            // The burning light all round, and where the shadow is heading
            for (int i = 0; i < 12; i++) {
                float a = stage.random.nextFloat() * Lunar.TAU;
                float r = radius + 0.3f + stage.random.nextFloat() * 5;
                f.particle("END_ROD", c[0] + sin(a) * r, 0.2f + stage.random.nextFloat() * 2, c[1] + cos(a) * r, 1, 0.1f);
            }
            float[] soon = spot(t + 24);
            f.dust(Lunar.VIOLET, soon[0], 0.15f, soon[1], 4, 0.2f, 1.6f);
        }
        if (t >= stage.warn() && t % 20 == 0) f.sound("block.conduit.ambient.short", c[0], 1, c[1], 2f, 0.6f);
    }

    @Override
    public Coach coach(int t, Actor me) {
        if (t >= stage.warn() + active) return Coach.NONE;
        float[] soon = spot(t + 5);
        boolean jump = false;
        if (me.air <= 0.001f) {
            // Leave the ground the tick before the ripple arrives
            Actor ahead = new Actor(me.id);
            // Where the step leads, or here if you stop short: a ripple can be born right underfoot
            for (int k = 0; k <= 2; k++) {
                ahead.pos.set(me.pos.x + me.velocity.x * k, 0, me.pos.z + me.velocity.z * k);
                jump |= ripple(t + 1).width() > 0 && HitMath.touches(ripple(t + 1), ripple(t), ahead, List.of());
            }
        }
        return new Coach(soon[0], soon[1], jump, false, true, jump ? "Jump!" : "Stay in the shadow");
    }

    @Override
    protected int warningColour() {
        return Lunar.VIOLET;
    }
}
