package com.blockforge.chaoscraft.modes.devilsdream.attacks.display;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

import static com.blockforge.chaoscraft.modes.devilsdream.attacks.display.Toys.*;

/**
 * Your own bed has got up on its legs and wants you back in it. It only charges straight at someone who
 * is looking it in the eye: stand behind a candle post, stare it down, and let it run into the iron.
 */
final class RunawayBed extends NightTask {
    private static final float POSTS = 5;

    private Bone bed, face;
    private Bone[] legs, posts, stumps;
    private float[][] places;
    private boolean[] broken;
    private int needed, crashes, aimTicks;
    private float speed, wide;
    private float bedX, bedZ = 9.5f, yaw = (float) Math.PI;

    // The charge under way, if any
    private final List<float[]> path = new ArrayList<>();
    private int lockedAt = -1, leaves, hits = -1, stunnedUntil, aimingSince = -1;

    @Override
    protected void make() {
        needed = Math.round(stage.option("crashes"));
        aimTicks = Math.max(24, ticks(stage.option("aim-ticks")));
        speed = Math.max(0.5f, Math.min(1.3f, 0.85f * stage.speed() * stage.option("charge-speed")));
        wide = Math.max(0.85f, Math.min(1.25f, stage.size()));
        int count = needed + 2;
        places = new float[count][];
        broken = new boolean[count];
        float turn = PI / count + roll(-0.15f, 0.15f);
        for (int i = 0; i < count; i++) places[i] = polar(turn + TAU * i / count, POSTS);

        bed = bone();
        box(bed, "dark_oak_planks", 0, 1.1f, 0, 2.4f * wide, 0.45f, 3.4f * wide);
        box(bed, "white_wool", 0, 1.5f, 0.05f, 2.2f * wide, 0.4f, 3.2f * wide);
        box(bed, "red_wool", 0, 1.76f, 0.55f * wide, 2.35f * wide, 0.2f, 2.2f * wide);
        box(bed, "white_wool", -0.55f * wide, 1.85f, -1.15f * wide, 0.8f * wide, 0.3f, 0.55f);
        box(bed, "white_wool", 0.55f * wide, 1.85f, -1.15f * wide, 0.8f * wide, 0.3f, 0.55f);
        for (int x = -1; x <= 1; x += 2) {
            box(bed, "stripped_dark_oak_log", x * 1.2f * wide, 2.0f, -1.7f * wide, 0.3f, 2.4f, 0.3f);
            box(bed, "stripped_dark_oak_log", x * 1.2f * wide, 1.7f, 1.7f * wide, 0.3f, 1.8f, 0.3f);
            box(bed, "gold_block", x * 1.2f * wide, 3.3f, -1.7f * wide, 0.42f, 0.3f, 0.42f);
        }
        // The footboard leads the charge and wears the face
        face = bone();
        box(face, "dark_oak_planks", 0, 1.7f, 0, 2.4f * wide, 1.3f, 0.22f);
        box(face, "shroomlight", -0.6f * wide, 2.0f, 0.13f, 0.42f, 0.3f, 0.05f);
        box(face, "shroomlight", 0.6f * wide, 2.0f, 0.13f, 0.42f, 0.3f, 0.05f);
        box(face, "black_concrete", -0.6f * wide, 2.0f, 0.17f, 0.12f, 0.24f, 0.04f);
        box(face, "black_concrete", 0.6f * wide, 2.0f, 0.17f, 0.12f, 0.24f, 0.04f);
        box(face, "black_concrete", 0, 1.35f, 0.13f, 1.7f * wide, 0.42f, 0.05f);
        for (int i = -3; i <= 3; i++) {
            box(face, "quartz_block", i * 0.24f * wide, 1.35f + (i % 2 == 0 ? 0.13f : -0.13f), 0.17f, 0.16f, 0.2f, 0.05f);
        }
        legs = bones(4);
        for (Bone leg : legs) {
            box(leg, "stripped_dark_oak_log", 0, -0.45f, 0, 0.34f, 0.9f, 0.34f);
            box(leg, "gold_block", 0, -0.94f, 0.08f, 0.44f, 0.2f, 0.55f);
        }
        posts = bones(count);
        stumps = bones(count);
        for (int i = 0; i < count; i++) {
            box(posts[i], "polished_blackstone", 0, 0.2f, 0, 1.3f, 0.4f, 1.3f);
            box(posts[i], "iron_block", 0, 1.6f, 0, 0.6f, 2.6f, 0.6f);
            box(posts[i], "iron_block", 0, 2.9f, 0, 1.8f, 0.18f, 0.18f);
            for (int k = -1; k <= 1; k++) {
                box(posts[i], "bone_block", k * 0.8f, 3.3f, 0, 0.24f, 0.65f, 0.24f);
                box(posts[i], "shroomlight", k * 0.8f, 3.8f, 0, 0.16f, 0.26f, 0.16f);
            }
            box(stumps[i], "iron_block", 0, 0.45f, 0, 0.6f, 0.9f, 0.6f);
            box(stumps[i], "iron_block", 0.7f, 0.15f, 0.4f, 1.6f, 0.2f, 0.2f);
        }
    }

