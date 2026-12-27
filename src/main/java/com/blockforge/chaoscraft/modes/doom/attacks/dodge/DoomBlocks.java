package com.blockforge.chaoscraft.modes.doom.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.DodgeSpec;

import java.util.List;
import java.util.Set;

import static com.blockforge.chaoscraft.api.rig.DodgeSpec.Kind.BLOCK;
import static com.blockforge.chaoscraft.api.rig.DodgeSpec.Move.*;
import static com.blockforge.chaoscraft.api.rig.DodgeSpec.option;

/** Doom's block attacks: each is aimed at one player. */
final class DoomBlocks {
    private DoomBlocks() {}

    static final List<DodgeSpec> LIST = List.of(
            DodgeSpec.of("toppling_spire", "Toppling Spire", BLOCK, 2, Set.of(REPOSITION, JUMP), false,
                    "Step out from under the falling tower, then jump its two halves as they roll apart.",
                    30, 120, 32, TopplingSpire::new,
                    option("spires", 3, 1, 4, "Towers that fall"),
                    option("fall-width", 3, 2.6, 4, "Width of the crushed strip"),
                    option("drum-speed", 0.32, 0.25, 0.42, "Speed of the rolling halves")),
            DodgeSpec.of("doomsmith_anvil", "Doomsmith's Anvil", BLOCK, 2, Set.of(REPOSITION), false,
                    "Get off the hammer's target and out of the gaps between the cracks it splits open.",
                    30, 130, 34, DoomsmithAnvil::new,
                    option("strikes", 4, 2, 7, "Hammer blows"),
                    option("spokes", 8, 5, 9, "Cracks per blow"),
                    option("radius", 2.6, 2, 3.2, "Crush radius")),
            DodgeSpec.of("blast_doors", "Blast Doors", BLOCK, 3, Set.of(STRIKE, COVER), false,
                    "Punch the lever facing the warhead and get behind that door before the flash.",
                    40, 130, 36, BlastDoors::new,
                    option("rounds", 3, 2, 5, "Warheads"),
                    option("missile-ticks", 50, 36, 90, "Flight time"),
                    option("door-width", 3.2, 2.4, 4.5, "Door width")),
            DodgeSpec.of("return_to_sender", "Return to Sender", BLOCK, 2, Set.of(STRIKE), false,
                    "Punch each flaming boulder back before it lands on you.",
                    30, 100, 26, ReturnToSender::new,
                    option("boulders", 6, 3, 10, "Boulders thrown"),
                    option("hits-to-break", 4, 1, 8, "Returns that break the catapult")),
            DodgeSpec.of("short_fuses", "Short Fuses", BLOCK, 3, Set.of(STRIKE, REPOSITION), false,
                    "Punch the bombs in the order their lamps count, then clear the blast of what is left.",
                    40, 110, 28, ShortFuses::new,
                    option("waves", 3, 2, 5, "Waves of bombs"),
                    option("bombs", 3, 2, 3, "Bombs per wave")),
            DodgeSpec.of("ash_phoenix", "Ash Phoenix", BLOCK, 2, Set.of(SNEAK, REPOSITION), false,
                    "Leave the line of the bird's body and duck under its burning wing.",
                    30, 80, 22, AshPhoenix::new,
                    option("passes", 4, 2, 7, "Dives"),
                    option("wingspan", 4.4, 3.2, 5.4, "Reach of each burning wing")),
            DodgeSpec.of("tripline_ballista", "Tripline Ballista", BLOCK, 2, Set.of(REPOSITION, JUMP), false,
                    "Get clear of the harpoon, then jump the chain as it drags across and back.",
                    30, 80, 20, TriplineBallista::new,
                    option("shots", 3, 2, 6, "Harpoons"),
                    option("swing", 0.8, 0.7, 1.1, "How far the chain swings")),
            DodgeSpec.of("burning_zeppelin", "Burning Zeppelin", BLOCK, 2, Set.of(KEEP_MOVING), false,
                    "Walk along under the falling airship and keep out from under the places where it drips fire.",
                    40, 55, 18, BurningZeppelin::new,
                    option("drift-speed", 0.1, 0.06, 0.16, "Drift speed"),
                    option("active-ticks", 240, 160, 400, "How long it burns")),
            DodgeSpec.of("cinder_cyclone", "Cinder Cyclone", BLOCK, 3, Set.of(KEEP_MOVING), false,
                    "Walk round with the gap between the cyclone's arms and fight its pull.",
                    36, 70, 20, CinderCyclone::new,
                    option("arms", 3, 2, 3, "Arms"),
                    option("active-ticks", 220, 120, 360, "How long it spins"),
                    option("pull", 0.35, 0.15, 0.4, "Strength of the yank")),
            DodgeSpec.of("slag_crucible", "Slag Crucible", BLOCK, 2, Set.of(REPOSITION), false,
                    "Get out of the line the crucible pours along, and do not box yourself in with old slag.",
                    30, 70, 20, SlagCrucible::new,
                    option("pours", 5, 3, 6, "Pours"),
                    option("burn-ticks", 72, 40, 72, "How long the slag stays hot")),
            DodgeSpec.of("behemoth_turret", "Behemoth Turret", BLOCK, 3, Set.of(KEEP_MOVING), false,
                    "Keep circling the flame gun, weave past the wrecks and keep running while it reloads.",
                    36, 80, 24, BehemothTurret::new,
                    option("turn-rate", 0.05, 0.03, 0.065, "How fast the gun turns"),
                    option("wrecks", 4, 2, 5, "Burning wrecks"),
                    option("active-ticks", 220, 140, 360, "How long it fires")),
            DodgeSpec.of("falling_star", "Falling Star", BLOCK, 2, Set.of(WATCH, REPOSITION), false,
                    "Look straight at the star when it flares, and step off the circles its sparks mark.",
                    30, 90, 22, FallingStar::new,
                    option("flares", 4, 2, 7, "Flares"),
                    option("flare-ticks", 16, 10, 30, "How long each flare lasts")),
            DodgeSpec.of("foundry_memory", "Foundry Memory", BLOCK, 3, Set.of(REPOSITION), false,
                    "Remember the colours the furnaces flash, then stand on each colour's pad in that order.",
                    40, 110, 28, FoundryMemory::new,
                    option("rounds", 2, 1, 3, "Rounds"),
                    option("sequence", 4, 3, 6, "Flashes in the first round")),
            DodgeSpec.of("bouncing_cinders", "Bouncing Cinders", BLOCK, 2, Set.of(REPOSITION), false,
                    "Stand between the spots where the skipping boulders come down.",
                    30, 90, 26, BouncingCinders::new,
                    option("waves", 3, 2, 4, "Rows of boulders"),
                    option("boulders-per-row", 5, 4, 7, "Boulders in a row")),
            DodgeSpec.of("hellfire_rack", "Hellfire Rack", BLOCK, 1, Set.of(AREA), false,
                    "Do not stand in the circles the rockets mark.",
                    30, 70, 22, HellfireRack::new,
                    option("volleys", 3, 1, 6, "Volleys"),
                    option("rockets", 6, 3, 9, "Rockets per volley"))
    );
}
