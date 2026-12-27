package com.blockforge.chaoscraft.modes.chain.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.DodgeScript;
import com.blockforge.chaoscraft.api.rig.DodgeSpec;

import java.util.List;
import java.util.Set;
import java.util.function.Supplier;

import static com.blockforge.chaoscraft.api.rig.DodgeSpec.Kind.MODEL;
import static com.blockforge.chaoscraft.api.rig.DodgeSpec.Move.*;
import static com.blockforge.chaoscraft.api.rig.DodgeSpec.option;

/** ModelEngine bosses that players can hit and kill. */
final class ChainBosses {
    private ChainBosses() {}

    static final List<DodgeSpec> LIST = List.of(
            DodgeSpec.of("iron_angler", "Iron Angler", MODEL, 3, Set.of(JUMP, SNEAK, LOOK_AWAY, REPOSITION), false,
                    "Thread its three hooks. Read the draped line: jump far out, sneak close in. Look away when the "
                            + "lure flares, and ride its net in one of the holes.",
                    30, 120, 28, IronAngler::new,
                    option("attacks", 6, 3, 12, "Number of attacks before it falls"),
                    option("hooks", 4, 1, 8, "Hooks that fall while its lure shines"),
                    option("net-gap", 2.4, 2.1, 3.2, "Size of the holes in its net"),
                    option("health", 700, 20, 200000, "Boss health for one player, half hearts"),
                    option("hitbox", 4, 1, 12, "Height of the part players can hit, blocks")),
            DodgeSpec.of("winch_golem", "Winch Golem", MODEL, 3, Set.of(JUMP, REPOSITION, KEEP_MOVING), false,
                    "Jump its chains as they snap shut and spin, clear the lane it drags itself down, and when it "
                            + "reels you in get far out, then back in close.",
                    30, 130, 28, WinchGolem::new,
                    option("attacks", 6, 3, 12, "Number of attacks before it falls"),
                    option("pull", 0.22, 0.1, 0.26, "How hard its reel drags you"),
                    option("health", 800, 20, 200000, "Boss health for one player, half hearts"),
                    option("hitbox", 4, 1, 12, "Height of the part players can hit, blocks")),
            DodgeSpec.of("padlock_heart", "Padlock Heart", MODEL, 3, Set.of(REPOSITION, KEEP_MOVING, JUMP, STRIKE),
                    false,
                    "Dodge its clots, step off the pools before each beat, stand in a notch when the dial clacks, "
                            + "then punch its keys in the order of the gems to crack it open.",
                    30, 120, 26, PadlockHeart::new,
                    option("rounds", 2, 1, 2, "Times it locks and can be opened"),
                    option("clots", 3, 1, 5, "Clots thrown each round"),
                    option("lock-seconds", 14, 10, 24, "Time to pick the lock; what is left over it stays open"),
                    option("health", 300, 20, 200000, "Boss health for one player, half hearts"),
                    option("hitbox", 3.5, 1, 12, "Height of the part players can hit, blocks")),
            DodgeSpec.of("bell_warden", "Bell Warden", MODEL, 3, Set.of(JUMP, SNEAK, STAND_STILL, REPOSITION), false,
                    "Low toll: jump. High toll: sneak, and the echo comes back the other way. Freeze while it "
                            + "hushes you, step between the quiet bands while it hums, dodge the falling chimes and jump "
                            + "the ripple of each golden one.",
                    30, 120, 28, BellWarden::new,
                    option("attacks", 6, 3, 9, "Number of attacks before it falls"),
                    option("tolls", 2, 1, 3, "Tolls in a row"),
                    option("chimes", 6, 3, 10, "Chimes it shakes loose"),
                    option("health", 800, 20, 200000, "Boss health for one player, half hearts"),
                    option("hitbox", 4, 1, 12, "Height of the part players can hit, blocks")),
            boss("pit_ram", "Ironhorn, the Siege Ram", Set.of(LURE, JUMP, REPOSITION), PitRam::new, 850, 3.5,
                    "Side-step its charge, stand off its horns, jump the ring it stamps. When it snorts and paws, "
                            + "get behind a pillar so it charges into it, twice, before it brings the yard down."),
            boss("crucible_smith", "The Crucible Smith", Set.of(REFLECT, JUMP, SNEAK), CrucibleSmith::new, 900, 4,
                    "Step off his hammer and jump its ring, sneak under his furnace breath, dodge the flung slag. "
                            + "When he stokes up, punch three slag balls back into him."),
            boss("hollow_magistrate", "The Hollow Magistrate", Set.of(UNMASK, JUMP, REPOSITION),
                    HollowMagistrate::new, 800, 4,
                    "Jump the gavel's rings, step between the lines of his verdict, leave the half of the court the "
                            + "sinking pan is on. When court sits, punch the witness who nods late."),
            boss("cell_widow", "Widow of the Cells", Set.of(STRIKE, JUMP, REPOSITION), CellWidow::new, 850, 3,
                    "Step back where she stabbed first, jump her turning webs, run from her leap. When she lays "
                            + "her eggs, smash all three sacs before they hatch."),
            boss("gibbet_crow", "The Gibbet Crow", Set.of(GATHER, SNEAK, REPOSITION), GibbetCrow::new, 800, 3.5,
                    "Leave its swoop's line, sneak under its gale, step back from its pecks. When it perches, "
                            + "snatch all five keys while dodging its feathers and jumping its rings."),
            boss("iron_matron", "The Iron Matron", Set.of(CARRY, JUMP, REPOSITION), IronMatron::new, 900, 4,
                    "Leave her lunge's path, jump her spinning chains, move into where the first spikes were. "
                            + "When she throws her doors wide, carry a wedge to each and jam them."),
            boss("chained_gargoyle", "The Chained Gargoyle", Set.of(HOLD, JUMP, SNEAK), ChainedGargoyle::new, 950, 3,
                    "Claws come from one side then the other, run from its leap, jump the low screech and sneak "
                            + "the high one. When it rages, hold the sun plate until the lamp turns it to stone."),
            boss("clockwork_headsman", "The Clockwork Headsman", Set.of(ORDER, JUMP, SNEAK),
                    ClockworkHeadsman::new, 950, 4.5,
                    "Step out of the split floor and back into it, jump the low reap, sneak the high one, mind the "
                            + "axe coming home. When he winds up, punch the gears in the order they lit."));

    /** A boss with a job, set up the way they all are. */
    private static DodgeSpec boss(String id, String name, Set<DodgeSpec.Move> moves,
                                  Supplier<DodgeScript> script, int health, double hitbox, String howTo) {
        return DodgeSpec.of(id, name, MODEL, 3, moves, false, howTo, 30, 120, 28, script,
                option("attacks", 6, 3, 9, "Number of attacks before it falls"),
                option("health", health, 20, 200000, "Boss health for one player, half hearts"),
                option("hitbox", hitbox, 1, 12, "Height of the part players can hit, blocks"));
    }
}
