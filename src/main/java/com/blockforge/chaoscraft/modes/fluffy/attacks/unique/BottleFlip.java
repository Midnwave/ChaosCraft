package com.blockforge.chaoscraft.modes.fluffy.attacks.unique;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.fluffy.attacks.dodge.FluffyShapes;
import com.blockforge.chaoscraft.modes.fluffy.attacks.kit.FluffyYard;

/**
 * A very shaken bottle of pop with a smiley label flips itself end over end onto you. It fizzes over in a
 * wave when it lands, and when it lands badly it rolls after you too. The fuller you are, the keener.
 */
final class BottleFlip extends FluffyYard {
    private Bone bottle, label;
    private int flips, flipped, rest, next, leftAt = -100, landAt = -100, rollAt = -100;
    private float fromX, fromZ = 7, toX, toZ = 7, heading = (float) Math.PI, rollX, rollZ;

    @Override
    protected float yard() {
        return 10;
    }

    private int air() {
        return Math.max(18, beat(28));
    }

    private int pause() {
        return Math.max(20, beat(stage.option("rest-ticks")));
    }

    /** It never rolls so slowly that it cannot be jumped. */
    private float rollPace() {
        return Math.max(0.28f, 0.32f * stage.speed());
    }

    @Override
    public int duration() {
        return stage.warn() + Math.round(stage.option("flips")) * (air() + pause()) + 70;
    }

    @Override
    protected void make() {
        flips = Math.round(stage.option("flips"));
        rest = pause();
        next = stage.warn() - 6;
        toX = fromX = 0;

        bottle = bone();
        for (int i = 0; i < 2; i++) {
            bottle.add(FluffyShapes.box("lime_stained_glass", 0, -0.2f, 0, 1.6f, 2.8f, 1.6f).rotY(i * Math.PI / 4));
            bottle.add(FluffyShapes.box("brown_stained_glass", 0, -0.4f, 0, 1.2f, 2.2f, 1.2f).rotY(i * Math.PI / 4));
            bottle.add(FluffyShapes.box("lime_stained_glass", 0, 1.55f, 0, 0.9f, 0.7f, 0.9f).rotY(i * Math.PI / 4));
        }
        FluffyShapes.add(bottle, "lime_stained_glass", 0, 2.2f, 0, 0.55f, 0.6f, 0.55f);
        FluffyShapes.add(bottle, "red_concrete", 0, 2.65f, 0, 0.72f, 0.35f, 0.72f);
        label = bone();
        FluffyShapes.add(label, "pink_concrete", 0, -0.1f, 0.86f, 1.5f, 1.4f, 0.12f);
        for (int side = -1; side <= 1; side += 2) {
            FluffyShapes.add(label, "black_concrete", side * 0.35f, 0.15f, 0.94f, 0.2f, 0.32f, 0.08f);
        }
        FluffyShapes.add(label, "black_concrete", 0, -0.45f, 0.94f, 0.7f, 0.12f, 0.08f);
    }

    @Override
    protected void play(int t, Frame f) {
        if (flipped < flips && t >= next) {
            fromX = toX;
            fromZ = toZ;
            Actor who = Hics.fullest(stage);
            float[] spot = aim(who, 0.8f);
            toX = spot[0];
            toZ = spot[1];
            flipped++;
            leftAt = t;
            landAt = t + air();
            next = landAt + Math.max(18, rest - 3 * stage.stacks(who));
            float dx = toX - fromX, dz = toZ - fromZ;
            if (Math.hypot(dx, dz) > 0.5f) heading = (float) Math.atan2(dx, dz);
            else heading = stage.random.nextFloat() * 6.28f;
            Hics.hic(f, fromX, 3, fromZ);
            plan(landAt, landAt + 3, new Hit.Circle(toX, toZ, 1.7f * size, 0, 3));
            float x = toX, z = toZ, edge = 1.7f * size, grow = Hics.ripple(0.3f, stage.speed());
            int start = landAt + 4;
            plan(start, start + (int) (7 / grow),
                    tick -> new Hit.Ring(x, z, edge + (tick - start) * grow, 0.6f, 0, 0.7f));
            if (flipped % 3 == 0) {
                // It tips over and rolls on the way it was going
                rollAt = next;
                rollX = toX;
                rollZ = toZ;
                float ux = sin(heading), uz = cos(heading), pace = rollPace();
                int from = rollAt, length = (int) (11 / pace);
                plan(from, from + length, tick -> {
                    float gone = (tick - from) * pace;
                    float cx = x + ux * gone, cz = z + uz * gone;
                    return new Hit.Lane(cx - uz * 2.2f, cz + ux * 2.2f, cx + uz * 2.2f, cz - ux * 2.2f, 1.2f, 0, 0.8f);
                });
                next = from + length + beat(14);
            }
        }
        float rise = smooth(t / 16f);
        float u = leftAt < 0 ? 1 : clamp01((t - leftAt) / (float) Math.max(1, landAt - leftAt));
        float x = lerp(fromX, toX, u), z = lerp(fromZ, toZ, u);
        float y = 1.65f + sin(Math.PI * u) * 5;
        float tumble = u * 6.2832f;
        boolean rolling = false;
        float spin = 0;
        if (rollAt >= 0 && t >= rollAt - 10) {
            float pace = rollPace();
            float gone = (t - rollAt) * pace;
            if (gone <= 11) {
                rolling = true;
                float g = Math.max(0, gone);
                x = rollX + sin(heading) * g;
                z = rollZ + cos(heading) * g;
                y = lerp(1.65f, 0.85f, clamp01((t - rollAt + 10) / 10f));
                spin = gone > 0 ? gone * 1.1f : 0;
            }
        }
        if (flipped == flips && !rolling && t > landAt + 30) y -= (t - landAt - 30) * 0.08f;
        Frame.State body = f.bone(bottle).at(x, y - 5 * (1 - rise), z).rotY(heading);
        Frame.State face = f.bone(label).at(x, y - 5 * (1 - rise), z).rotY(heading);
        if (rolling) {
            // Lying across its path, turning as it goes
            double lie = clamp01((t - rollAt + 10) / 10f) * Math.PI / 2;
            body.rotX(spin).rotZ(lie).scale(size * 1.2f);
            face.rotX(spin).rotZ(lie).scale(size * 1.2f);
            if (t % 3 == 0 && spin > 0) f.particle("SPLASH", x, 0.4f, z, 14, 1.6f);
            if (t % 6 == 0 && spin > 0) f.sound("block.glass.step", x, 1, z, 3f, 0.6f);
        } else {
            body.rotX(tumble).scale(size);
            face.rotX(tumble).scale(size);
        }
        if (t == landAt) {
            f.sound("entity.generic.splash", toX, 0, toZ, 3f, 0.8f);
            f.sound("block.glass.fall", toX, 0, toZ, 3f, 0.6f);
            f.particle("SPLASH", toX, 1, toZ, 90, 1.6f);
        }
        if (t > landAt && t < next && !rolling && t % 4 == 0) {
            f.particle("BUBBLE_POP", toX, 3.5f, toZ, 8, 0.4f);
        }
        if (t % 2 == 0) {
            for (Hit hit : at(t)) {
                if (!(hit instanceof Hit.Ring wave)) continue;
                for (int i = 0; i < 26; i++) {
                    double a = Math.PI * 2 * i / 26;
                    f.dust(0xC8FF80, wave.x() + sin(a) * wave.radius(), 0.25f, wave.z() + cos(a) * wave.radius(), 1, 0, 1.6f);
                }
            }
        }
    }

    @Override
    public Coach coach(int t, Actor me) {
        return rehearse(t, me);
    }
}
