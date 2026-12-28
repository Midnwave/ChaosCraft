package com.blockforge.chaoscraft.modes.seer;

import com.blockforge.chaoscraft.ChaosCraftPlugin;
import com.blockforge.chaoscraft.api.display.DisplayBuilder;
import com.blockforge.chaoscraft.nms.ai.SeerFlightGoal;
import net.minecraft.world.entity.Mob;
import org.bukkit.*;
import org.bukkit.attribute.Attribute;
import org.bukkit.craftbukkit.entity.CraftLivingEntity;
import org.bukkit.entity.*;
import org.bukkit.util.RayTraceResult;
import org.bukkit.util.Vector;

import java.lang.reflect.Method;
import java.util.*;
import java.util.logging.Level;

/**
 * Manages the Seer boss — a giant flying eyeball with a devastating beam attack.
 * The boss hovers above players, tracks them with smooth AI movement, and fires
 * a continuous purple beam that damages all players in its path.
 *
 * The boss cannot be killed directly. Players must destroy 10 crying obsidian orbs
 * around the arena. Each orb destroyed reduces the boss's max HP by 10M.
 * When all orbs are destroyed (max HP reaches 0), the boss dies instantly.
 *
 * MythicMobs integration uses reflection to avoid a hard dependency.
 * If MythicMobs is unavailable, an invisible Zombie with glowing is used as fallback.
 */
public class SeerBossManager {

    private final ChaosCraftPlugin plugin;
    private final SeerConfig config;

    private Entity bossEntity;
    private UUID bossUUID;
    private boolean bossAlive = false;
    private int orbsRemaining = 10;
    private Player primaryTarget;
    private boolean beamActive = false;
    private boolean beamCharging = false;
    private int beamChargeTick = 0;
    private Vector currentVelocity = new Vector(0, 0, 0);
    private SeerOrbManager orbManager; // set after construction

    // Target priority: tracks who broke orbs recently
    private final java.util.Map<UUID, Integer> orbBreakScores = new java.util.HashMap<>();
    private int targetSwapCooldown = 0;
    private SeerFlightGoal seerFlightGoal; // NMS AI goal

    public SeerBossManager(ChaosCraftPlugin plugin, SeerConfig config) {
        this.plugin = plugin;
        this.config = config;
    }

    // ========================================================================
    // Spawning
    // ========================================================================

    /**
     * Spawns the Seer boss in the given world.
     * Tries MythicMobs via reflection first, falls back to an invisible Zombie.
     */
    public void spawnBoss(World world) {
        if (bossAlive) return;

        // Find center of all online players in this world
        Location center = findPlayerCenter(world);
        if (center == null) {
            center = world.getSpawnLocation();
        }
        center = center.clone().add(0, config.getBossFloatHeight(), 0);

        // Spawn our own zombie entity (no MythicMobs dependency)
        // ModelEngine model is applied via reflection after spawn
        Entity spawned = spawnSeerEntity(center);

        bossEntity = spawned;
        bossUUID = spawned.getUniqueId();
        bossAlive = true;
        orbsRemaining = config.getOrbCount();
        primaryTarget = null;
        beamActive = false;
        beamCharging = false;
        beamChargeTick = 0;
        currentVelocity = new Vector(0, 0, 0);

        // Set max health to orbsRemaining * healthPerOrb
        long totalHealth = orbsRemaining * config.getOrbHealthPerOrb();
        if (bossEntity instanceof LivingEntity living) {
            var attr = living.getAttribute(Attribute.MAX_HEALTH);
            if (attr != null) {
                attr.setBaseValue(totalHealth);
                living.setHealth(attr.getValue());
            }
        }

        // Set up NMS AI — replace vanilla AI with custom flight goal
        setupNmsAI();

        // Force-load chunks around boss
        forceLoadChunksAround(bossEntity.getLocation(), 3);

        // Spawn effects
        world.playSound(center, Sound.ENTITY_WITHER_SPAWN, SoundCategory.HOSTILE, 2.0f, 0.3f);
        world.spawnParticle(Particle.END_ROD, center, 200, 5, 5, 5, 0.1);
        world.spawnParticle(Particle.DUST, center, 150, 8, 3, 8, 0.05,
                new Particle.DustOptions(Color.fromRGB(160, 0, 200), 2.5f));

        // Broadcast
        for (Player p : world.getPlayers()) {
            p.sendMessage(ChatColor.DARK_PURPLE + "" + ChatColor.BOLD + "The Seer awakens...");
        }

        plugin.getLogger().info("[Seer] Boss spawned at " + formatLoc(center)
                + " (HP: " + totalHealth + ", orbs: " + orbsRemaining + ")");
    }

    /** Takes on numbers that were changed while the boss is up. */
    public void applySettings() {
        if (!bossAlive || !(bossEntity instanceof LivingEntity living)) return;

        var attr = living.getAttribute(Attribute.MAX_HEALTH);
        double total = (double) config.getOrbCount() * config.getOrbHealthPerOrb();
        if (attr != null && attr.getBaseValue() != total) {
            attr.setBaseValue(total);
            double left = (double) orbsRemaining * config.getOrbHealthPerOrb();
            living.setHealth(Math.min(attr.getValue(), Math.max(1, left)));
        }
        if (seerFlightGoal != null) {
            seerFlightGoal.setHoverHeight(config.getBossFloatHeight());
            seerFlightGoal.setMoveSpeed(config.getBossMoveSpeed());
            seerFlightGoal.setDetectionRange(config.getBossDetectionRange());
        }
    }

