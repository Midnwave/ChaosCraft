package com.blockforge.chaoscraft.modes.fluffy.attacks.scenery;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.fluffy.attacks.dodge.FluffyShapes;
import com.blockforge.chaoscraft.modes.fluffy.attacks.kit.FluffyYard;

/**
 * It is raining cats and dogs. A dog lands and shakes itself in a splashing ring to jump; a cat lands on
 * its feet and bolts straight across where you were, low enough to hop.
 */
final class RainingPets extends FluffyYard {
    private static final class Pet {
        boolean cat;
        float x, z, dx, dz;
        int spawn, land;
    }

    private Bone[] clouds, puddles;
    private Pet[] pets;
    private int drops, every, fall, made;
    private float dash;

    @Override
    protected float yard() {
        return 11;
    }

    @Override
    protected void make() {
        drops = Math.round(stage.option("drops"));
        every = beat(stage.option("every"));
        fall = Math.max(22, beat(30));
        dash = stage.option("dash-length");
        pets = new Pet[drops];
        clouds = new Bone[7];
        for (int i = 0; i < clouds.length; i++) {
            clouds[i] = bone();
            String wool = i % 2 == 0 ? "gray_wool" : "light_gray_wool";
            FluffyShapes.ball(clouds[i], wool, 0, 0, 0, 1.9f);
            FluffyShapes.ball(clouds[i], wool, 1.8f, -0.3f, 0.4f, 1.3f);
            FluffyShapes.ball(clouds[i], wool, -1.7f, -0.2f, -0.3f, 1.4f);
        }
        puddles = new Bone[8];
        for (int i = 0; i < puddles.length; i++) {
            puddles[i] = bone();
            FluffyShapes.disc(puddles[i], "light_blue_stained_glass", 0, 0.03f, 0, 1.2f, 0.05f);
        }
    }

    @Override
    public Coach coach(int t, Actor me) {
        return rehearse(t, me);
    }

    @Override
    public int duration() {
        return stage.warn() + drops * every + fall + 60;
    }

    private int dashTicks() {
        return Math.round(dash / pace());
    }

    private float pace() {
        return Math.min(0.55f, 0.42f * stage.speed());
    }

    /** Sends the next pet down, at a player or somewhere near one. */
    private void drop(int i, int t) {
        Pet pet = new Pet();
        pet.cat = stage.random.nextInt(5) < 3;
        pet.spawn = t;
        pet.land = t + fall;
        Actor who = stage.actors.get(i % stage.actors.size());
        float[] you = aim(who, 0.5f);
        if (i % 3 == 2) {
            double a = stage.random.nextDouble() * Math.PI * 2;
            float far = 2.5f + stage.random.nextFloat() * 2;
            you = new float[]{you[0] + sin(a) * far, you[1] + cos(a) * far};
        }
        float away = (float) Math.hypot(you[0], you[1]);
        if (away > yard() - 0.5f) {
            you[0] *= (yard() - 0.5f) / away;
            you[1] *= (yard() - 0.5f) / away;
        }
        pet.x = you[0];
        pet.z = you[1];
        // A cat bolts off along a line, a little to one side of the middle
        double heading = stage.random.nextDouble() * Math.PI * 2;
        if (Math.hypot(pet.x, pet.z) > 2) heading = Math.atan2(-pet.x, -pet.z) + (stage.random.nextDouble() - 0.5);
        pet.dx = sin(heading);
        pet.dz = cos(heading);
        pets[i] = pet;

        float x = pet.x, z = pet.z;
        int land = pet.land;
        plan(land, land + 3, new Hit.Circle(x, z, 1.1f * size, 0, 3));
        if (pet.cat) {
            float dx = pet.dx, dz = pet.dz, v = pace(), r = 0.45f * size;
            plan(land + 8, land + 8 + dashTicks(),
                    k -> new Hit.Circle(x + dx * v * (k - land - 8), z + dz * v * (k - land - 8), r, 0, 0.55f));
        } else {
            float v = Math.min(0.45f, 0.3f * stage.speed());
            plan(land + 8, land + 8 + (int) (3.5f / v),
                    k -> new Hit.Ring(x, z, 0.8f + (k - land - 8) * v, 0.55f * size, 0, 0.55f));
        }
    }

