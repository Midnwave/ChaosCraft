package com.blockforge.chaoscraft.modes.bluemoon.attacks.classic;

import com.blockforge.chaoscraft.api.rig.Aura;
import com.blockforge.chaoscraft.api.rig.DodgeSpec;

import java.util.List;

/** Blue Moon's simple attacks: something falls out of the night, stays, and keeps hurting whoever is in its ring. */
public final class BlueMoonClassics {
    private BlueMoonClassics() {}

    private static final Aura.Theme THEME = new Aura.Theme("block.amethyst_block.chime",
            "block.amethyst_cluster.break", "END_ROD", 0x4FA8FF, 36, 30, 6);

    public static final List<DodgeSpec> LIST = Aura.table(THEME, """
            Moonrock             | BOULDER    | DROP  | end_stone calcite sea_lantern                        | 4.6 2
            Wishing Star         | STAR       | SPIN  | sea_lantern light_blue_concrete pearlescent_froglight | 4.3 3
            Tide Crystal         | CRYSTAL    | ERUPT | blue_stained_glass sea_lantern amethyst_block        | 4.0 3
            Lunar Orb            | ORB        | SWELL | light_blue_concrete lapis_block sea_lantern          | 4.6 2
            Crescent Blade       | SWORD      | DROP  | prismarine_bricks lapis_block dark_prismarine        | 3.6 3
            Midnight Bell        | BELL       | SLAM  | lapis_block dark_prismarine sea_lantern              | 4.9 1
            Drifting Lantern     | LANTERN    | DROP  | dark_prismarine sea_lantern lapis_block              | 4.0 2
            Star Needle          | ARROW      | DROP  | sea_lantern quartz_block light_blue_concrete         | 3.3 3
            Eclipse Dial         | CLOCK      | SLAM  | obsidian sea_lantern crying_obsidian                 | 4.6 2
            Moon Fangs           | SPIKES     | ERUPT | calcite end_stone sea_lantern                        | 4.0 3
            Gravity Fist         | FIST       | SLAM  | purpur_block blue_concrete sea_lantern               | 4.6 2
            Comet Core           | DRILL      | SPIN  | blue_ice sea_lantern pearlescent_froglight           | 3.6 3
            Howling Totem        | TOTEM      | ERUPT | lapis_block prismarine sea_lantern                   | 3.6 2
            Pale Skull           | SKULL      | SWELL | calcite crying_obsidian lapis_block                  | 4.3 2
            Astral Wheel         | WHEEL      | SPIN  | purpur_block quartz_block sea_lantern                | 4.6 2
            Selene's Crown       | CROWN      | DROP  | quartz_block sea_lantern lapis_block                 | 4.3 2
            Void Cube            | CUBE       | SWELL | crying_obsidian amethyst_block sea_lantern           | 4.3 2
            Sleepless Eye        | EYE        | SWELL | calcite blue_concrete obsidian                       | 4.3 2
            Orbit Die            | DICE       | SPIN  | end_stone_bricks lapis_block purpur_block            | 4.0 2
            Silver Anvil         | ANVIL      | DROP  | iron_block quartz_block sea_lantern                  | 4.3 2
            Dusk Pillar          | PILLAR     | ERUPT | purpur_block end_stone_bricks sea_lantern            | 3.6 3
            Tidal Glass          | HOURGLASS  | SWELL | light_blue_stained_glass dark_prismarine sea_lantern | 4.3 2
            Falling Star Chart   | BOOK       | SLAM  | smooth_quartz lapis_block blue_concrete              | 4.6 1
            Sky Key              | KEY        | SPIN  | quartz_block lapis_block sea_lantern                 | 3.6 3
            Moonshroom           | MUSHROOM   | ERUPT | blue_concrete calcite sea_lantern                    | 4.6 2
            Lost Satellite       | CAGE       | DROP  | iron_block blue_stained_glass sea_lantern            | 4.3 2
            Nebula Cauldron      | CAULDRON   | DROP  | crying_obsidian amethyst_block obsidian              | 4.3 2
            Vesper Flame         | CANDLE     | ERUPT | calcite lapis_block sea_lantern                      | 3.6 3
            Meteor Chest         | CHEST      | DROP  | end_stone purpur_block pearlescent_froglight         | 4.0 2
            Zenith Chandelier    | CHANDELIER | SLAM  | lapis_block quartz_block sea_lantern                 | 4.6 2
            Wolf Jaws            | JAWS       | SWELL | blue_concrete quartz_block lapis_block               | 4.6 2
            Cosmic Tree          | TREE       | ERUPT | blue_stained_glass dark_prismarine pearlescent_froglight | 4.6 2
            Gift of the Tide     | GIFT       | DROP  | lapis_block sea_lantern quartz_block                 | 4.3 2
            Moon Jar             | BOTTLE     | SPIN  | light_blue_stained_glass lapis_block pearlescent_froglight | 3.6 3
            Blue Giant           | ORB        | DROP  | blue_ice lapis_block sea_lantern                     | 5.3 1
            Pulsar               | STAR       | SWELL | pearlescent_froglight amethyst_block quartz_block    | 4.9 2
            Crater Maker         | BOULDER    | SPIN  | end_stone_bricks end_stone crying_obsidian           | 4.3 3
            Tidewright's Hammer  | HAMMER     | SLAM  | dark_prismarine quartz_block sea_lantern             | 4.6 2
            Moonbeam Shard       | CRYSTAL    | DROP  | packed_ice blue_ice sea_lantern                      | 4.0 3
            Aurora Spire         | TREE       | SWELL | verdant_froglight blue_stained_glass sea_lantern     | 4.3 2
            """);
}
