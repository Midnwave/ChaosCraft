package com.blockforge.chaoscraft.modes.chain.attacks.scenery;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

/**
 * The sky over the yard pours iron. Each downpour covers everything but the ground under the great
 * overturned cauldron, which swings somewhere else after every one and gets smaller. Everybody crowds
 * under it. Between pours, clots of rust splash down and stay out of the way of nobody.
 */
public class IronDownpour extends ZoneScript {
    private static final float YARD = 12;
    private static final int POUR = 9;

    private final List<float[]> spots = new ArrayList<>();
    private final List<float[]> puddles = new ArrayList<>();
    private Bone cauldron, floor;
    private final Bone[] nails = new Bone[9];
    private final float[][] nailSpot = new float[9][];
    private final Bone[] clots = new Bone[3];
    private int waves, gap;

    @Override
    protected void build() {
        waves = Math.round(stage.option("downpours"));
        gap = Math.round(stage.option("gap-ticks") / stage.speed());
        // The first shelter is within reach of everybody; each one after it, of the one before
        float x = 0, z = 0;
        for (Actor actor : stage.actors) {
            x += actor.pos.x / stage.actors.size();
            z += actor.pos.z / stage.actors.size();
        }
        for (int k = 0; k < waves; k++) {
            float nx = 0, nz = 0;
            for (int tries = 0; tries < 40; tries++) {
                double a = stage.random.nextDouble() * Math.PI * 2;
                float d = 4.2f + stage.random.nextFloat() * (k == 0 ? 0.8f : 2.6f);
                nx = x + sin(a) * d;
                nz = z + cos(a) * d;
                if (Math.hypot(nx, nz) <= YARD - 4) break;
                double back = Math.atan2(-x, -z) + (stage.random.nextDouble() - 0.5);
                nx = x + sin(back) * d;
                nz = z + cos(back) * d;
            }
            spots.add(new float[]{nx, nz});
            x = nx;
            z = nz;
        }
        for (int k = 0; k < waves; k++) {
            float[] safe = spots.get(k);
            for (int i = 0; i < clots.length; i++) {
                float px = 0, pz = 0;
                for (int tries = 0; tries < 30; tries++) {
                    double a = stage.random.nextDouble() * Math.PI * 2;
                    float d = 1.5f + stage.random.nextFloat() * 8;
                    px = sin(a) * d;
                    pz = cos(a) * d;
                    if (Math.hypot(px - safe[0], pz - safe[1]) > radius(k) + 1.8f) break;
                }
                puddles.add(new float[]{px, pz, pourAt(k) - gap / 2f + i * 3});
            }
        }

        cauldron = bone();
        float r = 3.0f;
        Yard.disc(cauldron, "polished_blackstone", r * 0.55f, 0.5f, 5.6f);
        Yard.ring(cauldron, "blackstone", r * 0.62f, 16, 0.6f, 0.6f, 5.2f);
        Yard.ring(cauldron, "polished_blackstone", r * 0.84f, 20, 0.45f, 0.6f, 4.7f);
        Yard.ring(cauldron, "netherite_block", r, 26, 0.3f, 0.45f, 4.25f);
        Yard.ring(cauldron, "iron_block", r * 1.03f, 26, 0.16f, 0.14f, 4.55f);
        for (int i = 0; i < 4; i++) {
            double a = Math.PI / 2 * i + Math.PI / 4;
            Yard.chain(cauldron, sin(a) * r, 4.3f, cos(a) * r, sin(a) * 0.4f, 9.5f, cos(a) * 0.4f, 0.14f);
            Yard.box(cauldron, "iron_block", sin(a) * r, 4.35f, cos(a) * r, 0.4f, 0.4f, 0.4f);
        }
        Yard.part(cauldron, "lantern[hanging=true]", 0, 4.9f, 0, 0.8f, 0.8f, 0.8f).glow(0x7CFF6A);
        floor = bone();
        Yard.ring(floor, "lime_concrete", 1, 28, 0.08f, 0.05f, 0.06f);
        for (int b = 0; b < nails.length; b++) {
            nails[b] = bone();
            double a = b == 0 ? 0 : Math.PI * 2 * b / 8;
            float d = b == 0 ? 0 : b % 2 == 0 ? 8.2f : 5;
            nailSpot[b] = new float[]{sin(a) * d, cos(a) * d};
            for (int i = 0; i < 9; i++) {
                double c = i * 2.4;
                float out = 0.45f * i / 2f + 0.3f;
                Yard.box(nails[b], "pointed_dripstone[thickness=tip,vertical_direction=down]", sin(c) * out,
                        (i % 3) * 0.7f, cos(c) * out, 0.6f, 1.3f, 0.6f);
                Yard.box(nails[b], "iron_block", sin(c) * out, (i % 3) * 0.7f + 0.75f, cos(c) * out, 0.22f, 0.14f, 0.22f);
            }
        }
        for (int i = 0; i < clots.length; i++) {
            clots[i] = bone();
            Yard.orb(clots[i], "waxed_oxidized_copper", 0, 0, 0, 0.55f);
        }
        rail(fence(0));
    }

    @Override
    protected int lead() {
        return 40;
    }

    private int pourAt(int k) {
        return stage.warn() + 50 + k * gap;
    }

    private float radius(int k) {
        return stage.option("shelter") * stage.size() * Math.max(0.62f, 1 - 0.075f * k);
    }

