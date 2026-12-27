package com.blockforge.chaoscraft.modes.devilsdream.attacks.unique;

import com.blockforge.chaoscraft.api.rig.*;

import static com.blockforge.chaoscraft.modes.devilsdream.attacks.display.Toys.*;

/**
 * The room keeps count of where you feel safe. Whichever quarter you have haunted most since the last
 * reckoning goes up in flames, so never grow fond of one. Seams between the quarters flare: hop them.
 */
final class FavouriteCorner extends Omen {
    private static final float HALF = 7;
    private static final float[][] MIDDLE = {{3.5f, 3.5f}, {3.5f, -3.5f}, {-3.5f, -3.5f}, {-3.5f, 3.5f}};
    private static final String[] RUGS = {"red_carpet", "blue_carpet", "yellow_carpet", "green_carpet"};

    private final float[] camp = new float[4];
    private final int[] burnsFrom = {-1000, -1000, -1000, -1000};
    private Bone[] rugs, fires, lamps;
    private Bone[] seams;
    private int reckonings, period, smoulder, first, taken;
    private boolean flares;

    @Override
    protected void build() {
        reckonings = count("reckonings");
        period = timed(stage.option("period-ticks"), 40);
        smoulder = Math.min(period - 8, Math.max(6, ticks(stage.option("smoulder-ticks"))));
        flares = stage.option("flares") >= 0.5f;
        first = Math.max(stage.warn(), lead()) + 8;
        hold(Fence.box(0, 0, HALF, HALF));

        rugs = bones(4);
        fires = bones(4);
        lamps = bones(4);
        for (int q = 0; q < 4; q++) {
            box(rugs[q], RUGS[q], 0, 0.04f, 0, 4.6f, 0.06f, 4.6f);
            for (int i = -1; i <= 1; i++) {
                for (int k = -1; k <= 1; k++) {
                    float tall = 1.2f + Math.floorMod(i * 2 + k, 3) * 0.35f;
                    box(fires[q], (i + k) % 2 == 0 ? "shroomlight" : "orange_stained_glass", i * 2.2f, tall / 2,
                            k * 2.2f, 0.7f, tall, 0.7f);
                }
            }
            // A bedpost in the outer corner of each quarter, with a lamp that warms as you linger
            float cx = Math.signum(MIDDLE[q][0]) * (HALF - 0.4f);
            float cz = Math.signum(MIDDLE[q][1]) * (HALF - 0.4f);
            box(rugs[q], "dark_oak_log", cx - MIDDLE[q][0], 1.6f, cz - MIDDLE[q][1], 0.5f, 3.2f, 0.5f);
            box(rugs[q], "dark_oak_planks", cx - MIDDLE[q][0], 3.3f, cz - MIDDLE[q][1], 0.8f, 0.2f, 0.8f);
            box(lamps[q], "shroomlight", 0, 0, 0, 0.6f, 0.6f, 0.6f);
        }
        seams = bones(2);
        for (Bone seam : seams) {
            box(seam, "crimson_hyphae", 0, 0.03f, 0, 0.22f, 0.06f, HALF * 2);
        }
    }

    @Override
    public int duration() {
        return first + (reckonings - 1) * period + smoulder + 24;
    }

    private static int quarter(float x, float z) {
        if (x >= 0) return z >= 0 ? 0 : 1;
        return z < 0 ? 2 : 3;
    }

    @Override
    protected void step(int t, Frame f) {
        for (Actor actor : stage.actors) camp[quarter(actor.pos.x, actor.pos.z)] += actor == stage.target ? 1.2f : 1;
        if (taken < reckonings && t == first + taken * period - lead()) {
            int hits = t + lead();
            int burns = fear().worst() >= 2 ? 2 : 1;
            for (int n = 0; n < burns; n++) {
                int most = -1;
                for (int q = 0; q < 4; q++) {
                    if (burnsFrom[q] != hits && (most < 0 || camp[q] > camp[most])) most = q;
                }
                burnsFrom[most] = hits;
                camp[most] = 0;
                threats.add(new Hit.Rect(MIDDLE[most][0], MIDDLE[most][1], 3.5f, 3.5f, 0, 0, 2.6f), hits, smoulder);
            }
            for (int q = 0; q < 4; q++) camp[q] *= 0.4f;
            f.sound("block.respawn_anchor.charge", 0, 1, 0, 3f, 0.6f);
            if (flares && taken > 0) {
                int flare = hits - period / 2;
                if (flare >= t + 16) {
                    threats.add(new Hit.Lane(0, -HALF, 0, HALF, 0.6f, 0, 0.45f), flare, 3);
                    threats.add(new Hit.Lane(-HALF, 0, HALF, 0, 0.6f, 0, 0.45f), flare, 3);
                }
            }
            taken++;
        }
        scene(t, f);
    }

    private void scene(int t, Frame f) {
        float rise = smooth(t / 24f);
        for (int q = 0; q < 4; q++) {
            float x = MIDDLE[q][0];
            float z = MIDDLE[q][1];
            put(f, rugs[q], x, -3.6f * (1 - rise), z);
            int since = t - burnsFrom[q];
            if (since >= -6 && since < smoulder) {
                float up = since < 0 ? (since + 6) / 6f : 1;
                put(f, fires[q], x, -1.6f * (1 - up), z).scale(1, 0.85f + sin(t * 0.7f + q) * 0.15f, 1);
                if (since % 8 == 0 && since >= 0) f.particle("FLAME", x, 0.8f, z, 40, 2.2f);
                if (since == 0) f.sound("item.firecharge.use", x, 1, z, 3f, 0.7f);
            } else {
                hide(f, fires[q]);
            }
            float fond = Math.min(1, camp[q] / period);
            Frame.State lamp = put(f, lamps[q], Math.signum(x) * (HALF - 0.4f), 3.75f, Math.signum(z) * (HALF - 0.4f))
                    .scale(0.3f + fond);
            if (rise < 1) lamp.hide();
        }
        put(f, seams[0], 0, -0.1f * (1 - rise), 0);
        put(f, seams[1], 0, -0.1f * (1 - rise), 0).rotY(PI / 2);
    }
}
