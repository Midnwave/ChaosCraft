package com.blockforge.chaoscraft.modes.devilsdream.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.DodgeSpec;

import java.util.List;
import java.util.Set;

import static com.blockforge.chaoscraft.api.rig.DodgeSpec.Kind.BLOCK;
import static com.blockforge.chaoscraft.api.rig.DodgeSpec.Move.*;
import static com.blockforge.chaoscraft.api.rig.DodgeSpec.option;

/** Block display attacks: structures aimed at a player. */
final class DevilsDreamBlocks {
    private DevilsDreamBlocks() {}

    static final List<DodgeSpec> LIST = List.of(
            DodgeSpec.of("six_knocks", "Six Knocks", BLOCK, 2, Set.of(REPOSITION, JUMP, SNEAK), false,
                    "Doors knock, then open in the same order. A low knock means jump, a high one sneak, a full one move.",
                    34, 70, 20, SixKnocks::new,
                    option("knocks", 5, 3, 6, "Doors that knock each round"),
                    option("rest-ticks", 0, 0, 80, "Extra breathing space between steps")),
            DodgeSpec.of("wake_up_call", "Wake-Up Call", BLOCK, 2, Set.of(STRIKE, REPOSITION), false,
                    "Punch each ringing white alarm clock before it goes off. Never punch a red one.",
                    30, 120, 30, WakeUpCall::new,
                    option("alarms", 6, 3, 10, "Number of alarms"),
                    option("fuse-ticks", 64, 50, 140, "Time to reach each clock")),
            DodgeSpec.of("council_of_eyes", "Council of Eyes", BLOCK, 3, Set.of(LOOK_AWAY, REPOSITION), false,
                    "Never face an open eye. Keep moving out from under the claws while you look away.",
                    32, 55, 18, CouncilOfEyes::new,
                    option("glances", 6, 3, 10, "Times the eyes open"),
                    option("stare-ticks", 32, 20, 60, "How long they stay open")),
            DodgeSpec.of("true_face", "The True Face", BLOCK, 2, Set.of(WATCH, JUMP), false,
                    "Remember which mask weeps gold, never let it out of your sight, and jump the bone scythes.",
                    40, 55, 18, TrueFace::new,
                    option("swaps", 6, 3, 10, "Times the masks trade places"),
                    option("rest-ticks", 0, 0, 80, "Extra breathing space between steps")),
            DodgeSpec.of("thirteenth_hour", "The Thirteenth Hour", BLOCK, 2, Set.of(JUMP, KEEP_MOVING), false,
                    "Stay ahead of the tall hour hand and jump the minute hand. A red ghost shows where time will skip to.",
                    30, 70, 20, ThirteenthHour::new,
                    option("active-ticks", 260, 120, 600, "How long the clock runs"),
                    option("skips", 3, 0, 5, "Times the hour hand jumps")),
            DodgeSpec.of("under_the_bed", "Under the Bed", BLOCK, 2, Set.of(REPOSITION, JUMP, SNEAK), false,
                    "Leave the bulges, jump the claws that reach over the side, sneak under the blanket.",
                    30, 60, 20, UnderTheBed::new,
                    option("beats", 6, 3, 12, "Number of things it does"),
                    option("rest-ticks", 0, 0, 80, "Extra breathing space between steps")),
            DodgeSpec.of("colossal_hands", "Colossal Hands", BLOCK, 2, Set.of(REPOSITION, JUMP), false,
                    "Get out of the clap, step off the drumming fingers, jump the ripples and dodge the fist.",
                    30, 110, 26, ColossalHands::new,
                    option("beats", 6, 3, 12, "Number of tricks"),
                    option("rest-ticks", 0, 0, 80, "Extra breathing space between steps")),
            DodgeSpec.of("dont_wake_it", "Don't Wake It", BLOCK, 2, Set.of(JUMP, SNEAK, STAND_STILL), false,
                    "Jump the snores, sneak under the sighs, and freeze completely whenever it stirs.",
                    30, 80, 22, DontWakeIt::new,
                    option("rounds", 3, 2, 6, "Times it stirs"),
                    option("rest-ticks", 0, 0, 80, "Extra breathing space between steps")),
            DodgeSpec.of("musical_thrones", "Musical Thrones", BLOCK, 2, Set.of(KEEP_MOVING, REPOSITION), false,
                    "Keep walking while the music box plays, then get to the one throne with a lit candle.",
                    30, 110, 28, MusicalThrones::new,
                    option("rounds", 4, 2, 8, "Times the music stops"),
                    option("rest-ticks", 0, 0, 80, "Extra breathing space between steps")),
            DodgeSpec.of("nightlight", "The Nightlight", BLOCK, 2, Set.of(STRIKE, REPOSITION), false,
                    "Punch the lamp to drive back the dark, and dodge the long fingers that stab out of it.",
                    30, 60, 18, Nightlight::new,
                    option("active-ticks", 280, 140, 600, "How long until dawn"),
                    option("jab-ticks", 38, 30, 80, "Ticks between finger jabs")),
            DodgeSpec.of("the_maw", "The Maw", BLOCK, 2, Set.of(REPOSITION, JUMP), false,
                    "Be under the gap in the upper teeth when the jaw slams, and jump the tongue.",
                    30, 130, 30, TheMaw::new,
                    option("bites", 4, 2, 8, "Number of bites"),
                    option("rest-ticks", 0, 0, 80, "Extra breathing space between steps")),
            DodgeSpec.of("slinky_stairs", "Tumbling Stairs", BLOCK, 2, Set.of(REPOSITION), false,
                    "Flights of stairs tumble across the room. Stand where none of them will come down.",
                    30, 110, 26, SlinkyStairs::new,
                    option("flights", 4, 2, 8, "Waves of stairs"),
                    option("rest-ticks", 0, 0, 80, "Extra breathing space between steps")),
            DodgeSpec.of("sleep_paralysis", "Sleep Paralysis", BLOCK, 3, Set.of(STAND_STILL, LOOK_AWAY, REPOSITION), false,
                    "Freeze when the hag rears up, look away when she is in your face, move when hands creep under you.",
                    30, 70, 22, SleepParalysis::new,
                    option("beats", 6, 3, 12, "Number of visits"),
                    option("rest-ticks", 0, 0, 80, "Extra breathing space between steps")),
            DodgeSpec.of("black_mirror", "The Black Mirror", BLOCK, 3, Set.of(REPOSITION), false,
                    "The mirror shows which squares will burn, but swapped left to right. Cracked, it swaps front and back too.",
                    30, 110, 26, BlackMirror::new,
                    option("rounds", 5, 3, 10, "Number of reflections"),
                    option("rest-ticks", 0, 0, 80, "Extra breathing space between steps")),
            DodgeSpec.of("last_supper", "The Last Supper", BLOCK, 1, Set.of(REPOSITION, JUMP), false,
                    "Stand between the fork tines, jump the knife, and get out from under the spoon.",
                    30, 80, 20, LastSupper::new,
                    option("courses", 6, 3, 12, "Number of courses"),
                    option("rest-ticks", 0, 0, 80, "Extra breathing space between steps")));
}
