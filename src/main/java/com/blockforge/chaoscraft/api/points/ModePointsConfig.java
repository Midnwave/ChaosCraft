package com.blockforge.chaoscraft.api.points;

import com.blockforge.chaoscraft.ChaosCraftPlugin;
import com.blockforge.chaoscraft.api.mode.Notes;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.util.*;
import java.util.logging.Level;

/**
 * Configuration for the Mode Points system.
 * Stores point values per action, enabled/disabled state, reward thresholds.
 */
public class ModePointsConfig {

    public static final int CURRENT_CONFIG_VERSION = 1;

    private final ChaosCraftPlugin plugin;
    private File configFile;
    private YamlConfiguration yaml;

    // Point values per action (configurable)
    private final Map<PointAction, Integer> pointValues = new EnumMap<>(PointAction.class);
    // Enabled/disabled per action
    private final Map<PointAction, Boolean> actionEnabled = new EnumMap<>(PointAction.class);
    // Reward thresholds: points -> list of commands
    private final TreeMap<Integer, List<String>> rewardThresholds = new TreeMap<>();

    // Wave size for chain mode (how many attacks = 1 wave)
    private int chainWaveSize = 10;
    // Corruption blocks to purify a chunk
    private int corruptionPurifyThreshold = 25;
    // Corruption break milestone count
    private int corruptionBreakMilestone = 25;
    // Damage zone survive time (ticks)
    private int damageZoneSurviveTicks = 60; // 3 seconds
    // Overwhelm threshold (simultaneous attacks)
    private int overwhelmThreshold = 3;
    // Debug mode
    private boolean debug = false;

    public ModePointsConfig(ChaosCraftPlugin plugin) {
        this.plugin = plugin;
    }

    public void load() {
        configFile = new File(plugin.getDataFolder(), "mode-points.yml");
        if (!configFile.exists()) {
            createDefaults();
        }
        Notes.describe(configFile, notes(), path -> OLD, plugin.getLogger());
        yaml = YamlConfiguration.loadConfiguration(configFile);

        // Load point values
        pointValues.clear();
        actionEnabled.clear();
        ConfigurationSection actionsSection = yaml.getConfigurationSection("actions");
        for (PointAction action : PointAction.values()) {
            String key = action.getConfigKey();
            if (actionsSection != null && actionsSection.contains(key)) {
                pointValues.put(action, actionsSection.getInt(key + ".points", action.getDefaultPoints()));
                actionEnabled.put(action, actionsSection.getBoolean(key + ".enabled", true));
            } else {
                pointValues.put(action, action.getDefaultPoints());
                actionEnabled.put(action, true);
            }
        }

        // Load reward thresholds
        rewardThresholds.clear();
        ConfigurationSection rewardsSection = yaml.getConfigurationSection("rewards");
        if (rewardsSection != null) {
            for (String key : rewardsSection.getKeys(false)) {
                try {
                    int threshold = Integer.parseInt(key);
                    List<String> commands = rewardsSection.getStringList(key);
                    if (!commands.isEmpty()) {
                        rewardThresholds.put(threshold, commands);
                    }
                } catch (NumberFormatException ignored) {}
            }
        }

        // Load mode-specific settings
        chainWaveSize = yaml.getInt("settings.chain-wave-size", 10);
        corruptionPurifyThreshold = yaml.getInt("settings.corruption-purify-threshold", 25);
        corruptionBreakMilestone = yaml.getInt("settings.corruption-break-milestone", 25);
        damageZoneSurviveTicks = yaml.getInt("settings.damage-zone-survive-ticks", 60);
        overwhelmThreshold = yaml.getInt("settings.overwhelm-threshold", 3);
        debug = yaml.getBoolean("debug", false);

        // Config version check
        int fileVersion = yaml.getInt("config-version", 0);
        if (fileVersion < CURRENT_CONFIG_VERSION) {
            plugin.getLogger().info("[ModePoints] Upgrading config from v" + fileVersion + " to v" + CURRENT_CONFIG_VERSION);
            yaml.set("config-version", CURRENT_CONFIG_VERSION);
            try { yaml.save(configFile); } catch (IOException ignored) {}
        }

        plugin.getLogger().info("[ModePoints] Config loaded. " + rewardThresholds.size() + " reward thresholds configured.");
    }

    private void createDefaults() {
        try {
            defaults().save(configFile);
        } catch (IOException e) {
            plugin.getLogger().log(Level.WARNING, "[ModePoints] Failed to save default config", e);
        }
    }

