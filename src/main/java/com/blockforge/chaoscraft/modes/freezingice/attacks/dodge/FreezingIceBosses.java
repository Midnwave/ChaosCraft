package com.blockforge.chaoscraft.modes.freezingice.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.DodgeScript;
import com.blockforge.chaoscraft.api.rig.DodgeSpec;
import com.blockforge.chaoscraft.api.rig.DodgeSpec.Kind;
import com.blockforge.chaoscraft.api.rig.DodgeSpec.Move;
import com.blockforge.chaoscraft.api.rig.DodgeSpec.Option;

import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.function.Supplier;
import java.util.stream.Stream;

import static com.blockforge.chaoscraft.api.rig.DodgeSpec.option;

/** ModelEngine bosses that players can hit and kill. */
final class FreezingIceBosses {
    private FreezingIceBosses() {}

    static final List<DodgeSpec> LIST = List.of(
            boss("frost_wendigo", "The Frost Wendigo", 3,
                    Set.of(Move.REPOSITION, Move.JUMP, Move.WATCH, Move.STRIKE),
                    "Cross to the side a claw has already raked, jump the shriek and get off the lunge line. "
                            + "When it vanishes, find it and keep your eyes on it.",
                    110, 32, 800, 5, FrostWendigo::new,
                    option("reach", 6.2, 4.5, 7.5, "How far its claws rake"),
                    option("shriek-rings", 2, 1, 3, "Rings in each shriek")),
            boss("rime_viking", "Rime-Possessed Viking", 2,
                    Set.of(Move.REPOSITION, Move.JUMP, Move.STRIKE),
                    "Stand between the spike rows, stay off the axe's line until it has come back, "
                            + "and get out from under its leap before jumping the ring.",
                    100, 28, 700, 4, RimeViking::new,
                    option("fan-angle", 0.55, 0.4, 0.8, "Spread of the spike rows"),
                    option("leap-radius", 3.0, 2.2, 4.0, "Size of the leap's landing")),
            boss("glacier_titan", "Glacier Titan", 3,
                    Set.of(Move.JUMP, Move.REPOSITION, Move.COVER, Move.STRIKE),
                    "Jump its low hand, get clear of the fists and jump the shockwave. "
                            + "When it roars, put a monolith between you and it.",
                    120, 35, 900, 6, GlacierTitan::new,
                    option("sweep-reach", 7, 5.5, 8.5, "How far its hand sweeps"),
                    option("shock-speed", 0.34, 0.26, 0.45, "Speed of the slam's shockwave")),
            boss("pillar_golem", "Icebound Golem", 2,
                    Set.of(Move.JUMP, Move.REPOSITION, Move.STRIKE),
                    "Jump its stamps, step between the pillar rows, get off the column's line "
                            + "and slip out of the ice cage through the gap.",
                    110, 30, 700, 5, PillarGolem::new,
                    option("cage-radius", 4.0, 3.5, 5.0, "Size of the ice cage"),
                    option("row-reach", 16, 10, 18, "How far the pillar rows run")),
            boss("zero_goose", "Absolute Zero Goose", 2,
                    Set.of(Move.SNEAK, Move.JUMP, Move.REPOSITION, Move.STRIKE),
                    "Sneak under its breath, get clear of its stomp and jump the shock, "
                            + "and never stand where an egg is falling.",
                    100, 28, 700, 5.5, ZeroGoose::new,
                    option("breath-range", 11, 8, 13, "Length of the frost breath"),
                    option("eggs", 7, 3, 7, "Frozen eggs per clutch")),
            boss("snowfang_alpha", "Snowfang Alpha", 2,
                    Set.of(Move.REPOSITION, Move.KEEP_MOVING, Move.JUMP, Move.STRIKE),
                    "Step off each dash line, keep moving while the howl freezes the ground "
                            + "and leave the jaws before it lands on you.",
                    100, 28, 600, 4, SnowfangAlpha::new,
                    option("dashes", 3, 2, 4, "Dashes in a row"),
                    option("pools", 6, 2, 6, "Frost bursts in each howl")),
            boss("long_night_krampus", "Krampus of the Long Night", 3,
                    Set.of(Move.REPOSITION, Move.JUMP, Move.STAND_STILL, Move.STRIKE),
                    "Sidestep each crack of the whip, jump the black ice, do not move at all while he roars "
                            + "and then run from him.",
                    115, 33, 900, 5, LongNightKrampus::new,
                    option("lashes", 3, 2, 5, "Cracks of the whip in a row"),
                    option("freeze-ticks", 36, 24, 50, "How long the hush lasts")),
            jobBoss("old_hearthback", "Old Hearthback", Set.of(Move.CARRY, Move.JUMP, Move.SNEAK, Move.REPOSITION),
                    "Side-step its snapping neck, jump its stamp and sneak under the frost it flings while it "
                            + "spins. When its stove dies, carry the coals to the door on its back.",
                    800, 3.6, 4, Hearthback::new,
                    option("coals", 2, 2, 3, "Coals its stove needs")),
            jobBoss("pale_lantern_moth", "The Pale Lantern Moth",
                    Set.of(Move.LURE, Move.JUMP, Move.REPOSITION),
                    "Step off its stoop, jump the rings from its wings and get out from under its dust. When it "
                            + "hungers for flame, put a brazier between you and it.",
                    750, 4.5, 4, LanternMoth::new,
                    option("scorches", 2, 1, 3, "Times it must fly into a flame")),
            jobBoss("igloo_hermit", "The Igloo Hermit", Set.of(Move.UNMASK, Move.JUMP, Move.REPOSITION),
                    "Back away from its claws and its scuttle and get clear of where it lands. When it hides, "
                            + "punch the igloo whose chimney smokes and whose eyes peek out.",
                    850, 3.2, 5, IglooHermit::new,
                    option("igloos", 4, 3, 5, "Igloos it hides among"),
                    option("finds", 2, 1, 3, "Times it must be found")),
            jobBoss("sleet_mantis", "The Sleet Mantis",
                    Set.of(Move.STRIKE, Move.JUMP, Move.SNEAK, Move.REPOSITION),
                    "Get out of the cross and then out of the middle, sneak under the high sweep and jump the low "
                            + "one. When its sickles stick in the ice, shatter both.",
                    800, 4.8, 4, SleetMantis::new,
                    option("blows", 3, 2, 5, "Punches to shatter a sickle")),
            jobBoss("cinderthroat_toad", "Cinderthroat", Set.of(Move.REFLECT, Move.JUMP, Move.REPOSITION),
                    "Step off its tongue, get clear of its leap and jump every croak. When it spits coals, stand "
                            + "where they are headed and punch them back.",
                    850, 2.8, 4, CinderToad::new,
                    option("coals", 3, 2, 4, "Coals to send back")),
            jobBoss("longshanks", "Longshanks, the Frost Heron",
                    Set.of(Move.HOLD, Move.JUMP, Move.REPOSITION),
                    "Keep off the three spots it stabs, jump its sweeping beak and pick the gap in its wind. When "
                            + "it stands on one leg, hold the warm spring until it bursts.",
                    750, 5.5, 4, Longshanks::new,
                    option("hold-seconds", 4, 3, 7, "Time needed on the warm spring")),
            jobBoss("rimequill", "Rimequill", Set.of(Move.GATHER, Move.JUMP, Move.REPOSITION),
                    "Get off the track it rolls down and home again, stand between its flying quills and jump the "
                            + "ring when it bristles. When it sheds, pull up every quill.",
                    800, 3.0, 4, Rimequill::new,
                    option("quills", 5, 3, 7, "Quills to pull up")),
            jobBoss("aurora_bell", "The Aurora Bell",
                    Set.of(Move.ORDER, Move.JUMP, Move.SNEAK, Move.REPOSITION),
                    "Jump its low rings and sneak under the high one. When it sings, watch the lamps light, then "
                            + "punch them in the same order.",
                    750, 5.0, 4, AuroraBell::new,
                    option("lanterns", 4, 3, 5, "Lamps in its song"))
    );

