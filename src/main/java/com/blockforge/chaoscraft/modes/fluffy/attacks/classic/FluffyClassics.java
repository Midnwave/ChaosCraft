package com.blockforge.chaoscraft.modes.fluffy.attacks.classic;

import com.blockforge.chaoscraft.api.rig.Aura;
import com.blockforge.chaoscraft.api.rig.DodgeSpec;

import java.util.List;

/** Fluffy's simple attacks: something soft and much too big stays, and keeps hurting whoever is in its ring. */
public final class FluffyClassics {
    private FluffyClassics() {}

    private static final Aura.Theme THEME = new Aura.Theme("block.note_block.bell", "entity.chicken.egg",
            "CHERRY_LEAVES", 0xFF66B2, 36, 30, 6);

    public static final List<DodgeSpec> LIST = Aura.table(THEME, """
            Birthday Candle      | CANDLE     | DROP  | pink_wool white_wool shroomlight                     | 3.6 3
            Present Pile         | GIFT       | DROP  | pink_wool yellow_wool white_wool                     | 4.3 3
            Giant Gumball        | ORB        | DROP  | pink_concrete white_wool yellow_wool                 | 4.0 3
            Marshmallow Stack    | PILLAR     | ERUPT | white_wool pink_wool pink_concrete                   | 3.6 3
            Squeaky Mallet       | HAMMER     | SLAM  | yellow_wool cherry_planks pink_wool                  | 4.6 2
            Teddy Paw            | FIST       | SLAM  | brown_wool pink_wool white_wool                      | 4.6 2
            Toadstool Pop        | MUSHROOM   | ERUPT | pink_concrete white_wool white_concrete              | 4.6 2
            Blossom Tree         | TREE       | ERUPT | cherry_leaves cherry_log pink_wool                   | 4.6 2
            Snow Friend          | SNOWMAN    | DROP  | snow_block black_wool pink_wool                      | 4.0 2
            Honey Pot            | CAULDRON   | DROP  | honeycomb_block honey_block yellow_wool              | 4.3 2
            Jelly Cube           | CUBE       | SWELL | slime_block pink_stained_glass lime_wool             | 4.3 2
            Candy Die            | DICE       | SPIN  | white_wool pink_concrete light_blue_wool             | 4.3 2
            Star Cookie          | STAR       | SPIN  | yellow_wool orange_wool white_wool                   | 4.6 2
            Party Tiara          | CROWN      | DROP  | yellow_concrete pink_wool light_blue_wool            | 4.3 2
            Lemonade Bottle      | BOTTLE     | SPIN  | pink_stained_glass cherry_planks yellow_wool         | 3.6 3
            Birdhouse Clock      | CLOCK      | SLAM  | cherry_planks yellow_wool pink_wool                  | 4.3 2
            Storybook            | BOOK       | SLAM  | white_wool pink_wool light_blue_wool                 | 4.6 1
            Yarn Ball            | BOULDER    | SPIN  | magenta_wool pink_wool white_wool                    | 4.6 2
            Lollipop Rain        | ARROW      | DROP  | pink_wool white_concrete magenta_wool                | 3.3 3
            Sugar Crystal        | CRYSTAL    | ERUPT | pink_stained_glass white_wool pink_concrete          | 4.0 3
            Picnic Anvil         | ANVIL      | DROP  | pink_terracotta white_wool yellow_wool               | 4.3 2
            Music Box Bell       | BELL       | SLAM  | yellow_concrete cherry_planks pink_wool              | 4.9 1
            Fairy Lantern        | LANTERN    | DROP  | cherry_planks glowstone pink_wool                    | 4.0 2
            Nap Timer            | HOURGLASS  | SWELL | pink_stained_glass cherry_planks white_wool          | 4.3 2
            Cotton Puff          | ORB        | SWELL | white_wool pink_wool light_blue_wool                 | 4.9 2
            Diary Key            | KEY        | SPIN  | yellow_concrete pink_wool white_wool                 | 3.6 3
            Toy Chest            | CHEST      | SLAM  | cherry_planks pink_wool yellow_concrete              | 4.3 2
            Hamster Wheel        | WHEEL      | SPIN  | light_blue_wool white_wool yellow_wool               | 4.6 2
            Dream Mobile         | CHANDELIER | SLAM  | cherry_planks white_wool yellow_wool                 | 4.6 2
            Pompom Burst         | SPIKES     | SWELL | pink_wool white_wool magenta_wool                    | 4.3 2
            Plush Stack          | TOTEM      | DROP  | orange_wool white_wool black_wool                    | 3.6 2
            Button Eye           | EYE        | SWELL | white_wool light_blue_wool black_wool                | 4.0 2
            Playpen              | CAGE       | DROP  | cherry_planks lime_wool yellow_wool                  | 4.3 2
            Gumdrop Drill        | DRILL      | ERUPT | lime_wool pink_wool white_wool                       | 4.0 3
            Melon Boulder        | BOULDER    | DROP  | melon pumpkin hay_block                              | 4.6 2
            Hay Tumble           | CUBE       | SPIN  | hay_block yellow_wool cherry_planks                  | 4.0 3
            Sweet Tooth          | JAWS       | SWELL | pink_concrete white_wool magenta_wool                | 4.6 2
            Sugar Skull          | SKULL      | SWELL | white_wool pink_concrete magenta_wool                | 4.3 2
            Candy Cane Blade     | SWORD      | DROP  | white_concrete pink_concrete yellow_wool             | 3.6 3
            Slime Bounce         | ORB        | DROP  | slime_block lime_wool white_wool                     | 4.3 3
            """);
}
