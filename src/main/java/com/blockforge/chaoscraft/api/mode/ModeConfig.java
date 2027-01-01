package com.blockforge.chaoscraft.api.mode;

import com.blockforge.chaoscraft.ChaosCraftPlugin;
import com.blockforge.chaoscraft.api.combat.DamageForAll;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import static java.util.Map.entry;

/**
 * Loads and manages a per-mode YAML config file from plugins/ChaosCraft/modes/{modeName}/
 */
public class ModeConfig {

    /**
     * Bump when adding new config keys or changing defaults.
     * Files with an older version are re-saved with new keys while preserving user edits.
     */
    public static final int CURRENT_CONFIG_VERSION = 2;
    /** The furthest view distance Minecraft allows, chunks. */
    public static final int MOST_VIEW = 32;
    /** How near and how far away a mode's fog can be, blocks. Any nearer would hide attacks and their warnings. */
    public static final int NEAREST_FOG = 24;
    public static final int FURTHEST_FOG = 512;
    /** What {@code fog.movement} can be. */
    public static final List<String> FOG_MOVEMENTS = Arrays.stream(ModeFog.Movement.values())
            .map(movement -> movement.name().toLowerCase(Locale.ROOT)).toList();
    public static final String ALLOWED_COMMANDS = "restrictions.allowed-commands";
    static final String ALLOW_TRAVEL = "restrictions.allow-travel";
    static final String WATCH_PLAYERS = "restrictions.watch-players-only";
    /** What {@link #getStars} gives when a mode leaves the stars alone, and {@link #getSkyLight} when it leaves the light of the sky alone. */
    static final int USUAL_STARS = -1, USUAL_SKY = -1;
    /** The brightest light level there is, and the one a usual night looks like. */
    static final int FULL_LIGHT = 15;
    private static final int NIGHT_LIGHT = 8;

    private final ChaosCraftPlugin plugin;
    private final String modeName;
    private final File configFile;
    private FileConfiguration config;

    public ModeConfig(ChaosCraftPlugin plugin, String modeName) {
        this.plugin = plugin;
        this.modeName = modeName;

        File modesDir = new File(plugin.getDataFolder(), "modes/" + modeName);
        if (!modesDir.exists()) {
            modesDir.mkdirs();
        }
        this.configFile = new File(modesDir, modeName + ".yml");
        load();
    }

    public void load() {
        if (!configFile.exists()) {
            createDefaults();
        }
        ModeNotes.describe(modeName, configFile, plugin.getLogger());
        config = YamlConfiguration.loadConfiguration(configFile);

        // Config version check — re-save with new keys if outdated
        int fileVersion = config.getInt("config-version", 0);
        if (fileVersion < CURRENT_CONFIG_VERSION) {
            plugin.getLogger().info("[" + modeName + "] Upgrading config from v" + fileVersion + " to v" + CURRENT_CONFIG_VERSION);
            config.set("config-version", CURRENT_CONFIG_VERSION);
            // Re-save preserves user values, adds any new keys from createDefaults logic
            save();
        }
        if (!config.contains("view-distance")) {
            addViewDistance(config);
            save();
        }
        if (!config.contains(ModeTint.LIGHT.colorPath())) {
            addColors(config);
            save();
        }
        if (!config.contains("fog.distance")) {
            addLook(modeName, config);
            save();
        }
        if (!config.contains("sky-light.level")) {
            addSkyLight(modeName, config);
            save();
        }
        if (!config.contains(DamageForAll.ENABLED)) {
            DamageForAll.addTo(config);
            ModeNotes.describe(modeName, config);
            save();
        }
        DamageForAll.read(modeName, config);
    }

    private static void addViewDistance(FileConfiguration to) {
        to.set("view-distance", 0);
        to.setComments("view-distance", List.of(
                "How far every player can see during this mode, in chunks: 1 to 32. 0 = the server's usual distance.",
                "Players never see further than their own render distance setting.",
                "Low numbers also hide mobs, bosses and attacks further off. High numbers are heavy on the server."));
    }

