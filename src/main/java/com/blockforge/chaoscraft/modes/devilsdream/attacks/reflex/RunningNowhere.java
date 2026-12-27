package com.blockforge.chaoscraft.modes.devilsdream.attacks.reflex;

import com.blockforge.chaoscraft.api.rig.*;

import static com.blockforge.chaoscraft.modes.devilsdream.attacks.display.Toys.*;

/**
 * The old nightmare where you run and get nowhere: the floor drags you back toward a waiting mouth while
 * beds and lamp posts rush at you out of the dark.
 */
final class RunningNowhere extends ReflexHunt {
    private static final float HALF = 2.5f, DEEP = 8, LANE = 1.67f, SPAWN = 10;

    private Bone maw, jaws;
    private Bone[] slats, beds, posts;
    private boolean[] bed;
    private int[] free;
    private int obstacles, gap, first, end, travel;
    private float pull, speed;

    @Override
    protected void build() {
        obstacles = count("obstacles");
        gap = span(stage.option("gap-ticks"), 20);
        pull = stage.option("pull");
        speed = 0.3f * pace();
        travel = (int) Math.ceil((SPAWN + 6.5f) / speed);
        first = Math.max(2, stage.warn() - 14);
        end = first + obstacles * gap + travel;
        bed = new boolean[obstacles];
        free = new int[obstacles];
        int lane = 0;
        for (int i = 0; i < obstacles; i++) {
            bed[i] = i % 2 == 0 ? stage.random.nextInt(3) > 0 : stage.random.nextInt(3) == 0;
            int next = stage.random.nextInt(3) - 1;
            lane = next == lane ? (lane + 2) % 3 - 1 : next;
            free[i] = lane;
        }

        slats = bones(12);
        for (Bone slat : slats) {
            box(slat, "dark_oak_planks", 0, 0.03f, 0, HALF * 2, 0.06f, 0.55f);
            for (int side = -1; side <= 1; side += 2) box(slat, "gold_block", side * (HALF + 0.3f), 0.2f, 0, 0.25f, 0.4f, 0.55f);
        }
        maw = bone();
        box(maw, "black_concrete", 0, 0.02f, -1, HALF * 2 + 0.6f, 0.04f, 2.6f);
        box(maw, "red_concrete", 0, 0.08f, -1.4f, 1.6f, 0.08f, 1.6f);
        for (int i = -4; i <= 4; i++) box(maw, "bone_block", i * 0.6f, 0.4f, 0.3f, 0.3f, 0.8f, 0.3f);
        jaws = bone();
        box(jaws, "red_nether_bricks", 0, 2.6f, -1.8f, HALF * 2 + 1, 0.8f, 1.2f);
        for (int i = -4; i <= 4; i++) box(jaws, "bone_block", i * 0.6f, 1.9f, -1.3f, 0.3f, 0.8f, 0.3f);
        for (int side = -1; side <= 1; side += 2) orb(jaws, "shroomlight", side * 1.4f, 3.4f, -1.6f, 0.45f);

        beds = bones(6);
        posts = bones(6);
        for (Bone b : beds) {
            box(b, "dark_oak_planks", 0, 0.2f, 0, HALF * 2, 0.2f, 0.9f);
            box(b, "red_wool", 0.4f, 0.45f, 0, HALF * 2 - 1, 0.3f, 0.95f);
            box(b, "white_wool", -HALF + 0.55f, 0.5f, 0, 0.8f, 0.3f, 0.75f);
            for (int side = -1; side <= 1; side += 2) box(b, "dark_oak_log", side * (HALF - 0.1f), 0.35f, 0, 0.2f, 0.7f, 1.0f);
        }
        for (Bone b : posts) {
            box(b, "polished_blackstone", 0, 1.3f, 0, 0.3f, 2.6f, 0.3f);
            box(b, "polished_blackstone", 0, 0.15f, 0, 1.3f, 0.3f, 0.6f);
            box(b, "sea_lantern", 0, 2.85f, 0, 0.55f, 0.55f, 0.55f);
            box(b, "black_concrete", 0, 3.2f, 0, 0.75f, 0.14f, 0.75f);
        }
        hold(Fence.box(0, 0, HALF, DEEP));
    }

    @Override
    public int duration() {
        return end + 14;
    }

