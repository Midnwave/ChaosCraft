package com.blockforge.chaoscraft.modes.corruption.attacks.scenery;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.corruption.attacks.display.Blight;
import com.blockforge.chaoscraft.modes.corruption.attacks.display.Nimble;
import com.blockforge.chaoscraft.modes.corruption.attacks.display.Rot;

/**
 * Rings of thorned roots tear up round the clearing and strangle inward, turning as they come. Slip
 * out through the gap in each, and do not be in the middle when it closes.
 */
public class StranglerRoots extends Blight {
    private static final float OUTER = 11.6f, INNER = 1.5f;
    private static final int PIECES = 30, SLOTS = 4;

    private final Nimble nimble = new Nimble();
    private Bone[][] thorns;
    private Bone heart, trees;
    private int rings, every, life;
    private float gap, shrink;
    private float[] at, spin;

    @Override
    protected void build() {
        rings = Math.round(stage.option("rings"));
        gap = (float) Math.toRadians(stage.option("gap-degrees"));
        shrink = 0.11f * stage.speed();
        life = (int) Math.ceil((OUTER - INNER) / shrink);
        // Far enough apart that no more than the slots are on the floor at once
        every = Math.max(life / SLOTS + 2, ticks(stage.option("gap-ticks")));
        at = new float[rings];
        spin = new float[rings];
        double a = Math.atan2(stage.target.pos.x, stage.target.pos.z) + 1.9;
        for (int i = 0; i < rings; i++) {
            at[i] = wrap(a);
            spin[i] = (stage.random.nextBoolean() ? 1 : -1) * 0.006f * stage.speed();
            a += (stage.random.nextBoolean() ? 1 : -1) * (0.8 + stage.random.nextDouble() * 0.9);
        }
        thorns = new Bone[SLOTS][PIECES];
        for (int s = 0; s < SLOTS; s++) {
            for (int i = 0; i < PIECES; i++) {
                Bone b = bone();
                b.add(Rot.box(i % 2 == 0 ? "muddy_mangrove_roots" : "mangrove_roots", 0, 1.1f, 0, 1, 2.2f, 0.55f));
                b.add(Rot.box(i % 3 == 0 ? "crimson_stem" : "stripped_dark_oak_log", 0.1f, 2.4f, 0, 0.22f, 0.9f, 0.22f)
                        .rotZ(i % 2 == 0 ? 0.4 : -0.4));
                thorns[s][i] = b;
            }
        }
        heart = bone();
        Rot.hoop(heart, "crimson_hyphae", 2.2f, 14, 0.3f, 0.2f, 0.08f);
        trees = bone();
        for (int i = 0; i < 10; i++) {
            double b = i * 0.63;
            Rot.deadTree(trees, sin(b) * 13.6f, cos(b) * 13.6f, i);
        }
        int warn = stage.warn();
        for (int n = 0; n < rings; n++) {
            int born = warn + n * every;
            for (int k = 0; k < life; k++) {
                float r = OUTER - k * shrink;
                float open = wrap(at[n] + spin[n] * k);
                float from = wrap(open + gap / 2);
                plan(born + k, 1, new Hit.Sector(0, 0, Math.max(0, r - 0.4f * stage.size()), r + 0.4f * stage.size(),
                        from, from + (float) (2 * Math.PI) - gap, 0, 2.6f));
            }
            // The knot in the middle snaps shut
            plan(born + life + 4, 3, new Hit.Circle(0, 0, 2.1f, 0, 2.6f));
        }
        yard(Fence.circle(0, 0, 11));
    }

    @Override
    public int duration() {
        return stage.warn() + (rings - 1) * every + life + 30;
    }

    @Override
    protected void paint(int t, Frame f) {
        int since = t - stage.warn();
        float rise = smooth(t / 24f);
        Rot.pose(f, trees).at(0, -8 * (1 - rise), 0);
        Rot.pose(f, heart).at(0, 0, 0).rotY(t * 0.02).scale(rise);
        for (int s = 0; s < SLOTS; s++) {
            int n = since < 0 ? -1 : (since / every) - Math.floorMod(since / every - s, SLOTS);
            int k = since - n * every;
            boolean live = n >= 0 && n < rings && k < life + 10;
            if (!live) {
                for (Bone b : thorns[s]) f.bone(b).hide();
                continue;
            }
            float r = Math.max(INNER, OUTER - k * shrink);
            float open = wrap(at[n] + spin[n] * Math.min(k, life));
            float up = smooth(k / 8f) - smooth((k - life) / 8f);
            float width = (float) (2 * Math.PI) * r / PIECES * 1.08f;
            for (int i = 0; i < PIECES; i++) {
                double a = 2 * Math.PI * i / PIECES;
                if (Math.abs(wrap(a - open)) < gap / 2) {
                    f.bone(thorns[s][i]).hide();
                    continue;
                }
                Rot.pose(f, thorns[s][i]).at(sin(a) * r, -2.8f * (1 - up), cos(a) * r).rotY(a).scale(width, 1, stage.size());
            }
            if (k % 3 == 0 && k < life) {
                // Lights mark the two sides of the way through
                for (int side = -1; side <= 1; side += 2) {
                    float edge = open + side * gap / 2;
                    f.dust(Rot.SICK, sin(edge) * r, 1, cos(edge) * r, 3, 0.2f, 1.8f);
                    f.dust(Rot.SICK, sin(edge) * r, 2, cos(edge) * r, 2, 0.1f, 1.6f);
                }
                f.particle("DUST_PLUME", sin(open + 3.14f) * r, 0.3f, cos(open + 3.14f) * r, 6, 0.8f);
            }
            if (k == 0) {
                f.sound("block.roots.break", 0, 1, 0, 4f, 0.5f);
                f.sound("entity.warden.dig", 0, 0, 0, 3f, 0.8f);
            }
        }
        if (since >= 0) {
            for (int n = 0; n < rings; n++) {
                int k = since - n * every - life;
                if (k >= -16 && k < 4 && t % 3 == 0) Rot.ringDust(f, Rot.BLOOD, 0, 0, 2.1f, 0.3f, 18);
                // Bats are shaken out of the knot as it snaps
                for (int i = 0; k >= 4 && k < 34 && i < 6; i++) {
                    double a = i * 1.047 + n;
                    float out = (k - 4) * 0.28f;
                    f.prop("bat" + n % 2 + "_" + i, "mob:bat", sin(a) * out, 0.8f + (k - 4) * 0.18f, cos(a) * out,
                            (float) -Math.toDegrees(a), 1.6f);
                }
                if (k == 4) {
                    Rot.burst(f, 0, 0.8f, 0, 1.6f);
                    f.sound("block.bone_block.break", 0, 0, 0, 4f, 0.5f);
                }
            }
        }
        if (t % 8 == 0) f.particle("CRIMSON_SPORE", 0, 3, 0, 60, 8f);
    }

    @Override
    public Coach coach(int t, Actor me) {
        return nimble.advise(t, me, this::at, leash(t), Coach.NONE);
    }
}
