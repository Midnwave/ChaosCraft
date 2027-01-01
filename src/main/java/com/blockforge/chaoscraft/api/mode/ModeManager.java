package com.blockforge.chaoscraft.api.mode;

import com.blockforge.chaoscraft.ChaosCraftPlugin;
import com.blockforge.chaoscraft.api.terrain.Heights;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.scheduler.BukkitTask;

import java.util.*;

/**
 * Manages all registered game modes. Only one mode can be active at a time.
 */
public class ModeManager implements Listener {

    private final ChaosCraftPlugin plugin;
    private final Map<String, AbstractMode> registeredModes = new LinkedHashMap<>();
    private AbstractMode activeMode = null;
    private BukkitTask tickTask = null;
    // on-start-commands still running (they can "wait"), so ending early can stop them
    private CommandScriptRunner startScript = null;
    // on-player-ready-commands of those who came in late, which can wait too
    private final List<CommandScriptRunner> readyScripts = new ArrayList<>();
    private final PendingCleanups pendingCleanups = new PendingCleanups();
    private final ModeView view = new ModeView();
    private final ModeColors colors;
    private final ModeFog fog;
    private final Heights heights;

    public ModeManager(ChaosCraftPlugin plugin) {
        this.plugin = plugin;
        this.heights = new Heights(plugin);
        this.colors = new ModeColors(plugin);
        this.fog = new ModeFog(plugin);
    }

    // ---- Registration ----

    public void registerMode(AbstractMode mode) {
        registeredModes.put(mode.getName().toLowerCase(), mode);
        plugin.getLogger().info("Registered mode: " + mode.getName());
    }

    public AbstractMode getMode(String name) {
        return registeredModes.get(name.toLowerCase());
    }

    public Collection<AbstractMode> getAllModes() {
        return Collections.unmodifiableCollection(registeredModes.values());
    }

    public Set<String> getModeNames() {
        return Collections.unmodifiableSet(registeredModes.keySet());
    }

    // ---- Lifecycle ----

    /**
     * Start a mode by name. Returns false if another mode is already active or mode not found.
     */
    public boolean startMode(String name) {
        if (activeMode != null && activeMode.isActive()) {
            return false;
        }

        AbstractMode mode = registeredModes.get(name.toLowerCase());
        if (mode == null) {
            return false;
        }

        heights.mendAll();
        activeMode = mode;
        activeMode.setState(ModeState.STARTING);
        activeMode.resetTracking();
        activeMode.loadExemptPlayers();
        activeMode.onStarting();

        // Track all online players as surviving (they haven't died yet)
        var resultsService = plugin.getModeResultsService();
        for (Player p : plugin.getServer().getOnlinePlayers()) {
            activeMode.trackPlayer(p);
            if (resultsService != null && !mode.isShow()) {
                resultsService.trackPlayer(p.getUniqueId());
            }
        }

        view.show(mode.getModeConfig().getViewDistance());
        colors.show(mode);
        fog.show(mode);

        // Timer is NOT started here — it's controlled by /cc function startmodetimer
        // in the on-start-commands. This allows each mode to set its own duration/flash.
        // Set the expire callback so when the timer eventually runs out, mode ends.
        plugin.getModeTimer().setOnExpire(this::onTimerExpire);

        // Start music immediately (before on-start-commands and done)
        String musicId = mode.getModeConfig().getMusic();
        if (musicId != null && !musicId.isEmpty()) {
            plugin.getMusicManager().playModeMusic(mode);
        }

        // Start the tick loop early so HUD ticks and placeholders update during chargeup
        startTicking();

        // Execute on-start-commands with scripting support (wait, done).
        // "done" in the command list triggers finishModeStart() — this is when
        // attacks/spawning/music actually begin. If no "done", it fires after all commands.
        var commands = mode.getModeConfig().getOnStartCommands();
        startScript = new CommandScriptRunner(plugin, commands, this::finishModeStart);
        startScript.execute();

        plugin.getLogger().info("Mode starting: " + mode.getName() + " (running on-start-commands...)");
        return true;
    }

    /**
     * Called by CommandScriptRunner when "done" is reached (or end of commands).
     * This triggers the mode's actual gameplay — attacks, spawning, music, etc.
     */
    private void finishModeStart() {
        if (activeMode == null) return;

        // Call mode's onStart — this starts attacks, schedulers, music
        activeMode.onStart();
        activeMode.setState(ModeState.ACTIVE);
        if (!activeMode.isShow()) startCounting();

        plugin.getLogger().info("Mode fully started: " + activeMode.getName());
    }

    /** From now on it counts for badges and mode points. */
    private void startCounting() {
        if (plugin.getBadgeService() != null) plugin.getBadgeService().roundStarted(activeMode);

        // Start Mode Points session
        var pointsService = plugin.getModePointsService();
        if (pointsService != null) {
            pointsService.startSession();
        }
    }

