package com.blockforge.chaoscraft.modes.corruption.attacks.display;

import com.blockforge.chaoscraft.api.rig.*;

/**
 * A jaw on a rooted neck rears up and bites in a straight line at whoever it has seen. Put a stone
 * ward between you and it and it breaks its teeth on the stone.
 */
public class RootedMaw extends BlightJob {
    private static final float BZ = 10;
    private static final float[][] WARDS = {{-5.5f, 3}, {5.5f, 3}, {-4.5f, -4}, {4.5f, -4}};
    private static final int NECK = 9;

    private float[][] ward;
    private int[] broken;
    private int wards, every, down;
    private Bone[] pylons, neck;
    private Bone top, bottom, root;
    // The bite under way: when it started, which way, how far, and the ward it will break on
    private int from = -1000, victim = -1;
    private float dirX = 0, dirZ = -1, reach = 6;

    @Override
    protected void make() {
        wards = Math.round(stage.option("wards"));
        every = Math.max(notice() + 16, ticks(stage.option("bite-ticks")));
        int mirror = stage.random.nextBoolean() ? 1 : -1;
        ward = new float[wards][];
        broken = new int[wards];
        pylons = new Bone[wards];
        for (int i = 0; i < wards; i++) {
            ward[i] = new float[]{WARDS[i][0] * mirror, WARDS[i][1]};
            broken[i] = -1;
            pylons[i] = bone();
            pylons[i].add(Rot.box("polished_deepslate", 0, 0.3f, 0, 1.7f, 0.6f, 1.7f));
            pylons[i].add(Rot.box("obsidian", 0, 1.5f, 0, 1.1f, 1.9f, 1.1f));
            pylons[i].add(Rot.box("crying_obsidian", 0, 2.7f, 0, 0.8f, 0.6f, 0.8f).rotY(0.78));
            pylons[i].add(Rot.box("sea_lantern", 0, 3.3f, 0, 0.5f, 0.6f, 0.5f).rotY(0.4));
            for (int k = 0; k < 4; k++) {
                double a = Math.PI / 2 * k + 0.78;
                pylons[i].add(Rot.beam("end_rod", sin(a) * 1.05f, 0.5f, cos(a) * 1.05f, sin(a) * 0.6f, 2.6f, cos(a) * 0.6f, 0.14f));
            }
        }
        root = bone();
        for (int i = 0; i < 9; i++) {
            double a = 2 * Math.PI * i / 9;
            root.add(Rot.beam("muddy_mangrove_roots", sin(a) * 2.6f, 0, cos(a) * 2.6f, sin(a) * 0.5f, 1.6f, cos(a) * 0.5f, 0.55f));
        }
        root.add(Rot.box("sculk_catalyst", 0, 0.5f, 0, 2f, 1f, 2f).rotY(0.4));
        neck = new Bone[NECK];
        for (int i = 0; i < NECK; i++) {
            neck[i] = bone();
            float wide = 1.1f - i * 0.05f;
            neck[i].add(Rot.box(i % 2 == 0 ? "sculk" : "warped_wart_block", 0, 0, 0, wide, wide, wide).rotY(i * 0.5));
            neck[i].add(Rot.box("purpur_block", 0, wide * 0.55f, 0, wide * 0.35f, 0.3f, wide * 0.35f));
        }
        top = jaw(1);
        bottom = jaw(-1);
    }

    private Bone jaw(int up) {
        Bone jaw = bone();
        jaw.add(Rot.box("crying_obsidian", 0, up * 0.55f, 0.6f, 2.2f, 0.5f, 2.0f));
        jaw.add(Rot.box("sculk", 0, up * 0.8f, 0.2f, 1.7f, 0.3f, 1.4f));
        jaw.add(Rot.box("black_concrete", 0, up * 0.3f, 0.5f, 1.9f, 0.1f, 1.8f));
        for (int side = -1; side <= 1; side += 2) {
            for (int k = 0; k < 4; k++) {
                jaw.add(Rot.box("bone_block", side * 0.95f, up * 0.1f, 0.0f + k * 0.45f, 0.2f, 0.6f, 0.2f).rotZ(side * up * 0.15));
            }
        }
        for (int k = -1; k <= 1; k++) jaw.add(Rot.box("quartz_block", k * 0.55f, up * 0.05f, 1.55f, 0.25f, 0.7f, 0.25f));
        if (up > 0) {
            for (int side = -1; side <= 1; side += 2) {
                jaw.add(Rot.box("shroomlight", side * 0.6f, 1.15f, 0.5f, 0.35f, 0.35f, 0.35f));
            }
        }
        return jaw;
    }

    @Override
    protected int window() {
        return 100 + wards * 2 * Math.round(stage.option("bite-ticks")) + 60;
    }

    @Override
    protected float yardRadius() {
        return 11;
    }

    @Override
    protected String task() {
        return "Stand behind a ward and let it bite the stone.";
    }

