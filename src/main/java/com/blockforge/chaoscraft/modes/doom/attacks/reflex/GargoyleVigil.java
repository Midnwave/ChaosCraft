package com.blockforge.chaoscraft.modes.doom.attacks.reflex;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

import static com.blockforge.chaoscraft.modes.doom.attacks.display.DoomParts.*;

/**
 * A gargoyle hops from pillar to pillar. While its eyes burn, keep yours on it or it has you, and
 * step off the stone spikes that break up under your feet without ever looking down the other way.
 */
class GargoyleVigil extends Dart {
    /** The pillars stand outside the yard, so nobody can get underneath one. */
    private static final float RING = 11;
    private static final int POOL = 3;

    private Bone pillars, body, eyes;
    private Bone[] wings, spikes;
    private int[] perch;
    private float[][] at;
    private boolean[] known;

    @Override
    protected void build() {
        int n = count("leaps");
        perch = new int[n + 1];
        // The first pillar is behind where players usually face
        perch[0] = stage.random.nextBoolean() ? 1 : 2;
        for (int i = 1; i <= n; i++) perch[i] = (perch[i - 1] + 1 + stage.random.nextInt(3)) % 4;
        int m = Math.max(1, (duration() - 30 - stage.warn()) / every());
        at = new float[m][];
        known = new boolean[m];

        pillars = bone();
        for (int k = 0; k < 4; k++) {
            float x = sin(corner(k)) * RING, z = cos(corner(k)) * RING;
            pillars.add(block("polished_blackstone", x, 0.25f, z, 1.8f, 0.5f, 1.8f));
            pillars.add(block("polished_basalt", x, 1.6f, z, 1.1f, 2.4f, 1.1f));
            pillars.add(block("chiseled_polished_blackstone", x, 2.95f, z, 1.6f, 0.4f, 1.6f));
        }
        body = bone();
        body.add(block("cobbled_deepslate", 0, 0.75f, 0.1f, 1.1f, 1.1f, 1.3f).rotX(-0.2));
        body.add(block("deepslate", 0, 1.55f, -0.55f, 0.85f, 0.75f, 0.85f));
        body.add(block("deepslate", 0, 1.35f, -1.05f, 0.45f, 0.3f, 0.35f));
        for (float side : new float[]{-1, 1}) {
            body.add(block("bone_block", side * 0.32f, 2.1f, -0.5f, 0.16f, 0.6f, 0.16f).rotZ(-side * 0.5));
            body.add(block("cobbled_deepslate", side * 0.5f, 0.3f, -0.45f, 0.35f, 0.6f, 0.5f));
        }
        body.add(block("cobbled_deepslate", 0, 0.45f, 1.15f, 0.22f, 0.22f, 1.1f).rotX(0.3));
        wings = new Bone[2];
        for (int k = 0; k < 2; k++) {
            float side = k == 0 ? -1 : 1;
            wings[k] = bone();
            wings[k].add(block("deepslate_tiles", side * 0.9f, 0.25f, 0, 1.7f, 0.18f, 0.35f).rotZ(side * 0.25));
            wings[k].add(block("cobbled_deepslate_slab", side * 1.05f, -0.15f, 0.25f, 1.3f, 0.12f, 0.9f).rotZ(side * 0.2));
            wings[k].add(block("deepslate_tiles", side * 2.0f, 0.4f, 0.1f, 1, 0.12f, 0.3f).rotZ(-side * 0.2));
        }
        eyes = bone();
        for (float side : new float[]{-1, 1}) {
            eyes.add(block("redstone_block", side * 0.22f, 1.65f, -1.0f, 0.24f, 0.18f, 0.1f).glow(0xFF1111));
        }
        spikes = new Bone[POOL];
        for (int k = 0; k < POOL; k++) {
            spikes[k] = bone();
            spikes[k].add(block("pointed_dripstone", 0, 0.8f, 0, 0.9f, 1.6f, 0.9f));
            for (int s = 0; s < 5; s++) {
                double a = TAU * s / 5;
                spikes[k].add(block("polished_blackstone", sin(a) * 0.6f, 0.45f, cos(a) * 0.6f, 0.25f, 1, 0.25f)
                        .rotX(cos(a) * 0.35).rotZ(-sin(a) * 0.35));
            }
        }
        rail(fence(0));
    }

    private static double corner(int k) {
        return PI / 4 + k * PI / 2;
    }

