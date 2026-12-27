package com.blockforge.chaoscraft.modes.bluemoon.attacks.reflex;

import com.blockforge.chaoscraft.api.rig.*;

import static com.blockforge.chaoscraft.modes.bluemoon.attacks.display.MoonKit.*;

/**
 * Something with a fin of blue ice swims under the floor. It circles, then comes straight at you: hop it
 * as it reaches your feet. Sometimes it swings wide first and comes in from the side.
 */
final class IceFin extends Snap {
    private static final float ROUND = 7, COMMIT = 4.5f;
    private static final int SWERVE = 12;

    private Bone floor, fin, body, tail;
    private int charges, circle, cycle;
    private float v, radius, way;
    private boolean[] feints;

    private float x, z, face;
    private int charge = -1, swerved, phase, lockedAt;
    private float cx, cz, dx, dz, angle;

    @Override
    protected void build() {
        charges = Math.round(stage.option("charges"));
        circle = beat(stage.option("circle-ticks"), 12);
        radius = 0.5f + 0.1f * stage.size();
        v = clamp(0.34f * stage.speed(), Math.max(0.3f, (radius + 0.3f) / 2.6f), 0.5f);
        cycle = circle + SWERVE + Math.round(18 / v) + 4;
        way = stage.random.nextBoolean() ? 1 : -1;
        angle = stage.random.nextFloat() * TAU;
        x = sin(angle) * ROUND;
        z = cos(angle) * ROUND;
        float chance = stage.option("feint-chance");
        feints = new boolean[charges];
        for (int i = 0; i < charges; i++) feints[i] = stage.random.nextFloat() < chance;

        floor = bone();
        for (int k = 0; k < 4; k++) floor.add(box("light_blue_stained_glass", 0, 0.01f + k * 0.002f, 0, 9, 0.02f, 9).rotY(PI * k / 8));
        float s = stage.size();
        fin = bone();
        fin.add(box("blue_ice", 0, 0.14f, 0.05f, 0.24f * s, 0.28f, 0.95f * s));
        fin.add(box("packed_ice", 0, 0.36f, -0.12f, 0.18f * s, 0.24f, 0.6f * s).rotX(-0.35));
        fin.add(box("packed_ice", 0, 0.55f, -0.34f, 0.12f * s, 0.2f, 0.32f * s).rotX(-0.6));
        body = bone();
        body.add(box("black_stained_glass", 0, 0.05f, 0, 0.9f * s, 0.04f, 2.2f * s));
        body.add(box("blue_stained_glass", 0, 0.06f, 0.2f, 0.55f * s, 0.04f, 1.2f * s));
        for (int side = -1; side <= 1; side += 2) {
            body.add(box("black_stained_glass", side * 0.7f * s, 0.05f, 0.35f, 0.7f * s, 0.03f, 0.35f).rotY(side * 0.5));
            body.add(box("sea_lantern", side * 0.2f * s, 0.09f, 1.0f * s, 0.12f, 0.05f, 0.18f));
        }
        tail = bone();
        tail.add(box("black_stained_glass", 0, 0.05f, -0.4f, 0.35f * s, 0.04f, 0.9f));
        tail.add(box("blue_ice", 0, 0.2f, -0.85f, 0.1f, 0.4f, 0.45f).rotX(-0.5));
        rail(fence(0));
    }

    @Override
    public Fence fence(int t) {
        return Fence.circle(0, 0, 4.5f);
    }

    @Override
    public int duration() {
        return stage.warn() + charges * cycle + 10;
    }

