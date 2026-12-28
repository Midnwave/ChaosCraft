package com.blockforge.chaoscraft.services.mobspawn;

import com.blockforge.chaoscraft.ChaosCraftPlugin;
import com.blockforge.chaoscraft.api.difficulty.Difficulty;
import com.blockforge.chaoscraft.api.mode.AbstractMode;
import com.blockforge.chaoscraft.services.mobspawn.custom.CustomMob;
import com.blockforge.chaoscraft.services.mobspawn.custom.CustomMobSpawner;
import com.blockforge.chaoscraft.services.mobspawn.custom.CustomMobStore;
import com.blockforge.chaoscraft.services.mobspawn.custom.MobAbilityRunner;
import org.bukkit.*;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.entity.*;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityDeathEvent;

import java.lang.reflect.Method;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;
import java.util.function.Predicate;
import java.util.function.Supplier;

/**
 * Universal mob spawning service used by all ChaosCraft game modes.
 *
 * <p>Each mode creates a {@link MobSpawnSession} via {@link #createSession(String, MobSpawnConfig, World)}
 * when it starts, ticks it every server tick, and destroys it when the mode ends.
 *
 * <p>Spawns MythicMobs (via reflection, so it is optional), vanilla mobs and the plugin's own mobs from
 * {@code mobs.yml}. Gives each the numbers its entry sets (see {@link MobStat}), respects the total, per-player and per-mob
 * limits, and cleans up everything it spawned when the session ends.
 */
public class MobSpawnService implements Listener {

    /** How long a mob spawned to look at stays, outside a round. */
    private static final long TRY_OUT_TICKS = 20L * 120;

    private final ChaosCraftPlugin plugin;
    private final CustomMobStore store;
    private final CustomMobSpawner customSpawner;
    private final MobAbilityRunner abilities;

    /** Active sessions keyed by mode name. */
    private final Map<String, MobSpawnSession> sessions = new ConcurrentHashMap<>();

    /** All entity UUIDs spawned by this service, mapped to their session's mode name. */
    private final Map<UUID, String> entityToSession = new ConcurrentHashMap<>();

    /**
     * All entity UUIDs spawned by this service, mapped to the {@link MobSpawnEntry}
     * that produced them. Used by mode-specific gimmicks (e.g. ChainAttackSystem)
     * to resolve per-mob overrides like reach radius / chain effect from the YAML.
     */
    private final Map<UUID, MobSpawnEntry> entityToEntry = new ConcurrentHashMap<>();

    /** What each of those mobs has by itself and wears from its entry. */
    private final Map<UUID, MobShape> shapes = new HashMap<>();

    /** What each kind of mob turned out to have by itself, by {@link MobSpawnEntry#key()}. */
    private final Map<String, Map<MobStat, Double>> seen = new HashMap<>();

    /** Mobs spawned from the panel or a command while their mode is not running. */
    private final Set<UUID> tryOuts = new HashSet<>();

    private boolean mythicMobsAvailable;

    public MobSpawnService(ChaosCraftPlugin plugin) {
        this.plugin = plugin;
        this.mythicMobsAvailable = Bukkit.getPluginManager().getPlugin("MythicMobs") != null;
        this.store = new CustomMobStore(plugin);
        this.customSpawner = new CustomMobSpawner(plugin);
        this.abilities = new MobAbilityRunner(plugin, customSpawner, this::adoptHelper);
        Bukkit.getPluginManager().registerEvents(this, plugin);
        plugin.getLogger().info("[MobSpawn] Service initialized. MythicMobs: "
                + (mythicMobsAvailable ? "AVAILABLE" : "NOT FOUND (vanilla and own mobs only)"));
    }

    /** The plugin's own mobs. */
    public CustomMobStore mobs() {
        return store;
    }

    // ========================
    // Session management
    // ========================

