package com.blockforge.chaoscraft.modes.bloodnight;

import com.blockforge.chaoscraft.ChaosCraftPlugin;
import com.blockforge.chaoscraft.api.mode.ModeConfig;
import com.blockforge.chaoscraft.packs.OggSound;
import com.blockforge.chaoscraft.packs.SoundPack;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * What bloodnight.yml says. It shares the file with {@link ModeConfig}, which holds what every mode has, and
 * adds whatever the file does not have yet with a comment about what it does.
 */
public final class BloodConfig {

    /** The settings that are words instead of numbers. */
    enum Text {
        WORLD("world", "", "The world of the night. Empty = the server's main world."),
        STEALTH_SONG("sounds.stealth-song", BloodPack.SOUND + BloodPack.STEALTH_SONG,
                "The song while it looks for the players." + file(BloodPack.STEALTH_SONG)),
        CHASE_SONG("sounds.chase-song", BloodPack.SOUND + BloodPack.CHASE_SONG,
                "The song of the chase." + file(BloodPack.CHASE_SONG)),
        WARNING("sounds.warning", BloodPack.SOUND + BloodPack.WARNING,
                "Heard while the sky turns red, before anything happens." + file(BloodPack.WARNING)),
        FAR_SCREAM("sounds.far-scream", BloodPack.SOUND + BloodPack.BIG_SCREAM,
                "Heard once during the warning, from far away." + file(BloodPack.BIG_SCREAM)),
        BIG_SCREAM("sounds.big-scream", BloodPack.SOUND + BloodPack.BIG_SCREAM,
                "The scream when the chase begins." + file(BloodPack.BIG_SCREAM)),
        TELEPORT("sounds.teleport", BloodPack.SOUND + BloodPack.TELEPORT,
                "Heard by whoever it teleports to, while the pictures are up." + file(BloodPack.TELEPORT)),
        LAUGH("sounds.laugh", BloodPack.SOUND + BloodPack.LAUGH,
                "Heard by them when it is there." + file(BloodPack.LAUGH));

        final String path;
        final String usual;
        private final String comment;

        Text(String path, String usual, String comment) {
            this.path = path;
            this.usual = usual;
            this.comment = comment;
        }

        private static String file(String name) {
            return " Empty = none. This one is the file plugins/ChaosCraft/sounds/" + name + ".ogg.";
        }
    }

    /** The lists of words. What is in them at first, and what they are for, is in {@link #WORDS}. */
    enum Words {
        SCREEN, BAR, TELEPORT;

        String path() {
            return "words." + name().toLowerCase(Locale.ROOT);
        }
    }

    private static final String WORDS = "/bloodnight/words.yml";
    private static final String WARNED = "wait %chaoscraft_blood_warning_ticks%";
    private static final List<String> START = List.of(
            "biome spoof all bloodnight",
            WARNED,
            "done",
            "cc function startmodetimer %chaoscraft_blood_length% %chaoscraft_blood_flash%");
    private static final List<String> READY = List.of("biome spoof %player% bloodnight");
    private static final List<String> END = List.of("biome stop");
    /** What players may still do, next to turning the flashing off for themselves. */
    private static final List<String> COMMANDS = List.of("msg", "tell", "r", "help", "cc flashing");
    /** How long the two parts are when their songs are not there, in seconds. */
    private static final Map<Text, Integer> WITHOUT_SONG = Map.of(Text.STEALTH_SONG, 300, Text.CHASE_SONG, 240);

    private final ChaosCraftPlugin plugin;
    private final ModeConfig file;
    private final double[] values = new double[BloodSetting.values().length];

    /** @param fresh the file was only just made, so nobody has picked anything in it yet */
    BloodConfig(ChaosCraftPlugin plugin, ModeConfig file, boolean fresh) {
        this.plugin = plugin;
        this.file = file;
        if (fresh) fill(file.get());
        load();
    }

    /** Picks up what the file says now, after {@link ModeConfig} has read it. */
    public void load() {
        FileConfiguration yaml = file.get();
        boolean added = complete(yaml);
        for (BloodSetting setting : BloodSetting.values()) values[setting.ordinal()] = setting.read(yaml);
        if (added) file.save();
    }

