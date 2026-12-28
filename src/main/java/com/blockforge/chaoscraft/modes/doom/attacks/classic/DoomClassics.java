package com.blockforge.chaoscraft.modes.doom.attacks.classic;

import com.blockforge.chaoscraft.api.rig.Aura;
import com.blockforge.chaoscraft.api.rig.DodgeSpec;

import java.util.List;

/** Doom's simple attacks: something burning arrives, stays a while and keeps hurting whoever is in its ring. */
public final class DoomClassics {
    private DoomClassics() {}

    private static final Aura.Theme THEME = new Aura.Theme("item.firecharge.use", "entity.generic.explode",
            "FLAME", 0xFF5500, 36, 30, 6);

    public static final List<DodgeSpec> LIST = Aura.table(THEME, """
            Doom Anvil           | ANVIL      | DROP  | netherite_block blackstone magma_block               | 4.3 2
            Cinder Meteor        | BOULDER    | DROP  | magma_block blackstone shroomlight                   | 4.9 2
            Basalt Spire         | PILLAR     | ERUPT | polished_basalt basalt magma_block                   | 3.6 3
            Magma Fangs          | SPIKES     | ERUPT | blackstone magma_block shroomlight                   | 4.0 3
            Siege Hammer         | HAMMER     | SLAM  | netherite_block polished_basalt magma_block          | 4.9 1
            Ember Orb            | ORB        | SWELL | magma_block orange_concrete shroomlight              | 4.6 2
            Falling Warhead      | DRILL      | DROP  | netherite_block redstone_block coal_block            | 4.0 3
            Slag Cauldron        | CAULDRON   | DROP  | blackstone magma_block netherite_block               | 4.3 2
            Executioner's Edge   | SWORD      | DROP  | netherite_block red_concrete coal_block              | 3.6 3
            Doomsday Dial        | CLOCK      | SLAM  | blackstone redstone_block shroomlight                | 4.6 2
            Alarm Bell           | BELL       | SLAM  | netherite_block coal_block redstone_block            | 4.9 1
            Ash Skull            | SKULL      | SWELL | tuff coal_block magma_block                          | 4.3 2
            Furnace Cube         | CUBE       | SPIN  | blackstone magma_block netherite_block               | 4.3 2
            Obsidian Shard       | CRYSTAL    | DROP  | obsidian crying_obsidian magma_block                 | 4.0 3
            Gear of Ruin         | WHEEL      | SPIN  | deepslate netherite_block magma_block                | 4.6 2
            Supernova            | STAR       | SWELL | shroomlight magma_block glowstone                    | 5.3 1
            Cinder Tree          | TREE       | ERUPT | coal_block basalt magma_block                        | 4.6 2
            Falling Brazier      | CHANDELIER | SLAM  | blackstone netherite_block shroomlight               | 4.6 2
            Tyrant's Crown       | CROWN      | DROP  | ancient_debris magma_block redstone_block            | 4.3 2
            Firebomb Flask       | BOTTLE     | DROP  | orange_concrete coal_block redstone_block            | 4.0 3
            Snake Eyes           | DICE       | SPIN  | obsidian magma_block shroomlight                     | 4.3 2
            Hell Lamp            | LANTERN    | DROP  | netherite_block glowstone blackstone                 | 4.0 2
            Sands of Doom        | HOURGLASS  | SWELL | tuff blackstone magma_block                          | 4.3 2
            Titan Fist           | FIST       | SLAM  | blackstone magma_block netherite_block               | 5.3 1
            Ballista Bolt        | ARROW      | DROP  | netherite_block basalt red_concrete                  | 3.3 3
            Burning Grimoire     | BOOK       | SLAM  | orange_concrete coal_block red_concrete              | 4.6 1
            Vault Key            | KEY        | SPIN  | ancient_debris netherite_block magma_block           | 3.6 3
            Fire Fungus          | MUSHROOM   | ERUPT | magma_block blackstone shroomlight                   | 4.6 2
            Dead Drop            | GIFT       | DROP  | coal_block red_concrete netherite_block              | 4.3 2
            Obelisk Face         | TOTEM      | ERUPT | polished_blackstone_bricks basalt redstone_block     | 3.6 2
            Hellhound Jaws       | JAWS       | SWELL | netherrack tuff magma_block                          | 4.6 2
            Baleful Eye          | EYE        | SWELL | magma_block orange_concrete coal_block               | 4.3 2
            Pyre Candle          | CANDLE     | ERUPT | blackstone coal_block shroomlight                    | 3.6 3
            Doom Strongbox       | CHEST      | SLAM  | deepslate netherite_block ancient_debris             | 4.3 2
            Ember Cage           | CAGE       | DROP  | netherite_block blackstone magma_block               | 4.3 2
            Lava Bomb            | ORB        | DROP  | obsidian magma_block shroomlight                     | 4.3 3
            Crust Breaker        | DRILL      | ERUPT | ancient_debris blackstone magma_block                | 4.0 3
            Scorched Boulder     | BOULDER    | SPIN  | tuff deepslate coal_block                            | 4.6 2
            Cinder Man           | SNOWMAN    | ERUPT | coal_block magma_block shroomlight                   | 4.0 2
            Caldera Crown        | CROWN      | ERUPT | magma_block obsidian shroomlight                     | 4.9 2
            """);
}