    @Override
    protected int window() {
        return needed * (Math.round(stage.option("aim-ticks")) + 170) + 220;
    }

    @Override
    protected String task() {
        return "Stand behind a candle post and stare the bed down";
    }

    @Override
    protected float yardRadius() {
        return 10.5f;
    }

    private void lock(int t, Actor prey, boolean watched) {
        float dx = prey.pos.x - bedX, dz = prey.pos.z - bedZ;
        float length = (float) Math.hypot(dx, dz);
        if (length < 0.3f) {
            dx = 0;
            dz = -1;
            length = 1;
        }
        float ux = dx / length, uz = dz / length;
        float travel = length + 4;
        // Do not run off past the edge of the room
        for (float s = 0.5f; s <= travel; s += 0.5f) {
            if (Math.hypot(bedX + ux * s, bedZ + uz * s) > 10.5f && s > 3) {
                travel = s;
                break;
            }
        }
        hits = -1;
        if (watched) {
            float nearest = travel + 2;
            for (int i = 0; i < places.length; i++) {
                if (broken[i]) continue;
                float px = places[i][0] - bedX, pz = places[i][1] - bedZ;
                float along = px * ux + pz * uz;
                float off = Math.abs(px * uz - pz * ux);
                if (along > 1.5f && along < nearest && off < 1.4f) {
                    nearest = along;
                    hits = i;
                }
            }
            if (hits >= 0) travel = Math.max(0, nearest - 1.9f * wide);
        }
        yaw = (float) Math.atan2(ux, uz);
        lockedAt = t;
        leaves = t + lead();
        path.clear();
        int steps = Math.max(1, (int) Math.ceil(travel / speed));
        for (int k = 0; k <= steps; k++) {
            float s = Math.min(travel, k * speed);
            float[] at = {bedX + ux * s, bedZ + uz * s};
            path.add(at);
            threats.addUnmarked(new Hit.Rect(at[0], at[1], 1.25f * wide, 1.7f * wide, yaw, 0, 3), leaves + k, 1);
        }
    }

    @Override
    protected void work(int t, Frame f) {
        if (t < stage.warn() - lead()) return;
        if (lockedAt >= 0) {
            float[] end = path.get(path.size() - 1);
            if (t >= leaves && t < leaves + path.size()) {
                float[] at = path.get(t - leaves);
                bedX = at[0];
                bedZ = at[1];
                if (t % 3 == 0) f.particle("POOF", bedX, 0.3f, bedZ, 6, 0.8f);
            } else if (t >= leaves + path.size()) {
                bedX = end[0];
                bedZ = end[1];
                lockedAt = -1;
                aimingSince = -1;
                if (hits >= 0) {
                    broken[hits] = true;
                    crashes++;
                    stunnedUntil = t + 34;
                    f.sound("block.anvil.land", places[hits][0], 1, places[hits][1], 3, 0.7f);
                    f.sound("block.wood.break", places[hits][0], 1, places[hits][1], 3, 0.6f);
                    f.particle("EXPLOSION", places[hits][0], 2, places[hits][1], 6, 0.9f);
                } else {
                    stunnedUntil = t + 16;
                }
            }
            return;
        }
        if (t < stunnedUntil) return;
        Actor prey = victim(crashes);
        if (aimingSince < 0) aimingSince = t;
        yaw = (float) Math.atan2(prey.pos.x - bedX, prey.pos.z - bedZ);
        boolean watched = prey.looksAt(bedX, bedZ, Math.toRadians(35));
        int aimed = t - aimingSince;
        boolean staring = watched && prey.still >= 4;
        if (roomFor(t) && (aimed >= aimTicks && staring || aimed >= aimTicks + 70)) lock(t, prey, watched);
    }

    @Override
    protected boolean done() {
        return crashes >= needed;
    }

