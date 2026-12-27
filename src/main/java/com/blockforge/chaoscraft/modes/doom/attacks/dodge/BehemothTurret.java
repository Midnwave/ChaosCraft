package com.blockforge.chaoscraft.modes.doom.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;

/**
 * A wrecked war machine still has one working flame gun, and it swings after you. Run circles round
 * it, weaving between the burning wrecks, and do not stop when it reloads: that is when it lobs a
 * shell at your feet.
 */
public class BehemothTurret extends DoomScript {
    private static final float TZ = 3;
    private static final float[][] PLACES = {
            {Kit.PI + 0.85f, 2.9f}, {Kit.PI - 0.85f, 5.2f}, {0.85f, 5.2f}, {-0.85f, 2.9f}, {Kit.PI / 2, 5.2f}};

    private Bone hull, head, flame, shell, scorch;
    private Bone[] wrecks;
    private float[][] spots;
    private float theta, shellX, shellZ;
    private boolean lobbed;
    // Distances to circle at; zero means close in, swinging wide of the wrecks that sit close
    private static final float[] RINGS = {0, 2.9f, 3.8f, 4.9f, 5.7f};
    private static final int HORIZON = 70;
    private int side = 1;
    private float radius;

    @Override
    protected void build() {
        int count = Math.round(stage.option("wrecks"));
        float mirror = stage.random.nextBoolean() ? 1 : -1;
        spots = new float[count][];
        wrecks = new Bone[count];
        float w = wreckRadius();
        for (int i = 0; i < count; i++) {
            float angle = PLACES[i][0] * mirror;
            spots[i] = new float[]{sin(angle) * PLACES[i][1], TZ + cos(angle) * PLACES[i][1]};
            Bone wreck = bone();
            wreck.add(Kit.block("coal_block", 0, 0.4f, 0, w * 1.4f, 0.8f, w * 1.2f).rotY(0.4));
            wreck.add(Kit.block("blackstone", 0.2f, 1.0f, -0.1f, w * 0.9f, 0.5f, w * 0.8f).rotY(1.1).rotZ(0.2));
            wreck.add(Kit.block("iron_block", -w * 0.6f, 0.5f, w * 0.5f, 0.2f, 1.3f, 0.2f).rotZ(0.8));
            wreck.add(Kit.block("magma_block", -0.1f, 0.7f, 0.1f, w * 0.8f, 0.3f, w * 0.9f).rotY(0.9));
            wreck.add(Kit.block("polished_basalt[axis=x]", 0.3f, 1.25f, 0.2f, w * 1.5f, 0.3f, 0.3f).rotY(0.5).rotZ(-0.25));
            wrecks[i] = wreck;
        }
        theta = Kit.PI + 0.6f * Kit.PI * (stage.random.nextBoolean() ? 1 : -1);

        hull = bone();
        for (float x : new float[]{-1.35f, 1.35f}) {
            hull.add(Kit.block("blackstone", x, 0.45f, 0, 0.8f, 0.9f, 3.4f));
            for (int i = -2; i <= 2; i++) {
                hull.add(Kit.block("netherite_block", x, 0.45f, i * 0.72f, 0.9f, 0.6f, 0.6f).rotX(Math.PI / 4));
            }
        }
        hull.add(Kit.block("polished_blackstone_bricks", 0, 0.9f, 0, 2.2f, 0.9f, 2.8f));
        hull.add(Kit.block("cracked_polished_blackstone_bricks", 0, 1.45f, -0.9f, 1.8f, 0.3f, 0.9f));
        hull.add(Kit.block("iron_block", 0, 1.1f, 1.55f, 2.0f, 0.3f, 0.3f));

        head = bone();
        head.add(Kit.block("netherite_block", 0, 2.0f, 0, 1.6f, 0.9f, 1.6f));
        head.add(Kit.block("netherite_block", 0, 1.98f, 0, 1.55f, 0.88f, 1.55f).rotY(Math.PI / 4));
        head.add(Kit.block("polished_basalt[axis=z]", 0, 1.8f, 1.4f, 0.45f, 0.45f, 1.9f));
        head.add(Kit.block("iron_block", 0, 1.8f, 2.35f, 0.65f, 0.65f, 0.35f));
        head.add(Kit.block("shroomlight", 0, 1.8f, 2.55f, 0.3f, 0.3f, 0.15f));
        for (float x : new float[]{-0.45f, 0.45f}) {
            head.add(Kit.block("red_concrete", x, 2.1f, -1.0f, 0.55f, 1.0f, 0.7f));
            head.add(Kit.block("iron_block", x, 2.7f, -1.0f, 0.2f, 0.2f, 0.2f));
        }
        head.add(Kit.block("redstone_block", 0, 2.6f, 0.3f, 0.35f, 0.3f, 0.35f).glow(0xFF2200));

        flame = bone();
        float wide = (float) Math.tan(half());
        for (int i = 0; i < 9; i++) {
            float d = 2.6f + i * 1.35f;
            float w2 = d * wide * 2;
            flame.add(Kit.block("orange_stained_glass", 0, 0.75f + i % 2 * 0.3f, d, w2 * 0.9f, 1.1f, 1.2f).rotY(i % 2 == 0 ? 0.25 : -0.25));
            flame.add(Kit.block(i % 3 == 2 ? "shroomlight" : "magma_block", (i % 2 == 0 ? 0.25f : -0.25f) * w2, 0.5f + i % 3 * 0.45f, d,
                    0.5f, 0.5f, 0.6f).rotZ(i).rotY(i * 0.8));
            flame.add(Kit.block("yellow_stained_glass", 0, 1.5f, d + 0.6f, w2 * 0.45f, 0.5f, 0.7f));
        }
        shell = bone();
        Kit.ball(shell, "coal_block", 0.55f, 0);
        shell.add(Kit.block("magma_block", 0, 0.5f, 0, 0.4f, 0.5f, 0.4f));
        scorch = bone();
        for (int i = 0; i < 4; i++) {
            scorch.add(Kit.block("red_stained_glass", 0, 0.05f + i * 0.004f, 0, 3.4f, 0.08f, 0.5f).rotY(i * Math.PI / 4));
        }
        rail(fence(0));
    }

