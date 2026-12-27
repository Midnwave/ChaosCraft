package com.blockforge.chaoscraft.modes.fluffy.attacks.scenery;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.fluffy.attacks.dodge.FluffyShapes;
import com.blockforge.chaoscraft.modes.fluffy.attacks.kit.FluffyJob;

import java.util.ArrayList;
import java.util.List;

/**
 * The water garden is drying out. Carry each stranded axolotl to the last pool while burning sunbeams
 * wander the garden and the sun flares down on you.
 */
final class AxolotlRescue extends FluffyJob {
    private static final int FLARES = 4;

    private Bone sun, pool;
    private Bone[] puddles, beams, flares;
    private final List<Tasks.Carry> axolotls = new ArrayList<>();
    private float[][] orbit;
    private float poolX, poolZ, sweep;
    private int every, sent;
    private final float[][] flare = new float[FLARES][];

    @Override
    protected void make() {
        size = stage.size();
        int count = Math.round(stage.option("axolotls"));
        int rays = Math.round(stage.option("beams"));
        every = beat(stage.option("flare-every"));
        float turn = stage.random.nextFloat() * 6.28f;
        poolX = sin(turn) * 7.5f;
        poolZ = cos(turn) * 7.5f;

        pool = bone();
        FluffyShapes.disc(pool, "light_blue_stained_glass", 0, 0.1f, 0, 2.2f, 0.16f);
        for (int i = 0; i < 12; i++) {
            double a = Math.PI * 2 * i / 12;
            pool.add(FluffyShapes.box("mossy_cobblestone", sin(a) * 2.4f, 0.22f, cos(a) * 2.4f, 1.1f, 0.44f, 0.5f)
                    .rotY(a));
        }
        FluffyShapes.disc(pool, "lily_pad", 1.0f, 0.22f, 0.6f, 0.5f, 0.05f);
        FluffyShapes.ball(pool, "pink_wool", 1.0f, 0.45f, 0.6f, 0.2f);

        puddles = new Bone[count];
        for (int i = 0; i < count; i++) {
            // Spread along the far side of the garden from the pool
            double a = turn + Math.PI + (i - (count - 1) / 2f) * Math.min(0.75, 3.6 / count);
            float far = 8 + (i % 2) * 2.2f;
            axolotls.add(new Tasks.Carry(sin(a) * far, cos(a) * far, poolX, poolZ));
            puddles[i] = bone();
            FluffyShapes.disc(puddles[i], "brown_terracotta", 0, 0.05f, 0, 1.0f, 0.1f);
            FluffyShapes.disc(puddles[i], "light_blue_stained_glass", 0, 0.12f, 0, 0.5f, 0.08f);
        }

        sun = bone();
        FluffyShapes.ball(sun, "shroomlight", 0, 0, 0, 1.6f);
        for (int i = 0; i < 8; i++) {
            double a = Math.PI * 2 * i / 8;
            sun.add(FluffyShapes.box("yellow_concrete", sin(a) * 2.5f, cos(a) * 2.5f, 0, 0.3f, 1.2f, 0.3f)
                    .rotZ(-a));
        }
        for (int side = -1; side <= 1; side += 2) {
            FluffyShapes.add(sun, "black_concrete", side * 0.55f, 0.35f, -1.62f, 0.3f, 0.45f, 0.1f);
        }
        FluffyShapes.add(sun, "black_concrete", 0, -0.55f, -1.62f, 0.9f, 0.18f, 0.1f);

        beams = new Bone[rays];
        orbit = new float[rays][];
        sweep = 0.011f * Math.min(1.6f, stage.speed());
        float radius = 1.25f * size;
        for (int i = 0; i < rays; i++) {
            beams[i] = bone();
            FluffyShapes.add(beams[i], "yellow_stained_glass", 0, 4.5f, 0, 0.7f, 9, 0.7f);
            FluffyShapes.disc(beams[i], "ochre_froglight", 0, 0.06f, 0, radius * 0.6f, 0.08f);
            orbit[i] = new float[]{stage.random.nextFloat() * 6.28f, stage.random.nextFloat() * 6.28f};
            int beam = i;
            dangers.add(stage.warn(), deadline(), t -> {
                float[] p = beamAt(beam, t);
                return new Hit.Circle(p[0], p[1], radius, 0, 3);
            });
        }
        flares = new Bone[FLARES];
        for (int i = 0; i < FLARES; i++) {
            flares[i] = bone();
            FluffyShapes.ball(flares[i], "orange_concrete", 0, 0, 0, 0.6f);
            FluffyShapes.ball(flares[i], "yellow_stained_glass", 0, 0, 0, 0.9f);
        }
    }

    private float[] beamAt(int i, int t) {
        float a = (t - stage.warn()) * sweep;
        return new float[]{sin(a + orbit[i][0]) * 8.5f, sin(a * 1.37f + orbit[i][1]) * 8.5f};
    }

    @Override
    protected float yardRadius() {
        return 13;
    }

    @Override
    protected int window() {
        return Math.round(stage.option("axolotls") * 150 + 150);
    }

