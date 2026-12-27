package com.blockforge.chaoscraft.modes.devilsdream.attacks.reflex;

import com.blockforge.chaoscraft.api.rig.*;

import static com.blockforge.chaoscraft.modes.devilsdream.attacks.display.Toys.*;

/**
 * A grinning thighbone boomerang, thrown by a jester imp. It curves out through where you stand at one
 * height and comes back from behind at the other: duck the yellow path, jump the blue one.
 */
final class BoneBoomerang extends ReflexHunt {
    private Bone jester, arm, bone;
    private boolean[] highOut;
    private float[] angle, side;
    private int throwsCount, tell, leg, cycle, first;
    private float tx, tz, ax, az, cx, cz, bx, bz;

    @Override
    protected void build() {
        throwsCount = count("throws");
        tell = span(stage.option("tell-ticks"), 14);
        float speed = Math.max(0.5f, stage.option("flight-speed") * pace());
        leg = Math.max(18, Math.round(15 / speed));
        cycle = tell + leg * 2 + 8;
        first = Math.max(2, stage.warn() - tell);
        highOut = new boolean[throwsCount];
        angle = new float[throwsCount];
        side = new float[throwsCount];
        int flip = stage.random.nextInt(2);
        for (int i = 0; i < throwsCount; i++) {
            highOut[i] = i < 2 ? (i + flip) % 2 == 0 : stage.random.nextBoolean();
            angle[i] = roll(0, TAU);
            side[i] = stage.random.nextBoolean() ? 3 : -3;
        }

        jester = bone();
        for (int s = -1; s <= 1; s += 2) {
            box(jester, "black_concrete", s * 0.35f, 0.55f, 0, 0.35f, 1.1f, 0.35f);
            box(jester, s < 0 ? "red_concrete" : "purple_wool", s * 0.3f, 1.75f, 0, 0.6f, 1.3f, 0.6f);
            beam(jester, s < 0 ? "purple_wool" : "red_concrete", s * 0.3f, 3.15f, 0, s * 1.1f, 3.85f, 0, 0.28f);
            orb(jester, "gold_block", s * 1.15f, 3.9f, 0, 0.18f);
            box(jester, "shroomlight", s * 0.2f, 2.95f, 0.42f, 0.18f, 0.14f, 0.05f);
        }
        box(jester, "bone_block", 0, 2.85f, 0, 0.85f, 0.85f, 0.8f);
        box(jester, "red_concrete", 0, 2.62f, 0.42f, 0.55f, 0.1f, 0.04f);
        beam(jester, "black_concrete", -0.6f, 2.2f, 0, -1.2f, 1.4f, 0, 0.25f);
        arm = bone();
        beam(arm, "black_concrete", 0, 0, 0, 0.3f, 1.3f, 0, 0.25f);
        box(arm, "bone_block", 0.32f, 1.4f, 0, 0.35f, 0.35f, 0.35f);

        bone = bone();
        float s = big();
        beam(bone, "bone_block", 0, 0, 0, 1.25f * s, 0, 0, 0.3f);
        beam(bone, "bone_block", 0, 0, 0, 0, 0, 1.25f * s, 0.3f);
        for (float[] end : new float[][]{{1.3f, 0}, {0, 1.3f}}) {
            box(bone, "smooth_quartz", end[0] * s, 0, end[1] * s, 0.5f, 0.4f, 0.5f);
        }
        box(bone, "red_concrete", 0.1f, 0, 0.1f, 0.45f, 0.36f, 0.45f);
        hold(Fence.circle(0, 0, 9.5f));
    }

    @Override
    public int duration() {
        return first + throwsCount * cycle + 16;
    }

    private static float bend(float a, float control, float b, float u) {
        return (1 - u) * (1 - u) * a + 2 * (1 - u) * u * control + u * u * b;
    }

    /** Books a leg of the flight: from (x1, z1), bent toward the control, to (x2, z2). */
    private void fly(int start, float x1, float z1, float x2, float z2, float kx, float kz, boolean high) {
        float low = high ? NECK : -1, top = high ? 2.6f : ANKLE;
        float fromX = x1, fromZ = z1;
        for (int k = 1; k <= leg; k++) {
            float u = k / (float) leg;
            float x = bend(x1, kx, x2, u), z = bend(z1, kz, z2, u);
            threats.addUnmarked(new Hit.Lane(fromX, fromZ, x, z, 1.8f * big(), low, top), start + k, 1);
            fromX = x;
            fromZ = z;
        }
    }

