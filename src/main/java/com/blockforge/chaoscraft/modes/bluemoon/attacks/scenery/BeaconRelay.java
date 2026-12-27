package com.blockforge.chaoscraft.modes.bluemoon.attacks.scenery;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.bluemoon.attacks.display.MoonJob;

import java.util.ArrayList;
import java.util.List;

import static com.blockforge.chaoscraft.modes.bluemoon.attacks.display.MoonKit.*;

/**
 * The moon is being swallowed. Carry its last fire to the dead beacons before the dark is whole, hopping
 * the shadow wolves that run you down.
 */
final class BeaconRelay extends MoonJob {
    private static final float OUT = 10.5f, EDGE = 12.5f, HOME = 7f;
    private static final float[] ANGLES = {PI / 2, -PI / 2, PI, PI * 0.75f};

    private final List<float[]> wolves = new ArrayList<>();
    private Bone hearth, fire, moon, shade, woods;
    private Bone[] towers, lamps, rays;
    private Tasks.Carry[] loads;
    private float[][] spots;
    private int count, home, gap, nextWolf;
    private float pace;

    @Override
    protected void make() {
        count = Math.round(stage.option("beacons"));
        gap = ticks(stage.option("hound-gap-ticks"), 18);
        pace = 0.3f * clamp(stage.speed(), 0.8f, 1.25f);
        nextWolf = stage.warn() + 20;
        boolean flip = stage.random.nextBoolean();
        spots = new float[count][];
        loads = new Tasks.Carry[count];
        towers = new Bone[count];
        lamps = new Bone[count];
        rays = new Bone[count];
        for (int i = 0; i < count; i++) {
            float a = flip ? -ANGLES[i] : ANGLES[i];
            float x = sin(a) * OUT, z = cos(a) * OUT;
            spots[i] = new float[]{x, z};
            loads[i] = new Tasks.Carry(0, HOME, x, z);
            towers[i] = bone();
            towers[i].add(box("polished_blackstone", x, 0.25f, z, 1.8f, 0.5f, 1.8f).rotY(a));
            towers[i].add(box("cobbled_deepslate", x, 1.4f, z, 1f, 1.9f, 1f).rotY(a));
            towers[i].add(box("cobbled_deepslate", x, 2.9f, z, 0.8f, 1.1f, 0.8f).rotY(a + 0.4f));
            towers[i].add(box("polished_blackstone", x, 3.6f, z, 1.4f, 0.3f, 1.4f).rotY(a));
            for (int k = 0; k < 4; k++) {
                float q = a + PI / 4 + TAU * k / 4;
                towers[i].add(box("iron_chain", x + sin(q) * 0.7f, 4.2f, z + cos(q) * 0.7f, 0.5f, 0.9f, 0.5f));
            }
            towers[i].add(box("polished_blackstone", x, 4.75f, z, 1.4f, 0.25f, 1.4f).rotY(a));
            lamps[i] = bone();
            lamps[i].add(box("sea_lantern", x, 4.2f, z, 0.9f, 0.9f, 0.9f).rotY(a + PI / 4));
            rays[i] = bone();
            rays[i].add(box("light_blue_stained_glass", x, 11, z, 0.5f, 12, 0.5f));
        }
        hearth = bone();
        hearth.add(box("polished_blackstone", 0, 0.2f, HOME, 1.8f, 0.4f, 1.8f));
        hearth.add(box("polished_blackstone", 0, 0.2f, HOME, 1.8f, 0.38f, 1.8f).rotY(PI / 4));
        hearth.add(box("soul_campfire[lit=true]", 0, 0.75f, HOME, 1.2f, 0.8f, 1.2f));
        fire = bone();
        orb(fire, "light_blue_stained_glass", 0.45f, 0, 0, 0);
        fire.add(box("sea_lantern", 0, 0, 0, 0.3f, 0.3f, 0.3f).rotY(PI / 4).rotX(PI / 4));
        moon = bone();
        moon(moon, "sea_lantern", "calcite", 1.8f, 0, 0, 0);
        shade = bone();
        orb(shade, "black_concrete", 1.95f, 0, 0, 0);
        woods = bone();
        Frostland.trees(woods, stage.random, 14, 16);
    }

    @Override
    protected float yardRadius() {
        return 13;
    }

    @Override
    protected int window() {
        return count * 180 + 120;
    }

    @Override
    protected String task() {
        return "Carry the moonfire to the dead beacons!";
    }

    private float[] at(float[] wolf, int t) {
        float gone = (t - wolf[0] - 24) * pace;
        return new float[]{wolf[1] + wolf[3] * gone, wolf[2] + wolf[4] * gone};
    }

    @Override
    protected List<Hit> hazards(int t) {
        List<Hit> hits = new ArrayList<>();
        for (float[] wolf : wolves) {
            if (t < wolf[0] + 24 || (t - wolf[0] - 24) * pace > EDGE * 2) continue;
            float[] at = at(wolf, t);
            hits.add(new Hit.Circle(at[0], at[1], 0.6f, 0, 0.55f));
        }
        return hits;
    }

