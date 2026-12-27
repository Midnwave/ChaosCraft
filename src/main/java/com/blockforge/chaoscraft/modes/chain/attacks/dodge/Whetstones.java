package com.blockforge.chaoscraft.modes.chain.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

/**
 * Whetstones skid about the yard off its walls, low enough to hop, while one huge millstone that no jump
 * will clear rolls at you and turns on you again every time it hits a wall.
 */
public class Whetstones extends ZoneScript {
    private static final float HALF = 8;
    private static final int SPIN = 16;

    private int count, life;
    private int[] born;
    private float[][] wheel; // x, z, vx, vz once aimed
    private double[] edge;
    private Bone[] wheels;
    private Bone mill, walls;
    private float small, big, speed, millSpeed;
    private float mx, mz, mvx, mvz;
    private int millFrom = -1, millBorn;

    @Override
    protected void build() {
        count = Math.round(stage.option("wheels"));
        life = 150;
        small = 0.66f * stage.size();
        big = 1.5f * stage.size();
        speed = Math.max(0.37f, Math.min(0.46f, 0.39f * stage.speed()));
        millSpeed = stage.option("millstone-speed") * stage.speed();
        millBorn = stage.warn() + 30;
        born = new int[count];
        edge = new double[count];
        wheel = new float[count][];
        wheels = new Bone[count];
        double start = stage.random.nextDouble() * Math.PI * 2;
        for (int i = 0; i < count; i++) {
            born[i] = Math.max(0, stage.warn() - SPIN) + i * 30;
            edge[i] = start + i * 2.4 + stage.random.nextFloat() * 0.6;
            wheels[i] = bone();
            IronWorks.disc(wheels[i], "smooth_stone", small, 0.3f, 0.2f);
            IronWorks.disc(wheels[i], "andesite", small * 0.55f, 0.42f, 0.24f);
            for (int k = 0; k < 8; k++) {
                double a = Math.PI * k / 4;
                IronWorks.box(wheels[i], "iron_block", sin(a) * small, 0.2f, cos(a) * small, 0.16f, 0.14f, 0.4f).rotY(a + 0.6);
            }
            IronWorks.box(wheels[i], "netherite_block", 0, 0.45f, 0, 0.3f, 0.3f, 0.3f);
        }
        mill = bone();
        for (int k = 0; k < 14; k++) {
            double a = Math.PI * 2 * k / 14;
            IronWorks.box(mill, "stone_bricks", 0, sin(a) * big * 0.82f, cos(a) * big * 0.82f, 0.8f, big * 0.42f, big * 0.42f)
                    .rotX(-a);
        }
        for (int k = 0; k < 4; k++) {
            IronWorks.box(mill, "dark_oak_log", 0, 0, 0, 0.4f, big * 1.5f, 0.24f).rotX(Math.PI * k / 4);
        }
        IronWorks.box(mill, "netherite_block", 0, 0, 0, 1.7f, 0.45f, 0.45f);
        walls = bone();
        for (int s = 0; s < 4; s++) {
            double a = Math.PI / 2 * s;
            IronWorks.box(walls, "polished_blackstone_bricks", sin(a) * (HALF + 0.3f), 0.35f, cos(a) * (HALF + 0.3f),
                    HALF * 2 + 1.2f, 0.7f, 0.5f).rotY(a);
            IronWorks.box(walls, "iron_block", sin(a) * (HALF + 0.3f), 0.75f, cos(a) * (HALF + 0.3f), HALF * 2 + 1.2f, 0.12f,
                    0.6f).rotY(a);
        }
        rail(fence(0));
    }

    @Override
    public Fence fence(int t) {
        return Fence.box(0, 0, HALF - 1.1f, HALF - 1.1f);
    }

    @Override
    public int duration() {
        return born[count - 1] + life + 20;
    }

