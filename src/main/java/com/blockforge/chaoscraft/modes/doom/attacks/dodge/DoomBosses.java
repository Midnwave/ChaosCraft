package com.blockforge.chaoscraft.modes.doom.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.DodgeSpec;

import java.util.List;
import java.util.Set;

import static com.blockforge.chaoscraft.api.rig.DodgeSpec.Kind.MODEL;
import static com.blockforge.chaoscraft.api.rig.DodgeSpec.Move.*;
import static com.blockforge.chaoscraft.api.rig.DodgeSpec.option;

/** ModelEngine bosses that players can hit and kill. */
final class DoomBosses {
    private DoomBosses() {}

    static final List<DodgeSpec> LIST = List.of(
            DodgeSpec.of("laval_overlord", "The Laval Overlord", MODEL, 3, Set.of(JUMP, SNEAK, REPOSITION), false,
                    "Step off his slams and magma, hop the low fire and duck the purple, and punch him between moves.",
                    30, 130, 36, LavalOverlord::new,
                    option("attacks", 6, 3, 12, "Number of attacks before it falls"),
                    option("pool-seconds", 3.5, 1.5, 6, "How long its magma pools burn"),
                    option("health", 1600, 20, 200000, "Boss health for one player, half hearts"),
                    option("hitbox", 6, 1, 12, "Height of the part players can hit, blocks")),
            DodgeSpec.of("quake_golem", "Quake Golem", MODEL, 2, Set.of(JUMP, SNEAK, REPOSITION), false,
                    "Be on the other half when a fist lands, hop or duck its torrent and jump the quake rings.",
                    30, 100, 30, QuakeGolem::new,
                    option("attacks", 6, 3, 12, "Number of attacks before it falls"),
                    option("fist-reach", 8.5, 7, 10, "How far its fists reach"),
                    option("health", 900, 20, 200000, "Boss health for one player, half hearts"),
                    option("hitbox", 5, 1, 12, "Height of the part players can hit, blocks")),
            DodgeSpec.of("cursed_wyrm", "The Cursed Wyrm", MODEL, 3, Set.of(JUMP, REPOSITION, LOOK_AWAY), false,
                    "Hop its raking fire and tail, get clear of meteors and its dive, and look away when it curses.",
                    30, 130, 34, CursedWyrm::new,
                    option("attacks", 5, 3, 12, "Number of attacks before it falls"),
                    option("meteor-size", 2.1, 1.6, 2.5, "Size of each meteor strike"),
                    option("health", 1400, 20, 200000, "Boss health for one player, half hearts"),
                    option("hitbox", 3.5, 1, 12, "Height of the part players can hit, blocks")),
            DodgeSpec.of("magma_raptor", "Magma Raptor", MODEL, 2, Set.of(JUMP, REPOSITION), false,
                    "Sidestep its pounce and pecks, jump its kicks and swap geyser squares when it screeches.",
                    30, 90, 26, MagmaRaptor::new,
                    option("attacks", 5, 3, 12, "Number of attacks before it falls"),
                    option("geyser-size", 1.7, 1.3, 2.1, "Size of each geyser"),
                    option("health", 700, 20, 200000, "Boss health for one player, half hearts"),
                    option("hitbox", 3, 1, 12, "Height of the part players can hit, blocks")),
            DodgeSpec.of("ash_imp", "Ash Imp", MODEL, 2, Set.of(JUMP, SNEAK, REPOSITION), false,
                    "Step aside when it blinks behind you, duck then hop its breath and stand cornerwise to its bombs.",
                    28, 75, 25, AshImp::new,
                    option("attacks", 5, 3, 12, "Number of attacks before it falls"),
                    option("cross-width", 1.4, 1.0, 1.9, "Width of the bomb bursts"),
                    option("health", 500, 20, 200000, "Boss health for one player, half hearts"),
                    option("hitbox", 2.6, 1, 12, "Height of the part players can hit, blocks")),
            DodgeSpec.of("cinder_king", "The Cinder King", MODEL, 3, Set.of(JUMP, REPOSITION), false,
                    "Get out of his charge and punish him while he reels, change sides for each punch and jump the pound.",
                    30, 130, 36, CinderKing::new,
                    option("attacks", 5, 3, 12, "Number of attacks before it falls"),
                    option("whirl-reach", 9.9, 7, 11, "How far its whirling stones swing out"),
                    option("health", 1200, 20, 200000, "Boss health for one player, half hearts"),
                    option("hitbox", 4, 1, 12, "Height of the part players can hit, blocks")),
            DodgeSpec.of("ash_marauder", "The Ash Marauder", MODEL, 3, Set.of(JUMP, SNEAK, REPOSITION), false,
                    "Cross over between slashes, duck the high crescent, hop the low one and find the gap in the pillars.",
                    30, 120, 33, AshMarauder::new,
                    option("attacks", 5, 3, 12, "Number of attacks before it falls"),
                    option("pillar-gap", 1.1, 0.95, 1.6, "Width of the way out of the pillars"),
                    option("health", 1000, 20, 200000, "Boss health for one player, half hearts"),
                    option("hitbox", 3.5, 1, 12, "Height of the part players can hit, blocks")));
}