    /** Each mode's own light color and world tint. */
    private static final Map<String, List<String>> COLORS = Map.ofEntries(
            entry("bluemoon", List.of("#2E5BFF", "#7C9CFF")),
            entry("doom", List.of("#FF3B14", "#FFB08A")),
            entry("corruption", List.of("#A030FF", "#C9A0FF")),
            entry("freezingice", List.of("#7FE3FF", "#CFF3FF")),
            entry("devilsdream", List.of("#55E02A", "#B5E8A0")),
            entry("fluffy", List.of("#FF7CC4", "#FFD9EC")),
            entry("chain", List.of("#7C97B8", "#B4C2D6")),
            entry("seer", List.of("#6A1FD0", "#B79AE8")),
            entry("daybreak", List.of("#FFB347", "#FFDCA0")),
            entry("bloodnight", List.of("#FF1414", "#FF8C82")),
            entry("oblivion", List.of("#8A1FFF", "#A66BFF")));

    private void addColors(FileConfiguration to) {
        List<String> own = COLORS.get(modeName);
        to.set(ModeTint.LIGHT.enabledPath(), own != null);
        to.setComments(ModeTint.LIGHT.enabledPath(), List.of(
                "Color every light source during this mode: torches, lava, glowstone, lamps and the rest.",
                "Works straight away, also in the middle of a round."));
        to.set(ModeTint.LIGHT.colorPath(), own == null ? "#FFD88C" : own.get(0));
        to.setComments(ModeTint.LIGHT.colorPath(), List.of(
                "The color of that light. It shows most a few blocks away; right next to a light it stays pale."));
        to.set(ModeTint.WORLD.enabledPath(), own != null);
        to.setComments(ModeTint.WORLD.enabledPath(), List.of(
                "Tint everything else to match: sun and moon light, clouds, dark places and night vision."));
        to.set(ModeTint.WORLD.colorPath(), own == null ? "#FFFFFF" : own.get(1));
        to.setComments(ModeTint.WORLD.colorPath(), List.of(
                "The color of that tint. Dark or strong colors make the whole world darker."));
    }

    /**
     * How a mode's air and sky look to begin with.
     *
     * @param movement null for no fog
     * @param sunset   null for the usual horizon
     * @param stars    percent, or {@link #USUAL_STARS}
     */
    private record Look(String movement, int fog, int closest, String fogColor, String sunset, int stars) {}

    private static final Look PLAIN = new Look(null, 96, 48, "#C0D8FF", null, USUAL_STARS);
    private static final Map<String, Look> LOOKS = Map.ofEntries(
            entry("bluemoon", new Look(null, 128, 64, "#0A2A8C", null, 100)),
            entry("doom", new Look("closing", 128, 48, "#5A1408", "#FF2A0A", USUAL_STARS)),
            entry("corruption", new Look("closing", 144, 56, "#3A1060", "#8A2BE2", USUAL_STARS)),
            entry("freezingice", new Look("steady", 56, 32, "#CFF3FF", null, 15)),
            entry("devilsdream", new Look("breathing", 80, 36, "#24380F", "#6FBF20", USUAL_STARS)),
            entry("fluffy", new Look("steady", 160, 96, "#FFD9EC", "#FF8FC8", USUAL_STARS)),
            entry("chain", new Look("steady", 96, 48, "#8A97A8", null, 0)),
            entry("seer", new Look(null, 96, 48, "#1E0A3C", "#6A1FD0", USUAL_STARS)),
            entry("daybreak", new Look("breathing", 192, 96, "#FFB56B", "#FF6A1A", USUAL_STARS)),
            entry("bloodnight", new Look("breathing", 112, 64, "#2E0202", "#B00808", 0)),
            entry("oblivion", new Look("breathing", 128, 64, "#1E0038", "#7A1FE0", 0)));
    /** Modes whose fog and low sky have their own color from the start. */
    private static final Set<String> FOG_COLORED = Set.of("bloodnight", "oblivion");
    /** Modes that make the light of the sun and the moon brighter or darker from the start, as a light level. */
    private static final Map<String, Integer> SKY_LIGHTS = Map.of("bloodnight", 1, "oblivion", 5);

