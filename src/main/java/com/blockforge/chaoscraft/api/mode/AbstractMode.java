package com.blockforge.chaoscraft.api.mode;

import com.blockforge.chaoscraft.ChaosCraftPlugin;
import org.bukkit.entity.Player;

import java.util.*;

/**
 * Base class all game modes extend. Provides lifecycle hooks, state tracking,
 * exempt player management, and survival tracking.
 */
public abstract class AbstractMode {

    protected final ChaosCraftPlugin plugin;
    protected final String name;
    protected final ModeConfig modeConfig;
    protected ModeState state = ModeState.INACTIVE;

    // Tracks which players have survived without dying
    private final Set<UUID> survivedPlayers = new HashSet<>();
    // Tracks which players have died at least once
    private final Set<UUID> diedPlayers = new HashSet<>();
    // Exempt players (no attack damage/spawning)
    private final Set<UUID> exemptPlayers = new HashSet<>();
    // Whether the boss was killed during this mode session (for boss-killed rewards)
    private boolean bossKilled = false;

    protected AbstractMode(ChaosCraftPlugin plugin, String name) {
        this.plugin = plugin;
        this.name = name;
        this.modeConfig = new ModeConfig(plugin, name);
    }

    // ---- Lifecycle hooks ----

    /** Called when the mode is picked, before its on-start-commands run and long before {@link #onStart}. */
    public void onStarting() {}

    /** Called when the mode starts. Set up arena, spawn entities, etc. */
    public abstract void onStart();

    /** Called every tick while the mode is ACTIVE. */
    public abstract void onTick();

    /** Called when the mode ends (timer expired, manual end, or win). */
    public abstract void onEnd();

    /** Called when a player joins the server while this mode is active. */
    public abstract void onPlayerJoin(Player player);

    /** Called when a player dies while this mode is active. */
    public abstract void onPlayerDeath(Player player);

    /** Called when a player changes dimension while this mode is active. */
    public abstract void onPlayerChangeDimension(Player player);

    /** Called when a player who came in late can play: they pressed Play on the title screen, or changed world. */
    public void onPlayerReady(Player player) {}

    /**
     * Is this still the time to get ready, before the mode is out to get anyone? Dying does not count
     * then, and whoever comes in takes part like those who were there from the start.
     */
    public boolean isPreparing() {
        return false;
    }

    /** Is it only there to be looked at? Then nobody gets anything for it: no points, badges, rewards or results. */
    public boolean isShow() {
        return false;
    }

    /** Is this the world the mode runs in? Who comes into it is not sent back to where they were. */
    public boolean isHome(org.bukkit.World world) {
        return false;
    }

    /** Is this player in the round, where it can get at them? */
    public boolean isPlaying(Player player) {
        var titleScreen = plugin.getTitleScreenService();
        return (player.getGameMode() == org.bukkit.GameMode.SURVIVAL || player.getGameMode() == org.bukkit.GameMode.ADVENTURE)
                && !player.isDead() && !isExempt(player)
                && (titleScreen == null || !titleScreen.isInTitleScreen(player.getUniqueId()));
    }

    /** Everyone who is still in the round. */
    public List<Player> playing() {
        List<Player> playing = new ArrayList<>(plugin.getServer().getOnlinePlayers());
        playing.removeIf(player -> !isPlaying(player));
        return playing;
    }

    // ---- How it looks ----

    /** The color for this right now, like #3366FF, or null to leave it as it usually is. */
    public String color(ModeTint tint) {
        return modeConfig.getColor(tint);
    }

    /** Are its colors there right now? While they are not, light, stars and sky are as they usually are. */
    public boolean hasColors() {
        return true;
    }

    /** Does it have a timer of its own on the screen, so that the one for all modes has to stay away? */
    public boolean hasOwnTimer() {
        return false;
    }

    /** Is the mode's fog there right now, when it has one? */
    public boolean hasFog() {
        return true;
    }

    /** How far the round is, 0 to 1. */
    public double roundProgress() {
        return plugin.getModeTimer().getProgress();
    }

    /** How close this is to a fire that keeps the fog away: 1 right beside it, 0 out of its reach. */
    public double warmth(org.bukkit.Location at) {
        return 0;
    }

