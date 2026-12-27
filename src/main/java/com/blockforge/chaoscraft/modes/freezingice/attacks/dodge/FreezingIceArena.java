package com.blockforge.chaoscraft.modes.freezingice.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.DodgeSpec;

import java.util.List;
import java.util.Set;

import static com.blockforge.chaoscraft.api.rig.DodgeSpec.Kind.ARENA;
import static com.blockforge.chaoscraft.api.rig.DodgeSpec.Move.*;
import static com.blockforge.chaoscraft.api.rig.DodgeSpec.option;

/** Environmental set pieces for everyone nearby. */
final class FreezingIceArena {
    private FreezingIceArena() {}

    static final List<DodgeSpec> LIST = List.of(
            DodgeSpec.of("avalanche", "Avalanche", ARENA, 2, Set.of(COVER, REPOSITION), false,
                    "Snow pours in from a new side each time. Get into the lee of a boulder before it arrives.",
                    40, 110, 24, Avalanche::new,
                    option("waves", 4, 2, 7, "Waves of snow")),
            DodgeSpec.of("floe_crossing", "Floe Crossing", ARENA, 2, Set.of(JUMP, KEEP_MOVING, REPOSITION), false,
                    "Ride the drifting floes over black water, and leap off any that crack.",
                    40, 60, 16, FloeCrossing::new,
                    option("active-ticks", 340, 200, 600, "Ticks the water stays"),
                    option("sunk-ticks", 90, 50, 150, "Ticks a floe stays under"),
                    option("sink-gap", 36, 26, 70, "Ticks between floes cracking")),
            DodgeSpec.of("leaping_pike", "Leaping Pike", ARENA, 2, Set.of(REPOSITION, JUMP), false,
                    "Bubbles mark where it bursts out and crashes in: clear both holes and hop the wave.",
                    30, 110, 26, LeapingPike::new,
                    option("leaps", 6, 3, 10, "Leaps")),
            DodgeSpec.of("calving_glacier", "Calving Glacier", ARENA, 2, Set.of(REPOSITION, JUMP, WATCH), false,
                    "Cracked pillars fall forward: stand between them, then jump the wave they throw.",
                    30, 130, 30, CalvingGlacier::new,
                    option("calvings", 4, 2, 7, "Times the glacier calves"),
                    option("pillars", 3, 2, 4, "Pillars falling at once")),
            DodgeSpec.of("polar_vortex", "Polar Vortex", ARENA, 3, Set.of(JUMP, SNEAK, KEEP_MOVING), false,
                    "Fight the pull of the pit, jump the low ice and duck under the high ice.",
                    30, 70, 20, PolarVortex::new,
                    option("orbits", 3, 2, 4, "Rings of ice"),
                    option("active-ticks", 280, 160, 480, "Ticks it spins")),
            DodgeSpec.of("snowman_siege", "Snowman Siege", ARENA, 2, Set.of(STRIKE, REPOSITION), false,
                    "Knock the heads off the snowmen, and step out of each cannonball's shadow.",
                    30, 70, 18, SnowmanSiege::new,
                    option("snowmen", 4, 2, 6, "Snowmen"),
                    option("throw-gap", 42, 26, 80, "Ticks between throws"),
                    option("active-ticks", 420, 240, 700, "Longest it lasts")),
            DodgeSpec.of("frost_gifts", "Cursed Presents", ARENA, 2, Set.of(REPOSITION, WATCH), false,
                    "Each present bursts along its ribbon, + or X. Stand where no ribbon points.",
                    30, 90, 22, FrostGifts::new,
                    option("rounds", 4, 2, 6, "Deliveries"),
                    option("gifts", 3, 2, 6, "Presents at first")),
            DodgeSpec.of("last_embers", "Last Embers", ARENA, 3, Set.of(STRIKE, REPOSITION, KEEP_MOVING), false,
                    "Punch a brazier alight and stand by it before each cold snap, dodging icicles on the way.",
                    30, 120, 30, LastEmbers::new,
                    option("snaps", 3, 2, 6, "Cold snaps"),
                    option("snap-gap", 100, 80, 180, "Ticks between snaps")),
            DodgeSpec.of("icebreaker", "Ghost Icebreaker", ARENA, 2, Set.of(REPOSITION, JUMP), false,
                    "Get out of the ship's course, weave past the flung ice and hop the wake.",
                    30, 130, 30, Icebreaker::new,
                    option("passes", 4, 2, 7, "Times the ship passes")),
            DodgeSpec.of("snow_owl", "Snow Owl", ARENA, 2, Set.of(WATCH, REPOSITION), false,
                    "Never take your eyes off the owl while you step between its feathers.",
                    30, 70, 18, SnowOwl::new,
                    option("perches", 4, 2, 7, "Perches it hunts from")),
            DodgeSpec.of("curling_collisions", "Curling Collisions", ARENA, 2, Set.of(REPOSITION, WATCH), false,
                    "Sidestep the sliding stones, and watch where a struck stone goes next.",
                    30, 80, 20, CurlingCollisions::new,
                    option("stones", 10, 6, 16, "Stones thrown")),
            DodgeSpec.of("colossus_hands", "Hands of the Colossus", ARENA, 2, Set.of(REPOSITION, JUMP), false,
                    "Get out from under the slams, jump the sweeps and leave the strip before it claps.",
                    30, 140, 32, ColossusHands::new,
                    option("blows", 6, 3, 10, "Blows")),
            DodgeSpec.of("frozen_carousel", "Frozen Carousel", ARENA, 3, Set.of(SNEAK, JUMP, REPOSITION), false,
                    "Duck under the high reindeer, keep clear of the low ones and jump the floor bar.",
                    30, 70, 18, FrozenCarousel::new,
                    option("active-ticks", 320, 200, 560, "Ticks it turns"),
                    option("reverse-ticks", 120, 80, 220, "Ticks between reversing")),
            DodgeSpec.of("yeti_stride", "Invisible Stride", ARENA, 2, Set.of(REPOSITION, JUMP), false,
                    "Step out from under each giant footfall, then jump the ring of snow it throws out.",
                    30, 120, 30, YetiStride::new,
                    option("steps", 10, 5, 16, "Footfalls")),
            DodgeSpec.of("warning_bells", "Warning Bells", ARENA, 2, Set.of(TEAM, STRIKE, JUMP), false,
                    "Ring both bells together before the storm breaks, hopping the gusts.",
                    30, 130, 30, WarningBells::new,
                    option("storms", 2, 1, 4, "Storms"),
                    option("storm-gap", 170, 130, 260, "Ticks between storms"),
                    option("hum-ticks", 90, 60, 160, "Ticks a bell hums")));
}
