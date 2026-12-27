package com.blockforge.chaoscraft.modes.fluffy.attacks.unique;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.fluffy.attacks.dodge.FluffyShapes;
import com.blockforge.chaoscraft.modes.fluffy.attacks.kit.FluffyJob;

/**
 * A baby chick the size of a shed has hiccups, and every "hic" throws it at wherever you are standing.
 * A good fright will cure it: be on a whoopee cushion when it goes, and step off before it comes down.
 */
final class HiccupChick extends FluffyJob {
    private static final int CUSHIONS = 4;

    private Bone chick, wings;
    private final Bone[] cushions = new Bone[CUSHIONS];
    private final float[][] at = new float[CUSHIONS][];
    private int scares, got, cycle, next, leftAt = -100, landAt = -100, flatAt = -100, flat = -1;
    private float fromX, fromZ = 7.5f, toX, toZ = 7.5f, turn;

    @Override
    protected void make() {
        size = stage.size();
        scares = Math.round(stage.option("scares"));
        cycle = Math.max(52, beat(stage.option("hop-every")));
        next = stage.warn() + beat(36);
        turn = stage.random.nextFloat() * 6.28f;
        for (int i = 0; i < CUSHIONS; i++) {
            at[i] = around(i, CUSHIONS, 5, turn);
            cushions[i] = bone();
            FluffyShapes.disc(cushions[i], "pink_concrete", 0, 0.14f, 0, 1.1f, 0.26f);
            FluffyShapes.disc(cushions[i], "magenta_concrete", 0, 0.3f, 0, 0.7f, 0.1f);
            FluffyShapes.add(cushions[i], "pink_concrete", 0, 0.14f, 1.4f, 0.4f, 0.16f, 0.9f);
        }
        chick = bone();
        FluffyShapes.ball(chick, "yellow_wool", 0, 1.8f, -0.2f, 1.6f);
        FluffyShapes.ball(chick, "yellow_wool", 0, 3.7f, 0.3f, 1.05f);
        FluffyShapes.add(chick, "orange_concrete", 0, 3.55f, 1.4f, 0.6f, 0.3f, 0.55f);
        FluffyShapes.add(chick, "yellow_wool", 0, 4.9f, 0.2f, 0.2f, 0.6f, 0.2f);
        for (int side = -1; side <= 1; side += 2) {
            FluffyShapes.add(chick, "black_concrete", side * 0.45f, 3.95f, 1.24f, 0.26f, 0.34f, 0.14f);
            FluffyShapes.add(chick, "white_concrete", side * 0.40f, 4.05f, 1.33f, 0.09f, 0.11f, 0.05f);
            FluffyShapes.add(chick, "orange_concrete", side * 0.7f, 0.1f, 0.4f, 0.7f, 0.2f, 1.1f);
        }
        wings = bone();
        for (int side = -1; side <= 1; side += 2) {
            wings.add(FluffyShapes.box("yellow_concrete", side * 1.75f, 0, 0, 0.35f, 1.2f, 1.5f).rotZ(side * 0.4));
        }
    }

    @Override
    protected float yardRadius() {
        return 10;
    }

    @Override
    protected int window() {
        return Math.round(scares * stage.option("hop-every") * 1.3f + 200);
    }

    @Override
    protected String task() {
        return "Make it land on a whoopee cushion";
    }

    @Override
    protected boolean done() {
        return got >= scares;
    }

    @Override
    protected void work(int t, Frame f) {
        if (t != landAt) return;
        for (int i = 0; i < CUSHIONS; i++) {
            if (Math.hypot(toX - at[i][0], toZ - at[i][1]) > 1.7f) continue;
            got++;
            flat = i;
            flatAt = t;
            Hics.cure(stage);
            f.sound("entity.puffer_fish.blow_out", toX, 0, toZ, 4f, 0.5f);
            f.sound("entity.chicken.hurt", toX, 2, toZ, 3f, 1.6f);
            f.particle("POOF", toX, 0.5f, toZ, 40, 2f);
            f.notice("PFFFT! What a fright " + got + " / " + scares, 0x7CFF6B);
            break;
        }
    }

    @Override
    protected void pose(int t, Frame f) {
        if (!succeeded() && t >= next && t < deadline() - 20) {
            fromX = toX;
            fromZ = toZ;
            float[] spot = aim(stage.target, 1);
            toX = spot[0];
            toZ = spot[1];
            leftAt = t;
            landAt = t + Math.max(18, beat(28));
            next = t + cycle;
            Hics.hic(f, fromX, 4, fromZ);
            f.sound("entity.chicken.ambient", fromX, 3, fromZ, 3f, 0.7f);
            dangers.add(landAt, landAt + 3, new Hit.Circle(toX, toZ, 1.9f * size, 0, 3));
            int start = landAt + 3;
            float x = toX, z = toZ, edge = 1.9f * size, grow = Hics.ripple(0.28f, stage.speed());
            dangers.add(start, start + (int) (6 / grow),
                    tick -> new Hit.Ring(x, z, edge + (tick - start) * grow, 0.6f, 0, 0.7f));
        }
        float u = leftAt < 0 ? 1 : clamp01((t - leftAt) / (float) Math.max(1, landAt - leftAt));
        float x = lerp(fromX, toX, u), z = lerp(fromZ, toZ, u), y = sin(Math.PI * u) * 5;
        float rise = smooth(t / 16f);
        float yaw = (float) Math.atan2(stage.target.pos.x - x, stage.target.pos.z - z);
        if (succeeded()) y = Math.abs(sin((t - succeededAt()) * 0.3)) * 0.6f;
        float breathe = 1 + (next - t < 12 && next > t ? (12 - (next - t)) * 0.012f : 0);
        f.bone(chick).at(x, y - 6 * (1 - rise), z).rotY(yaw).scale(size * breathe * 0.95f);
        f.bone(wings).at(x, y + 2.0f * size - 6 * (1 - rise), z).rotY(yaw)
                .scale(size * (u < 1 ? 1 + sin(t * 1.4) * 0.25f : 1));
        if (t == landAt) {
            f.sound("entity.generic.big_fall", toX, 0, toZ, 3f, 0.7f);
            f.particle("CLOUD", toX, 0.3f, toZ, 30, 1.6f);
        }
        for (int i = 0; i < CUSHIONS; i++) {
            float squash = flat == i && t - flatAt < 20 ? 0.15f : rise;
            f.bone(cushions[i]).at(at[i][0], 0, at[i][1]).rotY(i * 1.6f).scale(1, squash, 1);
        }
        if (t % 2 == 0) {
            for (Hit hit : hazards(t)) {
                if (!(hit instanceof Hit.Ring wave)) continue;
                for (int i = 0; i < 26; i++) {
                    double a = Math.PI * 2 * i / 26;
                    f.dust(0xFFE23F, wave.x() + sin(a) * wave.radius(), 0.25f, wave.z() + cos(a) * wave.radius(), 1, 0, 1.6f);
                }
            }
        }
    }

    @Override
    protected Coach job(int t, Actor me) {
        if (t <= landAt) return Coach.NONE;
        int best = -1;
        for (int i = 0; i < CUSHIONS; i++) {
            // Not one the chick is sitting on
            if (Math.hypot(toX - at[i][0], toZ - at[i][1]) < 2) continue;
            if (best < 0 || me.distanceXZ(at[i][0], at[i][1]) < me.distanceXZ(at[best][0], at[best][1])) best = i;
        }
        return best < 0 ? Coach.NONE : Coach.run(at[best][0], at[best][1], "Sit on a cushion and wait");
    }
}
