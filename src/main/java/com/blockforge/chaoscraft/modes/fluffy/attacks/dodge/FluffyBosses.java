package com.blockforge.chaoscraft.modes.fluffy.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.DodgeSpec;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import static com.blockforge.chaoscraft.api.rig.DodgeSpec.Kind.MODEL;
import static com.blockforge.chaoscraft.api.rig.DodgeSpec.Move.*;
import static com.blockforge.chaoscraft.api.rig.DodgeSpec.option;

/** ModelEngine bosses that players can hit and kill. */
final class FluffyBosses {
    private FluffyBosses() {}

    static final List<DodgeSpec> LIST = new ArrayList<>();

    static {
        LIST.addAll(List.of(
                DodgeSpec.of("goosezilla", "Goosezilla", MODEL, 3, Set.of(REPOSITION, JUMP, KEEP_MOVING), false,
                        "Sidestep the pecks, hop the honks, dodge the eggs and get out of the way when it charges.",
                        32, 110, 30, GooseBoss::new,
                        option("moves", 6, 3, 12, "Moves before it gives up"),
                        option("health", 800, 20, 200000, "Boss health for one player, half hearts"),
                        option("hitbox", 4, 1, 12, "Height of the part players can hit, blocks")),
                DodgeSpec.of("candy_glutton", "The Candy Glutton", MODEL, 3, Set.of(REPOSITION, SNEAK, JUMP), false,
                        "Leave its fists and belly, duck the high swat, hop the stomps and get beside the sweet spew.",
                        34, 120, 32, GluttonBoss::new,
                        option("moves", 6, 4, 12, "Moves before it gives up"),
                        option("health", 900, 20, 200000, "Boss health for one player, half hearts"),
                        option("hitbox", 4, 1, 12, "Height of the part players can hit, blocks")),
                DodgeSpec.of("mega_mittens", "Mega Mittens", MODEL, 2, Set.of(REPOSITION, JUMP, STAND_STILL), false,
                        "Move from the pounces, hop the paw swipes, read the hairball gaps and freeze when she stares.",
                        32, 90, 24, MittensBoss::new,
                        option("moves", 6, 3, 12, "Moves before she gets bored"),
                        option("health", 650, 20, 200000, "Boss health for one player, half hearts"),
                        option("hitbox", 3, 1, 12, "Height of the part players can hit, blocks")),
                DodgeSpec.of("bath_shark", "The Bath Shark", MODEL, 3, Set.of(REPOSITION, JUMP, KEEP_MOVING), false,
                        "Dodge the fin and the lunges, leave the bubbles, and fight the drain between the ducks.",
                        30, 100, 28, SharkBoss::new,
                        option("moves", 6, 3, 12, "Moves before the bath goes cold"),
                        option("health", 700, 20, 200000, "Boss health for one player, half hearts"),
                        option("hitbox", 2, 1, 12, "Height of the part players can hit, blocks")),
                DodgeSpec.of("fuzz_moth", "The Fuzz Moth", MODEL, 2,
                        Set.of(KEEP_MOVING, SNEAK, JUMP, LOOK_AWAY, WATCH), false,
                        "Outwalk its dust, duck orange and jump purple, look away from flares but never lose sight of it.",
                        34, 80, 22, MothBoss::new,
                        option("moves", 5, 3, 12, "Moves before it flies off"),
                        option("health", 600, 20, 200000, "Boss health for one player, half hearts"),
                        option("hitbox", 4, 1, 12, "Height of the part players can hit, blocks")),
                DodgeSpec.of("baron_von_acorn", "Baron Von Acorn", MODEL, 2,
                        Set.of(KEEP_MOVING, JUMP, WATCH, REPOSITION), false,
                        "Keep moving under the acorns, jump the tail, remember the burying order and read the bounces.",
                        32, 85, 22, AcornBoss::new,
                        option("moves", 5, 3, 12, "Moves before he hides"),
                        option("health", 600, 20, 200000, "Boss health for one player, half hearts"),
                        option("hitbox", 3, 1, 12, "Height of the part players can hit, blocks")),
                DodgeSpec.of("bubblegum_blob", "The Bubblegum Blob", MODEL, 2,
                        Set.of(REPOSITION, SNEAK, JUMP, KEEP_MOVING), false,
                        "Get from under its hops, slip between gumballs, duck then jump the bubbles, run from the flop.",
                        32, 80, 20, JellyBoss::new,
                        option("moves", 6, 3, 12, "Moves before it pops"),
                        option("health", 750, 20, 200000, "Boss health for one player, half hearts"),
                        option("hitbox", 4, 1, 12, "Height of the part players can hit, blocks"))));
        LIST.addAll(List.of(
                DodgeSpec.of("professor_plumpernickel", "Professor Plumpernickel", MODEL, 3,
                        Set.of(REPOSITION, JUMP, SNEAK, WATCH, ORDER), false,
                        "Hop the hoots, duck the wings, keep your eyes on the glare and punch the quiz books in order.",
                        32, 110, 30, LectureOwl::new,
                        option("attacks", 4, 3, 8, "Moves before class is over"),
                        option("health", 800, 20, 200000, "Boss health for one player, half hearts"),
                        option("hitbox", 4, 1, 12, "Height of the part players can hit, blocks")),
                DodgeSpec.of("lord_fancyfeathers", "Lord Fancyfeathers", MODEL, 3,
                        Set.of(REPOSITION, JUMP, LOOK_AWAY, STRIKE), false,
                        "Stand between the quills, look away from the tail, hop the sweep and pluck his golden feathers.",
                        32, 110, 30, FanPeacock::new,
                        option("attacks", 4, 3, 8, "Moves before he gets bored of you"),
                        option("health", 750, 20, 200000, "Boss health for one player, half hearts"),
                        option("hitbox", 4, 1, 12, "Height of the part players can hit, blocks")),
                DodgeSpec.of("captain_pebblepaws", "Captain Pebblepaws", MODEL, 3,
                        Set.of(REPOSITION, JUMP, REFLECT), false,
                        "Get off his slide, stand in the gaps of his waves and punch his clams straight back.",
                        32, 110, 30, SailorOtter::new,
                        option("attacks", 4, 3, 8, "Moves before he sails off"),
                        option("health", 700, 20, 200000, "Boss health for one player, half hearts"),
                        option("hitbox", 4, 1, 12, "Height of the part players can hit, blocks")),
                DodgeSpec.of("biscuit_bandit", "Biscuit the Bandit", MODEL, 3,
                        Set.of(REPOSITION, STAND_STILL, UNMASK), false,
                        "Get off the lid's line, dodge the sack and sweets, freeze when he listens and find him.",
                        32, 110, 30, BanditRaccoon::new,
                        option("attacks", 4, 3, 8, "Moves before he makes off with the loot"),
                        option("health", 650, 20, 200000, "Boss health for one player, half hearts"),
                        option("hitbox", 3, 1, 12, "Height of the part players can hit, blocks")),
                DodgeSpec.of("snoozy_marmalade", "Snoozy Marmalade", MODEL, 2,
                        Set.of(REPOSITION, SNEAK, JUMP, HOLD), false,
                        "Duck then hop its swipes, run from the yawn, hop the squares and keep the music box wound.",
                        34, 100, 28, SleepySloth::new,
                        option("attacks", 4, 3, 8, "Moves before it dozes off"),
                        option("health", 800, 20, 200000, "Boss health for one player, half hearts"),
                        option("hitbox", 4, 1, 12, "Height of the part players can hit, blocks")),
                DodgeSpec.of("auntie_boxhop", "Auntie Boxhop", MODEL, 3,
                        Set.of(REPOSITION, SNEAK, JUMP, CARRY), false,
                        "Duck the jabs, leave the uppercut, hop the shockwaves and carry her joeys back.",
                        32, 110, 30, BoxingRoo::new,
                        option("attacks", 4, 3, 8, "Moves before she hangs up her gloves"),
                        option("health", 850, 20, 200000, "Boss health for one player, half hearts"),
                        option("hitbox", 4, 1, 12, "Height of the part players can hit, blocks")),
                DodgeSpec.of("baroness_nibbles", "Baroness Nibbles", MODEL, 3,
                        Set.of(REPOSITION, KEEP_MOVING, COVER, LURE), false,
                        "Get off her path, keep moving from seeds, hide from the squeak and lure her onto seeds.",
                        32, 110, 30, WheelHamster::new,
                        option("attacks", 4, 3, 8, "Moves before she runs out of puff"),
                        option("health", 750, 20, 200000, "Boss health for one player, half hearts"),
                        option("hitbox", 3, 1, 12, "Height of the part players can hit, blocks")),
                DodgeSpec.of("duchess_fluffernoodle", "Duchess Fluffernoodle", MODEL, 2,
                        Set.of(REPOSITION, SNEAK, JUMP, GATHER), false,
                        "Duck the spit, hop the neck sweep, slip through the wool ring and gather her puffs.",
                        32, 100, 28, NoodleAlpaca::new,
                        option("attacks", 4, 3, 8, "Moves before she has had enough"),
                        option("health", 800, 20, 200000, "Boss health for one player, half hearts"),
                        option("hitbox", 5, 1, 12, "Height of the part players can hit, blocks"))));
    }
}