    @Override
    protected void play(int t, Frame f) {
        int warn = stage.warn();
        if (made < drops && t >= warn + made * every - fall / 2 && t > 0) {
            drop(made, t);
            made++;
        }
        for (int i = 0; i < clouds.length; i++) {
            double a = t * 0.008 + i * Math.PI * 2 / clouds.length;
            float wide = i == 0 ? 0 : 5 + 2 * (i % 3);
            f.bone(clouds[i]).at(sin(a) * wide, 13 + sin(t * 0.04 + i), cos(a) * wide).scale(smooth(t / 24f));
        }
        for (Bone puddle : puddles) f.bone(puddle).hide();
        for (int i = 0; i < made; i++) {
            Pet pet = pets[i];
            int since = t - pet.land;
            int gone = pet.cat ? 8 + dashTicks() + 4 : 30;
            if (since < gone + 30) {
                f.bone(puddles[i % puddles.length]).at(pet.x, 0.01f * (i % 4), pet.z)
                        .scale(since < 0 ? 0.3f : 1);
            }
            if (since > gone) continue;
            float x = pet.x, z = pet.z, y = 0;
            float yaw = (float) Math.atan2(pet.dx, pet.dz);
            if (since < 0) {
                float left = -since / (float) (pet.land - pet.spawn);
                y = 13 * left * (0.5f + 0.5f * left);
                yaw += since * 0.4f;
                if (t % 4 == 0) {
                    f.warn(new Hit.Circle(x, z, 1.1f * size, 0, 3), pet.cat ? 0xFF9A3C : 0x3CA0FF);
                }
            } else if (pet.cat && since >= 8) {
                float along = Math.min(dash, (since - 8) * pace());
                x += pet.dx * along;
                z += pet.dz * along;
                if (t % 2 == 0) f.particle("POOF", x, 0.2f, z, 3, 0.2f);
            }
            f.prop("pet" + i, pet.cat ? "mob:cat" : "mob:wolf", x, y, z, yaw, pet.cat ? 1.7f : 1.5f);
            if (pet.cat && since >= 0 && since < 8) {
                // Back arched: here is where it will run
                if (since % 3 == 0) {
                    for (float d = 1; d < dash; d += 1.2f) {
                        f.dust(0xFF9A3C, pet.x + pet.dx * d, 0.2f, pet.z + pet.dz * d, 1, 0, 1.3f);
                    }
                }
            }
            if (since == 0) {
                f.sound(pet.cat ? "entity.cat.hiss" : "entity.wolf.shake", pet.x, 1, pet.z, 3f, 1f);
                f.particle("SPLASH", pet.x, 0.2f, pet.z, 30, 0.9f);
                f.particle("CLOUD", pet.x, 0.3f, pet.z, 8, 0.4f);
            }
        }
        for (Hit hit : dangers.at(t)) {
            if (!(hit instanceof Hit.Ring ring)) continue;
            for (int i = 0; i < 20; i++) {
                double a = Math.PI * 2 * i / 20;
                f.particle("SPLASH", ring.x() + sin(a) * ring.radius(), 0.2f, ring.z() + cos(a) * ring.radius(), 2,
                        0.1f);
            }
        }
        for (int i = 0; i < 14; i++) {
            f.particle("RAIN", sin(t * 2.4 + i * 1.7) * (1 + i % 7 * 1.7f), 0.3f + i % 4,
                    cos(t * 1.9 + i * 2.9) * (1 + i % 5 * 2.3f), 3, 0.9f);
        }
        if (t % 40 == 0) f.sound("weather.rain", 0, 3, 0, 2f, 1f);
    }
}
