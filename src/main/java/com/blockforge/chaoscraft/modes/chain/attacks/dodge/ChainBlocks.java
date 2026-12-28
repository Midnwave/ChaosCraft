package com.blockforge.chaoscraft.modes.chain.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.DodgeSpec;

import java.util.List;
import java.util.Set;

import static com.blockforge.chaoscraft.api.rig.DodgeSpec.Kind.BLOCK;
import static com.blockforge.chaoscraft.api.rig.DodgeSpec.Move.*;
import static com.blockforge.chaoscraft.api.rig.DodgeSpec.option;
import static com.blockforge.chaoscraft.api.rig.DodgeSpec.toggle;

/** Block display attacks: structures aimed at a player. */
final class ChainBlocks {
    private ChainBlocks() {}

    static final List<DodgeSpec> LIST = List.of(
            DodgeSpec.of("orbit_cage", "Orbit Cage", BLOCK, 2, Set.of(KEEP_MOVING, JUMP), false,
                    "A cage drops over you and swings round its post. Walk with it, stay off the bars and hop the flail.",
                    32, 70, 20, OrbitCage::new,
                    option("cage-radius", 3.1, 2.8, 4.2, "Size of the cage"),
                    option("orbit-speed", 0.11, 0.07, 0.13, "How fast the cage travels, blocks a tick"),
                    option("flail-speed", 0.085, 0.075, 0.1, "How fast the flail sweeps, radians a tick"),
                    option("return-laps", 0.5, 0, 1.5, "Turns it makes back the other way")),
            DodgeSpec.of("scales_of_judgement", "Scales of Judgement", BLOCK, 2, Set.of(REPOSITION), false,
                    "Count the weights and stand under the lighter pan. Gold weighs nothing, black weighs double.",
                    34, 110, 28, ScalesOfJudgement::new,
                    option("rounds", 3, 2, 5, "Times the scales are loaded"),
                    option("drop-ticks", 8, 6, 14, "Time between one weight and the next")),
            DodgeSpec.of("branding_irons", "Branding Irons", BLOCK, 2, Set.of(REPOSITION), false,
                    "Huge brands stamp the floor. Read the shape overhead and stand in one of its holes.",
                    32, 90, 24, BrandingIrons::new,
                    option("stamps", 4, 3, 8, "Number of brands"),
                    option("hot-ticks", 5, 3, 20, "How long a brand stays on the floor")),
            DodgeSpec.of("smiths_due", "The Smith's Due", BLOCK, 3, Set.of(REPOSITION, JUMP), false,
                    "A forge hammer follows your head and leaves molten craters. Lead it round, and hop its shock rings.",
                    30, 140, 36, SmithsDue::new,
                    option("slams", 7, 3, 8, "Number of blows"),
                    option("crater-radius", 1.5, 1.0, 1.8, "Size of the craters left behind"),
                    toggle("shock-rings", true, "Every other blow sends a ring to jump")),
            DodgeSpec.of("mirror_prisoner", "Mirror Prisoner", BLOCK, 3, Set.of(REPOSITION), false,
                    "Your reflection walks behind the mirror and its wounds are yours. Find ground safe for you both.",
                    34, 90, 24, MirrorPrisoner::new,
                    option("waves", 6, 2, 10, "Number of stake waves"),
                    option("stake-radius", 1.5, 1.1, 1.8, "Size of each stake circle")),
            DodgeSpec.of("tumbler_lock", "Tumbler Lock", BLOCK, 2, Set.of(STRIKE, REPOSITION), false,
                    "Punch each raised pin before it drops and step off the bolt's line. Miss one and the lock fires.",
                    34, 100, 28, TumblerLock::new,
                    option("punches", 2, 1, 4, "Punches to drive a pin home"),
                    option("pin-ticks", 56, 46, 90, "How long each pin stays up")),
            DodgeSpec.of("lowering_axe", "The Lowering Axe", BLOCK, 3, Set.of(SNEAK, JUMP, REPOSITION), false,
                    "A pendulum blade: sneak when it swings high, jump it low, step aside when it turns edge-on.",
                    34, 130, 32, LoweringAxe::new,
                    option("swings", 8, 3, 14, "Number of swings"),
                    option("swing-ticks", 36, 30, 60, "Time for one swing")),
            DodgeSpec.of("penal_treadwheel", "Penal Treadwheel", BLOCK, 2, Set.of(KEEP_MOVING, JUMP), false,
                    "Run against the belt, hop the rungs and keep out from under the dead weights.",
                    32, 70, 22, PenalTreadwheel::new,
                    option("active-ticks", 220, 100, 400, "How long the belt runs"),
                    option("belt-speed", 0.1, 0.06, 0.13, "How hard it drags, blocks a tick")),
            DodgeSpec.of("crush_chamber", "Crush Chamber", BLOCK, 3, Set.of(SNEAK, REPOSITION), false,
                    "Sneak under the spiked ceiling and creep out from beneath any block that starts to shake.",
                    34, 120, 30, CrushChamber::new,
                    option("slams", 4, 2, 8, "Times blocks fall"),
                    option("extra-blocks", 3, 1, 5, "Blocks that fall besides yours")),
            DodgeSpec.of("figure_eight_flail", "Figure-Eight Flail", BLOCK, 2, Set.of(JUMP, REPOSITION), false,
                    "Balls fly a turning figure of eight. Ride its eyes and hop the chains as they drag past.",
                    32, 80, 20, FigureEightFlail::new,
                    option("loop-ticks", 120, 90, 200, "Time for one loop of the eight"),
                    option("turn-speed", 0.009, 0.008, 0.011, "How fast the eight turns"),
                    option("active-ticks", 280, 280, 600, "How long it whirls")),
            DodgeSpec.of("chain_shot", "Chain Shot", BLOCK, 2, Set.of(JUMP, SNEAK, REPOSITION), false,
                    "Cannons fire whirling chain shot. Avoid the balls; jump the low chain, sneak under the high one.",
                    32, 70, 20, ChainShot::new,
                    option("shots", 8, 3, 14, "Number of shots"),
                    option("chain-length", 5.4, 3.5, 5.8, "Width of each shot")),
            DodgeSpec.of("lodestone_heart", "Lodestone Heart", BLOCK, 2, Set.of(KEEP_MOVING, JUMP), false,
                    "A magnet drags you in, then throws you out, both into spikes. Lean against it and hop its arm.",
                    34, 80, 22, LodestoneHeart::new,
                    option("swaps", 5, 2, 8, "Pull and push turns"),
                    option("pull", 0.11, 0.06, 0.14, "Strength of the drag, blocks a tick")),
            DodgeSpec.of("slag_mortar", "Slag Ladle", BLOCK, 1, Set.of(AREA), false,
                    "Gobs of slag burst where their shadows lie. Get out of the circles.",
                    30, 60, 18, SlagMortar::new,
                    option("volleys", 5, 2, 10, "Number of volleys"),
                    option("gobs", 4, 1, 7, "Gobs in each volley")),
            DodgeSpec.of("flung_shackles", "Flung Shackles", BLOCK, 2, Set.of(JUMP, SNEAK), false,
                    "A giant manacle is flung down the passage and yanked back. Jump orange, sneak under purple.",
                    34, 70, 20, FlungShackles::new,
                    option("throws", 6, 2, 12, "Number of throws"),
                    option("flight-speed", 0.5, 0.45, 0.6, "How fast the manacle flies, blocks a tick")),
            DodgeSpec.of("turnkey_eye", "Turnkey's Eye", BLOCK, 3, Set.of(WATCH, REPOSITION), false,
                    "Keep looking at the eye while it is open, and step off the stakes without turning your back.",
                    34, 80, 22, TurnkeyEye::new,
                    option("blinks", 4, 2, 7, "Times the eye opens"),
                    option("open-ticks", 56, 40, 90, "How long the eye stays open")));
}
