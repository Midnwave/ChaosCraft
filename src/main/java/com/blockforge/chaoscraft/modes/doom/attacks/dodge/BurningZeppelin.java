package com.blockforge.chaoscraft.modes.doom.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

/**
 * A dying airship drifts overhead while burning oil rains down everywhere else. Its hull is the only
 * shelter: walk with it, and keep out from under the holes where fire drips through.
 */
public class BurningZeppelin extends DoomZones {
    private static final float HEIGHT = 7.5f;

    private Bone hull, leftProp, rightProp;
    private Bone[] drips;
    private float[] pathX, pathZ;

    @Override
    protected void build() {
        int length = duration() + 60;
        pathX = new float[length];
        pathZ = new float[length];
        double heading = stage.random.nextDouble() * Kit.TAU;
        double wanted = heading;
        float pace = stage.option("drift-speed") * stage.speed();
        float x = 0, z = 0;
        for (int t = 0; t < length; t++) {
            if (t > stage.warn() && (t - stage.warn()) % 34 == 0) {
                wanted = heading + (stage.random.nextBoolean() ? 1 : -1) * (0.7 + stage.random.nextDouble());
                if (Math.hypot(x, z) > 6) wanted = Math.atan2(-x, -z);
            }
            heading += Math.max(-0.07, Math.min(0.07, wrap(wanted - heading)));
            if (t > stage.warn()) {
                x += sin(heading) * pace;
                z += cos(heading) * pace;
            }
            pathX[t] = x;
            pathZ[t] = z;
        }

        float r = radius();
        hull = bone();
        for (int i = -4; i <= 4; i++) {
            float wide = r * 2 * (float) Math.sqrt(1 - (i * i) / 22.0);
            float deep = r * 2 / 9f + 0.1f;
            hull.add(Kit.block(i % 2 == 0 ? "stripped_crimson_hyphae" : "brown_terracotta", 0, 0, i * r / 4.6f, wide * 0.96f, 1.5f, deep));
            hull.add(Kit.block("blackstone", 0, 0.95f, i * r / 4.6f, wide * 0.6f, 0.5f, deep));
            hull.add(Kit.block("iron_block", 0, -0.55f, i * r / 4.6f, wide, 0.18f, 0.2f));
        }
        hull.add(Kit.block("polished_blackstone_bricks", 0, -1.5f, 0.4f, 1.8f, 1.2f, 3));
        hull.add(Kit.block("yellow_stained_glass", 0, -1.4f, 2.0f, 1.6f, 0.7f, 0.3f));
        for (float side : new float[]{-1, 1}) {
            hull.add(Kit.block("red_nether_bricks", side * r * 0.9f, 0.4f, -r * 0.85f, 1.6f, 0.2f, 1.4f).rotZ(side * 0.3));
            hull.add(Kit.block("iron_block", side * r * 0.75f, -1.1f, -0.5f, 1.2f, 0.25f, 0.25f));
        }
        hull.add(Kit.block("red_nether_bricks", 0, 1.8f, -r * 0.85f, 0.2f, 1.8f, 1.4f));
        hull.add(Kit.block("magma_block", r * 0.35f, 1.1f, r * 0.3f, 1.3f, 0.5f, 1.3f).rotY(0.6));
        hull.add(Kit.block("magma_block", -r * 0.4f, 0.9f, -r * 0.35f, 1.1f, 0.6f, 1.1f).rotY(0.3));
        leftProp = prop();
        rightProp = prop();
        drips = new Bone[2];
        for (int k = 0; k < drips.length; k++) {
            drips[k] = bone();
            drips[k].add(Kit.block("magma_block", 0, HEIGHT - 0.85f, 0, 1.3f, 0.3f, 1.3f).glow(0xFF5500));
            drips[k].add(Kit.block("magma_block", 0, HEIGHT - 0.85f, 0, 1.3f, 0.28f, 1.3f).rotY(Math.PI / 4));
        }
    }

    private Bone prop() {
        Bone prop = bone();
        prop.add(Kit.block("netherite_block", 0, 0, 0, 0.35f, 0.35f, 0.6f));
        prop.add(Kit.block("iron_block", 0, 0, -0.3f, 0.2f, 2.4f, 0.1f));
        prop.add(Kit.block("iron_block", 0, 0, -0.3f, 2.4f, 0.2f, 0.1f));
        return prop;
    }

    private float radius() {
        return Math.max(3.8f, 4.6f * stage.size());
    }

