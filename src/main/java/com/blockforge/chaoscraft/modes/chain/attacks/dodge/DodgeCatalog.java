package com.blockforge.chaoscraft.modes.chain.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.DodgeSpec;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import static com.blockforge.chaoscraft.api.rig.DodgeSpec.Kind.ARENA;
import static com.blockforge.chaoscraft.api.rig.DodgeSpec.Kind.BLOCK;
import static com.blockforge.chaoscraft.api.rig.DodgeSpec.Kind.MODEL;
import static com.blockforge.chaoscraft.api.rig.DodgeSpec.Move.*;
import static com.blockforge.chaoscraft.api.rig.DodgeSpec.option;

/** Every dodge attack in Chain mode, with its knobs. */
public final class DodgeCatalog {
    private DodgeCatalog() {}

    /**
     * Attacks that hold nobody in place and re-aim at their target, so the director can throw one in on
     * top of another attack.
     */
    public static final Set<String> OVERLAYS = Set.of("keyhole_portals");

    private static final List<DodgeSpec> FIRST = List.of(
            DodgeSpec.of("gallows_wheel", "Gallows Wheel", BLOCK, 2, Set.of(REPOSITION), false,
                    "Wheels with a piece missing roll down the lane. Run to each green mark before its wheel arrives.",
                    35, 100, 22, GallowsWheel::new,
                    option("wheels", 3, 1, 5, "Wheels, one after another"),
                    option("wheel-width", 4, 2, 7, "Width of the wheel"),
                    option("gap-degrees", 70, 45, 120, "Size of the missing piece")),
            DodgeSpec.of("iron_eye", "Iron Eye", BLOCK, 2, Set.of(COVER), false,
                    "An eye circles the yard and burns all it sees. Put a pillar between you and it for every glare.",
                    35, 60, 18, IronEye::new,
                    option("active-ticks", 200, 140, 500, "How long it watches"),
                    option("glare-every-ticks", 46, 30, 90, "Time between glares")),
            DodgeSpec.of("ring_ripple", "Ring Ripple", BLOCK, 1, Set.of(JUMP, SNEAK), false,
                    "Rings spread from a falling ball. Jump the orange ones, sneak under the purple ones.",
                    30, 50, 14, RingRipple::new,
                    option("rings", 3, 1, 5, "Rings each time the ball lands"),
                    option("volleys", 2, 1, 4, "Times the ball lands")),
            DodgeSpec.of("delta_vice", "Delta Vice", BLOCK, 2, Set.of(REPOSITION), false,
                    "Three blades close in a turning triangle. Slip out through a corner, before the next one drops.",
                    30, 80, 20, DeltaVice::new,
                    option("vices", 3, 2, 6, "Triangles, one after another"),
                    option("close-ticks", 80, 50, 300, "Time to close"),
                    option("corner-gap", 1.8, 1.6, 4, "Opening beside each corner")),
            DodgeSpec.of("torus_press", "Torus Press", BLOCK, 1, Set.of(REPOSITION), false,
                    "A giant iron doughnut drops inside a chain ring. Be in its hole every time.",
                    32, 120, 22, TorusPress::new,
                    option("presses", 3, 1, 6, "Times it drops")),
            DodgeSpec.of("guillotine_rhythm", "Guillotine Rhythm", BLOCK, 3, Set.of(JUMP, SNEAK), false,
                    "Jump the orange blades, sneak under the purple ones. Some change on the way.",
                    30, 70, 15, GuillotineRhythm::new,
                    option("blades", 9, 2, 16, "Number of blades")),
            DodgeSpec.of("giant_key", "Giant Key", BLOCK, 2, Set.of(JUMP), false,
                    "A double key turns and speeds up. Jump the teeth; a click means it is about to reverse.",
                    30, 60, 16, GiantKey::new,
                    option("active-ticks", 200, 140, 400, "How long it turns"),
                    option("reversals", 3, 0, 6, "Times it reverses")),
            DodgeSpec.of("tumbling_die", "Tumbling Die", BLOCK, 2, Set.of(REPOSITION), false,
                    "Hollow dice roll down the lane. Watch the open face turn and stand where it lands.",
                    30, 120, 24, TumblingDie::new,
                    option("dice", 3, 1, 5, "Dice, one after another")),
            DodgeSpec.of("keyhole_portals", "Keyhole Portals", BLOCK, 1, Set.of(REPOSITION), false,
                    "Spears cross where you are heading. When the orange lines lock, change direction.",
                    22, 60, 16, KeyholePortals::new,
                    option("shots", 5, 1, 10, "Number of volleys")),
            DodgeSpec.of("rewind_anchor", "Rewind Anchor", BLOCK, 2, Set.of(KEEP_MOVING), false,
                    "Anchors follow the path you walked seconds ago. Never cross your own trail.",
                    40, 70, 18, RewindAnchor::new,
                    option("anchors", 2, 1, 3, "Number of anchors"),
                    option("delay-ticks", 40, 20, 100, "How far behind the first follows"),
                    option("active-ticks", 170, 60, 400, "How long they hunt")),
            DodgeSpec.of("lockring", "Lockring", BLOCK, 1, Set.of(REPOSITION), false,
                    "Two rings close in, each with a turning gap. Through the inner one, then the outer one.",
                    30, 70, 20, Lockring::new,
                    option("close-ticks", 120, 80, 300, "Time to close"),
                    option("gap-degrees", 50, 35, 120, "Size of the gaps")),
            DodgeSpec.of("chain_gang", "Chain Gang", BLOCK, 3, Set.of(JUMP, SNEAK, TEAM), false,
                    "A post swings a low arm and a high arm, faster and faster. Jump orange, sneak under purple.",
                    35, 60, 16, ChainGang::new,
                    option("active-ticks", 200, 60, 400, "How long it swings"),
                    option("reversals", 2, 0, 5, "Times it reverses")),
            DodgeSpec.of("sky_orrery", "Sky Orrery", ARENA, 1, Set.of(), true,
                    "Watch the needle: it swings toward the next big threat before it arrives.",
                    20, 0, 0, SkyOrrery::new,
                    option("active-ticks", 400, 100, 2000, "How long it stays")),
            DodgeSpec.of("key_shrine", "Key Shrine", ARENA, 1, Set.of(), true,
                    "Stand in the shrine to unlock one shackle.",
                    20, 0, 0, KeyShrine::new,
                    option("active-ticks", 260, 100, 1200, "How long it stays")),
            DodgeSpec.of("rust_tide", "Rust Tide", ARENA, 2, Set.of(REPOSITION), false,
                    "Waves of rust cross the yard. Get into each sliding gap.",
                    30, 60, 18, RustTide::new,
                    option("waves", 2, 1, 4, "Number of waves"),
                    option("gap-width", 2.8, 2, 5, "Width of the gap")),
            DodgeSpec.of("furnace_vents", "Furnace Vents", ARENA, 2, Set.of(REPOSITION), false,
                    "Green tiles stay cold, the rest erupts. One green tile may be lying.",
                    32, 70, 18, FurnaceVents::new,
                    option("waves", 4, 1, 8, "Number of eruptions"),
                    option("safe-tiles", 2, 1, 6, "Cold tiles each time")),
            DodgeSpec.of("ram_gauntlet", "Ram Gauntlet", ARENA, 2, Set.of(REPOSITION), false,
                    "Battering rams swing in a row that creeps along. Stay between two of them.",
                    30, 140, 16, RamGauntlet::new,
                    option("rams", 5, 3, 9, "Number of rams"),
                    option("active-ticks", 200, 60, 600, "How long they swing")),
            DodgeSpec.of("gaoler", "The Gaoler", MODEL, 2, Set.of(JUMP, SNEAK, REPOSITION), false,
                    "Jump the orange swing, sneak under the purple one, leave the red circle. Grab the key it drops.",
                    30, 100, 20, Gaoler::new,
                    option("attacks", 6, 4, 12, "Number of attacks before it falls"),
                    option("walk-speed", 0.16, 0.05, 0.2, "Walking speed in blocks a tick (players walk 0.216)"),
                    option("health", 600, 20, 200000, "Boss health for one player, half hearts")),
            DodgeSpec.of("chain_leviathan", "Chain Leviathan", MODEL, 3, Set.of(REPOSITION, JUMP), false,
                    "Step off the ripple sideways when it stops, stay clear of where it lands, then jump the wave.",
                    30, 110, 24, ChainLeviathan::new,
                    option("breaches", 3, 1, 6, "Times it bursts out"),
                    option("health", 800, 20, 200000, "Boss health for one player, half hearts")),
            DodgeSpec.of("portcullis_colossus", "Portcullis Colossus", MODEL, 3, Set.of(JUMP, REPOSITION), false,
                    "Get out of the red circle under its fist, then jump the orange wave.",
                    34, 130, 22, PortcullisColossus::new,
                    option("slams", 4, 1, 8, "Number of slams"),
                    option("health", 900, 20, 200000, "Boss health for one player, half hearts")),
            DodgeSpec.of("prism_lighthouse", "Prism Lighthouse", ARENA, 2, Set.of(REPOSITION), false,
                    "Purple marks show where the beams will light. Then walk with the dark between them.",
                    30, 80, 18, PrismLighthouse::new,
                    option("cycles", 3, 2, 6, "Times it relights")),
            DodgeSpec.of("moon_bowler", "Moon Bowler", ARENA, 2, Set.of(REPOSITION), false,
                    "A moon is bowled at you and bounces off the wall. Get clear of both lines on the floor.",
                    30, 120, 22, MoonBowler::new,
                    option("shots", 5, 3, 10, "Number of throws")),
            DodgeSpec.of("lattice_wall", "Lattice Wall", BLOCK, 3, Set.of(REPOSITION, JUMP, SNEAK), false,
                    "Grates sweep the yard. Walk the green doorway, sneak the purple hatch, hop the orange window.",
                    30, 90, 18, LatticeWall::new),
            DodgeSpec.of("unfolding_pyramid", "Unfolding Pyramid", BLOCK, 2, Set.of(REPOSITION), false,
                    "A pyramid slams its faces down. Get into a corner between the red outlines.",
                    30, 130, 24, UnfoldingPyramid::new),
            DodgeSpec.of("binary_spheres", "Binary Spheres", BLOCK, 2, Set.of(REPOSITION, KEEP_MOVING), false,
                    "Two chained stars circle and crash together. Stay side-on: close while wide, between the red rings when they meet.",
                    30, 100, 20, BinarySpheres::new),
            DodgeSpec.of("hourglass_dome", "Hourglass Dome", BLOCK, 3, Set.of(REPOSITION, STAND_STILL), false,
                    "Step clear of the falling sand. When the glass turns over, stop dead and do not move.",
                    30, 80, 18, HourglassDome::new),
            DodgeSpec.of("walking_shadow", "Jailer's Shadow", BLOCK, 3, Set.of(KEEP_MOVING), false,
                    "Shadows move only when you look away. Watch one and keep walking away from the other.",
                    30, 100, 22, WalkingShadow::new),
            DodgeSpec.of("iron_jellyfish", "Iron Jellyfish", BLOCK, 2, Set.of(REPOSITION), false,
                    "It drifts over you trailing chains that turn and squeeze. Weave between them.",
                    30, 70, 16, IronJellyfish::new),
            DodgeSpec.of("footprint_fuse", "Footprint Fuse", ARENA, 1, Set.of(KEEP_MOVING), false,
                    "Every tile you step on erupts a moment later. Keep walking and do not double back.",
                    30, 60, 14, FootprintFuse::new),
            DodgeSpec.of("pendulum_court", "Pendulum Court", ARENA, 2, Set.of(REPOSITION), false,
                    "Slip between swinging anchors to the golden key's end before the other half blows.",
                    30, 130, 22, PendulumCourt::new),
            DodgeSpec.of("helix_tunnel", "Helix Tunnel", BLOCK, 2, Set.of(JUMP), false,
                    "A twisted tunnel bores past. Stand in the middle and skip each strand like a rope.",
                    30, 70, 16, HelixTunnel::new),
            DodgeSpec.of("crushing_walls", "Crushing Walls", BLOCK, 1, Set.of(REPOSITION), false,
                    "Two walls slam together. Be inside the green notch when they meet.",
                    32, 140, 24, CrushingWalls::new));

