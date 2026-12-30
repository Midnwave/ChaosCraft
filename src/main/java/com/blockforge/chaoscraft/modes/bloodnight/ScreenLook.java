package com.blockforge.chaoscraft.modes.bloodnight;

import com.blockforge.chaoscraft.modes.bloodnight.BloodConfig.Words;

import java.util.List;

/**
 * How the screen of a Blood Night is set up.
 *
 * @param grainTicks    another picture of the static each time so many ticks are over
 * @param realTicks     for so many ticks of each second the clock can be read
 * @param flash         ticks left when it turns red
 * @param teleportTicks how long the pictures are up while it teleports
 * @param solid         nothing can be seen through them
 * @param barWhileItSearches its health bar is not only there during the chase
 */
record ScreenLook(int grainTicks, int wordTicks, int titleTicks, int barTicks, int realTicks, int flash, int teleportTicks,
                  boolean solid, boolean barWhileItSearches, List<HudWord> words, List<HudWord> barWords, List<HudWord> teleportWords) {
    /** For the pictures while it teleports when their sound is not there. */
    private static final int WITHOUT_SOUND = 50;
    /** It comes closer twice in that time, so there has to be some of it. */
    private static final int LEAST = 12;

    static ScreenLook of(BloodConfig config) {
        double teleport = config.number(BloodSetting.TELEPORT_SCREEN);
        if (teleport <= 0) teleport = config.seconds(BloodConfig.Text.TELEPORT);
        return new ScreenLook(config.whole(BloodSetting.STATIC_TICKS), config.whole(BloodSetting.WORD_TICKS), config.whole(BloodSetting.TITLE_TICKS),
                config.whole(BloodSetting.BAR_TICKS), config.ticks(BloodSetting.REAL_TIME), config.ticks(BloodSetting.FLASH),
                teleport <= 0 ? WITHOUT_SOUND : Math.max(LEAST, (int) Math.round(teleport * 20)),
                config.on(BloodSetting.TELEPORT_SOLID), config.on(BloodSetting.EARLY_BAR),
                config.words(Words.SCREEN), config.words(Words.BAR), config.words(Words.TELEPORT));
    }
}
