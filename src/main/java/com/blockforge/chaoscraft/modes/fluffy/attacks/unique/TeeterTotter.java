package com.blockforge.chaoscraft.modes.fluffy.attacks.unique;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.fluffy.attacks.dodge.FluffyShapes;
import com.blockforge.chaoscraft.modes.fluffy.attacks.kit.FluffyYard;

/**
 * The whole floor is a seesaw and a plush walrus with hiccups is bouncing on it. Whichever end it comes
 * down on gets squashed, so be on the other one; the marbles all roll downhill after it, so hop them.
 */
final class TeeterTotter extends FluffyYard {
    private static final int MARBLES = 4;
    private static final float LONG = 8;

    private Bone plank, pivot, walrus;
    private final Bone[] marbles = new Bone[MARBLES];
    private final float[][] rolling = new float[MARBLES][];
    private int bounces, every, done, side = 1, was = 1, landAt = -100, leftAt = -100, sent;

    @Override
    protected float yard() {
        return 10;
    }

    @Override
    public int duration() {
        return stage.warn() + Math.round(stage.option("bounces")) * gap() + 40;
    }

    private int gap() {
        return Math.max(44, beat(stage.option("hic-every")));
    }

    @Override
    protected void make() {
        bounces = Math.round(stage.option("bounces"));
        every = gap();
        side = was = stage.random.nextBoolean() ? 1 : -1;

        plank = bone();
        for (int i = -8; i < 8; i++) {
            FluffyShapes.add(plank, Math.floorMod(i, 2) == 0 ? "pink_concrete" : "light_blue_concrete", 0, 0,
                    i + 0.5f, 7, 0.25f, 1);
        }
        for (int end = -1; end <= 1; end += 2) {
            FluffyShapes.add(plank, "gold_block", 0, 0.7f, end * 7.4f, 4, 0.2f, 0.2f);
            for (int s = -1; s <= 1; s += 2) FluffyShapes.add(plank, "gold_block", s * 2, 0.35f, end * 7.4f, 0.2f, 0.7f, 0.2f);
        }
        pivot = bone();
        for (int s = -1; s <= 1; s += 2) {
            FluffyShapes.ball(pivot, "yellow_concrete", s * 4.2f, 0.6f, 0, 0.75f);
        }
        walrus = bone();
        FluffyShapes.ball(walrus, "brown_wool", 0, 1.3f, 0, 1.4f);
        FluffyShapes.ball(walrus, "brown_wool", 0, 2.8f, 0.4f, 0.95f);
        FluffyShapes.ball(walrus, "white_terracotta", 0, 2.55f, 1.15f, 0.55f);
        for (int s = -1; s <= 1; s += 2) {
            FluffyShapes.add(walrus, "quartz_block", s * 0.3f, 2.0f, 1.4f, 0.18f, 0.9f, 0.18f);
            FluffyShapes.add(walrus, "black_concrete", s * 0.34f, 3.1f, 1.22f, 0.18f, 0.22f, 0.1f);
            FluffyShapes.add(walrus, "brown_wool", s * 1.3f, 0.35f, 0.5f, 1.0f, 0.3f, 0.8f);
        }
        for (int i = 0; i < MARBLES; i++) {
            marbles[i] = bone();
            FluffyShapes.ball(marbles[i], i % 2 == 0 ? "red_stained_glass" : "lime_stained_glass", 0, 0, 0, 0.55f);
            FluffyShapes.add(marbles[i], "white_concrete", 0, 0, 0, 0.28f, 0.28f, 0.28f);
        }
    }

