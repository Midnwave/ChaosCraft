package com.blockforge.chaoscraft.api.attack;

import com.blockforge.chaoscraft.ChaosCraftPlugin;
import com.blockforge.chaoscraft.api.difficulty.Difficulty;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.World;
import org.bukkit.entity.Display;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;

import java.util.*;

/**
 * Base class for all attacks (block displays, environmental, boss).
 *
 * Design rules enforced here:
 * - NO status effects (no blindness, nausea, etc.)
 * - Always spawn straight (fixed yaw/pitch, never based on player facing)
 * - Configurable: damage, radius, tick interval, cooldown, duration, chance, enabled
 * - Exempt player check built in
 * - Max active events per player respected
 * - Damage on impact only for falling/meteor attacks (special case)
 * - Regular displays: continuous damage radius with tick interval
 * - Only ~5% of attacks track players
 *
 * Subclasses implement:
 * - onSpawn(Location) — create visual entities, particles, sounds
 * - onTick(int ticksAlive) — animate, move, update particles
 * - onCleanup() — remove all entities
 * - onImpact(Location) — for impact-only damage attacks
 */
public abstract class AbstractAttack {

    protected final ChaosCraftPlugin plugin;
    protected final AttackConfig config;

    // Runtime state
    private boolean active = false;
    private int ticksAlive = 0;
    private int damageCooldownTicks = 0;
    private Location center;
    private Player targetPlayer; // Only set for tracking attacks (~5%)
    private boolean impactTriggered = false;

    // Track spawned display entities for cleanup
    protected final List<Entity> spawnedEntities = new ArrayList<>();

    protected AbstractAttack(ChaosCraftPlugin plugin, AttackConfig config) {
        this.plugin = plugin;
        this.config = config;
    }

    // ========================
    // Lifecycle (called by AttackScheduler)
    // ========================

    /**
     * Spawn this attack at the given location.
     * Location is always straight (yaw=0, pitch=0) regardless of player facing.
     *
     * @param location The center point to spawn at (near a player typically)
     * @param target   The target player (for tracking attacks, null for non-tracking)
     */
    public final void spawn(Location location, Player target) {
        // Always spawn straight — normalize yaw/pitch
        this.center = location.clone();
        this.center.setYaw(0);
        this.center.setPitch(0);

        // Use target player's Y level so attacks spawn at the same height
        // regardless of X/Z offset — prevents underground spawns
        if (target != null) {
            this.center.setY(target.getLocation().getY());
        }

        this.targetPlayer = target;
        this.active = true;
        this.ticksAlive = 0;
        this.damageCooldownTicks = 0;
        this.impactTriggered = false;

        String mode = config.getModeName();
        // The older-attack boost is for set amounts; a share of health already keeps up by itself
        config.applyDifficulty(config.isPercentDamage() ? Difficulty.damage(mode) : Difficulty.flatDamage(mode),
                Difficulty.radius(mode));
        onSpawn(this.center);
        keepOffDisk();
    }

    /** Attack entities are temporary - stop the world from saving them. */
    private void keepOffDisk() {
        for (Entity entity : spawnedEntities) {
            if (entity != null && entity.isPersistent()) entity.setPersistent(false);
        }
    }

    /**
     * Tick this attack. Called every server tick while active.
     * Handles duration expiry, damage application, and subclass animation.
     */
    public final void tick() {
        if (!active) return;

        ticksAlive++;

        // Check duration expiry
        if (ticksAlive >= config.getDurationTicks()) {
            cleanup();
            return;
        }

        // Update center if tracking player
        if (config.tracksPlayer() && targetPlayer != null && targetPlayer.isOnline()) {
            Location playerLoc = targetPlayer.getLocation().clone();
            playerLoc.setYaw(0);
            playerLoc.setPitch(0);
            this.center = playerLoc;
        }

        // Subclass animation
        onTick(ticksAlive);
        keepOffDisk();

        // Apply damage (respects damage-delay-ticks — no damage until delay expires)
        if (!config.isDamageOnImpactOnly() && ticksAlive >= config.getDamageDelayTicks()) {
            applyRadiusDamage();
        }

        // Debug: show damage radius outline every 3 ticks + floating name label
        if (plugin.getConfig().getBoolean("debug", false) && ticksAlive % 3 == 0) {
            renderDebugRadius();
            renderDebugLabel();
        }
    }

