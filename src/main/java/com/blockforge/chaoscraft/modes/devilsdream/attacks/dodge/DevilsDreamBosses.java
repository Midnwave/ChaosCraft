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
                    120, 30, 1000, 4.5, ChaosSovereign::new));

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
