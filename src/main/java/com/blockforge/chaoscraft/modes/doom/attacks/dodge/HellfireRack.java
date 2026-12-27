package com.blockforge.chaoscraft.modes.doom.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

/**
 * A rocket truck rolls up and empties its rack in volleys. Each rocket marks its circle while it is
 * still in the air, and one is always meant for wherever you are heading.
 */
public class HellfireRack extends DoomZones {
    private static final float TRUCK = 13;

    private Bone truck, rack;
    private Bone[][] rockets, marks;
    private float[][][] spots;

    @Override
    protected void build() {
        int volleys = Math.round(stage.option("volleys"));
        int count = Math.round(stage.option("rockets"));
        // Never more than two volleys are in the air, so two sets of rockets serve them all
        rockets = new Bone[2][count];
        marks = new Bone[2][count];
        spots = new float[volleys][][];
        float s = stage.size();

        truck = bone();
        truck.add(Kit.block("green_terracotta", 0, 1.3f, 0.3f, 2.6f, 0.7f, 4.6f));
        truck.add(Kit.block("green_terracotta", 0, 2.3f, -1.5f, 2.6f, 1.4f, 1.4f));
        truck.add(Kit.block("black_stained_glass", 0, 2.55f, -2.25f, 2.2f, 0.7f, 0.15f));
        truck.add(Kit.block("yellow_concrete", 0, 1.3f, -2.05f, 2.7f, 0.25f, 0.15f));
        for (float x : new float[]{-1.4f, 1.4f}) {
            for (float z : new float[]{-1.5f, 0.6f, 2.1f}) {
                truck.add(Kit.block("coal_block", x, 0.6f, z, 0.45f, 1.1f, 1.1f));
                truck.add(Kit.block("coal_block", x, 0.6f, z, 0.44f, 1.1f, 1.1f).rotX(Math.PI / 4));
                truck.add(Kit.block("iron_block", x * 1.18f, 0.6f, z, 0.1f, 0.35f, 0.35f));
            }
        }
        rack = bone();
        for (int row = 0; row < 3; row++) {
            for (int col = -2; col <= 2; col++) {
                rack.add(Kit.block("polished_basalt[axis=z]", col * 0.52f, row * 0.45f, 0, 0.42f, 0.38f, 2.6f));
                rack.add(Kit.block("red_concrete", col * 0.52f, row * 0.45f, -1.35f, 0.24f, 0.24f, 0.2f));
            }
        }
        for (int v = 0; v < 2; v++) {
            for (int i = 0; i < count; i++) {
                Bone rocket = bone();
                rocket.add(Kit.block("iron_block", 0, 0, 0, 0.38f, 0.38f, 1.6f));
                rocket.add(Kit.block("red_concrete", 0, 0, 0.95f, 0.3f, 0.3f, 0.4f).rotZ(Math.PI / 4));
                rocket.add(Kit.block("red_nether_bricks", 0, 0, -0.75f, 0.9f, 0.08f, 0.35f));
                rocket.add(Kit.block("red_nether_bricks", 0, 0, -0.75f, 0.08f, 0.9f, 0.35f));
                rocket.add(Kit.block("shroomlight", 0, 0, -1.0f, 0.28f, 0.28f, 0.3f));
                rockets[v][i] = rocket;
                Bone mark = bone();
                for (int k = 0; k < 4; k++) {
                    double a = Math.PI / 2 * k;
                    mark.add(Kit.block("red_concrete", sin(a) * 1.4f * s, 0.06f, cos(a) * 1.4f * s, 0.7f, 0.1f, 0.18f).rotY(a));
                    mark.add(Kit.block("yellow_concrete", sin(a) * 0.55f * s, 0.06f, cos(a) * 0.55f * s, 0.14f, 0.1f, 0.7f * s).rotY(a));
                }
                marks[v][i] = mark;
            }
        }
        rail(fence(0));
    }

    @Override
    public Fence fence(int t) {
        return Fence.circle(0, 0, 8.5f);
    }

    private int fires(int v) {
        return Math.max(1, stage.warn() - 20) + v * ticks(34);
    }

    private int flight() {
        return ticks(30);
    }

    private int lands(int v, int i) {
        return fires(v) + flight() + i;
    }

