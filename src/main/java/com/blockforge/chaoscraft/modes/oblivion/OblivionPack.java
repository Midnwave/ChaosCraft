package com.blockforge.chaoscraft.modes.oblivion;

import com.blockforge.chaoscraft.ChaosCraftPlugin;
import com.blockforge.chaoscraft.packs.SoundPack;
import com.blockforge.chaoscraft.packs.SoundPack.Sound;

import java.util.List;

/** Oblivion's resource pack, which is all sounds. None of them is in the jar: they are files in plugins/ChaosCraft/sounds. */
public final class OblivionPack {
    /** What players hear a sound as, in front of the name of its file. */
    static final String SOUND = "minecraft:chaoscraft.";
    static final String BELL = "oblivionbell", TRIGGER = "obliviontrigger", SONG = "oblivion", LAUGH = "oblivionlaugh";

    private static final List<Sound> SOUNDS = List.of(new Sound(BELL, false), new Sound(TRIGGER, true), new Sound(SONG, true), new Sound(LAUGH, false));

    private OblivionPack() {}

    public static SoundPack of(ChaosCraftPlugin plugin) {
        return new SoundPack(plugin, OblivionMode.TITLE, OblivionMode.NAME, "/" + OblivionMode.NAME, SOUNDS);
    }

    /** The name of the file a sound comes from, or null when it is not one of a file. */
    static String file(String sound) {
        String name = sound.startsWith("minecraft:") ? sound : "minecraft:" + sound;
        return name.startsWith(SOUND) ? name.substring(SOUND.length()) : null;
    }
}