    private int fly() {
        return ticks(16, 12);
    }

    private int awake() {
        return ticks(stage.option("awake-ticks"), 18);
    }

    private int cycle() {
        return fly() + awake() + 4;
    }

    private int every() {
        return ticks(stage.option("spikes-every"), 18);
    }

    private int lockAt(int k) {
        return stage.warn() + 6 + k * every();
    }

    private int erupt(int k) {
        return lockAt(k) + ticks(18, 12);
    }

    @Override
    public int duration() {
        return stage.warn() + count("leaps") * cycle() + 30;
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        for (int i = 0; i < perch.length - 1; i++) {
            int open = stage.warn() + i * cycle() + fly();
            if (t >= open && t < open + awake()) {
                double a = corner(perch[i + 1]);
                hits.add(new Hit.Unseen(sin(a) * RING, cos(a) * RING, 0, 0, 20));
            }
        }
        for (int k = 0; k < at.length; k++) {
            if (known[k] && t >= erupt(k) && t < erupt(k) + BITE) {
                hits.add(new Hit.Circle(at[k][0], at[k][1], 1.15f * stage.size(), 0, 2.5f));
            }
        }
        return hits;
    }

    @Override
    protected void draw(int t, Frame f) {
        float rise = smooth(t / 20f);
        f.bone(pillars).at(0, -4 * (1 - rise), 0);
        int i = Math.max(0, Math.min(perch.length - 2, (t - stage.warn()) / cycle()));
        int since = t - stage.warn() - i * cycle();
        double from = corner(perch[i]), to = corner(perch[i + 1]);
        float k = t < stage.warn() ? 0 : smooth(since / (float) fly());
        float x = lerp(sin(from), sin(to), k) * RING, z = lerp(cos(from), cos(to), k) * RING;
        float y = 3.15f + 3.5f * sin(PI * k) - 4 * (1 - rise);
        float yaw = angle(x - stage.target.pos.x, z - stage.target.pos.z);
        boolean open = t >= stage.warn() && since >= fly() && since < fly() + awake();
        f.bone(body).at(x, y, z).rotY(yaw);
        for (int w = 0; w < 2; w++) {
            double beat = k > 0 && k < 1 ? 0.7 * sin(t * 1.1) : open ? -0.35 : 0.55;
            f.bone(wings[w]).at(x, y + 1.1f, z).rotY(yaw).rotZ((w == 0 ? 1 : -1) * beat);
        }
        Frame.State glare = f.bone(eyes).at(x, y, z).rotY(yaw);
        if (!open) glare.hide();
        if (t >= stage.warn() && since == 0) {
            f.sound("entity.bat.takeoff", x, y, z, 3f, 0.4f);
        }
        if (t >= stage.warn() && since == fly() - 6) {
            f.sound("entity.warden.heartbeat", x, y, z, 3f, 1.4f);
            f.notice("Watch it!", 0xFF4444);
        }
        if (open && t % 4 == 0) {
            f.dust(0xFF2222, x, y + 2.6f, z, 4, 0.25f, 1.6f);
            for (float d = 0.2f; d < 0.8f; d += 0.15f) {
                f.dust(0xAA0000, lerp(x, stage.target.pos.x, d), lerp(y + 1.6f, 1.4f, d),
                        lerp(z, stage.target.pos.z, d), 1, 0, 0.7f);
            }
        }
        for (int p = 0; p < POOL; p++) f.bone(spikes[p]).hide();
        for (int n = 0; n < at.length; n++) {
            if (t == lockAt(n)) {
                at[n] = headed(8, 8);
                known[n] = true;
                replan();
                f.sound("block.pointed_dripstone.land", at[n][0], 0, at[n][1], 3f, 0.6f);
            }
            if (!known[n]) continue;
            int to2 = t - erupt(n);
            if (to2 >= -1 && to2 < 9) {
                Frame.State s = f.bone(spikes[n % POOL]);
                s.visible = true;
                s.at(at[n][0], to2 < 1 ? -0.4f : to2 < 6 ? 0 : -(to2 - 5) * 0.5f, at[n][1]).scale(stage.size());
                if (to2 == 0) boom(f, "block.pointed_dripstone.break", at[n][0], at[n][1], 0.5f);
            } else if (t >= lockAt(n) && to2 < 0 && t % 4 == 0) {
                f.particle("CRIT", at[n][0], 0.2f, at[n][1], 6, 0.5f);
            }
        }
    }
}
