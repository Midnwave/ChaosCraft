package com.blockforge.chaoscraft.modes.corruption.attacks.classic;

import com.blockforge.chaoscraft.api.rig.Aura;
import com.blockforge.chaoscraft.api.rig.DodgeSpec;

import java.util.List;

/** Corruption's simple attacks: something glitches into place and keeps hurting whoever is in its ring. */
public final class CorruptionClassics {
    private CorruptionClassics() {}

    private static final Aura.Theme THEME = new Aura.Theme("block.note_block.bit", "entity.generic.explode",
            "WITCH", 0xB040FF, 36, 30, 6);

    public static final List<DodgeSpec> LIST = Aura.table(THEME, """
            Bad Sector           | CUBE       | SWELL | command_block sculk crying_obsidian                  | 4.3 2
            Blue Screen          | BOOK       | SLAM  | blue_concrete white_concrete black_concrete          | 4.6 2
            Dead Pixel           | ORB        | DROP  | black_concrete magenta_concrete purple_concrete      | 4.0 3
            Leaking Cache        | CAULDRON   | DROP  | obsidian magenta_concrete crying_obsidian            | 4.3 2
            Fork Spikes          | SPIKES     | ERUPT | observer purple_concrete redstone_block              | 4.0 3
            Ban Hammer           | HAMMER     | SLAM  | bedrock redstone_block command_block                 | 4.9 1
            Kernel Panic         | SKULL      | SWELL | black_concrete redstone_lamp obsidian                | 4.3 2
            Overflow Column      | PILLAR     | ERUPT | observer bedrock magenta_concrete                    | 3.6 3
            Wild Pointer         | ARROW      | DROP  | magenta_concrete black_concrete command_block        | 3.3 3
            Dropped Packet       | GIFT       | DROP  | observer redstone_block chain_command_block          | 4.3 2
            Endless Loop         | WHEEL      | SPIN  | repeating_command_block black_concrete magenta_concrete | 4.6 2
            Heavy Attachment     | ANVIL      | DROP  | sculk crying_obsidian sculk_catalyst                 | 4.3 2
            Missing Texture      | DICE       | SPIN  | magenta_concrete black_concrete purple_concrete      | 4.3 2
            Trojan Idol          | TOTEM      | ERUPT | dispenser observer redstone_block                    | 3.6 2
            Root Access          | TREE       | ERUPT | sculk warped_wart_block amethyst_block               | 4.6 2
            Spore Driver         | MUSHROOM   | ERUPT | nether_wart_block crimson_hyphae amethyst_block      | 4.6 2
            Overclocked Core     | CRYSTAL    | SPIN  | redstone_block magma_block redstone_lamp             | 4.0 3
            Firewall Drop        | CAGE       | DROP  | magma_block obsidian redstone_block                  | 4.3 2
            Rogue Cursor         | SWORD      | DROP  | white_concrete black_concrete black_concrete         | 3.6 3
            Loading Wheel        | CLOCK      | SLAM  | black_concrete white_concrete magenta_concrete       | 4.3 2
            Admin Crown          | CROWN      | DROP  | command_block chain_command_block repeating_command_block | 4.3 2
            Archive Bomb         | CHEST      | SWELL | tnt obsidian redstone_block                          | 4.9 1
            Phishing Lure        | LANTERN    | DROP  | obsidian amethyst_block crying_obsidian              | 4.0 2
            Session Timeout      | HOURGLASS  | SWELL | purple_stained_glass black_concrete magenta_concrete | 4.3 2
            Spyware              | EYE        | SWELL | obsidian redstone_block black_concrete               | 4.3 2
            Hard Reset           | FIST       | SLAM  | bedrock redstone_block black_concrete                | 4.6 2
            Data Drill           | DRILL      | ERUPT | observer bedrock redstone_lamp                       | 4.0 3
            Popup Window         | BOOK       | DROP  | white_concrete blue_concrete red_concrete            | 4.0 3
            Password Key         | KEY        | SPIN  | chain_command_block black_concrete command_block     | 3.6 3
            Corrupted Save       | BOTTLE     | DROP  | purple_stained_glass sculk_catalyst amethyst_block   | 3.6 3
            Glitch Star          | STAR       | SPIN  | magenta_concrete amethyst_block purple_concrete      | 4.6 3
            Sculk Bite           | JAWS       | SWELL | sculk white_concrete crying_obsidian                 | 4.6 2
            Server Rack          | PILLAR     | SLAM  | black_concrete observer redstone_lamp                | 4.0 3
            Magnet Cluster       | BOULDER    | SPIN  | crying_obsidian obsidian amethyst_block              | 4.6 2
            Flicker Candle       | CANDLE     | ERUPT | black_concrete obsidian magenta_concrete             | 3.6 3
            Error Chime          | BELL       | SLAM  | magenta_concrete black_concrete redstone_block       | 4.9 1
            Snow Crash           | SNOWMAN    | SWELL | white_concrete black_concrete magenta_concrete       | 4.0 2
            Signal Jammer        | CHANDELIER | SLAM  | black_concrete observer redstone_lamp                | 4.6 2
            Fault Star           | STAR       | ERUPT | obsidian crying_obsidian redstone_block              | 4.3 2
            Zero Day             | SPIKES     | DROP  | amethyst_block sculk magenta_concrete                | 4.0 3
            """);
}