    static void addSkyLight(String modeName, FileConfiguration to) {
        Integer own = SKY_LIGHTS.get(modeName);
        to.set("sky-light.enabled", own != null);
        to.setComments("sky-light.enabled", List.of(
                "Set how bright the light of the sun and the moon is during this mode, by day and by night. Off = as usual.",
                "It only looks like that. Monsters and plants go by the usual light."));
        to.set("sky-light.level", own == null ? NIGHT_LIGHT : own);
        to.setComments("sky-light.level", List.of(
                "Under the open sky it is as bright as next to a torch with that light level: 0 to " + FULL_LIGHT + ".",
                "0 = pitch black, 1 = hardly anything can be seen, " + NIGHT_LIGHT + " = a normal night, " + FULL_LIGHT + " = like at noon."));
    }

    static void addLook(String modeName, FileConfiguration to) {
        Look own = LOOKS.getOrDefault(modeName, PLAIN);
        to.set("fog.enabled", own.movement() != null);
        to.setComments("fog.enabled", List.of(
                "Fog during this mode. Works straight away, also in the middle of a round."));
        to.set("fog.distance", own.fog());
        to.setComments("fog.distance", List.of(
                "How many blocks away everything is gone in the fog: " + NEAREST_FOG + " to " + FURTHEST_FOG + ". Lower is thicker."));
        to.set("fog.movement", own.movement() == null ? FOG_MOVEMENTS.getFirst() : own.movement());
        to.setComments("fog.movement", List.of(
                "steady = stays put. closing = comes closer all through the round. breathing = rolls in and out."));
        to.set("fog.closest", own.closest());
        to.setComments("fog.closest", List.of(
                "How near closing or breathing fog gets, blocks: " + NEAREST_FOG + " to " + FURTHEST_FOG + ". Steady fog does not use this."));
        if (modeName.equals("freezingice")) {
            to.set("fog.clear-near-campfires", true);
            to.setComments("fog.clear-near-campfires", List.of("Whether the fog thins out for players near a campfire."));
        }
        to.set(ModeTint.FOG.enabledPath(), FOG_COLORED.contains(modeName));
        to.setComments(ModeTint.FOG.enabledPath(), List.of(
                "Give the fog its own color, by day and by night. Off = the color of the biome you are in."));
        to.set(ModeTint.FOG.colorPath(), own.fogColor());
        to.setComments(ModeTint.FOG.colorPath(), List.of("That color. It also colors the sky close to the horizon."));
        to.set(ModeTint.SUNSET.enabledPath(), own.sunset() != null);
        to.setComments(ModeTint.SUNSET.enabledPath(), List.of(
                "A glow over the horizon like at sunset, at any time of day. It is on the side where the sun goes down,",
                "or comes up before noon, and colors the fog on that side too."));
        to.set(ModeTint.SUNSET.colorPath(), own.sunset() == null ? "#FF8A3C" : own.sunset());
        to.setComments(ModeTint.SUNSET.colorPath(), List.of("The color of that glow."));
        to.set("stars.enabled", own.stars() != USUAL_STARS);
        to.setComments("stars.enabled", List.of(
                "Set how bright the stars are during this mode, by day and by night. Off = as usual."));
        to.set("stars.brightness", own.stars() == USUAL_STARS ? 50 : own.stars());
        to.setComments("stars.brightness", List.of(
                "0 = no stars at all, 50 = a normal night, 100 = as bright as they get. Rain still hides them."));
    }