    /** Adds what is not there yet. @return whether there was anything */
    static boolean complete(FileConfiguration yaml) {
        boolean added = false;
        for (BloodSetting setting : BloodSetting.values()) {
            if (yaml.contains(setting.path())) continue;
            setting.write(yaml);
            added = true;
        }
        for (Text text : Text.values()) {
            if (yaml.contains(text.path)) continue;
            yaml.set(text.path, text.usual);
            yaml.setComments(text.path, List.of(text.comment));
            added = true;
        }
        YamlConfiguration usual = null;
        for (Words words : Words.values()) {
            if (yaml.contains(words.path())) continue;
            if (usual == null) usual = usualWords();
            yaml.set(words.path(), usual.getStringList(words.path()));
            yaml.setComments(words.path(), usual.getComments(words.path()));
            added = true;
        }
        return added;
    }

    private static YamlConfiguration usualWords() {
        try (Reader in = new InputStreamReader(BloodConfig.class.getResourceAsStream(WORDS), StandardCharsets.UTF_8)) {
            return YamlConfiguration.loadConfiguration(in);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /** What a new file has that differs from the other modes. */
    static void fill(FileConfiguration yaml) {
        Map<String, Object> own = new LinkedHashMap<>();
        own.put("timer.max-seconds", 3600);
        own.put("timer-hud.display-name", "BLOOD NIGHT");
        own.put("timer-hud.color", "dark_red");
        own.put("restrictions.allow-respawn", false);
        own.put("restrictions.allow-travel", false);
        own.put("restrictions.watch-players-only", true);
        own.put("restrictions.allowed-commands", COMMANDS);
        own.put("rewards.survived.money", 50_000_000);
        own.put("rewards.survived.kills", 50_000);
        own.put("rewards.survived.s-kills", 50);
        own.put("on-start-commands", START);
        own.put("on-player-ready-commands", READY);
        own.put("on-end-commands", END);
        own.forEach(yaml::set);
        yaml.setComments("on-start-commands", List.of(
                "Console commands run when Blood Night is started, which is when the warning begins.",
                "\"wait <ticks>\" waits, \"done\" is the moment the first song begins.",
                "%chaoscraft_blood_warning_ticks% = what is left of the warning, %chaoscraft_blood_length% and",
                "%chaoscraft_blood_flash% = the timer. They follow the settings and the songs, so there is no need",
                "to change the times here."));
        yaml.setComments("on-player-ready-commands", List.of(
                "Commands for a player who comes in late, after they press Play on the title screen."));
        // The timer is as long as the two songs
        yaml.set("timer.default-seconds", null);
    }

    public double number(BloodSetting setting) {
        return values[setting.ordinal()];
    }

    public int whole(BloodSetting setting) {
        return (int) Math.round(number(setting));
    }

    public boolean on(BloodSetting setting) {
        return number(setting) != 0;
    }

    /** A setting in seconds, as ticks. */
    public int ticks(BloodSetting setting) {
        return (int) Math.round(number(setting) * 20);
    }

    String text(Text text) {
        return file.get().getString(text.path, text.usual);
    }

    List<HudWord> words(Words words) {
        return HudWord.of(file.get().getStringList(words.path()));
    }

    /** How long a part of the night is, in ticks: as long as it is set to, or else as long as its song. */
    int length(BloodSetting setting, Text song) {
        if (number(setting) > 0) return ticks(setting);
        double seconds = seconds(song);
        return (int) Math.ceil((seconds > 0 ? seconds : WITHOUT_SONG.get(song)) * 20);
    }

    /** How long a sound plays, in seconds, or 0 when its file is not on the server. */
    double seconds(Text sound) {
        String name = BloodPack.file(text(sound));
        Path from = name == null ? null : SoundPack.file(plugin, name);
        if (from == null || !Files.isRegularFile(from)) return 0;
        try {
            return OggSound.read(from).seconds();
        } catch (IOException e) {
            plugin.getLogger().warning("[Blood Night] How long " + from.getFileName() + " is cannot be read: " + e.getMessage());
            return 0;
        }
    }
}