    @Override
    public int duration() {
        return stage.warn() + Math.round(stage.option("active-ticks"));
    }

    private float[] drip(int k, int t) {
        double a = k * Math.PI + ((t - stage.warn()) / 40) * 2.1;
        int at = Math.min(t, pathX.length - 1);
        float out = radius() * 0.5f;
        return new float[]{pathX[at] + sin(a) * out, pathZ[at] + cos(a) * out};
    }

    private boolean dripping(int t) {
        int phase = (t - stage.warn()) % 40;
        return t >= stage.warn() && phase >= 24 && phase < 31;
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        int at = Math.min(t, pathX.length - 1);
        hits.add(Hit.outside(pathX[at], pathZ[at], radius(), 0, 4));
        for (int k = 0; k < 2; k++) {
            if (!dripping(t)) continue;
            float[] spot = drip(k, t);
            hits.add(new Hit.Circle(spot[0], spot[1], 1.2f * stage.size(), 0, 3));
        }
        return hits;
    }

    @Override
    protected void draw(int t, Frame f) {
        float x = pathX[t], z = pathZ[t];
        float rise = smooth(t / 20f);
        float y = HEIGHT + (1 - rise) * 9 + sin(t * 0.07) * 0.2f;
        float yaw = t < pathX.length - 1 ? Kit.angle(pathX[Math.min(t + 20, pathX.length - 1)] - x,
                pathZ[Math.min(t + 20, pathZ.length - 1)] - z) : 0;
        put(f, hull, x, y, z).rotY(yaw);
        float r = radius();
        put(f, leftProp, x + cos(yaw) * r * 0.75f - sin(yaw) * 0.9f, y - 1.1f, z - sin(yaw) * r * 0.75f - cos(yaw) * 0.9f)
                .rotY(yaw).rotZ(t * 1.1);
        put(f, rightProp, x - cos(yaw) * r * 0.75f - sin(yaw) * 0.9f, y - 1.1f, z + sin(yaw) * r * 0.75f - cos(yaw) * 0.9f)
                .rotY(yaw).rotZ(-t * 1.1);
        for (int k = 0; k < 2; k++) {
            float[] spot = drip(k, t);
            Frame.State hole = put(f, drips[k], spot[0], y - HEIGHT, spot[1]);
            int phase = Math.floorMod(t - stage.warn(), 40);
            if (t < stage.warn() || phase < 10) hole.hide();
            if (t >= stage.warn() && phase >= 12 && phase < 31) {
                burst(f, dripping(t) ? "FLAME" : "DRIPPING_LAVA", spot[0], dripping(t) ? 1 : 4, spot[1],
                        dripping(t) ? 25 : 4, dripping(t) ? 0.6f : 0.5f);
                if (dripping(t)) burst(f, "FALLING_LAVA", spot[0], 4, spot[1], 8, 0.5f);
            }
            if (t >= stage.warn() && phase == 24) sound(f, "item.bucket.empty_lava", spot[0], spot[1], 2f, 0.8f);
        }
        // The edge of the shelter, then the burning rain outside it
        if (t % 3 == 0) {
            for (int i = 0; i < 28; i++) {
                double a = Kit.TAU * i / 28 + t * 0.02;
                dust(f, 0xFFCC22, x + sin(a) * r, 0.2f, z + cos(a) * r, 1, 0, 1.3f);
            }
        }
        if (t >= stage.warn() - 10) {
            for (int i = 0; i < 18; i++) {
                double a = stage.random.nextDouble() * Kit.TAU;
                float d = r + 0.3f + stage.random.nextFloat() * 8;
                burst(f, i % 3 == 0 ? "LAVA" : "FALLING_LAVA", x + sin(a) * d, 1 + stage.random.nextFloat() * 4,
                        z + cos(a) * d, 1, 0.4f);
            }
        }
        if (t % 12 == 0) {
            sound(f, "block.blastfurnace.fire_crackle", x, z, 3f, 0.6f);
            sound(f, "block.fire.ambient", stage.target.pos.x, stage.target.pos.z, 1.5f, 0.7f);
        }
        if (t == 0) {
            sound(f, "item.goat_horn.sound_2", x, z, 3f, 0.6f);
            f.notice("Stay under the hull!", 0xFFAA33);
        }
    }

    @Override
    public int immunityTicks() {
        return 14;
    }

    @Override
    protected int warningColour() {
        return 0xFF8800;
    }
}
