package com.blockforge.chaoscraft;

import com.blockforge.chaoscraft.api.mode.ModeManager;
import com.blockforge.chaoscraft.api.music.MusicManager;
import com.blockforge.chaoscraft.api.timer.ModeTimer;
import com.blockforge.chaoscraft.commands.*;
import com.blockforge.chaoscraft.integration.PlaceholderExpansion;
import com.blockforge.chaoscraft.modes.chain.ChainMode;
import com.blockforge.chaoscraft.modes.corruption.CorruptionMode;
import com.blockforge.chaoscraft.modes.devilsdream.DevilsDreamMode;
import com.blockforge.chaoscraft.api.points.ModePointsListener;
import com.blockforge.chaoscraft.api.points.ModePointsService;
import com.blockforge.chaoscraft.api.points.PointsCommand;
import com.blockforge.chaoscraft.api.timer.ModeTimerHud;
import com.blockforge.chaoscraft.services.claims.ClaimsService;
import com.blockforge.chaoscraft.services.claims.ClaimVisualization;
import com.blockforge.chaoscraft.services.claims.ClaimCommand;
import com.blockforge.chaoscraft.services.codes.CodesChatListener;
import com.blockforge.chaoscraft.services.codes.CodesService;
import com.blockforge.chaoscraft.services.performance.PerformanceCommand;
import com.blockforge.chaoscraft.services.performance.PerformanceService;
import com.blockforge.chaoscraft.services.placeholders.CCPlaceholders;
import com.blockforge.chaoscraft.services.placeholders.TitleScreenPlaceholders;
import com.blockforge.chaoscraft.services.play.PlayService;
import com.blockforge.chaoscraft.services.settings.SettingsService;
import com.blockforge.chaoscraft.services.titlescreen.TitleScreenService;
import com.blockforge.chaoscraft.services.useragreement.UserAgreementService;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.logging.Level;
import java.util.stream.Collectors;

public class ChaosCraftPlugin extends JavaPlugin {

    private static ChaosCraftPlugin instance;

    // Core APIs
    private ModeTimer modeTimer;
    private ModeManager modeManager;
    private MusicManager musicManager;
    private PerformanceService performanceService;
    private com.blockforge.chaoscraft.api.combat.ChaosDamage chaosDamage;
    private com.blockforge.chaoscraft.api.difficulty.DifficultyService difficultyService;
    private com.blockforge.chaoscraft.web.WebService webService;
    private com.blockforge.chaoscraft.packs.PackService packService;

    // 4.0 ported services
    private NamespacedKey itemTagsKey;
    private final Map<String, YamlConfiguration> yamlRegistry = new LinkedHashMap<>();
    private TitleScreenService titleScreenService;
    private SettingsService settingsService;
    private CodesService codesService;
    private UserAgreementService userAgreementService;
    private PlayService playService;
    private ClaimsService claimsService;
    private ModePointsService modePointsService;
    private ModeTimerHud modeTimerHud;
    private com.blockforge.chaoscraft.api.mode.ModeResultsService modeResultsService;
    private com.blockforge.chaoscraft.api.mode.ModeRestrictionListener modeRestrictionListener;
    private com.blockforge.chaoscraft.weapons.ivory.IvoryService ivoryService;
    private com.blockforge.chaoscraft.updater.UpdateChecker updateChecker;
    private com.blockforge.chaoscraft.services.stats.PlayerStatsService playerStatsService;
    private com.blockforge.chaoscraft.services.badges.BadgeService badgeService;
    private com.blockforge.chaoscraft.services.badges.BadgeMenu badgeMenu;
    private com.blockforge.chaoscraft.services.shop.ShopService shopService;
    private com.blockforge.chaoscraft.services.shop.gui.ShopGUIListener shopGUIListener;
    private com.blockforge.chaoscraft.services.mobspawn.MobSpawnService mobSpawnService;
    private com.blockforge.chaoscraft.services.todo.TodoStorage todoStorage;
    private com.blockforge.chaoscraft.services.words.ArmageddonWords armageddonWords;
    private final com.blockforge.chaoscraft.api.hud.Flashing flashing = new com.blockforge.chaoscraft.api.hud.Flashing(this);

    // Per-player join tick tracker for BetterHud animation sync
    private final Map<UUID, Long> playerJoinTicks = new HashMap<>();

