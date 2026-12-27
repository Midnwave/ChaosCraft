package com.blockforge.chaoscraft.modes.chain;

import com.blockforge.chaoscraft.ChaosCraftPlugin;
import com.blockforge.chaoscraft.api.difficulty.Difficulty;
import com.blockforge.chaoscraft.api.attack.AbstractAttack;
import com.blockforge.chaoscraft.api.attack.AttackRegistry;
import com.blockforge.chaoscraft.api.attack.AttackType;
import com.blockforge.chaoscraft.api.dodge.RigAttack;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Predicate;

/**
 * Attack scheduler for Chain Mode.
 * Mirrors FreezingIceScheduler — weighted random selection across BD / ENV / ME
 * attack types — no phase / escalation logic (Chain mode is flat-difficulty).
 */
public class ChainScheduler {

    private final ChaosCraftPlugin plugin;
    private final AttackRegistry registry;
    private final ChainConfig config;

    private final List<AbstractAttack> activeAttacks = new ArrayList<>();
    private final Map<UUID, Integer> playerEventCounts = new ConcurrentHashMap<>();
    private final Map<String, Integer> attackCooldowns = new HashMap<>();

    private int spawnTickCounter = 0;
    private int baseSpawnInterval;
    private boolean active = false;
    // Sends the dodge attacks; the random spawner below is only for the older ones
    private ChainDirector director;

    public ChainScheduler(ChaosCraftPlugin plugin, AttackRegistry registry, ChainConfig config) {
        this.plugin = plugin;
        this.registry = registry;
        this.config = config;
        this.baseSpawnInterval = config.getBaseSpawnInterval();
    }

    public void start() {
        active = true;
        spawnTickCounter = 0;
        activeAttacks.clear();
        playerEventCounts.clear();
        attackCooldowns.clear();
        baseSpawnInterval = config.getBaseSpawnInterval();
        if (director != null) director.start();
    }

    public void setDirector(ChainDirector director) {
        this.director = director;
    }

    /** Tick an attack spawned elsewhere until it ends. */
    public void add(AbstractAttack attack) {
        activeAttacks.add(attack);
    }

    public void stop() {
        active = false;
        for (AbstractAttack attack : new ArrayList<>(activeAttacks)) {
            attack.cleanup();
        }
        activeAttacks.clear();
        playerEventCounts.clear();
        attackCooldowns.clear();
        if (director != null) director.stop();
    }

    public void tick() {
        if (!active) return;

        tickActiveAttacks();
        tickCooldowns();
        if (director != null) director.tick();

        spawnTickCounter++;
        if (spawnTickCounter >= Difficulty.interval("chain", baseSpawnInterval)) {
            spawnTickCounter = 0;
            if (config.isIncludeClassic()) attemptSpawn();
        }
    }

    private void tickActiveAttacks() {
        Iterator<AbstractAttack> iter = activeAttacks.iterator();
        while (iter.hasNext()) {
            AbstractAttack attack = iter.next();
            if (!attack.isActive()) {
                if (!(attack instanceof RigAttack)) decrementPlayerCount(attack.getTargetPlayer());
                iter.remove();
                continue;
            }
            try {
                attack.tick();
            } catch (RuntimeException e) {
                // One broken attack must not take the whole round down with it
                plugin.getLogger().log(java.util.logging.Level.SEVERE, "Attack failed: " + attack.getId(), e);
                attack.cleanup();
            }
        }
    }

    private void tickCooldowns() {
        attackCooldowns.entrySet().removeIf(entry -> {
            entry.setValue(entry.getValue() - 1);
            return entry.getValue() <= 0;
        });
    }