    @Override
    protected void play(int t, Frame f) {
        int i = t < stage.warn() ? -1 : (t - stage.warn()) / cycle;
        int in = t < stage.warn() ? t : (t - stage.warn()) % cycle;
        float ox = x, oz = z;
        if (i >= 0 && i < charges && i != charge) {
            charge = i;
            phase = 0;
            swerved = 0;
            angle = heading(x - tx(), z - tz());
        }
        if (i < 0 || i >= charges || (phase == 0 && in < circle)) {
            // Cruising round you
            angle += way * 0.07f;
            float wantX = tx() + sin(angle) * ROUND, wantZ = tz() + cos(angle) * ROUND;
            step(wantX, wantZ, 0.8f);
        } else if (phase == 0) {
            float gap = far(x, z, tx(), tz());
            if (gap <= COMMIT + 0.1f && feints[charge] && swerved == 0) {
                phase = 1;
                swerved = t;
                f.sound("entity.dolphin.splash", x, 0.2f, z, 2.5f, 0.6f);
            } else if (gap <= COMMIT + 0.1f) {
                lock(t, f);
            } else {
                step(tx(), tz(), v + 0.2f);
                if (far(x, z, tx(), tz()) < COMMIT) {
                    float back = heading(x - tx(), z - tz());
                    x = tx() + sin(back) * COMMIT;
                    z = tz() + cos(back) * COMMIT;
                }
            }
        } else if (phase == 1) {
            // Veers off and comes round to the side before going in
            float a = heading(x - tx(), z - tz()) + way * 0.13f;
            x = tx() + sin(a) * COMMIT;
            z = tz() + cos(a) * COMMIT;
            if (t - swerved >= SWERVE) lock(t, f);
        } else {
            float along = v * (t - lockedAt);
            x = cx + dx * along;
            z = cz + dz * along;
        }
        if (far(x, z, ox, oz) > 0.02f) face = heading(x - ox, z - oz);

        if (phase < 2 && t >= stage.warn() && i < charges) {
            blow(t + 1, t, 1, new Hit.Circle(x, z, radius, 0, 0.55f));
        }
        on(f, floor).at(0, 0, 0);
        float up = smooth(t / 14f);
        on(f, fin).at(x, -0.7f * (1 - up), z).rotY(face);
        on(f, body).at(x, 0, z).rotY(face).scale(up);
        on(f, tail).at(x - sin(face) * 1.2f * stage.size(), 0, z - cos(face) * 1.2f * stage.size())
                .rotY(face + sin(t * 0.7) * 0.5f);
        if (t % 2 == 0) {
            f.particle("SNOWFLAKE", x, 0.15f, z, 5, 0.3f);
            f.dust(FROST, x - sin(face) * 1.8f, 0.12f, z - cos(face) * 1.8f, 4, 0.25f, 1.3f);
        }
        if (t % 9 == 0) f.sound("block.snow.break", x, 0.2f, z, 1.4f, 0.5f);
    }

    private void step(float wantX, float wantZ, float most) {
        float gap = far(x, z, wantX, wantZ);
        float move = gap < 0.001f ? 0 : Math.min(most, gap) / gap;
        x += (wantX - x) * move;
        z += (wantZ - z) * move;
    }

    private void lock(int t, Frame f) {
        phase = 2;
        lockedAt = t;
        cx = x;
        cz = z;
        // Where you are heading, a little ahead
        float ax = tx() + stage.target.velocity.x * 6, az = tz() + stage.target.velocity.z * 6;
        // Never aimed past the edge of the yard
        float out = (float) Math.hypot(ax, az);
        if (out > 4.5f) {
            ax *= 4.5f / out;
            az *= 4.5f / out;
        }
        float gap = Math.max(0.1f, far(x, z, ax, az));
        dx = (ax - x) / gap;
        dz = (az - z) / gap;
        sweep(t, t, Math.round(9 / v), new Hit.Lane(cx, cz, cx + dx * 8, cz + dz * 8, radius * 2, 0, 0.55f),
                at -> new Hit.Circle(cx + dx * v * (at - lockedAt), cz + dz * v * (at - lockedAt), radius, 0, 0.55f));
        f.sound("entity.elder_guardian.curse", x, 0.5f, z, 0.8f, 1.8f);
    }
}