    @Override
    public void onEnable() {
        instance = this;
        saveDefaultConfig();
        // Files a server already has get the comments they come with today
        for (String name : List.of("config.yml", "performance.yml", "packs.yml", "armageddon.yml", "Play.yml",
                "SettingsConfig.yml", "CodesConfig.yml")) {
            com.blockforge.chaoscraft.api.mode.Notes.fill(new File(getDataFolder(), name), getResource(name), getLogger());
        }

        // Item tags key
        itemTagsKey = new NamespacedKey(this, "itemtags");

        // Ensure data layout and load YAML files
        ensureDataLayout();
        int loaded = reloadAllYaml();
        getLogger().info("Loaded " + loaded + " YAML file(s).");

        // Initialize core APIs
        modeTimer = new ModeTimer(this);
        modeManager = new ModeManager(this);
        musicManager = new MusicManager(this);
        chaosDamage = new com.blockforge.chaoscraft.api.combat.ChaosDamage();
        getServer().getPluginManager().registerEvents(chaosDamage, this);
        difficultyService = new com.blockforge.chaoscraft.api.difficulty.DifficultyService(getDataFolder(), getLogger());
        webService = new com.blockforge.chaoscraft.web.WebService(this);
        packService = new com.blockforge.chaoscraft.packs.PackService(this);
        getServer().getPluginManager().registerEvents(packService, this);
        // Hits on the dodge modes' bosses
        getServer().getPluginManager().registerEvents(new com.blockforge.chaoscraft.api.dodge.BossListener(), this);

        // Register modes
        CorruptionMode corruptionMode = new CorruptionMode(this);
        modeManager.registerMode(corruptionMode);

        DevilsDreamMode devilsDreamMode = new DevilsDreamMode(this);
        modeManager.registerMode(devilsDreamMode);

        com.blockforge.chaoscraft.modes.bluemoon.BlueMoonMode blueMoonMode =
                new com.blockforge.chaoscraft.modes.bluemoon.BlueMoonMode(this);
        modeManager.registerMode(blueMoonMode);

        com.blockforge.chaoscraft.modes.freezingice.FreezingIceMode freezingIceMode =
                new com.blockforge.chaoscraft.modes.freezingice.FreezingIceMode(this);
        modeManager.registerMode(freezingIceMode);

        ChainMode chainMode = new ChainMode(this);
        modeManager.registerMode(chainMode);

        com.blockforge.chaoscraft.modes.doom.DoomMode doomMode =
                new com.blockforge.chaoscraft.modes.doom.DoomMode(this);
        modeManager.registerMode(doomMode);

        com.blockforge.chaoscraft.modes.fluffy.FluffyMode fluffyMode =
                new com.blockforge.chaoscraft.modes.fluffy.FluffyMode(this);
        modeManager.registerMode(fluffyMode);

        com.blockforge.chaoscraft.modes.seer.SeerMode seerMode =
                new com.blockforge.chaoscraft.modes.seer.SeerMode(this);
        modeManager.registerMode(seerMode);

        com.blockforge.chaoscraft.modes.tutorial.TutorialMode tutorialMode =
                new com.blockforge.chaoscraft.modes.tutorial.TutorialMode(this);
        modeManager.registerMode(tutorialMode);

        modeManager.registerMode(new com.blockforge.chaoscraft.modes.daybreak.DaybreakMode(this));
        modeManager.registerMode(new com.blockforge.chaoscraft.modes.bloodnight.BloodNightMode(this));
        modeManager.registerMode(new com.blockforge.chaoscraft.modes.oblivion.OblivionMode(this));

        // Initialize performance service
        performanceService = new PerformanceService(this);
        performanceService.initialize();
        if (getServer().getPluginManager().isPluginEnabled("ModelEngine")) {
            getServer().getPluginManager().registerEvents(
                    new com.blockforge.chaoscraft.services.performance.ModelTextCache(this), this);
        }
        getServer().getPluginManager().registerEvents(
                new com.blockforge.chaoscraft.services.performance.EmptyServerCleanup(this), this);

        // Initialize title screen service
        if (getConfig().getBoolean("title-screen.enabled", true)) {
            titleScreenService = new TitleScreenService(this);
            getLogger().info("Title screen service enabled.");
        } else {
            getLogger().info("Title screen disabled in config.yml.");
        }

        // Initialize settings service
        settingsService = new SettingsService(this);
        settingsService.initialize();
        getLogger().info("Settings service enabled.");

        // Initialize codes service
        codesService = new CodesService(this);
        codesService.initialize();
        getLogger().info("Codes service enabled.");

        // Initialize user agreement service
        userAgreementService = new UserAgreementService(this);
        userAgreementService.initialize();
        getLogger().info("User Agreement service enabled.");

        // Initialize play service
        playService = new PlayService(this);
        playService.initialize();
        getLogger().info("Play service enabled.");

        // Initialize claims service
        claimsService = new ClaimsService(this);
        claimsService.initialize();

        // Initialize Mode Points service
        modePointsService = new ModePointsService(this);
        modePointsService.initialize();

        // Initialize Player Stats service (kills, s-kills, mode survivals)
        playerStatsService = new com.blockforge.chaoscraft.services.stats.PlayerStatsService(this);
        playerStatsService.initialize();

        // Initialize Badge service
        try {
            badgeService = new com.blockforge.chaoscraft.services.badges.BadgeService(this);
            badgeMenu = new com.blockforge.chaoscraft.services.badges.BadgeMenu(badgeService);
        } catch (java.io.IOException | java.sql.SQLException e) {
            getLogger().log(java.util.logging.Level.SEVERE, "[Badges] Badges are off", e);
        }

        // Initialize Shop service
        shopService = new com.blockforge.chaoscraft.services.shop.ShopService(this);
        shopService.initialize();

        // Initialize universal mob spawn service
        mobSpawnService = new com.blockforge.chaoscraft.services.mobspawn.MobSpawnService(this);

        // Initialize to-do list system
        todoStorage = new com.blockforge.chaoscraft.services.todo.TodoStorage(this);

        // The words that flash in Armageddon
        armageddonWords = new com.blockforge.chaoscraft.services.words.ArmageddonWords(this);
        if (getServer().getPluginManager().getPlugin("ChaosCraftSpecialModes") != null) {
            getLogger().warning("ChaosCraftSpecialModes is part of ChaosCraft now. Remove its jar, or Armageddon has no words.");
        }

        // Initialize Mode Timer HUD
        modeTimerHud = new ModeTimerHud(this);

        // Initialize Mode Results Service
        modeResultsService = new com.blockforge.chaoscraft.api.mode.ModeResultsService(this);

        // Initialize Mode Restriction Listener
        modeRestrictionListener = new com.blockforge.chaoscraft.api.mode.ModeRestrictionListener(this);
        getServer().getPluginManager().registerEvents(modeRestrictionListener, this);

        // Initialize update checker
        updateChecker = new com.blockforge.chaoscraft.updater.UpdateChecker(this);
        getLogger().info("Update checker ready. Use /cc update check to check for updates.");

        // Register codes chat listener
        getServer().getPluginManager().registerEvents(new CodesChatListener(this, codesService), this);

        // Register Mode Points listener
        getServer().getPluginManager().registerEvents(new ModePointsListener(this, modePointsService), this);

        // Register Kill Tracking listener
        if (playerStatsService != null) {
            getServer().getPluginManager().registerEvents(
                    new com.blockforge.chaoscraft.services.stats.KillTrackingListener(this, playerStatsService), this);
        }

        if (badgeService != null) {
            getServer().getPluginManager().registerEvents(
                    new com.blockforge.chaoscraft.services.badges.BadgeWatch(badgeService), this);
            getServer().getPluginManager().registerEvents(badgeMenu, this);
        }

        // Register Shop GUI listener
        if (shopService != null) {
            shopGUIListener = new com.blockforge.chaoscraft.services.shop.gui.ShopGUIListener(this, shopService);
            getServer().getPluginManager().registerEvents(shopGUIListener, this);
        }

        // Register claims listener
        if (claimsService.isEnabled()) {
            var claimViz = new ClaimVisualization(this);
            getServer().getPluginManager().registerEvents(
                    new com.blockforge.chaoscraft.services.claims.ClaimListener(this, claimsService.getManager()), this);

            // Register claim commands
            var claimCmd = new ClaimCommand(this, claimViz);
            for (String cmdName : new String[]{"claim", "trust", "untrust", "trustlist", "claimblocks"}) {
                var cmd = getCommand(cmdName);
                if (cmd != null) {
                    cmd.setExecutor(claimCmd);
                    cmd.setTabCompleter(claimCmd);
                }
            }
        }

        // Initialize Celestial Ivory weapon
        ivoryService = new com.blockforge.chaoscraft.weapons.ivory.IvoryService(this);
        ivoryService.initialize();

        // Register commands
        registerCommands();

        // Register PlaceholderAPI expansions (deferred to next tick so PAPI is fully initialized)
        if (getServer().getPluginManager().getPlugin("PlaceholderAPI") != null) {
            Bukkit.getScheduler().runTask(this, () -> {
                try {
                    // All chaoscraft placeholders in one expansion (game-mode + title screen)
                    new PlaceholderExpansion(this).register();
                    getLogger().info("[PlaceholderAPI] Registered 'chaoscraft' expansion (game-mode + title screen).");

                    // Cross-service placeholders (%cc_*%)
                    new CCPlaceholders(titleScreenService, codesService, settingsService, userAgreementService, playService).register();
                    getLogger().info("[PlaceholderAPI] Registered 'cc' cross-service expansion.");
                } catch (Exception e) {
                    getLogger().severe("[PlaceholderAPI] Failed to register expansions: " + e.getMessage());
                    e.printStackTrace();
                }
            });
        } else {
            getLogger().warning("PlaceholderAPI not found — placeholders will not be available.");
        }

        // Register event listeners
        getServer().getPluginManager().registerEvents(modeManager, this);
        modeManager.settleColors();
        modeManager.watchHeights();
        modeManager.getAllModes().forEach(mode ->
                com.blockforge.chaoscraft.api.dodge.SimpleAttacks.settle(this, mode));
        // Remove mode displays left behind by an older version or a crash
        for (org.bukkit.World world : getServer().getWorlds()) {
            com.blockforge.chaoscraft.api.display.DisplayBuilder.cleanupAllDisplaysInWorld(world);
        }
        getServer().getPluginManager().registerEvents(musicManager, this);

        // Per-player join tick tracker + global reset commands
        getServer().getPluginManager().registerEvents(new org.bukkit.event.Listener() {
            @org.bukkit.event.EventHandler
            public void onJoin(org.bukkit.event.player.PlayerJoinEvent e) {
                playerJoinTicks.put(e.getPlayer().getUniqueId(), (long) getServer().getCurrentTick());

                // Return an inventory still held by the title screen (after a crash, or if it was switched off)
                if (com.blockforge.chaoscraft.services.titlescreen.TitleScreenInventory
                        .restore(ChaosCraftPlugin.this, e.getPlayer())) {
                    e.getPlayer().setGravity(true);
                    e.getPlayer().setInvisible(false);
                }

                // Global reset commands: run when player joins and NO mode is active
                if (!modeManager.isAnyModeActive()) {
                    var resetCmds = getConfig().getStringList("global-reset-commands");
                    for (String cmd : resetCmds) {
                        String resolved = cmd.replace("%player%", e.getPlayer().getName());
                        getServer().getScheduler().runTaskLater(ChaosCraftPlugin.this, () -> {
                            getServer().dispatchCommand(getServer().getConsoleSender(), resolved);
                        }, 20L); // Small delay to let player fully load
                    }
                }
            }
            @org.bukkit.event.EventHandler
            public void onQuit(org.bukkit.event.player.PlayerQuitEvent e) {
                playerJoinTicks.remove(e.getPlayer().getUniqueId());
            }
        }, this);

        // Dependency check logging
        checkDependency("MythicMobs", "Used for mode mobs");
        checkDependency("PlaceholderAPI", "Required for title screen placeholders and HUD");
        checkDependency("ModelEngine", "Optional — used for boss model overlays");
        checkDependency("MythicCrucible", "Optional — used for custom items");
        checkDependency("ItemsAdder", "Optional — used for custom portal blocks");

        // Initial config load for all services (same as /cc reload but on startup)
        reload();

        getLogger().info("ChaosCraft v" + getDescription().getVersion() + " enabled.");
    }

