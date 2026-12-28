package com.blockforge.chaoscraft.modes.devilsdream.attacks.classic;

import com.blockforge.chaoscraft.api.rig.Aura;
import com.blockforge.chaoscraft.api.rig.DodgeSpec;

import java.util.List;

/** Devil's Dream's simple attacks: a piece of the nightmare stays, and keeps hurting whoever is in its ring. */
public final class DevilsDreamClassics {
    private DevilsDreamClassics() {}

    private static final Aura.Theme THEME = new Aura.Theme("entity.evoker.prepare_attack",
            "entity.generic.explode", "SOUL_FIRE_FLAME", 0xE0303A, 36, 30, 6);

    public static final List<DodgeSpec> LIST = Aura.table(THEME, """
            Devil's Anvil        | ANVIL      | DROP  | blackstone red_nether_bricks magma_block             | 4.3 2
            Nightmare Skull      | SKULL      | SWELL | bone_block red_concrete black_concrete               | 4.3 2
            Pitchfork Rise       | SPIKES     | ERUPT | nether_bricks blackstone redstone_block              | 4.0 3
            Infernal Chandelier  | CHANDELIER | SLAM  | blackstone gold_block shroomlight                    | 4.6 2
            Bedtime Candle       | CANDLE     | DROP  | bone_block dark_oak_planks shroomlight               | 3.6 3
            Toy Block Tumble     | DICE       | SPIN  | red_wool bone_block gold_block                       | 4.3 2
            Stuffed Toy Box      | GIFT       | DROP  | purple_wool red_wool gold_block                      | 4.3 2
            Teddy's Fist         | FIST       | SLAM  | brown_wool black_wool red_wool                       | 4.6 2
            Grandfather Clock    | CLOCK      | SLAM  | dark_oak_planks gold_block bone_block                | 4.3 2
            Waking Alarm         | BELL       | SLAM  | gold_block red_concrete bone_block                   | 4.9 1
            Sandman's Glass      | HOURGLASS  | SWELL | red_stained_glass dark_oak_planks gold_block         | 4.3 2
            Closet Jaws          | JAWS       | SWELL | crimson_planks bone_block red_wool                   | 4.6 2
            Under-Bed Eye        | EYE        | SWELL | bone_block red_concrete black_concrete               | 4.0 2
            Rocking Wheel        | WHEEL      | SPIN  | crimson_planks dark_oak_planks gold_block            | 4.6 2
            Jester's Crown       | CROWN      | SPIN  | red_concrete gold_block black_concrete               | 4.3 2
            Fever Orb            | ORB        | SWELL | magma_block red_stained_glass shroomlight            | 4.6 2
            Sleepwalk Lantern    | LANTERN    | DROP  | blackstone shroomlight red_nether_bricks             | 4.0 2
            Mirror Shard         | CRYSTAL    | ERUPT | red_stained_glass black_stained_glass gold_block     | 4.0 3
            Imp Totem            | TOTEM      | ERUPT | crimson_hyphae nether_bricks shroomlight             | 3.6 2
            Dread Pillar         | PILLAR     | ERUPT | polished_basalt blackstone magma_block               | 3.6 3
            Falling Scissors     | SWORD      | DROP  | smooth_basalt red_concrete black_concrete            | 3.6 3
            Hexed Arrow          | ARROW      | DROP  | red_concrete bone_block black_wool                   | 3.3 3
            Brimstone Lump       | BOULDER    | DROP  | netherrack magma_block gold_block                    | 4.6 2
            Diary of Screams     | BOOK       | SLAM  | bone_block crimson_planks black_concrete             | 4.6 1
            Skeleton Key         | KEY        | SPIN  | bone_block blackstone redstone_block                 | 3.6 3
            Toadstool Dream      | MUSHROOM   | ERUPT | red_wool bone_block purple_wool                      | 4.6 2
            Witch's Kettle       | CAULDRON   | DROP  | blackstone purple_wool netherite_block               | 4.3 2
            Devil's Bargain      | CHEST      | SWELL | crimson_planks red_nether_bricks gold_block          | 4.3 2
            Birdcage Dream       | CAGE       | DROP  | gold_block crimson_planks red_wool                   | 4.3 2
            Soul Drill           | DRILL      | ERUPT | soul_sand blackstone shroomlight                     | 4.0 3
            Red Star             | STAR       | SPIN  | red_concrete magma_block gold_block                  | 4.6 2
            Hollow Pumpkin       | CUBE       | SPIN  | pumpkin jack_o_lantern dark_oak_planks               | 4.0 2
            Cough Syrup          | BOTTLE     | SPIN  | red_stained_glass bone_block purple_wool             | 3.6 3
            Tormentor's Hammer   | HAMMER     | SLAM  | netherite_block crimson_planks gold_block            | 4.6 2
            Nightmare Tree       | TREE       | ERUPT | black_wool crimson_hyphae red_wool                   | 4.6 2
            Melting Snowman      | SNOWMAN    | SWELL | bone_block black_concrete red_concrete               | 4.0 2
            Thorn Burst          | SPIKES     | SWELL | crimson_hyphae red_concrete black_wool               | 4.3 2
            Molten Crown         | CROWN      | ERUPT | magma_block shroomlight gold_block                   | 4.6 2
            Lullaby Bell         | BELL       | SPIN  | crimson_planks gold_block black_concrete             | 4.3 2
            Restless Sphere      | ORB        | DROP  | purple_wool black_wool red_wool                      | 4.3 3
            """);
}
