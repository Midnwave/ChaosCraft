package com.blockforge.chaoscraft.api.path;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import java.util.List;
import java.util.Random;

/** Hills, cliffs, caves, lakes, trees and houses, different for every number it is made from. */
final class WildLand extends TestLand {
    private static final int SIZE = 160, LOW = FLOOR - 48, HIGH = FLOOR + 48;
    private static final List<Block> WALLS = List.of(Blocks.OAK_PLANKS, Blocks.COBBLESTONE, Blocks.STONE_BRICKS, Blocks.DEEPSLATE_BRICKS, Blocks.OBSIDIAN, Blocks.GLASS);

    private final BlockState[] blocks = new BlockState[SIZE * SIZE * (HIGH - LOW)];
    private final Random random;
    private final int[] heights = new int[SIZE * SIZE];

    WildLand(long number) {
        random = new Random(number);
        double steep = random.nextDouble(2, 16), cliffs = random.nextInt(3) == 0 ? 6 : 1;
        double[] turns = random.doubles(8, 0, 7).toArray();
        for (int x = 0; x < SIZE; x++) {
            for (int z = 0; z < SIZE; z++) {
                double hills = Math.sin(x / 19.0 + turns[0]) * Math.cos(z / 23.0 + turns[1]) + 0.5 * Math.sin(x / 7.0 + turns[2]) * Math.sin(z / 9.0 + turns[3]);
                int height = FLOOR + (int) (Math.round(hills * steep / cliffs) * cliffs);
                heights[x * SIZE + z] = height;
                for (int y = LOW; y < HIGH; y++) put(x, y, z, y < height - 4 ? Blocks.STONE : y < height ? Blocks.DIRT : y < FLOOR - 3 ? Blocks.WATER : Blocks.AIR);
            }
        }
        for (int i = random.nextInt(8); i > 0; i--) cave();
        for (int i = random.nextInt(60); i > 0; i--) tree();
        for (int i = random.nextInt(10); i > 0; i--) house(random.nextInt(SIZE), random.nextInt(SIZE));
        for (int i = random.nextInt(4); i > 0; i--) pit();
    }

    int height(int x, int z) {
        return heights[Math.clamp(x, 0, SIZE - 1) * SIZE + Math.clamp(z, 0, SIZE - 1)];
    }

    /** Somebody hides somewhere: in a hole in the ground, in a house, on a tower or in the open. */
    int[] hide() {
        int x = random.nextInt(30, 130), z = random.nextInt(30, 130), y;
        switch (random.nextInt(5)) {
            case 0 -> {
                y = height(x, z) - random.nextInt(6, 40);
                fill(x - 1, y, z - 1, x + 1, y + 1, z + 1, Blocks.AIR);
            }
            case 1 -> {
                house(x, z);
                y = height(x, z);
            }
            case 2 -> {
                y = top(x, z) + random.nextInt(8, 40);
                fill(x - 1, height(x, z), z - 1, x + 1, y - 1, z + 1, Blocks.COBBLESTONE);
            }
            default -> y = top(x, z);
        }
        return new int[] {x, y, z};
    }

    /** Somewhere at least that far from somebody, on the ground. */
    int[] awayFrom(int[] somebody, int least) {
        while (true) {
            int x = random.nextInt(20, 140), z = random.nextInt(20, 140);
            if (Math.hypot(x - somebody[0], z - somebody[2]) >= least) return new int[] {x, top(x, z), z};
        }
    }

    /** The first free place from the top. */
    int top(int x, int z) {
        for (int y = HIGH - 1; y > LOW; y--) if (TOUGHNESS.of(at(x, y - 1, z)) != 0) return y;
        return LOW;
    }

    private void put(int x, int y, int z, Block block) {
        if (x >= 0 && z >= 0 && y >= LOW && x < SIZE && z < SIZE && y < HIGH) blocks[(x * SIZE + z) * (HIGH - LOW) + y - LOW] = block.defaultBlockState();
    }

    @Override
    BlockState first(int x, int y, int z) {
        if (x < 0 || z < 0 || x >= SIZE || z >= SIZE || y < LOW || y >= HIGH) return super.first(x, y, z);
        BlockState there = blocks[(x * SIZE + z) * (HIGH - LOW) + y - LOW];
        return there == null ? AIR : there;
    }

    /** A worm through the ground, sometimes wide enough for something big. */
    private void cave() {
        double x = random.nextInt(SIZE), y = random.nextInt(LOW + 8, FLOOR), z = random.nextInt(SIZE), turn = random.nextDouble(7), wide = random.nextDouble(1.5, 7);
        for (int i = 0; i < 90; i++) {
            turn += random.nextGaussian() * 0.25;
            x += Math.cos(turn);
            z += Math.sin(turn);
            y += random.nextGaussian() * 0.6;
            int r = (int) Math.ceil(wide);
            for (int dx = -r; dx <= r; dx++) {
                for (int dy = -r; dy <= r; dy++) {
                    for (int dz = -r; dz <= r; dz++) if (dx * dx + dy * dy * 1.6 + dz * dz <= wide * wide) put((int) x + dx, (int) y + dy, (int) z + dz, Blocks.AIR);
                }
            }
        }
    }

    private void tree() {
        int x = random.nextInt(SIZE), z = random.nextInt(SIZE), y = height(x, z), high = random.nextInt(5, 14);
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) for (int dy = high - 3; dy <= high; dy++) put(x + dx, y + dy, z + dz, Blocks.OAK_LEAVES);
        }
        for (int dy = 0; dy < high; dy++) put(x, y + dy, z, Blocks.OAK_LOG);
    }

    private void house(int x, int z) {
        Block walls = WALLS.get(random.nextInt(WALLS.size()));
        int wide = random.nextInt(2, 7), high = random.nextInt(3, 8), thick = random.nextInt(1, 3), y = height(x, z);
        for (int dx = -wide - thick; dx <= wide + thick; dx++) {
            for (int dz = -wide - thick; dz <= wide + thick; dz++) {
                for (int dy = -1; dy < high + thick; dy++) {
                    boolean inside = Math.abs(dx) <= wide && Math.abs(dz) <= wide && dy >= 0 && dy < high;
                    put(x + dx, y + dy, z + dz, inside ? Blocks.AIR : walls);
                }
            }
        }
        put(x + wide, y, z, Blocks.CHEST);
    }

    private void pit() {
        int x = random.nextInt(SIZE), z = random.nextInt(SIZE), wide = random.nextInt(2, 9), deep = random.nextInt(4, 40), y = height(x, z);
        for (int dx = -wide; dx <= wide; dx++) {
            for (int dz = -wide; dz <= wide; dz++) for (int dy = -deep; dy < 12; dy++) put(x + dx, y + dy, z + dz, Blocks.AIR);
        }
    }
}