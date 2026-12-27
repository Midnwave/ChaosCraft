package com.blockforge.chaoscraft.modes.fluffy.attacks.unique;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.fluffy.attacks.dodge.FluffyShapes;
import com.blockforge.chaoscraft.modes.fluffy.attacks.kit.FluffyJob;

/**
 * Drink your fill. The pop fountain is close and fills you twice as fast, and every few gulps of it is
 * another hiccup. The plain water is a long way off and takes them away. Ice cubes rain on both.
 */
final class FizzyOrStill extends FluffyJob {
    private Bone pop, water, ice;
    private int need, filled, every, next, drops, fizzed, sips, given, landAt = -100;
    private float fx, fz, wx, wz, iceX, iceZ;

    @Override
    protected void make() {
        size = stage.size();
        need = Math.round(stage.option("drink"));
        every = Math.max(42, beat(stage.option("ice-every")));
        next = stage.warn() + 8;
        float turn = stage.random.nextFloat() * 6.28f;
        fx = sin(turn) * 4.6f;
        fz = cos(turn) * 4.6f;
        wx = sin(turn + 2.7f) * 8.6f;
        wz = cos(turn + 2.7f) * 8.6f;

        pop = fountain("pink_concrete", "magenta_stained_glass");
        water = fountain("light_blue_concrete", "blue_stained_glass");
        ice = bone();
        FluffyShapes.add(ice, "packed_ice", 0, 0.8f, 0, 1.6f, 1.6f, 1.6f);
        FluffyShapes.add(ice, "light_blue_stained_glass", 0, 0.8f, 0, 1.9f, 1.9f, 1.9f);
    }

    private Bone fountain(String stone, String liquid) {
        Bone b = bone();
        FluffyShapes.ring(b, stone, 0, 0.25f, 0, 1.75f, 16, 0.4f, 0.5f);
        FluffyShapes.disc(b, liquid, 0, 0.15f, 0, 1.6f, 0.2f);
        FluffyShapes.add(b, stone, 0, 1.1f, 1.9f, 0.5f, 2.2f, 0.5f);
        FluffyShapes.add(b, stone, 0, 2.35f, 1.3f, 0.34f, 0.34f, 1.5f);
        FluffyShapes.add(b, liquid, 0, 1.3f, 0.6f, 0.2f, 2.0f, 0.2f);
        return b;
    }

    @Override
    protected float yardRadius() {
        return 11;
    }

    @Override
    protected int window() {
        return Math.round((need * 3 + 190) * stage.speed());
    }

    @Override
    protected String task() {
        return "Drink up: fizzy is quick, still is kind";
    }

    @Override
    protected void work(int t, Frame f) {
        if (t < stage.warn()) return;
        for (Actor actor : stage.actors) {
            if (actor.air > 0.5f) continue;
            if (actor.distanceXZ(fx, fz) <= 1.8f) {
                filled += 2;
                fizzed++;
                if (fizzed % 8 == 0) f.sound("entity.generic.drink", fx, 1, fz, 2f, 1.6f);
                // Never enough from one visit to set it off
                if (fizzed % 30 == 0 && given < 2) {
                    given++;
                    Hics.give(f, actor);
                    Hics.hic(f, actor.pos.x, 1.5f, actor.pos.z);
                }
            } else if (actor.distanceXZ(wx, wz) <= 1.8f) {
                filled++;
                sips++;
                if (sips % 10 == 0) f.sound("entity.generic.drink", wx, 1, wz, 2f, 1f);
                if (sips % 45 == 0) {
                    stage.release(actor);
                    f.particle("HEART", actor.pos.x, 2.2f, actor.pos.z, 4, 0.4f);
                }
            }
        }
    }

    @Override
    protected boolean done() {
        return filled >= need;
    }

    @Override
    protected void pose(int t, Frame f) {
        float rise = smooth(t / 16f);
        if (!succeeded() && t >= next && t < deadline() - 30) {
            next = t + every;
            drops++;
            float[] spot = aim(stage.actors.get(drops % stage.actors.size()), 0.6f);
            iceX = spot[0];
            iceZ = spot[1];
            landAt = t + Math.max(16, beat(20));
            dangers.add(landAt, landAt + 3, new Hit.Circle(iceX, iceZ, 1.3f * size, 0, 3));
            if (drops % 3 == 0) {
                Hics.hic(f, fx, 2, fz);
                int start = landAt + 8;
                float x = fx, z = fz, grow = Hics.ripple(0.3f, stage.speed());
                dangers.add(start, start + (int) (15 / grow),
                        tick -> new Hit.Ring(x, z, 2 + (tick - start) * grow, 0.6f, 0, 0.7f));
            }
        }
        f.bone(pop).at(fx, -3 * (1 - rise), fz).rotY(Math.atan2(fx, fz));
        f.bone(water).at(wx, -3 * (1 - rise), wz).rotY(Math.atan2(wx, wz));
        if (t % 3 == 0) {
            f.particle("BUBBLE_POP", fx, 0.6f, fz, 8, 1.1f);
            f.dust(0xFF3FD0, fx, 0.8f + (t % 12) * 0.15f, fz, 4, 0.5f, 1.2f);
            f.particle("SPLASH", wx, 0.5f, wz, 6, 1f);
        }
        if (t % 4 == 0 && !succeeded()) {
            int dots = Math.round(20f * Math.min(1, filled / (float) need));
            for (Actor actor : stage.actors) {
                for (int i = 0; i < dots; i++) {
                    double a = Math.PI * 2 * i / 20;
                    f.dust(0x40D0FF, actor.pos.x + sin(a) * 0.7f, actor.pos.y + 2.4f, actor.pos.z + cos(a) * 0.7f, 1, 0, 0.8f);
                }
            }
        }
        int left = landAt - t;
        Frame.State cube = f.bone(ice);
        if (left < -6 || left > beat(20) + 2 || succeeded()) cube.hide();
        else {
            cube.at(iceX, Math.max(0, left * 0.55f), iceZ).rotY(left * 0.15).scale(size * 0.9f);
            if (left == 0) {
                f.sound("block.glass.break", iceX, 0, iceZ, 3f, 0.8f);
                f.particle("SNOWFLAKE", iceX, 0.6f, iceZ, 30, 1.2f);
            }
        }
        if (t % 2 == 0) {
            for (Hit hit : hazards(t)) {
                if (!(hit instanceof Hit.Ring wave)) continue;
                for (int i = 0; i < 36; i++) {
                    double a = Math.PI * 2 * i / 36;
                    float x = wave.x() + sin(a) * wave.radius(), z = wave.z() + cos(a) * wave.radius();
                    if (Math.hypot(x, z) <= yardRadius()) f.dust(0xFF8AE0, x, 0.25f, z, 1, 0, 1.6f);
                }
            }
        }
    }

    /** The coach takes the kind choice. */
    @Override
    protected Coach job(int t, Actor me) {
        return Coach.run(wx, wz, "Plain water: slow but kind");
    }
}