    /** A boss with moves of its own and one job that stops its worst. */
    private static DodgeSpec jobBoss(String id, String name, Set<Move> moves, String howTo, double health,
                                     double hitbox, int attacks, Supplier<DodgeScript> script, Option... more) {
        Option[] own = Stream.concat(Stream.of(
                option("health", health, 20, 200000, "Boss health for one player, half hearts"),
                option("hitbox", hitbox, 1, 12, "Height of the part players can hit, blocks"),
                option("attacks", attacks, 3, 9, "Moves it makes before it dies on its own")),
                Arrays.stream(more)).toArray(Option[]::new);
        return DodgeSpec.of(id, name, Kind.MODEL, 3, moves, false, howTo, 30, 120, 28, script, own);
    }

    private static DodgeSpec boss(String id, String name, int tier, Set<Move> moves, String howTo, double damage,
                                  double percent, double health, double hitbox, Supplier<DodgeScript> script,
                                  Option... more) {
        Option[] own = Stream.concat(Stream.of(
                option("health", health, 20, 200000, "Boss health for one player, half hearts"),
                option("hitbox", hitbox, 1, 12, "Height of the part players can hit, blocks"),
                option("attacks", 6, 4, 14, "Moves it makes before it dies on its own"),
                option("walk-speed", 0.22, 0.1, 0.4, "How fast it walks, blocks per tick")),
                Arrays.stream(more)).toArray(Option[]::new);
        return DodgeSpec.of(id, name, Kind.MODEL, tier, moves, false, howTo, 40, damage, percent, script, own);
    }
}
