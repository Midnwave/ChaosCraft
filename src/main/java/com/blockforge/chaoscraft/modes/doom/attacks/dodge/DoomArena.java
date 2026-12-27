package com.blockforge.chaoscraft.modes.doom.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.DodgeSpec;

import java.util.List;
import java.util.Set;

import static com.blockforge.chaoscraft.api.rig.DodgeSpec.Kind.ARENA;
import static com.blockforge.chaoscraft.api.rig.DodgeSpec.Move.*;
import static com.blockforge.chaoscraft.api.rig.DodgeSpec.option;

/** Doom's environmental attacks: set pieces for everyone in the arena. */
final class DoomArena {
    private DoomArena() {}

    static final List<DodgeSpec> LIST = List.of(
            DodgeSpec.of("four_horsemen", "The Four Horsemen", ARENA, 3, Set.of(SNEAK, JUMP, REPOSITION), false,
                    "Duck War's blade, jump Famine's chain, clear Death's circle, then stand on a diagonal for the charge.",
                    30, 100, 28, FourHorsemen::new,
                    option("reap-radius", 4.2, 3.2, 5.2, "Size of Death's circle"),
                    option("rot-ticks", 44, 36, 80, "How long the rot lasts")),
            DodgeSpec.of("walking_mountain", "Walking Mountain", ARENA, 2, Set.of(JUMP, REPOSITION), false,
                    "Get out from under each giant foot and jump the shockwave it sends out.",
                    34, 130, 32, WalkingMountain::new,
                    option("steps", 6, 3, 9, "Footsteps"),
                    option("wave-speed", 0.4, 0.3, 0.5, "Speed of the shockwave")),
            DodgeSpec.of("carpet_bomber", "Carpet Bomber", ARENA, 2, Set.of(REPOSITION), false,
                    "Stand in the true gap of your row. The gap closest to you hides a slow dud.",
                    30, 110, 28, CarpetBomber::new,
                    option("passes", 3, 2, 4, "Bombing runs"),
                    option("gap-width", 2.8, 2.4, 3.6, "Width of the safe gap")),
            DodgeSpec.of("seven_trumpets", "Seven Trumpets", ARENA, 2, Set.of(WATCH, REPOSITION), false,
                    "Look at whichever trumpet sounds as its blast lands, and stay off the hail marks.",
                    26, 90, 24, SevenTrumpets::new,
                    option("blows", 7, 3, 7, "Trumpet blasts"),
                    option("hail-size", 1.8, 1.2, 2.4, "Size of each hail mark")),
            DodgeSpec.of("black_sun", "Black Sun", ARENA, 2, Set.of(LOOK_AWAY, REPOSITION), false,
                    "Look away when the sun's eye opens, then get off the line it burns through you.",
                    30, 90, 22, BlackSun::new,
                    option("flares", 5, 2, 8, "Times the eye opens"),
                    option("ray-width", 1.7, 1.2, 2.6, "Width of the burning line")),
            DodgeSpec.of("death_radar", "Death Radar", ARENA, 3, Set.of(STAND_STILL, REPOSITION), false,
                    "Freeze while the beam is on you, then leave that spot before the shell lands.",
                    30, 100, 24, DeathRadar::new,
                    option("active-ticks", 300, 200, 440, "How long it searches"),
                    option("blast-radius", 2.4, 1.8, 3.0, "Size of each shell blast")),
            DodgeSpec.of("ashfall", "Ashfall", ARENA, 2, Set.of(KEEP_MOVING, JUMP), false,
                    "Never stop moving, and jump each red-hot boulder that rolls at you.",
                    30, 60, 18, Ashfall::new,
                    option("boulders", 8, 4, 12, "Boulders"),
                    option("every", 30, 26, 50, "Ticks between boulders")),
            DodgeSpec.of("powder_keg_chain", "Powder Keg Chain", ARENA, 2, Set.of(STRIKE, REPOSITION), false,
                    "Punch a keg ahead of each burning fuse to break it before it reaches the great keg.",
                    36, 110, 26, PowderKegChain::new,
                    option("rounds", 2, 1, 3, "Rounds"),
                    option("fuse-ticks", 24, 18, 36, "Ticks from keg to keg")),
            DodgeSpec.of("ground_zero", "Ground Zero", ARENA, 3, Set.of(COVER, REPOSITION), false,
                    "Let the wreckage land, then get behind a slab on the side the warhead hangs over.",
                    40, 140, 34, GroundZero::new,
                    option("rounds", 3, 2, 4, "Warheads"),
                    option("wreck-width", 3.0, 2.2, 4, "Width of each wreck")),
            DodgeSpec.of("geyser_wall", "Geyser Wall", ARENA, 3, Set.of(REPOSITION), false,
                    "Stand on a live steam vent so it throws you over the wall of fire. The dark vent is dead.",
                    30, 100, 28, GeyserWall::new,
                    option("walls", 4, 2, 5, "Walls of fire"),
                    option("wall-speed", 0.45, 0.36, 0.5, "Speed of the walls")),
            DodgeSpec.of("storm_conductors", "Storm Conductors", ARENA, 2, Set.of(JUMP, SNEAK, REPOSITION), false,
                    "Jump the yellow arcs, sneak under the blue ones and get off the purple lines.",
                    30, 80, 22, StormConductors::new,
                    option("pulses", 7, 3, 10, "Discharges"),
                    option("arcs", 3, 2, 4, "Arcs each time")),
            DodgeSpec.of("maelstrom", "Magma Maelstrom", ARENA, 3, Set.of(KEEP_MOVING), false,
                    "Walk round with the gap between the spiral arms, sidestep the globs it spits, and watch for the swing back.",
                    36, 70, 20, Maelstrom::new,
                    option("arms", 2, 2, 3, "Spiral arms"),
                    option("reversals", 2, 0, 3, "Times it swings back"),
                    option("active-ticks", 280, 160, 420, "How long it churns")),
            DodgeSpec.of("event_horizon", "Event Horizon", ARENA, 2, Set.of(REPOSITION, JUMP, SNEAK), false,
                    "Run from the hole while it pulls, jump its low wave and sneak under the high one.",
                    36, 100, 26, EventHorizon::new,
                    option("breaths", 4, 2, 6, "Breaths"),
                    option("pull", 0.22, 0.1, 0.3, "Strength of the pull")),
            DodgeSpec.of("cinder_rain", "Cinder Rain", ARENA, 1, Set.of(AREA), false,
                    "Do not stand in the circles where the burning stones will land.",
                    30, 55, 20, CinderRain::new,
                    option("stones", 20, 8, 34, "Stones that fall"),
                    option("blast-radius", 2.1, 1.6, 2.8, "Size of each impact")),
            DodgeSpec.of("dead_mans_keys", "Dead Man's Keys", ARENA, 2, Set.of(TEAM, STRIKE, JUMP), false,
                    "Strike both launch keys close together to abort the missile, jumping the flame jets.",
                    30, 130, 28, DeadMansKeys::new,
                    option("rounds", 3, 1, 4, "Launches to abort"),
                    option("countdown-ticks", 140, 110, 240, "Countdown"),
                    option("key-window", 70, 45, 120, "Ticks allowed between the two keys"))
    );
}