    @Override
    protected String task() {
        return "Carry every axolotl to the pool";
    }

    /** The one being carried, or the nearest one still stranded. */
    private Tasks.Carry next(Actor me) {
        Tasks.Carry best = null;
        for (Tasks.Carry c : axolotls) {
            if (c.delivered()) continue;
            if (c.held()) return c;
            if (best == null || me.distanceXZ(c.x(), c.z()) < me.distanceXZ(best.x(), best.z())) best = c;
        }
        return best;
    }

    @Override
    protected void work(int t, Frame f) {
        boolean busy = axolotls.stream().anyMatch(c -> c.held() && !c.delivered());
        for (Tasks.Carry carry : axolotls) {
            if (carry.delivered() || busy && !carry.held()) continue;
            boolean held = carry.held();
            carry.update(stage.actors);
            if (carry.delivered()) {
                f.sound("entity.axolotl.splash", poolX, 1, poolZ, 3f, 1f);
                f.particle("SPLASH", poolX, 0.5f, poolZ, 40, 1f);
                f.particle("HEART", poolX, 1.4f, poolZ, 6, 0.8f);
            } else if (!held && carry.held()) {
                f.sound("entity.axolotl.idle_water", carry.x(), 1, carry.z(), 3f, 1.3f);
                busy = true;
            }
        }
    }

    @Override
    protected boolean done() {
        return axolotls.stream().allMatch(Tasks.Carry::delivered);
    }

    @Override
    protected void pose(int t, Frame f) {
        float rise = smooth(t / 18f);
        boolean saved = succeeded();
        f.bone(pool).at(poolX, -1 + rise, poolZ);
        f.bone(sun).at(0, 13 * rise, 17).scale(rise * (saved ? 0.6f : 1 + urgency() * 0.3f)).rotZ(t * 0.02);
        for (int i = 0; i < axolotls.size(); i++) {
            Tasks.Carry carry = axolotls.get(i);
            float x = carry.x(), z = carry.z(), y = 0.15f;
            float yaw = i * 1.7f + sin(t * 0.2 + i) * 0.5f;
            if (carry.delivered()) {
                double a = t * 0.08 + i * 1.9;
                x = poolX + sin(a) * 1.2f;
                z = poolZ + cos(a) * 1.2f;
                yaw = (float) (a + Math.PI / 2);
            } else if (carry.held()) {
                y = 2.1f + sin(t * 0.3) * 0.1f;
            }
            f.prop("axolotl" + i, "mob:axolotl", x, y, z, yaw, 1.7f * rise);
            Frame.State puddle = f.bone(puddles[i]);
            if (carry.held() || carry.delivered()) puddle.hide();
            else {
                puddle.at(carry.x(), 0, carry.z()).scale(rise);
                if (t % 12 == i) f.particle("SMOKE", carry.x(), 0.3f, carry.z(), 4, 0.5f);
            }
        }
        for (int i = 0; i < beams.length; i++) {
            float[] p = beamAt(i, Math.max(t, stage.warn()));
            Frame.State beam = f.bone(beams[i]).at(p[0], 0, p[1]).rotY(t * 0.05);
            if (saved) beam.hide();
            else {
                beam.scale(rise, rise, rise);
                f.particle("END_ROD", p[0], 1.5f, p[1], 2, 0.7f);
                if (t % 4 == 0) {
                    f.warn(new Hit.Circle(p[0], p[1], 1.25f * size, 0, 3), 0xFFC000);
                }
            }
        }
        f.particle("SPLASH", poolX, 0.4f, poolZ, 4, 1.4f);
        if (saved) {
            for (Bone b : flares) f.bone(b).hide();
            return;
        }
        if (t >= stage.warn() - 16 && (t - stage.warn() + 16) % every == 0 && t + 40 < deadline()) {
            Actor who = stage.actors.get(sent % stage.actors.size());
            float[] spot = aim(who, 0.5f);
            int lands = t + 24;
            flare[sent++ % FLARES] = new float[]{spot[0], spot[1], lands};
            dangers.add(lands, lands + 3, new Hit.Circle(spot[0], spot[1], 1.2f * size, 0, 2.5f));
        }
        for (int i = 0; i < FLARES; i++) {
            float[] e = flare[i];
            if (e == null || t > e[2] + 2) {
                f.bone(flares[i]).hide();
                continue;
            }
            float left = clamp01((e[2] - t) / 24f);
            float x = e[0] * (1 - left), z = lerp(e[1], 17, left), y = 0.5f + left * 12;
            f.bone(flares[i]).at(x, y, z).rotY(t * 0.3).scale(size);
            f.particle("FLAME", x, y, z, 3, 0.3f);
            if (t == (int) e[2]) {
                f.particle("LAVA", e[0], 0.3f, e[1], 14, 0.6f);
                f.sound("entity.generic.burn", e[0], 0, e[1], 3f, 0.8f);
            }
        }
    }

    @Override
    protected Coach job(int t, Actor me) {
        Tasks.Carry carry = next(me);
        if (carry == null) return Coach.NONE;
        return carry.coach(me, "Scoop up an axolotl", "To the pool!");
    }
}
