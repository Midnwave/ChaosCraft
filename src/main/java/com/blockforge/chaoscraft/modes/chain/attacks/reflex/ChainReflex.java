package com.blockforge.chaoscraft.modes.chain.attacks.reflex;

import com.blockforge.chaoscraft.api.rig.DodgeSpec;

import java.util.List;
import java.util.Set;

import static com.blockforge.chaoscraft.api.rig.DodgeSpec.Kind.ARENA;
import static com.blockforge.chaoscraft.api.rig.DodgeSpec.Kind.BLOCK;
import static com.blockforge.chaoscraft.api.rig.DodgeSpec.Move.*;
import static com.blockforge.chaoscraft.api.rig.DodgeSpec.of;
import static com.blockforge.chaoscraft.api.rig.DodgeSpec.option;
import static com.blockforge.chaoscraft.api.rig.DodgeSpec.toggle;

/** This mode's dodge set: attacks that are all about a quick, precise move. */
public final class ChainReflex {
    private ChainReflex() {}

    public static final List<DodgeSpec> LIST = List.of(
            of("hungry_legiron", "The Hungry Leg-Iron", BLOCK, 2, Set.of(JUMP), false,
                    "A toothed leg-iron scuttles under you. After its click the wait is never the same: jump when "
                            + "the jaws rear back.",
                    30, 80, 20, HungryLegIron::new,
                    option("snaps", 4, 2, 8, "How many bites"),
                    option("jaw-radius", 1.5, 1.2, 2.2, "How wide the jaws are")),
            of("rattling_chains", "The Rattlers", BLOCK, 3, Set.of(JUMP), false,
                    "Chains across the floor rattle. Jump only the ones that pull tight and glow; the ones that "
                            + "fall slack are bluffs.",
                    30, 90, 22, RattlingChains::new,
                    option("real", 4, 2, 8, "Chains that strike"),
                    option("bluffs", 3, 0, 8, "Chains that only rattle")),
            of("great_chain", "The Great Chain", BLOCK, 3, Set.of(REPOSITION, JUMP, SNEAK), false,
                    "Line up with the hole in each standing link and hop its bottom bar, then duck under the "
                            + "bars of the flat link.",
                    30, 110, 28, GreatChain::new,
                    option("links", 4, 2, 6, "Standing links"),
                    option("hole-width", 2.0, 1.7, 2.6, "How wide each hole is")),
            of("clapping_pillory", "The Clapping Pillory", BLOCK, 2, Set.of(SNEAK, REPOSITION), false,
                    "Duck as the two boards clap together, then stand and run out from under the crate that "
                            + "follows.",
                    30, 80, 20, ClappingPillory::new,
                    option("claps", 5, 3, 9, "How many claps"),
                    toggle("crates", true, "Drops a nail crate between claps")),
            of("warder_crossbows", "The Warders' Crossbows", BLOCK, 2, Set.of(SNEAK, REPOSITION), false,
                    "Purple aim line: duck. Orange aim line: step off it, it cannot be jumped or ducked.",
                    30, 80, 18, WarderCrossbows::new,
                    option("bolts", 8, 4, 14, "How many shots"),
                    option("draw-ticks", 18, 15, 30, "Aiming time before each shot")),
            of("tether_post", "The Tether Post", BLOCK, 2, Set.of(SNEAK, REPOSITION), false,
                    "A spiked ball winds in and out round a post. Keep off its path and duck the chain as it "
                            + "sweeps over.",
                    30, 90, 22, TetherPost::new,
                    option("windings", 2, 1, 4, "Times it winds in or out"),
                    option("ball-speed", 0.3, 0.22, 0.38, "Ball speed (blocks per tick)")),
            of("tripline_bolts", "Tripline Bolts", BLOCK, 3, Set.of(REPOSITION, JUMP), false,
                    "Step off each bolt's line. Its chain stays stretched at your ankles: hop it if you have to "
                            + "cross.",
                    30, 90, 22, TriplineBolts::new,
                    option("bolts", 6, 3, 10, "How many bolts"),
                    option("linger-ticks", 70, 40, 140, "How long each chain stays")),
            of("forge_tongs", "The Forge Tongs", BLOCK, 1, Set.of(REPOSITION), false,
                    "The tongs stop spinning and pinch along the glowing strip. Step out sideways.",
                    30, 70, 16, ForgeTongs::new,
                    option("pinches", 5, 3, 9, "How many pinches"),
                    option("pinch-ticks", 16, 14, 26, "Time from stopping to pinching")),
            of("ramming_bars", "The Ramming Bars", ARENA, 2, Set.of(REPOSITION), false,
                    "Rams fill one half of the passage on each drumbeat. The red lamp shows which; be on the "
                            + "other side.",
                    30, 80, 20, RammingBars::new,
                    option("beats", 10, 6, 18, "How many strikes"),
                    option("beat-ticks", 18, 16, 28, "Time between strikes at the start")),
            of("slamming_cage", "The Slamming Cage", BLOCK, 2, Set.of(REPOSITION), false,
                    "A cage drops over you. Get out through its door before it closes and the floor inside "
                            + "bursts.",
                    30, 100, 24, SlammingCage::new,
                    option("cages", 3, 1, 5, "How many cages"),
                    option("door-ticks", 36, 32, 60, "Time the door gives you")),
            of("collar_hoops", "Falling Collars", BLOCK, 2, Set.of(REPOSITION), false,
                    "Iron collars fall with their rims on you. Step just inside or outside each red ring.",
                    30, 60, 14, CollarHoops::new,
                    option("hoops", 10, 5, 18, "How many collars"),
                    option("fall-ticks", 20, 17, 34, "How long each one falls")),
            of("sleeping_warder", "The Sleeping Warder", ARENA, 2, Set.of(STAND_STILL, REPOSITION), false,
                    "Step out from under his falling keys while he sleeps. When his eyes open, do not move "
                            + "at all.",
                    30, 100, 24, SleepingWarder::new,
                    option("stirrings", 4, 2, 7, "Times he wakes"),
                    option("awake-ticks", 20, 14, 40, "How long he stays awake")),
            of("blind_mastiff", "The Blind Mastiff", BLOCK, 3, Set.of(STAND_STILL, REPOSITION), false,
                    "Ears up: stand stock still. Snarl and red line: get off the line before it charges.",
                    30, 110, 28, BlindMastiff::new,
                    option("lunges", 4, 2, 7, "How many charges"),
                    option("listen-ticks", 22, 16, 40, "How long it listens")),
            of("forced_march", "The Forced March", ARENA, 2, Set.of(KEEP_MOVING, SNEAK), false,
                    "Never stop walking, and duck each spiked bar as it swings over without halting.",
                    30, 70, 16, ForcedMarch::new,
                    option("bars", 5, 3, 9, "How many bars"),
                    option("bar-speed", 0.34, 0.25, 0.45, "How fast the bars swing across")),
            of("breaking_bridge", "The Breaking Bridge", ARENA, 2, Set.of(KEEP_MOVING, JUMP), false,
                    "Run ahead of the falling planks and jump the holes, then come back when it breaks from "
                            + "the other end.",
                    30, 90, 22, BreakingBridge::new,
                    option("crossings", 2, 1, 3, "Times you cross"),
                    option("gaps", 2, 1, 3, "Holes in each crossing")),
            of("iron_masks", "The Two Masks", ARENA, 3, Set.of(LOOK_AWAY, WATCH, REPOSITION), false,
                    "Red mask lit: turn your back on it. Gold mask lit: look at it. Step out from under the "
                            + "coals between.",
                    30, 90, 20, IronMasks::new,
                    option("calls", 6, 3, 10, "How many calls"),
                    option("open-ticks", 24, 16, 40, "How long each gaze lasts")),
            of("flash_keg", "The Flash Keg", BLOCK, 2, Set.of(REPOSITION, LOOK_AWAY), false,
                    "Get clear of the keg, and face away from it at the moment it blows.",
                    30, 100, 24, FlashKeg::new,
                    option("kegs", 4, 2, 7, "How many kegs"),
                    option("fuse-ticks", 30, 26, 50, "Fuse length")),
            of("patient_gibbet", "The Patient Gibbet", BLOCK, 2, Set.of(REPOSITION), false,
                    "The cage follows you until its third clank, then falls where you are heading. Change "
                            + "course on the third.",
                    30, 100, 24, PatientGibbet::new,
                    option("drops", 4, 2, 7, "How many drops"),
                    option("fall-ticks", 18, 17, 30, "Time from the third clank to landing")),
            of("bouncing_ball", "The Bouncing Ball and Chain", BLOCK, 2, Set.of(REPOSITION), false,
                    "Each bounce lands where you are. Get out from under it, running beneath it when the wall "
                            + "is behind you.",
                    30, 90, 22, BouncingBall::new,
                    option("bounces", 7, 4, 12, "How many bounces"),
                    option("arc-ticks", 20, 19, 34, "How long each bounce takes")),
            of("runaway_winch", "The Runaway Winch", BLOCK, 3, Set.of(REPOSITION), false,
                    "The drum steers after you until it shrieks and locks its course. Step aside then, not "
                            + "before.",
                    30, 110, 28, RunawayWinch::new,
                    option("passes", 4, 2, 7, "How many charges"),
                    option("roll-speed", 0.4, 0.3, 0.55, "Rolling speed (blocks per tick)"),
                    option("steering", 0.035, 0.02, 0.05, "How sharply it can turn")),
            of("mind_the_bar", "Mind the Bar", ARENA, 2, Set.of(REPOSITION, JUMP), false,
                    "Leave the half with the lit lamps before it spikes, jumping the ankle bar on the way.",
                    30, 90, 20, MindTheBar::new,
                    option("swaps", 5, 3, 8, "How many swaps"),
                    option("grace", 26, 24, 44, "Time from lamp to spikes")),
            of("short_leash", "The Short Leash", BLOCK, 3, Set.of(KEEP_MOVING, JUMP), false,
                    "Stay inside the iron ring and off the ball as they wander, and jump the rings it stamps out.",
                    30, 70, 16, ShortLeash::new,
                    option("active-ticks", 220, 140, 360, "How long you are leashed"),
                    option("leash", 2.8, 2.4, 3.6, "Leash length")),
            of("hammer_echo", "Hammer and Echo", BLOCK, 2, Set.of(REPOSITION), false,
                    "Run out from under the hammer, then straight back into its crater before the ring goes by.",
                    30, 90, 22, HammerEcho::new,
                    option("blows", 5, 3, 8, "How many blows"),
                    option("echo-ticks", 22, 17, 36, "Time from the blow to its ring")),
            of("lights_out", "Lights Out", ARENA, 1, Set.of(REPOSITION), false,
                    "Run into the cell with the green lamp before the yard spikes. Watch for a late change.",
                    30, 100, 24, LightsOut::new,
                    option("rounds", 3, 2, 5, "How many calls"),
                    option("open-ticks", 40, 36, 60, "Time to get in")),
            of("great_bell", "The Cracked Great Bell", ARENA, 2, Set.of(COVER), false,
                    "Put a pillar between you and the bell before it tolls. The pillar you used cracks, so "
                            + "move on to another.",
                    30, 100, 24, GreatBell::new,
                    option("tolls", 4, 2, 7, "How many tolls"),
                    option("toll-ticks", 46, 40, 70, "Time between tolls")),
            of("dragged_anchor", "The Dragged Anchor", BLOCK, 2, Set.of(REPOSITION, JUMP), false,
                    "Run clear of the anchor's furrow, then jump its chain as it whips round after you.",
                    30, 90, 22, DraggedAnchor::new,
                    option("drags", 3, 1, 5, "How many drags"),
                    option("width", 3.4, 2.6, 4.6, "How broad the anchor is")),
            of("iron_turnstile", "The Turnstile", ARENA, 2, Set.of(KEEP_MOVING, REPOSITION), false,
                    "Walk round inside your quarter of the turnstile, turn when it does, and dodge the coals.",
                    30, 80, 18, IronTurnstile::new,
                    option("arms", 3, 2, 4, "How many arms"),
                    option("spin-ticks", 240, 160, 400, "How long it turns"),
                    option("coal-ticks", 40, 30, 80, "Time between coals")),
            of("lying_doors", "The Lying Doors", BLOCK, 2, Set.of(REPOSITION), false,
                    "Get through a gate in each moving wall of bars. One slams at the last moment, so take the "
                            + "other.",
                    30, 80, 20, LyingDoors::new,
                    option("walls", 4, 2, 7, "How many walls"),
                    option("wall-speed", 0.3, 0.22, 0.36, "Wall speed (blocks per tick)")),
            of("gaolers_coin", "The Gaoler's Coin", BLOCK, 2, Set.of(REPOSITION), false,
                    "Gold key up: stand on the coin. Skull up: get far from it. Sometimes it turns over after "
                            + "landing.",
                    30, 100, 24, GaolersCoin::new,
                    option("tosses", 4, 2, 7, "How many tosses"),
                    option("read-ticks", 24, 22, 36, "Time to act on the face")),
            of("iron_serpents", "The Iron Serpents", ARENA, 2, Set.of(KEEP_MOVING, REPOSITION), false,
                    "Weave along the lane between the two chain serpents as it bends.",
                    30, 80, 18, IronSerpents::new,
                    option("passes", 2, 1, 3, "Times they go by"),
                    option("slither", 0.2, 0.16, 0.26, "Serpent speed (blocks per tick)")));
}