    /**
     * Log whether a dependency plugin is loaded, with a description of what it's used for.
     */
    private void checkDependency(String pluginName, String description) {
        if (getServer().getPluginManager().getPlugin(pluginName) != null) {
            getLogger().info("[Dependency] " + pluginName + " found — " + description);
        } else {
            getLogger().warning("[Dependency] " + pluginName + " NOT found — " + description);
        }
    }

    @Override
    public void onDisable() {
        // Each step runs on its own, so one failure never skips the rest.

        // First, so no request arrives while things are being torn down
        if (webService != null) shutdownStep("web panel", () -> webService.stop());
        if (packService != null) shutdownStep("resource packs", () -> packService.stop());
        shutdownStep("fair-play test", com.blockforge.chaoscraft.api.dodge.FairPlay::stop);

        // Safety: force-revert FreezingIce block-friction override in case
        // the server is stopping mid-mode. Idempotent if not applied.
        shutdownStep("ice friction", () ->
                com.blockforge.chaoscraft.modes.freezingice.FreezingIceFrictionOverride.revert(this));

        // End active mode if running, then finish any terrain still being restored
        if (modeManager != null) {
            shutdownStep("active mode", () -> {
                if (modeManager.isAnyModeActive()) modeManager.stopActiveMode();
            });
            shutdownStep("terrain restore", () -> modeManager.getPendingCleanups().finishAll());
        }

        if (performanceService != null) shutdownStep("performance", () -> performanceService.shutdown());

        // Clean up title screen sessions
        if (titleScreenService != null) {
            for (Player player : Bukkit.getOnlinePlayers()) {
                shutdownStep("title screen", () -> titleScreenService.endSession(player.getUniqueId()));
            }
            shutdownStep("ping tracker", () -> titleScreenService.getPingTracker().stop());
        }

        if (claimsService != null) shutdownStep("claims", () -> claimsService.shutdown());
        if (mobSpawnService != null) shutdownStep("mob spawning", () -> mobSpawnService.shutdown());
        if (playerStatsService != null) shutdownStep("stats", () -> playerStatsService.shutdown());
        if (badgeService != null) shutdownStep("badges", () -> badgeService.shutdown());
        if (shopService != null) shutdownStep("shop", () -> shopService.shutdown());
        if (todoStorage != null) shutdownStep("to-do storage", () -> todoStorage.close());
        if (modeTimer != null) shutdownStep("timer", () -> modeTimer.stop());

        getLogger().info("ChaosCraft disabled.");
        instance = null;
    }