    /**
     * Debug: render a floating text label above the attack center showing type and name.
     * Uses TextDisplay entity that follows the attack. Created once, teleported each tick.
     */
    private org.bukkit.entity.TextDisplay debugLabel;
    private void renderDebugLabel() {
        if (center == null || center.getWorld() == null) return;
        Location labelLoc = debugSpot();

        if (debugLabel == null || !debugLabel.isValid()) {
            debugLabel = center.getWorld().spawn(labelLoc, org.bukkit.entity.TextDisplay.class, td -> {
                td.setPersistent(false);
                td.text(debugInfo());
                td.setBillboard(org.bukkit.entity.Display.Billboard.CENTER);
                td.setSeeThrough(true);
                td.setBackgroundColor(org.bukkit.Color.fromARGB(128, 0, 0, 0));
                td.addScoreboardTag("chaoscraft_display");
                td.addScoreboardTag("chaoscraft_debug_label");
                td.addScoreboardTag("cc:" + config.getModeName());
            });
            spawnedEntities.add(debugLabel);
        } else {
            debugLabel.teleport(labelLoc);
        }
    }

    /** What the debug label says about this attack. */
    protected net.kyori.adventure.text.Component debugInfo() {
        return net.kyori.adventure.text.Component.text(config.getType().name() + "\n" + config.getAttackId(),
                net.kyori.adventure.text.format.NamedTextColor.YELLOW);
    }

    /** Where the debug label floats. */
    protected Location debugSpot() {
        return center.clone().add(0, 3, 0);
    }

    /**
     * Clean up this attack — remove all entities, stop effects.
     */
    public final void cleanup() {
        if (!active) return;
        active = false;

        onCleanup();

        // Remove all spawned entities
        for (Entity entity : spawnedEntities) {
            if (entity != null && entity.isValid()) {
                entity.remove();
            }
        }
        spawnedEntities.clear();
    }

    // ========================
    // Damage system
    // ========================

    /**
     * Apply continuous radius damage (for non-impact attacks).
     * Respects tick interval between damage, exempt players.
     * Uses Minecraft's damage pipeline so armor and resistance apply.
     */
    private void applyRadiusDamage() {
        if (center == null || center.getWorld() == null) return;

        damageCooldownTicks++;
        if (damageCooldownTicks < config.getTicksBetweenDamage()) return;
        damageCooldownTicks = 0;

        double radius = config.getDamageRadius();
        double damage = config.getDamage();
        if (damage <= 0 || radius <= 0) return;

        World world = center.getWorld();
        for (Player player : world.getPlayers()) {
            if (isExempt(player)) continue;
            if (isInCylinderRange(player.getLocation(), center, radius)) {
                // Use Minecraft damage pipeline — respects armor, resistance, enchantments
                config.hurt(player, damage);
                player.setNoDamageTicks(0); // Allow rapid hits from overlapping attacks
            }
        }
    }

    // ========================
    // Range checks
    // ========================

    /**
     * Extra Y tolerance beyond the attack's radius. A player is "in range"
     * if their horizontal (XZ) distance is within the radius AND their
     * vertical distance is within max(radius, Y_TOLERANCE). This is a
     * cylinder-with-soft-top check instead of a strict sphere — lets players
     * take damage when they're a few blocks above/below the attack Y level
     * (e.g. jumping, standing on a small platform) without having to be
     * exactly at the attack's Y.
     */
    private static final double Y_TOLERANCE = 6.0;

