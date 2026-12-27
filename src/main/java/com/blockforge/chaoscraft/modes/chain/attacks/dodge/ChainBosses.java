package com.blockforge.chaoscraft.modes.chain.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.DodgeSpec;

import java.util.List;
import java.util.Set;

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
                    option("rounds", 2, 1, 4, "Times it locks and can be opened"),
                    option("clots", 3, 1, 5, "Clots thrown each round"),
                    option("lock-seconds", 14, 10, 24, "Time to pick the lock; what is left over it stays open"),
                    option("health", 300, 20, 200000, "Boss health for one player, half hearts"),
                    option("hitbox", 3.5, 1, 12, "Height of the part players can hit, blocks")),
            DodgeSpec.of("bell_warden", "Bell Warden", MODEL, 3, Set.of(JUMP, SNEAK, STAND_STILL, REPOSITION), false,
                    "Low toll: jump. High toll: sneak, and the echo comes back the other way. Freeze while it "
                            + "hushes you, step between the quiet bands while it hums, dodge the falling chimes and jump "
                            + "the ripple of each golden one.",
                    30, 120, 28, BellWarden::new,
                    option("attacks", 6, 3, 12, "Number of attacks before it falls"),
                    option("tolls", 2, 1, 4, "Tolls in a row"),
                    option("chimes", 6, 3, 10, "Chimes it shakes loose"),
                    option("health", 800, 20, 200000, "Boss health for one player, half hearts"),
                    option("hitbox", 4, 1, 12, "Height of the part players can hit, blocks")));
}
