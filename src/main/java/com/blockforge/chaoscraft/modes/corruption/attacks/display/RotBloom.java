package com.blockforge.chaoscraft.modes.corruption.attacks.display;

import com.blockforge.chaoscraft.api.rig.*;

/**
 * A corpse flower wider than a house. Some of its eight petals shiver and then slam flat: be under one
 * that did not. When the bud snaps, get away from the middle too.
 */
public class RotBloom extends Blight {
    private static final float CZ = 6;
    private static final float SLICE = (float) (Math.PI / 4);

    private Bone[] petals, waves;
    private Bone bud, jaws, base;
    private int rounds, every, slams;
    private boolean[][] down;
    private boolean[] snap;
    private float turn;

    @Override
    protected void build() {
        rounds = Math.round(stage.option("blooms"));
        slams = Math.round(stage.option("petals"));
        every = notice() + Math.max(24, ticks(stage.option("gap-ticks")));
        down = new boolean[rounds][8];
        snap = new boolean[rounds];
        turn = stage.random.nextFloat() * SLICE;
        petals = new Bone[8];
        for (int i = 0; i < 8; i++) {
            Bone petal = bone();
            petal.add(Rot.box("crimson_hyphae", 0, 0, 1.4f, 1.3f, 0.34f, 1.8f));
            petal.add(Rot.box("nether_wart_block", 0, 0.01f, 3.7f, 2.6f, 0.3f, 2.9f));
            petal.add(Rot.box("red_mushroom_block", 0, 0.02f, 6.4f, 3.9f, 0.26f, 2.7f));
            petal.add(Rot.box("nether_wart_block", 0, 0.03f, 8.6f, 2.8f, 0.22f, 1.9f));
            petal.add(Rot.box("crimson_hyphae", 0, 0.04f, 10, 1.1f, 0.2f, 1.2f));
            petal.add(Rot.box("warped_wart_block", 0, 0.2f, 4.6f, 0.22f, 0.12f, 6.4f));
            for (int k = 0; k < 3; k++) {
                petal.add(Rot.box("ochre_froglight", (k - 1) * 0.8f, 0.22f, 5 + k * 1.2f, 0.35f, 0.16f, 0.35f));
            }
            petals[i] = petal;
        }
        base = bone();
        for (int i = 0; i < 8; i++) {
            double a = SLICE * i + SLICE / 2;
            base.add(Rot.box("moss_block", sin(a) * 2.2f, 0.25f, cos(a) * 2.2f, 1.1f, 0.5f, 1.8f).rotY(a));
        }
        bud = bone();
        Rot.orb(bud, "shroomlight", 0, 1.2f, 0, 0.9f);
        for (int i = 0; i < 6; i++) {
            double a = Math.PI / 3 * i;
            bud.add(Rot.beam("warped_stem", sin(a) * 0.6f, 1.4f, cos(a) * 0.6f, sin(a) * 1.1f, 3, cos(a) * 1.1f, 0.16f));
            bud.add(Rot.box("ochre_froglight", sin(a) * 1.15f, 3.1f, cos(a) * 1.15f, 0.34f, 0.34f, 0.34f));
        }
        jaws = bone();
        for (int i = 0; i < 6; i++) {
            double a = Math.PI / 3 * i + 0.5;
            jaws.add(Rot.box("crimson_stem", sin(a) * 2.2f, 0, cos(a) * 2.2f, 1.6f, 0.4f, 1.1f).rotY(a));
            jaws.add(Rot.box("bone_block", sin(a) * 1.4f, 0.2f, cos(a) * 1.4f, 0.3f, 0.3f, 0.8f).rotY(a));
        }
        waves = new Bone[2];
        for (int w = 0; w < 2; w++) {
            waves[w] = bone();
            Rot.hoop(waves[w], "warped_wart_block", 1, 28, 0.06f, 0.35f, 0.18f);
        }
        yard(Fence.circle(0, CZ, 10));
    }