    @Override
    public int duration() {
        return pourAt(waves - 1) + 34;
    }

    @Override
    public Fence fence(int t) {
        return Fence.circle(0, 0, YARD - 0.5f);
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        for (int k = 0; k < waves; k++) {
            if (t >= pourAt(k) && t < pourAt(k) + POUR) {
                float[] s = spots.get(k);
                hits.add(new Hit.Sector(s[0], s[1], radius(k), 2 * YARD + 2, (float) -Math.PI, (float) Math.PI, 0, 3));
            }
        }
        for (float[] p : puddles) {
            int at = (int) p[2];
            if (t >= at && t < at + 5) hits.add(new Hit.Circle(p[0], p[1], 1.35f * stage.size(), 0, 2));
        }
        return hits;
    }

    @Override
    protected void show(int t, Frame f) {
        int k = 0;
        while (k < waves - 1 && t >= pourAt(k) + POUR + 2) k++;
        float[] spot = spots.get(k);
        float fx = 0, fz = 0;
        if (k > 0) {
            fx = spots.get(k - 1)[0];
            fz = spots.get(k - 1)[1];
        }
        int leaves = k == 0 ? 4 : pourAt(k - 1) + POUR + 2;
        float go = smooth((t - leaves) / (float) Math.max(8, gap * 0.3f));
        float x = lerp(fx, spot[0], go), z = lerp(fz, spot[1], go);
        float swing = (1 - go) * 0.3f + 0.04f;
        f.bone(cauldron).at(x, 0, z).scale(radius(k) / 3.0f + 0.05f, 1, radius(k) / 3.0f + 0.05f)
                .rotZ(swing * 0.4f * sin(t * 0.25));
        f.bone(floor).at(spot[0], 0, spot[1]).scale(radius(k) - 0.1f, 1, radius(k) - 0.1f);
        if (t % 4 == 0) {
            for (int i = 0; i < 10; i++) {
                double a = Math.PI * 2 * i / 10 + t * 0.05;
                f.dust(0x66FF66, spot[0] + sin(a) * radius(k) * 0.8f, 0.2f, spot[1] + cos(a) * radius(k) * 0.8f, 1, 0, 1.3f);
            }
        }

        int falls = t - pourAt(k) + 8;
        for (int b = 0; b < nails.length; b++) {
            boolean covered = Math.hypot(nailSpot[b][0] - spot[0], nailSpot[b][1] - spot[1]) < radius(k) + 1.6f;
            if (falls < 0 || falls > 8 + POUR + 6 || covered) f.bone(nails[b]).hide();
            else f.bone(nails[b]).at(nailSpot[b][0], Math.max(-1.4f, 9 - falls * 1.15f - (b % 3) * 0.4f), nailSpot[b][1]);
        }
        if (t >= pourAt(k) && t < pourAt(k) + POUR) {
            for (int i = 0; i < 70; i++) {
                double a = stage.random.nextDouble() * Math.PI * 2;
                float d = stage.random.nextFloat() * YARD;
                float px = sin(a) * d, pz = cos(a) * d;
                if (Math.hypot(px - spot[0], pz - spot[1]) < radius(k)) continue;
                f.particle("CRIT", px, stage.random.nextFloat() * 3, pz, 3, 0.2f);
                if (i % 4 == 0) f.particle("LAVA", px, 0.2f, pz, 1, 0.2f);
            }
            if ((t - pourAt(k)) % 3 == 0) {
                f.sound("block.anvil.land", spot[0], 6, spot[1], 2f, 1.4f);
                f.sound("entity.arrow.hit", spot[0] + 5, 0, spot[1], 3f, 0.5f);
                f.sound("entity.arrow.hit", spot[0] - 5, 0, spot[1], 3f, 0.7f);
            }
        }
        if (t == Math.max(2, pourAt(k) - 40)) {
            f.sound("item.trident.thunder", 0, 8, 0, 2f, 0.6f);
            if (k == 0) f.notice("Get under the cauldron!", 0x7CFF6A);
        }
        if (t >= pourAt(k) - 30 && t < pourAt(k) && t % 5 == 0) {
            f.sound("block.note_block.hat", spot[0], 4, spot[1], 3f, 0.8f + (30 - (pourAt(k) - t)) / 30f);
        }
        // The dark cloud it all comes out of
        if (t % 5 == 0) {
            for (int i = 0; i < 8; i++) {
                double a = Math.PI * 2 * i / 8 + t * 0.012;
                f.particle("CAMPFIRE_COSY_SMOKE", sin(a) * 7, 11, cos(a) * 7, 2, 2.5f);
                f.particle("ASH", sin(a) * 6, 5, cos(a) * 6, 6, 3);
            }
        }

        for (int i = 0; i < clots.length; i++) f.bone(clots[i]).hide();
        for (int i = 0; i < puddles.size(); i++) {
            float[] p = puddles.get(i);
            int at = (int) p[2];
            if (t >= at - 14 && t < at) f.bone(clots[i % clots.length]).at(p[0], (at - t) * 0.55f, p[1]).rotY(t * 0.3);
            if (t == at) {
                f.sound("block.slime_block.fall", p[0], 0, p[1], 2f, 0.5f);
                f.particle("LAVA", p[0], 0.3f, p[1], 14, 1);
            }
            if (t > at && t < at + 30 && t % 5 == 0) f.dust(0xA0522D, p[0], 0.15f, p[1], 10, 0.8f, 1.6f);
        }
    }
}
