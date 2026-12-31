package com.blockforge.chaoscraft.api.path;

import com.blockforge.chaoscraft.api.path.Survey.Area;
import com.blockforge.chaoscraft.api.terrain.Place;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/** A little world without a server: flat stone with bedrock under it, and whatever a test puts there. */
class TestLand implements Survey.Source, Ground {
    static final int FLOOR = 64;
    private static final int BEDROCK = -64;
    static final BlockState AIR = Blocks.AIR.defaultBlockState(), STONE = Blocks.STONE.defaultBlockState();
    static final Toughness TOUGHNESS = new Toughness(Map.of());
    /** The same with trees it goes right through. The game's own list of trees is not there without a server, so these are only the ones of the tests. */
    static final Toughness SOFT_TREES = new Toughness(Map.of(Blocks.OAK_LOG, 0.0, Blocks.OAK_LEAVES, 0.0), true);

    private final Toughness toughness;
    private final Map<Long, BlockState> blocks = new HashMap<>();
    /** What was torn out, and what somebody tried to tear out that never breaks. */
    final Map<Long, BlockState> torn = new HashMap<>();
    final Set<BlockState> refused = new HashSet<>();
    int tornNow;

    TestLand() {
        this(TOUGHNESS);
    }

    TestLand(Toughness toughness) {
        this.toughness = toughness;
    }

    @Override
    public BlockState at(int x, int y, int z) {
        if (y < BEDROCK) return null;
        BlockState put = blocks.get(Place.pack(x, y, z));
        if (put != null) return put;
        return y == BEDROCK ? Blocks.BEDROCK.defaultBlockState() : first(x, y, z);
    }

    /** What is there as long as nobody puts anything there. */
    BlockState first(int x, int y, int z) {
        return y < FLOOR ? STONE : AIR;
    }

    @Override
    public long cell(int x, int y, int z) {
        return toughness.of(at(x, y, z));
    }

    @Override
    public boolean tear(int x, int y, int z) {
        BlockState was = at(x, y, z);
        if (was.hasBlockEntity() || was.getDestroySpeed(net.minecraft.world.level.EmptyBlockGetter.INSTANCE, BlockPos.ZERO) < 0) {
            refused.add(was);
            return false;
        }
        torn.put(Place.pack(x, y, z), was);
        blocks.put(Place.pack(x, y, z), AIR);
        tornNow++;
        return true;
    }

    TestLand fill(int x0, int y0, int z0, int x1, int y1, int z1, Block block) {
        for (int x = Math.min(x0, x1); x <= Math.max(x0, x1); x++) {
            for (int y = Math.min(y0, y1); y <= Math.max(y0, y1); y++) {
                for (int z = Math.min(z0, z1); z <= Math.max(z0, z1); z++) blocks.put(Place.pack(x, y, z), block.defaultBlockState());
            }
        }
        return this;
    }

    /** A room with walls all around, also above and below. @param inside how far the inside reaches from the middle */
    TestLand box(int x, int y, int z, int inside, int height, int thick, Block walls) {
        fill(x - inside - thick, y - thick, z - inside - thick, x + inside + thick, y + height - 1 + thick, z + inside + thick, walls);
        return fill(x - inside, y, z - inside, x + inside, y + height - 1, z + inside, Blocks.AIR);
    }

    /** A wood that is so dense that there is no way through it in between the trees. */
    TestLand forest(int x0, int z0, int x1, int z1) {
        for (int x = x0; x <= x1; x += 4) {
            for (int z = z0; z <= z1; z += 4) tree(x + (z & 4) / 2, z, Blocks.OAK_LOG, Blocks.OAK_LEAVES);
        }
        return this;
    }

    TestLand tree(int x, int z, Block trunk, Block leaves) {
        return fill(x - 2, FLOOR + 3, z - 2, x + 2, FLOOR + 5, z + 2, leaves).fill(x, FLOOR, z, x, FLOOR + 5, z, trunk);
    }

    /** Looks at everything from one place to another and some more around it. */
    Survey survey(int x0, int y0, int z0, int x1, int y1, int z1, int more) {
        int x = Math.min(x0, x1) - more, y = Math.max(Math.min(y0, y1) - 12, BEDROCK - 1), z = Math.min(z0, z1) - more;
        Area area = new Area(x, y, z, Math.abs(x1 - x0) + 2 * more + 1, Math.max(y0, y1) + 28 - y, Math.abs(z1 - z0) + 2 * more + 1);
        return new Survey(area, this, toughness, null);
    }
}
