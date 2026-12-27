package com.blockforge.chaoscraft.modes.fluffy.attacks.scenery;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.fluffy.attacks.dodge.FluffyShapes;
import com.blockforge.chaoscraft.modes.fluffy.attacks.kit.FluffyYard;

/**
 * A starry bedtime field where sheep leap the fence to be counted. Hop the thud each one sends out, and
 * when a black sheep jumps, freeze: it is the one you must not wake.
 */
final class CountingSheep extends FluffyYard {
    private static final int FLOCK = 6;
    private static final int STILL = 16;

    private Bone fence, moon;
    private Bone[] sheep, stars;
    private int[] land;
    private boolean[] black;
    private float[][] spot, from;
    private int count, made;

    @Override
    protected float yard() {
        return 11;
    }

    @Override
    protected void make() {
        count = Math.round(stage.option("sheep"));
        int nth = Math.round(stage.option("black-every"));
        int every = Math.max(22, beat(stage.option("every")));
        land = new int[count];
        black = new boolean[count];
        spot = new float[count][];
        from = new float[count][];
        for (int i = 0; i < count; i++) black[i] = i % nth == nth - 1;
        land[0] = stage.warn() + 24;
        for (int i = 1; i < count; i++) {
            // Room round a black sheep, so nobody is still in the air when it lands
            int gap = black[i] || black[i - 1] ? Math.max(every, 34) : every;
            land[i] = land[i - 1] + gap;
        }
        for (int i = 0; i < count; i++) {
            if (!black[i]) continue;
            dangers.add(land[i], land[i] + STILL, new Hit.Motion(0, 0, 13));
        }

        fence = bone();
        for (int i = -7; i <= 7; i++) {
            float x = i * 1.5f, z = 12.4f;
            FluffyShapes.add(fence, "stripped_oak_log", x, 0.8f, z, 0.25f, 1.6f, 0.25f);
            if (i < 7) {
                FluffyShapes.add(fence, "oak_planks", x + 0.75f, 0.6f, z, 1.5f, 0.2f, 0.12f);
                FluffyShapes.add(fence, "oak_planks", x + 0.75f, 1.25f, z, 1.5f, 0.2f, 0.12f);
            }
        }
        moon = bone();
        FluffyShapes.ball(moon, "ochre_froglight", 0, 0, 0, 1.8f);
        FluffyShapes.ball(moon, "black_concrete", 0.9f, 0.5f, -0.5f, 1.5f);
        stars = new Bone[8];
        for (int i = 0; i < stars.length; i++) {
            stars[i] = bone();
            stars[i].add(FluffyShapes.box("sea_lantern", 0, 0, 0, 0.5f, 0.12f, 0.12f));
            stars[i].add(FluffyShapes.box("sea_lantern", 0, 0, 0, 0.12f, 0.5f, 0.12f));
        }
        sheep = new Bone[FLOCK];
        for (int i = 0; i < FLOCK; i++) {
            Bone b = bone();
            sheep[i] = b;
            // The black sheep, built of wool, facing +z
            FluffyShapes.ball(b, "black_wool", 0, 0.95f, -0.15f, 0.72f);
            FluffyShapes.add(b, "black_wool", 0, 0.95f, 0.1f, 1.1f, 1.0f, 1.2f);
            FluffyShapes.ball(b, "black_concrete", 0, 1.45f, 0.82f, 0.38f);
            for (int side = -1; side <= 1; side += 2) {
                FluffyShapes.add(b, "white_concrete", side * 0.16f, 1.52f, 1.2f, 0.12f, 0.14f, 0.06f);
                FluffyShapes.add(b, "gray_wool", side * 0.46f, 1.6f, 0.75f, 0.32f, 0.12f, 0.2f);
                for (int leg = -1; leg <= 1; leg += 2) {
                    FluffyShapes.add(b, "black_concrete", side * 0.34f, 0.25f, leg * 0.4f, 0.18f, 0.5f, 0.18f);
                }
            }
        }
    }

    @Override
    public int duration() {
        return land[count - 1] + 40;
    }