    /** Attacks that aim ahead of runners or keep them on a shorter leash: id, ticks ahead, share of the room. */
    private static final String SHARPENED = """
            branding_irons     28 1
            chain_leviathan    36 1
            figure_eight_flail  0 0.85
            gaoler             36 1
            iron_chess         20 1
            mind_your_ball     36 1
            pendulum_court      0 0.45
            return_to_sender    0 0.6
            slag_ferry          0 0.85
            the_tallyman       36 1
            winch_golem         0 0.75
            """;

    public static final List<DodgeSpec> ALL = all();

    private static List<DodgeSpec> all() {
        List<DodgeSpec> all = new ArrayList<>(FIRST);
        all.addAll(ChainBlocks.LIST);
        all.addAll(ChainArena.LIST);
        all.addAll(ChainBosses.LIST);
        all.addAll(ChainFiends.LIST);
        all.addAll(DodgeSpec.in(DodgeSpec.Category.DODGE,
                com.blockforge.chaoscraft.modes.chain.attacks.reflex.ChainReflex.LIST));
        all.addAll(DodgeSpec.in(DodgeSpec.Category.BLOCK_DISPLAY,
                com.blockforge.chaoscraft.modes.chain.attacks.display.ChainDisplays.LIST));
        all.addAll(DodgeSpec.in(DodgeSpec.Category.ENVIRONMENTAL,
                com.blockforge.chaoscraft.modes.chain.attacks.scenery.ChainScenery.LIST));
        all.addAll(DodgeSpec.in(DodgeSpec.Category.UNIQUE,
                com.blockforge.chaoscraft.modes.chain.attacks.unique.ChainUnique.LIST));
        all.addAll(com.blockforge.chaoscraft.modes.chain.attacks.classic.ChainClassics.LIST);
        // These stand on the ground, so they come up again ahead of a player who walks out.
        // Everything else rolls, floats, creeps or falls, and slides after them.
        List<DodgeSpec> chasing = DodgeSpec.cuttingOff(DodgeSpec.fenced(all, "lying_doors", "toll_gate"),
                "breaking_bridge", "chain_gang", "chain_shot", "clapping_pillory", "crush_chamber",
                "crushing_walls", "cut_me_loose", "drawn_and_quartered", "flash_keg", "furnace_gargoyles",
                "furnace_vents", "gaolers_hounds", "giant_key", "great_bell", "guillotine_rhythm", "hourglass_dome",
                "iron_masks", "iron_turnstile", "jailbreak", "lantern_light", "let_them_out", "lights_out",
                "lockdown_bells", "lowering_axe", "mirror_prisoner", "one_cell_each", "one_chain_one_fate",
                "one_true_key", "orbit_cage", "pendulum_court", "powder_trail", "prism_lighthouse",
                "quench_the_forge", "ram_gauntlet", "ramming_bars", "rattling_chains", "restless_gallows",
                "sentence_cells", "shell_game", "slamming_cage", "sleeping_warder", "spoon_tunnel", "tether_post",
                "tumbler_lock", "unfolding_pyramid", "wardens_hospitality", "wardens_memory", "warder_crossbows",
                "which_chain", "winch_watch");
        return DodgeSpec.sharpened(chasing, SHARPENED);
    }
}
