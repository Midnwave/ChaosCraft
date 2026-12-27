package com.blockforge.chaoscraft.modes.freezingice.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.DodgeSpec;

import java.util.List;
import java.util.Set;

import static com.blockforge.chaoscraft.api.rig.DodgeSpec.Kind.BLOCK;
import static com.blockforge.chaoscraft.api.rig.DodgeSpec.Move.*;
import static com.blockforge.chaoscraft.api.rig.DodgeSpec.option;

/** Block display attacks: structures aimed at a player. */
final class FreezingIceBlocks {
    private FreezingIceBlocks() {}

    static final List<DodgeSpec> LIST = List.of(
            DodgeSpec.of("frozen_clock", "Frozen Clock", BLOCK, 2, Set.of(REPOSITION, WATCH), false,
                    "Count the chimes and stand on that numeral, then read the hand. When time runs backwards, stand opposite it.",
                    30, 90, 22, FrozenClock::new,
                    option("rounds", 3, 2, 5, "Times the clock strikes")),
            DodgeSpec.of("snow_globe", "Snow Globe", BLOCK, 2, Set.of(KEEP_MOVING, JUMP), false,
                    "The globe tips toward the spikes: keep walking uphill and hop the snow that rolls down.",
                    30, 70, 18, SnowGlobe::new,
                    option("tips", 4, 2, 7, "Times the globe tips")),
            DodgeSpec.of("icicle_organ", "Icicle Organ", BLOCK, 3, Set.of(REPOSITION, WATCH), false,
                    "Remember the tune the pipes play, then stand on those keys in the same order.",
                    30, 90, 24, IcicleOrgan::new,
                    option("notes", 5, 3, 8, "Notes in the tune")),
            DodgeSpec.of("frost_mirrors", "Frost Mirrors", BLOCK, 2, Set.of(LOOK_AWAY, REPOSITION), false,
                    "When eyes open in a mirror, look away from it and step off the line of its frost.",
                    24, 80, 20, FrostMirrors::new,
                    option("faces", 5, 3, 8, "Times a face appears")),
            DodgeSpec.of("frozen_warden", "Frozen Warden", BLOCK, 1, Set.of(KEEP_MOVING, STAND_STILL), false,
                    "Keep moving while the warden looks away; freeze before it turns round.",
                    30, 70, 18, StillAsIce::new,
                    option("looks", 3, 2, 6, "Times it turns round")),
            DodgeSpec.of("snow_angel", "Snow Angel", BLOCK, 2, Set.of(JUMP, REPOSITION), false,
                    "Hop the sweeping wings and stay out of the angel's heart when it bursts.",
                    30, 70, 18, SnowAngel::new,
                    option("strokes", 6, 3, 10, "Wing strokes")),
            DodgeSpec.of("crevasse_web", "Crevasse Web", BLOCK, 3, Set.of(KEEP_MOVING, REPOSITION), false,
                    "Every crevasse splits the floor where you are. Step off it, and do not box yourself in.",
                    24, 70, 18, CrevasseWeb::new,
                    option("cracks", 8, 4, 12, "Crevasses")),
            DodgeSpec.of("icicle_shelter", "Icicle Shelter", BLOCK, 2, Set.of(COVER, REPOSITION), false,
                    "Let the giant icicles fall where you want walls, then hide behind one from the gale.",
                    30, 120, 28, IcicleShelter::new,
                    option("icicles", 3, 2, 5, "Falling icicles"),
                    option("gales", 2, 1, 3, "Gales")),
            DodgeSpec.of("snowball_chase", "Runaway Snowball", BLOCK, 2, Set.of(KEEP_MOVING, REPOSITION, JUMP), false,
                    "It cannot turn well: put a stone between you and the snowball, then hop the splash.",
                    30, 80, 18, SnowballChase::new,
                    option("active-ticks", 320, 180, 520, "Ticks of snowballs")),
            DodgeSpec.of("snowflake_press", "Snowflake Press", BLOCK, 2, Set.of(REPOSITION), false,
                    "Read the snowflake's shape and stand in one of its holes before it stamps down.",
                    30, 110, 24, SnowflakePress::new,
                    option("slams", 4, 2, 7, "Stamps")),
            DodgeSpec.of("hail_parasol", "Hail Parasol", BLOCK, 1, Set.of(KEEP_MOVING, SNEAK), false,
                    "Stay under the frozen parasol as it drifts, and sneak when it comes down on your head.",
                    40, 55, 14, HailParasol::new,
                    option("active-ticks", 240, 140, 440, "Ticks of hail"),
                    option("dips", 2, 1, 4, "Times it drops to head height")),
            DodgeSpec.of("frozen_domino", "Frozen Dominoes", BLOCK, 2, Set.of(REPOSITION), false,
                    "The dominoes turn after you, but slowly: step across the line, never run along it.",
                    24, 90, 20, FrozenDomino::new,
                    option("lines", 3, 2, 5, "Lines of dominoes")),
            DodgeSpec.of("serpent_noose", "Serpent Noose", BLOCK, 3, Set.of(REPOSITION, JUMP), false,
                    "Get out of the coil before it closes, hop the tail, then leave the line of the bite.",
                    24, 90, 22, SerpentNoose::new,
                    option("coils", 2, 1, 4, "Times it coils")),
            DodgeSpec.of("heart_of_rime", "Heart of Rime", BLOCK, 2, Set.of(STRIKE, JUMP), false,
                    "Smash every crystal before the frozen heart bursts, hopping the rings it beats out.",
                    30, 130, 30, RimeHeart::new,
                    option("crystals", 4, 2, 6, "Crystals to smash"),
                    option("fuse-ticks", 260, 160, 400, "Ticks before it bursts")),
            DodgeSpec.of("glacier_balance", "Glacier Balance", BLOCK, 2, Set.of(REPOSITION, WATCH), false,
                    "You are the counterweight: stand opposite the boulders to level the plate. Gold ones weigh double.",
                    30, 100, 26, GlacierBalance::new,
                    option("rounds", 4, 2, 6, "Loads to balance")));
}