    private void attemptSpawn() {
        World world = getWorld();
        if (world == null) return;

        List<Player> players = world.getPlayers();
        if (players.isEmpty()) return;

        Player target = players.get(new Random().nextInt(players.size()));

        int maxEvents = Difficulty.atOnce("chain", config.getMaxEventsPerPlayer());
        int currentEvents = playerEventCounts.getOrDefault(target.getUniqueId(), 0);
        if (currentEvents >= maxEvents) return;

        if (isExempt(target)) return;

        // Weighted random attack type selection
        AttackType selectedType = selectWeightedType();
        Predicate<AbstractAttack> classic = candidate -> !(candidate instanceof RigAttack);
        AbstractAttack attack = registry.selectRandom(1, selectedType, classic);

        // Fallback: if selected type has no attacks, try the others
        if (attack == null) {
            for (AttackType fallback : AttackType.values()) {
                if (fallback == AttackType.BOSS) continue;
                attack = registry.selectRandom(1, fallback, classic);
                if (attack != null) break;
            }
        }
        if (attack == null) return;
        if (attackCooldowns.containsKey(attack.getId())) return;

        Location spawnLoc = target.getLocation().clone();
        spawnLoc.setYaw(0);
        spawnLoc.setPitch(0);

        if (!attack.getConfig().tracksPlayer()) {
            double offsetRadius = config.getSpawnOffsetRadius();
            double offsetX = (Math.random() * 2 - 1) * offsetRadius;
            double offsetZ = (Math.random() * 2 - 1) * offsetRadius;
            spawnLoc.add(offsetX, 0, offsetZ);
        }

        attack.spawn(spawnLoc, target);
        activeAttacks.add(attack);
        incrementPlayerCount(target);

        attackCooldowns.put(attack.getId(), attack.getConfig().getCooldownTicks());

        plugin.debug("[ChainScheduler] Spawned " + attack.getId() + " (" + attack.getType()
                + ") near " + target.getName() + " (active: " + activeAttacks.size() + ")");
    }

    private AttackType selectWeightedType() {
        int pick = Difficulty.pickType("chain", config.getTypeWeightBlockDisplay(),
                config.getTypeWeightEnvironmental(), config.getTypeWeightModelEngine(), new Random());
        return pick == 1 ? AttackType.ENVIRONMENTAL : pick == 2 ? AttackType.MODEL_ENGINE
                : AttackType.BLOCK_DISPLAY;
    }

    // ========================
    // Forced spawns (test commands)
    // ========================

    public void forceSpawn(AbstractAttack attack, Player player) {
        Location spawnLoc = player.getLocation().clone();
        spawnLoc.setYaw(0);
        spawnLoc.setPitch(0);

        AbstractAttack instance = attack.newInstance();
        instance.getConfig().copyFrom(attack.getConfig());
        if (instance instanceof RigAttack rig) {
            // Anyone standing close joins in, so two-player attacks can be tried
            rig.aim(player.getWorld().getPlayers().stream()
                    .filter(p -> p.getLocation().distanceSquared(player.getLocation()) <= 144)
                    .toList(), Float.NaN);
        }
        instance.spawn(spawnLoc, player);
        activeAttacks.add(instance);

        if (!active) {
            startTemporaryTicking(instance);
        }

        plugin.debug("[ChainScheduler] Force-spawned " + instance.getId() + " on " + player.getName());
    }

    private void startTemporaryTicking(AbstractAttack attack) {
        new org.bukkit.scheduler.BukkitRunnable() {
            @Override
            public void run() {
                if (!attack.isActive()) {
                    activeAttacks.remove(attack);
                    cancel();
                    return;
                }
                attack.tick();
            }
        }.runTaskTimer(plugin, 1L, 1L);
    }

    // ========================
    // State
    // ========================

    public int getActiveAttackCount() { return activeAttacks.size(); }
    public List<AbstractAttack> getActiveAttacks() { return Collections.unmodifiableList(activeAttacks); }
    public boolean isActive() { return active; }
    public void setBaseSpawnInterval(int ticks) { this.baseSpawnInterval = ticks; }

    public void clearActiveAttacks() {
        for (AbstractAttack attack : new ArrayList<>(activeAttacks)) {
            attack.cleanup();
        }
        activeAttacks.clear();
        playerEventCounts.clear();
    }

    private void incrementPlayerCount(Player player) {
        playerEventCounts.merge(player.getUniqueId(), 1, Integer::sum);
    }

    private void decrementPlayerCount(Player player) {
        if (player == null) return;
        playerEventCounts.computeIfPresent(player.getUniqueId(), (k, v) -> v > 1 ? v - 1 : null);
    }

    private boolean isExempt(Player player) {
        var modeManager = plugin.getModeManager();
        if (modeManager.isAnyModeActive()) {
            return modeManager.getActiveMode().isExempt(player);
        }
        return player.hasPermission("chaoscraft.mode.exempt");
    }

    private World getWorld() {
        String worldName = config.getWorldName();
        if (worldName != null && !worldName.isEmpty()) {
            return plugin.getServer().getWorld(worldName);
        }
        List<World> worlds = plugin.getServer().getWorlds();
        return worlds.isEmpty() ? null : worlds.get(0);
    }
}