    private void choose(int r) {
        float px = stage.target.pos.x, pz = stage.target.pos.z - CZ;
        float far = (float) Math.hypot(px, pz);
        int mine = Math.floorMod((int) Math.floor((Math.atan2(px, pz) - turn) / SLICE), 8);
        // A petal within two of yours always stays up
        int[] near = {1, -1, 2, -2};
        int spare = Math.floorMod(mine + near[stage.random.nextInt(4)], 8);
        for (int i = 0; i < 8; i++) down[r][i] = i != spare;
        for (int keep = 8 - slams - 1; keep > 0; ) {
            int i = stage.random.nextInt(8);
            if (down[r][i] && i != mine) {
                down[r][i] = false;
                keep--;
            }
        }
        snap[r] = far < 3.4f || r % 3 == 2;
        int hit = stage.warn() + r * every + notice();
        for (int i = 0; i < 8; i++) {
            if (!down[r][i]) continue;
            float from = wrap(turn + SLICE * i);
            plan(hit, 4, new Hit.Sector(0, CZ, 2.8f, 11.5f, from, from + SLICE, 0, 2.4f));
        }
        if (snap[r]) plan(hit, 4, new Hit.Circle(0, CZ, 3.1f * Math.min(1.15f, stage.size()), 0, 3));
        if (r % 2 == 1) {
            float speed = 0.3f * stage.speed();
            for (int k = 0; k * speed < 12; k++) {
                plan(hit + 14 + k, 1, new Hit.Ring(0, CZ, 2 + k * speed, 0.5f, 0, 0.4f));
            }
        }
    }

    @Override
    public int duration() {
        return stage.warn() + rounds * every + 35;
    }

    @Override
    protected void paint(int t, Frame f) {
        int since = t - stage.warn();
        if (since >= 0 && since % every == 0 && since / every < rounds) {
            choose(since / every);
            f.sound("block.spore_blossom.break", 0, 3, CZ, 4f, 0.5f);
            if (snap[since / every]) f.notice("THE BUD WILL SNAP", Rot.AMBER);
        }
        int r = since < 0 ? -1 : Math.min(rounds - 1, since / every);
        int into = r < 0 ? -1 : since - r * every;
        int hit = notice();
        float rise = smooth(t / 30f);
        float end = smooth((t - duration() + 24) / 20f);
        for (int i = 0; i < 8; i++) {
            float lift = 1.15f + 0.04f * sin(t * 0.1 + i);
            if (r >= 0 && down[r][i]) {
                float slam = smooth((into - (hit - 6)) / 6f) - smooth((into - hit - 8) / 12f);
                if (into < hit - 6) lift += 0.09f * sin(into * 1.6 + i) * smooth(into / 8f);
                lift = lerp(lift, 0.02f, slam);
                if (into < hit && t % 6 == 0) {
                    float a = turn + SLICE * (i + 0.5f);
                    f.dust(Rot.BLOOD, sin(a) * 7, 0.2f, CZ + cos(a) * 7, 4, 0.8f, 1.6f);
                }
                if (into == hit) {
                    float a = turn + SLICE * (i + 0.5f);
                    f.particle("CRIMSON_SPORE", sin(a) * 7, 0.5f, CZ + cos(a) * 7, 40, 2f);
                    f.particle("POOF", sin(a) * 7, 0.3f, CZ + cos(a) * 7, 4, 1.5f);
                }
            }
            float a = turn + SLICE * (i + 0.5f);
            Rot.pose(f, petals[i]).at(0, 0.45f - 6 * (1 - rise) - 6 * end, CZ).rotY(a).rotX(-lift);
        }
        Rot.pose(f, base).at(0, -3 * (1 - rise) - 3 * end, CZ);
        boolean snapping = r >= 0 && snap[r];
        float bite = snapping ? smooth((into - (hit - 6)) / 6f) - smooth((into - hit - 10) / 10f) : 0;
        Rot.pose(f, bud).at(0, -5 * (1 - rise) - 5 * end, CZ).scale(1, 1 - 0.3f * bite, 1).rotY(t * 0.02);
        Rot.pose(f, jaws).at(0, lerp(snapping && into < hit ? 5 : -2.5f, 0.5f, bite), CZ).rotY(t * 0.05);
        if (snapping && into < hit && t % 4 == 0) Rot.ringDust(f, Rot.AMBER, 0, CZ, 3.1f, 0.2f, 20);
        if (r >= 0 && into == hit) {
            f.sound("entity.generic.explode", 0, 1, CZ, 3f, 0.6f);
            f.sound("block.wet_grass.break", 0, 1, CZ, 4f, 0.5f);
            if (snapping) Rot.burst(f, 0, 1.5f, CZ, 2.5f);
        }
        for (int w = 0; w < waves.length; w++) f.bone(waves[w]).hide();
        int slot = 0;
        for (Hit hurt : planned(t)) {
            if (hurt instanceof Hit.Ring ring && slot < waves.length) {
                Rot.pose(f, waves[slot++]).at(0, 0, CZ).scale(ring.radius(), 1, ring.radius());
            }
        }
        if (t % 6 == 0) f.particle("FALLING_SPORE_BLOSSOM", 0, 6, CZ, 14, 3f);
    }
}
