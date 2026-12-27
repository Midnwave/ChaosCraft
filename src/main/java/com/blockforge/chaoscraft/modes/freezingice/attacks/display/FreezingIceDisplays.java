package com.blockforge.chaoscraft.modes.freezingice.attacks.display;

import com.blockforge.chaoscraft.api.rig.DodgeSpec;

import java.util.List;
import java.util.Set;

import static com.blockforge.chaoscraft.api.rig.DodgeSpec.Kind.BLOCK;
import static com.blockforge.chaoscraft.api.rig.DodgeSpec.Move.*;
import static com.blockforge.chaoscraft.api.rig.DodgeSpec.option;

/** This mode's block display attacks: big structures that strike. */
public final class FreezingIceDisplays {
    private FreezingIceDisplays() {}

    public static final List<DodgeSpec> LIST = List.of(
            DodgeSpec.of("antler_totem", "Totem of Antlers", BLOCK, 3, Set.of(ORDER, JUMP), false,
                    "Watch which skulls light up, then punch them in that order while hopping the sweeping antler.",
                    30, 110, 26, AntlerTotem::new,
                    option("skulls", 4, 3, 6, "Skulls to punch in order"),
                    option("hits", 1, 1, 3, "Punches each skull takes"),
                    option("arms", 1, 1, 2, "Antlers sweeping")),
            DodgeSpec.of("dead_lighthouse", "Dead Lighthouse", BLOCK, 2, Set.of(CARRY, JUMP, REPOSITION), false,
                    "Carry the embers to the lighthouse door, hopping its cold beam and leaving the spray's marks.",
                    30, 100, 24, DeadLighthouse::new,
                    option("embers", 2, 1, 3, "Embers to carry"),
                    option("beams", 1, 1, 2, "Beams sweeping"),
                    option("spray-gap", 48, 30, 90, "Ticks between bursts of spray")),
            DodgeSpec.of("frost_hearse", "The Frost Hearse", BLOCK, 3, Set.of(LURE, REPOSITION), false,
                    "Stand behind a gravestone so the charging hearse smashes into it. Break enough of them.",
                    30, 130, 30, FrostHearse::new,
                    option("crashes", 2, 2, 3, "Crashes needed"),
                    option("charge-speed", 0.9, 0.6, 1.2, "Speed of the charge")),
            DodgeSpec.of("frozen_mourners", "The Frozen Mourners", BLOCK, 2, Set.of(UNMASK, JUMP), false,
                    "One hooded statue breathes. Strike that one, and hop the rings the others wail out.",
                    30, 100, 24, FrozenMourners::new,
                    option("statues", 5, 3, 6, "Statues"),
                    option("rounds", 3, 2, 4, "Times to find the living one"),
                    option("ring-gap", 48, 32, 90, "Ticks between wailing rings")),
            DodgeSpec.of("rime_nest", "The Rime Widow's Nest", BLOCK, 2, Set.of(STRIKE, REPOSITION), false,
                    "Burst every egg sac while stepping out from under the spider's stabbing legs.",
                    30, 110, 26, RimeNest::new,
                    option("sacs", 4, 3, 6, "Egg sacs"),
                    option("sac-health", 2, 1, 4, "Punches each sac takes"),
                    option("stab-gap", 26, 16, 50, "Ticks between stabs")),
            DodgeSpec.of("hoarfrost_skull", "Skull of the Hoarfrost Wyrm", BLOCK, 3, Set.of(REFLECT, REPOSITION),
                    false, "Punch the frost orbs back into the skull, and step out of the cone it breathes.",
                    30, 110, 26, HoarfrostSkull::new,
                    option("returns", 3, 2, 4, "Orbs to send back"),
                    option("flight-ticks", 46, 34, 64, "Ticks an orb takes to arrive")),
            DodgeSpec.of("shattered_glass", "The Shattered Winter Glass", BLOCK, 2, Set.of(GATHER, REPOSITION), false,
                    "Gather the mirror's shards. It fires at you and at your mirror image, so do not stand in either.",
                    30, 90, 22, ShatteredGlass::new,
                    option("shards", 6, 4, 8, "Shards to gather"),
                    option("beam-gap", 48, 36, 80, "Ticks between the mirrored beams")),
            DodgeSpec.of("dead_sun_stone", "The Dead Sun Stone", BLOCK, 2, Set.of(HOLD, REPOSITION), false,
                    "Stay on the sundial until the sun burns, stepping out of each quarter as it darkens.",
                    30, 100, 24, DeadSunStone::new,
                    option("charge-ticks", 160, 90, 260, "Ticks of standing it needs"),
                    option("shadow-gap", 42, 34, 70, "Ticks between shadows")),
            DodgeSpec.of("cold_chandelier", "The Cold Chandelier", BLOCK, 2, Set.of(SNEAK, REPOSITION, JUMP), false,
                    "Sneak under its high swing, step out of the low one, leave its mark and hop the splinters.",
                    30, 120, 28, ColdChandelier::new,
                    option("rounds", 3, 2, 5, "Swings and falls")),
            DodgeSpec.of("drowned_skipping", "Skipping with the Drowned", BLOCK, 2, Set.of(JUMP, KEEP_MOVING), false,
                    "Jump the chain every time it sweeps the ice, and stay between the frozen lines.",
                    30, 80, 20, DrownedSkipping::new,
                    option("verses", 3, 2, 5, "Verses of the rhyme"),
                    option("turns", 4, 3, 6, "Turns of the chain in each"),
                    option("turn-ticks", 36, 30, 48, "Ticks for one turn")),
            DodgeSpec.of("frozen_sleeper", "The Sleeper Under Snow", BLOCK, 3, Set.of(KEEP_MOVING, REPOSITION, JUMP),
                    false, "Pull away as he breathes in, hop his snore and get out of the line of each blast.",
                    30, 120, 28, SleeperHead::new,
                    option("breaths", 3, 2, 5, "Breaths he takes")),
            DodgeSpec.of("two_faced_idol", "The Two-Faced Idol", BLOCK, 2, Set.of(WATCH, REPOSITION, JUMP), false,
                    "Blue eyes freeze the half it looks at, red eyes the half behind it. Cross over, then hop the stamp.",
                    30, 100, 24, TwoFacedIdol::new,
                    option("turns", 6, 4, 9, "Times it turns"),
                    option("read-ticks", 40, 32, 70, "Ticks to read its eyes")),
            DodgeSpec.of("winter_crown", "The Winter King's Crown", BLOCK, 2, Set.of(REPOSITION, JUMP), false,
                    "Leave through the gap before the crown draws shut, then hop the burst.",
                    30, 110, 26, ClosingCrown::new,
                    option("crowns", 3, 2, 5, "Crowns that fall"),
                    option("gap-width", 1.1, 0.8, 1.5, "Width of the gap, radians")),
            DodgeSpec.of("headsman_gallery", "The Headsman's Gallery", BLOCK, 2, Set.of(WATCH, REPOSITION), false,
                    "The blades winched up and lit red fall together. Stand under one that stays hanging.",
                    30, 130, 30, HeadsmanGallery::new,
                    option("rounds", 5, 3, 8, "Drops"),
                    option("safe-lanes", 1, 1, 2, "Blades that stay up")),
            DodgeSpec.of("wailing_graves", "The Wailing Graves", BLOCK, 2, Set.of(COVER, REPOSITION), false,
                    "Put a tomb between you and the banshee before she screams. Each tomb works once.",
                    30, 110, 26, WailingGraves::new,
                    option("screams", 4, 3, 6, "Screams"))
    );
}