    private void shutdownStep(String what, Runnable action) {
        try {
            action.run();
        } catch (Throwable t) {
            getLogger().log(java.util.logging.Level.SEVERE, "Shutdown step failed: " + what, t);
        }
    }
    private void registerCommands() {
        // Main /chaoscraft (/cc) command -- handles: timer, devs, reload, exempt, dog, debug,
        // AND new subcommands: entertitlescreen, exittitlescreen, item, itemtag, settings, codes, useragreement, play
        var ccCmd = getCommand("chaoscraft");
        if (ccCmd != null) {
            var handler = new ChaosCraftCommand(this);
            ccCmd.setExecutor(handler);
            ccCmd.setTabCompleter(handler);
        }

        var triggerCmd = getCommand("triggermode");
        if (triggerCmd != null) {
            var handler = new TriggerModeCommand(this);
            triggerCmd.setExecutor(handler);
            triggerCmd.setTabCompleter(handler);
        }

        var endCmd = getCommand("endmode");
        if (endCmd != null) {
            var handler = new EndModeCommand(this);
            endCmd.setExecutor(handler);
            endCmd.setTabCompleter(handler);
        }

        // Celestial Ivory
        var ivoryCmd = getCommand("ivory");
        if (ivoryCmd != null && ivoryService != null) {
            var handler = new com.blockforge.chaoscraft.weapons.ivory.IvoryCommand(this, ivoryService);
            ivoryCmd.setExecutor(handler);
            ivoryCmd.setTabCompleter(handler);
        }

        var perfCmd = getCommand("ccperformance");
        if (perfCmd != null) {
            var handler = new PerformanceCommand(this, performanceService);
            perfCmd.setExecutor(handler);
            perfCmd.setTabCompleter(handler);
        }

        // Standalone /settings command
        var settingsCmd = getCommand("settings");
        if (settingsCmd != null) {
            var handler = new SettingsCommand(this);
            settingsCmd.setExecutor(handler);
            settingsCmd.setTabCompleter(handler);
        }

        // Standalone /codes command
        var codesCmd = getCommand("codes");
        if (codesCmd != null) {
            var handler = new CodesCommand(this);
            codesCmd.setExecutor(handler);
            codesCmd.setTabCompleter(handler);
        }

        // Standalone /itemtag command
        var itemTagCmd = getCommand("itemtag");
        if (itemTagCmd != null) {
            var handler = new ItemTagStandaloneCommand(this);
            itemTagCmd.setExecutor(handler);
            itemTagCmd.setTabCompleter(handler);
        }

        // /shop command (standalone, opens shop GUI)
        var shopCmd = getCommand("shop");
        if (shopCmd != null && shopService != null && shopGUIListener != null) {
            var handler = new com.blockforge.chaoscraft.services.shop.ShopCommand(this, shopService, shopGUIListener);
            shopCmd.setExecutor(handler);
            shopCmd.setTabCompleter(handler);
        }

        // /todo command (interactive chat to-do list)
        var todoCmd = getCommand("todo");
        if (todoCmd != null && todoStorage != null) {
            var todoHandler = new com.blockforge.chaoscraft.services.todo.TodoCommand(this, todoStorage);
            todoCmd.setExecutor(todoHandler);
            todoCmd.setTabCompleter(todoHandler);
        }

        // /badges command
        var badgesCmd = getCommand("badges");
        if (badgesCmd != null && badgeService != null) {
            var handler = new com.blockforge.chaoscraft.services.badges.BadgeCommand(badgeService, badgeMenu);
            badgesCmd.setExecutor(handler);
            badgesCmd.setTabCompleter(handler);
        }

        // /hunter placeholders, which Armageddon's script uses
        var hunterCmd = getCommand("hunter");
        if (hunterCmd != null) {
            var handler = new HunterCommand(armageddonWords);
            hunterCmd.setExecutor(handler);
            hunterCmd.setTabCompleter(handler);
        }

        // /points command
        var pointsCmd = getCommand("points");
        if (pointsCmd != null) {
            var handler = new PointsCommand(this);
            pointsCmd.setExecutor(handler);
            pointsCmd.setTabCompleter(handler);
        }
    }