    @Override
    protected void work(int t, Frame f) {
        int since = t - stage.warn() - 6;
        if (since >= 0 && since % every == 0 && t + notice() + 4 < deadline()) {
            float tx = stage.target.pos.x, tz = stage.target.pos.z - BZ;
            float length = Math.max(0.5f, (float) Math.hypot(tx, tz));
            from = t;
            dirX = tx / length;
            dirZ = tz / length;
            reach = length + 3;
            victim = -1;
            for (int i = 0; i < wards; i++) {
                if (broken[i] >= 0) continue;
                float px = ward[i][0], pz = ward[i][1] - BZ;
                float along = px * dirX + pz * dirZ;
                if (along > 1 && along < reach && Math.abs(px * dirZ - pz * dirX) < 1.3f) {
                    victim = i;
                    reach = along - 0.8f;
                }
            }
            float start = Math.min(1.5f, reach - 0.5f);
            plan(t + notice(), 4, new Hit.Lane(dirX * start, BZ + dirZ * start, dirX * reach, BZ + dirZ * reach,
                    1.9f * stage.size(), 0, 2.6f));
            f.sound("entity.warden.sniff", 0, 3, BZ, 3f, 0.6f);
        }
        if (victim >= 0 && t == from + notice()) {
            broken[victim] = t;
            down++;
            victim = -1;
        }
    }

    @Override
    protected void look(int t, Frame f) {
        hazards(t, f);
        float rise = smooth(t / 20f);
        Rot.pose(f, root).at(0, -2 * (1 - rise), BZ);
        for (int i = 0; i < wards; i++) {
            float gone = broken[i] < 0 ? 0 : smooth((t - broken[i]) / 16f);
            Rot.pose(f, pylons[i]).at(ward[i][0], -3 * (1 - rise) - gone * 2.7f, ward[i][1]).rotZ(gone * 0.5);
            if (broken[i] == t) {
                Rot.boom(f, ward[i][0], 1.5f, ward[i][1]);
                f.particle("CRIT", ward[i][0], 2, ward[i][1], 60, 1.2f);
                f.sound("block.bone_block.break", ward[i][0], 2, ward[i][1], 3f, 0.5f);
                f.sound("entity.warden.hurt", ward[i][0], 2, ward[i][1], 3f, 1.2f);
            }
            if (broken[i] < 0 && t % 6 == 0) f.particle("END_ROD", ward[i][0], 3.6f, ward[i][1], 1, 0.2f);
        }
        // Idle sway; rear back while it takes aim; then out along the line and back
        float hx = 1.6f * sin(t * 0.06), hy = 4 + 0.3f * sin(t * 0.13), hz = -2.4f;
        float gape = 0.25f + 0.08f * sin(t * 0.2);
        float yaw = (float) Math.atan2(dirX, dirZ);
        int bite = t - from;
        if (bite >= 0 && bite < notice() + 18) {
            float wind = smooth(bite / (float) (notice() - 4));
            float lunge = smooth((bite - (notice() - 4)) / 4f);
            float back = smooth((bite - notice() - 6) / 12f);
            float wx = -dirX * 0.8f, wy = 5.6f, wz = -dirZ * 0.8f;
            float ex = dirX * reach, ey = 1.1f, ez = dirZ * reach;
            float px = lerp(lerp(hx, wx, wind), ex, lunge), py = lerp(lerp(hy, wy, wind), ey, lunge);
            float pz = lerp(lerp(hz, wz, wind), ez, lunge);
            hx = lerp(px, hx, back);
            hy = lerp(py, hy, back);
            hz = lerp(pz, hz, back);
            gape = bite < notice() ? 0.2f + 0.7f * wind : 0.03f;
            if (bite == notice() - 4) f.sound("entity.warden.attack_impact", ex, 1, BZ + ez, 3f, 0.7f);
        } else {
            yaw = (float) Math.atan2(stage.target.pos.x, stage.target.pos.z - BZ);
        }
        float dead = succeeded() ? smooth((t - succeededAt()) / 20f) : 0;
        hy = lerp(hy, 0.8f, dead) - (1 - rise) * 6;
        for (int i = 0; i < NECK; i++) {
            float p = (i + 0.5f) / NECK;
            float bow = sin(p * Math.PI) * 1.4f * (1 - dead);
            Rot.pose(f, neck[i]).at(hx * p, lerp(1.2f, hy, p) + bow, BZ + hz * p);
        }
        Rot.pose(f, top).at(hx, hy, BZ + hz).rotY(yaw).rotX(-gape * (1 - dead));
        Rot.pose(f, bottom).at(hx, hy, BZ + hz).rotY(yaw).rotX(gape * (1 - dead));
        if (!succeeded() && t % 5 == 0) f.particle("SCULK_SOUL", hx, hy, BZ + hz, 2, 0.5f);
        if (bite >= notice() - 4 && bite <= notice() + 2) Rot.trail(f, Rot.PURPLE, 0, BZ, hx, BZ + hz, 1, 14);
        if (t == 1) f.sound("entity.warden.roar", 0, 3, BZ, 3f, 1.3f);
        if (succeeded() && t == succeededAt()) f.sound("entity.warden.death", 0, 2, BZ, 3f, 1f);
    }

    @Override
    protected boolean done() {
        return down >= wards;
    }

    @Override
    protected Coach job(int t, Actor me) {
        int best = -1;
        for (int i = 0; i < wards; i++) {
            if (broken[i] < 0 && (best < 0 || i == victim
                    || victim < 0 && me.distanceXZ(ward[i][0], ward[i][1]) < me.distanceXZ(ward[best][0], ward[best][1]))) {
                best = i;
            }
        }
        if (best < 0) return Coach.NONE;
        float dx = ward[best][0], dz = ward[best][1] - BZ;
        float length = (float) Math.hypot(dx, dz);
        return Coach.run(ward[best][0] + dx / length * 2.2f, ward[best][1] + dz / length * 2.2f,
                "Get behind the ward").lookingAt(0, BZ);
    }
}
