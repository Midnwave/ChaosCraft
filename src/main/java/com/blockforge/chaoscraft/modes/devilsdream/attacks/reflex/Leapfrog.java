package com.blockforge.chaoscraft.modes.devilsdream.attacks.reflex;

import com.blockforge.chaoscraft.api.rig.*;

import static com.blockforge.chaoscraft.modes.devilsdream.attacks.display.Toys.*;

/**
 * A horned toad as big as a bed leaps at you, and everything in front of where it lands is drenched.
 * The only dry floor is behind it: run in underneath while it is still in the air.
 */
final class Leapfrog extends ReflexHunt {
    private static final float WAKE = 9, SPREAD = 1.75f;

    private Bone toad, legs, shadow;
    private Bone[] spray;
    private float[] angle;
    private int leaps, crouch, air, cycle, first;
    private float splash;
    private float x, z, fromX, fromZ, toX, toZ, heading;

    @Override
    protected void build() {
        leaps = count("leaps");
        crouch = span(18, 14);
        air = span(stage.option("air-ticks"), 22);
        cycle = crouch + air + 16;
        first = Math.max(2, stage.warn() - crouch - air);
        splash = stage.option("splash") * big();
        angle = new float[leaps];
        for (int i = 0; i < leaps; i++) angle[i] = roll(0, TAU);
        float[] start = polar(angle[0], 7);
        x = fromX = toX = start[0];
        z = fromZ = toZ = start[1];

        toad = bone();
        box(toad, "green_concrete", 0, 1.0f, 0, 2.4f, 1.3f, 2.2f);
        box(toad, "moss_block", 0, 1.75f, -0.2f, 1.8f, 0.5f, 1.5f);
        box(toad, "lime_concrete", 0, 0.75f, 0.9f, 2.0f, 0.8f, 0.7f);
        box(toad, "red_concrete", 0, 1.05f, 1.27f, 1.7f, 0.14f, 0.05f);
        for (int side = -1; side <= 1; side += 2) {
            orb(toad, "smooth_quartz", side * 0.75f, 2.0f, 0.75f, 0.42f);
            box(toad, "black_concrete", side * 0.75f, 2.05f, 1.17f, 0.14f, 0.4f, 0.08f);
            beam(toad, "bone_block", side * 0.45f, 2.3f, 0.2f, side * 0.95f, 3.2f, -0.2f, 0.28f);
            box(toad, "green_concrete", side * 0.95f, 0.3f, 0.95f, 0.5f, 0.6f, 0.6f);
            box(toad, "moss_block", side * 0.6f, 1.75f, -0.8f, 0.3f, 0.2f, 0.3f);
        }
        legs = bone();
        for (int side = -1; side <= 1; side += 2) {
            beam(legs, "green_concrete", side * 1.1f, 0.9f, -0.7f, side * 1.9f, 1.4f, -1.4f, 0.6f);
            beam(legs, "green_concrete", side * 1.9f, 1.4f, -1.4f, side * 1.7f, 0.2f, -0.6f, 0.45f);
            box(legs, "lime_concrete", side * 1.7f, 0.12f, -0.3f, 0.7f, 0.2f, 0.9f);
        }
        shadow = bone();
        disc(shadow, "black_concrete", 1.3f, 0.05f, 0.03f, 4);
        spray = bones(10);
        for (Bone blob : spray) {
            box(blob, "slime_block", 0, 0, 0, 0.7f, 0.5f, 0.7f);
            box(blob, "green_concrete", 0.3f, 0.3f, -0.2f, 0.35f, 0.35f, 0.35f);
        }
        hold(Fence.circle(0, 0, 10));
    }

    @Override
    public int duration() {
        return first + leaps * cycle + 12;
    }