    @Override
    protected void play(int t, Frame f) {
        if (done < bounces && t >= stage.warn() - 8 && (t - stage.warn() + 8) % every == 0) {
            done++;
            was = side;
            // It comes down at whoever is fullest; from the dead middle, on the other end
            Actor prey = Hics.fullest(stage);
            if (done > 1) side = Math.abs(prey.pos.z) > 0.5f ? (prey.pos.z > 0 ? 1 : -1) : -side;
            leftAt = t;
            landAt = t + Math.max(26, beat(34));
            int down = side;
            Hics.hic(f, 0, 4, was * 6);
            // The whole of that end, from the middle to the fence
            plan(landAt, landAt + 4, new Hit.Rect(0, down * 5.5f, 11, 5.7f, 0, 0, 3));
            // The marbles go down after it, from the end left in the air
            // Quick and not too fat, or one jump could not clear them
            float pace = Math.max(0.26f, 0.3f * stage.speed());
            for (int i = 0; i < 2; i++) {
                float x = (stage.random.nextFloat() - 0.5f) * 8 + (i == 0 ? -2.5f : 2.5f);
                if (i == 0) x = stage.target.pos.x;
                // Far enough apart to hop one and then the other
                int from = landAt + 8 + i * Math.max(18, beat(22));
                float[] roll = {x, -down * LONG, down, from, pace};
                rolling[sent++ % MARBLES] = roll;
                plan(from, from + (int) (2 * LONG / pace),
                        tick -> new Hit.Circle(roll[0], roll[1] + roll[2] * (tick - roll[3]) * roll[4], wide(), 0, 0.7f));
            }
        }
        float rise = smooth(t / 16f);
        float fall = leftAt < 0 ? 1 : clamp01((t - leftAt) / (float) Math.max(1, landAt - leftAt));
        // The plank stays tipped to the end the walrus left, until it lands on the other
        float tip = fall >= 1 ? side : was;
        float slope = fall >= 1 && t - landAt < 6 ? lerp(was, side, (t - landAt) / 6f) : tip;
        if (fall < 1) slope = was;
        f.bone(plank).at(0, 0.45f - 2 * (1 - rise), 0).rotX(slope * 0.055);
        f.bone(pivot).at(0, -2 * (1 - rise), 0);
        float z = lerp(was * 6.5f, side * 6.5f, fall);
        float y = 0.5f + sin(Math.PI * fall) * (was == side ? 4 : 6);
        float squash = t >= landAt && t < landAt + 8 ? 0.75f : 1;
        f.bone(walrus).at(0, y - 4 * (1 - rise), z).rotY(side > 0 ? Math.PI : 0).rotX(sin(Math.PI * fall) * 0.4)
                .scale(size * (2 - squash) * 0.9f, size * squash * 0.9f, size * 0.9f);
        if (t == landAt) {
            f.sound("entity.generic.big_fall", 0, 0, side * 6, 4f, 0.5f);
            f.sound("block.wood.fall", 0, 0, side * 6, 4f, 0.6f);
            f.particle("CLOUD", 0, 0.6f, side * 5, 80, 4f);
        }
        if (t > landAt - 24 && t < landAt && t % 4 == 0) {
            for (int i = -6; i <= 6; i += 2) f.dust(0xFF3060, i, 0.9f, side * 2, 2, 0.2f, 1.6f);
        }
        for (int i = 0; i < MARBLES; i++) {
            float[] roll = rolling[i];
            Frame.State ball = f.bone(marbles[i]);
            if (roll == null || t < roll[3] - 12 || t > roll[3] + 2 * LONG / roll[4]) {
                ball.hide();
                continue;
            }
            float gone = Math.max(0, t - roll[3]) * roll[4];
            ball.at(roll[0], wide(), roll[1] + roll[2] * gone).rotX(roll[2] * gone * 1.6f).scale(wide() / 0.55f);
            if (t % 6 == 0 && gone > 0) f.sound("block.bamboo_wood.hit", roll[0], 0, roll[1] + roll[2] * gone, 1.5f, 1.4f);
        }
    }

    private float wide() {
        return 0.45f + 0.1f * size;
    }

    @Override
    public Coach coach(int t, Actor me) {
        Coach coach = rehearse(t, me);
        if (leftAt < 0) return coach;
        // Wait just the other side of the middle, ready to step back over
        float z = -side * 1.8f;
        boolean jump = false;
        for (float[] roll : rolling) {
            if (roll == null || me.air > 0.001f) continue;
            for (int k = 1; k <= 2; k++) {
                float gone = (t + k - roll[3]) * roll[4];
                jump |= t + k >= roll[3] && gone <= 2 * LONG
                        && me.distanceXZ(roll[0], roll[1] + roll[2] * gone) < wide() + Actor.RADIUS + 0.05f;
            }
        }
        // Straight up in the air: drifting along with a marble would keep you over it
        if (me.air > 0.001f) return new Coach(null, null, false, false, false, "Jump!");
        if (me.distanceXZ(me.pos.x, z) < 0.3f) {
            return jump ? Coach.jumpNow() : new Coach(null, null, false, false, false, "Stay near the middle");
        }
        Coach go = Coach.run(me.pos.x, z, "Get on the end it's leaving");
        return jump ? go.andJump() : coach.jump() ? go.andJump() : go;
    }
}
