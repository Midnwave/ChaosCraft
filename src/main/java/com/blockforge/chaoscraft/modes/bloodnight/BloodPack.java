package com.blockforge.chaoscraft.modes.bloodnight;

import com.blockforge.chaoscraft.ChaosCraftPlugin;
import com.blockforge.chaoscraft.packs.SoundPack;
import com.blockforge.chaoscraft.packs.SoundPack.Sound;

import java.util.List;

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

    private static final List<Sound> SOUNDS = List.of(new Sound(STEALTH_SONG, true), new Sound(CHASE_SONG, true),
            new Sound(WARNING, true), new Sound(BIG_SCREAM, false), new Sound(NATURAL_SCREAM, false), new Sound(TELEPORT, false), new Sound(LAUGH, false));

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
