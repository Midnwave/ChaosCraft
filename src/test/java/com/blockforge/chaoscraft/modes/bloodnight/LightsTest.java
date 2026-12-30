package com.blockforge.chaoscraft.modes.bloodnight;

import com.blockforge.chaoscraft.api.test.GameBlocks;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.WallTorchBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** Lights that go out look like the same lights, only dark. */
class LightsTest {

    @BeforeAll
    static void load() {
        GameBlocks.load();
    }

    @Test
    void noLightIsLeftInWhatIsSeenInstead() {
        int lamps = 0;
        for (BlockState state : Block.BLOCK_STATE_REGISTRY) {
            BlockState dark = Lights.dark(state);
            if (dark == null) continue;
            lamps++;
            assertTrue(state.getLightEmission() > 0, state + " is no light");
            assertEquals(0, dark.getLightEmission(), state + " still shines as " + dark);
        }
        assertTrue(lamps > 100, "only " + lamps);
    }

    @Test
    void theUsualLightsGoOut() {
        for (Block light : List.of(Blocks.TORCH, Blocks.WALL_TORCH, Blocks.SOUL_TORCH, Blocks.LANTERN, Blocks.SOUL_LANTERN, Blocks.GLOWSTONE, Blocks.SEA_LANTERN,
                Blocks.SHROOMLIGHT, Blocks.JACK_O_LANTERN, Blocks.END_ROD, Blocks.CAMPFIRE, Blocks.REDSTONE_TORCH)) {
            assertNotNull(Lights.dark(light.defaultBlockState()), light + " stays on");
        }
        assertNotNull(Lights.dark(Blocks.REDSTONE_LAMP.defaultBlockState().setValue(BlockStateProperties.LIT, true)));
        for (Block other : List.of(Blocks.STONE, Blocks.LAVA, Blocks.FIRE, Blocks.NETHER_PORTAL, Blocks.BEACON, Blocks.CHEST)) {
            assertNull(Lights.dark(other.defaultBlockState()), other + " is no lamp");
        }
    }

    @Test
    void theyStayOnTheSameWall() {
        for (Direction side : Direction.Plane.HORIZONTAL) {
            assertEquals(side, Lights.dark(Blocks.WALL_TORCH.defaultBlockState().setValue(WallTorchBlock.FACING, side)).getValue(WallTorchBlock.FACING));
            assertEquals(side, Lights.dark(Blocks.JACK_O_LANTERN.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, side))
                    .getValue(BlockStateProperties.HORIZONTAL_FACING));
        }
    }
}
