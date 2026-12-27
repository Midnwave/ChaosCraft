package com.blockforge.chaoscraft.modes.freezingice.attacks.unique;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayDeque;
import java.util.Arrays;

import static com.blockforge.chaoscraft.modes.freezingice.attacks.display.IceShapes.*;

/**
 * Frost creeps out across the floor tile by tile from two cold seeds, then the whole of it snaps. Warm
 * stones stop it. Several rings of them stand about, but all save one have a stone missing: find the ring
 * the frost cannot get into and be inside it.
 */
public class CreepingPermafrost extends DodgeScript {
    private static final int SIDE = 9, RINGS = 4;
    private static final float TILE = 2;
    private static final int[][] CORNERS = {{0, 0}, {5, 0}, {0, 5}, {5, 5}};

    private int rounds, creep, rest;

    private static final class Round {
        int[] ringCorner;
        int sealed;
        boolean[] stone;
        /** Steps of creeping it takes the frost to reach each tile; huge where it never does. */
        int[] reach;
        int furthest;
    }

    private Round[] plans;
    private final Bone[] tiles = new Bone[SIDE * SIDE];
    private final Bone[] stones = new Bone[RINGS * 12];
    private final Bone[] seeds = new Bone[2];

    @Override
    protected void build() {
        rounds = Math.round(stage.option("rounds"));
        creep = Math.max(66, Math.round(stage.option("creep-ticks") / stage.speed()));
        rest = Math.max(24, Math.round(30 / stage.speed()));
        int rings = 1 + Math.round(stage.option("broken-rings"));
        // Half frozen, the eyes have one more ring to check
        if (ColdKit.cold(stage, ColdKit.coldest(stage)) >= 50) rings++;
        rings = Math.min(RINGS, rings);
        plans = new Round[rounds];
        for (int r = 0; r < rounds; r++) plans[r] = plan(rings, r == 0 ? -1 : plans[r - 1].sealed);
        rail(Fence.box(0, 0, 9, 9));
        for (int i = 0; i < tiles.length; i++) {
            tiles[i] = bone();
            box(tiles[i], "packed_ice", 0, 0.04f, 0, 1.9f, 0.08f, 1.9f);
            if (i % 3 == 0) spike(tiles[i], 0.4f, 0.05f, -0.3f, 0.5f, 0.2f);
        }
        for (int i = 0; i < stones.length; i++) {
            stones[i] = bone();
            box(stones[i], "magma_block", 0, 0.25f, 0, 1.3f, 0.5f, 1.3f);
            box(stones[i], "blackstone", 0, 0.62f, 0, 0.95f, 0.3f, 0.95f).rotY(0.5);
        }
        for (int i = 0; i < seeds.length; i++) {
            seeds[i] = bone();
            spike(seeds[i], 0, 0, 0, 2.6f, 0.7f);
            for (int k = 0; k < 4; k++) {
                double a = k * Math.PI / 2 + 0.4;
                beam(seeds[i], "blue_ice", 0, 0, 0, sin(a) * 0.9f, 1.2f, cos(a) * 0.9f, 0.26f);
            }
        }
    }

    private Round plan(int rings, int before) {
        Round round = new Round();
        int[] corners = {0, 1, 2, 3};
        for (int i = 3; i > 0; i--) {
            int k = stage.random.nextInt(i + 1);
            int swap = corners[i];
            corners[i] = corners[k];
            corners[k] = swap;
        }
        // The safe one is never where the last safe one was
        if (corners[0] == before) {
            int swap = corners[0];
            corners[0] = corners[1];
            corners[1] = swap;
        }
        round.ringCorner = Arrays.copyOf(corners, rings);
        round.sealed = corners[0];
        round.stone = new boolean[SIDE * SIDE];
        for (int n = 0; n < rings; n++) {
            int[] corner = CORNERS[corners[n]];
            int gap = -1;
            if (n > 0) {
                // A stone out of one side, not a corner
                int side = stage.random.nextInt(4), at = 1 + stage.random.nextInt(2);
                int gx = side == 0 ? 0 : side == 1 ? 3 : at;
                int gz = side == 2 ? 0 : side == 3 ? 3 : at;
                gap = (corner[0] + gx) + (corner[1] + gz) * SIDE;
            }
            for (int x = 0; x < 4; x++) {
                for (int z = 0; z < 4; z++) {
                    int tile = (corner[0] + x) + (corner[1] + z) * SIDE;
                    if ((x == 0 || x == 3 || z == 0 || z == 3) && tile != gap) round.stone[tile] = true;
                }
            }
        }
        round.reach = new int[SIDE * SIDE];
        Arrays.fill(round.reach, 1000);
        ArrayDeque<Integer> open = new ArrayDeque<>();
        for (int seed : seedTiles()) {
            round.reach[seed] = 0;
            open.add(seed);
        }
        while (!open.isEmpty()) {
            int tile = open.poll();
            int x = tile % SIDE, z = tile / SIDE;
            int[][] near = {{x - 1, z}, {x + 1, z}, {x, z - 1}, {x, z + 1}};
            for (int[] n : near) {
                if (n[0] < 0 || n[1] < 0 || n[0] >= SIDE || n[1] >= SIDE) continue;
                int next = n[0] + n[1] * SIDE;
                if (round.stone[next] || round.reach[next] <= round.reach[tile] + 1) continue;
                round.reach[next] = round.reach[tile] + 1;
                round.furthest = Math.max(round.furthest, round.reach[next]);
                open.add(next);
            }
        }
        return round;
    }

    /** The middle of the floor and one end of the middle row, which no ring covers. */
    private static int[] seedTiles() {
        return new int[]{4 + 4 * SIDE, 4};
    }

