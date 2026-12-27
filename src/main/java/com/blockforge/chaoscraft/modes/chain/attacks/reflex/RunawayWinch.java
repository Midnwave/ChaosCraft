package com.blockforge.chaoscraft.modes.chain.attacks.reflex;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

/**
 * A spiked winch drum has torn loose and comes charging. It steers after you, but too heavily to turn late:
 * it locks its course with a shriek of iron, and that is the moment to step aside, as a bullfighter does.
 */
public class RunawayWinch extends Reflex {
    private static final float ARENA = 7;
    private static final int COMMIT = 17;

    private int passes, wait, window;
    private float pace, steer, wide;
    private float x, z, heading, spin;
    /** Where the drum was on each tick it was rolling: x, z, heading. */
    private float[][] path;
    private int committed = -1, latest = -1;
    private float aimX, aimZ;
    private Bone drum, hubs;

    @Override
    protected void build() {
        passes = Math.round(stage.option("passes"));
        pace = Math.min(0.6f, stage.option("roll-speed") * stage.speed());
        steer = stage.option("steering");
        wide = 1.1f * clampSize(0.85f, 1.15f);
        wait = beat(20, 14);
        window = wait + (int) Math.ceil(25 / pace);
        path = new float[duration()][];
        float a = (float) (stage.random.nextDouble() * Math.PI * 2);
        x = sin(a) * 10;
        z = cos(a) * 10;
        heading = a + (float) Math.PI;

        drum = bone();
        for (int i = 0; i < 4; i++) {
            Gear.box(drum, "dark_oak_log", 0, 0, 0, wide * 2, 1.35f, 1.35f).rotX(Math.PI / 8 * i);
        }
        for (int i = 0; i < 8; i++) {
            double k = Math.PI * 2 * i / 8;
            for (int s = -1; s <= 1; s++) {
                Gear.box(drum, "iron_block", s * wide * 0.6f + (i % 2) * 0.2f, cos(k) * 0.9f, sin(k) * 0.9f,
                        0.2f, 0.36f, 0.2f).rotX(k);
            }
        }
        hubs = bone();
        for (int s = -1; s <= 1; s += 2) {
            for (int i = 0; i < 2; i++) {
                Gear.box(hubs, "iron_block", s * wide, 0, 0, 0.2f, 1.7f, 1.7f).rotX(Math.PI / 4 * i);
            }
            Gear.box(hubs, "netherite_block", s * (wide + 0.2f), 0, 0, 0.3f, 0.5f, 0.5f);
        }
        rail(fence(0));
    }

    @Override
    public Fence fence(int t) {
        return Fence.circle(0, 0, ARENA);
    }

    @Override
    public int duration() {
        return stage.warn() + passes * window + 10;
    }

    private Hit front(float px, float pz, float way) {
        float sx = cos(way) * wide, sz = -sin(way) * wide;
        return new Hit.Lane(px - sx, pz - sz, px + sx, pz + sz, 0.9f, 0, 1.9f);
    }

    @Override
    protected List<Hit> danger(int t) {
        if (t < path.length && path[t] != null) return List.of(front(path[t][0], path[t][1], path[t][2]));
        List<Hit> hits = new ArrayList<>();
        // Once its course is set, where it is going to be is known
        if (committed >= 0 && latest >= 0 && t > latest && (t - stage.warn()) / window == pass(latest)) {
            float[] p = path[latest];
            float d = pace * (t - latest);
            hits.add(front(p[0] + sin(p[2]) * d, p[1] + cos(p[2]) * d, p[2]));
        }
        return hits;
    }

    private int pass(int t) {
        return (t - stage.warn()) / window;
    }

    @Override
    protected void show(int t, Frame f) {
        blank(f);
        int since = t - stage.warn();
        boolean rolling = since >= 0 && since / window < passes && since % window >= wait;
        float px = stage.target.pos.x, pz = stage.target.pos.z;
        if (since >= 0 && since % window == 0) {
            committed = -1;
            latest = -1;
        }
        if (rolling) {
            float far = (float) Math.hypot(px - x, pz - z);
            float lead = far / pace;
            float tx = px + stage.target.velocity.x * lead, tz = pz + stage.target.velocity.z * lead;
            float reach = (float) Math.hypot(tx, tz);
            if (reach > ARENA) {
                tx *= ARENA / reach;
                tz *= ARENA / reach;
            }
            float want = (float) Math.atan2(tx - x, tz - z);
            if (since % window == wait) heading = want;
            if (committed < 0) {
                heading += Math.max(-steer, Math.min(steer, wrap(want - heading)));
                if (far / pace <= COMMIT) {
                    committed = t;
                    heading = want;
                    aimX = tx;
                    aimZ = tz;
                    f.sound("block.grindstone.use", x, 1, z, 3f, 1.6f);
                    f.sound("entity.iron_golem.damage", x, 1, z, 3f, 0.5f);
                    f.particle("LAVA", x, 0.5f, z, 10, 0.6f);
                }
            }
            x += sin(heading) * pace;
            z += cos(heading) * pace;
            spin += pace / 0.8f;
            path[t] = new float[]{x, z, heading};
            latest = t;
            replan();
            if (t % 4 == 0) f.sound("block.chain.step", x, 0.6f, z, 2.5f, 0.5f);
            f.particle("CRIT", x, 0.2f, z, 6, 0.8f);
            if (committed >= 0) {
                float ex = x + sin(heading) * 7, ez = z + cos(heading) * 7;
                mark(f, t, new Hit.Lane(x, z, ex, ez, wide * 2 + 0.3f, 0, 1.9f), 0xFF3020);
            }
        } else {
            // Winding up: rocking on the spot and turning to face you, far enough off to be fair
            float ox = x - px, oz = z - pz;
            float far = (float) Math.hypot(ox, oz);
            if (since >= 0 && far < 8.5f) {
                float away = far < 0.1f ? 1 : ox / far, awayZ = far < 0.1f ? 0 : oz / far;
                x += away * 0.55f;
                z += awayZ * 0.55f;
            }
            heading += wrap(Math.atan2(px - x, pz - z) - heading) * 0.25f;
            spin += 0.35f * sin(t * 0.5);
            if (t % 5 == 0) {
                f.sound("block.tripwire.click_on", x, 1, z, 2.5f, 0.5f);
                f.particle("SMOKE", x, 0.6f, z, 8, 0.8f);
            }
        }
        float rise = smooth(t / 14f);
        put(f, drum, x, 0.9f + 8 * (1 - rise), z).rotY(heading).rotX(spin);
        put(f, hubs, x, 0.9f + 8 * (1 - rise), z).rotY(heading).rotX(spin);
    }

    @Override
    public int immunityTicks() {
        return 20;
    }

    @Override
    public Coach coach(int t, Actor me) {
        int since = t - stage.warn();
        if (since < 0 || committed < 0 || latest < 0 || pass(latest) != since / window) return Coach.NONE;
        float dx = sin(heading), dz = cos(heading);
        float ox = me.pos.x - x, oz = me.pos.z - z;
        float along = ox * dx + oz * dz;
        if (along < -1.2f) return Coach.NONE;
        float clear = wide + 0.85f;
        if (Math.abs(ox * dz - oz * dx) >= clear) return Coach.NONE;
        float cx = x, cz = z;
        float[] spot = nearest(me, (px, pz) -> Math.abs((px - cx) * dz - (pz - cz) * dx) >= clear + 0.1f
                && Math.hypot(px, pz) < ARENA - 0.2f, 6);
        return spot == null ? Coach.NONE : Coach.run(spot[0], spot[1], "Step aside now");
    }
}
