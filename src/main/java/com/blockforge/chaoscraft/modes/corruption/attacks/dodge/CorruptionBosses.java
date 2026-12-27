package com.blockforge.chaoscraft.modes.corruption.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.DodgeSpec;

import java.util.List;
import java.util.Set;

import static com.blockforge.chaoscraft.api.rig.DodgeSpec.Kind.MODEL;
import static com.blockforge.chaoscraft.api.rig.DodgeSpec.Move.*;
import static com.blockforge.chaoscraft.api.rig.DodgeSpec.option;

/** ModelEngine bosses. */
final class CorruptionBosses {
    private CorruptionBosses() {}

    static final List<DodgeSpec> LIST = List.of(
            DodgeSpec.of("deep_listener", "The Deep Listener", MODEL, 3, Set.of(REPOSITION, JUMP, SNEAK), false,
                    "Hop the lime arcs, duck the scream, and when it listens do not move, then run.",
                    30, 110, 28, DeepListener::new,
                    option("health", 900, 20, 200000, "Boss health for one player, half hearts"),
                    option("hitbox", 4.4, 1, 12, "Height of the part players can hit, blocks"),
                    option("attacks", 8, 3, 16, "Attacks before it falls"),
                    option("walk-speed", 0.16, 0.08, 0.3, "Blocks it walks per tick")),
            DodgeSpec.of("split_skull", "The Split Skull", MODEL, 3, Set.of(REPOSITION, JUMP, SNEAK), false,
                    "Get out from under the fists and hop their ripples, jump or duck each swipe, weave the skulls.",
                    30, 110, 28, SplitSkull::new,
                    option("health", 900, 20, 200000, "Boss health for one player, half hearts"),
                    option("hitbox", 5, 1, 12, "Height of the part players can hit, blocks"),
                    option("attacks", 8, 3, 16, "Attacks before it falls"),
                    option("walk-speed", 0.17, 0.08, 0.3, "Blocks it walks per tick")),
            DodgeSpec.of("unrendered", "The Unrendered Beast", MODEL, 2, Set.of(REPOSITION, JUMP), false,
                    "Dodge into the side it has already clawed, go out then back in, and stand between the spokes.",
                    30, 85, 24, Unrendered::new,
                    option("health", 800, 20, 200000, "Boss health for one player, half hearts"),
                    option("hitbox", 5, 1, 12, "Height of the part players can hit, blocks"),
                    option("attacks", 7, 3, 16, "Attacks before it falls"),
                    option("walk-speed", 0.19, 0.08, 0.3, "Blocks it walks per tick")),
            DodgeSpec.of("recursion_knight", "The Recursion Knight", MODEL, 2, Set.of(REPOSITION, JUMP, SNEAK), false,
                    "Every strike happens twice: once from the knight, once from the glass copy it leaves.",
                    28, 80, 22, RecursionKnight::new,
                    option("health", 700, 20, 200000, "Boss health for one player, half hearts"),
                    option("hitbox", 4, 1, 12, "Height of the part players can hit, blocks"),
                    option("attacks", 8, 5, 16, "Attacks before it falls"),
                    option("walk-speed", 0.18, 0.08, 0.3, "Blocks it walks per tick")),
            DodgeSpec.of("tearwalker", "The Tearwalker", MODEL, 2, Set.of(REPOSITION, JUMP), false,
                    "Run on when it appears behind you, leave its landing, dodge the cross and then its turn.",
                    30, 85, 24, Tearwalker::new,
                    option("health", 700, 20, 200000, "Boss health for one player, half hearts"),
                    option("hitbox", 3.2, 1, 12, "Height of the part players can hit, blocks"),
                    option("attacks", 8, 3, 16, "Attacks before it falls"),
                    option("walk-speed", 0.2, 0.08, 0.3, "Blocks it walks per tick")),
            DodgeSpec.of("memory_golem", "The Memory Golem", MODEL, 2, Set.of(REPOSITION, JUMP, SNEAK), false,
                    "Its thrown cubes stay. When it calls them home, do not stand between a cube and the golem.",
                    30, 85, 24, MemoryGolem::new,
                    option("health", 850, 20, 200000, "Boss health for one player, half hearts"),
                    option("hitbox", 4.4, 1, 12, "Height of the part players can hit, blocks"),
                    option("attacks", 8, 3, 16, "Attacks before it falls"),
                    option("walk-speed", 0.15, 0.08, 0.3, "Blocks it walks per tick")),
            DodgeSpec.of("null_herald", "The Null Herald", MODEL, 3, Set.of(REPOSITION, LOOK_AWAY), false,
                    "Close in then get out, swap tiles in the checker, sidestep three lunges, never look at the eye.",
                    30, 100, 26, NullHerald::new,
                    option("health", 800, 20, 200000, "Boss health for one player, half hearts"),
                    option("hitbox", 4.4, 1, 12, "Height of the part players can hit, blocks"),
                    option("attacks", 7, 3, 16, "Attacks before it falls"),
                    option("walk-speed", 0.17, 0.08, 0.3, "Blocks it walks per tick")));
}