    private void path(int t, Frame f, float x1, float z1, float x2, float z2, float kx, float kz, boolean high) {
        if (t % 4 != 0) return;
        float fromX = x1, fromZ = z1;
        for (int k = 1; k <= 7; k++) {
            float u = k / 7f;
            float x = bend(x1, kx, x2, u), z = bend(z1, kz, z2, u);
            f.warn(new Hit.Lane(fromX, fromZ, x, z, 1.8f * big(), 0, 3), high ? 0xFFE030 : 0x30C0FF);
            fromX = x;
            fromZ = z;
        }
    }

    @Override
    protected void step(int t, Frame f) {
        int i = Math.max(0, Math.min(throwsCount - 1, (t - first) / cycle));
        int into = t - first - i * cycle;
        Actor prey = victim(i);
        if (into <= tell) {
            float[] spot = polar(angle[i], 8);
            float ease = clamp01(0.15f + Math.max(0, into) / 10f);
            tx = lerp(tx, prey.pos.x + spot[0], ease);
            tz = lerp(tz, prey.pos.z + spot[1], ease);
        }
        if (into == tell) {
            float[] aim = ahead(prey, leg / 2, 8.5f);
            float dx = aim[0] - tx, dz = aim[1] - tz;
            float far = Math.max(0.1f, (float) Math.hypot(dx, dz));
            ax = aim[0] + dx / far * 5 + dz / far * side[i];
            az = aim[1] + dz / far * 5 - dx / far * side[i];
            cx = 2 * aim[0] - (tx + ax) / 2;
            cz = 2 * aim[1] - (tz + az) / 2;
            fly(t, tx, tz, ax, az, cx, cz, highOut[i]);
            f.sound("item.trident.throw", tx, 3, tz, 4, 0.7f);
            f.sound("entity.witch.celebrate", tx, 3, tz, 3, 1.4f);
        }
        if (into == tell + leg) {
            float[] aim = ahead(prey, leg / 2, 8.5f);
            bx = 2 * aim[0] - (ax + tx) / 2;
            bz = 2 * aim[1] - (az + tz) / 2;
            fly(t, ax, az, tx, tz, bx, bz, !highOut[i]);
            f.sound("item.trident.return", ax, 1, az, 5, 0.8f);
        }

        float rise = -5 * (1 - smooth(t / 14f));
        float facing = bearing(tx, tz, prey.pos.x, prey.pos.z);
        put(f, jester, tx, rise, tz).rotY(facing);
        float wind = into >= 0 && into < tell ? smooth(into / (tell - 4f)) * 1.3f : into < tell + 4 ? -0.9f : 0;
        put(f, arm, tx + cos(facing) * 0.6f, 2.2f + rise, tz - sin(facing) * 0.6f).rotY(facing).rotX(-wind);

        float x = tx, z = tz, y = 2.6f + rise;
        if (into >= 0 && into < tell) {
            y = highOut[i] ? 2.6f : 1.2f;
            x += cos(facing) * 1.1f;
            z -= sin(facing) * 1.1f;
            outline(t, f, new Hit.Circle(tx, tz, 0.8f, 0, 3), highOut[i] ? 0xFFE030 : 0x30C0FF);
            float[] aim = {prey.pos.x, prey.pos.z};
            float kx = 2 * aim[0] - (tx + aim[0]) / 2, kz = 2 * aim[1] - (tz + aim[1]) / 2;
            path(t, f, tx, tz, aim[0], aim[1], kx, kz, highOut[i]);
        } else if (into >= tell && into <= tell + leg * 2) {
            boolean back = into > tell + leg;
            float u = (into - tell - (back ? leg : 0)) / (float) leg;
            x = back ? bend(ax, bx, tx, u) : bend(tx, cx, ax, u);
            z = back ? bend(az, bz, tz, u) : bend(tz, cz, az, u);
            boolean high = back != highOut[i];
            y = high ? 1.95f : 0.35f;
            if (back) path(t, f, ax, az, tx, tz, bx, bz, high);
            else path(t, f, tx, tz, ax, az, cx, cz, high);
            f.dust(high ? 0xFFE030 : 0x30C0FF, x, y, z, 5, 0.3f, 1.3f);
            if (into % 4 == 0) f.sound("entity.breeze.shoot", x, y, z, 2, 1.7f);
        }
        put(f, bone, x, y, z).rotY(t * 0.9);
        if (t == 4) f.notice("Yellow: sneak under. Blue: jump. It comes back", 0xFFE080);
    }

    @Override
    public int immunityTicks() {
        return 14;
    }
}
