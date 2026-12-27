package com.blockforge.chaoscraft.modes.fluffy;

import com.blockforge.chaoscraft.ChaosCraftPlugin;
import com.blockforge.chaoscraft.api.dodge.mechanic.Mechanics;
import com.blockforge.chaoscraft.api.mode.AbstractMode;
import com.blockforge.chaoscraft.api.dodge.DirectorSettings;
import com.blockforge.chaoscraft.api.dodge.DodgeDirector;
import com.blockforge.chaoscraft.api.dodge.DodgeMode;
import com.blockforge.chaoscraft.api.dodge.DodgeScheduler;
import com.blockforge.chaoscraft.modes.fluffy.attacks.dodge.FluffyCatalog;
import com.blockforge.chaoscraft.api.attack.AttackRegistry;
import com.blockforge.chaoscraft.api.attack.AttackType;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.Random;

/**
 * Fluffy Mode — Cute-but-deadly survival mode.
 *
 * No boss, no escalation — pure random weighted attack survival.
 * Its attacks are all dodged, and its big ModelEngine creatures can be fought and killed.
 *
 * Unique mechanics:
 * <ul>
 *   <li>{@link FluffyMobAI} — custom Java state-machine AI for managed mobs</li>
 *   <li>{@link FluffyRainSpawner} — continuous rain of falling fluffy mobs</li>
 *   <li>{@link FluffyWorldEffects} — 8 ambient effects + flora bloom system</li>
 *   <li>Herd Pulse — periodic synchronized freeze of all managed mobs (in {@link FluffyScheduler})</li>
 *   <li>{@link FluffyVersionUtil} — version-aware flora list (1.21.4 vs 1.21.5+)</li>
 * </ul>
 */
public class FluffyMode extends AbstractMode implements DodgeMode {

    private final FluffyConfig fluffyConfig;
    private final AttackRegistry attackRegistry;
    private final DodgeDirector director;
    private final FluffyScheduler attackScheduler;
    private final FluffyMobAI mobAI;
    private final FluffyRainSpawner rainSpawner;
    private final FluffyWorldEffects worldEffects;

    private int tickCounter = 0;
    private int ambientSoundNextTick = 0;
    private final Random random = new Random();

    private int endTaskId = -1;
    private Location arenaCenter;

    public FluffyMode(ChaosCraftPlugin plugin) {
        super(plugin, "fluffy");
        this.fluffyConfig = new FluffyConfig(plugin);
        this.attackRegistry = new AttackRegistry(plugin);
        this.director = new DodgeDirector(plugin, this, attackRegistry,
                DirectorSettings.forMode(this, DirectorSettings.Defaults.USUAL), this::getFluffyWorld);
        this.attackScheduler = new FluffyScheduler(plugin, this, fluffyConfig, director);
        this.mobAI = new FluffyMobAI(plugin, fluffyConfig);
        this.rainSpawner = new FluffyRainSpawner(plugin, fluffyConfig);
        this.worldEffects = new FluffyWorldEffects(plugin, fluffyConfig);

        plugin.getServer().getPluginManager().registerEvents(mobAI, plugin);
        plugin.getServer().getPluginManager().registerEvents(worldEffects, plugin);

        registerAllAttacks();
    }

    private void registerAllAttacks() {
        director.register(FluffyCatalog.ALL, "modes/fluffy/attacks");
        director.setMechanic(new Mechanics.Hiccups(plugin, director), "modes/fluffy/attacks");
        attackRegistry.reloadConfigs();
        plugin.getLogger().info("[Fluffy] Registered " + attackRegistry.size() + " attacks.");
    }

    // ========================
    // Lifecycle
    // ========================

    @Override
    public void onStart() {
        tickCounter = 0;
        plugin.getLogger().info("[Fluffy] Mode starting — initializing systems...");

        World world = getFluffyWorld();
        if (world == null) {
            plugin.getLogger().severe("[Fluffy] Cannot start — no world found!");
            return;
        }
        plugin.getLogger().info("[Fluffy] Running in world: " + world.getName()
                + " (" + world.getPlayers().size() + " players)");

        for (Player player : world.getPlayers()) {
            trackPlayer(player);
        }
        loadExemptPlayers();

        // Determine arena center — first online player, or world spawn
        if (!world.getPlayers().isEmpty()) {
            arenaCenter = world.getPlayers().get(0).getLocation().clone();
        } else {
            arenaCenter = world.getSpawnLocation().clone();
        }

        attackRegistry.reloadConfigs();

        int attackCount = attackRegistry.size();
        int bd = attackRegistry.getByPhaseAndType(1, AttackType.BLOCK_DISPLAY).size();
        int env = attackRegistry.getByPhaseAndType(1, AttackType.ENVIRONMENTAL).size();
        int me = attackRegistry.getByPhaseAndType(1, AttackType.MODEL_ENGINE).size();
        plugin.getLogger().info("[Fluffy] " + bd + " BLOCK_DISPLAY, " + env + " ENVIRONMENTAL, "
                + me + " MODEL_ENGINE attacks registered (" + attackCount + " total).");

        // Start subsystems
        attackScheduler.start();
        if (fluffyConfig.isMobAiEnabled()) mobAI.start();
        rainSpawner.start();
        worldEffects.start(world, arenaCenter);

        // On-start commands
        for (String cmd : fluffyConfig.getOnStartCommands()) {
            plugin.getServer().dispatchCommand(plugin.getServer().getConsoleSender(), cmd);
        }

        // Universal mob spawning
        if (plugin.getMobSpawnService() != null) {
            plugin.getMobSpawnService().createSession("fluffy",
                    fluffyConfig.getMobSpawnConfig(), world);
        }

        // Schedule mode-end after duration
        long duration = (long) fluffyConfig.getDurationSeconds() * 20L;
        endTaskId = Bukkit.getScheduler().runTaskLater(plugin, () -> {
            plugin.getModeManager().endActiveMode();
        }, duration).getTaskId();

        // Initialize ambient sound timer
        ambientSoundNextTick = nextAmbientTick();

        plugin.getLogger().info("[Fluffy] Mode fully started. Duration: "
                + fluffyConfig.getDurationSeconds() + "s, arena radius: " + fluffyConfig.getArenaRadius());
    }

