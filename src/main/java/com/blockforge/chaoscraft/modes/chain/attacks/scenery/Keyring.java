package com.blockforge.chaoscraft.modes.chain.attacks.scenery;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.List;

/**
 * The warden's keyring bursts in a gale and the keys skate about the yard. Catch them all while two
 * heavy chains sweep round from the middle at ankle height and the wind shoves you about.
 */
public class Keyring extends JailTask {
    private Bone[] keys;
    private float[][] home;
    private boolean[] taken;
    private int[] takenAt;
    private Bone arms, ring;
    private float spin, angle0;
    private int left, nextPost;
    private float windX, windZ;

    @Override
    protected void make() {
        int count = Math.round(stage.option("keys"));
        keys = new Bone[count];
        home = new float[count][];
        taken = new boolean[count];
        takenAt = new int[count];
        left = count;
        float turn = stage.random.nextFloat() * 6.283f;
        for (int i = 0; i < count; i++) {
            double a = turn + Math.PI * 2 * i / count;
            float r = 6.2f + (i % 2) * 2 + stage.random.nextFloat();
            home[i] = new float[]{sin(a) * r, cos(a) * r, stage.random.nextFloat() * 6.283f};
            keys[i] = bone();
            Yard.key(keys[i], 0);
        }
        spin = stage.option("chain-speed") * stage.speed() * (stage.random.nextBoolean() ? 1 : -1);
        angle0 = turn + (float) Math.PI / count;
        arms = bone();
        for (int side = -1; side <= 1; side += 2) {
            for (float d = 4.4f; d < 11; d += 0.9f) {
                Yard.part(arms, "iron_chain[axis=z]", 0, 0.22f, side * d, 0.48f, 0.44f, 0.95f);
            }
            Yard.box(arms, "netherite_block", 0, 0.24f, side * 11.2f, 0.7f, 0.46f, 0.7f);
            Yard.beam(arms, "polished_blackstone", 0, 0.9f, side * 0.6f, 0, 0.3f, side * 4.3f, 0.18f);
        }
        Yard.post(arms, 0, 0, 1.0f, 0.5f);
        ring = bone();
        Yard.ring(ring, "iron_block", 1.6f, 20, 0.28f, 0.28f, 0);
        newWind();
        nextPost = stage.warn() + pace(70);
    }

    private void newWind() {
        double a = stage.random.nextDouble() * Math.PI * 2;
        windX = sin(a);
        windZ = cos(a);
    }

    private float[] keyAt(int i, int t) {
        float a = home[i][2] + t * 0.045f * stage.speed();
        return new float[]{home[i][0] + sin(a) * 1.3f, home[i][1] + cos(a) * 1.3f};
    }

    private float armAngle(int t) {
        return angle0 + spin * Math.max(0, t - stage.warn());
    }

    @Override
    protected int window() {
        return 240 + keys.length * 70;
    }

    @Override
    protected String task() {
        return "Catch every key! Hop the chains.";
    }

    @Override
    protected float yardRadius() {
        return 12;
    }

    private int gustAt(int t) {
        int since = t - stage.warn() - pace(40);
        return since < 0 ? -1 : since % pace(stage.option("gust-ticks"));
    }

    @Override
    protected void work(int t, Frame f) {
        for (int i = 0; i < keys.length; i++) {
            if (taken[i] || t < stage.warn()) continue;
            float[] k = keyAt(i, t);
            for (Actor actor : stage.actors) {
                if (actor.distanceXZ(k[0], k[1]) <= 1.35f && actor.air < 1.3f) {
                    taken[i] = true;
                    takenAt[i] = t;
                    left--;
                    f.sound("entity.experience_orb.pickup", k[0], 1, k[1], 2f, 0.7f);
                    f.particle("WAX_ON", k[0], 1, k[1], 20, 0.6f);
                    break;
                }
            }
        }
        int gust = gustAt(t);
        if (gust == 0) {
            newWind();
            f.sound("entity.breeze.wind_burst", 0, 3, 0, 3f, 0.6f);
        }
        if (gust >= 4 && gust < 18 && gust % 3 == 0) {
            for (Actor actor : stage.actors) {
                f.push(actor.pos.x, actor.pos.z, 0.4f, windX * 0.11f, 0, windZ * 0.11f);
            }
        }
        if (t >= nextPost) {
            float x = stage.target.pos.x, z = stage.target.pos.z;
            strike(new Hit.Circle(x, z, 1.5f * stage.size(), 0, 2.6f), t, lead(), 5);
            nextPost = t + pace(64);
        }
    }

