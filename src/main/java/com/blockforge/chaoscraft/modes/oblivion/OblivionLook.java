package com.blockforge.chaoscraft.modes.oblivion;

import com.blockforge.chaoscraft.api.hud.HudText;
import com.blockforge.chaoscraft.modes.oblivion.OblivionConfig.Text;
import com.blockforge.chaoscraft.modes.oblivion.OblivionConfig.Words;

import java.util.List;

/**
 * How the screen of Oblivion is set up.
 *
 * @param strength    how strong the static is while the song plays, 0 to 3
 * @param grainTicks  another picture of it each time so many ticks are over
 * @param seldomTicks at the beginning it cracks through each time so many ticks are over
 * @param oftenTicks  the same right before the song
 * @param outbreak    for so many ticks it is at its strongest when the song begins
 * @param timerAfter  the timer comes so many ticks after the song has begun
 * @param realTicks   for so many ticks of each second the clock can be read
 * @param flash       ticks left when it turns purple
 * @param barAfter    the health bar comes so many ticks after the song has begun
 * @param before      stands on the screen in very big letters right before the song begins
 * @param begins      the same when it does
 */
record OblivionLook(int strength, int grainTicks, int seldomTicks, int oftenTicks, int outbreak, boolean edges, boolean mark,
                    int wordTicks, int letterTicks, int timerAfter, int titleTicks, int realTicks, int flash, int barAfter, int barTicks,
                    String before, String begins, List<String> words, List<String> barWords) {

    static OblivionLook of(OblivionConfig config) {
        return new OblivionLook(config.whole(OblivionSetting.STATIC), config.whole(OblivionSetting.STATIC_TICKS),
                config.ticks(OblivionSetting.SELDOM), config.ticks(OblivionSetting.OFTEN), config.whole(OblivionSetting.OUTBREAK),
                config.on(OblivionSetting.EDGES), config.on(OblivionSetting.MARK),
                config.whole(OblivionSetting.WORD_TICKS), config.whole(OblivionSetting.LETTER_TICKS),
                config.ticks(OblivionSetting.TIMER_AFTER), config.whole(OblivionSetting.TITLE_TICKS), config.ticks(OblivionSetting.REAL_TIME), config.ticks(OblivionSetting.FLASH),
                config.ticks(OblivionSetting.BAR_AFTER), config.whole(OblivionSetting.BAR_TICKS),
                HudText.clean(config.text(Text.BEFORE)), HudText.clean(config.text(Text.BEGINS)),
                clean(config.words(Words.SCREEN)), clean(config.words(Words.BAR)));
    }

    private static List<String> clean(List<String> words) {
        return words.stream().map(HudText::clean).toList();
    }
}
