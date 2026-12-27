package com.blockforge.chaoscraft.modes.tutorial.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.DodgeSpec;

import java.util.List;
import java.util.Set;

import static com.blockforge.chaoscraft.api.rig.DodgeSpec.Kind.MODEL;
import static com.blockforge.chaoscraft.api.rig.DodgeSpec.Move.*;
import static com.blockforge.chaoscraft.api.rig.DodgeSpec.option;

/** The teaching staff: gentle bosses that players can hit and kill. */
final class TutorialBosses {
    private TutorialBosses() {}

    static final List<DodgeSpec> LIST = List.of(
            DodgeSpec.of("patches_zombie", "Patches the Practice Zombie", MODEL, 1, Set.of(REPOSITION, SNEAK, JUMP), false,
                    "Step out of the smash, sneak under the swipe, and jump when its arm thumps the floor.",
                    45, 6, 7, PatchesZombie::new,
                    option("turns", 6, 3, 14, "Number of moves before it tires"),
                    option("health", 160, 40, 4000, "Boss health for one player, half hearts"),
                    option("hitbox", 3, 1.5, 6, "Height of the part players can hit, blocks"),
                    option("thump-speed", 0.3, 0.2, 0.4, "How fast the thump wave spreads")),
            DodgeSpec.of("coach_crab", "Coach Crab", MODEL, 1, Set.of(JUMP, REPOSITION), false,
                    "Jump the wave, keep out from in front of the pincers, and leave its lane when it scuttles.",
                    45, 6, 7, CoachCrab::new,
                    option("turns", 6, 3, 14, "Number of moves before it tires"),
                    option("health", 180, 40, 4000, "Boss health for one player, half hearts"),
                    option("hitbox", 2.6, 1.5, 6, "Height of the part players can hit, blocks"),
                    option("scuttle-ticks", 28, 22, 60, "Time the scuttle takes to cross")),
            DodgeSpec.of("professor_bubbles", "Professor Bubbles", MODEL, 2, Set.of(REPOSITION, STAND_STILL, LOOK_AWAY),
                    false, "Step out from under the flasks, freeze in the fumes and turn your back on the flash.",
                    50, 6, 7, ProfessorBubbles::new,
                    option("turns", 6, 3, 14, "Number of moves before the lesson ends"),
                    option("health", 180, 40, 4000, "Boss health for one player, half hearts"),
                    option("hitbox", 3.2, 1.5, 6, "Height of the part players can hit, blocks"),
                    option("fume-ticks", 26, 20, 60, "How long to stay frozen")),
            DodgeSpec.of("mr_splinter", "Mr. Splinter", MODEL, 2, Set.of(REPOSITION, SNEAK, COVER), false,
                    "Step off the chop line, sneak under the hatchet and get behind a workbench for the horn.",
                    50, 7, 8, MrSplinter::new,
                    option("turns", 6, 3, 14, "Number of moves before the bell rings"),
                    option("health", 200, 40, 4000, "Boss health for one player, half hearts"),
                    option("hitbox", 3, 1.5, 6, "Height of the part players can hit, blocks"),
                    option("hatchet-ticks", 56, 44, 90, "Time the hatchet flies out and back")),
            DodgeSpec.of("pip_golem", "Pip the Big Golem", MODEL, 2, Set.of(JUMP, REPOSITION, KEEP_MOVING), false,
                    "Leave the stomp and jump its wave, stand between the stone rows, and keep moving while Pip digs.",
                    45, 6, 7, PipGolem::new,
                    option("turns", 6, 3, 14, "Number of moves before Pip naps"),
                    option("health", 170, 40, 4000, "Boss health for one player, half hearts"),
                    option("hitbox", 2.5, 1.5, 6, "Height of the part players can hit, blocks"),
                    option("rows", 6, 3, 6, "Rows of stones Pip calls up")),
            DodgeSpec.of("rolo_golem", "Rolo the Bowling Golem", MODEL, 1, Set.of(REPOSITION, JUMP), false,
                    "Leave its lane when it rolls, step back from the fists, and jump both waves of the flop.",
                    45, 7, 8, RoloGolem::new,
                    option("turns", 6, 3, 14, "Number of moves before it tires"),
                    option("health", 220, 40, 4000, "Boss health for one player, half hearts"),
                    option("hitbox", 2.8, 1.5, 6, "Height of the part players can hit, blocks"),
                    option("roll-ticks", 30, 24, 60, "Time one roll down the alley takes")),
            DodgeSpec.of("tumbles_stacker", "Tumbles the Stacker", MODEL, 2, Set.of(REPOSITION, SNEAK, STRIKE), false,
                    "Step aside from the falling tower, sneak under the spinning blocks and punch the fizzing one.",
                    50, 7, 8, TumblesGolem::new,
                    option("turns", 6, 3, 14, "Number of moves before the toys run out"),
                    option("health", 200, 40, 4000, "Boss health for one player, half hearts"),
                    option("hitbox", 3.2, 1.5, 6, "Height of the part players can hit, blocks"),
                    option("fuse-ticks", 64, 46, 110, "Time to reach the fizzing block")));
}
