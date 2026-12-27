package com.blockforge.chaoscraft.modes.fluffy.attacks.display;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.fluffy.attacks.dodge.FluffyShapes;
import com.blockforge.chaoscraft.modes.fluffy.attacks.kit.FluffyYard;

/**
 * A fairground bunny tosses giant hoops over you. Never be under the rim when one lands; then it either
 * spins down to nothing or rolls outward, and you hop it as it passes your ankles.
 */
final class HoopToss extends FluffyYard {
    private static final float STALL_Z = 11.5f;
    private static final String[] COLOURS = {"red_concrete", "yellow_concrete", "lime_concrete",
            "light_blue_concrete", "magenta_concrete", "gold_block"};

    private static final class Hoop {
        int thrown, lands;
        float x, z;
        boolean out;
    }

    private Bone bunny, stall;
    private Bone[] hoops;
    private Hoop[] throwsList;
    private int count, every, made;
    private float radius;

    @Override
    protected float yard() {
        return 9;
    }

    @Override
    protected void make() {
        count = Math.round(stage.option("hoops"));
        every = Math.max(16, beat(stage.option("every")));
        radius = stage.option("radius") * size;
        throwsList = new Hoop[count];
        bunny = bone();
        FluffyShapes.bunny(bunny, 3.0f, "white_wool");
        stall = bone();
        FluffyShapes.add(stall, "red_concrete", 0, 0.6f, 0, 5f, 1.2f, 2.6f);
        for (int i = -2; i <= 2; i++) {
            FluffyShapes.add(stall, i % 2 == 0 ? "white_wool" : "red_wool", i, 6.6f, 0.2f, 1.02f, 0.35f, 3.2f);
        }
        FluffyShapes.candyCane(stall, -2.6f, 0, 6.3f, 0.35f);
        FluffyShapes.candyCane(stall, 2.6f, 0, 6.3f, 0.35f);
        for (int i = -1; i <= 1; i += 2) {
            for (int k = 0; k < 3; k++) {
                FluffyShapes.ring(stall, COLOURS[(k * 2 + i + 6) % 6], i * 1.8f, 1.35f + k * 0.25f, -0.4f, 0.65f, 12,
                        0.18f, 0.22f);
            }
        }
        hoops = new Bone[8];
        for (int i = 0; i < hoops.length; i++) {
            hoops[i] = bone();
            FluffyShapes.ring(hoops[i], COLOURS[i % 6], 0, 0, 0, 1, 20, 0.16f, 0.3f);
        }
    }

    @Override
    public int duration() {
        return stage.warn() + 10 + count * every + 60;
    }

    private int landing(int k) {
        return stage.warn() + 10 + k * every;
    }

    private float speedIn() {
        return 0.14f * stage.speed();
    }

    private void toss(int k, int t) {
        Hoop hoop = new Hoop();
        hoop.thrown = t;
        hoop.lands = landing(k);
        float[] you = aim(stage.actors.get(k % stage.actors.size()), 0.5f);
        hoop.x = you[0];
        hoop.z = you[1];
        hoop.out = k % 3 == 2;
        throwsList[k] = hoop;
        plan(hoop.lands, hoop.lands + 3, new Hit.Ring(hoop.x, hoop.z, radius, 0.45f, 0, 2.5f));
        int start = hoop.lands + 12;
        float pace = hoop.out ? speedIn() * 1.6f : speedIn();
        int length = (int) ((hoop.out ? 4f : radius) / pace) + 1;
        boolean out = hoop.out;
        float x = hoop.x, z = hoop.z;
        plan(start, start + length, tick -> new Hit.Ring(x, z,
                out ? radius + (tick - start) * pace : Math.max(0, radius - (tick - start) * pace), 0.4f, 0, 0.55f));
    }

    @Override
    protected void play(int t, Frame f) {
        while (made < count && t >= Math.max(1, landing(made) - 30)) toss(made++, t);
        float rise = smooth(t / 18f);
        boolean tossing = false;
        for (int i = 0; i < hoops.length; i++) f.bone(hoops[i]).hide();
        for (int k = 0; k < made; k++) {
            Hoop hoop = throwsList[k];
            if (t > hoop.lands + 70) continue;
            Bone ring = hoops[k % hoops.length];
            if (t < hoop.lands) {
                float p = clamp01((t - hoop.thrown) / (float) Math.max(1, hoop.lands - hoop.thrown));
                if (p < 0.25f) tossing = true;
                float x = lerp(0, hoop.x, p), z = lerp(STALL_Z - 1.5f, hoop.z, p);
                Frame.State state = f.bone(ring).at(x, lerp(4, 0.3f, p) + sin(p * Math.PI) * 5, z)
                        .rotY(t * 0.3).rotX(0.35 * (1 - p)).scale(radius, 1, radius);
                state.visible = true;
                if (t % 3 == 0) {
                    for (int i = 0; i < 16; i++) {
                        double a = Math.PI * 2 * i / 16;
                        f.dust(0xFFFFFF, hoop.x + sin(a) * radius, 0.15f, hoop.z + cos(a) * radius, 1, 0, 1.2f);
                    }
                }
                if (t == hoop.thrown) f.sound("entity.rabbit.attack", 0, 3, STALL_Z, 3f, 0.6f);
            } else {
                int into = t - hoop.lands - 12;
                float r = into < 0 ? radius : hoop.out ? radius + into * speedIn() * 1.6f
                        : radius - into * speedIn();
                if (r <= 0.05f || hoop.out && r > radius + 4) continue;
                Frame.State state = f.bone(ring).at(hoop.x, 0.2f, hoop.z).rotY(t * (hoop.out ? 0.2 : 0.5))
                        .scale(r, 1, r);
                state.visible = true;
                if (t == hoop.lands) {
                    f.sound("block.bamboo_wood.fall", hoop.x, 0, hoop.z, 3f, 0.6f + 0.1f * (k % 4));
                    f.sound("block.note_block.cow_bell", hoop.x, 0, hoop.z, 2f, 1.3f);
                    FluffyShapes.confetti(f, hoop.x, 0.5f, hoop.z, radius * 0.6f, 4);
                }
                if (into == -8) f.sound("block.note_block.flute", hoop.x, 1, hoop.z, 3f, hoop.out ? 1.6f : 0.7f);
            }
        }
        f.bone(stall).at(0, -7 * (1 - rise), STALL_Z + 0.5f).rotY(Math.PI);
        f.bone(bunny).at(0, 1.2f - 7 * (1 - rise) + (tossing ? 0.8f : Math.abs(sin(t * 0.2)) * 0.15f), STALL_Z)
                .rotY(Math.PI);
        if (t == 4) f.sound("block.note_block.flute", 0, 3, STALL_Z, 3f, 1.2f);
    }
}