    @Override
    protected void step(int t, Frame f) {
        int i = Math.max(0, Math.min(leaps - 1, (t - first) / cycle));
        int into = t - first - i * cycle;
        Actor prey = victim(i);
        float y = 0, pitch = 0, stretchLegs = 0;
        if (into < crouch) {
            float[] spot = polar(angle[i], 7);
            // Turn about if that would leave no room to retreat toward where it jumps from
            float[] back = polar(angle[i], 3.5f);
            if (Math.hypot(prey.pos.x + back[0], prey.pos.z + back[1]) > 8) {
                spot = new float[]{-spot[0], -spot[1]};
            }
            if (into <= 0) {
                fromX = x;
                fromZ = z;
            }
            float go = clamp01(Math.max(0, into) / (crouch - 5f));
            x = lerp(fromX, prey.pos.x + spot[0], go);
            z = lerp(fromZ, prey.pos.z + spot[1], go);
            y = sin(go * PI) * 2.5f;
            heading = bearing(x, z, prey.pos.x, prey.pos.z);
            if (into > crouch - 6) pitch = 0.25f;
            if (into == 0) f.sound("entity.frog.long_jump", x, 1, z, 3, 0.5f);
            if (into == crouch - 8) f.sound("entity.frog.ambient", x, 1, z, 4, 0.5f);
        }
        if (into == crouch) {
            fromX = x;
            fromZ = z;
            float[] aim = ahead(prey, air, 8.5f);
            toX = aim[0];
            toZ = aim[1];
            if (Math.hypot(toX - fromX, toZ - fromZ) > 0.5) heading = bearing(fromX, fromZ, toX, toZ);
            threats.addUnmarked(new Hit.Circle(toX, toZ, splash, -1, 3), t + air, 3);
            threats.addUnmarked(new Hit.Sector(toX, toZ, 0, WAKE, heading - SPREAD, heading + SPREAD, -1, 3),
                    t + air + 3, 3);
            f.sound("entity.slime.jump", x, 1, z, 4, 0.5f);
        }
        int flight = into - crouch;
        if (flight >= 0 && flight <= air + 8) {
            outline(t, f, new Hit.Circle(toX, toZ, splash, 0, 3), 0xFF2020);
            outline(t, f, new Hit.Sector(toX, toZ, 0, WAKE, heading - SPREAD, heading + SPREAD, 0, 3), 0x60E040);
        }
        if (flight >= 0) {
            float u = clamp01(flight / (float) air);
            x = lerp(fromX, toX, u);
            z = lerp(fromZ, toZ, u);
            y = 24 * u * (1 - u);
            pitch = u < 1 ? (u - 0.5f) * 0.8f : 0;
            stretchLegs = sin(u * PI);
        }
        if (flight == air) {
            f.sound("entity.slime.squish", x, 0.5f, z, 5, 0.5f);
            f.sound("entity.generic.explode", x, 0.5f, z, 3, 1.4f);
            f.particle("ITEM_SLIME", x, 0.6f, z, 60, 1.5f);
        }
        float rise = -5 * (1 - smooth(t / 14f));
        put(f, toad, x, y + rise, z).rotY(heading).rotX(pitch);
        put(f, legs, x, y + rise - stretchLegs * 0.6f, z).rotY(heading).rotX(pitch - stretchLegs * 0.5f);
        Frame.State dark = put(f, shadow, x, 0, z).scale(1 - Math.min(0.6f, y / 12f));
        if (y < 0.5f) dark.hide();
        int burst = flight - air - 2;
        for (int k = 0; k < spray.length; k++) {
            if (burst < 0 || burst > 7) {
                f.bone(spray[k]).hide();
                continue;
            }
            float a = heading - SPREAD + 2 * SPREAD * (k + 0.5f) / spray.length;
            float r = 1.5f + burst * 1.15f;
            put(f, spray[k], toX + sin(a) * r, 0.5f + sin(burst / 7f * PI) * 1.4f, toZ + cos(a) * r).rotY(t + k);
            f.particle("ITEM_SLIME", toX + sin(a) * r, 0.5f, toZ + cos(a) * r, 3, 0.4f);
        }
        if (t == 4) f.notice("It soaks all it faces: run in under its jump", 0x80FF60);
    }

    @Override
    public int immunityTicks() {
        return 16;
    }
}
