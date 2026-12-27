package com.blockforge.chaoscraft.modes.bluemoon.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.DodgeScript;
import com.blockforge.chaoscraft.api.rig.DodgeSpec;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.function.Supplier;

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
        LIST.add(boss("orbit_juggler", "Orlo, the Orbit Juggler", Set.of(JUMP, SNEAK, REPOSITION, REFLECT),
                OrbitJuggler::new, 750, 4,
                "Get off the three lobbed moons, jump the low orbit and duck the high one, keep clear of where "
                        + "the great moon bounces. In its encore stand on the green ring and punch each moon back.",
                option("returns", 3, 2, 4, "Moons to punch back in its encore")));
        LIST.add(boss("tide_walrus", "Old Brine, the Tide Walrus", Set.of(JUMP, SNEAK, REPOSITION, HOLD),
                TideWalrus::new, 950, 3.5,
                "Get out from under its flop and jump the swell, step between its tusk furrows and off the last, "
                        + "and duck its bellow. When the yard floods, hold the drain stone as it slides round.",
                option("hold-ticks", 80, 50, 120, "Ticks the drain stone must be held")));
        LIST.add(boss("pale_ray", "The Pale Ray", Set.of(JUMP, SNEAK, REPOSITION, CARRY), PaleRay::new, 750, 4,
                "Get out of the line of its swoop and duck under its wings, jump the barb as it turns, and walk "
                        + "out of the spreading sting. When it rises, drag the moon weights into its shadow.",
                option("weights", 3, 2, 4, "Moon weights to drag under it")));
        LIST.add(boss("crater_pangolin", "The Crater Pangolin", Set.of(REPOSITION, KEEP_MOVING, LURE),
                CraterPangolin::new, 900, 3,
                "Step off the line of its roll, leave the crack and then the eruption, and stand between the "
                        + "spokes of its plates. Stand in the boiling vent to draw its leap onto it, then get clear.",
                option("flips", 2, 1, 3, "Times it must be landed on a vent")));
        LIST.add(boss("hollowrock", "Hollowrock, the Geode", Set.of(COVER, REPOSITION, JUMP, STRIKE),
                Hollowrock::new, 950, 4.5,
                "Leave its fists and then the cracks, step to the other colour of its chequer, and get behind a "
                        + "boulder before its chest flies open. Smash the crystals and jump its ripples.",
                option("crystals", 3, 2, 4, "Crystals to smash"),
                option("blows", 3, 1, 4, "Punches each crystal takes")));
        LIST.add(boss("nautilus_oracle", "The Nautilus Oracle", Set.of(LOOK_AWAY, KEEP_MOVING, REPOSITION, ORDER),
                NautilusOracle::new, 800, 4,
                "Step between its two fans of arms, jump the ropes of light as it turns and look away when its eye "
                        + "opens. Punch its pearls out backwards: the one with the most lights first.",
                option("pearls", 4, 3, 6, "Pearls in the run")));
        LIST.add(boss("duskmane_lion", "Duskmane, the Eclipse Lion", Set.of(JUMP, SNEAK, REPOSITION, UNMASK),
                DuskLion::new, 900, 3.5,
                "Get off both its pounces, duck its three roars and jump each rake of its paws. When it leaps into "
                        + "the dark, punch the mask that turns to watch you.",
                option("rounds", 2, 1, 3, "True masks to find")));
        LIST.add(boss("moonstrider", "The Moonstrider", Set.of(JUMP, REPOSITION, STAND_STILL, GATHER),
                Moonstrider::new, 750, 4.5,
                "Step back from its stabbing stilts, jump the one it sweeps round the floor and freeze when it "
                        + "listens. When its moon-drops spill, gather every one while it stabs at you.",
                option("drops", 5, 3, 8, "Moon-drops to gather")));
    }

    /** One of the creatures with a job: a few moves of its own, and the job that opens it up. */
    private static DodgeSpec boss(String id, String name, Set<DodgeSpec.Move> moves, Supplier<DodgeScript> script,
                                  double health, double hitbox, String howTo, DodgeSpec.Option... job) {
        List<DodgeSpec.Option> own = new ArrayList<>(List.of(
                option("attacks", 5, 3, 8, "Number of attacks before it falls"),
                option("health", health, 20, 200000, "Boss health for one player, half hearts"),
                option("hitbox", hitbox, 1, 12, "Height of the part players can hit, blocks")));
        own.addAll(List.of(job));
        return DodgeSpec.of(id, name, MODEL, 3, moves, false, howTo, 30, 115, 28, script,
                own.toArray(DodgeSpec.Option[]::new));
    }
}
