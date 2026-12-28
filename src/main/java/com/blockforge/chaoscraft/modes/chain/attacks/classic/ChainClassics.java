package com.blockforge.chaoscraft.modes.chain.attacks.classic;

import com.blockforge.chaoscraft.api.rig.Aura;
import com.blockforge.chaoscraft.api.rig.DodgeSpec;

import java.util.List;

/** Chain's simple attacks: something from the gaol appears, stays a while and keeps hurting whoever is in its ring. */
public final class ChainClassics {
    private ChainClassics() {}

    private static final Aura.Theme THEME =
            new Aura.Theme("block.chain.place", "block.anvil.land", "CRIT", 0xFF6A30, 36, 30, 6);

    public static final List<DodgeSpec> LIST = Aura.table(THEME, """
            Turnkey's Anvil       | ANVIL      | DROP  | iron_block polished_blackstone raw_iron_block        | 4.3 2
            Cell Block Pillar     | PILLAR     | ERUPT | deepslate_bricks polished_deepslate lodestone        | 3.6 3
            Ball and Shackle      | ORB        | DROP  | polished_blackstone iron_block gilded_blackstone     | 4.0 3
            Rack Spikes           | SPIKES     | ERUPT | iron_block blackstone redstone_block                 | 4.0 3
            Gaol Hammer           | HAMMER     | SLAM  | netherite_block dark_oak_planks iron_block           | 4.6 2
            Solitary Box          | CUBE       | DROP  | iron_block crying_obsidian netherite_block           | 4.3 2
            Cold Iron Shard       | CRYSTAL    | SPIN  | raw_iron_block iron_block lodestone                  | 3.6 3
            Curfew Bell           | BELL       | SLAM  | waxed_copper_block dark_oak_planks gold_block        | 4.9 1
            Lifer's Skull         | SKULL      | SWELL | smooth_stone blackstone polished_blackstone          | 4.3 2
            Headsman's Blade      | SWORD      | DROP  | iron_block gilded_blackstone dark_oak_planks         | 3.6 3
            Breaking Cartwheel    | WHEEL      | SPIN  | dark_oak_planks iron_block netherite_block           | 4.6 2
            Morning Star          | STAR       | SWELL | netherite_block iron_block redstone_block            | 4.6 2
            Hanging Chandelier    | CHANDELIER | SLAM  | iron_block polished_blackstone shroomlight           | 4.6 2
            Warden's Crown        | CROWN      | DROP  | gold_block redstone_block crying_obsidian            | 4.3 2
            Contraband Bottle     | BOTTLE     | DROP  | weathered_copper spruce_planks gold_block            | 3.6 3
            Loaded Die            | DICE       | SPIN  | smooth_stone blackstone polished_blackstone          | 4.3 2
            Night Watch Lantern   | LANTERN    | DROP  | iron_block shroomlight dark_oak_planks               | 4.0 2
            Sentence Glass        | HOURGLASS  | SWELL | tuff_bricks dark_oak_planks iron_block               | 4.3 2
            Iron Fist             | FIST       | SLAM  | iron_block polished_deepslate netherite_block        | 4.6 2
            Tunnel Borer          | DRILL      | ERUPT | raw_iron_block netherite_block waxed_copper_block    | 4.0 3
            Portcullis Point      | ARROW      | DROP  | iron_block dark_oak_planks polished_blackstone       | 3.3 3
            Quarry Rock           | BOULDER    | DROP  | cobbled_deepslate blackstone raw_iron_block          | 4.6 2
            Gaol Ledger           | BOOK       | SLAM  | smooth_stone dark_oak_planks blackstone              | 4.6 1
            Master Key Drop       | KEY        | SPIN  | gold_block polished_blackstone redstone_block        | 3.6 3
            Dungeon Cap           | MUSHROOM   | ERUPT | oxidized_copper tuff_bricks smooth_stone             | 4.6 2
            Parcel From Outside   | GIFT       | DROP  | spruce_planks iron_block redstone_block              | 4.3 2
            Jailer's Idol         | TOTEM      | ERUPT | chiseled_tuff_bricks polished_deepslate redstone_block | 3.6 2
            Rust Block Tumble     | CUBE       | SPIN  | exposed_copper weathered_copper oxidized_copper      | 4.0 3
            Man Trap              | JAWS       | SWELL | iron_block smooth_stone polished_blackstone          | 4.6 2
            Counting Clock        | CLOCK      | SLAM  | polished_blackstone gold_block iron_block            | 4.3 2
            Spyhole Eye           | EYE        | SWELL | iron_block redstone_block netherite_block            | 4.0 2
            Boiling Gruel         | CAULDRON   | DROP  | netherite_block magma_block iron_block               | 4.3 2
            Vigil Candle          | CANDLE     | ERUPT | smooth_stone polished_blackstone shroomlight         | 3.6 3
            Confiscation Chest    | CHEST      | SLAM  | dark_oak_planks polished_blackstone gold_block       | 4.3 2
            Gibbet Drop           | CAGE       | DROP  | iron_block polished_blackstone crying_obsidian       | 4.0 2
            Slag Ball             | BOULDER    | SPIN  | magma_block blackstone gilded_blackstone             | 4.3 2
            Copper Stamp          | PILLAR     | SLAM  | waxed_copper_block exposed_copper iron_block         | 4.0 3
            Falling Bolt          | ANVIL      | SPIN  | netherite_block lodestone iron_block                 | 3.6 3
            Spiked Collar         | CROWN      | ERUPT | iron_block netherite_block redstone_block            | 4.6 2
            Lockmaster's Mallet   | HAMMER     | SPIN  | smooth_stone spruce_planks gold_block                | 4.3 2
            """);
}
