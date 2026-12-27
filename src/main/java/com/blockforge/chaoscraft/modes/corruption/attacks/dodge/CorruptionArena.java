package com.blockforge.chaoscraft.modes.corruption.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.DodgeSpec;

import java.util.List;
import java.util.Set;

import static com.blockforge.chaoscraft.api.rig.DodgeSpec.Kind.ARENA;
import static com.blockforge.chaoscraft.api.rig.DodgeSpec.Move.*;
import static com.blockforge.chaoscraft.api.rig.DodgeSpec.option;

/** Environmental set pieces for everyone nearby. */
final class CorruptionArena {
    private CorruptionArena() {}

    static final List<DodgeSpec> LIST = List.of(
            DodgeSpec.of("orbital_shade", "Orbital Shade", ARENA, 2, Set.of(COVER, KEEP_MOVING), false,
                    "The core pulses and slabs circle it: walk inside a slab's shadow. When it stutters, one slab vanishes.",
                    34, 60, 18, OrbitalShade::new,
                    option("cycles", 3, 1, 6, "Times it shines"),
                    option("shine-ticks", 90, 40, 200, "How long each shine lasts"),
                    option("pulse-ticks", 10, 6, 30, "Time between pulses")),
            DodgeSpec.of("memory_leak", "Memory Leak", ARENA, 2, Set.of(STRIKE, REPOSITION), false,
                    "Punch the leaking cores from the edge of their pools before the pools get too wide.",
                    30, 60, 16, MemoryLeak::new,
                    option("cores", 3, 2, 4, "Leaking cores"),
                    option("active-ticks", 260, 120, 500, "How long they leak")),
            DodgeSpec.of("sensor_choir", "Sensor Choir", ARENA, 2, Set.of(STAND_STILL, REPOSITION), false,
                    "Hold dead still while a shriek wave passes you, then step out of the mouths that open.",
                    32, 75, 20, SensorChoir::new,
                    option("cycles", 3, 1, 6, "Songs sung"),
                    option("songs", 2, 1, 3, "Shrieks in each song")),
            DodgeSpec.of("garbage_collector", "Garbage Collector", ARENA, 2, Set.of(KEEP_MOVING, JUMP), false,
                    "Never stop moving, jump the sweeping arms, and get out from under the dumped bales.",
                    32, 60, 16, GarbageCollector::new,
                    option("beams", 2, 2, 3, "Sweeping arms"),
                    option("active-ticks", 220, 160, 500, "How long it collects"),
                    option("dump-ticks", 40, 30, 90, "Time between bales")),
            DodgeSpec.of("link_protocol", "Link Protocol", ARENA, 2, Set.of(TEAM, REPOSITION), false,
                    "SYNC: stand by your partner or your glitch copy. SPLIT: get far from them. Step off the mines too.",
                    28, 85, 24, LinkProtocol::new,
                    option("rounds", 5, 2, 9, "Checks made"),
                    option("together-blocks", 4, 3, 6, "How close counts as together")),
            DodgeSpec.of("life_grid", "Life Grid", ARENA, 3, Set.of(REPOSITION), false,
                    "Cells breed and erupt. Stand on floor with no purple shadow before each generation.",
                    28, 70, 20, LifeGrid::new,
                    option("generations", 7, 3, 14, "Generations"),
                    option("infection-percent", 24, 10, 34, "Cells alive at the start")),
            DodgeSpec.of("wormhole_relay", "Wormhole Relay", ARENA, 2, Set.of(REPOSITION), false,
                    "Shots into one colour leave its twin along that twin's arrow. Stand off every path.",
                    30, 90, 24, WormholeRelay::new,
                    option("rounds", 4, 2, 8, "Volleys"),
                    option("beams", 2, 1, 2, "Shots per volley")),
            DodgeSpec.of("last_chunk", "Last Loaded Chunk", ARENA, 2, Set.of(KEEP_MOVING), false,
                    "Only the drifting chunk is real: stay inside it. Ignore the flickering copy.",
                    34, 55, 16, LastChunk::new,
                    option("active-ticks", 240, 100, 600, "How long the world is gone"),
                    option("copies", 3, 0, 5, "Flickering copies")),
            DodgeSpec.of("packet_storm", "Packet Storm", ARENA, 2, Set.of(REPOSITION, JUMP), false,
                    "Weave between the data lanes: get round the fat packets and jump the thin bits.",
                    30, 75, 20, PacketStorm::new,
                    option("active-ticks", 260, 120, 600, "How long it streams"),
                    option("gap-blocks", 9, 7, 14, "Space between packets")),
            DodgeSpec.of("black_sun", "Black Sun", ARENA, 2, Set.of(LOOK_AWAY, WATCH, REPOSITION), false,
                    "Purple corona: look away. White corona: keep your eyes on it. Step off the rot.",
                    30, 70, 18, BlackSun::new,
                    option("phases", 6, 2, 10, "Times it changes"),
                    option("stare-ticks", 24, 12, 50, "How long each stare lasts")),
            DodgeSpec.of("error_popups", "Error Popups", ARENA, 2, Set.of(STRIKE, REPOSITION), false,
                    "Punch a window's red X to close it. No X means it is stuck: leave its square before it crashes.",
                    30, 85, 22, ErrorPopups::new,
                    option("popups", 9, 3, 16, "Windows opened"),
                    option("fill-ticks", 46, 36, 90, "How long a window takes to crash")),
            DodgeSpec.of("page_fold", "Page Fold", ARENA, 2, Set.of(REPOSITION), false,
                    "Half the floor folds up. Watch which way it falls, then get out from under it.",
                    34, 130, 30, PageFold::new,
                    option("folds", 5, 3, 9, "Times it folds"),
                    option("hang-ticks", 14, 8, 40, "How long the page hangs upright")),
            DodgeSpec.of("glitch_serpent", "Glitch Serpent", ARENA, 2, Set.of(JUMP, REPOSITION), false,
                    "Jump the dragging belly, walk under the arches, keep away from the spines.",
                    30, 75, 20, GlitchSerpent::new,
                    option("passes", 4, 2, 8, "Times it crosses"),
                    option("pause-ticks", 4, 0, 40, "Pause between crossings")),
            DodgeSpec.of("overwrite", "Overwrite", ARENA, 3, Set.of(REPOSITION), false,
                    "The print head burns each row it writes. Stand between the green marks, or behind cold print.",
                    32, 70, 18, Overwrite::new,
                    option("passes", 2, 1, 4, "Times it prints the floor"),
                    option("hot-ticks", 26, 18, 60, "How long fresh print burns")),
            DodgeSpec.of("echo_slam", "Echo Slam", ARENA, 3, Set.of(REPOSITION), false,
                    "Dodge the ringed slams and remember them: they repeat mirrored through the middle, unmarked.",
                    30, 100, 26, EchoSlam::new,
                    option("volleys", 3, 2, 6, "Volleys"),
                    option("slams", 4, 2, 7, "Slams in a volley")));
}
