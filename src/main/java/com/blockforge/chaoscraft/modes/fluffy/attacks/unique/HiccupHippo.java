package com.blockforge.chaoscraft.modes.fluffy.attacks.unique;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.fluffy.attacks.dodge.FluffyShapes;
import com.blockforge.chaoscraft.modes.fluffy.attacks.kit.FluffyJob;

/**
 * A plush hippo with the worst hiccups. Every "hic" flings it up to come down where you stood, and it
 * sits there dizzy for a moment: hop the wobble, boop its nose, and get clear before the next one.
 */
final class HiccupHippo extends FluffyJob {
    private Bone body, nose, stars;
    private int boops, cycle, next, leftAt = -100, landAt = -100, got, boopedAt = -100;
    private float fromX, fromZ = 7, toX, toZ = 7, yaw = (float) Math.PI;
    private boolean punched;

    @Override
    protected void make() {
        size = stage.size();
        boops = Math.round(stage.option("boops"));
        cycle = Math.max(46, beat(stage.option("hop-every")));
        next = stage.warn() - 4;
        fromX = toX = 0;

        body = bone();
        FluffyShapes.ball(body, "purple_wool", 0, 1.7f, -0.6f, 1.6f);
        FluffyShapes.add(body, "purple_wool", 0, 1.6f, 0.9f, 1.9f, 1.5f, 1.5f);
        FluffyShapes.ball(body, "magenta_wool", 0, 1.4f, -0.6f, 1.25f);
        for (int side = -1; side <= 1; side += 2) {
            for (int end = -1; end <= 1; end += 2) {
                FluffyShapes.add(body, "purple_wool", side * 1.05f, 0.45f, end * 0.9f - 0.3f, 0.75f, 0.9f, 0.75f);
            }
            FluffyShapes.ball(body, "pink_wool", side * 0.75f, 2.65f, 0.6f, 0.3f);
            FluffyShapes.add(body, "white_concrete", side * 0.45f, 2.2f, 1.67f, 0.4f, 0.4f, 0.1f);
            FluffyShapes.add(body, "black_concrete", side * 0.45f, 2.15f, 1.74f, 0.2f, 0.22f, 0.05f);
        }
        nose = bone();
        FluffyShapes.add(nose, "pink_concrete", 0, 0, 0, 1.7f, 0.9f, 0.8f);
        for (int side = -1; side <= 1; side += 2) {
            FluffyShapes.add(nose, "black_concrete", side * 0.45f, 0.18f, 0.42f, 0.24f, 0.28f, 0.08f);
            FluffyShapes.add(nose, "white_concrete", side * 0.35f, -0.55f, 0.3f, 0.28f, 0.3f, 0.2f);
        }
        stars = bone();
        for (int i = 0; i < 4; i++) {
            double a = Math.PI * 2 * i / 4;
            stars.add(FluffyShapes.box("gold_block", sin(a) * 1.3f, 0, cos(a) * 1.3f, 0.3f, 0.3f, 0.3f)
                    .rotY(Math.PI / 4).rotX(Math.PI / 4));
        }
    }

    @Override
    protected float yardRadius() {
        return 10;
    }

    @Override
    protected int window() {
        return Math.round(boops * stage.option("hop-every") + 180);
    }

    @Override
    protected String task() {
        return "Boop its nose between hiccups";
    }

    private boolean dizzy(int t) {
        return leftAt >= 0 && t >= landAt + 3 && t < next && boopedAt < leftAt;
    }

    @Override
    public void onStrike(String id, Actor by) {
        punched = true;
    }

    @Override
    protected void work(int t, Frame f) {
        if (!punched) return;
        punched = false;
        if (!dizzy(t)) return;
        got++;
        boopedAt = t;
        float[] at = noseAt();
        f.sound("block.note_block.cow_bell", at[0], 1, at[1], 3f, 0.8f + got * 0.15f);
        f.particle("HEART", at[0], 2, at[1], 6, 0.6f);
        f.notice("Boop " + got + " / " + boops, 0x7CFF6B);
        if (got >= boops) Hics.cure(stage);
    }