    @Override
    public void onTick() {
        tickCounter++;
        attackScheduler.tick();
        rainSpawner.tick();
        worldEffects.tick();

        // Ambient sounds
        if (fluffyConfig.isAmbientSoundsEnabled() && tickCounter >= ambientSoundNextTick) {
            playRandomAmbient();
            ambientSoundNextTick = tickCounter + nextAmbientInterval();
        }

        // Universal mob spawning
        if (plugin.getMobSpawnService() != null) {
            plugin.getMobSpawnService().tick("fluffy", getExemptPlayers());
        }
    }

    @Override
    public void onEnd() {
        plugin.getLogger().info("[Fluffy] Mode ending - cleaning up...");

        cleanupStep("attacks", () -> attackScheduler.stop());
        cleanupStep("mob AI", () -> mobAI.stop());
        cleanupStep("mob rain", () -> rainSpawner.stop());
        cleanupStep("world effects", () -> worldEffects.stop());
        cleanupStep("music", () -> plugin.getMusicManager().stopAll());
        cleanupStep("end task", () -> {
            if (endTaskId != -1) Bukkit.getScheduler().cancelTask(endTaskId);
            endTaskId = -1;
        });

        // Sweep every fluffy:managed-tagged entity in the fluffy world so
        // landed rain mobs / ground-spawned mobs from the universal spawner
        // don't persist after the mode ends.
        cleanupStep("fluffy mobs", () -> cleanupAllManagedMobs());

        // Universal mob spawning cleanup
        cleanupStep("mobs", () -> {
            if (plugin.getMobSpawnService() != null) {
                plugin.getMobSpawnService().destroySession("fluffy");
            }
        });

        // NOTE: runEndCommands() and giveRewards() are called by ModeManager - do NOT call here

        tickCounter = 0;
        plugin.getLogger().info("[Fluffy] Mode ended.");
    }

    @Override
    public void onPlayerJoin(Player player) {
        trackPlayer(player);
        plugin.getMusicManager().playForPlayer(player);
    }

    @Override
    public void onPlayerDeath(Player player) {
        markDeath(player);
    }

    @Override
    public void onPlayerChangeDimension(Player player) {
        // No dimension-change handling for Fluffy.
    }

    // ========================
    // Helpers
    // ========================

    private int nextAmbientTick() {
        return tickCounter + nextAmbientInterval();
    }

    private int nextAmbientInterval() {
        int min = Math.max(1, fluffyConfig.getAmbientSoundMinInterval());
        int max = Math.max(min + 1, fluffyConfig.getAmbientSoundMaxInterval());
        return min + random.nextInt(max - min);
    }

    private void playRandomAmbient() {
        World world = getFluffyWorld();
        if (world == null) return;
        List<Player> players = world.getPlayers();
        if (players.isEmpty()) return;
        List<String> sounds = fluffyConfig.getAmbientSounds();
        if (sounds == null || sounds.isEmpty()) return;
        Player p = players.get(random.nextInt(players.size()));
        String pick = sounds.get(random.nextInt(sounds.size()));
        try {
            Sound sound = Sound.valueOf(pick);
            p.playSound(p.getLocation(), sound, (float) fluffyConfig.getAmbientSoundVolume(),
                    0.8f + random.nextFloat() * 0.6f);
        } catch (IllegalArgumentException e) {
            // Try as namespaced custom sound key
            try {
                p.playSound(p.getLocation(), pick.toLowerCase(),
                        (float) fluffyConfig.getAmbientSoundVolume(), 1.0f);
            } catch (Throwable ignored) {}
        }
    }

    /**
     * Removes every entity in the fluffy world that carries the
     * {@code fluffy:managed} scoreboard tag. Called from {@link #onEnd()}
     * after subsystem stops but before on-end commands so the world is
     * fully clean before any user-defined cleanup commands fire.
     */
    private void cleanupAllManagedMobs() {
        World world = getFluffyWorld();
        if (world == null) return;
        int removed = 0;
        for (Entity e : world.getEntities()) {
            if (e.getScoreboardTags().contains("fluffy:managed")) {
                try { e.remove(); removed++; } catch (Throwable ignored) {}
            }
        }
        plugin.getLogger().info("[Fluffy] Cleaned up " + removed + " managed mobs on mode end.");
    }

    public World getFluffyWorld() {
        String configWorld = fluffyConfig.getWorldName();
        if (configWorld != null && !configWorld.isEmpty()) {
            World w = Bukkit.getWorld(configWorld);
            if (w != null) return w;
        }
        return Bukkit.getWorlds().isEmpty() ? null : Bukkit.getWorlds().get(0);
    }

    // ========================
    // Accessors
    // ========================

    public FluffyConfig getFluffyConfig() { return fluffyConfig; }
    public AttackRegistry getAttackRegistry() { return attackRegistry; }
    @Override
    public DodgeDirector getDirector() { return director; }
    public FluffyScheduler getAttackScheduler() { return attackScheduler; }
    public FluffyMobAI getMobAI() { return mobAI; }
    public FluffyRainSpawner getRainSpawner() { return rainSpawner; }
    public FluffyWorldEffects getWorldEffects() { return worldEffects; }
    public int getTickCounter() { return tickCounter; }
}
