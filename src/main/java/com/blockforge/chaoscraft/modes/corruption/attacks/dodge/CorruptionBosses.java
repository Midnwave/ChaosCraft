package com.blockforge.chaoscraft.modes.corruption.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.DodgeScript;
import com.blockforge.chaoscraft.api.rig.DodgeSpec;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.function.Supplier;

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
                    option("walk-speed", 0.17, 0.08, 0.3, "Blocks it walks per tick")),
            strain("static_moth", "The Static Moth", Set.of(LURE, JUMP, SNEAK, LOOK_AWAY, REPOSITION),
                    StaticMoth::new, 850, 3,
                    "Duck its gust, jump the dust, step tile to tile, look away when its wings flare. Then stand on "
                            + "a bug zapper until it lights and step off so it flies in, twice.",
                    option("waves", 2, 2, 3, "Checker waves it shakes down")),
            strain("crt_hermit", "The Tube Hermit", Set.of(REFLECT, JUMP, SNEAK, REPOSITION),
                    CrtHermit::new, 900, 3,
                    "Leave its claw slam and hop the ripple, jump the low sweep and duck the backhand, pull away when "
                            + "it degausses and hop the ring. Then punch its green disks back, and leave the red.",
                    option("disks", 3, 2, 4, "Green disks to send back")),
            strain("surge_octopus", "The Surge Octopus", Set.of(STRIKE, JUMP, REPOSITION, KEEP_MOVING),
                    SurgeOctopus::new, 900, 3,
                    "Step off each arm's lane and leave the middle last, get out from under its crash and hop the "
                            + "ripples, keep moving in the ink. Then punch its plugs out and hop the surges.",
                    option("hits", 2, 1, 3, "Punches to pull one plug")),
            strain("decontaminator", "The Decontaminator", Set.of(HOLD, JUMP, REPOSITION),
                    Decontaminator::new, 950, 4.4,
                    "Hop the low spray, run through the gap in the foam wall, leave its slam and slip between the gas "
                            + "clouds. Then stay in the clean air bubble, out of the gas lanes, until it is charged.",
                    option("hold-seconds", 6, 4, 8, "Seconds in the bubble to charge the showers")),
            strain("blight_peacock", "The Blight Peacock", Set.of(GATHER, JUMP, SNEAK, REPOSITION),
                    BlightPeacock::new, 850, 4,
                    "Step off the line it pecks along, duck one wing and jump the other, hop the closing ring and "
                            + "leave the middle. Then stand under each falling seed before it takes root.",
                    option("seeds", 4, 3, 5, "Seeds to catch")),
            strain("rack_ox", "The Rack Ox", Set.of(CARRY, JUMP, REPOSITION),
                    RackOx::new, 950, 3.8,
                    "Step out of its crossed arcs, hop its stamp and get off the charge line, keep off the vented "
                            + "spots. Then carry coolant to its port and hop the heat that rolls off it.",
                    option("cans", 2, 1, 3, "Coolant cans to carry")),
            strain("switchboard", "The Switchboard", Set.of(ORDER, JUMP, REPOSITION),
                    Switchboard::new, 850, 4.4,
                    "Stand between its lines, then in the next gaps, hop its rings and leave the circle, go in then "
                            + "out when its cords lash. Then punch the floor jacks in the order its lamps flashed.",
                    option("rounds", 2, 1, 3, "Orders to repeat, each one longer")),
            strain("fork_daemon", "The Forked Daemon", Set.of(UNMASK, JUMP, REPOSITION, WATCH),
                    ForkDaemon::new, 850, 4.2,
                    "Stand between its three furrows, then cross into one for the next two. When it pours into the "
                            + "floor, get clear but keep your eyes on it and hop the ring, and dodge its forked blasts. "
                            + "Then look round its masks: the one that stops is real, punch it.",
                    option("masks", 5, 3, 6, "Masks it hides among"),
                    option("rounds", 2, 1, 3, "Times it must be found")));

    /** A creature with a job, set up the way they all are. */
    private static DodgeSpec strain(String id, String name, Set<DodgeSpec.Move> moves, Supplier<DodgeScript> script,
                                    int health, double hitbox, String howTo, DodgeSpec.Option... own) {
        List<DodgeSpec.Option> options = new ArrayList<>(List.of(
                option("attacks", 5, 3, 9, "Attacks before it falls"),
                option("health", health, 20, 200000, "Boss health for one player, half hearts"),
                option("hitbox", hitbox, 1, 12, "Height of the part players can hit, blocks")));
        Collections.addAll(options, own);
        return DodgeSpec.of(id, name, MODEL, 3, moves, false, howTo, 30, 110, 28, script,
                options.toArray(new DodgeSpec.Option[0]));
    }
}
