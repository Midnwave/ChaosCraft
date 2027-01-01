package com.blockforge.chaoscraft.modes.oblivion;

import com.blockforge.chaoscraft.api.mode.ModeSetting;
import com.blockforge.chaoscraft.web.BossFields;
import com.blockforge.chaoscraft.web.BossFields.Kind;

import static com.blockforge.chaoscraft.web.BossFields.Kind.*;

/**
 * Every number and switch of Oblivion: where oblivion.yml keeps it, what it is called on the panel, and what it may be.
 * The file and the panel are both made from this list.
 */
public enum OblivionSetting implements ModeSetting {
    EARLY(Group.TIMES, "times.song-before-the-trigger-ends-seconds", "The song begins before the trigger sound is over (seconds)",
            "The world turns purple with its first note.", NUMBER, 0, 60, 6),
    TRIGGER(Group.TIMES, "times.trigger-seconds", "From the bell to the song (seconds)", "0 = as long as the trigger sound, less the number above.", NUMBER, 0, 600, 0),
    SONG(Group.TIMES, "times.song-seconds", "Oblivion lasts (seconds)", "From the first note of its song on. 0 = as long as the song.", NUMBER, 0, 3600, 0),
    LINE(Group.TIMES, "times.line-in-chat-seconds", "The line in chat comes after (seconds)", "From the first note of the song on.", NUMBER, 0, 3600, 20),
    LAUGH(Group.TIMES, "times.laugh-after-the-line-seconds", "It laughs so long after that line (seconds)", "So that there is time to read it.", NUMBER, 0, 60, 1.5),
    ANSWER(Group.TIMES, "times.answer-after-the-line-seconds", "Whoever was obliterated answers so long after that line (seconds)",
            "What they say is under \"chat\" in the file and on the Settings tab.", NUMBER, 0, 600, 5),
    LAUGH_LOUD(Group.TIMES, "sounds.laugh-loudness", "How loud it laughs (1-20)",
            "1 = as loud as the file is. With each step more it is played once more at the same time, until the song can hardly be heard next to it. The song goes on.", WHOLE, 1, 20, 10),
    FLASH(Group.TIMES, "timer-hud.flash-threshold-seconds", "The time on the screen turns purple at (seconds left)", "Until then it is white.", WHOLE, 0, 600, 10),

    STATIC(Group.SCREEN, "screen.static-while-the-song-plays", "Static while the song plays (0-3)", "0 = none, 3 = as much as in Armageddon.", WHOLE, 0, 3, 1),
    STATIC_TICKS(Group.SCREEN, "screen.static-ticks", "The static changes every", "Another picture of it each time. Longer = it flickers slower.", TICKS, 1, 20, 2),
    SELDOM(Group.SCREEN, "screen.cracks-at-first-seconds", "Right after the bell the static cracks through every (seconds)", "From then on more and more often.", NUMBER, 0.2, 60, 6),
    OFTEN(Group.SCREEN, "screen.cracks-at-last-seconds", "Right before the song it does every (seconds)", "Less = more flashing.", NUMBER, 0.2, 60, 0.9),
    NOISE(Group.SCREEN, "screen.noise", "How loud the white noise of those cracks is (0-1)", "0 = none.", NUMBER, 0, 1, 0.3),
    OUTBREAK(Group.SCREEN, "screen.outbreak-ticks", "When the song begins the static is at its strongest for", "The big question mark is there just as long.", TICKS, 0, 600, 60),
    EDGES(Group.SCREEN, "screen.purple-edges", "Purple creeps in from the edges of the screen", "In the last part of the trigger, when the song begins and while it laughs.", true),
    MARK(Group.SCREEN, "screen.big-question-mark", "A big question mark shows up", "When the song begins, and a few times while it laughs.", true),
    WORD_TICKS(Group.SCREEN, "screen.word-ticks", "The flashing words change every", "In the trigger there are fewer of them.", TICKS, 3, 200, 14),
    LETTER_TICKS(Group.SCREEN, "screen.letter-ticks", "Capital and small letters are mixed up again every", "In all words on the screen.", TICKS, 1, 100, 2),
    TIMER_AFTER(Group.SCREEN, "screen.timer-after-seconds", "The timer comes after (seconds)",
            "From the first note of the song on. 0 = together with it, 6 = when the trigger sound is over.", NUMBER, 0, 3600, 6),
    TITLE_TICKS(Group.SCREEN, "screen.title-ticks", "The title of the timer flickers every", "It jumps between four pictures of the name.", TICKS, 1, 100, 3),
    REAL_TIME(Group.SCREEN, "screen.real-time-seconds", "The clock can be read for (seconds)", "At the start of each second. 1 = always.", NUMBER, 0, 1, 0.25),
    BAR_AFTER(Group.SCREEN, "screen.health-bar-after-seconds", "The health bar comes after (seconds)",
            "From the first note of the song on. 0 = together with it, 6 = when the trigger sound is over.", NUMBER, 0, 3600, 6),
    BAR_TICKS(Group.SCREEN, "screen.bar-ticks", "The words on the health bar change every", "1 tick = another one all the time, as in Blood Night.", TICKS, 1, 200, 1),

    MIDNIGHT(Group.AROUND, "around.midnight", "It is the middle of the night while the song plays", "Time and weather of the world are put back afterwards.", true),
    SPREAD(Group.AROUND, "around.corruption.enabled", "The ground around the players turns dark purple",
            "Everybody only sees that on their own screen. Nothing in the world changes, and whatever somebody hits or uses is right again at once.", true),
    SPREAD_REACH(Group.AROUND, "around.corruption.blocks-away", "That reaches so far around each player (blocks)", "It follows them when they walk away.", WHOLE, 4, 32, 18),
    SPREAD_MOST(Group.AROUND, "around.corruption.most-blocks", "At most so many blocks for each player", "After that the oldest ones turn back. Less is easier on slow computers.", WHOLE, 0, 5000, 1200),
    SPREAD_SPEED(Group.AROUND, "around.corruption.blocks-per-second", "So many blocks a second right before the song", "It begins slowly with the bell.", WHOLE, 1, 400, 100),
    DUST(Group.AROUND, "around.purple-dust", "How much purple dust is in the air (0-5)", "1 = as made, 0 = none. Less is easier on slow computers.", NUMBER, 0, 5, 1);

    private static final class Group {
        static final String TIMES = "The times and the laugh";
        static final String SCREEN = "The purple screen";
        static final String AROUND = "Around the players";
    }

    private final BossFields.Field field;

    OblivionSetting(String group, String path, String label, String help, boolean on) {
        this(group, path, label, help, SWITCH, 0, 1, on ? 1 : 0);
    }

    OblivionSetting(String group, String path, String label, String help, Kind kind, double min, double max, double usual) {
        this.field = new BossFields.Field(group, path, label, help, kind, min, max, usual, null);
    }

    @Override
    public BossFields.Field field() {
        return field;
    }
}
