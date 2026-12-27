package com.blockforge.chaoscraft.modes.chain.attacks.unique;

import com.blockforge.chaoscraft.api.rig.*;

/**
 * Four chains are clamped to your collar, each wound on a winch with a furnace grate in front of it. One
 * after another the winches haul you toward their fire. Smash all four. Irons you already carry weigh
 * you down, so the winches drag you less.
 */
public class DrawnAndQuartered extends CellTask {
    private static final float POST = 7, GRATE = 4.4f;
    private static final int HAUL = 22;

    private final Tasks.WeakPoints winches = new Tasks.WeakPoints();
    private final float[][] at = new float[4][];
    private final Bone[][] ropes = new Bone[4][];
    private final Bone[] posts = new Bone[4], drums = new Bone[4], grates = new Bone[4], flames = new Bone[4];
    private final int[] brokenAt = {-1, -1, -1, -1};
    private Bone collar;
    private int health, haul = -1, haulAt, nextHaul, turn;

    @Override
    protected void make() {
        health = Math.round(stage.option("winch-health"));
        double turned = stage.random.nextDouble() * Math.PI / 2;
        turn = stage.random.nextInt(4);
        nextHaul = stage.warn();
        for (int i = 0; i < 4; i++) {
            double a = turned + Math.PI / 2 * i;
            at[i] = new float[]{sin(a) * POST, cos(a) * POST, (float) a};
            winches.add("winch" + i, at[i][0], 1.2f, at[i][1], 0.8f, health);
            posts[i] = bone();
            Irons.box(posts[i], "polished_blackstone", 0, 0.2f, 0, 1.6f, 0.4f, 1.2f);
            for (int side = -1; side <= 1; side += 2) Irons.post(posts[i], side * 0.75f, 0, 1.9f, 0.26f);
            drums[i] = bone();
            Irons.box(drums[i], "stripped_spruce_log[axis=x]", 0, 0, 0, 1.2f, 0.7f, 0.7f);
            Irons.box(drums[i], "stripped_spruce_log[axis=x]", 0, 0, 0, 1.1f, 0.7f, 0.7f).rotX(Math.PI / 4);
            Irons.box(drums[i], "iron_block", 0.82f, 0.3f, 0, 0.12f, 0.8f, 0.12f);
            grates[i] = bone();
            Irons.ring(grates[i], "polished_blackstone", 1.6f * size(), 18, 0.24f, 0.14f, 0.07f);
            for (int bar = -2; bar <= 2; bar++) {
                float z = bar * 0.56f * size();
                float half = (float) Math.sqrt(Math.max(0.2f, 2.4f * size() * size() - z * z));
                Irons.box(grates[i], "iron_block", 0, 0.08f, z, half * 2, 0.08f, 0.1f);
            }
            flames[i] = bone();
            for (int k = 0; k < 6; k++) {
                double b = Math.PI / 3 * k;
                Irons.box(flames[i], "shroomlight", sin(b) * 0.9f * size(), 0.6f, cos(b) * 0.9f * size(), 0.3f, 1.2f, 0.3f)
                        .rotY(b);
            }
            ropes[i] = Irons.rope(this::bone, 7, 0.16f);
        }
        collar = bone();
        Irons.ring(collar, "iron_block", 0.42f, 10, 0.12f, 0.12f, 0);
    }

    @Override
    protected int window() {
        return real(200 + 4 * (health * 12 + 60));
    }

    @Override
    protected String task() {
        return "Smash all four winches!";
    }

    @Override
    protected float yardRadius() {
        return 10;
    }

    private float[] grate(int i) {
        return new float[]{at[i][0] * GRATE / POST, at[i][1] * GRATE / POST};
    }

    @Override
    protected void work(int t, Frame f) {
        for (int i = 0; i < 4; i++) {
            if (brokenAt[i] < 0 && winches.broken("winch" + i)) brokenAt[i] = t;
        }
        if (t >= stage.warn()) winches.declare(f);
        if (t >= nextHaul) {
            haul = -1;
            for (int k = 1; k <= 4 && haul < 0; k++) {
                int i = (turn + k) % 4;
                if (brokenAt[i] < 0) haul = i;
            }
            if (haul >= 0) {
                turn = haul;
                haulAt = t + lead();
                float[] g = grate(haul);
                strike(new Hit.Circle(g[0], g[1], 1.6f * size(), 0, 2.4f), t, lead(), HAUL + 6);
                f.sound("block.chain.place", at[haul][0], 1, at[haul][1], 3f, 0.5f);
            }
            nextHaul = t + Math.max(lead() + HAUL + 8, pace(stage.option("haul-ticks")));
        }
        if (haul >= 0 && brokenAt[haul] < 0 && t >= haulAt && t < haulAt + HAUL) {
            for (Actor actor : stage.actors) {
                float dx = at[haul][0] - actor.pos.x, dz = at[haul][1] - actor.pos.z;
                float far = (float) Math.hypot(dx, dz);
                if (far < 1.2f) continue;
                float pull = stage.option("haul-strength") * (1 - 0.25f * Math.min(2, stage.stacks(actor)));
                f.push(actor.pos.x, actor.pos.z, 0.3f, dx / far * pull, 0, dz / far * pull);
            }
        }
    }

