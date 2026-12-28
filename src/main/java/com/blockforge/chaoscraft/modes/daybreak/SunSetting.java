package com.blockforge.chaoscraft.modes.daybreak;

import com.blockforge.chaoscraft.web.BossFields;
import com.blockforge.chaoscraft.web.BossFields.Kind;
import org.bukkit.configuration.ConfigurationSection;

import java.util.List;

import static com.blockforge.chaoscraft.web.BossFields.Kind.*;

/**
 * Every number and switch of Daybreak: where daybreak.yml keeps it, what it is called on the panel,
 * and what it may be. The file and the panel are both made from this list.
 */
public enum SunSetting {
    PREPARE(Group.ROUND, "prepare.seconds", "Time to prepare (seconds)",
            "How long players have to build before the sun comes up.", WHOLE, 15, 3600, 200),
    LENGTH(Group.ROUND, "timer.default-seconds", "Time to survive (seconds)",
            "From sunrise to sunset. This is what the timer counts down.", WHOLE, 60, 3600, 570),
    FLASH(Group.ROUND, "timer-hud.flash-threshold-seconds", "Timer flashes red at (seconds left)",
            "", WHOLE, 0, 600, 60),
    INTRO(Group.ROUND, "song.intro-seconds", "Intro of the song (seconds)",
            "The song starts this long before sunrise, so its intro is over just as the sun comes up.",
            NUMBER, 0, 120, 12),
    TITLE_TIME(Group.ROUND, "prepare.title-seconds", "Warning title stays (seconds)",
            "0 shows no title.", NUMBER, 0, 60, 10),
    COUNTDOWN(Group.ROUND, "prepare.countdown", "Countdown on the action bar", "While preparing.", true),
    BELL(Group.ROUND, "prepare.bell", "Bell tolls while preparing", "At every full minute, and at 30 seconds.", true),
    NO_MONSTERS(Group.ROUND, "prepare.no-monsters", "No monsters turn up by themselves",
            "While preparing and during the day, so only the sun is after the players.", true),

    MOVE_SUN(Group.SKY, "sky.move-sun", "The sun crosses the sky",
            "It comes up in the east, is highest halfway through and sets when the time is over.", true),
    DAWN(Group.SKY, "sky.sunrise-time", "World time at sunrise", "23100 is just under the horizon.",
            WHOLE, 22000, 23999, 23100),
    DUSK(Group.SKY, "sky.sunset-time", "World time at sunset", "12900 is just under the horizon.",
            WHOLE, 11000, 14000, 12900),
    DRAWN_SUN(Group.SKY, "sky.drawn-sun", "Its own burning sun",
            "A drawn sun in front of the normal one. Only players who have the daybreak resource pack see it.", true),
    SUN_SIZE(Group.SKY, "sky.sun-size", "Size of the drawn sun", "1 is a little bigger than the normal sun.",
            NUMBER, 0.3, 5, 1);

    private static final class Group {
        static final String ROUND = "The round";
        static final String SKY = "The sky";
    }

    private final BossFields.Field field;

    SunSetting(String group, String path, String label, String help, boolean on) {
        this(group, path, label, help, SWITCH, 0, 1, on ? 1 : 0);
    }

    SunSetting(String group, String path, String label, String help, Kind kind, double min, double max, double usual) {
        this.field = new BossFields.Field(group, path, label, help, kind, min, max, usual, null);
    }

    public BossFields.Field field() {
        return field;
    }

    public String path() {
        return field.path();
    }

    /** What the file has for it, held inside its range; the usual value when the file has none. */
    double read(ConfigurationSection file) {
        if (field.kind() == SWITCH) return file.getBoolean(path(), field.fallback() != 0) ? 1 : 0;
        return Math.max(field.min(), Math.min(field.max(), file.getDouble(path(), field.fallback())));
    }

    /** Puts its usual value in the file, with a comment that says what it is and what it may be. */
    void write(ConfigurationSection file) {
        Object usual = switch (field.kind()) {
            case SWITCH -> field.fallback() != 0;
            case WHOLE, TICKS -> (int) field.fallback();
            default -> field.fallback();
        };
        file.set(path(), usual);
        String what = field.label() + "." + (field.help().isEmpty() ? "" : " " + field.help());
        String unit = field.kind() == TICKS ? " ticks (20 = 1 second)" : "";
        file.setComments(path(), field.kind() == SWITCH ? List.of(what)
                : List.of(what, plain(field.min()) + " to " + plain(field.max()) + unit + ", usually " + plain(field.fallback()) + "."));
    }

    private static String plain(double value) {
        return value == Math.rint(value) ? String.valueOf((long) value) : String.valueOf(value);
    }
}
