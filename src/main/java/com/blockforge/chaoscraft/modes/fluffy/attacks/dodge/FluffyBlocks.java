package com.blockforge.chaoscraft.modes.fluffy.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.DodgeSpec;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import static com.blockforge.chaoscraft.api.rig.DodgeSpec.Kind.BLOCK;
import static com.blockforge.chaoscraft.api.rig.DodgeSpec.Move.*;
import static com.blockforge.chaoscraft.api.rig.DodgeSpec.option;
import static com.blockforge.chaoscraft.api.rig.DodgeSpec.toggle;

/** Block display attacks: structures aimed at a player. */
final class FluffyBlocks {
    private FluffyBlocks() {}

    static final List<DodgeSpec> LIST = new ArrayList<>();

    static {
        LIST.addAll(List.of(
                DodgeSpec.of("yarn_unravel", "Yarn Unravel", BLOCK, 2, Set.of(JUMP, REPOSITION), false,
                        "A ball of yarn rolls through you, then a paw drags its threads. Sidestep the ball, hop the threads.",
                        30, 75, 20, YarnUnravel::new,
                        option("rolls", 3, 2, 5, "Balls of yarn")),
                DodgeSpec.of("cat_scratch", "Cat Scratch", BLOCK, 1, Set.of(REPOSITION), false,
                        "Three claw lanes rake the floor. Stand between them; the last swipe is a cross.",
                        28, 60, 18, CatScratch::new,
                        option("swipes", 4, 2, 6, "Number of swipes"),
                        toggle("cross", true, "The last swipe is a double cross")),
                DodgeSpec.of("present_shuffle", "Present Shuffle", BLOCK, 2, Set.of(WATCH, REPOSITION), false,
                        "Watch the present with the gift in it as they swap, then stand by it. The rest explodes.",
                        34, 100, 26, PresentShuffle::new,
                        option("rounds", 3, 2, 5, "Shuffles"),
                        option("swaps", 3, 2, 6, "Swaps in the first shuffle")),
                DodgeSpec.of("angry_duck", "Angry Duck", BLOCK, 3, Set.of(KEEP_MOVING, JUMP), false,
                        "A furious rubber duck spins a stream of bubbles. Run round ahead of it and jump the ripples.",
                        34, 85, 22, AngryDuck::new,
                        option("active-ticks", 260, 160, 420, "How long the duck rages"),
                        option("reversals", 2, 0, 4, "Times it changes direction"),
                        option("ripple-every", 50, 36, 90, "Ticks between ripples")),
                DodgeSpec.of("teddy_hug", "Teddy Hug", BLOCK, 2, Set.of(SNEAK, JUMP, REPOSITION), false,
                        "Duck the big hug, hop the tickle and get out from under the flop.",
                        30, 110, 30, TeddyHug::new,
                        option("hugs", 5, 3, 8, "Moves the teddy makes")),
                DodgeSpec.of("spinning_top", "Spinning Top", BLOCK, 3, Set.of(SNEAK, KEEP_MOVING, REPOSITION), false,
                        "A giant top leaps at you and spirals. Sneak under its brim but never let the point reach you.",
                        32, 110, 28, SpinningTop::new,
                        option("hops", 3, 1, 5, "Leaps"),
                        option("spin-ticks", 90, 60, 140, "How long each spin lasts")),
                DodgeSpec.of("domino_snake", "Domino Snake", BLOCK, 2, Set.of(REPOSITION, JUMP), false,
                        "Dominoes topple in a spiral, spring back and topple again at you. Get off the line, hop the spring.",
                        32, 80, 22, DominoSnake::new,
                        option("snakes", 1, 1, 3, "Extra snakes after the spiral")),
                DodgeSpec.of("yoyo_tricks", "Yo-Yo Tricks", BLOCK, 2, Set.of(JUMP, REPOSITION), false,
                        "A yo-yo does its tricks on you. Read each one: step out, or jump the string.",
                        30, 80, 22, YoYoTricks::new,
                        option("tricks", 6, 3, 10, "Number of tricks"),
                        option("laps", 3, 1, 5, "Laps of around the world")),
                DodgeSpec.of("toy_vacuum", "Toy Vacuum", BLOCK, 3, Set.of(JUMP, KEEP_MOVING, REPOSITION), false,
                        "The vacuum drags you in while it coughs up dust bunnies. Fight the pull and hop them.",
                        34, 85, 24, ToyVacuum::new,
                        option("bunny-every", 24, 16, 48, "Ticks between dust bunnies"),
                        option("active-ticks", 220, 140, 340, "How long it sucks"),
                        option("suction", 0.14, 0.05, 0.2, "Strength of the pull")),
                DodgeSpec.of("bunny_pinata", "Bunny Pinata", BLOCK, 2, Set.of(STRIKE, SNEAK, REPOSITION), false,
                        "Sneak under the swinging bunny and thump it until it bursts. Watch for falling sweets.",
                        32, 80, 22, BunnyPinata::new,
                        option("thumps", 3, 2, 6, "Hits to burst it"),
                        option("active-ticks", 260, 180, 420, "How long it swings")),
                DodgeSpec.of("lollipop_timber", "Lollipop Timber", BLOCK, 2, Set.of(WATCH, REPOSITION, JUMP), false,
                        "Watch which giant lollipop leans, get out of its way, then hop the rolling stick.",
                        32, 110, 28, LollipopTimber::new,
                        option("lollies", 5, 3, 9, "Lollipops that fall")),
                DodgeSpec.of("simon_squeaks", "Simon Squeaks", BLOCK, 2, Set.of(WATCH, REPOSITION), false,
                        "The toys squeak a tune. Then stand on each mat in the same order or get zapped.",
                        32, 75, 20, SimonSqueaks::new,
                        option("rounds", 3, 1, 4, "Tunes"),
                        option("first-length", 3, 2, 5, "Notes in the first tune")),
                DodgeSpec.of("corgi_fetch", "Corgi Fetch", BLOCK, 2, Set.of(REPOSITION), false,
                        "A giant tennis ball bounces at you with a corgi behind it, and then the corgi brings it back.",
                        30, 110, 30, CorgiFetch::new,
                        option("throws", 3, 2, 5, "Throws of the ball")),
                DodgeSpec.of("cupcake_lobber", "Cupcake Lobber", BLOCK, 1, Set.of(AREA), false,
                        "Get out from under the cupcakes, then further still before the cherry goes off.",
                        28, 55, 16, CupcakeLobber::new,
                        option("volleys", 3, 1, 5, "Volleys of three")),
                DodgeSpec.of("brolly_shower", "Brolly Shower", BLOCK, 2, Set.of(COVER, REPOSITION), false,
                        "Sprinkles hail down on everything. Be under the one open umbrella each time.",
                        34, 75, 20, BrollyShower::new,
                        option("showers", 6, 3, 10, "Number of showers"),
                        option("shower-every", 50, 40, 90, "Ticks between showers"))
        ));
    }
}