    /**
     * Check if a location is within the attack's cylinder range.
     * Horizontal (XZ) is strict — must be within radius.
     * Vertical (Y) allows up to max(radius, Y_TOLERANCE) blocks difference.
     */
    protected boolean isInCylinderRange(Location loc, Location attackCenter, double radius) {
        if (loc.getWorld() != attackCenter.getWorld()) return false;
        double dx = loc.getX() - attackCenter.getX();
        double dz = loc.getZ() - attackCenter.getZ();
        if (dx * dx + dz * dz > radius * radius) return false;
        double dy = Math.abs(loc.getY() - attackCenter.getY());
        return dy <= Math.max(radius, Y_TOLERANCE);
    }

    // ========================
    // Debug radius rendering
    // ========================

    /**
     * Renders a particle circle outline at the attack center showing the damage radius.
     * BLUE = continuous damage radius, CYAN = impact damage radius.
     * Only shown when debug: true in config.yml.
     */
    private void renderDebugRadius() {
        if (center == null || center.getWorld() == null) return;
        World world = center.getWorld();

        // Continuous damage radius (blue circle)
        double radius = config.getDamageRadius();
        if (radius > 0 && config.getDamage() > 0) {
            renderCircle(world, center, radius, Color.fromRGB(50, 100, 255), 1.0f);
        }

        // Impact damage radius (cyan circle, slightly above)
        if (config.isDamageOnImpactOnly()) {
            double impactRadius = config.getImpactRadius();
            if (impactRadius > 0 && config.getImpactDamage() > 0) {
                Location raised = center.clone().add(0, 0.1, 0);
                renderCircle(world, raised, impactRadius, Color.fromRGB(50, 200, 255), 1.2f);
            }
        }
    }

    /**
     * Renders a circle of dust particles at the given location and radius.
     */
    private void renderCircle(World world, Location loc, double radius, Color color, float size) {
        int points = Math.max(12, (int) (radius * 8)); // More points for larger circles
        Particle.DustOptions dust = new Particle.DustOptions(color, size);
        for (int i = 0; i < points; i++) {
            double angle = (2 * Math.PI * i) / points;
            double x = loc.getX() + Math.cos(angle) * radius;
            double z = loc.getZ() + Math.sin(angle) * radius;
            world.spawnParticle(Particle.DUST, x, loc.getY() + 0.1, z, 1, 0, 0, 0, 0, dust);
        }
    }

    /**
     * Trigger impact damage (for meteor/falling attacks).
     * Call this from onTick() when the attack hits the ground.
     */
    protected void triggerImpactDamage(Location impactLocation) {
        // Impact can trigger multiple times (e.g., multi-hit meteors, sequential drops)

        double radius = config.getImpactRadius();
        double damage = config.getImpactDamage();
        if (damage <= 0 || radius <= 0) return;

        World world = impactLocation.getWorld();
        if (world == null) return;

        for (Player player : world.getPlayers()) {
            if (isExempt(player)) continue;
            if (player.getLocation().distanceSquared(impactLocation) <= radius * radius) {
                // Use Minecraft damage pipeline — respects armor, resistance, enchantments
                config.hurt(player, damage);
                player.setNoDamageTicks(0);
            }
        }

        onImpact(impactLocation);
    }

    /**
     * Check if a player is exempt from this attack's damage.
     */
    protected boolean isExempt(Player player) {
        // Skip non-survival players (creative, spectator, adventure)
        if (player.getGameMode() != org.bukkit.GameMode.SURVIVAL) return true;
        // Skip invulnerable / god mode players
        if (player.isInvulnerable()) return true;
        // Check mode-level exempt list
        var modeManager = plugin.getModeManager();
        if (modeManager.isAnyModeActive()) {
            var activeMode = modeManager.getActiveMode();
            if (activeMode.isExempt(player)) return true;
        }
        // Permission-based exempt
        return player.hasPermission("chaoscraft.mode.exempt");
    }

