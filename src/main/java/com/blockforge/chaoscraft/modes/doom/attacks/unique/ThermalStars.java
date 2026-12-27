package com.blockforge.chaoscraft.modes.doom.attacks.unique;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.doom.attacks.display.DoomJob;

import java.util.ArrayList;
import java.util.List;

import static com.blockforge.chaoscraft.modes.doom.attacks.display.DoomParts.*;

/**
 * Frost stars hang high over the steam vents, far out of jumping reach. Be standing on the vent when it
 * blows and ride the blast up to one, stepping off now and then as ash comes down on your head.
 */
class ThermalStars extends DoomJob {
    private static final float RING = 5.5f;
    private static final float VENT = 1.2f;
    private static final float STAR = 3.0f;

    private Bone[] vents, plumes;
    private Bone star;
    private int count, need, got, at;
    private float[][] spot;
    private int since;
    private final List<float[]> clods = new ArrayList<>();

    @Override
    protected void make() {
        count = Math.round(stage.option("vents"));
        need = Math.round(stage.option("stars"));
        vents = new Bone[count];
        plumes = new Bone[count];
        spot = new float[count][];
        float turn = stage.random.nextFloat() * TAU;
        for (int i = 0; i < count; i++) {
            spot[i] = around(i, count, RING, turn);
            vents[i] = bone();
            band(vents[i], "waxed_weathered_copper", VENT, 12, 0.36f, 0.3f, 0.15f);
            add(vents[i], Shapes.disc("black_concrete", VENT * 0.85f, 0.08f, 0.06f, 3));
            for (int d = -1; d <= 1; d++) vents[i].add(block("iron_bars", d * 0.55f, 0.18f, 0, 0.14f, 0.1f, 1.9f));
            plumes[i] = bone();
            plumes[i].add(block("white_stained_glass", 0, 1.3f, 0, 1.1f, 2.6f, 1.1f));
            plumes[i].add(block("white_stained_glass", 0, 1.1f, 0, 1.3f, 2.2f, 1.3f).rotY(PI / 4));
        }
        star = bone();
        ball(star, "packed_ice", 0.4f, 0, 0, 0);
        star.add(block("sea_lantern", 0, 0, 0, 0.3f, 1.4f, 0.3f));
        star.add(block("sea_lantern", 0, 0, 0, 1.4f, 0.3f, 0.3f));
        star.add(block("sea_lantern", 0, 0, 0, 0.3f, 0.3f, 1.4f));
        at = stage.random.nextInt(count);
    }

    @Override
    protected float yardRadius() {
        return 12;
    }

    private int every() {
        return Math.max(34, ticks(stage.option("blow-every")));
    }

    private int blow(int j) {
        return stage.warn() + 16 + j * every();
    }

    @Override
    protected int window() {
        // Running from vent to vent takes as long as ever however fast the blows come
        return need * (Math.round(stage.option("blow-every")) + 90) + 120;
    }

    @Override
    protected String task() {
        return "Ride the vents up to the frost stars!";
    }

    @Override
    protected boolean done() {
        return got >= need;
    }

    private float clod() {
        return Brands.limit(1.6f * stage.size(), 1.3f, 2.2f);
    }

    @Override
    protected List<Hit> hazard(int t) {
        List<Hit> hits = new ArrayList<>();
        for (float[] c : clods) {
            if (t >= c[2] && t < c[2] + 3) hits.add(new Hit.Circle(c[0], c[1], clod(), 0, 1.5f));
        }
        return hits;
    }

