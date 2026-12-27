package com.blockforge.chaoscraft.modes.tutorial.attacks.classic;

import com.blockforge.chaoscraft.api.rig.DodgeSpec;
import com.blockforge.chaoscraft.api.rig.Strike;

import java.util.List;

/** The Tutorial's simple attacks: something from school appears, shows its ring and hits, gently. */
public final class TutorialClassics {
    private TutorialClassics() {}

    private static final Strike.Theme THEME = new Strike.Theme("block.note_block.pling", "block.wood.break",
            "HAPPY_VILLAGER", 0xFFD23F, 50, 5, 6);

    public static final List<DodgeSpec> LIST = Strike.table(THEME, """
            Falling Homework     | BOOK       | DROP  | white_concrete oak_planks blue_concrete              | 2.4 2
            Gym Ball             | ORB        | DROP  | red_concrete white_concrete blue_concrete            | 2.2 3
            Home Time Bell       | BELL       | SLAM  | yellow_concrete oak_planks red_concrete              | 2.6 1
            Toy Block            | DICE       | SPIN  | birch_planks red_concrete blue_concrete              | 2.2 2
            Pencil Stub          | PILLAR     | ERUPT | yellow_concrete pink_wool black_concrete             | 2.0 3
            Paint Pot            | CAULDRON   | DROP  | terracotta lime_wool oak_planks                      | 2.2 2
            Gold Star            | STAR       | SPIN  | yellow_concrete gold_block white_concrete            | 2.4 2
            Teacher's Clock      | CLOCK      | SLAM  | oak_planks white_concrete black_concrete             | 2.2 2
            Apple Tree           | TREE       | ERUPT | green_concrete stripped_oak_log red_concrete         | 2.4 2
            Class Globe          | ORB        | SWELL | blue_concrete green_concrete yellow_concrete         | 2.4 2
            Practice Anvil       | ANVIL      | DROP  | smooth_sandstone sandstone bricks                    | 2.2 2
            Foam Hammer          | HAMMER     | SLAM  | orange_wool oak_planks yellow_concrete               | 2.4 2
            Foam Sword           | SWORD      | DROP  | lime_wool orange_wool oak_planks                     | 2.0 3
            Rubber Arrow         | ARROW      | DROP  | red_concrete birch_planks white_concrete             | 1.8 3
            Prize Box            | GIFT       | DROP  | emerald_block yellow_wool red_concrete               | 2.2 2
            Paper Crown          | CROWN      | DROP  | yellow_concrete red_concrete blue_concrete           | 2.2 2
            Juice Bottle         | BOTTLE     | SPIN  | glass oak_planks orange_wool                         | 2.0 3
            Reading Lamp         | LANTERN    | DROP  | green_concrete glowstone oak_planks                  | 2.2 2
            Sand Timer           | HOURGLASS  | SWELL | sandstone oak_planks yellow_concrete                 | 2.2 2
            Big Mushroom         | MUSHROOM   | ERUPT | red_concrete white_wool white_concrete               | 2.4 2
            Snowman Lesson       | SNOWMAN    | DROP  | snow_block black_concrete orange_wool                | 2.2 2
            Lunch Box            | CHEST      | SLAM  | red_concrete blue_concrete yellow_concrete           | 2.2 2
            Locker Key           | KEY        | SPIN  | gold_block oak_planks red_concrete                   | 2.0 3
            Toy Wheel            | WHEEL      | SPIN  | black_wool oak_planks red_concrete                   | 2.4 2
            Jigsaw Cube          | CUBE       | SWELL | crafting_table target note_block                     | 2.2 2
            Building Brick       | PILLAR     | SLAM  | bricks smooth_sandstone terracotta                   | 2.0 3
            Hay Roll             | BOULDER    | SPIN  | hay_block oak_planks yellow_concrete                 | 2.4 2
            Pumpkin Drop         | ORB        | DROP  | pumpkin orange_wool green_concrete                   | 2.2 3
            Jukebox Tumble       | CUBE       | SPIN  | jukebox note_block oak_planks                        | 2.2 2
            Target Stamp         | PILLAR     | DROP  | target oak_planks red_concrete                       | 2.0 3
            Party Candle         | CANDLE     | ERUPT | light_blue_concrete pink_wool shroomlight            | 2.0 3
            Mascot Idol          | TOTEM      | ERUPT | birch_planks oak_planks black_concrete               | 2.0 2
            High Five            | FIST       | SLAM  | terracotta bricks yellow_concrete                    | 2.4 2
            Toy Drill            | DRILL      | ERUPT | yellow_concrete black_concrete orange_wool           | 2.0 3
            Monkey Bars          | CAGE       | DROP  | oak_planks red_concrete yellow_concrete              | 2.2 2
            Nursery Mobile       | CHANDELIER | SLAM  | oak_planks birch_planks yellow_wool                  | 2.4 2
            Friendly Chomper     | JAWS       | SWELL | lime_wool white_concrete red_concrete                | 2.4 2
            Hall Monitor         | EYE        | SWELL | white_concrete green_concrete black_concrete         | 2.0 2
            Science Skull        | SKULL      | SWELL | white_concrete black_concrete smooth_sandstone       | 2.2 2
            Crayon Burst         | SPIKES     | ERUPT | blue_concrete red_concrete yellow_concrete           | 2.0 3
            """);
}