    public void reload() {
        long reloadStart = System.currentTimeMillis();

        reloadConfig();
        reloadAllYaml();
        difficultyService.load();

        long t = System.currentTimeMillis();
        modeManager.reloadConfigs();
        getLogger().info("[Reload] Mode configs in " + (System.currentTimeMillis() - t) + "ms");

        musicManager.reload();

        // Reload service configs
        if (performanceService != null) performanceService.reload();
        if (titleScreenService != null) titleScreenService.loadConfig();
        if (settingsService != null) settingsService.loadConfig();
        if (codesService != null) codesService.loadConfig();
        if (playService != null) playService.reload();
        if (claimsService != null) claimsService.reload();
        if (modePointsService != null) modePointsService.reload();
        if (playerStatsService != null) playerStatsService.reload();
        if (badgeService != null) badgeService.reload();
        if (shopService != null) shopService.reload();
        if (armageddonWords != null) armageddonWords.load();

        getLogger().info("[Reload] Services in " + (System.currentTimeMillis() - reloadStart) + "ms");

        if (mobSpawnService != null) mobSpawnService.mobs().load();

        // Each mode's own config and attack configs
        for (var mode : modeManager.getAllModes()) {
            t = System.currentTimeMillis();
            reloadModeFiles(mode);
            refreshMobSpawning(mode);
            if (mode.getAttackRegistry() != null) mode.getAttackRegistry().reloadConfigs();
            com.blockforge.chaoscraft.api.dodge.SimpleAttacks.settle(this, mode);
            getLogger().info("[Reload] " + mode.getName() + " in " + (System.currentTimeMillis() - t) + "ms");
        }

        var modePacks = java.util.List.of(com.blockforge.chaoscraft.modes.daybreak.SunPack.of(this),
                com.blockforge.chaoscraft.modes.bloodnight.BloodPack.of(this), com.blockforge.chaoscraft.modes.oblivion.OblivionPack.of(this));
        modePacks.forEach(com.blockforge.chaoscraft.packs.SoundPack::write);

        // The panel last, so it starts with everything else already loaded
        webService.start();
        // After the panel: it hosts the pack files
        packService.load();
        if (badgeService != null) badgeService.addPack();
        modePacks.forEach(com.blockforge.chaoscraft.packs.SoundPack::list);

        long totalMs = System.currentTimeMillis() - reloadStart;
        getLogger().info("ChaosCraft configuration reloaded in " + totalMs + "ms");
    }