    /**
     * Create a new mob spawning session for a mode.
     * Call this when the mode starts. Only one session per mode name at a time.
     * A session is made even when spawning is off, so that turning it on mid-round works.
     *
     * @param modeName the unique mode name (e.g. "freezingice", "bluemoon")
     * @param config   the mob spawn config read from the mode's YAML
     * @param world    the world to spawn mobs in
     */
    public MobSpawnSession createSession(String modeName, MobSpawnConfig config, World world) {
        // Clean up any existing session for this mode
        destroySession(modeName);

        MobSpawnSession session = new MobSpawnSession(modeName, config, world);
        sessions.put(modeName, session);
        plugin.debug("[MobSpawn] Session '" + modeName + "' created with " + config.getMobs().size()
                + " mob types, interval=" + config.getSpawnIntervalTicks() + "t, max=" + config.getMaxTotalMobs()
                + (config.isEnabled() ? "" : " (spawning is off)"));
        return session;
    }

    /** Hands a running session new settings. Mobs that are already out get their new numbers at once. */
    public void update(String modeName, MobSpawnConfig config) {
        MobSpawnSession session = sessions.get(modeName);
        if (session != null) session.config = config;

        entityToSession.forEach((uuid, mode) -> {
            MobSpawnEntry old = entityToEntry.get(uuid);
            MobShape shape = shapes.get(uuid);
            if (!mode.equals(modeName) || old == null || shape == null
                    || !(Bukkit.getEntity(uuid) instanceof LivingEntity mob)) {
                return;
            }
            MobSpawnEntry now = named(config, old.key());
            if (now == null) return;
            now = resolve(now);
            entityToEntry.put(uuid, now);
            shape.wear(mob, now);
        });
    }

    /** Is there anything out in this mode, or could there be, that new settings are for? */
    public boolean tracks(String modeName) {
        return sessions.containsKey(modeName) || entityToSession.containsValue(modeName);
    }

    private static MobSpawnEntry named(MobSpawnConfig config, String key) {
        return config.getMobs().stream().filter(entry -> entry.key().equals(key)).findFirst().orElse(null);
    }

    /**
     * Destroy a session and optionally clean up all its mobs.
     * Call this when the mode ends.
     */
    public void destroySession(String modeName) {
        MobSpawnSession session = sessions.remove(modeName);
        if (session == null) return;

        int removed = 0;
        for (UUID uuid : new ArrayList<>(session.activeMobs)) {
            if (session.config.isCleanupOnEnd()) {
                Entity entity = Bukkit.getEntity(uuid);
                if (entity != null && entity.isValid()) {
                    entity.remove();
                    removed++;
                }
            }
            forget(uuid);
        }
        plugin.debug("[MobSpawn] Session '" + modeName + "' destroyed, removed " + removed + " mobs.");
        session.activeMobs.clear();
    }

    /**
     * Destroy all active sessions. Called on plugin disable.
     */
    public void shutdown() {
        for (String modeName : new ArrayList<>(sessions.keySet())) {
            destroySession(modeName);
        }
        for (UUID uuid : new ArrayList<>(tryOuts)) removeTryOut(uuid);
    }

    /**
     * Get a session by mode name, or null if none exists.
     */
    public MobSpawnSession getSession(String modeName) {
        return sessions.get(modeName);
    }

    // ========================
    // Tick — call from mode's onTick()
    // ========================