    @Override
    protected boolean done() {
        return got >= boops;
    }

    private float[] noseAt() {
        return new float[]{toX + sin(yaw) * 1.9f, toZ + cos(yaw) * 1.9f};
    }

    @Override
    protected void pose(int t, Frame f) {
        if (!succeeded() && t >= next && t < deadline() - 20) {
            fromX = toX;
            fromZ = toZ;
            float[] spot = aim(stage.target, 2.2f);
            toX = spot[0];
            toZ = spot[1];
            leftAt = t;
            landAt = t + beat(24);
            next = t + cycle;
            float far = (float) Math.hypot(toX, toZ);
            yaw = far > 1 ? (float) Math.atan2(-toX, -toZ) : stage.random.nextFloat() * 6.28f;
            Hics.hic(f, fromX, 3, fromZ);
            dangers.add(landAt, landAt + 3, new Hit.Circle(toX, toZ, 2.2f * size, 0, 3));
            int start = landAt + 2;
            float grow = Hics.ripple(0.28f, stage.speed());
            float x = toX, z = toZ, edge = 2.2f * size;
            dangers.add(start, start + (int) (7 / grow),
                    tick -> new Hit.Ring(x, z, edge + (tick - start) * grow, 0.6f, 0, 0.7f));
        }
        float u = leftAt < 0 ? 1 : clamp01((t - leftAt) / (float) Math.max(1, landAt - leftAt));
        float x = lerp(fromX, toX, u), z = lerp(fromZ, toZ, u);
        float y = sin(Math.PI * u) * 4.5f;
        float rise = smooth(t / 16f);
        float swell = size * rise * (1 - 0.3f * got / boops);
        float wobble = dizzy(t) ? sin(t * 0.35) * 0.08f : 0;
        f.bone(body).at(x, y, z).rotY(yaw).rotZ(wobble).scale(swell);
        f.bone(nose).at(x + sin(yaw) * 1.85f * swell, y + 1.35f * swell, z + cos(yaw) * 1.85f * swell)
                .rotY(yaw).rotZ(wobble).scale(swell);
        Frame.State ring = f.bone(stars).at(x, y + 3.6f * swell, z).rotY(t * 0.2).scale(swell);
        if (!dizzy(t)) ring.hide();
        else {
            float[] at = noseAt();
            f.target("nose", at[0], 1.3f, at[1], 0.9f);
            if (t % 4 == 0) f.dust(0x7CFF6B, at[0], 2.3f, at[1], 3, 0.2f, 1.4f);
        }
        if (t == landAt) {
            f.sound("entity.generic.big_fall", toX, 0, toZ, 3f, 0.6f);
            f.sound("block.slime_block.fall", toX, 0, toZ, 3f, 0.7f);
            f.particle("CLOUD", toX, 0.3f, toZ, 40, 1.8f);
        }
        if (t % 2 == 0) {
            for (Hit hit : hazards(t)) {
                if (!(hit instanceof Hit.Ring wave)) continue;
                for (int i = 0; i < 24; i++) {
                    double a = Math.PI * 2 * i / 24;
                    f.dust(0xC77DFF, wave.x() + sin(a) * wave.radius(), 0.25f, wave.z() + cos(a) * wave.radius(), 1, 0, 1.6f);
                }
            }
        }
    }

    @Override
    protected Coach job(int t, Actor me) {
        if (!dizzy(t)) return Coach.NONE;
        float[] at = noseAt();
        Coach go = Coach.run(at[0] + sin(yaw) * 1.6f, at[1] + cos(yaw) * 1.6f, "Boop it!").lookingAt(at[0], at[1]);
        return me.distanceXZ(at[0], at[1]) <= 3.6f ? go.striking("nose") : go;
    }
}
