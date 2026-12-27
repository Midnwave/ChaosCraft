package com.blockforge.chaoscraft.modes.devilsdream.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.DodgeSpec;

import java.util.List;
import java.util.Set;

import static com.blockforge.chaoscraft.api.rig.DodgeSpec.Kind.ARENA;
import static com.blockforge.chaoscraft.api.rig.DodgeSpec.Move.*;
import static com.blockforge.chaoscraft.api.rig.DodgeSpec.option;

/** Environmental set pieces for everyone nearby. */
final class DevilsDreamArena {
    private DevilsDreamArena() {}

    static final List<DodgeSpec> LIST = List.of(
            DodgeSpec.of("teeth_rain", "Rain of Teeth", ARENA, 2, Set.of(COVER, REPOSITION), false,
                    "Be under a drifting canopy bed for each downpour. The shaking bed collapses right after it.",
                    36, 110, 26, TeethRain::new,
                    option("downpours", 5, 2, 10, "Number of downpours"),
                    option("rest-ticks", 0, 0, 80, "Extra breathing space between steps")),
            DodgeSpec.of("devils_gambit", "Devil's Gambit", ARENA, 3, Set.of(REPOSITION), false,
                    "His chess pieces strike the squares they could move to. Stand where none of them can.",
                    34, 85, 24, DevilsGambit::new,
                    option("turns", 6, 3, 12, "Number of moves"),
                    option("rest-ticks", 0, 0, 80, "Extra breathing space between steps")),
            DodgeSpec.of("ritual_of_wax", "Ritual of Wax", ARENA, 3, Set.of(STRIKE, REPOSITION), false,
                    "Avoid the burning lines at each chant, and punch candles out before the last one.",
                    30, 85, 24, RitualOfWax::new,
                    option("chants", 7, 4, 12, "Number of chants"),
                    option("relight-ticks", 220, 150, 600, "How long a candle stays out")),
            DodgeSpec.of("furniture_storm", "Furniture Storm", ARENA, 2, Set.of(JUMP, SNEAK, REPOSITION), false,
                    "Jump the clocks on the floor, duck the chandeliers, walk round the wardrobes.",
                    34, 60, 20, FurnitureStorm::new,
                    option("active-ticks", 240, 100, 600, "How long it blows"),
                    option("wardrobes", 3, 1, 3, "Wardrobes flying round")),
            DodgeSpec.of("funeral_train", "Funeral Train", ARENA, 2, Set.of(REPOSITION, JUMP), false,
                    "Signal lamps show which rails are taken. Change rails, and jump the loose coffins.",
                    30, 110, 28, FuneralTrain::new,
                    option("trains", 5, 2, 10, "Number of funerals"),
                    option("rest-ticks", 0, 0, 80, "Extra breathing space between steps")),
            DodgeSpec.of("phonograph", "The Phonograph", ARENA, 2, Set.of(KEEP_MOVING, STAND_STILL, JUMP), false,
                    "Never stand still while it plays, hop the bass notes, and freeze when the needle lifts.",
                    30, 70, 20, Phonograph::new,
                    option("verses", 3, 1, 6, "Number of verses"),
                    option("rest-ticks", 0, 0, 80, "Extra breathing space between steps")),
            DodgeSpec.of("jury_of_masks", "Jury of Masks", ARENA, 3, Set.of(WATCH, JUMP, REPOSITION), false,
                    "Keep your eyes on the mask that accuses you, jump the gavel's shock, leave the verdict's mark.",
                    30, 70, 22, JuryOfMasks::new,
                    option("charges", 6, 3, 12, "Number of accusations"),
                    option("rest-ticks", 0, 0, 80, "Extra breathing space between steps")),
            DodgeSpec.of("damned_carousel", "Carousel of the Damned", ARENA, 2, Set.of(JUMP, SNEAK), false,
                    "Hop the mounts that gallop low and duck the ones that leap high.",
                    36, 60, 18, Carousel::new,
                    option("active-ticks", 220, 100, 600, "How long it turns"),
                    option("horses", 6, 3, 6, "Horses on the outer ring")),
            DodgeSpec.of("listening_dark", "The Listening Dark", ARENA, 2, Set.of(STAND_STILL, REPOSITION), false,
                    "Do not move at all inside the drifting dark. Outside it, keep clear of the falling skulls.",
                    30, 85, 24, ListeningDark::new,
                    option("active-ticks", 280, 120, 600, "How long it listens"),
                    option("skull-ticks", 30, 20, 80, "Ticks between skulls")),
            DodgeSpec.of("ceiling_press", "The Lowering Ceiling", ARENA, 2, Set.of(SNEAK, REPOSITION), false,
                    "Get out from under the spikes, then duck under the bare beams.",
                    32, 130, 30, CeilingPress::new,
                    option("presses", 5, 2, 9, "Number of presses"),
                    option("rest-ticks", 0, 0, 80, "Extra breathing space between steps")),
            DodgeSpec.of("hypnosis_spiral", "Hypnosis", ARENA, 2, Set.of(KEEP_MOVING, JUMP), false,
                    "Walk round between the turning arms of the spiral and jump its pulses.",
                    36, 55, 18, HypnosisSpiral::new,
                    option("active-ticks", 260, 120, 600, "How long it turns"),
                    option("pulse-ticks", 50, 36, 100, "Ticks between pulses")),
            DodgeSpec.of("bleeding_moon", "The Bleeding Moon", ARENA, 2, Set.of(LOOK_AWAY, REPOSITION), false,
                    "Do not look at the moon while its eye is open. Step out from under its tears.",
                    30, 60, 20, BleedingMoon::new,
                    option("active-ticks", 280, 120, 600, "How long it stays up"),
                    option("open-ticks", 40, 22, 80, "How long the eye stays open")),
            DodgeSpec.of("rocking_horse", "The Rocking Horse", ARENA, 2, Set.of(SNEAK, REPOSITION), false,
                    "Stay wide of the runners and the nodding head, or duck under its belly.",
                    32, 140, 32, RockingHorse::new,
                    option("passes", 3, 1, 6, "Times it rocks across"),
                    option("rest-ticks", 0, 0, 80, "Extra breathing space between steps")),
            DodgeSpec.of("spinning_top", "The Devil's Top", ARENA, 1, Set.of(KEEP_MOVING, JUMP), false,
                    "Keep ahead of the top, do not cross its burning line, and hop its skirt of sparks.",
                    30, 70, 20, SpinningTop::new,
                    option("active-ticks", 260, 120, 600, "How long it spins"),
                    option("spark-ticks", 46, 34, 100, "Ticks between skirts of sparks")),
            DodgeSpec.of("devils_roulette", "Devil's Roulette", ARENA, 2, Set.of(REPOSITION, JUMP), false,
                    "Leave the colour the lamp names before it burns, and jump the rolling skull.",
                    32, 100, 26, DevilsRoulette::new,
                    option("spins", 5, 2, 10, "Number of spins"),
                    option("rest-ticks", 0, 0, 80, "Extra breathing space between steps")));
}