    @Override
    protected void work(int t, Frame f) {
        for (int j = 0; blow(j) <= t + 30; j++) {
            // After every other blow, ash comes down where you are
            int lands = blow(j) + 30;
            if (j % 2 == 0 && t == lands - 28) {
                clods.add(new float[]{stage.target.pos.x, stage.target.pos.z, lands});
                f.sound("entity.blaze.ambient", stage.target.pos.x, 6, stage.target.pos.z, 3f, 0.5f);
            }
            if (t == blow(j)) {
                for (int i = 0; i < count; i++) {
                    f.push(spot[i][0], spot[i][1], VENT, 0, 0.66f, 0);
                    f.sound("entity.breeze.shoot", spot[i][0], 1, spot[i][1], 3f, 0.6f);
                    f.particle("CLOUD", spot[i][0], 1.2f, spot[i][1], 30, 0.7f);
                }
            }
        }
        if (t < since + 6 || t < stage.warn()) return;
        for (Actor actor : stage.actors) {
            if (got >= need || actor.air < 1.4f || actor.distanceXZ(spot[at][0], spot[at][1]) > VENT + 0.2f) continue;
            got++;
            since = t;
            f.sound("block.amethyst_block.chime", spot[at][0], STAR, spot[at][1], 4f, 1.2f);
            f.particle("SNOWFLAKE", spot[at][0], STAR, spot[at][1], 50, 0.8f);
            f.particle("END_ROD", spot[at][0], STAR, spot[at][1], 16, 0.5f);
            if (got % 2 == 0) stage.release(actor);
            at = (at + 1 + stage.random.nextInt(count - 1)) % count;
            break;
        }
    }

    @Override
    protected void draw(int t, Frame f) {
        float rise = smooth(t / 20f);
        int next = 0;
        while (blow(next) < t - 10) next++;
        int left = blow(next) - t;
        for (int i = 0; i < count; i++) {
            f.bone(vents[i]).at(spot[i][0], -0.5f * (1 - rise), spot[i][1]);
            Frame.State plume = f.bone(plumes[i]).at(spot[i][0], 0.2f, spot[i][1]);
            if (left > 0 || left < -8 || succeeded() || t >= deadline()) plume.hide();
            else plume.scale(1 + left * -0.02f, 0.5f - left * 0.12f, 1 - left * 0.02f);
            if (!succeeded() && t < deadline()) {
                if (left > 0 && left <= 14 && t % 2 == 0) {
                    f.particle("SMOKE", spot[i][0], 0.4f, spot[i][1], 8, 0.5f);
                    halo(f, 0xFFFFFF, spot[i][0], spot[i][1], VENT * left / 14f, 0.4f, 10);
                }
                if (left > 0 && left % 7 == 0 && left <= 21) {
                    f.sound("block.note_block.hat", spot[i][0], 1, spot[i][1], 2f, 1.8f - left / 30f);
                }
            }
        }
        Frame.State hung = f.bone(star).at(spot[at][0], STAR + 0.6f + sin(t * 0.15) * 0.1f, spot[at][1]).rotY(t * 0.08);
        if (succeeded() || got >= need) hung.hide();
        else {
            hung.scale(rise * smooth((t - since) / 6f));
            if (t % 3 == 0) f.particle("SNOWFLAKE", spot[at][0], STAR + 0.3f, spot[at][1], 3, 0.6f);
            if (t % 6 == 0) {
                for (float y = 0.6f; y < STAR; y += 0.6f) f.dust(Brands.COOL, spot[at][0], y, spot[at][1], 1, 0, 1f);
            }
        }
        for (float[] c : clods) {
            int to = (int) c[2] - t;
            if (to > 0 && to <= 22) {
                f.prop("clod" + (int) c[2] % 7, "item:magma_cream", c[0], 0.5f + to * 0.45f, c[1], t * 0.3f, 2.6f);
            }
            if (to == 0) {
                f.sound("block.gravel.break", c[0], 0.5f, c[1], 4f, 0.5f);
                f.particle("LARGE_SMOKE", c[0], 0.5f, c[1], 24, 0.9f);
                f.particle("LAVA", c[0], 0.3f, c[1], 8, 0.8f);
            }
        }
    }

    @Override
    protected Coach job(int t, Actor me) {
        float x = spot[at][0], z = spot[at][1];
        Coach go = Coach.run(x, z, "Onto the vent under the star").lookingAt(0, 0);
        return me.air > 0.3f ? Coach.go(x, z, "Ride it up!") : go;
    }
}