    /** Re-reads one mode's settings file after it was changed. */
    public void reloadModeSettings(com.blockforge.chaoscraft.api.mode.AbstractMode mode) {
        mode.getModeConfig().load();
        reloadModeFiles(mode);
        refreshMobSpawning(mode);
    }

    /** Gives a running mode, and the mobs already out, the mob list and limits now in the mode's file. */
    private void refreshMobSpawning(com.blockforge.chaoscraft.api.mode.AbstractMode mode) {
        if (mobSpawnService == null || !mobSpawnService.tracks(mode.getName())) return;
        java.io.File file = new java.io.File(mode.getModeConfig().getModeFolder(), mode.getName() + ".yml");
        mobSpawnService.update(mode.getName(), new com.blockforge.chaoscraft.services.mobspawn.MobSpawnConfig(
                org.bukkit.configuration.file.YamlConfiguration.loadConfiguration(file)));
    }

    private void reloadModeFiles(com.blockforge.chaoscraft.api.mode.AbstractMode mode) {
        modeManager.refreshLook(mode);
        if (mode instanceof CorruptionMode m) m.getCorruptionConfig().load();
        else if (mode instanceof DevilsDreamMode m) m.getDreamConfig().load();
        else if (mode instanceof com.blockforge.chaoscraft.modes.bluemoon.BlueMoonMode m) {
            m.getMoonConfig().load();
            m.getBossManager().applySettings();
        }
        else if (mode instanceof com.blockforge.chaoscraft.modes.freezingice.FreezingIceMode m) m.getIceConfig().load();
        else if (mode instanceof ChainMode m) m.getChainConfig().load();
        else if (mode instanceof com.blockforge.chaoscraft.modes.doom.DoomMode m) m.getDoomConfig().load();
        else if (mode instanceof com.blockforge.chaoscraft.modes.fluffy.FluffyMode m) m.getFluffyConfig().load();
        else if (mode instanceof com.blockforge.chaoscraft.modes.seer.SeerMode m) {
            m.getSeerConfig().load();
            m.getBossManager().applySettings();
        }
        else if (mode instanceof com.blockforge.chaoscraft.modes.tutorial.TutorialMode m) m.getTutorialConfig().load();
        else if (mode instanceof com.blockforge.chaoscraft.modes.daybreak.DaybreakMode m) m.getSunConfig().load();
        else if (mode instanceof com.blockforge.chaoscraft.modes.bloodnight.BloodNightMode m) m.reload();
        else if (mode instanceof com.blockforge.chaoscraft.modes.oblivion.OblivionMode m) m.reload();
    }

    // ---- Data layout ----

    private void ensureDataLayout() {
        if (!getDataFolder().exists()) getDataFolder().mkdirs();

        // Title screen default config
        File titleScreenFile = new File(getDataFolder(), "titlescreen.yml");
        String defaultYaml = """
                    # ChaosCraft Title Screen Configuration

                    # What players see who just joined, until they leave it. config.yml can switch it off
                    TitleScreen:
                      # Where they stand meanwhile. yaw and pitch are where they look
                      TeleportLocation:
                        world: "CC"
                        x: 1331.65
                        y: 107.00
                        z: -657.95
                        yaw: 1891.05
                        pitch: 0.90

                      # Other players cannot see them
                      Invisible: true
                      # Does nothing: nothing looks at it
                      Invincible: true
                      # They neither see the chat nor write in it
                      ChatDisabled: true
                      # They cannot walk away, only look around
                      MovementDisabled: true
                      # They do not fall, so the place can be in the air
                      ZeroGravity: true
                      # true = mobs leave them alone
                      Untargetable: false
                      # true = they cannot use commands
                      CommandsDisabled: false

                      # What the server does for them, a step a line. wait 20 = one second, %player% is their name
                      Commands:
                        # As soon as they join
                        OnJoin:
                          - execute console command "say %player% joined the server!"
                          - execute console command "gamemode adventure %player%"
                          - wait 100
                          - execute console command "say OnJoin script finishing"
                          - nextpart

                        # Once loading is at 100%
                        DoneLoading:
                          - execute console command "say %player% has finished loading!"
                          - wait 20
                          - execute console command "give %player% diamond 1"

                        # Once they have typed the code from the screen into the chat
                        VerificationSuccess:
                          - execute console command "say %player% has verified their resource pack!"
                          - wait 10
                          - execute console command "cc exittitlescreen %player%"

                      # What a click does. The first one whose Conditions are all true counts
                      LeftClick:
                        Example:
                          # Placeholders, without their %, and what each has to say for it. {} = always
                          Conditions: {}
                          # What happens then, a step a line
                          Actions:
                            - execute console command "say %player% left-clicked!"
                            - wait 10
                            - execute console command "cc exittitlescreen %player%"
                    """;
        if (titleScreenFile.exists()) {
            com.blockforge.chaoscraft.api.mode.Notes.fill(titleScreenFile,
                    new ByteArrayInputStream(defaultYaml.getBytes(StandardCharsets.UTF_8)), getLogger());
        } else {
            try (var w = new OutputStreamWriter(new FileOutputStream(titleScreenFile), StandardCharsets.UTF_8)) {
                w.write(defaultYaml);
            } catch (IOException e) {
                getLogger().warning("Failed to write default titlescreen.yml: " + e.getMessage());
            }
        }
    }

