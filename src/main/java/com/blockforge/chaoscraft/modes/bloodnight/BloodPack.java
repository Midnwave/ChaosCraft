package com.blockforge.chaoscraft.modes.bloodnight;

import com.blockforge.chaoscraft.ChaosCraftPlugin;
import com.blockforge.chaoscraft.packs.SoundPack;
import com.blockforge.chaoscraft.packs.SoundPack.Sound;

import java.util.List;
import java.util.stream.Stream;

/**
 * Blood Night's resource pack, which is all sounds. The songs are not in the jar: like every other sound they are
 * files in plugins/ChaosCraft/sounds.
 */
public final class BloodPack {
    static final String NAME = "bloodnight";
    /** What players hear a sound as, in front of the name of its file. */
    static final String SOUND = "minecraft:chaoscraft.";

    static final String STEALTH_SONG = "bloodnightstealth", CHASE_SONG = "bloodnightchase", WARNING = "bloodnightwarning";
    static final String BIG_SCREAM = "bnscream", NATURAL_SCREAM = "bloodnightnaturalscream", TELEPORT = "bloodnightteleport", LAUGH = "bloodnightlaugh";
    /** These are ours and come with the plugin, see tools/bloodnight/make_sounds.py. */
    static final String HEART = "bnheart", HEART_STOPS = "bnheartstops", SHRIEK = "bnshriek", THREAD = "bnthread", STATIC = "bnstatic", NOISE = "bnnoise", NOISE_FLASH = "bnnoiseflash",
            BREATH = "bnbreath", LAUGH_BACKWARDS = "bnlaughbackwards";
    static final List<String> OURS = List.of(HEART, HEART_STOPS, SHRIEK, THREAD, STATIC, NOISE, NOISE_FLASH, BREATH, LAUGH_BACKWARDS);
    /** The first song can also begin at these parts of it, in percent: it goes on there for somebody after it has stopped for a breath. */
    static final List<Integer> GOES_ON = List.of(38, 72);

    private static final List<Sound> SOUNDS = Stream.concat(Stream.of(new Sound(STEALTH_SONG, true, GOES_ON), new Sound(CHASE_SONG, true),
            new Sound(WARNING, true), new Sound(BIG_SCREAM, false), new Sound(NATURAL_SCREAM, false), new Sound(TELEPORT, false), new Sound(LAUGH, false)),
            OURS.stream().map(name -> new Sound(name, false))).toList();

    private BloodPack() {}

    public static SoundPack of(ChaosCraftPlugin plugin) {
        return new SoundPack(plugin, BloodNightMode.TITLE, NAME, "/bloodnight", SOUNDS);
    }

    /** The name of the file a sound comes from, or null when it is none of ours. */
    static String file(String sound) {
        String name = sound.startsWith("minecraft:") ? sound : "minecraft:" + sound;
        return name.startsWith(SOUND) ? name.substring(SOUND.length()) : null;
    }
}
