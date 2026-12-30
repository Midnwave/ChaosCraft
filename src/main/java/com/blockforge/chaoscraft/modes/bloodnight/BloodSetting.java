package com.blockforge.chaoscraft.modes.bloodnight;

import com.blockforge.chaoscraft.api.mode.ModeSetting;
import com.blockforge.chaoscraft.web.BossFields;
import com.blockforge.chaoscraft.web.BossFields.Kind;

import static com.blockforge.chaoscraft.web.BossFields.Kind.*;

/**
 * Every number and switch of Blood Night: where bloodnight.yml keeps it, what it is called on the panel,
 * and what it may be. The file and the panel are both made from this list.
 */
public enum BloodSetting implements ModeSetting {
    WARNING(Group.NIGHT, "night.warning-seconds", "Warning (seconds)",
            "From the start until it is there. Nobody can be hurt yet.", NUMBER, 3, 300, 15),
    STEALTH(Group.NIGHT, "night.stealth-seconds", "Stealth lasts (seconds)",
            "0 = as long as its song, or 300 when the song is not there.", NUMBER, 0, 3600, 0),
    SILENCE(Group.NIGHT, "night.silence-seconds", "Silence before the chase (seconds)",
            "The song is over and nothing can be heard. Then it screams.", NUMBER, 0, 30, 2),
    CHASE(Group.NIGHT, "night.chase-seconds", "The chase lasts (seconds)",
            "0 = as long as its song, or 240 when the song is not there.", NUMBER, 0, 3600, 0),
    FLASH(Group.NIGHT, "timer-hud.flash-threshold-seconds", "Timer flashes at (seconds left)", "", WHOLE, 0, 600, 60),
    ALONE(Group.NIGHT, "night.ends-without-players-seconds", "Ends when nobody is left (seconds)",
            "So long after the last player is out.", NUMBER, 1, 600, 8),
    FULL_MOON(Group.NIGHT, "night.full-moon", "The moon is full", "The time and the moon of the world are put back afterwards.", true),
    NO_MONSTERS(Group.NIGHT, "night.no-monsters", "No monsters turn up by themselves", "So only it is after the players.", true),

    BRING(Group.PLAYERS, "players.bring-everyone", "Brings in players from other worlds",
            "Nobody sits it out in the nether. They are back where they were when the night is over.", true),
    GRACE(Group.PLAYERS, "players.late-grace-seconds", "Who comes in late is safe for (seconds)",
            "While it is still looking for players. During the chase they can only watch.", NUMBER, 0, 300, 15),

    HEAL_TIME(Group.WORLD, "healing.milliseconds-per-tick", "Putting the world back takes this much of each tick (ms)",
            "At the end. A tick has 50 ms: with more it is done sooner, but the server may stutter until then.", WHOLE, 1, 200, 30);

    private static final class Group {
        static final String NIGHT = "The night";
        static final String PLAYERS = "Players";
        static final String WORLD = "The world";
    }

    private final BossFields.Field field;

    BloodSetting(String group, String path, String label, String help, boolean on) {
        this(group, path, label, help, SWITCH, 0, 1, on ? 1 : 0);
    }

    BloodSetting(String group, String path, String label, String help, Kind kind, double min, double max, double usual) {
        this.field = new BossFields.Field(group, path, label, help, kind, min, max, usual, null);
    }

    @Override
    public BossFields.Field field() {
        return field;
    }
}