    @Override
    protected boolean done() {
        return left <= 0;
    }

    @Override
    protected void sweeps(int t, List<Hit> out) {
        float a = armAngle(t);
        for (int side = -1; side <= 1; side += 2) {
            out.add(new Hit.Lane(side * sin(a) * 4.4f, side * cos(a) * 4.4f, side * sin(a) * 11.2f,
                    side * cos(a) * 11.2f, 0.3f, 0, 0.45f));
        }
    }

    @Override
    protected void scene(int t, Frame f) {
        float rise = smooth(t / (stage.warn() * 0.8f));
        for (int i = 0; i < keys.length; i++) {
            float[] k = keyAt(i, t);
            if (taken[i]) {
                int since = t - takenAt[i];
                if (since > 26) f.bone(keys[i]).hide();
                else {
                    f.bone(keys[i]).at(k[0], 1 + since * 0.18f, k[1]).rotY(since * 0.5).scale(1 - since / 30f);
                }
                continue;
            }
            float y = t < stage.warn() ? 7 * (1 - rise) + 0.4f : 0.55f + 0.2f * sin(t * 0.25 + i);
            f.bone(keys[i]).at(k[0], y, k[1]).rotY(t * 0.13 + i).rotZ(0.2 * sin(t * 0.2 + i)).scale(1.5f);
            if (t % 4 == 0) f.dust(0xFFD24A, k[0], 0.9f, k[1], 3, 0.3f, 1.4f);
        }
        f.bone(arms).at(0, -1.4f * (1 - rise), 0).rotY(armAngle(t));
        float burst = smooth(t / (float) Math.max(1, stage.warn()));
        if (t < stage.warn() + 8) f.bone(ring).at(0, 4.5f + burst, 0).rotX(1.2).rotY(t * 0.2).scale(1 + burst * burst);
        else f.bone(ring).hide();
        if (t == stage.warn()) {
            f.sound("block.chain.break", 0, 4, 0, 3f, 0.7f);
            f.particle("EXPLOSION", 0, 5, 0, 5, 0.8f);
        }
        if (t >= stage.warn() && t % 2 == 0) {
            float a = armAngle(t);
            for (int side = -1; side <= 1; side += 2) {
                f.particle("CRIT", side * sin(a) * 11, 0.2f, side * cos(a) * 11, 3, 0.2f);
            }
        }
        // Streaks show which way the wind is shoving
        int gust = gustAt(t);
        if (gust >= 0 && gust < 18 && !succeeded()) {
            for (int i = 0; i < 10; i++) {
                float across = (i - 4.5f) * 2.1f;
                float along = -10 + ((gust * 1.2f + i * 2.7f) % 20);
                f.particle("CLOUD", windX * along - windZ * across, 0.8f + (i % 3) * 0.6f,
                        windZ * along + windX * across, 3, 0.15f);
            }
        }
        for (Strike strike : strikes) {
            if (!(strike.zone instanceof Hit.Circle c)) continue;
            int due = strike.from - t;
            if (due > 0 && due <= 12) {
                f.prop("post" + strike.from, "item:anvil", c.x(), due * 0.75f, c.z(), 0, 2.2f);
                f.particle("SMOKE", c.x(), due * 0.75f + 0.4f, c.z(), 3, 0.2f);
            }
            if (due == 0) {
                f.sound("block.anvil.land", c.x(), 0, c.z(), 2f, 0.7f);
                f.particle("EXPLOSION", c.x(), 0.4f, c.z(), 2, 0.6f);
            }
        }
    }

    @Override
    protected Coach job(int t, Actor me) {
        int best = -1;
        float near = 0;
        for (int i = 0; i < keys.length; i++) {
            if (taken[i]) continue;
            float[] k = keyAt(i, t + 10);
            float d = me.distanceXZ(k[0], k[1]);
            if (best < 0 || d < near) {
                best = i;
                near = d;
            }
        }
        if (best < 0) return Coach.NONE;
        float[] k = keyAt(best, t + Math.min(14, Math.round(near / 0.28f)));
        return Coach.run(k[0], k[1], "Catch the key");
    }
}
