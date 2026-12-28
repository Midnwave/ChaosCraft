package com.blockforge.chaoscraft.modes.freezingice.attacks.classic;

import com.blockforge.chaoscraft.api.rig.Aura;
import com.blockforge.chaoscraft.api.rig.DodgeSpec;

import java.util.List;

/** Freezing Ice's simple attacks: something frozen arrives, stays a while and keeps hurting whoever is in its ring. */
public final class FreezingIceClassics {
    private FreezingIceClassics() {}

    private static final Aura.Theme THEME = new Aura.Theme("block.glass.place", "block.glass.break",
            "SNOWFLAKE", 0x66E0FF, 36, 30, 6);

    public static final List<DodgeSpec> LIST = Aura.table(THEME, """
            Icicle Drop          | ARROW      | DROP  | packed_ice blue_ice white_wool                       | 3.3 3
            Frost Anvil          | ANVIL      | DROP  | blue_ice packed_ice snow_block                       | 4.3 2
            Glacier Pillar       | PILLAR     | ERUPT | packed_ice snow_block blue_ice                       | 3.6 3
            Ice Fangs            | SPIKES     | ERUPT | blue_ice packed_ice snow_block                       | 4.0 3
            Giant Snowball       | ORB        | DROP  | snow_block white_wool packed_ice                     | 4.6 3
            Frozen Snowman       | SNOWMAN    | DROP  | snow_block blue_ice light_blue_concrete              | 4.3 2
            Rime Crystal         | CRYSTAL    | SPIN  | light_blue_stained_glass blue_ice sea_lantern        | 4.0 3
            Winter Bell          | BELL       | SLAM  | polished_diorite iron_block blue_ice                 | 4.9 1
            Heavy Snowflake      | STAR       | SPIN  | white_concrete light_blue_concrete sea_lantern       | 4.6 3
            Pine Fall            | TREE       | DROP  | spruce_leaves spruce_log snow_block                  | 4.6 2
            Avalanche Boulder    | BOULDER    | SPIN  | snow_block packed_ice calcite                        | 4.9 2
            Permafrost Fist      | FIST       | SLAM  | packed_ice blue_ice snow_block                       | 4.6 2
            Ice Mallet           | HAMMER     | SLAM  | blue_ice spruce_log snow_block                       | 4.6 2
            Frozen Skull         | SKULL      | SWELL | calcite blue_ice packed_ice                          | 4.3 2
            Frost Lantern        | LANTERN    | DROP  | spruce_planks sea_lantern iron_block                 | 4.0 2
            Icebound Chest       | CHEST      | SLAM  | spruce_planks packed_ice iron_block                  | 4.3 2
            Hail Die             | DICE       | SPIN  | white_stained_glass blue_ice packed_ice              | 4.3 2
            Polar Crown          | CROWN      | DROP  | quartz_block blue_ice sea_lantern                    | 4.3 2
            Sleet Glass          | HOURGLASS  | SWELL | light_blue_stained_glass spruce_planks snow_block    | 4.3 2
            Ice Wheel            | WHEEL      | SPIN  | packed_ice blue_ice iron_block                       | 4.6 2
            Frozen Block         | CUBE       | SWELL | blue_ice sea_lantern packed_ice                      | 4.3 2
            Frost Eye            | EYE        | SWELL | snow_block light_blue_concrete blue_ice              | 4.3 2
            Winter Totem         | TOTEM      | ERUPT | stripped_spruce_log snow_block blue_ice              | 3.6 2
            Frostbite Jaws       | JAWS       | SWELL | packed_ice white_concrete blue_ice                   | 4.6 2
            Penguin Parcel       | GIFT       | DROP  | white_wool blue_ice light_blue_concrete              | 4.3 2
            Cocoa Cauldron       | CAULDRON   | DROP  | iron_block brown_wool polished_diorite               | 4.3 2
            Blue Candle          | CANDLE     | ERUPT | light_blue_concrete packed_ice sea_lantern           | 3.6 3
            Snowcap              | MUSHROOM   | ERUPT | snow_block spruce_planks blue_ice                    | 4.6 2
            Frozen Key           | KEY        | SPIN  | blue_ice iron_block sea_lantern                      | 3.6 3
            Ice Cage             | CAGE       | DROP  | packed_ice snow_block blue_ice                       | 4.3 2
            Ice Auger            | DRILL      | ERUPT | iron_block packed_ice spruce_planks                  | 4.0 3
            Frozen Tome          | BOOK       | SLAM  | white_concrete cyan_terracotta blue_ice              | 4.6 1
            Stopped Clock        | CLOCK      | SLAM  | quartz_block blue_ice iron_block                     | 4.3 2
            Hoarfrost Chandelier | CHANDELIER | SLAM  | iron_block spruce_planks sea_lantern                 | 4.6 2
            Cold Steel           | SWORD      | DROP  | iron_block blue_ice spruce_log                       | 3.6 3
            Northern Orb         | ORB        | SWELL | light_blue_stained_glass sea_lantern packed_ice      | 4.9 2
            Sleet Shard          | CRYSTAL    | DROP  | ice packed_ice white_stained_glass                   | 3.6 3
            Frozen Monolith      | PILLAR     | SLAM  | diorite polished_diorite blue_ice                    | 4.0 3
            Hoar Star            | STAR       | ERUPT | blue_ice packed_ice sea_lantern                      | 4.3 2
            Snow Crown           | CROWN      | ERUPT | snow_block packed_ice blue_ice                       | 4.6 2
            """);
}
