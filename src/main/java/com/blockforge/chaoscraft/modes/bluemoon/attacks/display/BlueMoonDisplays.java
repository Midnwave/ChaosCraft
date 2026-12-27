package com.blockforge.chaoscraft.modes.bluemoon.attacks.display;

import com.blockforge.chaoscraft.api.rig.DodgeSpec;

import java.util.List;

import static com.blockforge.chaoscraft.api.rig.DodgeSpec.Kind.*;
import static com.blockforge.chaoscraft.api.rig.DodgeSpec.Move.*;
import static com.blockforge.chaoscraft.api.rig.DodgeSpec.option;
import static java.util.Set.of;

/** This mode's block display attacks: big structures that strike. */
public final class BlueMoonDisplays {
    private BlueMoonDisplays() {}

    public static final List<DodgeSpec> LIST = List.of(
            DodgeSpec.of("stargazer", "The Stargazer", BLOCK, 2, of(LURE, REPOSITION), false,
                    "Stand in front of a star mirror so the telescope's beam runs on into it, then step off the line.",
                    40, 100, 26, Stargazer::new,
                    option("cracks", 3, 2, 4, "Times its beam must be sent back"),
                    option("lock-ticks", 28, 22, 50, "Ticks between locking on and firing")),
            DodgeSpec.of("tide_carillon", "Drowned Carillon", BLOCK, 2, of(ORDER, JUMP), false,
                    "Listen, then punch the bells in the order they rang, and jump the great bell's rings.",
                    40, 90, 24, TideCarillon::new,
                    option("bells", 4, 3, 6, "Bells in the tune"),
                    option("ring-gap-ticks", 46, 34, 90, "Ticks between the great bell's rings")),
            DodgeSpec.of("false_moons", "False Moons", BLOCK, 2, of(UNMASK, REPOSITION, JUMP), false,
                    "Only the true moon casts a shadow. Punch it, and keep out from under the ones that drop.",
                    35, 95, 24, FalseMoons::new,
                    option("finds", 3, 2, 5, "Times the true moon must be found"),
                    option("moons", 5, 3, 6, "Moons circling")),
            DodgeSpec.of("comet_ballista", "Comet Ballista", BLOCK, 2, of(REFLECT, REPOSITION), false,
                    "Punch the white comets back into the bow. Red ones burst whatever you do: get away.",
                    35, 100, 26, CometBallista::new,
                    option("returns", 3, 2, 5, "Comets to send back"),
                    option("flight-ticks", 40, 30, 60, "Ticks a comet takes to reach you")),
            DodgeSpec.of("comet_egg", "The Hatching Comet", BLOCK, 3, of(STRIKE, JUMP, REPOSITION), false,
                    "Crack the four lights round the egg before it hatches. Jump its pulses and dodge the ice it spits.",
                    40, 120, 32, CometEgg::new,
                    option("punches", 3, 1, 5, "Hits each light takes"),
                    option("pulse-ticks", 48, 36, 90, "Ticks between pulses")),
            DodgeSpec.of("moondial", "The Moondial", BLOCK, 2, of(HOLD, JUMP, SNEAK), false,
                    "Stand on the lit hour until it fills. Hop the needle's low end and duck its raised end.",
                    40, 95, 25, Moondial::new,
                    option("hours", 3, 2, 4, "Hours to fill"),
                    option("hold-ticks", 70, 40, 120, "Ticks each hour takes to fill")),
            DodgeSpec.of("broken_orrery", "The Broken Orrery", BLOCK, 2, of(CARRY, SNEAK, REPOSITION), false,
                    "Carry each fallen planet back to the sun. Duck the brass arms and watch for falling sky.",
                    35, 90, 24, BrokenOrrery::new,
                    option("planets", 3, 2, 4, "Planets to carry home"),
                    option("arm-speed", 1, 0.6, 1.6, "How fast the arms swing")),
            DodgeSpec.of("long_night_glass", "Glass of the Long Night", BLOCK, 2, of(GATHER, REPOSITION), false,
                    "Star grains burst from the cracked hourglass. Keep clear as they land, then grab them.",
                    35, 100, 26, LongNightGlass::new,
                    option("grains", 5, 3, 8, "Grains to catch"),
                    option("drop-ticks", 34, 24, 60, "Ticks between grains")),
            DodgeSpec.of("moon_harp", "Selene's Harp", BLOCK, 2, of(JUMP, SNEAK, REPOSITION), false,
                    "Gold waves: jump. Violet waves: duck. Blue waves: run through the gap.",
                    35, 85, 22, MoonHarp::new,
                    option("plucks", 10, 5, 18, "Waves plucked"),
                    option("gap-ticks", 32, 24, 60, "Ticks between waves")),
            DodgeSpec.of("drowned_anchor", "Anchor of the Drowned", BLOCK, 2, of(REPOSITION, JUMP), false,
                    "Get out from under the flung anchor, then jump its chain as it is dragged across.",
                    30, 120, 30, DrownedAnchor::new,
                    option("throws", 4, 2, 7, "Times the anchor is thrown"),
                    option("flight-ticks", 32, 26, 52, "Ticks the anchor is in the air")),
            DodgeSpec.of("drowned_lighthouse", "Drowned Lighthouse", BLOCK, 2, of(COVER, JUMP), false,
                    "Hide behind a rock before the lamp flashes, never the cracked one, and hop the swell.",
                    40, 110, 30, DrownedLighthouse::new,
                    option("flashes", 4, 2, 8, "Times the lamp flashes"),
                    option("charge-ticks", 56, 46, 90, "Ticks the lamp takes to charge")),
            DodgeSpec.of("silver_mirror", "The Silver Mirror", BLOCK, 2, of(LOOK_AWAY, REPOSITION), false,
                    "Step between the shards it throws, and do not look at it while its face is showing.",
                    35, 90, 24, SilverMirror::new,
                    option("flashes", 5, 3, 9, "Times it appears"),
                    option("open-ticks", 24, 14, 44, "Ticks its face stays")),
            DodgeSpec.of("void_medusa", "Void Medusa", BLOCK, 3, of(KEEP_MOVING, REPOSITION), false,
                    "Keep moving and do not double back through its stinging pools. Run out when the bell drops.",
                    35, 85, 22, VoidMedusa::new,
                    option("lashes", 24, 14, 40, "Arms that stab"),
                    option("lash-gap-ticks", 12, 10, 24, "Ticks between stabs")),
            DodgeSpec.of("whale_ribs", "Ribs of the Star Whale", BLOCK, 2, of(REPOSITION), false,
                    "The glowing ribs are about to slam shut. Get under a pair that stays open.",
                    35, 120, 30, WhaleRibs::new,
                    option("bites", 8, 5, 14, "Times the ribs shut"),
                    option("gap-ticks", 40, 32, 70, "Ticks between slams")),
            DodgeSpec.of("frost_mill", "The Frost Mill", BLOCK, 2, of(REPOSITION, JUMP), false,
                    "Step off the line its sail is coming down on, and jump the ring every other stroke throws.",
                    35, 105, 28, FrostMill::new,
                    option("strokes", 10, 6, 18, "Sail strokes"),
                    option("stroke-ticks", 34, 28, 56, "Ticks between strokes")));
}