    @Override
    public Fence fence(int t) {
        return Fence.circle(0, 0, 9);
    }

    /** Never so fast that running round it stops working. */
    private float turnRate() {
        return Math.min(0.058f, stage.option("turn-rate") * stage.speed());
    }

    private float half() {
        return 0.42f * Math.max(0.8f, Math.min(1.25f, stage.size()));
    }

    private float wreckRadius() {
        return 1.05f * Math.max(0.8f, Math.min(1.2f, stage.size()));
    }

    private int fire() {
        return ticks(42);
    }

    private int cycle() {
        return fire() + ticks(20);
    }

    @Override
    public int duration() {
        return stage.warn() + Math.round(stage.option("active-ticks"));
    }

    @Override
    protected void draw(int t, Frame f) {
        int warn = stage.warn();
        float px = stage.target.pos.x, pz = stage.target.pos.z;
        if (t >= warn - 12) {
            float rate = turnRate();
            float turn = wrap(Kit.angle(px, pz - TZ) - theta);
            theta += Math.max(-rate, Math.min(rate, turn));
        }
        int phase = Math.floorMod(t - warn, cycle());
        boolean firing = t >= warn && phase < fire();
        float rise = smooth(t / 14f);
        float low = -2.8f * (1 - rise);
        put(f, hull, 0, low, TZ);
        put(f, head, 0, low, TZ).rotY(theta);
        Frame.State jet = put(f, flame, 0, 0, TZ).rotY(theta);
        if (firing) {
            float grow = 0.55f + 0.45f * smooth(phase / 3f);
            jet.scale(1, 1 + sin(t * 1.3) * 0.15f, grow);
            f.hit(new Hit.Sector(0, TZ, 1.6f, 14, theta - half(), theta + half(), 0, 2.5f));
            for (int d = 3; d < 14; d += 2) {
                burst(f, "FLAME", sin(theta) * d, 1, TZ + cos(theta) * d, 4, d * half() * 0.4f);
            }
            if (phase % 7 == 0) sound(f, "block.fire.ambient", sin(theta) * 4, TZ + cos(theta) * 4, 3f, 0.6f);
        } else {
            jet.hide();
        }
        if (t >= warn) f.hit(new Hit.Circle(0, TZ, 1.9f, 0, 4));
        for (int i = 0; i < spots.length; i++) {
            put(f, wrecks[i], spots[i][0], low, spots[i][1]);
            if (t >= warn) f.hit(new Hit.Circle(spots[i][0], spots[i][1], wreckRadius(), 0, 2));
            if (t % 5 == 0) {
                burst(f, "FLAME", spots[i][0], 1.1f, spots[i][1], 4, 0.4f);
                burst(f, "CAMPFIRE_COSY_SMOKE", spots[i][0], 1.8f, spots[i][1], 1, 0.3f);
            }
            if (t < warn && t % 4 == 0) f.warn(new Hit.Circle(spots[i][0], spots[i][1], wreckRadius(), 0, 2), 0xFF7711);
        }
        if (!firing && t >= warn - 24 && t % 4 == 0) {
            f.warn(new Hit.Sector(0, TZ, 1.6f, 14, theta - half(), theta + half(), 0, 2.5f), 0xFF3300);
        }

        // The mortar: aimed at the start of a reload, landing as the flame comes back
        if (t >= warn && phase == fire()) {
            float[] aim = Kit.within(px, pz, 0, 0, 8.8f);
            shellX = aim[0];
            shellZ = aim[1];
            lobbed = true;
            sound(f, "entity.generic.explode", 0, TZ, 1.5f, 1.8f);
            sound(f, "block.dispenser.launch", 0, TZ, 3f, 0.5f);
        }
        Frame.State ball = put(f, shell, 0, 0, TZ);
        Frame.State mark = put(f, scorch, shellX, 0, shellZ);
        boolean flying = lobbed && !firing && t >= warn;
        if (flying) {
            float u = (phase - fire()) / (float) (cycle() - fire());
            ball.pos.set(lerp(0, shellX, u), ground + 2.4f * (1 - u) + 28 * u * (1 - u), lerp(TZ, shellZ, u));
            ball.rotX(t * 0.4).rotY(t * 0.3);
            mark.scale(0.4f + 0.6f * u).rotY(t * 0.1);
            if (t % 4 == 0) f.warn(new Hit.Circle(shellX, shellZ, 1.7f, 0, 3), 0xFFCC22);
        } else {
            ball.hide();
            mark.hide();
        }
        if (lobbed && t > warn && phase < 2) {
            f.hit(new Hit.Circle(shellX, shellZ, 1.7f, 0, 3));
            if (phase == 0) {
                sound(f, "entity.generic.explode", shellX, shellZ, 3f, 0.7f);
                burst(f, "EXPLOSION", shellX, 0.5f, shellZ, 5, 0.8f);
                burst(f, "LAVA", shellX, 0.5f, shellZ, 10, 0.8f);
            }
        }
        if (t == 0) {
            sound(f, "block.beacon.activate", 0, TZ, 3f, 0.5f);
            sound(f, "entity.iron_golem.repair", 0, TZ, 3f, 0.5f);
            f.notice("Keep circling the war machine!", 0xFF8833);
        }
        if (t == warn - 12) sound(f, "block.grindstone.use", 0, TZ, 3f, 0.6f);
        if (t >= warn && phase == 0) {
            sound(f, "entity.blaze.shoot", 0, TZ, 3f, 0.5f);
            sound(f, "item.firecharge.use", 0, TZ, 3f, 0.6f);
        }
        if (t >= warn && phase == fire()) sound(f, "block.piston.contract", 0, TZ, 2f, 0.5f);
    }

