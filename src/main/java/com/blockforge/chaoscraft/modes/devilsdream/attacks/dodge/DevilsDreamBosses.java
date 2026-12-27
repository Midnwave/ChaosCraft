package com.blockforge.chaoscraft.modes.devilsdream.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.DodgeScript;
import com.blockforge.chaoscraft.api.rig.DodgeSpec;

import java.util.List;
import java.util.Set;
import java.util.function.Supplier;

import static com.blockforge.chaoscraft.api.rig.DodgeSpec.Kind.MODEL;
import static com.blockforge.chaoscraft.api.rig.DodgeSpec.Move.*;
import static com.blockforge.chaoscraft.api.rig.DodgeSpec.option;

/** Boss fights: ModelEngine figures that players can hit and kill. */
final class DevilsDreamBosses {
    private DevilsDreamBosses() {}

    static final List<DodgeSpec> LIST = List.of(
            boss("reaper_of_sleep", "Reaper of Sleep", 3, Set.of(JUMP, SNEAK, REPOSITION),
                    "Jump the low reap, duck the spin, step between the soul waves and out of the leap.",
                    90, 24, 700, 4, SleepReaper::new),
            boss("nightmare_clockmaker", "The Nightmare Clockmaker", 3, Set.of(JUMP, SNEAK, STAND_STILL, REPOSITION),
                    "Jump the low hand, duck the high one, freeze when time stops, and dodge the alarms.",
                    85, 22, 650, 4, NightmareClockmaker::new),
            boss("toybox_mimic", "The Toybox Mimic", 2, Set.of(STRIKE, JUMP, SNEAK, REPOSITION),
                    "Get out from under its hops and toys, jump then duck its tongue, and break the key it spits out.",
                    75, 20, 550, 3, ToyboxMimic::new),
            boss("night_matron", "The Night Matron", 3, Set.of(SNEAK, JUMP, REPOSITION, LOOK_AWAY),
                    "Duck her censer, jump her rosary, weave the candles and never look at her veil.",
                    90, 24, 700, 4.5, NightMatron::new),
            boss("twin_sinners", "The Twin Sinners", 3, Set.of(REPOSITION, JUMP, WATCH, LOOK_AWAY),
                    "Change sides as they cut, skip their rope, watch the white sister and never the red one.",
                    95, 26, 800, 4, TwinSinners::new),
            boss("masked_host", "The Masked Host", 3, Set.of(JUMP, SNEAK, REPOSITION, LOOK_AWAY),
                    "Jump and duck the cane, leave the maw, turn from the mask and slip through the curtains.",
                    100, 26, 800, 5, MaskedHost::new),
            boss("chaos_sovereign", "The Chaos Sovereign", 3, Set.of(SNEAK, JUMP, REPOSITION, STRIKE),
                    "Step off the claws and rocks, duck then jump its breath, and break its heart in time.",
                    120, 30, 1000, 4.5, ChaosSovereign::new),
            night("wardrobe_dweller", "What Lives in the Wardrobe", Set.of(HOLD, SNEAK, JUMP, REPOSITION),
                    "Duck then jump its hanger arms, clear its doors and mothballs, and hold the moonbeam until it burns.",
                    110, 28, 900, 4.5, Wardrobe::new,
                    option("moonbeams", 2, 1, 3, "Moonbeams to hold before it gives way")),
            night("dream_glutton", "The Dream Glutton", Set.of(CARRY, JUMP, REPOSITION, KEEP_MOVING),
                    "Jump its ripples, get out from under its belly, keep moving when it yawns, and carry nightmares into its mouth.",
                    110, 28, 950, 4, DreamGlutton::new,
                    option("nightmares", 2, 1, 3, "Nightmares to feed it")),
            night("tooth_collector", "The Tooth Collector", Set.of(GATHER, SNEAK, JUMP, REPOSITION),
                    "Step off the pliers, duck the sack, jump the floss, dodge the chattering teeth, and gather what it drops.",
                    105, 27, 850, 4.5, ToothCollector::new,
                    option("teeth", 5, 3, 6, "Teeth to gather")),
            night("night_porter", "The Night Porter", Set.of(ORDER, SNEAK, JUMP, REPOSITION, STAND_STILL),
                    "Slip its doors, jump the keys, freeze when it knocks, duck the bell, and ring the call bells in order.",
                    110, 28, 850, 4, NightPorter::new,
                    option("bells", 4, 3, 5, "Call bells to ring in order")),
            night("unblinking_owl", "The Owl That Never Blinks", Set.of(REFLECT, SNEAK, JUMP, REPOSITION, LOOK_AWAY),
                    "Clear its swoop, duck the gale, look away from the third eye, and punch its lobbed eyes back.",
                    105, 27, 800, 4.5, UnblinkingOwl::new,
                    option("returns", 3, 2, 5, "Eyes to punch back into it")),
            night("unmade_bed", "The Unmade Bed", Set.of(STRIKE, JUMP, SNEAK, REPOSITION),
                    "Get out from under it, step between the spring rings, duck the blanket, and punch its springs back in.",
                    115, 29, 950, 3.5, UnmadeBed::new,
                    option("springs", 4, 3, 6, "Springs that burst out")),
            night("wick_stag", "The Wick Stag", Set.of(UNMASK, SNEAK, JUMP, REPOSITION, WATCH),
                    "Leave its charge, duck the antlers, jump the wax, keep watching it, and strike the shadow that is real.",
                    110, 28, 800, 4.5, WickStag::new,
                    option("shadows", 4, 3, 5, "Stags standing in the dark")),
            night("sleepwalker", "The Sleepwalker", Set.of(LURE, JUMP, SNEAK, REPOSITION),
                    "Dodge its arms, jump then duck its snores, stand between the flames, and make it walk into a bed.",
                    120, 30, 950, 5, Sleepwalker::new,
                    option("beds", 2, 1, 3, "Beds it has to trip over")));

    /** The bosses with a job: it shares their health and length options, plus one of their own. */
    private static DodgeSpec night(String id, String name, Set<DodgeSpec.Move> moves, String howTo, double damage,
                                   double percent, double health, double hitbox, Supplier<DodgeScript> script,
                                   DodgeSpec.Option job) {
        return DodgeSpec.of(id, name, MODEL, 3, moves, false, howTo, 30, damage, percent, script,
                option("health", health, 20, 200000, "Boss health for one player, half hearts"),
                option("hitbox", hitbox, 1, 12, "Height of the part players can hit, blocks"),
                option("attacks", 5, 3, 9, "Moves it makes before it leaves, the job included"),
                job);
    }

    private static DodgeSpec boss(String id, String name, int tier, Set<DodgeSpec.Move> moves, String howTo,
                                  double damage, double percent, double health, double hitbox,
                                  Supplier<DodgeScript> script) {
        return DodgeSpec.of(id, name, MODEL, tier, moves, false, howTo, 30, damage, percent, script,
                option("health", health, 20, 200000, "Boss health for one player, half hearts"),
                option("hitbox", hitbox, 1, 12, "Height of the part players can hit, blocks"),
                option("rounds", 2, 1, 3, "Times it goes through all its moves"),
                option("walk-speed", 1.0, 0.4, 2.0, "How fast it walks"));
    }
}