    // ---- YAML registry ----

    /**
     * Reads every YAML file once, to warn about broken ones, and returns how many are fine. They are not
     * kept: the modes read their own, and all of them together take a lot of memory.
     */
    public int reloadAllYaml() {
        yamlRegistry.clear();
        int fine = 0;
        File base = getDataFolder();
        if (!base.exists()) return 0;

        List<File> files = new ArrayList<>();
        collectYaml(base, files);
        for (File f : files) {
            if (loadYaml(relativizePath(base, f), f) != null) fine++;
        }
        return fine;
    }

    private YamlConfiguration loadYaml(String key, File file) {
        YamlConfiguration yc = new YamlConfiguration();
        try {
            yc.load(file);
            return yc;
        } catch (InvalidConfigurationException | IOException e) {
            getLogger().warning("Failed to load YAML " + key + ": " + e.getMessage());
            return null;
        }
    }

    private void collectYaml(File root, List<File> out) {
        File[] arr = root.listFiles();
        if (arr == null) return;
        for (File f : arr) {
            if (f.isDirectory()) collectYaml(f, out);
            else if (f.getName().toLowerCase(Locale.ROOT).endsWith(".yml")) out.add(f);
        }
    }

    private String relativizePath(File base, File target) {
        String b = base.getAbsolutePath().replace('\\', '/');
        String t = target.getAbsolutePath().replace('\\', '/');
        if (t.startsWith(b)) t = t.substring(b.length());
        if (t.startsWith("/")) t = t.substring(1);
        return t;
    }

    /** One of the plugin's YAML files, read when it is first asked for after a reload; null when it is not there. */
    public YamlConfiguration yaml(String key) {
        return yamlRegistry.computeIfAbsent(key, k -> {
            File file = new File(getDataFolder(), k);
            return file.isFile() ? loadYaml(k, file) : null;
        });
    }

    // ---- Item Tags (PDC-based) ----

    public NamespacedKey getItemTagsKey() { return itemTagsKey; }

    public Set<String> getItemTags(ItemStack item) {
        if (item == null || item.getType() == Material.AIR) return new LinkedHashSet<>();
        ItemMeta meta = item.getItemMeta();
        if (meta == null) return new LinkedHashSet<>();
        PersistentDataContainer pdc = meta.getPersistentDataContainer();
        String raw = pdc.get(itemTagsKey, PersistentDataType.STRING);
        if (raw == null || raw.isEmpty()) return new LinkedHashSet<>();
        LinkedHashSet<String> set = new LinkedHashSet<>();
        for (String p : raw.split(";")) {
            String s = p.trim();
            if (!s.isEmpty()) set.add(s);
        }
        return set;
    }

    public void setItemTags(ItemStack item, Collection<String> tags) {
        if (item == null || item.getType() == Material.AIR) return;
        ItemMeta meta = item.getItemMeta();
        if (meta == null) return;
        String joined = tags.stream().map(s -> s.replace(";", "").trim()).filter(s -> !s.isEmpty())
                .collect(Collectors.joining(";"));
        PersistentDataContainer pdc = meta.getPersistentDataContainer();
        if (joined.isEmpty()) pdc.remove(itemTagsKey);
        else pdc.set(itemTagsKey, PersistentDataType.STRING, joined);
        item.setItemMeta(meta);
    }

    public boolean addItemTag(ItemStack item, String tag) {
        if (tag == null) return false;
        String clean = tag.replace(";", "").trim();
        if (clean.isEmpty()) return false;
        Set<String> set = getItemTags(item);
        boolean changed = set.add(clean);
        if (changed) setItemTags(item, set);
        return changed;
    }

