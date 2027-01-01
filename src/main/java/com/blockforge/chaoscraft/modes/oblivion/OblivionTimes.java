package com.blockforge.chaoscraft.modes.oblivion;

/**
 * When what happens, in ticks.
 *
 * @param trigger from the bell to the first note of the song
 * @param length  from there to the end, in whole seconds as the timer knows nothing else
 * @param line    from there to the line in chat
 * @param laugh   from that line to the laugh
 * @param answer  from that line to what they say about it
 */
record OblivionTimes(int trigger, int length, int line, int laugh, int answer) {
    private static final int SECOND = 20;
    /** How long the trigger and the song are when their files are not there, in seconds. */
    private static final double WITHOUT_TRIGGER = 53.5, WITHOUT_SONG = 246;

    static OblivionTimes of(OblivionConfig config) {
        return of(config.number(OblivionSetting.TRIGGER), config.seconds(OblivionConfig.Text.TRIGGER), config.number(OblivionSetting.EARLY),
                config.number(OblivionSetting.SONG), config.seconds(OblivionConfig.Text.SONG),
                config.number(OblivionSetting.LINE), config.number(OblivionSetting.LAUGH), config.number(OblivionSetting.ANSWER));
    }

    /**
     * All of it in seconds.
     *
     * @param trigger what the trigger is set to, or 0 when it goes by its sound
     * @param sound   how long that sound is, or 0 when nobody knows
     * @param early   how long before the end of that sound the song begins
     * @param length  what the song is set to, or 0 when it goes by its file
     * @param song    how long that is, or 0 when nobody knows
     */
    static OblivionTimes of(double trigger, double sound, double early, double length, double song, double line, double laugh, double answer) {
        double begins = trigger > 0 ? trigger : Math.max(1, (sound > 0 ? sound : WITHOUT_TRIGGER) - early);
        double lasts = length > 0 ? length : song > 0 ? song : WITHOUT_SONG;
        return new OblivionTimes(ticks(begins), (int) Math.ceil(lasts) * SECOND, ticks(line), ticks(laugh), ticks(answer));
    }

    /** The same with another time on the timer. */
    OblivionTimes lasting(int length) {
        return new OblivionTimes(trigger, length, line, laugh, answer);
    }

    private static int ticks(double seconds) {
        return (int) Math.round(seconds * SECOND);
    }

    /** "3:20" for what is left, counting a second that has begun as a whole one. */
    static String clock(long ticks) {
        long seconds = (Math.max(0, ticks) + SECOND - 1) / SECOND;
        return seconds / 60 + ":" + (seconds % 60 < 10 ? "0" : "") + seconds % 60;
    }
}