    private int born(int i) {
        return first + i * gap;
    }

    @Override
    protected void step(int t, Frame f) {
        boolean running = t >= stage.warn() && t < end;
        if (running) {
            for (Actor actor : stage.actors) {
                if (Math.abs(actor.pos.x) <= HALF + 0.5f && Math.abs(actor.pos.z) <= DEEP + 0.5f) {
                    f.push(actor.pos.x, actor.pos.z, 0.2f, 0, 0, -pull);
                }
            }
        }
        if (t == stage.warn()) {
            threats.addUnmarked(new Hit.Rect(0, -7.5f, HALF + 0.5f, 1.5f, 0, -1, 3), t, end - t);
            f.sound("entity.ravager.roar", 0, 2, -8, 5, 0.5f);
        }
        float rise = smooth(t / 16f);
        float drift = running ? (t - stage.warn()) * pull : 0;
        for (int i = 0; i < slats.length; i++) {
            float z = DEEP - 0.6f - ((drift + i * 1.25f) % 15);
            put(f, slats[i], 0, -0.5f * (1 - rise), z);
        }
        put(f, maw, 0, -3 * (1 - rise), -DEEP + 1.4f);
        float chew = running ? Math.abs(sin(t * 0.22f)) : 0;
        put(f, jaws, 0, -5 * (1 - rise) - chew * 0.8f, -DEEP + 0.6f);
        if (t < stage.warn() && t % 4 == 0 && t > 4) f.warn(new Hit.Rect(0, -7.5f, HALF, 1.5f, 0, 0, 1), 0xFF3030);
        if (running && t % 4 == 0) {
            f.particle("SMOKE", 0, 0.3f, -DEEP + 1.5f, 12, 1.8f);
            f.sound("block.piston.contract", 0, 0, -4, 1, 0.5f);
        }

        for (int i = 0; i < obstacles; i++) {
            if (t != born(i)) continue;
            for (int k = 0; k < travel; k++) {
                float z = SPAWN - speed * (k + 0.5f);
                if (bed[i]) {
                    threats.addUnmarked(new Hit.Rect(0, z, HALF + 0.3f, 0.35f + speed / 2, 0, -1, ANKLE), t + k + 1, 1);
                } else {
                    for (int lane = -1; lane <= 1; lane++) {
                        if (lane == free[i]) continue;
                        threats.addUnmarked(new Hit.Rect(lane * LANE, z, 0.65f, 0.15f + speed / 2, 0, -1, 3), t + k + 1, 1);
                    }
                }
            }
            f.sound(bed[i] ? "block.wood.place" : "block.beacon.activate", 0, 1, SPAWN, 4, bed[i] ? 0.6f : 1.6f);
        }
        for (Bone b : beds) f.bone(b).hide();
        for (Bone b : posts) f.bone(b).hide();
        // Lamp posts come in pairs, one in each lane but the free one
        int flats = 0, shown = 0;
        for (int i = 0; i < obstacles; i++) {
            int since = t - born(i) - 1;
            if (since < -1 || since >= travel) continue;
            float z = SPAWN - speed * (since + 0.5f);
            if (bed[i]) {
                if (flats < beds.length) show(f, beds[flats++], 0, sin(t * 0.7f) * 0.03f, z);
                continue;
            }
            for (int lane = -1; lane <= 1; lane++) {
                if (lane != free[i] && shown < posts.length) show(f, posts[shown++], lane * LANE, 0, z);
            }
        }
        if (t == 4) f.notice("Run. Jump the beds, dodge the lamp posts", 0xFFD080);
    }

    private static void show(Frame f, Bone bone, float x, float y, float z) {
        Frame.State state = f.bone(bone).at(x, y, z);
        state.visible = true;
    }

    @Override
    public Coach coach(int t, Actor me) {
        if (t < 6 || t >= end) return Coach.NONE;
        float x = me.pos.x;
        for (int i = 0; i < obstacles; i++) {
            // The next lamp posts that have not gone past yet
            if (bed[i] || SPAWN - speed * (t - born(i) - 1) < me.pos.z - 0.9f) continue;
            x = free[i] * LANE;
            break;
        }
        return reflexes(t, me, runTo(me, x, 2.5f, "Run against the floor"));
    }

    @Override
    public int immunityTicks() {
        return 16;
    }
}