    /** What a new file says. */
    static YamlConfiguration defaults() {
        YamlConfiguration defaults = new YamlConfiguration();
        defaults.set("config-version", CURRENT_CONFIG_VERSION);
        for (PointAction action : PointAction.values()) {
            String path = "actions." + action.getConfigKey();
            defaults.set(path + ".points", action.getDefaultPoints());
            defaults.set(path + ".enabled", true);
            defaults.set(path + ".description", action.getDescription());
        }
        defaults.set("rewards.50", List.of("give %player% diamond 1"));
        defaults.set("rewards.150", List.of("give %player% diamond 3"));
        defaults.set("rewards.300", List.of("give %player% netherite_ingot 1"));
        defaults.set("rewards.500", List.of("give %player% diamond_block 3", "say %player% earned 500 Mode Points!"));
        defaults.set("settings.chain-wave-size", 10);
        defaults.set("settings.corruption-purify-threshold", 25);
        defaults.set("settings.corruption-break-milestone", 25);
        defaults.set("settings.damage-zone-survive-ticks", 60);
        defaults.set("settings.overwhelm-threshold", 3);
        defaults.set("debug", false);
        describe(defaults);
        return defaults;
    }

    /** The only ones players are given points for so far. */
    private static final Set<PointAction> GIVEN = EnumSet.of(PointAction.CORRUPTION_BREAK_CORRUPTED,
            PointAction.CORRUPTION_BREAK_25, PointAction.CORRUPTION_PURIFY_CHUNK);

    /** How the comments began that older versions wrote above these settings. Some of them were not true. */
    private static final List<String> OLD = List.of("Internal version number", "The plugin bumps this",
            "Points awarded when this action", "Set to false to stop this action", "What player action triggers",
            "Chain Mode: How many chain attacks", "Points are awarded per completed wave",
            "Corruption Mode: Number of corrupted", "Breaking this many corruption blocks",
            "Corruption Mode: Block break count", "Every time a player breaks this many",
            "All modes: Ticks a player must", "60 = survive inside", "All modes: Number of simultaneous",
            "If a player survives with this many", "Enable debug logging for the Mode Points",
            "When true, point awards", "Set to false in production");

    /** What each setting does. */
    private static Map<String, String> notes() {
        Map<String, String> notes = new LinkedHashMap<>();
        notes.put("config-version", "Counts the versions of this file. The plugin changes it by itself, so leave it as it is.");
        notes.put("actions", "What players get points for during a mode.");
        for (PointAction action : PointAction.values()) {
            String path = "actions." + action.getConfigKey();
            notes.put(path + ".points", GIVEN.contains(action) ? "How many points each time. 0 = none."
                    : "Does nothing: no mode gives points for this.");
            notes.put(path + ".enabled", "false = no points for this.");
            notes.put(path + ".description", "What it is for. Only a note, changing it does nothing.");
        }
        notes.put("rewards", "Commands for a player who reaches this many points in a round. %player% is their name.");
        notes.put("settings", "When some of these points are given.");
        notes.put("settings.chain-wave-size", "Does nothing: no mode gives points for waves.");
        notes.put("settings.corruption-purify-threshold", "From this many corrupted blocks in one chunk on, "
                + "each block a player breaks there also gives the points of purify-chunk.");
        notes.put("settings.corruption-break-milestone", "Every time a player has broken this many corrupted blocks, "
                + "they get the points of break-25-milestone.");
        notes.put("settings.damage-zone-survive-ticks", "Does nothing: no mode gives points for this.");
        notes.put("settings.overwhelm-threshold", "Does nothing: no mode gives points for this.");
        notes.put("debug", "true = players are told in the chat about every point they get. For testing.");
        return notes;
    }

    /**
     * Puts above every setting what it does.
     *
     * @return did that change anything?
     */
    static boolean describe(ConfigurationSection file) {
        boolean changed = false;
        for (Map.Entry<String, String> note : notes().entrySet()) {
            changed |= Notes.renew(file, note.getKey(), OLD, note.getValue());
        }
        return changed;
    }

    // ---- Accessors ----

    public int getPoints(PointAction action) {
        return pointValues.getOrDefault(action, action.getDefaultPoints());
    }

    public boolean isEnabled(PointAction action) {
        return actionEnabled.getOrDefault(action, true);
    }

    public TreeMap<Integer, List<String>> getRewardThresholds() {
        return rewardThresholds;
    }

    public int getChainWaveSize() { return chainWaveSize; }
    public int getCorruptionPurifyThreshold() { return corruptionPurifyThreshold; }
    public int getCorruptionBreakMilestone() { return corruptionBreakMilestone; }
    public int getDamageZoneSurviveTicks() { return damageZoneSurviveTicks; }
    public int getOverwhelmThreshold() { return overwhelmThreshold; }
    public boolean isDebug() { return debug; }

    public void setDebug(boolean debug) {
        this.debug = debug;
        if (yaml != null) {
            yaml.set("debug", debug);
            try { yaml.save(configFile); } catch (IOException ignored) {}
        }
    }
}