    @Override
    protected void work(int t, Frame f) {
        if (t >= nextWolf) {
            float a = stage.random.nextFloat() * TAU, x = sin(a) * EDGE, z = cos(a) * EDGE;
            float[] aim = Frostland.ahead(stage.target, 30, 11);
            float dx = aim[0] - x, dz = aim[1] - z, length = Math.max(0.1f, (float) Math.hypot(dx, dz));
            wolves.add(new float[]{t, x, z, dx / length, dz / length});
            nextWolf = t + gap;
            replan();
            f.sound("entity.wolf.growl", x, 1, z, 4f, 0.6f);
        }
        if (home >= count) return;
        Tasks.Carry load = loads[home];
        boolean held = load.held();
        load.update(stage.actors);
        if (!held && load.held()) f.sound("block.beacon.activate", load.x(), 2, load.z(), 4f, 1.6f);
        if (load.delivered()) {
            float x = spots[home][0], z = spots[home][1];
            home++;
            f.sound("block.beacon.power_select", x, 4, z, 6f, 1.1f);
            f.particle("END_ROD", x, 4.5f, z, 60, 1.2f);
            if (home < count) f.notice(home + " of " + count + " lit", GOLD);
        }
    }

    @Override
    protected boolean done() {
        return home >= count;
    }

    @Override
    protected void pose(int t, Frame f) {
        float rise = smooth(t / 26f);
        f.bone(woods).at(0, -5 * (1 - rise), 0);
        f.bone(hearth).at(0, -2 * (1 - rise), 0);
        for (int i = 0; i < count; i++) {
            f.bone(towers[i]).at(0, -6 * (1 - rise), 0);
            if (i < home) {
                f.bone(lamps[i]).at(0, 0, 0);
                f.bone(rays[i]).at(0, 0, 0);
                if (t % 6 == 0) f.particle("END_ROD", spots[i][0], 5.5f, spots[i][1], 4, 0.3f);
            } else {
                f.bone(lamps[i]).hide();
                f.bone(rays[i]).hide();
                if (i == home && t % 10 == 0) {
                    dustRing(f, GOLD, spots[i][0], 0.2f, spots[i][1], 1.8f, 20);
                    f.particle("SMOKE", spots[i][0], 4.3f, spots[i][1], 8, 0.3f);
                }
            }
        }
        if (home < count) {
            Tasks.Carry load = loads[home];
            float x = load.x(), z = load.z(), y = load.held() ? 3f : 1.7f + 0.2f * sin(t * 0.2);
            f.bone(fire).at(x, y, z).rotY(t * 0.15).scale(rise);
            f.particle("SOUL_FIRE_FLAME", x, y, z, 3, 0.25f);
            if (!load.held() && t % 8 == 0) dustRing(f, FROST, x, 0.15f, z, 1.3f, 16);
        } else f.bone(fire).hide();
        // The shadow creeps over the moon as time runs out
        float dark = succeeded() ? 0 : t < stage.warn() ? 0 : urgency();
        f.bone(moon).at(0, 13, 6 + 3 * (1 - rise));
        f.bone(shade).at(succeeded() ? 9 : 4.6f * (1 - dark), 13, 5.4f);
        int live = 0;
        for (int i = 0; i < wolves.size(); i++) {
            float[] wolf = wolves.get(i);
            float gone = (t - wolf[0] - 24) * pace;
            if (t < wolf[0] || gone > EDGE * 2 || succeeded() || live >= 10) continue;
            live++;
            float[] at = at(wolf, Math.max(t, (int) wolf[0] + 24));
            f.prop("wolf" + i, "mob:wolf", at[0], 0, at[1], heading(wolf[3], wolf[4]), 1.4f);
            if (t % 2 == 0) f.particle("SQUID_INK", at[0], 0.3f, at[1], 3, 0.3f);
            if (t % 4 == 0) f.dust(VIOLET, at[0], 1.1f, at[1], 2, 0.15f, 1.3f);
            if (t < wolf[0] + 24 && t % 4 == 0) {
                for (int k = 2; k < 12; k += 2) {
                    f.dust(VIOLET, wolf[1] + wolf[3] * k, 0.15f, wolf[2] + wolf[4] * k, 2, 0.15f, 1.2f);
                }
            }
        }
        if (t % 4 == 0) Frostland.flurry(f, stage.random, 13, 6);
        if (!succeeded() && t > stage.warn() && t % 60 == 0) f.sound("entity.wither.ambient", 0, 10, 8, 3f, 0.6f);
    }

    @Override
    protected Coach goal(int t, Actor me) {
        if (home >= count) return Coach.NONE;
        return loads[home].coach(me, "Take the moonfire", "Light the beacon");
    }
}
