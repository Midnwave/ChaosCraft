package com.blockforge.chaoscraft.modes.fluffy.attacks.reflex;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.fluffy.attacks.dodge.FluffyShapes;

/**
 * A toy kitten that walks exactly where you walked a moment ago, closer all the time, leaving paw prints
 * that go off. Stop, and it arrives. Double back, and you run into it.
 */
final class CopycatKitten extends Reflex {
    private Bone kitten, tail;
    private Bone[] prints;
    private int follow, last, chase, every, fuse;
    private float[][] walked, stamps;
    private int[] stamped;
    private int made, known;
    private float fromX, fromZ;

    @Override
    protected float yard() {
        return sized(6);
    }

    private float ride() {
        return Math.max(2.6f, yard() - 1.5f);
    }

    @Override
    protected void make() {
        follow = Math.max(20, beat(stage.option("follow-ticks")));
        last = Math.max(14, Math.round(follow * (1 - stage.option("quicken") / 100)));
        chase = Math.round(stage.option("chase-ticks"));
        every = Math.max(14, beat(stage.option("print-every")));
        int lap = Math.round((float) (Math.PI * 2) * ride() / 0.28f);
        fuse = Math.max(14, Math.min(36, lap - follow - 14));
        end = stage.warn() + chase + 16;
        walked = new float[end + 1][];
        stamps = new float[chase / every + 1][];
        stamped = new int[stamps.length];
        float a = stage.random.nextFloat() * (float) Math.PI * 2;
        fromX = sin(a) * yard();
        fromZ = cos(a) * yard();
        dangers.add(stage.warn(), end - 14, t -> {
            // Only just ahead, or a red ring would follow the player's own feet about
            float[] at = t <= known ? where(t) : null;
            return at == null ? null : new Hit.Circle(at[0], at[1], 0.55f * size, 0, 2);
        });

        kitten = bone();
        FluffyShapes.ball(kitten, "black_wool", 0, 0.6f, -0.25f, 0.52f);
        FluffyShapes.catHead(kitten, 1.25f, 0.45f, "black_wool", "pink_concrete", "yellow_concrete");
        for (int s = -1; s <= 1; s += 2) {
            FluffyShapes.add(kitten, "white_wool", s * 0.3f, 0.15f, 0.2f, 0.26f, 0.3f, 0.36f);
        }
        FluffyShapes.add(kitten, "red_concrete", 0, 0.92f, 0.1f, 0.6f, 0.14f, 0.5f);
        FluffyShapes.add(kitten, "gold_block", 0, 0.82f, 0.38f, 0.16f, 0.16f, 0.12f);
        tail = bone();
        for (int i = 0; i < 4; i++) {
            FluffyShapes.add(tail, i == 3 ? "white_wool" : "black_wool", 0, i * 0.3f, -i * 0.1f, 0.2f, 0.36f, 0.2f);
        }
        prints = new Bone[8];
        float r = 0.9f * size;
        for (int i = 0; i < prints.length; i++) {
            prints[i] = bone();
            FluffyShapes.disc(prints[i], "pink_concrete", 0, 0, 0, r * 0.45f, 0.08f);
            for (int toe = 0; toe < 4; toe++) {
                float side = (toe - 1.5f) * 0.42f * r;
                FluffyShapes.add(prints[i], "pink_concrete", side, 0, r * (toe == 0 || toe == 3 ? 0.55f : 0.72f),
                        r * 0.3f, 0.08f, r * 0.3f);
            }
        }
    }

    private int delay(int t) {
        return Math.round(lerp(follow, last, clamp01((t - stage.warn()) / (chase * 0.8f))));
    }

    /** Where the player was, as long ago as the kitten is behind; null before it is known. */
    private float[] where(int t) {
        int s = Math.max(0, t - delay(t));
        return s < walked.length ? walked[s] : null;
    }

    @Override
    protected void play(int t, Frame f) {
        if (t == 4) f.notice("A copycat! It goes where you went. Keep moving, don't double back", 0xFF9BCB);
        if (t < walked.length) walked[t] = aim(stage.target, 0.0f);
        known = t + 4;
        replan();
        float[] at = where(t);
        if (at == null) return;
        float x = at[0], z = at[1];
        if (t < stage.warn()) {
            float p = smooth(t / (float) stage.warn());
            x = lerp(fromX, x, p);
            z = lerp(fromZ, z, p);
        }
        float[] before = where(Math.max(0, t - 2));
        float dx = before == null ? 0 : at[0] - before[0], dz = before == null ? 0 : at[1] - before[1];
        float yaw = Math.abs(dx) + Math.abs(dz) > 0.05f ? heading(dx, dz)
                : heading(stage.target.pos.x - x, stage.target.pos.z - z);
        float bob = Math.abs(sin(t * 0.7)) * 0.15f;
        boolean going = t < end - 14;
        float leave = going ? 0 : (t - end + 14) * 0.6f;
        f.bone(kitten).at(x, bob + leave, z).rotY(yaw).scale(size);
        float[] rear = turned(x, z, yaw, 0, -0.75f * size);
        f.bone(tail).at(rear[0], 0.8f * size + bob + leave, rear[1]).rotY(yaw).rotZ(sin(t * 0.25) * 0.5).scale(size);
        if (going && t % 3 == 0) ring(f, 0x8030C0, x, 0.1f, z, 0.6f * size, 10);
        if (t >= stage.warn() && going && t % 14 == 0) f.sound("entity.cat.ambient", x, 1, z, 3f, 1.6f);
        if (t == stage.warn()) f.sound("entity.cat.hiss", x, 1, z, 4f, 1.2f);

        int since = t - stage.warn() - 6;
        if (since >= 0 && since % every == 0 && made < stamps.length && t < end - 16 - fuse) {
            stamps[made] = new float[]{x, z, yaw};
            stamped[made] = t;
            plan(t + fuse, t + fuse + 3, new Hit.Circle(x, z, 0.9f * size, 0, 3));
            f.sound("block.wool.step", x, 0.3f, z, 3f, 0.7f);
            made++;
        }
        for (int i = 0; i < prints.length; i++) {
            Frame.State print = f.bone(prints[i]).hide();
            for (int n = i; n < made; n += prints.length) {
                int age = t - stamped[n];
                if (age >= fuse + 3) continue;
                float[] s = stamps[n];
                print.visible = true;
                float swell = age > fuse - 8 ? 1 + sin(age * 2.2) * 0.12f : 1;
                print.at(s[0], 0.07f, s[1]).rotY(s[2]).scale(swell);
                if (age > fuse - 10 && t % 3 == 0) ring(f, 0xFF2060, s[0], 0.2f, s[1], 0.9f * size, 12);
                if (age == fuse) {
                    f.sound("entity.chicken.egg", s[0], 0.5f, s[1], 4f, 0.6f);
                    f.sound("entity.firework_rocket.blast", s[0], 0.5f, s[1], 2f, 1.6f);
                    f.particle("POOF", s[0], 0.6f, s[1], 16, 0.5f);
                    FluffyShapes.confetti(f, s[0], 1, s[1], 0.6f, 3);
                }
            }
        }
    }

    @Override
    public Coach coach(int t, Actor me) {
        if (t >= end - 14) return Coach.NONE;
        // One way round, never back over its own steps
        float a = heading(me.pos.x, me.pos.z) + 0.45f;
        float r = ride();
        return Coach.run(sin(a) * r, cos(a) * r, "Keep circling, one way");
    }
}