    // ---- State management ----

    public String getName() {
        return name;
    }

    public ModeState getState() {
        return state;
    }

    public void setState(ModeState state) {
        this.state = state;
    }

    public boolean isActive() {
        return state == ModeState.ACTIVE || state == ModeState.STARTING;
    }

    public ModeConfig getModeConfig() {
        return modeConfig;
    }

    /** The mode's attacks, or null if it has none. */
    public com.blockforge.chaoscraft.api.attack.AttackRegistry getAttackRegistry() {
        return null;
    }

    // ---- Survival tracking ----

    public void trackPlayer(Player player) {
        survivedPlayers.add(player.getUniqueId());
    }

    public void markDeath(Player player) {
        diedPlayers.add(player.getUniqueId());
        survivedPlayers.remove(player.getUniqueId());
    }

    public boolean hasSurvived(Player player) {
        return survivedPlayers.contains(player.getUniqueId()) && !diedPlayers.contains(player.getUniqueId());
    }

    public void resetTracking() {
        survivedPlayers.clear();
        diedPlayers.clear();
        bossKilled = false;
    }

    // ---- Boss killed tracking ----

    /** The mode's boss while it is up, or null. */
    public org.bukkit.entity.LivingEntity getBoss() {
        return null;
    }

    /** @param left what a boss still has @param most what it has when nobody has hurt it */
    public record Health(double left, double most) {}

    /** How much health the mode's boss has while it is up, or null. */
    public Health getBossHealth() {
        var boss = getBoss();
        if (boss == null) return null;
        var most = boss.getAttribute(org.bukkit.attribute.Attribute.MAX_HEALTH);
        return new Health(boss.getHealth(), most == null ? boss.getHealth() : most.getValue());
    }

    /** Mark that the boss was killed during this session. Call from BossManager.onBossDeath(). */
    public void setBossKilled(boolean killed) { this.bossKilled = killed; }

    /** Whether the boss was killed during this mode session. */
    public boolean isBossKilled() { return bossKilled; }

    // ---- Exempt players ----

    public void loadExemptPlayers() {
        exemptPlayers.clear();
        for (String name : modeConfig.getExemptPlayers()) {
            var player = plugin.getServer().getPlayerExact(name);
            if (player != null) {
                exemptPlayers.add(player.getUniqueId());
            }
        }
    }

    public void addExempt(Player player) {
        exemptPlayers.add(player.getUniqueId());
    }

    public void removeExempt(Player player) {
        exemptPlayers.remove(player.getUniqueId());
    }

    public boolean isExempt(Player player) {
        return exemptPlayers.contains(player.getUniqueId())
                || player.hasPermission("chaoscraft.mode.exempt");
    }

    public Set<UUID> getExemptPlayers() {
        return Collections.unmodifiableSet(exemptPlayers);
    }

    // ---- Utility ----

    /** Run one part of onEnd() so that a failure in it never skips the others. */
    protected void cleanupStep(String what, Runnable action) {
        try {
            action.run();
        } catch (Throwable t) {
            plugin.getLogger().log(java.util.logging.Level.SEVERE,
                    "[" + name + "] cleanup step failed: " + what, t);
        }
    }

    /** Execute configured on-start commands. */
    protected void runStartCommands() {
        for (String cmd : modeConfig.getOnStartCommands()) {
            plugin.getServer().dispatchCommand(plugin.getServer().getConsoleSender(), cmd);
        }
    }

    /** Execute configured on-end commands. */
    protected void runEndCommands() {
        for (String cmd : modeConfig.getOnEndCommands()) {
            plugin.getServer().dispatchCommand(plugin.getServer().getConsoleSender(), cmd);
        }
    }

    /** Execute reward commands for players who survived. */
    protected void giveRewards() {
        for (UUID uuid : survivedPlayers) {
            var player = plugin.getServer().getPlayer(uuid);
            if (player != null && player.isOnline() && !diedPlayers.contains(uuid)) {
                for (String cmd : modeConfig.getRewardCommands()) {
                    String resolved = cmd.replace("%player%", player.getName());
                    plugin.getServer().dispatchCommand(plugin.getServer().getConsoleSender(), resolved);
                }
            }
        }
    }
}
