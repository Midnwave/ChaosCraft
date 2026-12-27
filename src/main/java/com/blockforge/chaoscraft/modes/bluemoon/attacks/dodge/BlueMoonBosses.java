package com.blockforge.chaoscraft.modes.bluemoon.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.DodgeSpec;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import static com.blockforge.chaoscraft.api.rig.DodgeSpec.Kind.MODEL;
import static com.blockforge.chaoscraft.api.rig.DodgeSpec.Move.*;
import static com.blockforge.chaoscraft.api.rig.DodgeSpec.option;

/** The Blue Moon's ModelEngine bosses, which players can hit and kill. */
final class BlueMoonBosses {
    private BlueMoonBosses() {}

    static final List<DodgeSpec> LIST = new ArrayList<>();

    static {
        LIST.add(DodgeSpec.of("moon_reaver", "The Moonreaver", MODEL, 2, Set.of(JUMP, SNEAK, REPOSITION), false,
                "Jump the low crescent and duck the high one, get off its lunge and stay off the scar, and read "
                        + "the height of its whirling blade.",
                30, 110, 28, Moonreaver::new,
                option("attacks", 7, 3, 14, "Number of attacks before it falls"),
                option("rest-ticks", 0, 0, 30, "Extra ticks it stands between moves, open to attack"),
                option("health", 700, 20, 200000, "Boss health for one player, half hearts"),
                option("hitbox", 3, 1, 12, "Height of the part players can hit, blocks")));
        LIST.add(DodgeSpec.of("star_seer", "The Star Seer", MODEL, 2, Set.of(JUMP, SNEAK, REPOSITION), false,
                "Step between its glyphs, jump the blue beam and duck the purple, and stand inside the star it "
                        + "draws before getting out of the middle.",
                30, 110, 28, StarSeer::new,
                option("attacks", 6, 3, 14, "Number of attacks before it falls"),
                option("rest-ticks", 0, 0, 30, "Extra ticks it stands between moves, open to attack"),
                option("health", 600, 20, 200000, "Boss health for one player, half hearts"),
                option("hitbox", 3, 1, 12, "Height of the part players can hit, blocks")));
        LIST.add(DodgeSpec.of("selene_hunter", "Selene's Hunter", MODEL, 2, Set.of(REPOSITION, COVER, KEEP_MOVING),
                false,
                "Stand in the gaps of its arrow fans, keep out of the arrow rain, and get behind a moon-stone "
                        + "before the piercing volley.",
                30, 105, 28, SeleneHunter::new,
                option("attacks", 6, 3, 14, "Number of attacks before it falls"),
                option("rest-ticks", 0, 0, 30, "Extra ticks it stands between moves, open to attack"),
                option("health", 650, 20, 200000, "Boss health for one player, half hearts"),
                option("hitbox", 3.5, 1, 12, "Height of the part players can hit, blocks")));
        LIST.add(DodgeSpec.of("eclipse_behemoth", "Eclipse Behemoth", MODEL, 3, Set.of(JUMP, SNEAK, REPOSITION), false,
                "Get out from its fist and jump the shock, duck and jump its roars, run from the boulder's shadow "
                        + "and shards, and get off its charge.",
                30, 135, 34, EclipseBehemoth::new,
                option("attacks", 6, 3, 14, "Number of attacks before it falls"),
                option("rest-ticks", 0, 0, 30, "Extra ticks it stands between moves, open to attack"),
                option("health", 900, 20, 200000, "Boss health for one player, half hearts"),
                option("hitbox", 4.5, 1, 12, "Height of the part players can hit, blocks")));
        LIST.add(DodgeSpec.of("tide_leviathan", "Tide Leviathan", MODEL, 3, Set.of(REPOSITION, KEEP_MOVING), false,
                "Get out of the whirlpool before it bites, move between its tears, find the gap in each wall of "
                        + "sea, and step between its snaps.",
                30, 120, 30, TideLeviathan::new,
                option("attacks", 6, 3, 14, "Number of attacks before it falls"),
                option("rest-ticks", 0, 0, 30, "Extra ticks it stands between moves, open to attack"),
                option("health", 850, 20, 200000, "Boss health for one player, half hearts"),
                option("hitbox", 3.5, 1, 12, "Height of the part players can hit, blocks")));
        LIST.add(DodgeSpec.of("pale_wraith", "The Pale Wraith", MODEL, 3, Set.of(WATCH, REPOSITION), false,
                "Step between its bolts, run far out then close in when it bursts, and watch which lantern it "
                        + "hides in: stand by that one.",
                30, 110, 28, PaleWraith::new,
                option("attacks", 6, 3, 13, "Number of attacks before it falls"),
                option("rest-ticks", 0, 0, 30, "Extra ticks it stands between moves, open to attack"),
                option("health", 650, 20, 200000, "Boss health for one player, half hearts"),
                option("hitbox", 3.5, 1, 12, "Height of the part players can hit, blocks")));
        LIST.add(DodgeSpec.of("nightharrow", "Nightharrow", MODEL, 3, Set.of(JUMP, SNEAK, REPOSITION, KEEP_MOVING),
                false,
                "Get off its pounces, jump the low rake and duck the high one, leave its shadow when it leaps into "
                        + "the night, and jump the rings of antlers.",
                30, 130, 34, Nightharrow::new,
                option("attacks", 6, 3, 14, "Number of attacks before it falls"),
                option("rest-ticks", 0, 0, 30, "Extra ticks it stands between moves, open to attack"),
                option("health", 900, 20, 200000, "Boss health for one player, half hearts"),
                option("hitbox", 4, 1, 12, "Height of the part players can hit, blocks")));
    }
}