    public boolean removeItemTag(ItemStack item, String tag) {
        if (tag == null) return false;
        String clean = tag.replace(";", "").trim();
        if (clean.isEmpty()) return false;
        Set<String> set = getItemTags(item);
        boolean changed = set.remove(clean);
        if (changed) setItemTags(item, set);
        return changed;
    }

    public boolean hasItemTag(ItemStack item, String tag) {
        if (tag == null) return false;
        String clean = tag.replace(";", "").trim();
        return !clean.isEmpty() && getItemTags(item).contains(clean);
    }

    // ---- Radiant Core item factory ----

    public ItemStack createRadiantCoreItem() {
        YamlConfiguration yc = yaml("weapons/radiant_core.yml");
        String requiredTag = "radiant_core";
        if (yc != null) {
            requiredTag = Optional.ofNullable(yc.getString("required-item-tag")).orElse(requiredTag);
        }
        ItemStack item = new ItemStack(Material.NETHER_STAR, 1);
        ItemMeta meta = item.getItemMeta();
        meta.displayName(Component.text("\u00A76\u00A7lRadiant Core"));
        meta.addEnchant(Enchantment.MENDING, 1, true);
        meta.addItemFlags(ItemFlag.HIDE_ENCHANTS);
        meta.lore(List.of(
                Component.text("\u00A7bA stellar heart that siphons darkness."),
                Component.text("\u00A77Left-click to activate its radiant link."),
                Component.text("\u00A78Tag: " + requiredTag)
        ));
        item.setItemMeta(meta);
        addItemTag(item, requiredTag);
        return item;
    }

    // ---- Accessors ----

    public static ChaosCraftPlugin getInstance() { return instance; }
    public ModeTimer getModeTimer() { return modeTimer; }
    public ModeManager getModeManager() { return modeManager; }
    public MusicManager getMusicManager() { return musicManager; }
    public com.blockforge.chaoscraft.api.combat.ChaosDamage getChaosDamage() { return chaosDamage; }
    public com.blockforge.chaoscraft.api.difficulty.DifficultyService getDifficultyService() { return difficultyService; }
    public com.blockforge.chaoscraft.web.WebService getWebService() { return webService; }
    public com.blockforge.chaoscraft.packs.PackService getPackService() { return packService; }
    public PerformanceService getPerformanceService() { return performanceService; }
    public TitleScreenService getTitleScreenService() { return titleScreenService; }
    public SettingsService getSettingsService() { return settingsService; }
    public CodesService getCodesService() { return codesService; }
    public UserAgreementService getUserAgreementService() { return userAgreementService; }
    public PlayService getPlayService() { return playService; }
    public ClaimsService getClaimsService() { return claimsService; }
    public ModePointsService getModePointsService() { return modePointsService; }
    public ModeTimerHud getModeTimerHud() { return modeTimerHud; }
    public com.blockforge.chaoscraft.services.words.ArmageddonWords getArmageddonWords() { return armageddonWords; }
    public com.blockforge.chaoscraft.api.hud.Flashing getFlashing() { return flashing; }
    public com.blockforge.chaoscraft.api.mode.ModeResultsService getModeResultsService() { return modeResultsService; }
    public com.blockforge.chaoscraft.api.mode.ModeRestrictionListener getModeRestrictionListener() { return modeRestrictionListener; }
    public com.blockforge.chaoscraft.services.stats.PlayerStatsService getPlayerStatsService() { return playerStatsService; }
    public com.blockforge.chaoscraft.services.badges.BadgeService getBadgeService() { return badgeService; }
    public com.blockforge.chaoscraft.services.badges.BadgeMenu getBadgeMenu() { return badgeMenu; }
    public com.blockforge.chaoscraft.services.shop.ShopService getShopService() { return shopService; }
    public com.blockforge.chaoscraft.services.shop.gui.ShopGUIListener getShopGUIListener() { return shopGUIListener; }
    public com.blockforge.chaoscraft.updater.UpdateChecker getUpdateChecker() { return updateChecker; }
    public com.blockforge.chaoscraft.weapons.ivory.IvoryService getIvoryService() { return ivoryService; }
    public com.blockforge.chaoscraft.services.mobspawn.MobSpawnService getMobSpawnService() { return mobSpawnService; }

    /** Ticks remaining until next 20-tick cycle reset. Counts down 19→0, loops. */
    public int getPlayerJoinTicks(Player player) {
        Long joinTick = playerJoinTicks.get(player.getUniqueId());
        if (joinTick == null) return 0;
        long elapsed = (long) getServer().getCurrentTick() - joinTick;
        int inCycle = (int) (elapsed % 20); // 0→19
        return 19 - inCycle; // 19→0 countdown
    }

    /** Debug mode labels every attack in the game and writes about it in the console. */
    public boolean isDebug() {
        return getConfig().getBoolean("debug", false);
    }

    public void setDebug(boolean on) {
        getConfig().set("debug", on);
        saveConfig();
    }

    public void debug(String message) {
        if (isDebug()) {
            getLogger().log(Level.INFO, "[DEBUG] " + message);
        }
    }
}
