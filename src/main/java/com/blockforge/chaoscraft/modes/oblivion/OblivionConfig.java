package com.blockforge.chaoscraft.modes.oblivion;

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
 * What oblivion.yml says. It shares the file with {@link ModeConfig}, which holds what every mode has, and
 * adds whatever the file does not have yet with a comment about what it does.
 */
public final class OblivionConfig {

    /** The settings that are words instead of numbers. */
    enum Text {
        WORLD("world", "", "The world it gets dark in. Empty = the server's main world. Everything else happens to all players, wherever they are."),
        BELL("sounds.bell", OblivionPack.SOUND + OblivionPack.BELL, "The bell it begins with." + file(OblivionPack.BELL)),
        TRIGGER("sounds.trigger", OblivionPack.SOUND + OblivionPack.TRIGGER,
                "Begins together with the bell. The song comes right before its end." + file(OblivionPack.TRIGGER)),
        SONG("sounds.song", OblivionPack.SOUND + OblivionPack.SONG, "Oblivion's song. The world turns purple with it." + file(OblivionPack.SONG)),
        LAUGH("sounds.laugh", OblivionPack.SOUND + OblivionPack.LAUGH, "Its laugh, after the line in chat." + file(OblivionPack.LAUGH)),
        STATIC("sounds.static", "minecraft:chaoscraft.bnnoiseflash",
                "White noise whenever the static cracks through before the song. It stops together with it. This one is in Blood Night's resource pack. Empty = none."),
        CREEPING("sounds.creeping", "minecraft:block.sculk.spread", "Heard now and then while the ground turns purple. Empty = none."),
        LINE("chat.line", "cookiesdev was obliterated.", "What the chat says before it laughs. Colors like <dark_purple> work in it. Empty = nothing."),
        ANSWER("chat.answer", "<cookiesdev> bro", "What it says a few seconds later, as if they had written it themselves. Colors work in it as well. Empty = nothing."),
        BEFORE("words.before-the-song", "RUN IF YOU CAN", "Stands on the screen in very big letters right before the song begins. Empty = nothing."),
        BEGINS("words.when-the-song-begins", "OBLIVION", "The same when the song begins.");

        final String path;
        private final String usual;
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
        SCREEN, BAR;

        String path() {
            return "words." + name().toLowerCase(Locale.ROOT);
        }
    }

    private static final String WORDS = "/" + OblivionMode.NAME + "/words.yml";

    /** What the server does when it starts, for whoever comes in late, and when it is over. */
    private static final String STARTS = "on-start-commands", WELCOMES = "on-player-ready-commands", ENDS = "on-end-commands";
    private static final String TRIGGERED = "wait %chaoscraft_oblivion_trigger_ticks%";
    private static final List<String> START = List.of(TRIGGERED, "biome spoof all oblivion", "done",
            "cc function startmodetimer %chaoscraft_oblivion_length% %chaoscraft_oblivion_flash%");
    private static final List<String> READY = List.of(TRIGGERED, "biome spoof %player% oblivion");
    private static final List<String> END = List.of("biome stop");

    private final ChaosCraftPlugin plugin;
    private final ModeConfig file;
    private final double[] values = new double[OblivionSetting.values().length];

    /** @param fresh the file was only just made, so nobody has picked anything in it yet */
    OblivionConfig(ChaosCraftPlugin plugin, ModeConfig file, boolean fresh) {
        this.plugin = plugin;
        this.file = file;
        if (fresh) fill(file.get());
        load();
    }

    /** Picks up what the file says now, after {@link ModeConfig} has read it. */
    public void load() {
        FileConfiguration yaml = file.get();
        boolean added = complete(yaml);
        for (OblivionSetting setting : OblivionSetting.values()) values[setting.ordinal()] = setting.read(yaml);
        if (added) file.save();
    }

    /** Adds what is not there yet, and says about everything else what it is by now. What somebody has picked stays as it is. @return whether the file is any different */
    static boolean complete(FileConfiguration yaml) {
        boolean changed = false;
        for (OblivionSetting setting : OblivionSetting.values()) {
            if (yaml.contains(setting.path())) {
                changed |= setting.describe(yaml);
            } else {
                setting.write(yaml);
                changed = true;
            }
        }
        for (Text text : Text.values()) changed |= add(yaml, text.path, text.usual, List.of(text.comment));
        YamlConfiguration usual = usualWords();
        for (Words words : Words.values()) changed |= add(yaml, words.path(), usual.getStringList(words.path()), usual.getComments(words.path()));
        return changed;
    }

    /** Puts something in the file when it is not there yet, and says what it is. @return whether the file is any different */
    private static boolean add(FileConfiguration yaml, String path, Object usual, List<String> about) {
        boolean isNew = !yaml.contains(path);
        if (isNew) yaml.set(path, usual);
        else if (about.equals(yaml.getComments(path))) return false;
        yaml.setComments(path, about);
        return true;
    }

    /** The words a new file gets, in lists that are where they are in the file. */
    static YamlConfiguration usualWords() {
        try (Reader in = new InputStreamReader(OblivionConfig.class.getResourceAsStream(WORDS), StandardCharsets.UTF_8)) {
            return YamlConfiguration.loadConfiguration(in);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /** What a new file has that differs from the other modes. */
    static void fill(FileConfiguration yaml) {
        Map<String, Object> own = new LinkedHashMap<>();
        own.put("timer.max-seconds", 3600);
        own.put("timer-hud.display-name", "OBLIVION");
        own.put("timer-hud.color", "dark_purple");
        // So far it is only there to be looked at, so nobody is held back
        own.put("restrictions.allow-world-change", true);
        own.put("restrictions.allow-elytra", true);
        own.put(STARTS, START);
        own.put(WELCOMES, READY);
        own.put(ENDS, END);
        own.forEach(yaml::set);
        yaml.setComments(STARTS, List.of(
                "Console commands run when Oblivion is started, which is when the bell strikes.",
                "\"wait <ticks>\" waits, \"done\" is the moment the song begins.",
                "%chaoscraft_oblivion_trigger_ticks% = what is left until then, %chaoscraft_oblivion_length% and",
                "%chaoscraft_oblivion_flash% = the timer. They follow the settings and the sounds, so there is no need",
                "to change the times here."));
        yaml.setComments(WELCOMES, List.of("Commands for a player who comes in late, after they press Play on the title screen."));
        // The timer is as long as the song
        yaml.set("timer.default-seconds", null);
    }

    double number(OblivionSetting setting) {
        return values[setting.ordinal()];
    }

    int whole(OblivionSetting setting) {
        return (int) Math.round(number(setting));
    }

    boolean on(OblivionSetting setting) {
        return number(setting) != 0;
    }

    /** A setting in seconds, as ticks. */
    int ticks(OblivionSetting setting) {
        return (int) Math.round(number(setting) * 20);
    }

    String text(Text text) {
        return file.get().getString(text.path, text.usual);
    }

    List<String> words(Words words) {
        return file.get().getStringList(words.path());
    }

    /** How long a sound plays, in seconds, or 0 when its file is not on the server. */
    double seconds(Text sound) {
        String name = OblivionPack.file(text(sound));
        Path from = name == null ? null : SoundPack.file(plugin, name);
        if (from == null || !Files.isRegularFile(from)) return 0;
        try {
            return OggSound.read(from).seconds();
        } catch (IOException e) {
            plugin.getLogger().warning("[Oblivion] How long " + from.getFileName() + " is cannot be read: " + e.getMessage());
            return 0;
        }
    }
}
