package com.blockforge.chaoscraft.modes.devilsdream.attacks.scenery;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.devilsdream.attacks.display.NightScript;

import java.util.ArrayList;
import java.util.List;

import static com.blockforge.chaoscraft.modes.devilsdream.attacks.display.Toys.*;

/**
 * The corridor home never gets any shorter; its walls come to you. Make each doorway, jump the skirting,
 * duck the lintels. Halfway along, the corridor turns round and comes from behind.
 */
final class EndlessHallway extends NightScript {
    private static final float HALF = 5.4f;
    private static final float FAR = 12;
    private static final int DOOR = 0, LOW = 1, HIGH = 2;

    private Bone runner;
    private Bone[] sides, walls;
    private int count, gap;
    private float speed, door;
    private int[] kinds, starts, ways;
    private float[] doors;

    @Override
    protected void build() {
        count = Math.round(stage.option("walls"));
        door = stage.option("doorway") * Math.max(0.9f, Math.min(1.25f, stage.size()));
        speed = Math.max(0.24f, Math.min(0.5f, 0.3f * stage.speed() * stage.option("wall-speed")));
        gap = Math.max(26, ticks(stage.option("gap-ticks")));
        kinds = new int[count];
        starts = new int[count];
        ways = new int[count];
        doors = new float[count];
        walls = bones(count);
        float last = 0;
        int turn = count / 2;
        for (int i = 0; i < count; i++) {
            kinds[i] = i == 0 ? DOOR : stage.random.nextInt(3);
            ways[i] = i < turn ? 1 : -1;
            // A pause for the corridor to turn round, so the two ways never cross
            starts[i] = stage.warn() + i * gap + (i >= turn ? (int) (FAR * 2 / speed) - gap + 8 : 0);
            float least = door / 2 + 1.2f;
            float x = last;
            for (int tries = 0; tries < 40; tries++) {
                x = roll(-3.6f, 3.6f);
                if (i == 0 ? Math.abs(x) >= Math.min(3.4f, least) : Math.abs(x - last) > 2 && Math.abs(x - last) < 6) break;
            }
            doors[i] = x;
            if (kinds[i] == DOOR) last = x;
            wall(walls[i], kinds[i], x);
        }
        runner = bone();
        box(runner, "red_wool", 0, 0.01f, 0, 4, 0.03f, 22);
        box(runner, "yellow_wool", -2.2f, 0.01f, 0, 0.3f, 0.04f, 22);
        box(runner, "yellow_wool", 2.2f, 0.01f, 0, 0.3f, 0.04f, 22);
        sides = bones(2);
        for (int s = 0; s < 2; s++) {
            float way = s == 0 ? -1 : 1;
            box(sides[s], "dark_oak_planks", 0, 1.0f, 0, 0.5f, 2.0f, 23);
            box(sides[s], "green_terracotta", 0, 3.6f, 0, 0.4f, 3.2f, 23);
            box(sides[s], "gold_block", -way * 0.05f, 2.05f, 0, 0.55f, 0.14f, 23);
            for (int i = -3; i <= 3; i++) {
                float z = i * 3.2f;
                box(sides[s], "gold_block", -way * 0.26f, 3.6f, z, 0.08f, 1.6f, 1.25f);
                box(sides[s], "black_concrete", -way * 0.31f, 3.6f, z, 0.08f, 1.35f, 1.0f);
                box(sides[s], "bone_block", -way * 0.36f, 3.75f, z, 0.08f, 0.6f, 0.5f);
                box(sides[s], "redstone_block", -way * 0.41f, 3.82f, z - 0.12f, 0.05f, 0.09f, 0.09f);
                box(sides[s], "redstone_block", -way * 0.41f, 3.82f, z + 0.12f, 0.05f, 0.09f, 0.09f);
            }
        }
        hold(Fence.box(0, 0, 5, 9));
    }

    private void wall(Bone wall, int kind, float x) {
        if (kind == DOOR) {
            float left = x - door / 2 + HALF, right = HALF - x - door / 2;
            box(wall, "red_terracotta", -HALF + left / 2, 1.8f, 0, left, 3.6f, 0.5f);
            box(wall, "red_terracotta", HALF - right / 2, 1.8f, 0, right, 3.6f, 0.5f);
            box(wall, "red_terracotta", 0, 3.95f, 0, HALF * 2, 0.7f, 0.5f);
            box(wall, "stripped_dark_oak_log", x - door / 2 - 0.1f, 1.8f, 0, 0.22f, 3.6f, 0.6f);
            box(wall, "stripped_dark_oak_log", x + door / 2 + 0.1f, 1.8f, 0, 0.22f, 3.6f, 0.6f);
            box(wall, "shroomlight", x, 3.55f, 0, 0.4f, 0.18f, 0.55f);
        } else if (kind == LOW) {
            box(wall, "polished_blackstone", 0, 0.28f, 0, HALF * 2, 0.56f, 0.45f);
            box(wall, "gold_block", 0, 0.62f, 0, HALF * 2, 0.1f, 0.3f);
            for (int i = -4; i <= 4; i++) box(wall, "light_blue_concrete", i * 1.2f, 0.3f, 0, 0.5f, 0.3f, 0.5f);
        } else {
            box(wall, "dark_oak_log[axis=x]", 0, 2.15f, 0, HALF * 2, 0.9f, 0.5f);
            box(wall, "dark_oak_planks", 0, 3.4f, 0, HALF * 2, 1.6f, 0.4f);
            for (int i = -4; i <= 4; i++) box(wall, "pink_concrete", i * 1.2f, 1.8f, 0, 0.45f, 0.2f, 0.55f);
        }
    }

