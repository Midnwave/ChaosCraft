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
                    option("freeze-ticks", 36, 24, 50, "How long the hush lasts"))
    );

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