    @Override
    public int duration() {
        return lands(spots.length - 1, rockets[0].length) + 14;
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        for (int v = 0; v < spots.length; v++) {
            if (spots[v] == null) continue;
            for (int i = 0; i < spots[v].length; i++) {
                if (t >= lands(v, i) && t < lands(v, i) + 2) {
                    hits.add(new Hit.Circle(spots[v][i][0], spots[v][i][1], 1.6f * stage.size(), 0, 3));
                }
            }
        }
        return hits;
    }

    private void aim(int v) {
        Actor who = stage.target;
        float[][] chosen = new float[rockets[0].length][];
        chosen[0] = Kit.within(who.pos.x + who.velocity.x * 16, who.pos.z + who.velocity.z * 16, 0, 0, 8);
        for (int i = 1; i < chosen.length; i++) {
            float[] spot = null;
            for (int tries = 0; tries < 40; tries++) {
                double a = stage.random.nextDouble() * Kit.TAU;
                float d = 2.4f + stage.random.nextFloat() * 3.2f;
                float[] probe = Kit.within(chosen[0][0] + sin(a) * d, chosen[0][1] + cos(a) * d, 0, 0, 8.5f);
                boolean clear = true;
                for (int j = 0; j < i; j++) {
                    clear &= Math.hypot(probe[0] - chosen[j][0], probe[1] - chosen[j][1]) >= 2.4;
                }
                spot = probe;
                if (clear) break;
            }
            chosen[i] = spot;
        }
        spots[v] = chosen;
    }

    @Override
    protected void draw(int t, Frame f) {
        float roll = 1 - smooth(t / 18f);
        float z = TRUCK + roll * 7;
        put(f, truck, 0, 0, z);
        float lift = smooth((t - 10) / 10f);
        put(f, rack, 0, 2.3f + lift * 0.8f, z + 1.0f).rotX(lift * 0.55);
        if (t == 0) {
            sound(f, "block.piston.extend", 0, TRUCK, 3f, 0.5f);
            sound(f, "entity.minecart.riding", 0, TRUCK, 3f, 0.6f);
        }
        for (int v = 0; v < spots.length; v++) {
            if (t == fires(v)) {
                aim(v);
                replan();
                sound(f, "entity.firework_rocket.launch", 0, z, 3f, 0.6f);
                sound(f, "item.firecharge.use", 0, z, 3f, 0.7f);
                burst(f, "CAMPFIRE_COSY_SMOKE", 0, 3, z + 2.5f, 20, 1.2f);
            }
        }
        for (int set = 0; set < 2; set++) {
            // The latest volley fired that uses this set
            int v = set;
            while (v + 2 < spots.length && t >= fires(v + 2)) v += 2;
            for (int i = 0; i < rockets[set].length; i++) {
                Frame.State rocket = put(f, rockets[set][i], 0, 0, 0);
                Frame.State mark = put(f, marks[set][i], 0, 0, 0);
                if (v >= spots.length) {
                    rocket.hide();
                    mark.hide();
                    continue;
                }
                int since = t - fires(v) - i;
                if (spots[v] == null || since < 0 || t >= lands(v, i) + 2) {
                    rocket.hide();
                    mark.hide();
                    continue;
                }
                float u = clamp01(since / (float) flight());
                float[] to = spots[v][i];
                float fromX = (i % 5 - 2) * 0.52f, fromY = 3.4f + (i / 5) * 0.45f;
                float x = lerp(fromX, to[0], u), zz = lerp(TRUCK, to[1], u);
                float y = lerp(fromY, 0.3f, u) + 4 * u * (1 - u) * 11;
                float dy = (0.3f - fromY) + 44 * (1 - 2 * u);
                float dx = to[0] - fromX, dz = to[1] - TRUCK;
                rocket.pos.set(x, ground + y, zz);
                rocket.rotY(Kit.angle(dx, dz)).rotX(-Math.atan2(dy, Math.hypot(dx, dz)));
                mark.pos.set(to[0], ground, to[1]);
                mark.rotY(since * 0.12);
                if (since % 2 == 0) burst(f, "LARGE_SMOKE", x, y, zz, 1, 0.1f);
                if (t == lands(v, i)) {
                    sound(f, "entity.generic.explode", to[0], to[1], 2f, 1.1f + i * 0.05f);
                    burst(f, "EXPLOSION", to[0], 0.5f, to[1], 4, 0.7f);
                    burst(f, "FLAME", to[0], 0.3f, to[1], 20, 0.9f);
                }
            }
        }
    }

    @Override
    public int immunityTicks() {
        return 12;
    }
}