    @Override
    public void onStrike(String id, Actor by) {
        winches.strike(id, now);
    }

    @Override
    protected boolean done() {
        return winches.allBroken();
    }

    @Override
    protected void scene(int t, Frame f) {
        float rise = smooth(t / (stage.warn() * 0.8f));
        float px = stage.target.pos.x, py = stage.target.pos.y, pz = stage.target.pos.z;
        boolean tugging = haul >= 0 && t >= haulAt && t < haulAt + HAUL && brokenAt[haul] < 0;
        for (int i = 0; i < 4; i++) {
            float yaw = at[i][2];
            float[] g = grate(i);
            boolean broke = brokenAt[i] >= 0;
            int since = broke ? t - brokenAt[i] : 0;
            float sag = Math.min(1, since / 8f);
            f.bone(posts[i]).at(at[i][0], -3 * (1 - rise) - sag * 0.6f, at[i][1]).rotY(yaw).rotZ(sag * 0.35f);
            boolean winding = !succeeded() && haul == i && t >= haulAt - lead() && t < haulAt + HAUL && !broke;
            f.bone(drums[i]).at(at[i][0], 1.25f - 3 * (1 - rise) - sag * 0.9f, at[i][1]).rotY(yaw)
                    .rotX(winding ? t * (t >= haulAt ? 0.6 : 0.25) : sag * 1.4);
            f.bone(grates[i]).at(g[0], -0.3f * (1 - rise), g[1]).rotY(yaw);
            boolean burning = haul == i && t >= haulAt && t < haulAt + HAUL + 6 && !succeeded();
            if (burning) {
                f.bone(flames[i]).at(g[0], 0, g[1]).rotY(t * 0.2).scale(1, 0.8f + 0.3f * sin(t * 1.3), 1);
                if (t % 2 == 0) f.particle("FLAME", g[0], 0.8f, g[1], 14, 0.8f * size());
            } else {
                f.bone(flames[i]).hide();
                if (winding && t % 3 == 0) f.dust(0xFF8020, g[0], 0.3f, g[1], 8, 0.9f, 1.3f);
            }
            if (winding && t % 6 == 0) f.sound("block.chain.step", at[i][0], 1, at[i][1], 3f, 0.6f);
            if (broke) Irons.hide(f, ropes[i]);
            else {
                float shake = tugging && haul == i ? 0.06f * sin(t * 3) : 0;
                Irons.stretch(f, ropes[i], at[i][0], 1.2f, at[i][1], px + shake, py + 1.45f + shake, pz);
            }
            if (since == 1 && broke) {
                f.sound("block.chain.break", at[i][0], 1, at[i][1], 3f, 0.7f);
                f.sound("block.wood.break", at[i][0], 1, at[i][1], 3f, 0.6f);
                f.particle("EXPLOSION", at[i][0], 1.3f, at[i][1], 3, 0.5f);
            }
        }
        if (succeeded()) f.bone(collar).hide();
        else f.bone(collar).at(px, py + 1.45f, pz).scale(rise);
        if (tugging && t == haulAt) f.sound("entity.iron_golem.attack", px, 1, pz, 3f, 0.6f);
    }

    @Override
    protected Coach job(int t, Actor me) {
        int best = -1;
        for (int i = 0; i < 4; i++) {
            if (winches.broken("winch" + i)) continue;
            // The one hauling has its grate alight, so take another meanwhile
            float score = me.distanceXZ(at[i][0], at[i][1]) + (i == haul && t < haulAt + HAUL ? 20 : 0);
            if (best < 0 || score < me.distanceXZ(at[best][0], at[best][1]) + (best == haul && t < haulAt + HAUL ? 20 : 0)) {
                best = i;
            }
        }
        if (best < 0) return Coach.NONE;
        float ax = at[best][0], az = at[best][1];
        // Stand beside the grate and reach past it
        float x = ax * 0.9f + az * 0.3f, z = az * 0.9f - ax * 0.3f;
        Coach go = Coach.run(x, z, "Smash the winch");
        if (haul >= 0 && brokenAt[haul] < 0 && t >= haulAt - 8 && t < haulAt + HAUL + 6) {
            // While it drags, keep a good stride between you and its burning grate
            float[] g = grate(haul);
            if (me.distanceXZ(g[0], g[1]) < 1.6f * size() + 2) {
                float dx = me.pos.x - g[0], dz = me.pos.z - g[1];
                float far = Math.max(0.01f, (float) Math.hypot(dx, dz));
                go = Coach.run(me.pos.x + dx / far * 3, me.pos.z + dz / far * 3, "Dig your heels in");
            }
        }
        go = go.lookingAt(ax, az);
        return me.distanceXZ(ax, az) <= 3.9f ? go.striking("winch" + best) : go;
    }
}
