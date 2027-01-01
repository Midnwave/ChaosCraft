package com.blockforge.chaoscraft.modes.daybreak;

import com.blockforge.chaoscraft.api.mode.ModeConfig;
import com.blockforge.chaoscraft.api.mode.Notes;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * What daybreak.yml says. It shares the file with {@link ModeConfig}, which holds what every mode
 * has, and adds whatever the file does not have yet with a comment about what it does.
 */
public final class DaybreakConfig {

    /** The settings that are words instead of numbers. */
    enum Text {
        WORLD("world", "", "The world Daybreak runs in. Empty = the server's main world."),
        SONG("song.sound-id", "minecraft:chaoscraft.daybreak",
                "The song. It starts song.intro-seconds before sunrise. Empty = no song. This one is the file"
                        + " plugins/ChaosCraft/sounds/daybreak.ogg, which the server sends to players itself."),
        PREPARE_SONG("song.prepare-sound-id", "minecraft:chaoscraft.daybreakprepare",
                "The music while preparing. It plays until the song begins. Empty = none. This one is the file"
                        + " plugins/ChaosCraft/sounds/daybreakprepare.ogg."),
        TITLE("prepare.title-text", "<red><bold>Prepare for Daybreak...",
                "The warning when preparing begins. Colors go in like <red> or <#FF8800>."),
        LAST_LIGHT("last-minute.lamps-color", "#FF4430", "The color of every light in the last minute, like #FF4430."),
        LAST_TINT("last-minute.world-color", "#FF9A80", "The color everything else is tinted with in the last minute."),
        LAST_FOG("last-minute.fog-color", "#B02410", "The color of the fog and the low sky in the last minute."),
        LAST_GLOW("last-minute.glow-color", "#FF1E0A", "The glow over the horizon in the last minute."),
        COUNTDOWN("prepare.countdown-text", "<gold>Daybreak in <white><time>",
                "The action bar while preparing. <time> is what is left, like 3:20.");

        final String path;
        final String usual;
        private final String comment;

        Text(String path, String usual, String comment) {
            this.path = path;
            this.usual = usual;
            this.comment = comment;
        }
    }

    private static final String BIOME = "biome spoof all daybreak", BIOME_FOR_ONE = "biome spoof %player% daybreak";
    private static final String PREPARE = "wait %chaoscraft_daybreak_prepare_ticks%";
    private static final List<String> START = List.of(
            "effect clear @a minecraft:night_vision",
            PREPARE,
            "done",
            // Its colors belong to the day
            BIOME,
            "cc function startmodetimer %chaoscraft_daybreak_length% %chaoscraft_daybreak_flash%",
            "wait %chaoscraft_join_ticks%",
            "betterhud hud a all daybreak_timer",
            "wait 20",
            "betterhud hud r all daybreak_timer",
            "betterhud hud a all daybreak_timer_static");
    private static final List<String> READY = List.of(
            PREPARE,
            BIOME_FOR_ONE,
            // The timer drops in for everyone first, which is over 40 ticks after sunrise
            "wait 45",
            "betterhud hud a %player% daybreak_timer_static");
    /** As the first version wrote them: whoever came in while preparing saw two timers for a second. */
    private static final List<String> OLD_READY = List.of(BIOME_FOR_ONE, PREPARE, READY.getLast());

    private static final String VERSION = "config-version";
    private static final int NEWEST = 6;
    /** What these were before a version of the file. Where nobody has changed them, they become what is usual now. */
    static final Map<Integer, Map<SunSetting, Double>> BEFORE = Map.of(
            3, Map.of(SunSetting.ATTACK_FIRST, 25.0, SunSetting.ATTACK_PAUSE, 14.0, SunSetting.ATTACKS_MOST, 1.0,
                    SunSetting.SCORCH_CHUNKS, 4.0),
            4, Map.of(SunSetting.LAVA_RISE, 180.0, SunSetting.LAVA_WARMTH, 14.0),
            6, Map.of(SunSetting.CAMP_SECONDS, 90.0, SunSetting.CAMP_REACH, 8.0, SunSetting.CAMP_SPEED, 1.5));
    /** How many blocks could change in a round, when they were all kept in memory. */
    static final String OLD_LIMIT = "land.most-changes";
    /** How fast the land was put back, when that was not counted in time. */
    private static final String OLD_HEALING = "healing.blocks-per-tick";

    private final ModeConfig file;
    private final double[] values = new double[SunSetting.values().length];
    private SunBlocks blocks;
    private final Map<SupplyTable.Of, SupplyTable> supplies = new EnumMap<>(SupplyTable.Of.class);

    /** @param fresh the file was only just made, so nobody has picked anything in it yet */
    DaybreakConfig(ModeConfig file, boolean fresh) {
        this.file = file;
        if (fresh) fill(file.get());
        load();
    }

    /** Picks up what the file says now, after {@link ModeConfig} has read it. */
    public void load() {
        FileConfiguration yaml = file.get();
        boolean added = renew(yaml);
        for (SunSetting setting : SunSetting.values()) {
            if (!yaml.contains(setting.path())) {
                setting.write(yaml);
                added = true;
            } else {
                added |= setting.describe(yaml);
            }
            values[setting.ordinal()] = setting.read(yaml);
        }
        added |= words(yaml);
        if (!yaml.isConfigurationSection(SunBlocks.SECTION)) added = true;
        blocks = new SunBlocks(SunBlocks.read(yaml), number(SunSetting.OTHER_BLOCKS));
        for (SupplyTable.Of of : SupplyTable.Of.values()) {
            if (!yaml.isConfigurationSection(of.section)) added = true;
            supplies.put(of, new SupplyTable(SupplyTable.read(yaml, of)));
        }
        if (added) file.save();
    }