    private float z(int i, int t) {
        return ways[i] * (FAR - (t - starts[i]) * speed);
    }

    private boolean moving(int i, int t) {
        return t >= starts[i] && t <= starts[i] + (int) (FAR * 2 / speed);
    }

    @Override
    public int duration() {
        return starts[count - 1] + (int) (FAR * 2 / speed) + 16;
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>(4);
        for (int i = 0; i < count; i++) {
            if (!moving(i, t)) continue;
            float z = z(i, t);
            if (kinds[i] == DOOR) {
                hits.add(new Hit.Lane(-HALF, z, doors[i] - door / 2, z, 0.5f, -1, 4));
                hits.add(new Hit.Lane(doors[i] + door / 2, z, HALF, z, 0.5f, -1, 4));
            } else if (kinds[i] == LOW) {
                hits.add(new Hit.Lane(-HALF, z, HALF, z, 0.4f, -1, 0.7f));
            } else {
                hits.add(new Hit.Lane(-HALF, z, HALF, z, 0.4f, 1.55f, 4));
            }
        }
        return hits;
    }

    /** Stay mid-corridor, lined up with the next doorway: chasing ahead only meets the wall that passed. */
    @Override
    protected Coach wish(int t, Actor me) {
        for (int i = 0; i < count; i++) {
            if (kinds[i] != DOOR) continue;
            boolean passed = t > starts[i] && ways[i] * (z(i, t) - me.pos.z) < -0.6f;
            if (!passed) return Coach.run(doors[i], 0, "Make for the doorway");
        }
        return Coach.run(me.pos.x, 0, "Hold the middle");
    }

    @Override
    protected void show(int t, Frame f) {
        float rise = smooth(t / 22f);
        float away = smooth((t - duration() + 14) / 14f);
        put(f, runner, 0, 0, 0);
        put(f, sides[0], -6.2f, -6 * (1 - rise) - 6 * away, 0);
        put(f, sides[1], 6.2f, -6 * (1 - rise) - 6 * away, 0);
        for (int i = 0; i < count; i++) {
            if (!moving(i, t)) {
                f.bone(walls[i]).hide();
                continue;
            }
            float z = z(i, t);
            put(f, walls[i], 0, 0, z);
            if (t == starts[i]) {
                String sound = kinds[i] == DOOR ? "block.wooden_door.open"
                        : kinds[i] == LOW ? "block.note_block.bass" : "block.note_block.flute";
                f.sound(sound, 0, 2, z, 5, 0.7f);
            }
            if (t % 3 == 0) {
                int colour = kinds[i] == DOOR ? 0xFFD060 : kinds[i] == LOW ? 0x40A0FF : 0xFF60C0;
                float y = kinds[i] == HIGH ? 1.7f : 0.7f;
                if (kinds[i] == DOOR) {
                    f.dust(colour, doors[i] - door / 2, y, z - ways[i] * 0.4f, 3, 0.1f, 1.3f);
                    f.dust(colour, doors[i] + door / 2, y, z - ways[i] * 0.4f, 3, 0.1f, 1.3f);
                } else {
                    for (int k = -4; k <= 4; k += 2) f.dust(colour, k, y, z - ways[i] * 0.4f, 1, 0.1f, 1.3f);
                }
            }
            if (t % 4 == 0) {
                f.particle("DUST_PLUME", -HALF, 0.2f, z, 3, 0.2f);
                f.particle("DUST_PLUME", HALF, 0.2f, z, 3, 0.2f);
            }
        }
        if (t == starts[count / 2] - 24) {
            f.sound("block.bell.use", 0, 3, -9, 5, 0.6f);
            f.notice("Behind you", 0xFF4040);
        }
        if (t == 4) f.notice("Doorways, skirting to jump, lintels to duck", 0xFFD060);
        if (t % 6 == 0) {
            float lz = (t % 42) / 42f * 18 - 9;
            f.particle("SMOKE", -5.6f, 3, lz, 4, 0.3f);
            f.particle("SMOKE", 5.6f, 3, -lz, 4, 0.3f);
        }
        if (t % 24 == 0) f.sound("block.note_block.basedrum", 0, 1, 0, 2, 0.5f);
    }

    @Override
    public int immunityTicks() {
        return 14;
    }
}