    @Override
    protected void pose(int t, Frame f) {
        float rise = smooth(t / 22f);
        float sunk = -4 * (1 - rise);
        boolean beaten = succeeded();
        boolean charging = lockedAt >= 0 && t >= leaves;
        boolean rearing = lockedAt >= 0 && t < leaves;
        boolean dazed = beaten || t < stunnedUntil;
        float bob = charging ? Math.abs(sin(t * 1.3f)) * 0.25f : 0;
        double rear = rearing ? -0.14 * smooth((t - lockedAt) / 8f) : 0;
        float y = sunk + bob - (beaten ? 0.7f : 0);
        put(f, bed, bedX, y, bedZ).rotY(yaw).rotX(rear).rotZ(dazed ? sin(t * 0.8f) * 0.1f : 0);
        float fx = bedX + sin(yaw) * 1.75f * wide, fz = bedZ + cos(yaw) * 1.75f * wide;
        put(f, face, fx, y + (rearing ? 0.35f : 0), fz).rotY(yaw);
        for (int i = 0; i < 4; i++) {
            float side = i % 2 == 0 ? -1.05f : 1.05f, end = i < 2 ? -1.5f : 1.5f;
            float lx = bedX + cos(yaw) * side * wide + sin(yaw) * end * wide;
            float lz = bedZ - sin(yaw) * side * wide + cos(yaw) * end * wide;
            put(f, legs[i], lx, y + 1.0f, lz).rotY(yaw)
                    .rotX(charging ? sin(t * 1.3f + i * PI / 2) * 0.8f : beaten ? (i % 2 == 0 ? 1.3 : -1.3) : 0);
        }
        for (int i = 0; i < places.length; i++) {
            Frame.State post = put(f, posts[i], places[i][0], sunk, places[i][1]);
            Frame.State stump = put(f, stumps[i], places[i][0], sunk, places[i][1]).rotY(i);
            if (broken[i]) post.hide();
            else {
                stump.hide();
                if (t % 9 == 0) f.particle("SMALL_FLAME", places[i][0], 4.0f, places[i][1], 3, 0.5f);
            }
        }
        if (rearing) {
            float[] end = path.get(path.size() - 1);
            if (t % 4 == 0) {
                f.warn(new Hit.Lane(path.get(0)[0], path.get(0)[1], end[0], end[1], 2.5f * wide, 0, 3), 0xFF2030);
            }
            if (t == lockedAt) f.sound("entity.ravager.roar", bedX, 2, bedZ, 3, 1.3f);
        }
        if (!beaten && lockedAt < 0 && aimingSince >= 0 && t % 3 == 0) {
            f.dust(0xFF2020, fx, y + 2.0f, fz, 2, 0.5f, 1.4f);
        }
        if (charging && t % 4 == 0) f.sound("entity.horse.gallop", bedX, 0.5f, bedZ, 3, 0.6f);
        if (dazed && !beaten && t % 6 == 0) f.particle("CRIT", bedX, 3, bedZ, 8, 0.8f);
        if (beaten && t % 14 == 0) f.sound("block.wool.fall", bedX, 1, bedZ, 2, 0.7f);
    }

    @Override
    protected Coach job(int t, Actor me) {
        // The post farthest from the bed, and the spot just beyond it
        int best = -1;
        for (int i = 0; i < places.length; i++) {
            if (broken[i]) continue;
            if (best < 0 || Math.hypot(places[i][0] - bedX, places[i][1] - bedZ)
                    > Math.hypot(places[best][0] - bedX, places[best][1] - bedZ)) {
                best = i;
            }
        }
        if (best < 0) return Coach.NONE;
        float fromX = bedX, fromZ = bedZ;
        if (lockedAt >= 0) {
            float[] end = path.get(path.size() - 1);
            fromX = end[0];
            fromZ = end[1];
            best = -1;
            for (int i = 0; i < places.length; i++) {
                if (broken[i] || i == hits) continue;
                if (best < 0 || Math.hypot(places[i][0] - fromX, places[i][1] - fromZ)
                        > Math.hypot(places[best][0] - fromX, places[best][1] - fromZ)) {
                    best = i;
                }
            }
            if (best < 0) return Coach.NONE;
        }
        float dx = places[best][0] - fromX, dz = places[best][1] - fromZ;
        float length = Math.max(0.5f, (float) Math.hypot(dx, dz));
        float[] spot = within(places[best][0] + dx / length * 2.8f, places[best][1] + dz / length * 2.8f, 10);
        return Coach.run(spot[0], spot[1], "Put the post between you and stare").lookingAt(bedX, bedZ);
    }
}
