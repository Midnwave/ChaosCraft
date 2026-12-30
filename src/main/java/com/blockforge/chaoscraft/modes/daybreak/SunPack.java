package com.blockforge.chaoscraft.modes.daybreak;

import com.blockforge.chaoscraft.ChaosCraftPlugin;
import com.blockforge.chaoscraft.packs.SoundPack;
import com.blockforge.chaoscraft.packs.SoundPack.Sound;

import java.util.List;

/**
 * Daybreak's resource pack: the drawn sun from the jar, and the music when the server has it. The music
 * is not in the jar; it is daybreak.ogg and daybreakprepare.ogg in plugins/ChaosCraft/sounds.
 */
public final class SunPack {
    static final String NAME = "daybreak";
    /** The song of the day, and the music while preparing. */
    private static final List<Sound> SONGS = List.of(new Sound("daybreak", true), new Sound("daybreakprepare", true));

    private SunPack() {}

    public static SoundPack of(ChaosCraftPlugin plugin) {
        return new SoundPack(plugin, "Daybreak", NAME, "/daybreak", SONGS);
    }
}