    private static float at(int index) {
        return (index - (SIDE - 1) / 2f) * TILE;
    }

    private int roundTicks() {
        return creep + rest;
    }

    private int snapAt(int r) {
        return stage.warn() + creep + r * roundTicks();
    }

    private int round(int t) {
        return Math.max(0, Math.min(rounds - 1, (t - stage.warn()) / roundTicks()));
    }

    @Override
    public int duration() {
        return snapAt(rounds - 1) + rest + 10;
    }

    @Override
    public Fence fence(int t) {
        return Fence.box(0, 0, 9, 9);
    }

    /** The middle of the floor inside the sealed ring. */
    private float[] refuge(Round round) {
        int[] corner = CORNERS[round.sealed];
        return new float[]{at(corner[0]) + TILE * 1.5f, at(corner[1]) + TILE * 1.5f};
    }

    @Override
    protected void frame(int t, Frame f) {
        int r = round(t);
        Round round = plans[r];
        int age = t - stage.warn() - r * roundTicks();
        float steps = age < 0 ? -1 : age / (float) creep * (round.furthest + 2);
        boolean snapped = age >= creep;
        for (int i = 0; i < tiles.length; i++) {
            int x = i % SIDE, z = i / SIDE;
            Frame.State tile = f.bone(tiles[i]).at(at(x), 0, at(z));
            if (age < 0 || round.reach[i] > steps || age > creep + 12) tile.hide();
            else {
                float grow = smooth((steps - round.reach[i]) * 1.5f);
                float tall = snapped && age < creep + 8 ? 14 : 1;
                tile.scale(grow, tall * (snapped ? 1 - smooth((age - creep - 6) / 6f) : 1), grow);
                if ((t + i * 3) % 40 == 0 && !snapped) frost(f, at(x), 0.3f, at(z), 2, 0.6f);
            }
        }
        int used = 0;
        float rise = smooth((t - stage.warn() - r * roundTicks() + (r == 0 ? stage.warn() : 8)) / 12f);
        for (int i = 0; i < SIDE * SIDE && used < stones.length; i++) {
            if (!round.stone[i]) continue;
            f.bone(stones[used]).at(at(i % SIDE), -0.9f * (1 - rise), at(i / SIDE)).rotY(used * 0.4);
            if ((t + used * 7) % 34 == 0) f.particle("SMALL_FLAME", at(i % SIDE), 0.9f, at(i / SIDE), 3, 0.3f);
            used++;
        }
        while (used < stones.length) f.bone(stones[used++]).hide();
        int[] seedTiles = seedTiles();
        for (int k = 0; k < seeds.length; k++) {
            float grow = age < 0 ? smooth(t / (float) stage.warn()) : 1;
            f.bone(seeds[k]).at(at(seedTiles[k] % SIDE), 0, at(seedTiles[k] / SIDE)).rotY(t * 0.03 + k).scale(grow);
        }
        if (age == 0) {
            f.notice("Get inside the unbroken ring", 0x9FE8FF);
            f.sound("block.amethyst_block.chime", 0, 1, 0, 4f, 0.5f);
        }
        if (age > 0 && age < creep && age % 8 == 0) f.sound("block.powder_snow.step", 0, 1, 0, 4f, 0.6f);
        int left = creep - age;
        if (left > 0 && left <= 40 && left % 10 == 0) f.sound("block.note_block.hat", 0, 1, 0, 4f, 1.6f - left / 60f);
        if (age == creep) {
            f.sound("block.glass.break", 0, 1, 0, 5f, 0.5f);
            f.sound("entity.generic.explode", 0, 1, 0, 3f, 1.6f);
            float[] safe = refuge(round);
            for (int i = 0; i < SIDE * SIDE; i += 3) frost(f, at(i % SIDE), 1, at(i / SIDE), 6, 0.8f);
            for (Actor actor : stage.actors) {
                if (actor.distanceXZ(safe[0], safe[1]) < 2.4f) {
                    ColdKit.warm(f, actor, 8);
                    f.particle("HEART", actor.pos.x, 2.3f, actor.pos.z, 5, 0.3f);
                } else ColdKit.freeze(f, actor, 6);
            }
        }
        if (age >= creep && age < creep + 5) {
            float[] safe = refuge(round);
            float x0 = safe[0] - TILE, x1 = safe[0] + TILE, z0 = safe[1] - TILE, z1 = safe[1] + TILE;
            // Everything on the floor but the inside of the sealed ring
            f.hit(new Hit.Rect((-10 + x0) / 2, 0, (x0 + 10) / 2, 10, 0, 0, 3));
            f.hit(new Hit.Rect((10 + x1) / 2, 0, (10 - x1) / 2, 10, 0, 0, 3));
            f.hit(new Hit.Rect(safe[0], (-10 + z0) / 2, TILE, (z0 + 10) / 2, 0, 0, 3));
            f.hit(new Hit.Rect(safe[0], (10 + z1) / 2, TILE, (10 - z1) / 2, 0, 0, 3));
        }
    }

    @Override
    public Coach coach(int t, Actor me) {
        if (t < stage.warn()) return Coach.NONE;
        int r = round(t);
        if (t - stage.warn() - r * roundTicks() > creep + 5) return Coach.NONE;
        float[] safe = refuge(plans[r]);
        int k = ColdKit.index(stage, me);
        return Coach.run(safe[0] + sin(k * 2.2) * 0.8f * Math.min(1, k), safe[1] + cos(k * 2.2) * 0.8f * Math.min(1, k),
                "Into the unbroken ring");
    }
}