    /** Cuts short the "wait" the start commands are in, so they go on after this many ticks. */
    public void hurryStart(long ticks) {
        if (startScript != null) startScript.hurry(ticks);
        readyScripts.forEach(script -> script.hurry(ticks));
    }

    /** The round has run its course. */
    public void endActiveMode() {
        end(true);
    }

    /** Staff or a shutdown end the round before it is over, so surviving it does not count for a badge. */
    public void stopActiveMode() {
        end(false);
    }

    /**
     * End the currently active mode. Every step runs on its own, so one failing
     * step never stops the rest of the cleanup. Also safe to call while the
     * server is shutting down, when nothing new can be scheduled.
     */
    private void end(boolean finished) {
        if (activeMode == null || activeMode.getState() == ModeState.ENDING) return;

        final AbstractMode mode = activeMode;
        mode.setState(ModeState.ENDING);

        // Stop the start script and tick loop
        step("start commands", () -> {
            if (startScript != null) startScript.cancel();
            startScript = null;
            readyScripts.forEach(CommandScriptRunner::cancel);
            readyScripts.clear();
        });
        step("tick loop", () -> {
            if (tickTask != null) tickTask.cancel();
            tickTask = null;
        });

        step("timer", () -> plugin.getModeTimer().stop());
        step("view distance", view::reset);
        step("light colors", colors::reset);
        step("fog", fog::reset);

        // Track mode survivals for surviving players
        reward(mode, "survival stats", () -> {
            var statsService = plugin.getPlayerStatsService();
            if (statsService == null) return;
            for (Player p : plugin.getServer().getOnlinePlayers()) {
                if (mode.hasSurvived(p)) {
                    statsService.incrementModeSurvivals(p.getUniqueId());
                }
            }
        });

        reward(mode, "badges", () -> {
            if (plugin.getBadgeService() != null) plugin.getBadgeService().roundEnded(mode, finished);
        });

        // Give rewards to survivors
        reward(mode, "rewards", mode::giveRewards);

        // Grant tutorial completion bonus to players who finished all steps
        step("tutorial bonus", () -> {
            if (!(mode instanceof com.blockforge.chaoscraft.modes.tutorial.TutorialMode tutorialMode)) return;
            var modeResults = plugin.getModeResultsService();
            if (modeResults == null) return;
            for (java.util.UUID uuid : tutorialMode.getTracker().getCompletedPlayers()) {
                Player completedPlayer = plugin.getServer().getPlayer(uuid);
                if (completedPlayer != null && completedPlayer.isOnline()) {
                    modeResults.grantBonus(completedPlayer, "tutorial-complete", mode.getModeConfig().get());
                }
            }
        });

        step("on-end commands", mode::runEndCommands);

        reward(mode, "mode points", () -> {
            var pointsService = plugin.getModePointsService();
            if (pointsService != null) pointsService.endSession();
        });

        step("timer HUD", () -> {
            var timerHud = plugin.getModeTimerHud();
            if (timerHud != null) timerHud.stopHud();
        });

        // Results show 10 seconds after the mode ends - pointless during a shutdown
        reward(mode, "results", () -> {
            var modeResults = plugin.getModeResultsService();
            if (modeResults != null && plugin.isEnabled()) modeResults.scheduleResults(mode);
        });

        step("player restore", () -> {
            var restrictionListener = plugin.getModeRestrictionListener();
            if (restrictionListener != null) restrictionListener.restorePlayers();
        });

        step("mode cleanup", mode::onEnd);

        mode.setState(ModeState.INACTIVE);
        plugin.getLogger().info("Mode ended: " + mode.getName());
        activeMode = null;
    }

    /** A step that is about what players get for the round. There is nothing like that for a mode they only look at. */
    private void reward(AbstractMode mode, String what, Runnable action) {
        if (!mode.isShow()) step(what, action);
    }

    private void step(String what, Runnable action) {
        try {
            action.run();
        } catch (Throwable t) {
            plugin.getLogger().log(java.util.logging.Level.SEVERE, "Mode end step failed: " + what, t);
        }
    }

    /** Slow restores (terrain, lava) that must be finished if the server stops first. */
    public PendingCleanups getPendingCleanups() {
        return pendingCleanups;
    }

    /**
     * Temporary mode entities are never saved to disk, so a tagged one that loads
     * from a chunk is a leftover from an older version or a crash.
     */
    @EventHandler
    public void onEntitiesLoad(org.bukkit.event.world.EntitiesLoadEvent event) {
        for (org.bukkit.entity.Entity entity : event.getEntities()) {
            if (entity.getScoreboardTags().contains("chaoscraft_display")) {
                entity.remove();
            }
        }
    }
    public boolean isAnyModeActive() {
        return activeMode != null && activeMode.isActive();
    }

    public AbstractMode getActiveMode() {
        return activeMode;
    }

    public String getActiveModeName() {
        return activeMode != null ? activeMode.getName() : "none";
    }