    public void save() {
        try {
            config.save(configFile);
        } catch (IOException e) {
            plugin.getLogger().severe("Failed to save config for mode: " + modeName);
            e.printStackTrace();
        }
    }

    public FileConfiguration get() {
        return config;
    }

    public File getModeFolder() {
        return configFile.getParentFile();
    }

    // ---- Common config accessors ----

    public long getDefaultTimerSeconds() {
        return config.getLong("timer.default-seconds", 1200); // 20 minutes default
    }

    public long getMaxTimerSeconds() {
        return config.getLong("timer.max-seconds", 1500); // 25 minutes soft cap
    }

    public String getMusic() {
        return config.getString("music.sound-id", "");
    }

    public boolean isMusicLooped() {
        return config.getBoolean("music.loop", true);
    }

    public long getMusicDurationTicks() {
        return config.getLong("music.duration-ticks", 6000);
    }

    public List<String> getOnStartCommands() {
        return config.getStringList("on-start-commands");
    }

    public List<String> getOnEndCommands() {
        return config.getStringList("on-end-commands");
    }

    /**
     * Returns on-player-ready-commands PLUS any on-start-commands flagged with --includeplayerready.
     * Flags are stripped from the returned command strings.
     */
    public List<String> getOnPlayerReadyCommands() {
        List<String> result = new ArrayList<>(config.getStringList("on-player-ready-commands"));
        for (String cmd : config.getStringList("on-start-commands")) {
            if (cmd.contains("--includeplayerready")) {
                result.add(stripFlags(cmd));
            }
        }
        return result;
    }

    /**
     * Returns on-reset-commands PLUS any on-start-commands flagged with --includereset.
     * Flags are stripped from the returned command strings.
     */
    public List<String> getOnResetCommands() {
        List<String> result = new ArrayList<>(config.getStringList("on-reset-commands"));
        for (String cmd : config.getStringList("on-start-commands")) {
            if (cmd.contains("--includereset")) {
                result.add(stripFlags(cmd));
            }
        }
        return result;
    }

    /** Strip --includeplayerready and --includereset flags from a command string. */
    private static String stripFlags(String cmd) {
        return cmd.replace("--includeplayerready", "").replace("--includereset", "").trim()
                .replaceAll("\\s+", " "); // Collapse double spaces
    }

    public List<String> getExemptPlayers() {
        return config.getStringList("exempt-players");
    }

    /** How far players can see during this mode, chunks; 0 = the server's usual distance. */
    public int getViewDistance() {
        return Math.max(0, Math.min(MOST_VIEW, config.getInt("view-distance", 0)));
    }

    /** The mode's color for this, like #3366FF, or null when it is off. */
    public String getColor(ModeTint tint) {
        return config.getBoolean(tint.enabledPath(), false) ? config.getString(tint.colorPath()) : null;
    }

    /** The mode's fog, or null when it has none. */
    ModeFog.Fog getFog() {
        return fog(config);
    }

    static ModeFog.Fog fog(FileConfiguration config) {
        if (!config.getBoolean("fog.enabled", false)) return null;
        return new ModeFog.Fog(ModeFog.Movement.of(config.getString("fog.movement")),
                fogDistance(config.getDouble("fog.distance", 96)), fogDistance(config.getDouble("fog.closest", 48)),
                config.getBoolean("fog.clear-near-campfires", false));
    }

    private static double fogDistance(double blocks) {
        return Math.max(NEAREST_FOG, Math.min(FURTHEST_FOG, blocks));
    }

    /** How bright the stars are, percent, or {@link #USUAL_STARS}. */
    int getStars() {
        if (!config.getBoolean("stars.enabled", false)) return USUAL_STARS;
        return Math.max(0, Math.min(100, config.getInt("stars.brightness", 50)));
    }

    /** How bright it is under the open sky, as a light level, or {@link #USUAL_SKY}. */
    int getSkyLight() {
        if (!config.getBoolean("sky-light.enabled", false)) return USUAL_SKY;
        return Math.max(0, Math.min(FULL_LIGHT, config.getInt("sky-light.level", NIGHT_LIGHT)));
    }

