package com.blockforge.chaoscraft.modes.chain.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.DodgeSpec;

import java.util.List;
import java.util.Set;

import static com.blockforge.chaoscraft.api.rig.DodgeSpec.Kind.ARENA;
import static com.blockforge.chaoscraft.api.rig.DodgeSpec.Move.*;
import static com.blockforge.chaoscraft.api.rig.DodgeSpec.option;

/** Environmental set pieces for everyone nearby. */
final class ChainArena {
    private ChainArena() {}

    static final List<DodgeSpec> LIST = List.of(
            DodgeSpec.of("lantern_light", "Lantern Light", ARENA, 2, Set.of(LOOK_AWAY, JUMP), false,
                    "Look away from a lantern when it flares, then jump the low wall of light it sends across the yard.",
                    36, 70, 22, LanternLight::new,
                    option("flares", 6, 3, 10, "Times a lantern flares"),
                    option("wave-speed", 0.38, 0.28, 0.45, "How fast the light rolls, blocks a tick")),
            DodgeSpec.of("wardens_memory", "The Warden's Memory", ARENA, 2, Set.of(REPOSITION), false,
                    "Remember which cells light up, then stand in them in the same order as the spikes come.",
                    32, 100, 22, WardensMemory::new,
                    option("steps", 3, 2, 5, "Cells to remember in the first round"),
                    option("rounds", 2, 1, 3, "Rounds, each one cell longer")),
            DodgeSpec.of("jailbreak", "Jailbreak", ARENA, 2, Set.of(STRIKE, KEEP_MOVING), false,
                    "Punch each gate's lever before the furnace wall reaches you, and time your way past the crossbows.",
                    32, 80, 20, Jailbreak::new,
                    option("pulls", 2, 1, 5, "Punches each lever needs"),
                    option("furnace-speed", 0.075, 0.04, 0.1, "How fast the furnace wall creeps, blocks a tick")),
            DodgeSpec.of("domino_doors", "Domino Doors", ARENA, 2, Set.of(REPOSITION, KEEP_MOVING), false,
                    "Lines of iron doors stand up and topple toward you. Step out of the line before it reaches you.",
                    34, 100, 20, DominoDoors::new,
                    option("doors", 28, 14, 40, "Doors in each line"),
                    option("steering", 0.55, 0.2, 0.7, "How sharply the lines bend toward you")),
            DodgeSpec.of("iron_chess", "Iron Chess", ARENA, 3, Set.of(REPOSITION), false,
                    "Giant chess pieces strike the square you stand on. Read which piece it is and get off its path.",
                    34, 120, 24, IronChess::new,
                    option("turns", 7, 3, 12, "Turns the pieces take"),
                    option("move-ticks", 30, 26, 50, "Time between a piece lifting and striking")),
            DodgeSpec.of("searchlights", "Searchlights", ARENA, 2, Set.of(REPOSITION, COVER), false,
                    "Stay out of the searchlights. The red one follows you, so keep moving or get behind a crate.",
                    36, 60, 20, Searchlights::new,
                    option("hunter-speed", 0.12, 0.08, 0.18, "How fast the red light follows, blocks a tick"),
                    option("active-ticks", 260, 120, 600, "How long the lights search")),
            DodgeSpec.of("slag_ferry", "Slag Ferry", ARENA, 3, Set.of(KEEP_MOVING, JUMP), false,
                    "Ride the swaying rafts, jump the gaps as they pass under you and leave any raft that blinks.",
                    36, 50, 18, SlagFerry::new,
                    option("active-ticks", 300, 160, 600, "How long the floor is flooded"),
                    option("sink-ticks", 100, 90, 200, "Time between one raft sinking and the next")),
            DodgeSpec.of("bellows_gale", "Bellows Gale", ARENA, 2, Set.of(KEEP_MOVING, REPOSITION), false,
                    "Walk into the wind to stay off the spiked wall, and step off the coals that glow under you.",
                    32, 80, 20, BellowsGale::new,
                    option("gusts", 4, 2, 8, "Times the bellows blow"),
                    option("wind", 0.14, 0.08, 0.15, "Strength of the blast, blocks a tick")),
            DodgeSpec.of("powder_trail", "Powder Trail", ARENA, 2, Set.of(REPOSITION), false,
                    "Powder kegs blow in the order the spark reaches them. Follow the fuse and stay clear of it.",
                    34, 120, 24, PowderTrail::new,
                    option("spark-ticks", 11, 9, 20, "Time the spark takes between kegs"),
                    option("blast-radius", 3.0, 2.6, 3.3, "Size of each keg's blast")),
            DodgeSpec.of("shell_game", "The Gaoler's Shell Game", ARENA, 2, Set.of(REPOSITION), false,
                    "Follow the cage holding the golden key and stand by it when the floor burns.",
                    32, 120, 26, ShellGame::new,
                    option("cages", 4, 3, 5, "Cages in the game"),
                    option("rounds", 3, 1, 4, "Rounds played, each with one more swap")),
            DodgeSpec.of("whetstones", "Whetstones", ARENA, 2, Set.of(JUMP, REPOSITION), false,
                    "Jump the low whetstones as they skid about, and get out of the big millstone's way.",
                    32, 70, 18, Whetstones::new,
                    option("wheels", 5, 2, 8, "Small whetstones let loose"),
                    option("millstone-speed", 0.17, 0.1, 0.2, "How fast the millstone rolls, blocks a tick")),
            DodgeSpec.of("restless_gallows", "Restless Gallows", ARENA, 3, Set.of(KEEP_MOVING, STAND_STILL, SNEAK),
                    false, "Green: keep moving and sneak under the cages. Red: do not move at all.",
                    36, 80, 20, RestlessGallows::new,
                    option("calls", 4, 2, 7, "Times the bell calls move then freeze"),
                    option("cage-speed", 0.055, 0.02, 0.07, "How fast the cages swing")),
            DodgeSpec.of("anvil_chorus", "Anvil Chorus", ARENA, 1, Set.of(AREA), false,
                    "Anvils fall to a beat. Step out of each shadow before it lands.",
                    32, 90, 20, AnvilChorus::new,
                    option("beats", 12, 6, 24, "Beats of the tune"),
                    option("anvil-radius", 1.6, 1.2, 2.0, "Size of each anvil's shadow")),
            DodgeSpec.of("cart_shadow", "Shadow of the Ore Cart", ARENA, 2, Set.of(COVER, KEEP_MOVING), false,
                    "Walk along in the shadow of the ore cart while the furnace breathes, then move to the next cart.",
                    40, 60, 18, CartShadow::new,
                    option("breaths", 3, 2, 6, "Times the furnace breathes"),
                    option("cart-speed", 0.1, 0.07, 0.11, "How fast the carts roll, blocks a tick")),
            DodgeSpec.of("winch_watch", "Winch Watch", ARENA, 3, Set.of(TEAM, REPOSITION, JUMP), false,
                    "Stand on the winch plates to stop the spiked ceiling, then get off them and jump the chain.",
                    34, 140, 35, WinchWatch::new,
                    option("drops", 5, 2, 8, "Times the ceiling comes down"),
                    option("drop-ticks", 50, 40, 80, "Time the ceiling takes to come down"),
                    option("chain-speed", 0.45, 0.3, 0.55, "How fast the low chain crosses, blocks a tick")));
}