    /**
     * Tick a specific session. Call this from the mode's onTick() method.
     * Handles spawn timing, mob selection, and dead mob cleanup.
     *
     * @param modeName      the mode name
     * @param exemptPlayers set of exempt player UUIDs (won't be targeted for spawning near)
     */
    public void tick(String modeName, Set<UUID> exemptPlayers) {
        MobSpawnSession session = sessions.get(modeName);
        if (session == null) return;
        session.age++;

        // Clean up dead/removed mobs
        for (UUID uuid : new ArrayList<>(session.activeMobs)) {
            Entity entity = Bukkit.getEntity(uuid);
            if (entity == null || entity.isDead() || !entity.isValid()) forget(uuid);
        }

        if (!session.config.isEnabled()) return;

        // Tick spawn counter
        session.spawnCounter++;
        if (session.spawnCounter < session.config.getSpawnIntervalTicks()) return;
        session.spawnCounter = 0;

        // Check global cap
        if (session.activeMobs.size() >= session.config.getMaxTotalMobs()) return;

        // Get valid target players
        List<Player> validPlayers = new ArrayList<>();
        for (Player p : session.world.getPlayers()) {
            if (p.getGameMode() != GameMode.SURVIVAL) continue;
            if (p.isInvulnerable()) continue;
            if (exemptPlayers.contains(p.getUniqueId())) continue;
            if (p.hasPermission("chaoscraft.mode.exempt")) continue;
            validPlayers.add(p);
        }
        if (validPlayers.isEmpty()) return;

        // Pick random target
        Player target = validPlayers.get(new Random().nextInt(validPlayers.size()));

        // Check per-player cap
        int nearby = countMobsNear(session, target.getLocation(), 30.0);
        if (nearby >= session.config.getMaxMobsPerPlayer()) return;

        // Select mob entry by weighted random among those allowed right now
        MobSpawnEntry entry = pick(session);
        if (entry == null) return;

        // Determine count
        int count = entry.getMinCount();
        if (entry.getMaxCount() > entry.getMinCount()) {
            count += new Random().nextInt(entry.getMaxCount() - entry.getMinCount() + 1);
        }
        if (entry.rules().maxAlive() > 0) {
            count = Math.min(count, entry.rules().maxAlive() - alive(session, entry.key()));
        }
        count = Math.min(count, session.config.getMaxMobsPerPlayer() - nearby);

        int spawnedCount = 0;
        for (int i = 0; i < count; i++) {
            // Check cap again mid-wave
            if (session.activeMobs.size() >= session.config.getMaxTotalMobs()) break;

            Location spawnLoc = calculateSpawnLocation(session, target);
            if (spawnLoc == null) continue;

            Entity spawned = spawnMob(entry, spawnLoc);
            if (spawned != null) {
                register(modeName, entry, spawned);
                spawnedCount++;
                plugin.debug("[MobSpawn] " + modeName + ": Spawned " + entry.getId()
                        + " near " + target.getName() + " (total: " + session.activeMobs.size() + ")");
            }
        }
        if (spawnedCount > 0 && entry.rules().cooldownSeconds() > 0) {
            session.readyAt.put(entry.key(), session.age + entry.rules().cooldownSeconds() * 20L);
        }
    }

    // ========================
    // Events
    // ========================

    @EventHandler
    public void onEntityDeath(EntityDeathEvent event) {
        UUID uuid = event.getEntity().getUniqueId();
        if (entityToSession.containsKey(uuid)) forget(uuid);
    }

    /**
     * Gives everything a mob does to someone the exact damage set for it: punches, arrows, blasts and the
     * skills MythicMobs has it use. Armour still softens it.
     */
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onHit(EntityDamageEvent event) {
        Entity from = event.getDamageSource().getCausingEntity();
        if (from == null || from instanceof Player || from.equals(event.getEntity())) return;
        // The chain grab, abilities and bosses work out their own
        if (plugin.getChaosDamage().dealing()) return;
        EntityDamageEvent.DamageCause cause = event.getCause();
        if (cause == EntityDamageEvent.DamageCause.THORNS) return;
        Double damage = MobShape.set(from, MobStat.DAMAGE);
        if (damage == null) return;
        boolean melee = cause == EntityDamageEvent.DamageCause.ENTITY_ATTACK
                || cause == EntityDamageEvent.DamageCause.ENTITY_SWEEP_ATTACK;
        event.setDamage(melee ? damage * abilities.meleeBoost(from.getUniqueId()) : damage);
    }

    /**
     * The chosen difficulty reaches mobs too: whatever a mode's mob does to a player is
     * scaled by the damage knob, or stopped when nothing may hurt. Runs after the mob's
     * own damage has been set.
     */
    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onModeMobHit(EntityDamageByEntityEvent event) {
        if (!(event.getEntity() instanceof Player)) return;
        Entity from = event.getDamager();
        if (from instanceof Projectile shot && shot.getShooter() instanceof Entity shooter) from = shooter;
        String mode = from instanceof Player ? null : modeOf(from);
        if (mode == null) return;
        double scale = Difficulty.damage(mode);
        if (scale <= 0) event.setCancelled(true);
        else if (scale != 1) event.setDamage(event.getDamage() * scale);
    }

