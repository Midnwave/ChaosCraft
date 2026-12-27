package com.blockforge.chaoscraft.modes.fluffy.attacks.reflex;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.fluffy.attacks.dodge.FluffyShapes;

/**
 * A kitten as big as a wardrobe stalks you from the edge of the yard. She springs the moment you move and
 * lands where you are heading, so set her off and double back. Stand still too long and she jumps anyway.
 */
final class KittenPounce extends Reflex {
    private Bone body, head, tail;
    private int pounces, slot, flight, patience;
    private float paw;
    private float[] perches;
    private int[] locked;
    private float[][] spots;

    @Override
    protected float yard() {
        return sized(6);
    }

    @Override
    protected void make() {
        pounces = Math.round(stage.option("pounces"));
        paw = stage.option("paw") * size;
        patience = Math.max(20, beat(stage.option("patience")));
        flight = Math.max(12, beat(14));
        slot = patience + flight + 16;
        end = stage.warn() + pounces * slot + 12;
        perches = new float[pounces];
        locked = new int[pounces];
        spots = new float[pounces][];
        perches[0] = stage.random.nextFloat() - 0.5f;
        for (int k = 0; k < pounces; k++) {
            locked[k] = -1;
            if (k > 0) perches[k] = perches[k - 1] + 2 + 2.2f * stage.random.nextFloat();
        }

        float s = paw / 1.7f;
        body = bone();
        FluffyShapes.ball(body, "orange_wool", 0, 1.05f * s, -0.45f * s, 0.95f * s);
        FluffyShapes.ball(body, "white_wool", 0, 0.95f * s, 0.3f * s, 0.62f * s);
        for (int side = -1; side <= 1; side += 2) {
            FluffyShapes.add(body, "orange_wool", side * 0.55f * s, 0.5f * s, 0.55f * s, 0.4f * s, 1.0f * s, 0.4f * s);
            FluffyShapes.add(body, "white_wool", side * 0.55f * s, 0.14f * s, 0.75f * s, 0.55f * s, 0.28f * s, 0.7f * s);
            FluffyShapes.add(body, "orange_wool", side * 0.8f * s, 0.5f * s, -0.75f * s, 0.5f * s, 0.9f * s, 0.8f * s);
        }
        head = bone();
        FluffyShapes.catHead(head, 0, 0.82f * s, "orange_wool", "pink_concrete", "lime_concrete");
        tail = bone();
        for (int i = 0; i < 5; i++) {
            FluffyShapes.add(tail, i == 4 ? "white_wool" : "orange_wool", 0, (0.15f + i * 0.34f) * s,
                    (-0.15f - i * 0.16f) * s, 0.3f * s, 0.42f * s, 0.3f * s);
        }
    }

    private float[] perch(int k) {
        float far = yard() + 0.8f;
        return new float[]{sin(perches[k]) * far, cos(perches[k]) * far};
    }

    private int pounce(int t) {
        return t < stage.warn() ? 0 : Math.min(pounces - 1, (t - stage.warn()) / slot);
    }

    @Override
    protected void play(int t, Frame f) {
        if (t == 4) f.notice("She pounces when you move. Fake her out!", 0xFF8AC0);
        int k = pounce(t);
        int d = t - stage.warn() - k * slot;
        Actor prey = stage.target;
        if (t >= stage.warn() && d >= 10 && d < slot && locked[k] < 0) {
            boolean flinched = Math.hypot(prey.velocity.x, prey.velocity.z) > 0.1;
            if (flinched || d >= patience) {
                locked[k] = t;
                spots[k] = flinched ? leading(prey, flight, 0.4f) : aim(prey, 0.4f);
                plan(t + flight, t + flight + 3, new Hit.Circle(spots[k][0], spots[k][1], paw, 0, 3));
                f.sound("entity.cat.purreow", prey.pos.x, 2, prey.pos.z, 3f, 1.6f);
            }
        }

        float x, z, y = 0, yaw, crouch = 0;
        float[] from = perch(k);
        if (locked[k] < 0) {
            float[] before = k > 0 && spots[k - 1] != null ? spots[k - 1] : from;
            float walk = k == 0 ? 1 : smooth(d / 10f);
            x = lerp(before[0], from[0], walk);
            z = lerp(before[1], from[1], walk);
            y = sin(Math.PI * walk) * 1.4f;
            yaw = heading(prey.pos.x - x, prey.pos.z - z);
            crouch = smooth((d - 10) / 10f);
            y -= k == 0 ? 4 * (1 - smooth(t / 16f)) : 0;
            if (crouch > 0 && t % 4 == 0) ring(f, 0xFF9AC8, prey.pos.x, 0.1f, prey.pos.z, paw, 12);
            if (d >= 10 && d % 9 == 0) f.sound("block.wool.step", x, 0.5f, z, 2f, 0.7f);
        } else {
            float p = clamp01((t - locked[k]) / (float) flight);
            float[] to = spots[k];
            x = lerp(from[0], to[0], p);
            z = lerp(from[1], to[1], p);
            y = sin(Math.PI * p) * 3.6f;
            yaw = heading(to[0] - from[0], to[1] - from[1]);
            if (p < 1) mark(t, f, 0xFF4060, new Hit.Circle(to[0], to[1], paw, 0, 3));
            if (t == locked[k] + flight) {
                f.sound("entity.cat.hiss", x, 1, z, 3f, 1.1f);
                f.sound("block.wool.break", x, 0.5f, z, 3f, 0.6f);
                f.particle("POOF", x, 0.4f, z, 30, paw * 0.6f);
                f.particle("SWEEP_ATTACK", x, 0.6f, z, 5, paw * 0.5f);
            }
        }
        if (d == 2) f.sound("entity.cat.ambient", x, 1.5f, z, 3f, 1.1f);

        float s = paw / 1.7f;
        float wiggle = crouch * 0.2f * sin(t * 0.95);
        float squash = 1 - 0.22f * crouch;
        f.bone(body).at(x, y, z).scale(1, squash, 1).rotY(yaw + wiggle);
        float[] neck = turned(x, z, yaw, 0, 0.75f * s);
        f.bone(head).at(neck[0], y + (1.25f - 0.55f * crouch) * s, neck[1]).rotY(yaw);
        float[] rump = turned(x, z, yaw, wiggle * 1.5f, -1.2f * s);
        f.bone(tail).at(rump[0], y + 1.0f * s * squash, rump[1]).rotY(yaw).rotZ(0.45 * sin(t * (0.3 + crouch * 0.6)));
    }

    @Override
    public Coach coach(int t, Actor me) {
        int k = pounce(t);
        if (locked[k] < 0 || t > locked[k] + flight + 2) return Coach.NONE.saying("Wait for her...");
        float[] to = spots[k];
        float clear = paw + 0.65f;
        if (me.distanceXZ(to[0], to[1]) >= clear) return Coach.NONE;
        float[] out = nearest(me, (x, z) -> Math.hypot(x - to[0], z - to[1]) >= clear + 0.15f
                && Math.hypot(x, z) <= yard() - 0.3f, 10);
        return out == null ? Coach.NONE : Coach.run(out[0], out[1], "Off her landing spot!");
    }
}