    /**
     * Replace vanilla AI with NMS SeerFlightGoal.
     * Uses setDeltaMovement + getLookControl instead of Bukkit teleport
     * so ModelEngine model renders properly with head tracking.
     */
    private void setupNmsAI() {
        if (!(bossEntity instanceof LivingEntity living)) return;

        try {
            // Get NMS Mob handle
            net.minecraft.world.entity.Entity nmsEntity = ((CraftLivingEntity) living).getHandle();
            if (!(nmsEntity instanceof Mob nmsMob)) {
                plugin.getLogger().warning("[Seer] Boss entity is not a Mob — cannot set NMS AI");
                return;
            }

            // Clear ALL default AI goals
            nmsMob.goalSelector.removeAllGoals(g -> true);
            nmsMob.targetSelector.removeAllGoals(g -> true);

            // Set no gravity for floating
            nmsMob.setNoGravity(true);

            // Set follow range attribute for detection
            var followAttr = nmsMob.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.FOLLOW_RANGE);
            if (followAttr != null) followAttr.setBaseValue(config.getBossDetectionRange());

            // Add custom flight goal
            seerFlightGoal = new SeerFlightGoal(nmsMob);
            seerFlightGoal.setHoverHeight(config.getBossFloatHeight());
            seerFlightGoal.setMoveSpeed(config.getBossMoveSpeed());
            seerFlightGoal.setDetectionRange(config.getBossDetectionRange());
            nmsMob.goalSelector.addGoal(1, seerFlightGoal);

            // Make zombie silent + disable burn in sun
            if (living instanceof Zombie zombie) {
                zombie.setShouldBurnInDay(false);
            }
            living.setSilent(true);

            // Stop any navigation pathfinding that might conflict
            nmsMob.getNavigation().stop();

            plugin.getLogger().info("[Seer] NMS AI set up: flight goal active, detection range " + config.getBossDetectionRange());
        } catch (Exception e) {
            plugin.getLogger().warning("[Seer] Failed to set up NMS AI: " + e.getMessage());
            e.printStackTrace();
        }
    }

    /**
     * Spawn the Seer boss entity — our own Zombie with custom tag.
     * ModelEngine model is applied via reflection if available.
     * No MythicMobs dependency.
     */
    private Entity spawnSeerEntity(Location location) {
        Zombie zombie = location.getWorld().spawn(location, Zombie.class, z -> {
            z.setInvisible(true);  // Model provides the visual
            z.setSilent(true);
            z.setPersistent(true);
            z.setRemoveWhenFarAway(false);
            z.setShouldBurnInDay(false);
            z.setBaby(false);
            z.customName(net.kyori.adventure.text.Component.text("The Seer")
                    .color(net.kyori.adventure.text.format.TextColor.color(0xAA00FF)));
            z.setCustomNameVisible(false); // Model has its own name display

            // Add custom scoreboard tags
            z.addScoreboardTag("chaoscraft_seer_boss");
            z.addScoreboardTag("boss_target");
            z.addScoreboardTag("cc:seer");
        });

        // Try to apply ModelEngine model via reflection
        applyModelEngineModel(zombie, config.getBossModelEngineId(), config.getBossScale());

        plugin.getLogger().info("[Seer] Seer boss entity spawned (custom zombie + ModelEngine).");
        return zombie;
    }

    /**
     * Apply a ModelEngine model to an entity via reflection.
     */
    private void applyModelEngineModel(Entity entity, String modelId, double scale) {
        try {
            Class<?> meApiClass = Class.forName("com.ticxo.modelengine.api.ModelEngineAPI");

            // Create ActiveModel
            Method createModel = meApiClass.getMethod("createActiveModel", String.class);
            Object activeModel = createModel.invoke(null, modelId);
            if (activeModel == null) {
                plugin.getLogger().warning("[Seer] ModelEngine model '" + modelId + "' not found.");
                return;
            }

            // Set scale
            if (scale != 1.0) {
                Method setScale = activeModel.getClass().getMethod("setScale", double.class);
                setScale.invoke(activeModel, scale);
            }

            // Create ModeledEntity
            Method createModeledEntity = meApiClass.getMethod("createModeledEntity", Entity.class);
            Object modeledEntity = createModeledEntity.invoke(null, entity);

            // Add model
            Class<?> activeModelClass = Class.forName("com.ticxo.modelengine.api.model.ActiveModel");
            Method addModel = modeledEntity.getClass().getMethod("addModel", activeModelClass, boolean.class);
            addModel.invoke(modeledEntity, activeModel, true);

            plugin.getLogger().info("[Seer] ModelEngine model '" + modelId + "' applied (scale " + scale + ").");
        } catch (ClassNotFoundException e) {
            plugin.getLogger().info("[Seer] ModelEngine not installed — boss will appear as invisible zombie.");
        } catch (Exception e) {
            plugin.getLogger().warning("[Seer] Failed to apply ModelEngine model: " + e.getMessage());
        }
    }

    // Keep the old fallback reference for cleanup compatibility
    @SuppressWarnings("unused")
    private Entity spawnFallbackEntity_deprecated(Location location) {
        Zombie zombie = location.getWorld().spawn(location, Zombie.class, z -> {
            z.setInvisible(true);
            z.setSilent(true);
            z.setPersistent(true);
            z.addScoreboardTag("chaoscraft_seer_boss");
            z.addScoreboardTag("cc:seer");
        });

        plugin.getLogger().info("[Seer] Fallback Zombie boss spawned.");
        return zombie;
    }

    // ========================================================================
    // Tick loop
    // ========================================================================

    /**
     * Called every tick by the mode while active.
     */
    public void tick(World world) {
        if (!bossAlive) return;

        // Validate boss entity still exists
        if (bossEntity == null || bossEntity.isDead() || !bossEntity.isValid()) {
            onBossDied();
            return;
        }

        // Re-acquire entity by UUID if reference is stale
        if (!bossEntity.getWorld().equals(world)) {
            Entity found = Bukkit.getEntity(bossUUID);
            if (found == null || found.isDead()) {
                onBossDied();
                return;
            }
            bossEntity = found;
        }

        // 1. Target selection: mix of closest player + orb breaker priority
        targetSwapCooldown = Math.max(0, targetSwapCooldown - 1);

        // Decay orb break scores over time (1 point per second)
        if (world.getGameTime() % 20 == 0) {
            orbBreakScores.entrySet().removeIf(e -> {
                e.setValue(e.getValue() - 1);
                return e.getValue() <= 0;
            });
        }

        // Pick target every 2 seconds or if current target is invalid
        boolean needsNewTarget = primaryTarget == null || !primaryTarget.isOnline()
                || primaryTarget.isDead() || primaryTarget.getGameMode() != org.bukkit.GameMode.SURVIVAL
                || targetSwapCooldown <= 0;

        if (needsNewTarget) {
            targetSwapCooldown = 40; // Re-evaluate every 2 seconds
            Player bestTarget = null;
            double bestScore = -1;

            for (Player p : world.getPlayers()) {
                if (p.getGameMode() != org.bukkit.GameMode.SURVIVAL || p.isInvulnerable()) continue;

                double dist = p.getLocation().distance(bossEntity.getLocation());
                // Base score: closer = higher (inverse distance, max 100)
                double score = Math.max(0, 100 - dist);

                // Orb breaker bonus: +50 per recent orb broken
                int orbScore = orbBreakScores.getOrDefault(p.getUniqueId(), 0);
                score += orbScore * 50;

                if (score > bestScore) {
                    bestScore = score;
                    bestTarget = p;
                }
            }
            if (bestTarget != null) {
                primaryTarget = bestTarget;
            }
        }

        // 2. Beam logic
        tickBeam(world);

        // 3. Phase ambient particles
        tickAmbient();

        // 4. Keep chunks loaded (every 20 ticks)
        if (world.getGameTime() % 20 == 0) {
            forceLoadChunksAround(bossEntity.getLocation(), 3);
        }
    }

    // ========================================================================
    // AI Movement
    // ========================================================================

    /**
     * Smooth flying AI: finds nearest player, hovers above them, lerps velocity.
     */
    private void tickAI(World world) {
        // Find all players within detection range
        List<Player> detected = findPlayersInRange(world, config.getBossDetectionRange());
        if (detected.isEmpty()) return;

        // Select/update primary target (nearest, 20% swap chance if multiple nearby)
        updateTarget(detected);

        if (primaryTarget == null) return;

        // Calculate desired position — offset to the side so it looks down at an angle
        // Use the boss's current orbit angle for a dynamic offset
        double offsetDist = 8.0; // blocks to the side
        double orbitAngle = (System.currentTimeMillis() * 0.0005) % (Math.PI * 2); // slow orbit
        double offsetX = Math.cos(orbitAngle) * offsetDist;
        double offsetZ = Math.sin(orbitAngle) * offsetDist;
        Location desired = primaryTarget.getLocation().clone()
                .add(offsetX, config.getBossFloatHeight(), offsetZ);

        // Obstacle avoidance
        desired = avoidObstacles(bossEntity.getLocation(), desired);

        // Smooth movement (lerp velocity)
        Vector toDesired = desired.toVector().subtract(bossEntity.getLocation().toVector());
        double dist = toDesired.length();
        if (dist > 0.5) {
            Vector desiredVel = toDesired.normalize().multiply(Math.min(config.getBossMoveSpeed(), dist * 0.1));
            currentVelocity = currentVelocity.multiply(0.85).add(desiredVel.multiply(0.15)); // smooth lerp
        }

        // Apply movement using velocity instead of teleport
        // Teleporting every tick breaks ModelEngine model rendering
        if (bossEntity instanceof LivingEntity living) {
            // Set velocity for smooth movement (ModelEngine-friendly)
            living.setVelocity(currentVelocity);

            // Disable gravity so the zombie floats
            living.setGravity(false);

            // Face the target using entity rotation (not teleport)
            Vector lookDir = primaryTarget.getLocation().add(0, 1, 0).toVector()
                    .subtract(bossEntity.getLocation().toVector());
            if (lookDir.lengthSquared() > 0.01) {
                Location loc = bossEntity.getLocation();
                loc.setDirection(lookDir);
                // Only teleport for rotation, keep same position
                living.teleport(loc);
            }
        } else {
            // Fallback for non-living entities
            Location newLoc = bossEntity.getLocation().add(currentVelocity);
            Vector lookDir = primaryTarget.getLocation().add(0, 1, 0).toVector().subtract(newLoc.toVector());
            if (lookDir.lengthSquared() > 0.01) {
                newLoc.setDirection(lookDir);
            }
            bossEntity.teleport(newLoc);
        }
    }

    /**
     * Find all players within a given range of the boss.
     */
    private List<Player> findPlayersInRange(World world, double range) {
        List<Player> result = new ArrayList<>();
        if (bossEntity == null) return result;
        Location bossLoc = bossEntity.getLocation();
        double rangeSq = range * range;
        for (Player p : world.getPlayers()) {
            if (p.getGameMode() == GameMode.SURVIVAL && !p.isInvulnerable()) {
                if (p.getLocation().distanceSquared(bossLoc) <= rangeSq) {
                    result.add(p);
                }
            }
        }
        return result;
    }

    /**
     * Select or update the primary target. Picks nearest player,
     * with a 20% chance to swap if multiple are nearby.
     */
    private void updateTarget(List<Player> detected) {
        if (detected.isEmpty()) {
            primaryTarget = null;
            return;
        }

        // If current target is invalid, force re-target
        if (primaryTarget == null || !primaryTarget.isOnline()
                || primaryTarget.isDead() || !detected.contains(primaryTarget)) {
            primaryTarget = findNearest(detected);
            return;
        }

        // 20% swap chance when multiple players are nearby
        if (detected.size() > 1 && Math.random() < 0.20) {
            Player nearest = findNearest(detected);
            if (nearest != null && !nearest.equals(primaryTarget)) {
                primaryTarget = nearest;
            }
        }
    }

    /**
     * Find the nearest player in a list to the boss.
     */
    private Player findNearest(List<Player> players) {
        if (bossEntity == null || players.isEmpty()) return null;
        Location bossLoc = bossEntity.getLocation();
        Player nearest = null;
        double nearestDistSq = Double.MAX_VALUE;
        for (Player p : players) {
            double distSq = p.getLocation().distanceSquared(bossLoc);
            if (distSq < nearestDistSq) {
                nearestDistSq = distSq;
                nearest = p;
            }
        }
        return nearest;
    }

    /**
     * Obstacle avoidance: raycast in movement direction, adjust if solid block ahead.
     */
    private Location avoidObstacles(Location from, Location to) {
        Vector dir = to.toVector().subtract(from.toVector());
        if (dir.lengthSquared() < 0.01) return to;

        Vector normDir = dir.clone().normalize();
        World world = from.getWorld();

        // Raycast 3 blocks ahead
        RayTraceResult ray = world.rayTraceBlocks(from, normDir, 3.0);
        if (ray == null || ray.getHitBlock() == null) {
            return to; // No obstacle
        }

        // Obstacle found — try adjustments
        // Try Y+3 first
        Location adjusted = to.clone().add(0, 3, 0);
        RayTraceResult upRay = world.rayTraceBlocks(from, adjusted.toVector().subtract(from.toVector()).normalize(), 3.0);
        if (upRay == null || upRay.getHitBlock() == null) {
            return adjusted;
        }

        // Try +X
        adjusted = to.clone().add(3, 0, 0);
        RayTraceResult xRay = world.rayTraceBlocks(from, adjusted.toVector().subtract(from.toVector()).normalize(), 3.0);
        if (xRay == null || xRay.getHitBlock() == null) {
            return adjusted;
        }

        // Try -X
        adjusted = to.clone().add(-3, 0, 0);
        RayTraceResult negXRay = world.rayTraceBlocks(from, adjusted.toVector().subtract(from.toVector()).normalize(), 3.0);
        if (negXRay == null || negXRay.getHitBlock() == null) {
            return adjusted;
        }

        // Try +Z
        adjusted = to.clone().add(0, 0, 3);
        RayTraceResult zRay = world.rayTraceBlocks(from, adjusted.toVector().subtract(from.toVector()).normalize(), 3.0);
        if (zRay == null || zRay.getHitBlock() == null) {
            return adjusted;
        }

        // Try -Z
        adjusted = to.clone().add(0, 0, -3);
        RayTraceResult negZRay = world.rayTraceBlocks(from, adjusted.toVector().subtract(from.toVector()).normalize(), 3.0);
        if (negZRay == null || negZRay.getHitBlock() == null) {
            return adjusted;
        }

        // All blocked — return original and hope for the best
        return to;
    }

    // ========================================================================
    // Beam Logic
    // ========================================================================

    /**
     * Tick the beam: always active when player in range, off when not.
     * No charge phase — instant on/off based on distance.
     */
    private void tickBeam(World world) {
        // Beam is ALWAYS on — never turns off once boss is alive
        if (!beamActive) {
            beamActive = true;
            playAnimation("beam_fire");
        }

        // Re-play beam_fire every 10 ticks to prevent ModelEngine idle override
        if (world.getGameTime() % 10 == 0) {
            playAnimation("beam_fire");
        }

        // Reacquire target if needed
        if (primaryTarget == null || !primaryTarget.isOnline() || primaryTarget.isDead()) {
            for (Player p : world.getPlayers()) {
                if (p.getGameMode() == org.bukkit.GameMode.SURVIVAL && !p.isInvulnerable()) {
                    primaryTarget = p;
                    break;
                }
            }
            if (primaryTarget == null) return; // No players — skip damage/particles but beam stays on
        }

        if (beamActive) {
            Location from = bossEntity.getLocation();
            Location to = primaryTarget.getLocation().add(0, 1, 0);
            long gameTime = world.getGameTime();

            // Circling magenta dust particles spiraling from boss to player
            Vector beamDir = to.toVector().subtract(from.toVector());
            double beamLen = beamDir.length();
            if (beamLen > 0.5) {
                Vector norm = beamDir.normalize();
                // Two perpendicular vectors for the spiral plane
                Vector perp1 = norm.clone().crossProduct(new Vector(0, 1, 0)).normalize();
                Vector perp2 = norm.clone().crossProduct(perp1).normalize();
                // Handle edge case where beam is nearly vertical
                if (perp1.lengthSquared() < 0.01) {
                    perp1 = new Vector(1, 0, 0);
                    perp2 = new Vector(0, 0, 1);
                }

                Particle.DustOptions magenta = new Particle.DustOptions(Color.fromRGB(220, 0, 220), 1.8f);
                Particle.DustOptions purple = new Particle.DustOptions(Color.fromRGB(160, 0, 200), 1.3f);
                double timeOffset = gameTime * 0.15; // animation speed

                for (double d = 0; d < beamLen; d += 0.6) {
                    double t = d / beamLen;
                    // Base position along beam
                    double bx = from.getX() + (to.getX() - from.getX()) * t;
                    double by = from.getY() + (to.getY() - from.getY()) * t;
                    double bz = from.getZ() + (to.getZ() - from.getZ()) * t;

                    // Spiral 1 — clockwise
                    double angle1 = d * 0.8 + timeOffset;
                    double radius = 1.2;
                    double sx = bx + perp1.getX() * Math.cos(angle1) * radius + perp2.getX() * Math.sin(angle1) * radius;
                    double sy = by + perp1.getY() * Math.cos(angle1) * radius + perp2.getY() * Math.sin(angle1) * radius;
                    double sz = bz + perp1.getZ() * Math.cos(angle1) * radius + perp2.getZ() * Math.sin(angle1) * radius;
                    world.spawnParticle(Particle.DUST, sx, sy, sz, 1, 0, 0, 0, 0, magenta);

                    // Spiral 2 — counter-clockwise, offset by 180 degrees
                    double angle2 = d * 0.8 - timeOffset + Math.PI;
                    sx = bx + perp1.getX() * Math.cos(angle2) * radius + perp2.getX() * Math.sin(angle2) * radius;
                    sy = by + perp1.getY() * Math.cos(angle2) * radius + perp2.getY() * Math.sin(angle2) * radius;
                    sz = bz + perp1.getZ() * Math.cos(angle2) * radius + perp2.getZ() * Math.sin(angle2) * radius;
                    world.spawnParticle(Particle.DUST, sx, sy, sz, 1, 0, 0, 0, 0, purple);
                }

                // Impact glow at player
                world.spawnParticle(Particle.DUST, to, 5, 0.3, 0.3, 0.3, 0.01,
                        new Particle.DustOptions(Color.fromRGB(200, 50, 255), 2.0f));
            }

            // Debug: show beam damage radius on the ground
            if (plugin.getConfig().getBoolean("debug", false) && gameTime % 3 == 0) {
                // Draw circle on the ground where beam intersects ground level
                // The beam goes from 'from' to 'to' — find ground impact point
                Location groundPoint = to.clone();
                groundPoint.setY(primaryTarget.getLocation().getY());
                Particle.DustOptions debugDust = new Particle.DustOptions(Color.fromRGB(255, 50, 50), 0.8f);
                for (int deg = 0; deg < 360; deg += 15) {
                    double rad = Math.toRadians(deg);
                    double rx = groundPoint.getX() + Math.cos(rad) * 2.5; // 2.5 = damage radius
                    double rz = groundPoint.getZ() + Math.sin(rad) * 2.5;
                    world.spawnParticle(Particle.DUST, rx, groundPoint.getY() + 0.1, rz, 1, 0, 0, 0, 0, debugDust);
                }
            }

            // Damage: subtract health every X ticks (configurable)
            // Only damages players within beam range AND within beam line radius
            // Respects absorption but bypasses armor — no screen shake
            double beamRange = config.getBossBeamRange();
            double beamDamage = config.getBossBeamDamagePerTick()
                    * com.blockforge.chaoscraft.api.difficulty.Difficulty.damage("seer");
            int beamDamageInterval = config.getBossBeamDamageInterval();
            if (beamDamageInterval > 0 && gameTime % beamDamageInterval == 0) {
                for (Player p : world.getPlayers()) {
                    if (p.getGameMode() != GameMode.SURVIVAL || p.isInvulnerable()) continue;
                    // Must be within beam range of boss
                    double distToBoss = p.getLocation().distance(from);
                    if (distToBoss > beamRange) continue;
                    // Must be within 2.5 blocks of beam line
                    if (distanceToLine(p.getLocation().add(0, 1, 0), from, to) <= 2.5) {
                        if (plugin.getBadgeService() != null) plugin.getBadgeService().wasHit(p);
                        double absorption = p.getAbsorptionAmount();
                        if (absorption > 0) {
                            double newAbsorption = Math.max(0, absorption - beamDamage);
                            p.setAbsorptionAmount((float) newAbsorption);
                        } else {
                            double newHealth = Math.max(1.0, p.getHealth() - beamDamage);
                            p.setHealth(newHealth);
                        }
                    }
                }
            }

            // Beam sound every 10 ticks
            if (world.getGameTime() % 10 == 0) {
                world.playSound(from, Sound.ENTITY_GUARDIAN_ATTACK, SoundCategory.HOSTILE, 1.5f, 0.3f);
            }
        }
    }

    /**
     * Standard point-to-line-segment distance using cross product.
     */
    private double distanceToLine(Location point, Location lineStart, Location lineEnd) {
        Vector p = point.toVector();
        Vector a = lineStart.toVector();
        Vector b = lineEnd.toVector();

        Vector ab = b.clone().subtract(a);
        Vector ap = p.clone().subtract(a);

        double abLenSq = ab.lengthSquared();
        if (abLenSq < 0.0001) {
            return ap.length();
        }

        // Project point onto line, clamped to segment
        double t = ap.dot(ab) / abLenSq;
        t = Math.max(0, Math.min(1, t));

        // Closest point on segment
        Vector closest = a.clone().add(ab.clone().multiply(t));
        return p.distance(closest);
    }

    /**
     * Stop the beam and reset charge state.
     */
    public void stopBeam() {
        if (beamActive) {
            playAnimation("beam_stop");
        }
        beamActive = false;
        beamCharging = false;
        beamChargeTick = 0;
    }

    /**
     * Force-start the beam (admin).
     */
    public void startBeam() {
        if (!bossAlive || primaryTarget == null) return;
        beamCharging = true;
        beamChargeTick = 0;
    }

    // ========================================================================
    // Ambient effects
    // ========================================================================

    /**
     * Phase ambient particles based on orbs remaining.
     */
    private void tickAmbient() {
        if (bossEntity == null || !bossAlive) return;
        Location loc = bossEntity.getLocation();
        World world = loc.getWorld();
        if (world == null) return;

        // Boss ambient sound — plays configurable sound at boss location
        String ambientSound = config.getBossAmbientSound();
        int soundInterval = config.getBossAmbientSoundInterval();
        float soundVolume = config.getBossAmbientSoundVolume();
        if (!ambientSound.isEmpty() && soundInterval > 0 && world.getGameTime() % soundInterval == 0) {
            world.playSound(loc, ambientSound, SoundCategory.HOSTILE, soundVolume, 1.0f);
        }

        // Purple aura particles
        if (world.getGameTime() % 3 == 0) {
            world.spawnParticle(Particle.DUST, loc, 5, 2, 2, 2, 0.01,
                    new Particle.DustOptions(Color.fromRGB(160, 0, 200), 1.5f));
        }

        // Intensify as orbs are destroyed (fewer remaining = more particles)
        int destroyed = config.getOrbCount() - orbsRemaining;
        if (destroyed > 0 && world.getGameTime() % 5 == 0) {
            int extraParticles = destroyed * 2;
            world.spawnParticle(Particle.DUST, loc, extraParticles, 3, 3, 3, 0.02,
                    new Particle.DustOptions(Color.fromRGB(200, 0, 180), 2.0f));
            // End rod sparkle when weakened
            if (destroyed >= 5) {
                world.spawnParticle(Particle.END_ROD, loc, destroyed, 2, 2, 2, 0.05);
            }
        }
    }

    // ========================================================================
    // Orb destruction callback
    // ========================================================================

    /**
     * Called by SeerOrbManager when an orb is destroyed.
     * Reduces orbsRemaining and updates boss max health.
     */
    public void updateMaxHealth(long newMaxHealth) {
        orbsRemaining--;
        if (orbsRemaining < 0) orbsRemaining = 0;

        // Max health stays at 100M — only current health drops
        if (bossEntity instanceof LivingEntity living) {
            double newCurrentHealth = Math.max(1, newMaxHealth);
            living.setHealth(Math.min(living.getHealth(), newCurrentHealth));
        }

        plugin.getLogger().info("[Seer] Orb destroyed! Orbs remaining: " + orbsRemaining
                + ", boss current HP set to: " + newMaxHealth);

        // Debug-only broadcast
        if (plugin.getConfig().getBoolean("debug", false) && bossEntity != null && bossEntity.getWorld() != null) {
            for (Player p : bossEntity.getWorld().getPlayers()) {
                p.sendMessage(ChatColor.LIGHT_PURPLE + "An orb shatters! The Seer weakens... ("
                        + orbsRemaining + " orbs remain)");
            }
        }

        // Boss screams in pain
        if (bossEntity != null) {
            World world = bossEntity.getWorld();
            Location loc = bossEntity.getLocation();
            world.playSound(loc, Sound.ENTITY_GHAST_SCREAM, SoundCategory.HOSTILE, 2.0f, 0.5f);
            world.spawnParticle(Particle.DUST, loc, 50, 3, 3, 3, 0.1,
                    new Particle.DustOptions(Color.fromRGB(200, 0, 180), 2.5f));
        }

        if (newMaxHealth <= 0) {
            onAllOrbsDestroyed();
        }
    }

    /**
     * All orbs destroyed — the Seer dies instantly.
     */
    private void onAllOrbsDestroyed() {
        if (!bossAlive) return;
        bossAlive = false;

        plugin.getLogger().info("[Seer] All orbs destroyed! The Seer has been vanquished!");

        Location deathLoc = (bossEntity != null && bossEntity.isValid())
                ? bossEntity.getLocation()
                : null;

        if (deathLoc != null) {
            World world = deathLoc.getWorld();

            // Death sounds
            world.playSound(deathLoc, Sound.ENTITY_ENDER_DRAGON_DEATH, SoundCategory.HOSTILE, 3.0f, 0.4f);
            world.playSound(deathLoc, Sound.ENTITY_GENERIC_EXPLODE, SoundCategory.HOSTILE, 2.5f, 0.5f);
            world.playSound(deathLoc, Sound.ENTITY_WITHER_DEATH, SoundCategory.HOSTILE, 2.0f, 0.3f);

            // Massive particle explosion
            world.spawnParticle(Particle.END_ROD, deathLoc, 500, 10, 10, 10, 0.3);
            world.spawnParticle(Particle.FLASH, deathLoc, 5, 0, 0, 0, 0, org.bukkit.Color.WHITE);
            world.spawnParticle(Particle.DUST, deathLoc, 300, 15, 10, 15, 0.1,
                    new Particle.DustOptions(Color.fromRGB(170, 0, 255), 3.0f));
            world.spawnParticle(Particle.DUST, deathLoc, 200, 12, 8, 12, 0.05,
                    new Particle.DustOptions(Color.fromRGB(200, 0, 180), 2.5f));
            world.spawnParticle(Particle.DRAGON_BREATH, deathLoc, 100, 8, 5, 8, 0.08, 1.0f);

            // Broadcast
            for (Player p : world.getPlayers()) {
                p.sendMessage(ChatColor.DARK_PURPLE + "" + ChatColor.BOLD + "The Seer has been vanquished!");
            }
        }

        // Stop beam
        stopBeam();

        // Remove entity
        if (bossEntity != null && bossEntity.isValid() && !bossEntity.isDead()) {
            bossEntity.remove();
        }
    }

    /**
     * Called when the boss entity dies unexpectedly (external kill).
     */
    private void onBossDied() {
        if (!bossAlive) return;
        bossAlive = false;
        stopBeam();

        plugin.getLogger().info("[Seer] Boss entity died unexpectedly.");

        if (bossEntity != null) {
            Location loc = bossEntity.getLocation();
            World world = loc.getWorld();
            if (world != null) {
                world.spawnParticle(Particle.DUST, loc, 100, 5, 5, 5, 0.05,
                        new Particle.DustOptions(Color.fromRGB(160, 0, 200), 2.0f));
                for (Player p : world.getPlayers()) {
                    p.sendMessage(ChatColor.DARK_PURPLE + "" + ChatColor.BOLD + "The Seer has been vanquished!");
                }
            }
        }
    }

    // ========================================================================
    // ModelEngine Animation
    // ========================================================================

    /**
     * Play a ModelEngine animation on the boss entity via reflection.
     * Silently fails if ModelEngine is not available.
     */
    private void playAnimation(String name) {
        if (bossEntity == null) return;
        try {
            Class<?> modelEngineAPI = Class.forName("com.ticxo.modelengine.api.ModelEngineAPI");

            Method getModeledEntity;
            Object modeled;
            try {
                getModeledEntity = modelEngineAPI.getMethod("getModeledEntity", org.bukkit.entity.Entity.class);
                modeled = getModeledEntity.invoke(null, bossEntity);
            } catch (NoSuchMethodException e) {
                getModeledEntity = modelEngineAPI.getMethod("getModeledEntity", UUID.class);
                modeled = getModeledEntity.invoke(null, bossUUID);
            }
            if (modeled == null) return;

            Method getModels = modeled.getClass().getMethod("getModels");
            @SuppressWarnings("unchecked")
            Map<String, Object> models = (Map<String, Object>) getModels.invoke(modeled);
            if (models == null || models.isEmpty()) return;

            Object activeModel = models.values().iterator().next();
            Method getAnimationHandler = activeModel.getClass().getMethod("getAnimationHandler");
            Object animHandler = getAnimationHandler.invoke(activeModel);

            // Stop ALL default animations that ModelEngine auto-plays based on entity state
            // These override our custom animations when the entity is stationary
            try {
                Method stopAnim = animHandler.getClass().getMethod("stopAnimation", String.class);
                stopAnim.invoke(animHandler, "idle");
                stopAnim.invoke(animHandler, "walk");
                stopAnim.invoke(animHandler, "strafe");
                stopAnim.invoke(animHandler, "jump");
                stopAnim.invoke(animHandler, "jump_start");
                stopAnim.invoke(animHandler, "jump_end");
                stopAnim.invoke(animHandler, "hover");
                stopAnim.invoke(animHandler, "fly");
                stopAnim.invoke(animHandler, "spawn");
                stopAnim.invoke(animHandler, "death");
            } catch (Exception ignored) {
                // stopAnimation might not exist — ignore
            }

            // Now play our custom animation with force=true
            Method playAnimation = animHandler.getClass().getMethod("playAnimation",
                    String.class, double.class, double.class, double.class, boolean.class);
            playAnimation.invoke(animHandler, name, 0.0, 0.0, 1.0, true);

        } catch (ClassNotFoundException ignored) {
        } catch (Exception e) {
            plugin.getLogger().warning("[Seer] Failed to play animation '" + name + "': " + e.getMessage());
        }
    }

    // ========================================================================
    // Cleanup
    // ========================================================================

    /**
     * Full cleanup — remove boss entity, clear displays, reset all state.
     */
    public void cleanup() {
        stopBeam();

        if (bossEntity != null) {
            // Unforce chunks
            unforceChunksAround(bossEntity.getLocation(), 3);

            if (bossEntity.isValid() && !bossEntity.isDead()) {
                bossEntity.remove();
            }
        }

        bossEntity = null;
        bossUUID = null;
        bossAlive = false;
        orbsRemaining = 10;
        primaryTarget = null;
        beamActive = false;
        beamCharging = false;
        beamChargeTick = 0;
        currentVelocity = new Vector(0, 0, 0);
    }

    /**
     * Force-kill the boss (admin command).
     */
    public void forceKill() {
        if (!bossAlive) return;
        if (bossEntity instanceof LivingEntity living) {
            living.setHealth(0);
        } else if (bossEntity != null) {
            bossEntity.remove();
        }
        onBossDied();
    }

    // ========================================================================
    // Chunk management
    // ========================================================================

    private void forceLoadChunksAround(Location center, int radius) {
        if (center == null || center.getWorld() == null) return;
        World world = center.getWorld();
        int cx = center.getBlockX() >> 4;
        int cz = center.getBlockZ() >> 4;
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                world.setChunkForceLoaded(cx + dx, cz + dz, true);
            }
        }
    }

    private void unforceChunksAround(Location center, int radius) {
        if (center == null || center.getWorld() == null) return;
        World world = center.getWorld();
        int cx = center.getBlockX() >> 4;
        int cz = center.getBlockZ() >> 4;
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                world.setChunkForceLoaded(cx + dx, cz + dz, false);
            }
        }
    }

    // ========================================================================
    // Getters
    // ========================================================================

    public boolean isBossAlive() { return bossAlive; }
    public boolean isBeamActive() { return beamActive; }
    public Entity getBossEntity() { return bossEntity; }
    public int getOrbsRemaining() { return orbsRemaining; }

    public void forceSpawn(World world) {
        if (bossAlive) cleanup();
        spawnBoss(world);
    }

    public void forceBeam() {
        if (!bossAlive || beamActive || beamCharging) return;
        beamCharging = true;
        beamChargeTick = 0;
    }

    public void setOrbManager(SeerOrbManager orbManager) {
        this.orbManager = orbManager;
    }

    /**
     * Called by OrbManager when a player breaks an orb.
     * Increases that player's targeting priority so the boss focuses them.
     */
    public void onPlayerBrokeOrb(Player player) {
        orbBreakScores.merge(player.getUniqueId(), 5, Integer::sum); // +5 score, decays 1/sec
        // Immediately swap target to the orb breaker
        primaryTarget = player;
        targetSwapCooldown = 100; // Stay on them for 5 seconds
    }

    // ========================================================================
    // Utility
    // ========================================================================

    private Location findPlayerCenter(World world) {
        List<Player> players = world.getPlayers();
        if (players.isEmpty()) return null;
        double x = 0, y = 0, z = 0;
        for (Player p : players) {
            Location loc = p.getLocation();
            x += loc.getX();
            y += loc.getY();
            z += loc.getZ();
        }
        int count = players.size();
        return new Location(world, x / count, y / count, z / count);
    }

    private String formatLoc(Location loc) {
        return String.format("(%s, %.1f, %.1f, %.1f)",
                loc.getWorld().getName(), loc.getX(), loc.getY(), loc.getZ());
    }
}