    /** The mode a mob belongs to: one tracked here, or one a mode tagged itself. */
    private String modeOf(Entity entity) {
        String mode = entityToSession.get(entity.getUniqueId());
        if (mode != null) return mode;
        for (String tag : entity.getScoreboardTags()) {
            if (tag.equals("fluffy:managed")) return "fluffy";
            if (tag.startsWith("cc:")) return tag.substring(3);
        }
        return null;
    }

    // ========================
    // Spawning logic
    // ========================

    /**
     * Public spawn entry point for callers outside the universal session system
     * (e.g. FluffyRainSpawner). Branches on entry type and spawns accordingly.
     * Returns the spawned Bukkit entity, or null on failure.
     */
    public Entity spawnFromEntry(MobSpawnEntry entry, Location location) {
        return spawnMob(entry, location);
    }

    /**
     * Gives a mob something else in the plugin spawned the numbers of an entry.
     *
     * @param modeName the mode it is in: what that mode's own list sets for the same mob goes first
     */
    public void shape(String modeName, LivingEntity mob, MobSpawnEntry entry) {
        MobSpawnSession session = sessions.get(modeName);
        MobSpawnEntry listed = session == null ? null : named(session.config, entry.key());
        MobSpawnEntry wanted = listed == null ? entry : entry.withStats(listed.rules().stats());
        MobShape shape = new MobShape(mob);
        shape.wear(mob, wanted);
        settleSoon(mob, shape, entry.key(), () -> wanted);
    }

