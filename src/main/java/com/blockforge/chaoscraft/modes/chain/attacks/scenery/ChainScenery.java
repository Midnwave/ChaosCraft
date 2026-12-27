package com.blockforge.chaoscraft.modes.chain.attacks.scenery;

import com.blockforge.chaoscraft.api.rig.DodgeSpec;

import java.util.List;
import java.util.Set;

import static com.blockforge.chaoscraft.api.rig.DodgeSpec.Kind.ARENA;
import static com.blockforge.chaoscraft.api.rig.DodgeSpec.Move.*;
import static com.blockforge.chaoscraft.api.rig.DodgeSpec.option;

/** This mode's environmental attacks: the arena turns against you. */
public final class ChainScenery {
    private ChainScenery() {}

    public static final List<DodgeSpec> LIST = List.of(
            DodgeSpec.of("furnace_gargoyles", "Furnace Gargoyles", ARENA, 2, Set.of(REFLECT, REPOSITION), false,
                    "Gargoyle furnaces spit fire charges. Stand where one is coming down and punch it back, and "
                            + "step off the lines of fire.",
                    40, 90, 22, FurnaceGargoyles::new,
                    option("furnaces", 3, 1, 4, "Furnaces to break"),
                    option("flight-ticks", 52, 40, 70, "Time a fire charge takes to arrive"),
                    option("scorch-ticks", 70, 45, 140, "Time between lines of fire")),
            DodgeSpec.of("quench_the_forge", "Quench the Forge", ARENA, 2, Set.of(CARRY, REPOSITION), false,
                    "Carry water buckets to the overheating forge, keeping clear of its embers and molten seams.",
                    40, 100, 25, ForgeQuench::new,
                    option("buckets", 3, 2, 4, "Buckets it takes"),
                    option("ember-ticks", 34, 24, 80, "Time between embers aimed at you")),
            DodgeSpec.of("lockdown_bells", "Lockdown Bells", ARENA, 3, Set.of(ORDER, REPOSITION), false,
                    "Watch the order the bells toll, then ring them back in that order between the falling gates.",
                    40, 100, 25, LockdownBells::new,
                    option("bells", 4, 3, 6, "Bells in the peal"),
                    option("gate-ticks", 46, 34, 100, "Time between gates")),
            DodgeSpec.of("iron_downpour", "Iron Downpour", ARENA, 2, Set.of(HUDDLE, TEAM, REPOSITION), false,
                    "Iron pours on the whole yard. Everyone get under the great cauldron each time it moves.",
                    40, 80, 20, IronDownpour::new,
                    option("downpours", 5, 2, 8, "Number of downpours"),
                    option("gap-ticks", 72, 60, 110, "Time between downpours"),
                    option("shelter", 2.7, 2.2, 3.6, "Size of the shelter at first")),
            DodgeSpec.of("collar_storm", "Collar Storm", ARENA, 2, Set.of(SCATTER, TEAM, JUMP, REPOSITION), false,
                    "Lightning strikes where your collar marked you: spread out and move off. Hop the live chain.",
                    40, 80, 20, CollarStorm::new,
                    option("bolts", 7, 3, 12, "Times the collars are marked"),
                    option("mark-radius", 2.2, 1.6, 2.8, "Size of each mark"),
                    option("wire-speed", 0.045, 0.038, 0.055, "How fast the live chain sweeps, radians a tick")),
            DodgeSpec.of("burning_glass", "The Burning Glass", ARENA, 2, Set.of(LURE, KEEP_MOVING), false,
                    "A lens burns a spot that creeps after you. Lead it over every chain anchor to melt it.",
                    40, 90, 22, BurningGlass::new,
                    option("anchors", 3, 2, 4, "Anchors to melt"),
                    option("spot-speed", 0.11, 0.08, 0.13, "How fast the spot follows you, blocks a tick"),
                    option("shard-ticks", 60, 40, 140, "Time between falling shards")),
            DodgeSpec.of("drowned_lanterns", "Drowned Lanterns", ARENA, 2, Set.of(UNMASK, REPOSITION), false,
                    "Strike the one lantern that circles the wrong way. Step out of the chains that lash from the fog.",
                    40, 90, 22, DrownedLanterns::new,
                    option("lanterns", 5, 3, 6, "Lanterns in the fog"),
                    option("rounds", 2, 1, 3, "Times the soul moves on"),
                    option("lash-ticks", 42, 34, 90, "Time between chain lashes")),
            DodgeSpec.of("jailers_keyring", "The Jailer's Keyring", ARENA, 2, Set.of(GATHER, JUMP, REPOSITION), false,
                    "Catch every skating key while the wind shoves you. Hop the sweeping chains and dodge the anvils.",
                    40, 90, 22, Keyring::new,
                    option("keys", 5, 3, 7, "Keys to catch"),
                    option("chain-speed", 0.042, 0.035, 0.05, "How fast the chains sweep, radians a tick"),
                    option("gust-ticks", 90, 60, 160, "Time between gusts")),
            DodgeSpec.of("crucible_pour", "Crucible Pour", ARENA, 3, Set.of(REPOSITION, JUMP), false,
                    "Crucibles lay crossing streams of molten metal through you. Get out of them, and jump the splash.",
                    40, 90, 22, CruciblePour::new,
                    option("pours", 7, 3, 10, "Number of pours"),
                    option("gap-ticks", 46, 40, 80, "Time between pours"),
                    option("hot-ticks", 40, 20, 60, "How long a stream stays hot")));
}