    // ---- Config reload ----

    /** Puts a changed view distance, color or fog into effect if this is the mode that is running. */
    public void refreshLook(AbstractMode mode) {
        if (mode != activeMode || !mode.isActive()) return;
        view.show(mode.getModeConfig().getViewDistance());
        colors.show(mode);
        fog.show(mode);
    }

    /** Gets the colors of the worlds that are already there ready. Later ones follow as they load. */
    public void settleColors() {
        plugin.getServer().getWorlds().forEach(colors::settle);
    }

    /** From now on every chunk that loads is looked at, as are those that are there already. */
    public void watchHeights() {
        plugin.getServer().getPluginManager().registerEvents(heights, plugin);
        heights.mendAll();
    }

    @EventHandler
    public void onWorldLoad(org.bukkit.event.world.WorldLoadEvent event) {
        colors.settle(event.getWorld());
    }

    public void reloadConfigs() {
        for (AbstractMode mode : registeredModes.values()) {
            mode.getModeConfig().load();
        }
    }

    // ---- Internal ----

    private void startTicking() {
        tickTask = new BukkitRunnable() {
            @Override
            public void run() {
                if (activeMode == null || !activeMode.isActive()) {
                    cancel();
                    return;
                }
                activeMode.onTick();
                // It may have ended itself
                if (activeMode == null) return;
                var restrictions = plugin.getModeRestrictionListener();
                if (restrictions != null) restrictions.tick(activeMode);
                // Tick the timer HUD (flash state, sync counter)
                var hud = plugin.getModeTimerHud();
                if (hud != null) hud.tick();
            }
        }.runTaskTimer(plugin, 1L, 1L);
    }

    private void onTimerExpire() {
        if (activeMode != null && activeMode.isActive()) {
            plugin.getLogger().info("Mode timer expired for: " + activeMode.getName());
            endActiveMode();
        }
    }

    /** Whoever is in before a mode that lets players prepare begins gets its results and rewards too. */
    private void trackResults(Player player) {
        var results = plugin.getModeResultsService();
        if (results != null && activeMode.isPreparing() && !activeMode.isShow()) results.trackPlayer(player.getUniqueId());
    }

    // ---- Event forwarding ----

    @EventHandler
    public void onPlayerJoin(PlayerJoinEvent event) {
        if (activeMode != null && activeMode.isActive()) {
            activeMode.trackPlayer(event.getPlayer());
            trackResults(event.getPlayer());
            view.show(event.getPlayer(), activeMode.getModeConfig().getViewDistance());
            activeMode.onPlayerJoin(event.getPlayer());
        }
    }

    @EventHandler
    public void onPlayerDeath(PlayerDeathEvent event) {
        if (activeMode != null && activeMode.isActive()) {
            if (!activeMode.isPreparing()) activeMode.markDeath(event.getEntity());
            activeMode.onPlayerDeath(event.getEntity());
        }
    }

    @EventHandler
    public void onWorldChange(PlayerChangedWorldEvent event) {
        if (activeMode != null && activeMode.isActive()) {
            activeMode.onPlayerChangeDimension(event.getPlayer());
            // Run on-player-ready-commands for this player (world change during mode)
            runPlayerReadyCommands(event.getPlayer());
        }
    }

    @EventHandler
    public void onPlayerQuit(org.bukkit.event.player.PlayerQuitEvent event) {
        // No action needed on quit — player UUID stays in tracking sets.
        // On rejoin: title screen → verifyexittitlescreen → on-player-ready-commands
        if (activeMode != null && activeMode.isActive()) {
            plugin.debug("[Mode] " + event.getPlayer().getName() + " quit during active mode "
                    + activeMode.getName());
        }
    }

    /**
     * Run on-player-ready-commands for a specific player.
     * Called when: player exits title screen (verifyexittitlescreen), changes world.
     * Uses CommandScriptRunner with full wait/done/PAPI support.
     */
    public void runPlayerReadyCommands(org.bukkit.entity.Player player) {
        if (activeMode == null || !activeMode.isActive()) return;

        trackResults(player);
        activeMode.onPlayerReady(player);

        var commands = activeMode.getModeConfig().getOnPlayerReadyCommands();
        if (commands.isEmpty()) return;

        // Replace %player% in all commands
        var resolved = new java.util.ArrayList<String>();
        for (String cmd : commands) {
            resolved.add(cmd.replace("%player%", player.getName()));
        }

        var script = new CommandScriptRunner(plugin, resolved, () -> {
            // on-player-ready "done" callback — no special action needed
        }, player);
        readyScripts.removeIf(CommandScriptRunner::isFinished);
        readyScripts.add(script);
        script.execute();

        // Ensure music is playing
        plugin.getMusicManager().playForPlayer(player);

        plugin.debug("[Mode] Ran on-player-ready-commands for " + player.getName());
    }
}