    @Override
    public int immunityTicks() {
        return 14;
    }

    @Override
    public Coach coach(int t, Actor me) {
        if (t < stage.warn() - 24) return Coach.NONE;
        // Try both ways round at a few distances, and waiting, a little into the future
        int way = side;
        float ring = radius;
        int lasted = survives(t, me, way, ring);
        for (int w : new int[]{side, -side, 0}) {
            for (float r : RINGS) {
                if (lasted >= HORIZON) break;
                int s = survives(t, me, w, r);
                if (s > lasted + (w == 0 ? 8 : 2)) {
                    lasted = s;
                    way = w;
                    ring = r;
                }
            }
        }
        if (way == 0) return Coach.NONE.saying("Hold on!");
        side = way;
        radius = ring;
        float[] goal = step(me.pos.x, me.pos.z, way, ring);
        return Coach.run(goal[0], goal[1], "Circle the war machine!");
    }

    private int survives(int t, Actor me, int way, float ring) {
        float x = me.pos.x, z = me.pos.z, aim = theta;
        float rate = turnRate();
        boolean flying = lobbed && Math.floorMod(t - stage.warn(), cycle()) >= fire();
        for (int k = 1; k <= HORIZON; k++) {
            if (way != 0) {
                float[] goal = step(x, z, way, ring);
                float dx = goal[0] - x, dz = goal[1] - z;
                float d = (float) Math.hypot(dx, dz);
                if (d > 1e-4f) {
                    x += dx / d * Math.min(Sim.SPRINT, d);
                    z += dz / d * Math.min(Sim.SPRINT, d);
                }
                if (Math.hypot(x, z) > 8.9) return k;
            }
            // This stride lands before the frame of tick t is worked out
            int at = t + k - 1;
            float phi = Kit.angle(x, z - TZ);
            if (at >= stage.warn() - 12) aim += Math.max(-rate, Math.min(rate, wrap(phi - aim)));
            if (at < stage.warn()) continue;
            float out = (float) Math.hypot(x, z - TZ);
            if (out <= 2.25f) return k;
            int phase = Math.floorMod(at - stage.warn(), cycle());
            if (phase < fire() && Math.abs(wrap(phi - aim)) <= half() + Math.asin(0.3 / out) + 0.05) return k;
            for (float[] spot : spots) {
                if (Math.hypot(x - spot[0], z - spot[1]) <= wreckRadius() + 0.35f) return k;
            }
            if (flying && phase < 2 && Math.hypot(x - shellX, z - shellZ) <= 2.1f) return k;
        }
        return HORIZON;
    }

    /** The next stride round the gun toward a distance from it. */
    private float[] step(float x, float z, int way, float ring) {
        float phi = Kit.angle(x, z - TZ);
        if (ring == 0) {
            ring = 2.9f;
            for (float[] spot : spots) {
                float out = (float) Math.hypot(spot[0], spot[1] - TZ);
                float ahead = wrap(Kit.angle(spot[0], spot[1] - TZ) - phi) * way;
                if (out < 4 && ahead > -0.55f && ahead < 1.4f) ring = 4.9f;
            }
        }
        float now = (float) Math.hypot(x, z - TZ);
        float goal = phi + way * (Math.abs(now - ring) > 0.6f ? 0.22f : 0.4f);
        return new float[]{sin(goal) * ring, TZ + cos(goal) * ring};
    }
}