    /** A point that has travelled past the walls, bounced back between them. */
    private static float fold(float v, float half) {
        float range = half * 2;
        float u = (v + half) % (range * 2);
        if (u < 0) u += range * 2;
        return -half + (u <= range ? u : range * 2 - u);
    }

    private float[] at(int i, int t) {
        float since = Math.max(0, t - born[i] - SPIN);
        return new float[]{fold(wheel[i][0] + wheel[i][2] * since, HALF - small),
                fold(wheel[i][1] + wheel[i][3] * since, HALF - small)};
    }

    private float[] millAt(int t) {
        float since = Math.max(0, t - millFrom);
        return new float[]{fold(mx + mvx * since, HALF - big), fold(mz + mvz * since, HALF - big)};
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            if (wheel[i] == null || t < born[i] + SPIN || t >= born[i] + life) continue;
            float[] p = at(i, t);
            hits.add(new Hit.Circle(p[0], p[1], small, 0, 0.45f));
        }
        if (millFrom >= 0 && t >= millBorn + SPIN && t < duration() - 12) {
            float[] p = millAt(t);
            hits.add(new Hit.Circle(p[0], p[1], big * 0.8f, 0, 2.6f));
        }
        return hits;
    }

    private void aimMill(int t, float x, float z) {
        mx = x;
        mz = z;
        float dx = stage.target.pos.x - x;
        float dz = stage.target.pos.z - z;
        float d = Math.max(0.1f, (float) Math.hypot(dx, dz));
        mvx = dx / d * millSpeed;
        mvz = dz / d * millSpeed;
        millFrom = t;
        replan();
    }

    @Override
    protected void show(int t, Frame f) {
        int warn = stage.warn();
        f.bone(walls).at(0, -1 * (1 - smooth(t / (warn * 0.5f))), 0);
        for (int i = 0; i < count; i++) {
            if (t == born[i]) {
                float limit = HALF - small;
                float x = Math.max(-limit, Math.min(limit, sin(edge[i]) * 12));
                float z = Math.max(-limit, Math.min(limit, cos(edge[i]) * 12));
                float dx = stage.target.pos.x - x;
                float dz = stage.target.pos.z - z;
                float d = Math.max(0.1f, (float) Math.hypot(dx, dz));
                wheel[i] = new float[]{x, z, dx / d * speed, dz / d * speed};
                replan();
                f.sound("block.grindstone.use", x, 0, z, 3f, 1.3f);
            }
            Frame.State state = f.bone(wheels[i]);
            if (wheel[i] == null || t >= born[i] + life + 8) {
                state.hide();
                continue;
            }
            float[] p = at(i, t);
            float fade = 1 - smooth((t - born[i] - life) / 8f);
            state.at(p[0], 6 * (1 - smooth((t - born[i]) / 10f)), p[1]).rotY(t * 0.7).scale(fade);
            if (t % 3 == 0) f.particle("CRIT", p[0], 0.3f, p[1], 4, small);
        }
        Frame.State roll = f.bone(mill);
        if (t == millBorn) {
            float x = stage.target.pos.x > 0 ? -HALF + big : HALF - big;
            float z = stage.target.pos.z > 0 ? -HALF + big : HALF - big;
            aimMill(t + SPIN, x, z);
            f.sound("block.grindstone.use", x, 1, z, 3f, 0.5f);
            f.notice("The millstone cannot be jumped: get out of its way", 0xFF6040);
        }
        if (millFrom < 0 || t >= duration() - 6) {
            roll.hide();
        } else {
            float[] p = millAt(t);
            float[] q = millAt(t + 1);
            // Against a wall: turn and come at them again
            boolean wall = Math.abs(p[0]) > HALF - big - millSpeed || Math.abs(p[1]) > HALF - big - millSpeed;
            if (wall && t > millFrom + 20 && t > millBorn + SPIN) {
                aimMill(t, p[0], p[1]);
                q = millAt(t + 1);
                f.sound("block.anvil.land", p[0], 1, p[1], 3f, 0.5f);
                f.particle("CRIT", p[0], 1, p[1], 40, 1);
            }
            double yaw = Math.atan2(t < millFrom ? mvx : q[0] - p[0], t < millFrom ? mvz : q[1] - p[1]);
            float spin = Math.max(0, t - millBorn - SPIN) * millSpeed / big;
            roll.at(p[0], big + 8 * (1 - smooth((t - millBorn) / 12f)), p[1]).rotY(yaw).rotX(spin);
            if (t % 8 == 0 && t > millBorn + SPIN) f.sound("block.grindstone.use", p[0], 1, p[1], 2f, 0.6f);
            if (t % 3 == 0) f.particle("CAMPFIRE_COSY_SMOKE", p[0], 0.1f, p[1], 3, 0.6f);
        }
        if (t == 0) f.sound("block.chain.place", 0, 2, 0, 3f, 0.5f);
        if (t == Math.max(1, warn - 22)) f.notice("Hop the whetstones!", 0xFFA030);
    }

    /** Is a player there, that high, touched on a tick? */
    private boolean touched(int t, float x, float z, float air) {
        for (Hit hit : at(t)) {
            Hit.Circle c = (Hit.Circle) hit;
            if (air < c.yMax() && Math.hypot(x - c.x(), z - c.z()) <= c.radius() + Actor.RADIUS + 0.05) return true;
        }
        return false;
    }

    /** How long a player walking to a spot lasts, hopping what comes under them; and the hop for now. */
    private int lasts(Actor me, int t, float toX, float toZ, boolean[] hopNow) {
        float x = me.pos.x;
        float z = me.pos.z;
        float air = me.air;
        // Falling or rising is not told apart, so a player in the air is taken to be on the way down
        float rise = air > 0 ? -0.2f : 0;
        for (int k = 0; k < 40; k++) {
            float dx = toX - x;
            float dz = toZ - z;
            float d = (float) Math.hypot(dx, dz);
            float step = d > 0.28f ? 0.28f / d : 1;
            boolean hop = false;
            if (air <= 0.001f && !touched(t + k, x + dx * step, z + dz * step, 0.5f)) {
                for (int ahead = 0; ahead <= 2 && !hop; ahead++) {
                    float go = d < 0.01f ? 0 : Math.min(d, 0.28f * (ahead + 1)) / d;
                    hop = touched(t + k + ahead, x + dx * go, z + dz * go, 0);
                }
            }
            if (k == 0) hopNow[0] = hop;
            x += dx * step;
            z += dz * step;
            if (hop) rise = 0.42f;
            if (rise != 0 || air > 0) {
                air = Math.max(0, air + rise);
                rise = air == 0 ? 0 : (rise - 0.08f) * 0.98f;
            }
            if (touched(t + k, x, z, air)) return k;
        }
        return 40;
    }

    @Override
    public Coach coach(int t, Actor me) {
        float limit = HALF - 1.2f;
        boolean[] hop = new boolean[1];
        boolean[] bestHop = new boolean[1];
        float bestX = me.pos.x;
        float bestZ = me.pos.z;
        float best = -1e9f;
        for (float r = 0; r <= 6; r += 1.5f) {
            for (int i = 0; i < (r == 0 ? 1 : 16); i++) {
                double a = Math.PI * 2 * i / 16;
                float x = me.pos.x + sin(a) * r;
                float z = me.pos.z + cos(a) * r;
                if (r > 0 && (Math.abs(x) > limit || Math.abs(z) > limit)) continue;
                float score = lasts(me, t, x, z, hop) * 100 - r - (float) Math.hypot(x, z) * 0.6f;
                if (score > best) {
                    best = score;
                    bestX = x;
                    bestZ = z;
                    bestHop[0] = hop[0];
                }
            }
        }
        Coach coach = Coach.run(bestX, bestZ, "Stay clear and hop the small ones");
        return bestHop[0] ? coach.andJump() : coach;
    }
    @Override
    public int immunityTicks() {
        return 16;
    }
}
