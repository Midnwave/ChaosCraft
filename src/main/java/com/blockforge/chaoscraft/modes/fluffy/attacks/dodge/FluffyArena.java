package com.blockforge.chaoscraft.modes.fluffy.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.DodgeSpec;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import static com.blockforge.chaoscraft.api.rig.DodgeSpec.Kind.ARENA;
import static com.blockforge.chaoscraft.api.rig.DodgeSpec.Move.*;
import static com.blockforge.chaoscraft.api.rig.DodgeSpec.option;

/** Environmental attacks: set pieces that take over a fenced play yard. */
final class FluffyArena {
    private FluffyArena() {}

    static final List<DodgeSpec> LIST = new ArrayList<>();

    static {
        LIST.addAll(List.of(
                DodgeSpec.of("cat_nap", "Cat Nap", ARENA, 2, Set.of(STAND_STILL, REPOSITION), false,
                        "Dodge the yarn while the giant cat sleeps. When its ears twitch, freeze until it dozes off.",
                        32, 120, 30, CatNap::new,
                        option("naps", 3, 2, 5, "Times it wakes"),
                        option("balls", 4, 0, 6, "Balls of yarn in each nap")),
                DodgeSpec.of("choo_choo_cover", "Choo-Choo Cover", ARENA, 3, Set.of(COVER, KEEP_MOVING, JUMP), false,
                        "A giant duck squirts everything. Stay behind the tall train car, and hop the soap bars.",
                        36, 90, 24, ChooChooCover::new,
                        option("squirts", 9, 4, 16, "Number of squirts"),
                        option("reversals", 2, 0, 4, "Times the train backs up")),
                DodgeSpec.of("birthday_turntable", "Birthday Turntable", ARENA, 2, Set.of(KEEP_MOVING, JUMP), false,
                        "Ride a spinning cake: weave between the candles, jump the frosting and mind the middle one.",
                        34, 75, 20, BirthdayTurntable::new,
                        option("active-ticks", 340, 200, 600, "How long the party lasts")),
                DodgeSpec.of("claw_machine", "Claw Machine", ARENA, 2, Set.of(REPOSITION, WATCH), false,
                        "A claw lines up one way then the other and drops on you. More claws join in.",
                        34, 120, 30, ClawMachine::new,
                        option("grabs", 9, 4, 14, "Grabs before the jackpot")),
                DodgeSpec.of("bunny_stampede", "Bunny Stampede", ARENA, 2, Set.of(JUMP, SNEAK, REPOSITION), false,
                        "Ranks of bunnies charge through. Jump them when low, duck when high, or slip through a gap.",
                        32, 80, 22, BunnyStampede::new,
                        option("waves", 6, 3, 12, "Number of stampedes")),
                DodgeSpec.of("toy_tetris", "Toy Box Blocks", ARENA, 2, Set.of(REPOSITION), false,
                        "Giant puzzle pieces drop on you. Get out from under them, and out of any row that fills.",
                        32, 110, 28, ToyTetris::new,
                        option("pieces", 18, 8, 24, "Number of pieces")),
                DodgeSpec.of("candy_factory", "Candy Factory", ARENA, 2, Set.of(KEEP_MOVING, REPOSITION), false,
                        "Conveyor belts drag you about. Weave past the sweet crates and keep out from under the press.",
                        32, 75, 20, CandyFactory::new,
                        option("active-ticks", 320, 200, 600, "How long the factory runs")),
                DodgeSpec.of("musical_cushions", "Musical Cushions", ARENA, 2, Set.of(KEEP_MOVING, REPOSITION, TEAM), false,
                        "Keep moving while the music plays. When it stops, sit on a frilly cushion, not a brown one.",
                        32, 100, 26, MusicalCushions::new,
                        option("rounds", 4, 2, 7, "Rounds")),
                DodgeSpec.of("whack_a_squirrel", "Whack-a-Squirrel", ARENA, 2, Set.of(STRIKE, REPOSITION), false,
                        "Punch each squirrel before it throws its acorn, or get out from where the acorn lands.",
                        32, 85, 24, WhackASquirrel::new,
                        option("active-ticks", 360, 220, 600, "How long they keep popping up"),
                        option("pop-every", 24, 18, 48, "Ticks between squirrels")),
                DodgeSpec.of("staring_contest", "Staring Contest", ARENA, 3, Set.of(LOOK_AWAY, WATCH, REPOSITION), false,
                        "Look away from the puppy's eyes, look straight at the kitten's glare, and dodge the yarn.",
                        32, 100, 26, StaringContest::new,
                        option("glares", 6, 3, 10, "Number of glares")),
                DodgeSpec.of("gumball_spiral", "Gumball Spiral", ARENA, 2, Set.of(KEEP_MOVING), false,
                        "Walk round with the gap between two spirals of gumballs, and turn when they turn.",
                        34, 75, 20, GumballSpiral::new,
                        option("arms", 4, 3, 6, "Spirals"),
                        option("active-ticks", 300, 180, 480, "How long the machine sprays")),
                DodgeSpec.of("soap_rafts", "Soap Rafts", ARENA, 2, Set.of(REPOSITION, KEEP_MOVING, JUMP), false,
                        "The bath is scalding. Hop from soap to soap as they melt and jump the skimming duck.",
                        32, 75, 20, SoapRafts::new,
                        option("rafts", 7, 4, 12, "Bars of soap")),
                DodgeSpec.of("sugar_rush", "Sugar Rush", ARENA, 3, Set.of(KEEP_MOVING, JUMP, SNEAK), false,
                        "Outrun the giant jam roll: hop the liquorice, duck the canes, weave the jawbreakers.",
                        34, 110, 30, SugarRush::new),
                DodgeSpec.of("gumdrop_rain", "Gumdrop Rain", ARENA, 1, Set.of(AREA), false,
                        "Giant gumdrops fall from the sky and some bounce. Keep out of the marked circles.",
                        30, 55, 16, GumdropRain::new,
                        option("drops", 18, 8, 36, "Number of gumdrops")),
                DodgeSpec.of("pillow_fight", "Pillow Fight", ARENA, 2, Set.of(REPOSITION, JUMP, SNEAK), false,
                        "Two teddies fight over you: move from lobs, duck the spinners and jump the rollers.",
                        32, 90, 24, PillowFight::new,
                        option("throws", 10, 5, 18, "Number of throws"))
        ));
    }
}
