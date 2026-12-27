package com.blockforge.chaoscraft.modes.fluffy.attacks.unique;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.fluffy.attacks.dodge.FluffyShapes;
import com.blockforge.chaoscraft.modes.fluffy.attacks.kit.FluffyJob;

/**
 * A ring of identical puppies, all bouncing. Only one really has the hiccups: it is the one that jumps
 * on the very beat of the "hic". The others only copy it, a moment late.
 */
final class WhosHiccuping extends FluffyJob {
    private Bone[] pups;
    private Bone treat;
    private int[] hopAt;
    private int count, rounds, found, real, every, next, hics, hiddenUntil, wrongAt = -100, landAt = -100, given;
    private float turn, treatX, treatZ;
    private int struck = -1;
    private Actor striker;

    @Override
    protected void make() {
        size = stage.size();
        count = Math.round(stage.option("pups"));
        rounds = Math.round(stage.option("rounds"));
        every = Math.max(32, beat(stage.option("hic-every")));
        next = stage.warn() - 2;
        turn = stage.random.nextFloat() * 6.28f;
        real = stage.random.nextInt(count);
        hopAt = new int[count];
        java.util.Arrays.fill(hopAt, -100);
        pups = new Bone[count];
        for (int i = 0; i < count; i++) {
            Bone b = pups[i] = bone();
            FluffyShapes.ball(b, "white_wool", 0, 0.7f, -0.2f, 0.7f);
            FluffyShapes.dogHead(b, 1.65f, 0.55f, "white_wool", "brown_wool");
            for (int side = -1; side <= 1; side += 2) {
                FluffyShapes.ball(b, "brown_wool", side * 0.4f, 0.2f, 0.35f, 0.22f);
            }
            FluffyShapes.ball(b, "brown_wool", 0, 0.95f, -0.95f, 0.18f);
        }
        treat = bone();
        FluffyShapes.add(treat, "bone_block", 0, 0, 0, 0.4f, 0.4f, 1.8f);
        for (int end = -1; end <= 1; end += 2) {
            for (int side = -1; side <= 1; side += 2) {
                FluffyShapes.ball(treat, "bone_block", side * 0.25f, 0, end * 0.95f, 0.32f);
            }
        }
    }

    @Override
    protected float yardRadius() {
        return 10;
    }

    @Override
    protected int window() {
        return Math.round((rounds * 120 + 130) * stage.speed());
    }

    @Override
    protected String task() {
        return "Punch the puppy that hops ON the hic";
    }

    private float[] pup(int i) {
        return around(i, count, 6, turn);
    }

    @Override
    public void onStrike(String id, Actor by) {
        struck = Integer.parseInt(id.substring(3));
        striker = by;
    }

    @Override
    protected void work(int t, Frame f) {
        if (struck < 0) return;
        int i = struck;
        struck = -1;
        if (t < hiddenUntil || found >= rounds) return;
        float[] at = pup(i);
        if (i == real) {
            found++;
            hiddenUntil = t + 24;
            turn += 1 + stage.random.nextFloat() * 4;
            real = stage.random.nextInt(count);
            stage.release(striker);
            f.sound("entity.wolf.pant", at[0], 1, at[1], 3f, 1.6f);
            f.sound("entity.player.levelup", at[0], 1, at[1], 2f, 1.6f);
            f.particle("HEART", at[0], 2, at[1], 10, 0.8f);
            f.notice(found + " / " + rounds + " found", 0x7CFF6B);
        } else if (t - wrongAt > 14) {
            wrongAt = t;
            // Never more than two from this, so it cannot set anyone off by itself
            if (given++ < 2) Hics.give(f, striker);
            dangers.add(t + 1, t + 3, new Hit.Circle(at[0], at[1], 3.6f, 0, 3));
            f.sound("entity.wolf.whine", at[0], 1, at[1], 3f, 1.4f);
            f.particle("EXPLOSION", at[0], 1, at[1], 4, 1f);
            f.notice("Just copying! Now you've caught it", 0xFF5555);
        }
    }

    @Override
    protected boolean done() {
        return found >= rounds;
    }

    @Override
    protected void pose(int t, Frame f) {
        float rise = smooth(t / 16f);
        if (!succeeded() && t >= next && t < deadline() - 20) {
            next = t + every;
            hics++;
            Hics.hic(f, 0, 3, 0);
            for (int i = 0; i < count; i++) {
                hopAt[i] = i == real ? t : t + 9 + stage.random.nextInt(Math.max(1, every - 20));
            }
            float[] spot = aim(stage.target, 0.6f);
            treatX = spot[0];
            treatZ = spot[1];
            landAt = t + Math.max(18, beat(28));
            dangers.add(landAt, landAt + 3, new Hit.Circle(treatX, treatZ, 1.4f * size, 0, 3));
        }
        for (int i = 0; i < count; i++) {
            float[] at = pup(i);
            float y = Hics.hop(t - hopAt[i], 9) * 1.3f;
            float yaw = (float) Math.atan2(-at[0], -at[1]);
            float scale = t < hiddenUntil ? Math.max(0.01f, Math.abs(hiddenUntil - t - 12) / 12f) : rise;
            f.bone(pups[i]).at(at[0], y, at[1]).rotY(yaw).scale(scale * 1.15f);
            if (!succeeded() && t >= stage.warn() && t >= hiddenUntil) {
                f.target("pup" + i, at[0], 1.3f + y, at[1], 0.7f);
            }
            if (t == hopAt[i] + 9) f.particle("POOF", at[0], 0.2f, at[1], 3, 0.3f);
        }
        int left = landAt - t;
        Frame.State bone = f.bone(treat);
        if (left < -6 || left > beat(30) || succeeded()) bone.hide();
        else {
            bone.at(treatX, Math.max(0.3f, left * 0.45f), treatZ).rotY(t * 0.4).rotZ(left * 0.2).scale(size);
            if (left == 0) {
                f.sound("block.bone_block.break", treatX, 0, treatZ, 3f, 0.8f);
                f.particle("CRIT", treatX, 0.4f, treatZ, 20, 0.8f);
            }
        }
    }

    @Override
    protected Coach job(int t, Actor me) {
        if (hics == 0 || t < hiddenUntil) return Coach.NONE;
        float[] at = pup(real);
        float back = 1 - 2.2f / 6;
        Coach go = Coach.run(at[0] * back, at[1] * back, "That one hops on the beat").lookingAt(at[0], at[1]);
        return me.distanceXZ(at[0], at[1]) <= 3.6f ? go.striking("pup" + real) : go;
    }
}
