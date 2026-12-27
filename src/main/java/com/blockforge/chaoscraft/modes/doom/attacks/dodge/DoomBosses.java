package com.blockforge.chaoscraft.modes.doom.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.DodgeScript;
import com.blockforge.chaoscraft.api.rig.DodgeSpec;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.function.Supplier;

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
                    option("hitbox", 3.5, 1, 12, "Height of the part players can hit, blocks")),
            fiend("scoria_crab", "Crustback, the Scoria Crab", Set.of(LURE, JUMP, REPOSITION), ScoriaCrab::new,
                    850, 2.6, "Clear its sideways dash, hug it or get behind when it claps, jump the slam's ring. "
                            + "Then stand beyond a geyser vent so it walks over it as it blows.",
                    option("vent-every", 70, 55, 100, "Ticks between one vent blowing and the next"),
                    option("crawl-speed", 0.16, 0.13, 0.2, "How fast it comes at you while the vents blow")),
            fiend("coal_mole", "Gritmaw, the Coal Mole", Set.of(STRIKE, REPOSITION, STAND_STILL), CoalMole::new,
                    800, 3.2, "Back away from its paws, run out of the tunnel's path, and freeze when it listens. "
                            + "Then whack it each time it pops out of a hole and step back before it swipes.",
                    option("whacks", 3, 2, 4, "Times it has to be whacked"),
                    option("up-ticks", 48, 36, 70, "Ticks it stays up out of a hole")),
            fiend("kiln_tortoise", "The Kiln Tortoise", Set.of(HOLD, JUMP, SNEAK), KilnTortoise::new,
                    1100, 3.5, "Jump its stamped rings, get out of the way of its shell and its chimney bombs, and "
                            + "sneak under its breath. Then crank the millstone down with your feet on the winch.",
                    option("crank-ticks", 120, 80, 170, "Ticks at the winch the millstone takes"),
                    option("bombs", 4, 3, 6, "Bombs its chimney throws, before your scorch adds to them")),
            fiend("brimstone_bombardier", "The Brimstone Bombardier", Set.of(REFLECT, JUMP, REPOSITION),
                    BrimstoneBombardier::new, 850, 2.4, "Get out from in front of its horn and its tail, step out of "
                            + "its shells and their pools, and jump its landing. When it turns its back, punch each "
                            + "bomb while it flashes white.",
                    option("returns", 3, 2, 4, "Bombs that have to be sent back"),
                    option("roll-ticks", 52, 44, 70, "Ticks a bomb rolls before it bursts")),
            fiend("tinderhorn_stag", "The Tinderhorn Stag", Set.of(GATHER, JUMP, KEEP_MOVING), TinderhornStag::new,
                    900, 4, "Get out of the way of its charge, jump its antlers as they sweep, hop the ring it stamps "
                            + "out and keep walking. Then gather every tine it sheds while it runs you down.",
                    option("tines", 5, 3, 6, "Tines that have to be gathered"),
                    option("flare-every", 60, 45, 90, "Ticks between embers flung at you while you gather")),
            fiend("cinder_hydra", "The Three-Throated Cinder", Set.of(ORDER, JUMP, REPOSITION), CinderHydra::new,
                    1000, 3.5, "Step out of line of each biting head, stand in a gap between its fans of fire, and "
                            + "jump its tail as it spins. When its heads call, punch them in the order they did.",
                    option("sequence", 4, 3, 5, "Heads that call, to be punched in order"),
                    option("roar-ticks", 16, 12, 24, "Ticks each head calls for")),
            fiend("obsidian_mantis", "The Obsidian Mantis", Set.of(UNMASK, LOOK_AWAY, SNEAK), ObsidianMantis::new,
                    900, 4.5, "Step out of the line of each scythe and out from under its pounce, look away when its "
                            + "wings open and duck when it reaps. When it springs up, break the copy that raises the "
                            + "same scythe it does.",
                    option("copies", 3, 3, 4, "Copies it leaves on the floor"),
                    option("rounds", 2, 1, 3, "Times the true copy has to be found")),
            fiend("bellows_toad", "Old Bellows", Set.of(CARRY, SNEAK, JUMP), BellowsToad::new, 950, 3,
                    "Step off the line of its tongue, get out from under it and jump the slam's ring, and duck its "
                            + "belch. When it sits open-mouthed, carry powder kegs into the yellow ring before they "
                            + "burn down.",
                    option("kegs", 2, 1, 3, "Kegs it has to swallow"),
                    option("fuse-ticks", 100, 80, 140, "Ticks a lit keg lasts")));

    /** A boss with a job, set up the way the newer ones are. */
    private static DodgeSpec fiend(String id, String name, Set<DodgeSpec.Move> moves, Supplier<DodgeScript> script,
                                   int health, double hitbox, String howTo, DodgeSpec.Option... own) {
        List<DodgeSpec.Option> options = new ArrayList<>(List.of(
                option("attacks", 5, 3, 9, "Number of attacks before it falls"),
                option("health", health, 20, 200000, "Boss health for one player, half hearts"),
                option("hitbox", hitbox, 1, 12, "Height of the part players can hit, blocks")));
        options.addAll(List.of(own));
        return DodgeSpec.of(id, name, MODEL, 3, moves, false, howTo, 30, 120, 30, script,
                options.toArray(DodgeSpec.Option[]::new));
    }
}