    private void settleSoon(LivingEntity mob, MobShape shape, String key, Supplier<MobSpawnEntry> entry) {
        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            MobSpawnEntry now = entry.get();
            if (now == null || !mob.isValid()) return;
            shape.settle(mob, now);
            seen.put(key, shape.own());
        }, 2L);
    }

    /** What mobs of this kind turned out to have by themselves, or nothing when none has spawned yet. */
    public Map<MobStat, Double> seen(MobSpawnEntry entry) {
        return seen.getOrDefault(entry.key(), Map.of());
    }

    /** How far this mob tracks players where that has been set for it, otherwise {@code usual}. */
    public static double tracking(Entity mob, double usual) {
        Double set = MobShape.set(mob, MobStat.TRACKING);
        return set == null ? usual : set;
    }

    /**
     * Spawn a mob from an entry AND register it, so it is tracked exactly like a
     * naturally spawned mob: its numbers set, counted against caps,
     * seen by mode gimmicks and cleaned up. When the mode is not running it is
     * removed again after two minutes.
     *
     * @return the spawned Bukkit entity, or null on spawn failure
     */
    public Entity spawnAndRegister(String modeName, MobSpawnEntry entry, Location location) {
        Entity spawned = spawnMob(entry, location);
        if (spawned == null) return null;
        register(modeName, entry, spawned);
        return spawned;
    }

    private void register(String modeName, MobSpawnEntry entry, Entity spawned) {
        UUID uuid = spawned.getUniqueId();
        CustomMob own = entry.getType() == MobSpawnEntry.MobType.CUSTOM ? store.get(entry.getId()) : null;
        MobSpawnEntry resolved = resolve(entry);

        track(modeName, uuid);
        entityToEntry.put(uuid, resolved);
        if (!(spawned instanceof LivingEntity living)) return;

        MobShape shape = new MobShape(living);
        shapes.put(uuid, shape);
        shape.wear(living, resolved);
        settleSoon(living, shape, resolved.key(), () -> entityToEntry.get(uuid));

        if (own != null) abilities.adopt(living, own, spared(modeName), () -> Difficulty.damage(modeName));
    }

    /** An entry for one of the plugin's own mobs, with that mob's chain and damage where it has none itself. */
    private MobSpawnEntry resolve(MobSpawnEntry entry) {
        CustomMob own = entry.getType() == MobSpawnEntry.MobType.CUSTOM ? store.get(entry.getId()) : null;
        if (own == null) return entry;
        Map<MobStat, Double> stats = new EnumMap<>(MobStat.class);
        stats.put(MobStat.DAMAGE, own.damage() * entry.getDamageMultiplier());
        stats.putAll(entry.rules().stats());
        return entry.withChainDefaults(own.chainAttack()).withStats(stats);
    }

    private void track(String modeName, UUID uuid) {
        entityToSession.put(uuid, modeName);
        MobSpawnSession session = sessions.get(modeName);
        if (session != null) {
            session.activeMobs.add(uuid);
        } else {
            tryOuts.add(uuid);
            Bukkit.getScheduler().runTaskLater(plugin, () -> removeTryOut(uuid), TRY_OUT_TICKS);
        }
    }

    /** A weaker copy one of the plugin's own mobs called in. */
    private void adoptHelper(UUID summoner, LivingEntity helper, double damage) {
        String modeName = entityToSession.get(summoner);
        MobSpawnEntry parent = entityToEntry.get(summoner);
        if (modeName == null || parent == null) {
            helper.remove();
            return;
        }
        UUID uuid = helper.getUniqueId();
        track(modeName, uuid);
        // Its own id, so helpers do not use up the parent's limit, and no chain of its own
        entityToEntry.put(uuid, new MobSpawnEntry(parent.getId() + " helper", MobSpawnEntry.MobType.CUSTOM,
                1, 1, 1, 1, 1, Map.of("enabled", false), MobSpawnEntry.Rules.NONE));
        MobShape.setDamage(helper, damage);
    }

    private void removeTryOut(UUID uuid) {
        if (!tryOuts.contains(uuid)) return;
        Entity entity = Bukkit.getEntity(uuid);
        if (entity != null) entity.remove();
        forget(uuid);
    }

    private void forget(UUID uuid) {
        String modeName = entityToSession.remove(uuid);
        entityToEntry.remove(uuid);
        shapes.remove(uuid);
        tryOuts.remove(uuid);
        abilities.forget(uuid);
        if (modeName != null) {
            MobSpawnSession session = sessions.get(modeName);
            if (session != null) session.activeMobs.remove(uuid);
        }
    }

    private Predicate<Player> spared(String modeName) {
        return player -> {
            if (player.hasPermission("chaoscraft.mode.exempt")) return true;
            AbstractMode mode = plugin.getModeManager().getMode(modeName);
            return mode != null && mode.isExempt(player);
        };
    }

    private Entity spawnMob(MobSpawnEntry entry, Location location) {
        return switch (entry.getType()) {
            case MYTHICMOBS -> spawnMythicMob(entry.getId(), location);
            case VANILLA -> spawnVanillaMob(entry, location);
            case CUSTOM -> {
                CustomMob mob = store.get(entry.getId());
                if (mob == null) {
                    plugin.getLogger().warning("[MobSpawn] There is no mob called '" + entry.getId() + "' in mobs.yml");
                    yield null;
                }
                yield customSpawner.spawn(mob, location);
            }
        };
    }

    /**
     * Spawn a MythicMobs mob via reflection (soft dependency).
     * Returns the spawned Bukkit Entity, or null if MythicMobs is unavailable or spawn failed.
     */
    private Entity spawnMythicMob(String mythicId, Location location) {
        if (!mythicMobsAvailable) {
            plugin.getLogger().warning("[MobSpawn] Cannot spawn MythicMob '" + mythicId
                    + "' — MythicMobs plugin not installed.");
            return null;
        }

        try {
            // MythicMobs 5.x API via reflection to avoid hard dependency
            Class<?> mythicBukkitClass = Class.forName("io.lumine.mythic.bukkit.MythicBukkit");
            Method instMethod = mythicBukkitClass.getMethod("inst");
            Object mythicInst = instMethod.invoke(null);
            Object mobManager = mythicInst.getClass().getMethod("getMobManager").invoke(mythicInst);
            Method spawnMethod = mobManager.getClass().getMethod("spawnMob", String.class, Location.class);
            Object activeMob = spawnMethod.invoke(mobManager, mythicId, location);

            if (activeMob == null) {
                plugin.getLogger().warning("[MobSpawn] MythicMobs returned null for mob ID '" + mythicId
                        + "'. Check that this ID exists in your MythicMobs/Mobs/ folder.");
                return null;
            }

            // Get the Bukkit entity from the ActiveMob
            Object abstractEntity = activeMob.getClass().getMethod("getEntity").invoke(activeMob);
            Object bukkitEntity = abstractEntity.getClass().getMethod("getBukkitEntity").invoke(abstractEntity);
            if (bukkitEntity instanceof Entity entity) {
                return entity;
            }
            return null;
        } catch (ClassNotFoundException e) {
            plugin.getLogger().severe("[MobSpawn] MythicMobs API class not found. Requires MythicMobs 5.x+.");
            mythicMobsAvailable = false; // Don't keep retrying
            return null;
        } catch (Exception e) {
            plugin.debug("[MobSpawn] Failed to spawn MythicMob '" + mythicId + "': " + e.getMessage());
            return null;
        }
    }

    /**
     * Spawn a vanilla Minecraft mob using the EntityType from the entry's id.
     */
    private Entity spawnVanillaMob(MobSpawnEntry entry, Location location) {
        EntityType entityType = entry.resolveEntityType();
        if (entityType == null || !entityType.isAlive()) {
            plugin.getLogger().warning("[MobSpawn] Invalid vanilla mob type: '" + entry.getId()
                    + "'. Must be a valid living EntityType (e.g. ZOMBIE, SKELETON, PHANTOM).");
            return null;
        }

        try {
            Entity entity = location.getWorld().spawnEntity(location, entityType);
            if (entity instanceof Mob mob) {
                // Prevent natural despawning so our cleanup handles it
                mob.setRemoveWhenFarAway(false);
                // Prevent picking up items (visual clutter)
                if (mob instanceof Monster monster) {
                    monster.setCanPickupItems(false);
                }
            }
            return entity;
        } catch (Exception e) {
            plugin.debug("[MobSpawn] Failed to spawn vanilla mob " + entry.getId() + ": " + e.getMessage());
            return null;
        }
    }

    // ========================
    // Self-test
    // ========================

    /** Numbers no mob has by itself, to see that whatever is set really counts. */
    private static final Map<MobStat, Double> TRIAL = Map.of(MobStat.HEALTH, 123.0, MobStat.DAMAGE, 7.0,
            MobStat.SPEED, 0.31, MobStat.TRACKING, 55.0, MobStat.ARMOR, 3.0, MobStat.KNOCKBACK_RESISTANCE, 0.4,
            MobStat.KNOCKBACK, 1.5);

    /**
     * Spawns each mob once with nobody around, reads back the numbers it ended up with, and takes it away
     * again. Some throwaway mobs go with them: one of the plugin's own kind, so that part is tried even
     * before anyone has made one, and two with every number set.
     */
    public void selfTest(String modeName, List<MobSpawnEntry> entries, Location at, Consumer<String> report) {
        World world = at.getWorld();
        int chunkX = at.getBlockX() >> 4;
        int chunkZ = at.getBlockZ() >> 4;
        world.getChunkAt(chunkX, chunkZ);
        world.addPluginChunkTicket(chunkX, chunkZ, plugin);

        List<MobSpawnEntry> all = new ArrayList<>(entries);
        all.add(new MobSpawnEntry("ZOMBIE", MobSpawnEntry.MobType.VANILLA, 1, 1, 1, 1, 1).withStats(TRIAL));
        entries.stream().filter(entry -> entry.getType() == MobSpawnEntry.MobType.MYTHICMOBS).findFirst()
                .ifPresent(entry -> all.add(entry.withStats(TRIAL)));

        Map<Entity, MobSpawnEntry> spawned = new LinkedHashMap<>();
        List<String> missing = new ArrayList<>();
        for (MobSpawnEntry entry : all) {
            Entity entity = spawnMob(entry, at);
            if (entity == null) {
                missing.add(entry.getId());
                continue;
            }
            register(modeName, entry, entity);
            spawned.put(entity, entry);
        }
        LivingEntity sample = customSpawner.spawn(CustomMob.parse("selftest", Map.of(
                "creature", "ZOMBIE", "health", 3000, "damage", 20, "model", "cc_gaoler",
                "equipment", Map.of("hand", "IRON_SWORD", "head", "IRON_HELMET"))), at);

        // A while on, so anything a mob plugin does just after spawning has happened
        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            int failed = missing.size();
            missing.forEach(id -> report.accept("  " + id + ": PROBLEM: did not spawn"));
            for (Map.Entry<Entity, MobSpawnEntry> mob : spawned.entrySet()) {
                boolean trial = mob.getValue().rules().stats().equals(TRIAL);
                if (!check(mob.getValue().getId() + (trial ? " with every number set" : ""), mob.getKey(),
                        mob.getValue().rules().stats(), report)) {
                    failed++;
                }
                mob.getKey().remove();
                forget(mob.getKey().getUniqueId());
            }
            if (sample == null || !check("own mob", sample, Map.of(MobStat.HEALTH, 3000.0), report)
                    || sample.getEquipment() == null || sample.getEquipment().getItemInMainHand().isEmpty()) {
                report.accept("  own mob: PROBLEM: did not come out as made");
                failed++;
            }
            if (sample != null) sample.remove();
            world.removePluginChunkTicket(chunkX, chunkZ, plugin);
            report.accept(failed == 0 ? "Mob test passed: " + (spawned.size() + 1) + " mobs spawned as set."
                    : "Mob test FAILED for " + failed + " mob(s).");
        }, 30L);
    }

    private boolean check(String name, Entity entity, Map<MobStat, Double> set, Consumer<String> report) {
        if (!entity.isValid() || !(entity instanceof LivingEntity living)) {
            report.accept("  " + name + ": PROBLEM: gone again straight after spawning");
            return false;
        }
        List<String> has = new ArrayList<>();
        List<String> wrong = new ArrayList<>();
        for (MobStat stat : MobStat.values()) {
            AttributeInstance attribute = living.getAttribute(stat.attribute());
            if (attribute == null) continue;
            // What it holds and wears adds to these two
            boolean geared = stat == MobStat.ARMOR || stat == MobStat.DAMAGE;
            double value = geared ? attribute.getBaseValue() : attribute.getValue();
            has.add(stat.id() + " " + Math.round(value * 1000) / 1000.0);
            Double wanted = set.get(stat);
            if (wanted != null && Math.abs(value - wanted) > 0.001) wrong.add(stat.id() + " should be " + wanted);
        }
        Double damage = MobShape.set(entity, MobStat.DAMAGE);
        if (damage != null && damage < 10) {
            double lost = hitOnACow(living);
            if (Math.abs(lost - damage) > 0.01) wrong.add("a hit took " + lost + " instead of " + damage);
        }
        report.accept("  " + name + ": " + String.join(", ", has)
                + (wrong.isEmpty() ? " OK" : " PROBLEM: " + String.join(", ", wrong)));
        return wrong.isEmpty();
    }

    /** How much health one hit of this mob takes off something without armour. */
    private static double hitOnACow(LivingEntity mob) {
        LivingEntity cow = (LivingEntity) mob.getWorld().spawnEntity(mob.getLocation(), EntityType.COW, false);
        double before = cow.getHealth();
        cow.damage(1, mob);
        double lost = before - cow.getHealth();
        cow.remove();
        return lost;
    }
    // ========================
    // Location calculation
    // ========================

    /**
     * Calculate where to spawn a mob relative to the target player.
     * Uses the session's spawn-distance and spawn-y-mode settings.
     */
    private Location calculateSpawnLocation(MobSpawnSession session, Player target) {
        double dist = session.config.getSpawnDistance();
        double angle = Math.random() * Math.PI * 2;

        Location loc = target.getLocation().clone().add(
                Math.cos(angle) * dist, 0, Math.sin(angle) * dist);

        World world = session.world;
        String yMode = session.config.getSpawnYMode().toLowerCase();

        switch (yMode) {
            case "player" -> loc.setY(target.getLocation().getY());
            case "random" -> loc.setY(target.getLocation().getY() - 5 + new Random().nextInt(16));
            default -> {
                // "surface" — find highest solid block
                int highestY = world.getHighestBlockYAt(loc);
                if (highestY < world.getMinHeight()) return null; // Void
                loc.setY(highestY + 1);
            }
        }

        // Safety: don't spawn in void
        if (loc.getY() < world.getMinHeight() + 1) return null;

        return loc;
    }

    // ========================
    // Helpers
    // ========================

    /**
     * Count how many tracked mobs from a session are within radius of a location.
     */
    private int countMobsNear(MobSpawnSession session, Location center, double radius) {
        double radiusSq = radius * radius;
        int count = 0;
        for (UUID uuid : session.activeMobs) {
            Entity entity = Bukkit.getEntity(uuid);
            if (entity != null && entity.isValid()
                    && entity.getWorld().equals(center.getWorld())
                    && entity.getLocation().distanceSquared(center) <= radiusSq) {
                count++;
            }
        }
        return count;
    }

    private int alive(MobSpawnSession session, String key) {
        int count = 0;
        for (UUID uuid : session.activeMobs) {
            MobSpawnEntry entry = entityToEntry.get(uuid);
            if (entry != null && entry.key().equals(key)) count++;
        }
        return count;
    }

    /**
     * Weighted random choice among the entries that may spawn right now: switched on, past their start
     * time, off cooldown and under their own limit. Higher weight means proportionally more likely.
     */
    private MobSpawnEntry pick(MobSpawnSession session) {
        List<MobSpawnEntry> open = new ArrayList<>();
        int total = 0;
        for (MobSpawnEntry entry : session.config.getMobs()) {
            MobSpawnEntry.Rules rules = entry.rules();
            if (!rules.enabled()
                    || session.age < rules.startAfterSeconds() * 20L
                    || session.age < session.readyAt.getOrDefault(entry.key(), 0L)
                    || (rules.maxAlive() > 0 && alive(session, entry.key()) >= rules.maxAlive())
                    || (entry.getType() == MobSpawnEntry.MobType.CUSTOM && store.get(entry.getId()) == null)) {
                continue;
            }
            open.add(entry);
            total += entry.getWeight();
        }
        if (total <= 0) return null;

        int roll = new Random().nextInt(total);
        for (MobSpawnEntry entry : open) {
            roll -= entry.getWeight();
            if (roll < 0) return entry;
        }
        return open.get(open.size() - 1);
    }

    /** Whether MythicMobs is installed and available. */
    public boolean isMythicMobsAvailable() { return mythicMobsAvailable; }

    /**
     * Get the total number of active mobs across all sessions.
     */
    public int getTotalActiveMobs() {
        return entityToSession.size();
    }

    /**
     * Get the number of active mobs for a specific mode session.
     */
    public int getActiveMobCount(String modeName) {
        MobSpawnSession session = sessions.get(modeName);
        return session != null ? session.activeMobs.size() : 0;
    }

    /**
     * Get a snapshot view of the active mob UUIDs for a mode session.
     * Returns an empty set if no session exists.
     *
     * <p>Used by gimmick subsystems (e.g. ChainAttackSystem) to iterate the
     * mobs the universal spawner has placed for a given mode and apply
     * mode-specific behavior to them.
     */
    public Set<UUID> getActiveMobs(String modeName) {
        MobSpawnSession session = sessions.get(modeName);
        if (session == null) return Collections.emptySet();
        return new HashSet<>(session.activeMobs);
    }

    /**
     * Look up the {@link MobSpawnEntry} (config row) used to spawn a tracked
     * entity. Returns null if the entity wasn't spawned by this service, or
     * if the entry that produced it can no longer be resolved (e.g. mob list
     * was reloaded mid-session).
     */
    public MobSpawnEntry getEntryFor(UUID entityId) {
        return entityToEntry.get(entityId);
    }

    // ========================
    // Session data class
    // ========================

    /**
     * Tracks the state of mob spawning for a single active mode.
     * Each mode gets its own session with its own mob list, counters, and caps.
     */
    public static class MobSpawnSession {
        public final String modeName;
        public MobSpawnConfig config;
        public final World world;
        public final List<UUID> activeMobs = new ArrayList<>();
        public int spawnCounter = 0;
        /** Ticks since the round started. */
        long age;
        /** When each kind of mob may be picked again. */
        final Map<String, Long> readyAt = new HashMap<>();

        MobSpawnSession(String modeName, MobSpawnConfig config, World world) {
            this.modeName = modeName;
            this.config = config;
            this.world = world;
        }
    }
}