    /** Picks where one comes down: a few steps from a player, so its thud has to cross them. */
    private void aimSheep(int i) {
        Actor who = stage.actors.get(i % stage.actors.size());
        float[] you = aim(who, 0.5f);
        float x = 0, z = 0;
        for (int tries = 0; tries < 30; tries++) {
            double a = stage.random.nextDouble() * Math.PI * 2;
            float far = 2.3f + stage.random.nextFloat() * 1.5f;
            x = you[0] + sin(a) * far;
            z = you[1] + cos(a) * far;
            if (Math.hypot(x, z) < yard() - 1) break;
        }
        spot[i] = new float[]{x, z};
        from[i] = new float[]{x * 0.5f + (stage.random.nextFloat() - 0.5f) * 8, 14};
        if (black[i]) return;
        float cx = x, cz = z;
        int at = land[i];
        plan(at, at + 2, new Hit.Circle(cx, cz, 1.15f * size, 0, 2));
        plan(at, at + 19, k -> new Hit.Ring(cx, cz, 0.6f + (k - at) * 0.3f, 0.55f * size, 0, 0.55f));
    }

    @Override
    protected void play(int t, Frame f) {
        float rise = smooth(t / 18f);
        f.bone(fence).at(0, -2 * (1 - rise), 0);
        f.bone(moon).at(-9, 12 * rise, 14).scale(rise).rotZ(sin(t * 0.02) * 0.2);
        for (int i = 0; i < stars.length; i++) {
            f.bone(stars[i]).at((i - 3.5f) * 3.6f, 9 + (i * 5 % 4) * 1.3f, 14 - (i % 3))
                    .scale(rise * (0.7f + 0.3f * sin(t * 0.2 + i * 2))).rotZ(t * 0.05);
        }
        while (made < count && t >= land[made] - 26) aimSheep(made++);
        for (Bone bone : sheep) f.bone(bone).hide();

        for (int i = 0; i < made; i++) {
            int since = t - land[i];
            if (since < -26 || since > 20) continue;
            float go = clamp01((since + 26) / 26f);
            float x = lerp(from[i][0], spot[i][0], go), z = lerp(from[i][1], spot[i][1], go);
            float y = sin(go * Math.PI) * 4.5f;
            float yaw = (float) Math.atan2(spot[i][0] - from[i][0], spot[i][1] - from[i][1]);
            if (since > 2) {
                // Trots off the way it was going
                x += sin(yaw) * (since - 2) * 0.12f;
                z += cos(yaw) * (since - 2) * 0.12f;
            }
            if (black[i]) {
                f.bone(sheep[i % FLOCK]).at(x, y, z).rotY(yaw).scale(1.3f * size);
                if (since < 0 && t % 2 == 0) f.particle("SMOKE", x, y + 1, z, 4, 0.5f);
            } else {
                f.prop("sheep" + i, "mob:sheep", x, y, z, yaw, 1.4f * size);
                if (since < 0 && t % 4 == 0) f.warn(new Hit.Circle(spot[i][0], spot[i][1], 1.15f * size, 0, 2), 0xFFFFFF);
            }
            if (since == -26) {
                if (black[i]) {
                    f.notice("Black sheep! Freeze!", 0xC060FF);
                    f.sound("block.note_block.bass", 0, 2, 0, 4f, 0.5f);
                } else {
                    f.sound("entity.sheep.ambient", x, 1, z, 3f, 1.0f + (i % 5) * 0.1f);
                }
            }
            if (since == 0) {
                if (black[i]) {
                    f.sound("block.bell.resonate", 0, 2, 0, 3f, 0.6f);
                    f.particle("WITCH", spot[i][0], 0.5f, spot[i][1], 30, 1.2f);
                } else {
                    f.sound("block.wool.place", spot[i][0], 0, spot[i][1], 4f, 0.6f);
                    f.sound("block.note_block.chime", 0, 3, 0, 2f, 0.6f + (i % 8) * 0.17f);
                    f.particle("POOF", spot[i][0], 0.3f, spot[i][1], 16, 0.8f);
                }
            }
            if (black[i] && since >= 0 && since < STILL && t % 4 == 0) {
                for (int k = 0; k < 24; k++) {
                    double a = Math.PI * 2 * k / 24;
                    f.dust(0xA040FF, sin(a) * 6, 0.2f, cos(a) * 6, 1, 0, 1.4f);
                }
            }
        }
        for (Hit hit : dangers.at(t)) {
            if (!(hit instanceof Hit.Ring ring)) continue;
            int dots = Math.min(30, 8 + (int) (ring.radius() * 4));
            for (int i = 0; i < dots; i++) {
                double a = Math.PI * 2 * i / dots;
                f.dust(0xF4F4FF, ring.x() + sin(a) * ring.radius(), 0.2f, ring.z() + cos(a) * ring.radius(), 1, 0,
                        1.5f);
            }
        }
        if (t % 8 == 0) f.particle("END_ROD", 0, 7, 0, 6, 7);
    }
}
