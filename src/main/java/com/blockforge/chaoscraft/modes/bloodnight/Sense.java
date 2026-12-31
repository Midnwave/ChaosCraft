package com.blockforge.chaoscraft.modes.bloodnight;

import java.util.Arrays;
import java.util.List;

/** Why it knows about somebody. The first ones are the ways it finds players by itself, and each of them can be turned off. */
enum Sense {
    STEPS(BloodSetting.HEARS_STEPS, "heard steps"),
    BLOCKS(BloodSetting.HEARS_BLOCKS, "heard something being used"),
    CHAT(BloodSetting.HEARS_CHAT, "heard somebody talk"),
    SIGHT(BloodSetting.SEES, "saw somebody"),
    LIGHTS(BloodSetting.SEES_LIGHT, "saw a light"),
    EYES(BloodSetting.EYES_SEE, "was called by an eye"),
    TRACES(BloodSetting.READS_TRACES, "found a trace"),
    HOLLOW(BloodSetting.FEELS_HOLLOW, "felt somebody under the ground"),
    ARROWS(BloodSetting.FOLLOWS_ARROWS, "followed an arrow"),
    SMOKE(BloodSetting.SEES_SMOKE, "saw smoke"),
    SHINE(BloodSetting.SEES_SHINE, "saw something shine"),
    BLOOD(BloodSetting.SMELLS_BLOOD, "smelled blood"),
    HEART(BloodSetting.HEARS_HEARTS, "heard a heart"),
    GROUPS(BloodSetting.HEARS_GROUPS, "heard a group"),
    THREADS(BloodSetting.FEELS_THREADS, "felt a thread"),
    MOONBEAMS(BloodSetting.SEES_MOONBEAMS, "saw somebody in the moonlight"),
    BEDS(BloodSetting.CHECKS_BEDS, "looked at a bed"),
    KILLS(BloodSetting.SEES_KILLS, "was there when somebody died"),
    MEMORY(BloodSetting.REMEMBERS, "guessed where somebody went"),
    ECHO(BloodSetting.HEARS_ECHO, "heard its scream come back"),
    GROUND(BloodSetting.HEARS_GROUND, "heard the ground under somebody"),
    ARMOR(BloodSetting.HEARS_ARMOR, "heard armor clink"),
    WIND(BloodSetting.SMELLS_WIND, "smelled somebody in the wind"),
    HANDS(BloodSetting.SMELLS_HANDS, "smelled blood on somebody's hands"),
    DRIPS(BloodSetting.HEARS_DRIPS, "heard somebody drip"),
    BUBBLES(BloodSetting.SEES_BUBBLES, "saw bubbles in the water"),
    KNEES(BloodSetting.HEARS_KNEES, "heard somebody's knees crack"),
    STOMACH(BloodSetting.HEARS_STOMACH, "heard a stomach growl"),
    HELD(BloodSetting.SEES_HELD, "saw what somebody holds"),
    SWIRLS(BloodSetting.SEES_SWIRLS, "saw the swirls of a potion"),
    MINING(BloodSetting.HEARS_MINING, "heard somebody dig"),
    DROPPED(BloodSetting.FINDS_DROPPED, "found something thrown away"),
    WHISPERS(BloodSetting.HEARS_WHISPERS, "heard somebody whisper"),
    HUNCH(BloodSetting.HUNCH_AFTER, "had a feeling where somebody is"),

    /** Somebody has been in one place for too long. */
    PLACE(null, "knows a place that is used up"),
    /** A blood heart was squeezed at the wrong moment, or has stopped. */
    SQUEEZE(null, "heard a blood heart"),
    /** A snowball, a bell or music. */
    LURE(null, "was lured"),
    /** Somebody was too close to a hole it has reached into. */
    HAND(null, "felt somebody with its hand"),
    /** Somebody has hit it. */
    PAIN(null, "was hit"),
    /** Only a few are left. */
    LAST(null, "always knows about the last few");

    /** From how far away it works, or for how long. At 0 it is off. */
    final BloodSetting setting;
    /** For staff. */
    final String says;

    Sense(BloodSetting setting, String says) {
        this.setting = setting;
        this.says = says;
    }

    /** The ways it finds players by itself. */
    static List<Sense> ways() {
        return Arrays.stream(values()).filter(sense -> sense.setting != null).toList();
    }
}