    // ========================
    // Abstract methods for subclasses
    // ========================

    /**
     * Create visual entities, particles, initial sounds.
     * Always receives a location with yaw=0, pitch=0 (straight spawn).
     */
    protected abstract void onSpawn(Location center);

    /**
     * Animate, move, update particles each tick.
     * @param ticksAlive How many ticks since spawn
     */
    protected abstract void onTick(int ticksAlive);

    /**
     * Remove all custom visual effects (entities handled automatically).
     */
    protected abstract void onCleanup();

    /**
     * Called when an impact-only attack hits the ground.
     * Override to add impact particles/sounds.
     */
    protected void onImpact(Location impactLocation) {
        // Default: no-op. Override for impact effects.
    }

    // ========================
    // State access
    // ========================

    public boolean isActive() { return active; }
    public int getTicksAlive() { return ticksAlive; }
    public Location getCenter() { return center; }
    public Player getTargetPlayer() { return targetPlayer; }
    public AttackConfig getConfig() { return config; }

    public String getId() { return config.getAttackId(); }
    public AttackType getType() { return config.getType(); }
    public int getPhase() { return config.getPhase(); }

    /**
     * Create a new instance of this attack for spawning.
     * Each spawn needs a fresh instance since attacks track state.
     */
    public abstract AbstractAttack newInstance();

    /**
     * Update center location (for external movement control).
     */
    protected void setCenter(Location center) {
        this.center = center;
    }

    // ========================
    // Follow-AI helper (opt-in per attack via config)
    // ========================

    /**
     * Drift the attack center slowly toward the nearest non-exempt player.
     * Opt-in per attack via {@code config.followAiEnabled}. Distinct from
     * {@code tracksPlayer} which snap-teleports the center to the target
     * each tick — this one nudges at a sub-walk pace so the attack feels
     * scary but stays dodgeable.
     *
     * Subclasses must call this explicitly from their {@code onTick(int)}
     * method to opt in (typically every tick or every few ticks).
     *
     * Also teleports any spawned Display entities by the same delta so
     * the visuals follow the moving center.
     */
    protected void tickFollowAI() {
        if (!config.isFollowAiEnabled()) return;
        if (center == null || center.getWorld() == null) return;

        // Find nearest non-exempt player within 60 blocks (horizontal+vertical).
        Player nearest = null;
        double bestDistSq = 60.0 * 60.0;
        for (Player p : center.getWorld().getPlayers()) {
            if (isExempt(p)) continue;
            double dx = p.getLocation().getX() - center.getX();
            double dy = p.getLocation().getY() - center.getY();
            double dz = p.getLocation().getZ() - center.getZ();
            double dsq = dx * dx + dy * dy + dz * dz;
            if (dsq < bestDistSq) {
                bestDistSq = dsq;
                nearest = p;
            }
        }
        if (nearest == null) return;

        // Direction vector (XZ only, ignore Y so attack doesn't fly up/down).
        Location target = nearest.getLocation();
        double dx = target.getX() - center.getX();
        double dz = target.getZ() - center.getZ();
        double distSq = dx * dx + dz * dz;

        // Already close enough — don't jitter.
        if (distSq < 1.0) return;

        double dist = Math.sqrt(distSq);
        double speed = config.getFollowAiWalkSpeed();
        double moveX = (dx / dist) * speed;
        double moveZ = (dz / dist) * speed;

        // Update center.
        Location newCenter = center.clone().add(moveX, 0, moveZ);
        setCenter(newCenter);

        // Teleport every spawned Display by the same delta so visuals follow.
        for (Entity e : spawnedEntities) {
            if (!(e instanceof Display)) continue;
            if (e == null || !e.isValid()) continue;
            try {
                e.teleport(e.getLocation().add(moveX, 0, moveZ));
            } catch (Throwable ignored) {}
        }
    }
}