    public int getMaxEventsPerPlayer() {
        return config.getInt("max-events-per-player", 5);
    }

    public List<String> getRewardCommands() {
        return config.getStringList("rewards.commands");
    }

    // ── Player Restriction Getters ────────────────────────────────────────────

    /** Whether players can change worlds during this mode. Default false. */
    public boolean isWorldChangeAllowed() {
        return config.getBoolean("restrictions.allow-world-change", false);
    }

    /** Whether water/lakes are replaced with light blue glass to prevent AI abuse. Default false. */
    public boolean isWaterToGlassEnabled() {
        return config.getBoolean("restrictions.water-to-glass", false);
    }

    /** Whether players respawn normally on death. If false, they go to spectator mode. Default true. */
    public boolean isRespawnAllowed() {
        return config.getBoolean("restrictions.allow-respawn", true);
    }

    /** Whether players can use elytra during this mode. Default false. */
    public boolean isElytraAllowed() {
        return config.getBoolean("restrictions.allow-elytra", false);
    }

    /** List of blocked command aliases (e.g. "home", "tpa", "spawn"). */
    public List<String> getBlockedCommands() {
        return config.getStringList("restrictions.blocked-commands");
    }

    /** The only commands players can use, like "msg" or "cc flashing". Empty = all but the blocked ones. */
    public List<String> getAllowedCommands() {
        return config.getStringList(ALLOWED_COMMANDS);
    }

    /** Whether ender pearls, chorus fruit, wind charges, riptide, portals and flying work. Default true. */
    public boolean isTravelAllowed() {
        return config.getBoolean(ALLOW_TRAVEL, true);
    }

    /** Whether spectators only see what the players still in the round see. Default false. */
    public boolean isWatchingPlayersOnly() {
        return config.getBoolean(WATCH_PLAYERS, false);
    }