    /** Adds the words that are not there yet, and says what each is. A group of settings is no word, whatever its name. */
    static boolean words(FileConfiguration yaml) {
        boolean added = false;
        for (Text text : Text.values()) {
            if (yaml.contains(text.path) && !yaml.isConfigurationSection(text.path)) {
                added |= Notes.add(yaml, text.path, text.comment);
                continue;
            }
            yaml.set(text.path, text.usual);
            yaml.setComments(text.path, List.of(text.comment));
            added = true;
        }
        return added;
    }

    /** Brings an older file up to date: commands and numbers that nobody has changed since they were written. */
    static boolean renew(FileConfiguration yaml) {
        boolean changed = false;
        if (yaml.getStringList("on-player-ready-commands").equals(OLD_READY)) {
            yaml.set("on-player-ready-commands", READY);
            changed = true;
        }
        int version = yaml.getInt(VERSION, 1);
        if (version >= NEWEST) return changed;
        BEFORE.forEach((until, old) -> {
            if (version < until) old.forEach((setting, was) -> {
                if (yaml.contains(setting.path()) && yaml.getDouble(setting.path()) == was) setting.write(yaml);
            });
        });
        later(yaml, "on-start-commands", BIOME, "done");
        later(yaml, "on-player-ready-commands", BIOME_FOR_ONE, PREPARE);
        yaml.set(OLD_HEALING, null);
        yaml.set(VERSION, NEWEST);
        // The tables are staff's to change, so what is new only comes in when it is not there
        ConfigurationSection blocks = yaml.getConfigurationSection(SunBlocks.SECTION);
        if (blocks != null && !blocks.contains(SunBlocks.REINFORCED)) blocks.set(SunBlocks.REINFORCED, SunBlocks.USUAL.get(SunBlocks.REINFORCED));
        if (version >= 3) return true;
        yaml.set(OLD_LIMIT, null);
        // Tinted glass used to burn like any glass
        if (blocks != null && !blocks.contains(SunBlocks.TINTED)) blocks.set(SunBlocks.TINTED, SunBlocks.USUAL.get(SunBlocks.TINTED));
        for (SupplyTable.Of of : SupplyTable.Of.values()) {
            if (!yaml.isConfigurationSection(of.section)) continue;
            List<SupplyTable.Row> rows = new ArrayList<>(SupplyTable.read(yaml, of));
            if (rows.stream().anyMatch(row -> row.item().equals(SunBlocks.TINTED))) continue;
            of.usual.stream().filter(row -> row.item().equals(SunBlocks.TINTED)).forEach(rows::add);
            SupplyTable.write(yaml, of, rows);
        }
        return true;
    }

    /** Moves a command to right behind another one, when it still comes before it. */
    private static void later(FileConfiguration yaml, String path, String command, String behind) {
        List<String> lines = new ArrayList<>(yaml.getStringList(path));
        int at = lines.indexOf(command), wanted = lines.indexOf(behind);
        if (at < 0 || at > wanted) return;
        lines.remove(at);
        lines.add(wanted, command);
        yaml.set(path, lines);
    }

    /** What a new file has that differs from the other modes. */
    static void fill(FileConfiguration yaml) {
        for (SunSetting setting : SunSetting.values()) setting.write(yaml);
        yaml.set(VERSION, NEWEST);

        Map<String, Object> own = new LinkedHashMap<>();
        own.put("timer.max-seconds", 3600);
        own.put("timer-hud.display-name", "DAYBREAK");
        own.put("timer-hud.color", "gold");
        own.put("restrictions.allow-respawn", false);
        own.put("on-start-commands", START);
        own.put("on-player-ready-commands", READY);
        own.put("on-end-commands", List.of(
                "betterhud hud r all daybreak_timer",
                "betterhud hud r all daybreak_timer_static",
                "biome stop"));
        own.forEach(yaml::set);
        yaml.setComments("on-start-commands", List.of(
                "Console commands run when Daybreak is started, which is when players begin to prepare.",
                "\"wait <ticks>\" waits, \"done\" is the moment the sun comes up.",
                "%chaoscraft_daybreak_prepare_ticks% = what is left to prepare, %chaoscraft_daybreak_length% and",
                "%chaoscraft_daybreak_flash% = the timer. They follow prepare.seconds and the timer settings, so",
                "there is no need to change the times here."));
        yaml.setComments("on-player-ready-commands", List.of(
                "Commands for a player who comes in late, after they press Play on the title screen.",
                "The first wait is over at once when the sun is already up."));
    }

    /** How long each block lasts. A new one every time the file is read. */
    SunBlocks blocks() {
        return blocks;
    }

    /** What is in a crate, or in the kit. */
    SupplyTable supplies(SupplyTable.Of of) {
        return supplies.get(of);
    }

    public double number(SunSetting setting) {
        return values[setting.ordinal()];
    }

    public int whole(SunSetting setting) {
        return (int) Math.round(number(setting));
    }

    public boolean on(SunSetting setting) {
        return number(setting) != 0;
    }

    /** A setting in seconds, as ticks. */
    public int ticks(SunSetting setting) {
        return (int) Math.round(number(setting) * 20);
    }

    String text(Text text) {
        return file.get().getString(text.path, text.usual);
    }
}