    private void createDefaults() {
        FileConfiguration defaults = new YamlConfiguration();

        defaults.set("config-version", CURRENT_CONFIG_VERSION);
        defaults.setComments("config-version", List.of(
                "Internal version number — do NOT edit this manually.",
                "The plugin bumps this when new config keys are added and will auto-upgrade your file."));

        // ── Timer ──────────────────────────────────────────────────────────────
        defaults.set("timer.default-seconds", 1200);
        defaults.setComments("timer.default-seconds", List.of(
                "Default duration of the mode in seconds when started without a time argument.",
                "1200 = 20 min | 900 = 15 min | 600 = 10 min | 1800 = 30 min."));
        defaults.set("timer.max-seconds", 1500);
        defaults.setComments("timer.max-seconds", List.of(
                "Maximum timer value (seconds) allowed when using: /cc modes <mode> start <seconds>",
                "Prevents staff from accidentally starting an excessively long session."));

        addViewDistance(defaults);
        addColors(defaults);
        addLook(modeName, defaults);
        addSkyLight(modeName, defaults);
        DamageForAll.addTo(defaults);

        // ── Music ──────────────────────────────────────────────────────────────
        defaults.set("music.sound-id", "");
        defaults.setComments("music.sound-id", List.of(
                "Namespaced sound ID to play as background music when this mode starts.",
                "Example: chaoscraft:music.chain_theme   |   Leave empty (\"\") to disable music."));
        defaults.set("music.loop", true);
        defaults.setComments("music.loop", List.of(
                "Whether the background music track loops continuously throughout the mode.",
                "Set to false for one-shot tracks that play once then stop."));
        defaults.set("music.duration-ticks", 6000);
        defaults.setComments("music.duration-ticks", List.of(
                "Duration of one music loop in ticks. The plugin replays the track after this many ticks.",
                "6000 = 5 minutes. Set this to match your actual audio file length."));

        // ── Lifecycle Commands ─────────────────────────────────────────────────
        defaults.set("on-start-commands", new ArrayList<>());
        defaults.setComments("on-start-commands", List.of(
                "Console commands run automatically when this mode starts.",
                "Supports scripting: 'wait <ticks>' to pause, 'done' to start attacks/spawning.",
                "Supports PlaceholderAPI: %chaoscraft_join_ticks%, %player%, etc.",
                "",
                "FLAGS (append to any command):",
                "  --includeplayerready  Also run this command when a player exits title screen or changes world",
                "  --includereset        Also run this command as a reset when a player joins with no active mode",
                "",
                "Example:",
                "  - \"playsound minecraft:chaoscraft.chain master %player% --includeplayerready\"",
                "  - \"wait %chaoscraft_join_ticks%\"",
                "  - \"betterhud hud a all cc_timer\"",
                "  - \"wait 20\"",
                "  - \"betterhud hud r all cc_timer\"",
                "  - \"betterhud hud a all cc_timer_static\"",
                "  - \"cc function startmodetimer 2:30 0:30 1\"",
                "  - \"done\""));
        defaults.set("on-end-commands", new ArrayList<>());
        defaults.setComments("on-end-commands", List.of(
                "Console commands run when this mode ends (naturally or via /cc modes stop).",
                "Same %player% placeholder support as on-start-commands."));

        defaults.set("on-player-ready-commands", new ArrayList<>());
        defaults.setComments("on-player-ready-commands", List.of(
                "Commands run for each player when they become ready during an active mode.",
                "Triggers: exiting title screen (via /cc function verifyexittitlescreen),",
                "          changing world/dimension during an active mode.",
                "Fires EVERY time the trigger occurs (not just once per session).",
                "Supports wait <ticks>, done, and PlaceholderAPI placeholders.",
                "Use %player% for the player's name.",
                "Example:",
                "  - \"playsound minecraft:chaoscraft.chain master %player%\"",
                "  - \"title %player% subtitle {\\\"text\\\":\\\"Mode Active!\\\"}\""));

        defaults.set("on-reset-commands", new ArrayList<>());
        defaults.setComments("on-reset-commands", List.of(
                "Per-mode reset commands. Available for manual use or future expansion.",
                "Not auto-triggered — use global-reset-commands in config.yml for join resets.",
                "Use %player% for the player's name."));

        // ── Exempt Players ─────────────────────────────────────────────────────
        defaults.set("exempt-players", new ArrayList<>());
        defaults.setComments("exempt-players", List.of(
                "Player names listed here receive ZERO damage from all mode attacks.",
                "Useful for staff members or spectators who need to observe without being targeted.",
                "Example:",
                "  - \"Notch\"",
                "  - \"jeb_\""));

        defaults.set("max-events-per-player", 5);
        defaults.setComments("max-events-per-player", List.of(
                "Maximum number of simultaneous active attacks that can target one player at once.",
                "Higher = more chaotic but also higher server load. Recommended range: 3–8."));

        // ── Player Restrictions ──────────────────────────────────────────────────
        defaults.set("restrictions.allow-world-change", false);
        defaults.setComments("restrictions.allow-world-change", List.of(
                "Whether players can change worlds/dimensions during this mode.",
                "If false, world change events are cancelled (player stays in mode world)."));
        defaults.set("restrictions.water-to-glass", false);
        defaults.setComments("restrictions.water-to-glass", List.of(
                "If true, water and lakes in the mode world are visually replaced with",
                "light blue stained glass to prevent AI abuse (mobs can't swim/drown).",
                "Blocks are restored when the mode ends."));
        defaults.set("restrictions.allow-respawn", true);
        defaults.setComments("restrictions.allow-respawn", List.of(
                "Whether players respawn normally on death during this mode.",
                "If false, dead players are put in spectator mode to watch others.",
                "They are restored to survival mode at a safe position when the mode ends."));
        defaults.set("restrictions.allow-elytra", false);
        defaults.setComments("restrictions.allow-elytra", List.of(
                "Whether players can use elytra during this mode.",
                "If false, elytra gliding is cancelled."));
        defaults.set("restrictions.blocked-commands", new ArrayList<>());
        defaults.setComments("restrictions.blocked-commands", List.of(
                "Command aliases that players cannot use during this mode.",
                "Staff can still use them: operators, and whoever has chaoscraft.admin.",
                "Example:",
                "  - \"home\"",
                "  - \"tpa\"",
                "  - \"spawn\"",
                "  - \"warp\""));

        defaults.set(ALLOWED_COMMANDS, new ArrayList<>());
        defaults.setComments(ALLOWED_COMMANDS, List.of(
                "The only commands players can use during this mode. Empty = all but the blocked ones.",
                "More than one word allows only that part of a command, like \"cc flashing\".",
                "Staff can still use all of them."));
        defaults.set(ALLOW_TRAVEL, true);
        defaults.setComments(ALLOW_TRAVEL, List.of(
                "Whether ender pearls, chorus fruit, wind charges, riptide, portals, happy ghasts and flying work."));
        defaults.set(WATCH_PLAYERS, false);
        defaults.setComments(WATCH_PLAYERS, List.of(
                "If true, spectators only see what the players who are still in the round see, and cannot fly around.",
                "Sneaking takes them to the next player."));

        // ── Rewards (tiered) ──────────────────────────────────────────────────
        // Survived rewards — given to players who stayed alive the entire mode
        defaults.set("rewards.survived.money", 0);
        defaults.setComments("rewards.survived.money", List.of(
                "Vault money given to players who survived the mode. 0 = no money reward."));
        defaults.set("rewards.survived.items", new ArrayList<>());
        defaults.setComments("rewards.survived.items", List.of(
                "Items given to survivors. Format: \"material_name quantity\"",
                "Example:",
                "  - \"diamond 3\"",
                "  - \"golden_apple 1\""));
        defaults.set("rewards.survived.badges", new ArrayList<>());
        defaults.setComments("rewards.survived.badges", List.of(
                "Badge IDs granted to survivors. Must match badge IDs in badges.yml.",
                "Example:",
                "  - \"survivor_chain\""));
        defaults.set("rewards.survived.commands", new ArrayList<>());
        defaults.setComments("rewards.survived.commands", List.of(
                "Console commands run for each survivor. Use %player%.",
                "Example:",
                "  - \"give %player% experience_bottle 5\""));

        defaults.set("rewards.survived.kills", 0);
        defaults.setComments("rewards.survived.kills", List.of("Kills added to the stats of survivors."));
        defaults.set("rewards.survived.s-kills", 0);
        defaults.setComments("rewards.survived.s-kills", List.of("S-kills added to the stats of survivors."));

        // Died rewards — given to players who died during the mode
        defaults.set("rewards.died.money", 0);
        defaults.setComments("rewards.died.money", List.of(
                "Consolation money for players who died. 0 = nothing."));
        defaults.set("rewards.died.items", new ArrayList<>());
        defaults.set("rewards.died.badges", new ArrayList<>());
        defaults.set("rewards.died.commands", new ArrayList<>());

        // Bonus rewards — triggered by mode-specific events (e.g., tutorial completion)
        defaults.setComments("rewards.bonus", List.of(
                "Bonus rewards triggered by mode-specific events.",
                "Each key is a bonus ID that mode code can trigger via ModeResultsService.grantBonus().",
                "Example:",
                "  tutorial-complete:",
                "    money: 1000",
                "    badge: \"tutorial_master\"",
                "    commands:",
                "      - \"broadcast %player% completed the tutorial!\""));

        try {
            defaults.save(configFile);
        } catch (IOException e) {
            plugin.getLogger().severe("Failed to create default config for mode: " + modeName);
        }
    }
}
