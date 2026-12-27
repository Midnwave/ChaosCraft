package com.blockforge.chaoscraft.services.mobspawn.custom;

import com.blockforge.chaoscraft.ChaosCraftPlugin;
import org.bukkit.*;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.entity.*;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.util.BoundingBox;
import org.bukkit.util.Vector;

import java.util.*;
import java.util.function.DoubleSupplier;
import java.util.function.Predicate;

/**
 * Drives the abilities of the plugin's own mobs. Every attack shows where it will land before it does,
 * and hits only what is still there.
 */
public final class MobAbilityRunner implements Listener {

    /** What the spawn service tells the runner about a mob it looks after. */
    public interface Owner {
        /** A helper called in by one of these mobs, to be counted and cleaned up with it. */
        void helper(UUID summoner, LivingEntity helper, double damage);
    }

    /** Ticks a mob rests between two abilities. */
    private static final int REST = 55;
    private static final Color WARN = Color.fromRGB(255, 140, 40);
    private static final Color DANGER = Color.fromRGB(230, 40, 50);

    private final ChaosCraftPlugin plugin;
    private final CustomMobSpawner spawner;
    private final Owner owner;
    private final Map<UUID, Brain> brains = new HashMap<>();
    private long now;

    public MobAbilityRunner(ChaosCraftPlugin plugin, CustomMobSpawner spawner, Owner owner) {
        this.plugin = plugin;
        this.spawner = spawner;
        this.owner = owner;
        Bukkit.getPluginManager().registerEvents(this, plugin);
        Bukkit.getScheduler().runTaskTimer(plugin, this::tick, 1L, 1L);
    }

    /**
     * Starts looking after a mob. {@code spared} names the players it must leave alone,
     * {@code strength} is what its ability damage is multiplied by at the time of a hit.
     */
    public void adopt(LivingEntity entity, CustomMob mob, Predicate<Player> spared, DoubleSupplier strength) {
        if (mob.abilities().isEmpty()) return;
        brains.put(entity.getUniqueId(), new Brain(entity.getUniqueId(), mob, spared, strength));
    }

    public void forget(UUID id) {
        Brain brain = brains.remove(id);
        if (brain == null) return;
        if (brain.cast != null && Bukkit.getEntity(id) instanceof LivingEntity self) brain.cast.stop(self);
    }

    /** What an enraged mob's melee hits are multiplied by. */
    public double meleeBoost(UUID id) {
        Brain brain = brains.get(id);
        return brain != null && brain.enraged ? 1.5 : 1;
    }

    // ── Each tick ────────────────────────────────────────────────────

    private void tick() {
        now++;
        if (brains.isEmpty()) return;
        for (Brain brain : new ArrayList<>(brains.values())) {
            if (!(Bukkit.getEntity(brain.id) instanceof LivingEntity self) || !self.isValid() || self.isDead()) {
                brains.remove(brain.id);
                continue;
            }
            try {
                brain.tick(self);
            } catch (RuntimeException e) {
                plugin.getLogger().warning("[Mobs] An ability of " + brain.mob.id() + " failed: " + e);
                brains.remove(brain.id);
            }
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onHurt(EntityDamageEvent event) {
        Brain brain = brains.get(event.getEntity().getUniqueId());
        if (brain == null) return;
        if (now < brain.shieldUntil) {
            event.setDamage(event.getDamage() * 0.3);
            Location at = event.getEntity().getLocation().add(0, 1, 0);
            at.getWorld().playSound(at, Sound.ITEM_SHIELD_BLOCK, 0.7f, 0.8f);
        }
        brain.hurtTaken += event.getFinalDamage();
    }

    // ── One mob ──────────────────────────────────────────────────────

    /** An ability part way through. */
    private abstract class Cast {
        final MobAbility ability;
        int t = -1;

        Cast(MobAbility ability) {
            this.ability = ability;
        }

        /** @return false once it is over */
        abstract boolean step(LivingEntity self);

        void stop(LivingEntity self) {
            if (self instanceof Mob mob) mob.setAware(true);
        }
    }

    private static final class Patch {
        final Location at;
        final long until;

        Patch(Location at, long until) {
            this.at = at;
            this.until = until;
        }
    }

    private final class Brain {
        final UUID id;
        final CustomMob mob;
        final Predicate<Player> spared;
        final DoubleSupplier strength;
        final Map<MobAbility, Long> readyAt = new EnumMap<>(MobAbility.class);
        final List<Patch> patches = new ArrayList<>();
        final List<UUID> helpers = new ArrayList<>();
        final Map<UUID, Long> burnedAt = new HashMap<>();
        Cast cast;
        long pauseUntil = now + 40;
        long shieldUntil;
        double hurtTaken;
        boolean enraged;
        boolean shielded;

        Brain(UUID id, CustomMob mob, Predicate<Player> spared, DoubleSupplier strength) {
            this.id = id;
            this.mob = mob;
            this.spared = spared;
            this.strength = strength;
        }

        void tick(LivingEntity self) {
            passives(self);
            if (cast != null) {
                cast.t++;
                if (!cast.step(self)) {
                    cast.stop(self);
                    readyAt.put(cast.ability, now + cast.ability.cooldownTicks());
                    cast = null;
                    pauseUntil = now + REST;
                }
                return;
            }
            if (now % 5 != 0) return;
            Player target = target(self);
            if (target == null) return;
            if (self instanceof Mob m && m.getTarget() == null) m.setTarget(target);
            if (now >= pauseUntil) cast = choose(self, target);
        }

        private void passives(LivingEntity self) {
            if (shielded && now >= shieldUntil) {
                shielded = false;
                self.setGlowing(mob.glowing());
            }
            if (shielded && now % 4 == 0) {
                ring(self.getLocation().add(0, 1, 0), 0.9, Color.WHITE, 1.0f, 12);
            }
            if (mob.abilities().contains(MobAbility.ENRAGE)) enrage(self);
            if (mob.abilities().contains(MobAbility.TRAIL)) trail(self);
        }

        private void enrage(LivingEntity self) {
            AttributeInstance health = self.getAttribute(Attribute.MAX_HEALTH);
            if (!enraged && health != null && self.getHealth() < health.getValue() * 0.35) {
                enraged = true;
                AttributeInstance speed = self.getAttribute(Attribute.MOVEMENT_SPEED);
                if (speed != null) speed.setBaseValue(speed.getBaseValue() * 1.35);
                self.getWorld().playSound(self.getLocation(), Sound.ENTITY_RAVAGER_ROAR, 1.6f, 1.2f);
            }
            if (enraged && now % 5 == 0) {
                dust(self.getLocation().add(0, self.getHeight() * 0.7, 0), DANGER, 1.4f, 3, 0.35);
            }
        }

        private void trail(LivingEntity self) {
            Location feet = self.getLocation();
            if (now % 10 == 0 && (patches.isEmpty()
                    || patches.get(patches.size() - 1).at.distanceSquared(feet) > 1.4)) {
                patches.add(new Patch(feet.clone(), now + 100));
            }
            patches.removeIf(p -> now >= p.until || !p.at.getWorld().equals(feet.getWorld()));
            if (now % 4 == 0) {
                for (Patch patch : patches) {
                    patch.at.getWorld().spawnParticle(Particle.FLAME, patch.at.clone().add(0, 0.15, 0),
                            3, 0.45, 0.05, 0.45, 0.005);
                }
            }
            if (now % 2 != 0 || patches.isEmpty()) return;
            for (Player player : near(self, 48)) {
                Long last = burnedAt.get(player.getUniqueId());
                if (last != null && now - last < 10) continue;
                Location at = player.getLocation();
                for (Patch patch : patches) {
                    double dx = at.getX() - patch.at.getX();
                    double dz = at.getZ() - patch.at.getZ();
                    if (dx * dx + dz * dz < 1.1 && Math.abs(at.getY() - patch.at.getY()) < 1) {
                        burnedAt.put(player.getUniqueId(), now);
                        hurt(player, 0.2, "was burned in the trail of");
                        break;
                    }
                }
            }
        }

        // ── Picking ──────────────────────────────────────────────────

        private Cast choose(LivingEntity self, Player target) {
            double distance = self.getLocation().distance(target.getLocation());
            AttributeInstance health = self.getAttribute(Attribute.MAX_HEALTH);
            double share = health == null ? 1 : self.getHealth() / health.getValue();
            helpers.removeIf(h -> !(Bukkit.getEntity(h) instanceof LivingEntity l) || l.isDead());

            List<MobAbility> open = new ArrayList<>();
            for (MobAbility ability : mob.abilities()) {
                if (ability.cooldownTicks() == 0 || now < readyAt.getOrDefault(ability, 0L)) continue;
                boolean fits = switch (ability) {
                    case POUNCE -> distance >= 4 && distance <= 14 && self.isOnGround();
                    case SLAM -> distance <= 7 && self.isOnGround();
                    case CHARGE -> distance >= 5 && distance <= 16 && self.isOnGround();
                    case VOLLEY -> distance >= 4 && distance <= 20 && self.hasLineOfSight(target);
                    case HOOK -> distance >= 6 && distance <= 15 && self.hasLineOfSight(target);
                    case SUMMON -> distance <= 20 && helpers.size() < 4;
                    case MEND -> share < 0.6;
                    case SHIELD -> distance <= 12 && share < 0.9;
                    case BLINK -> distance >= 6 && distance <= 20;
                    default -> false;
                };
                if (fits) open.add(ability);
            }
            if (open.isEmpty()) return null;
            MobAbility pick = open.get(new Random().nextInt(open.size()));
            return switch (pick) {
                case POUNCE -> pounce(target);
                case SLAM -> slam();
                case CHARGE -> charge(self, target);
                case VOLLEY -> volley(target);
                case HOOK -> hook(target);
                case SUMMON -> summon();
                case MEND -> mend();
                case SHIELD -> shield();
                case BLINK -> blink(target);
                default -> null;
            };
        }

        /** The player it is after: whoever it already chases, otherwise the closest it may hurt. */
        private Player target(LivingEntity self) {
            if (self instanceof Mob m && m.getTarget() instanceof Player chased && open(chased)
                    && chased.getWorld().equals(self.getWorld())
                    && chased.getLocation().distanceSquared(self.getLocation()) < 24 * 24) {
                return chased;
            }
            Player best = null;
            double bestSq = 24 * 24;
            for (Player player : near(self, 24)) {
                double distance = player.getLocation().distanceSquared(self.getLocation());
                if (distance < bestSq) {
                    bestSq = distance;
                    best = player;
                }
            }
            return best;
        }

        private boolean open(Player player) {
            return (player.getGameMode() == GameMode.SURVIVAL || player.getGameMode() == GameMode.ADVENTURE)
                    && !player.isDead() && !spared.test(player);
        }

        private List<Player> near(LivingEntity self, double range) {
            List<Player> players = new ArrayList<>();
            for (Player player : self.getWorld().getPlayers()) {
                if (open(player) && player.getLocation().distanceSquared(self.getLocation()) <= range * range) {
                    players.add(player);
                }
            }
            return players;
        }

        private boolean hurt(Player player, double share, String how) {
            String name = mob.name().replaceAll("&[0-9a-fk-orA-FK-OR]", "");
            return plugin.getChaosDamage().hurtFlat(player,
                    mob.abilityDamage() * share * strength.getAsDouble(), 1.0, how + " " + name);
        }

        // ── The abilities ────────────────────────────────────────────

        private Cast pounce(Player target) {
            Location spot = target.getLocation().clone();
            return new Cast(MobAbility.POUNCE) {
                boolean airborne;
                final Set<UUID> hit = new HashSet<>();

                @Override boolean step(LivingEntity self) {
                    if (!airborne) {
                        hold(self);
                        if (t % 3 == 0) ring(spot.clone().add(0, 0.15, 0), 2.4, t < 10 ? WARN : DANGER, 1.3f, 26);
                        if (t == 0) sound(self, Sound.ENTITY_RAVAGER_STEP, 1.4f, 0.6f);
                        if (t < 16) return true;
                        Vector way = spot.toVector().subtract(self.getLocation().toVector()).setY(0);
                        double distance = way.length();
                        if (distance > 0.1) way.normalize().multiply(AbilityMath.leapSpeed(distance));
                        self.setVelocity(way.setY(0.62));
                        sound(self, Sound.ENTITY_GOAT_LONG_JUMP, 1.4f, 0.7f);
                        airborne = true;
                        return true;
                    }
                    if (t % 3 == 0) ring(spot.clone().add(0, 0.15, 0), 2.4, DANGER, 1.3f, 26);
                    if ((t > 22 && self.isOnGround()) || t > 45) {
                        spot.getWorld().spawnParticle(Particle.EXPLOSION, spot.clone().add(0, 0.4, 0), 6, 1.2, 0.2, 1.2);
                        spot.getWorld().playSound(spot, Sound.ENTITY_GENERIC_EXPLODE, 0.9f, 1.3f);
                        for (Player player : near(self, 48)) {
                            Location at = player.getLocation();
                            double dx = at.getX() - spot.getX();
                            double dz = at.getZ() - spot.getZ();
                            if (dx * dx + dz * dz <= 2.4 * 2.4 && Math.abs(at.getY() - spot.getY()) < 2.5) {
                                hurt(player, 1.0, "was pounced on by");
                            }
                        }
                        return false;
                    }
                    return true;
                }
            };
        }

        private Cast slam() {
            return new Cast(MobAbility.SLAM) {
                Location centre;
                final Set<UUID> hit = new HashSet<>();

                @Override boolean step(LivingEntity self) {
                    if (t < 22) {
                        hold(self);
                        if (t == 0) sound(self, Sound.ENTITY_IRON_GOLEM_ATTACK, 1.5f, 0.5f);
                        if (t % 2 == 0) {
                            ring(self.getLocation().add(0, 0.15, 0), 1.2, WARN, 1.2f, 14);
                            ring(self.getLocation().add(0, self.getHeight() + 0.2 + t * 0.03, 0), 0.6, WARN, 1.2f, 8);
                        }
                        return true;
                    }
                    if (centre == null) {
                        centre = self.getLocation().clone();
                        centre.getWorld().playSound(centre, Sound.BLOCK_ANVIL_LAND, 1.2f, 0.5f);
                    }
                    double radius = 1 + (t - 22) * AbilityMath.SLAM_SPEED;
                    ring(centre.clone().add(0, 0.2, 0), radius, DANGER, 1.6f, (int) (radius * 14));
                    for (Player player : near(self, 48)) {
                        if (hit.contains(player.getUniqueId()) || !player.getWorld().equals(centre.getWorld())) continue;
                        Location at = player.getLocation();
                        double distance = Math.hypot(at.getX() - centre.getX(), at.getZ() - centre.getZ());
                        if (AbilityMath.ringHits(distance, radius, at.getY() - centre.getY())) {
                            hit.add(player.getUniqueId());
                            if (hurt(player, 1.0, "was caught by the slam of")) {
                                player.setVelocity(player.getVelocity().setY(0.45));
                            }
                        }
                    }
                    return radius < AbilityMath.SLAM_REACH;
                }
            };
        }

        private Cast charge(LivingEntity caster, Player target) {
            Vector way = target.getLocation().toVector().subtract(caster.getLocation().toVector()).setY(0);
            if (way.lengthSquared() < 0.01) way = new Vector(1, 0, 0);
            Vector heading = way.normalize();
            Location from = caster.getLocation().clone();
            return new Cast(MobAbility.CHARGE) {
                final Set<UUID> hit = new HashSet<>();

                @Override boolean step(LivingEntity self) {
                    if (t < 20) {
                        hold(self);
                        face(self, heading);
                        if (t == 0) sound(self, Sound.ENTITY_HOGLIN_ANGRY, 1.5f, 0.7f);
                        if (t % 3 == 0) {
                            line(from.clone().add(0, 0.2, 0), from.clone().add(heading.clone().multiply(14)).add(0, 0.2, 0),
                                    t < 12 ? WARN : DANGER, 1.4f, 0.6);
                        }
                        return true;
                    }
                    hold(self);
                    Vector velocity = heading.clone().multiply(0.9);
                    velocity.setY(Math.max(-0.4, self.getVelocity().getY()));
                    self.setVelocity(velocity);
                    self.getWorld().spawnParticle(Particle.CLOUD, self.getLocation().add(0, 0.3, 0), 3, 0.3, 0.1, 0.3, 0.01);
                    for (Player player : near(self, 6)) {
                        Location at = player.getLocation();
                        double dx = at.getX() - self.getLocation().getX();
                        double dz = at.getZ() - self.getLocation().getZ();
                        double reach = 0.7 + self.getWidth() / 2;
                        if (dx * dx + dz * dz <= reach * reach && Math.abs(at.getY() - self.getLocation().getY()) < 2
                                && hit.add(player.getUniqueId()) && hurt(player, 1.2, "was run down by")) {
                            player.setVelocity(heading.clone().multiply(0.9).setY(0.45));
                        }
                    }
                    double run = self.getLocation().toVector().subtract(from.toVector()).setY(0).length();
                    return t < 38 && run < 14;
                }
            };
        }

        private Cast volley(Player target) {
            UUID aimed = target.getUniqueId();
            return new Cast(MobAbility.VOLLEY) {
                final List<Vector> at = new ArrayList<>();
                final List<Vector> step = new ArrayList<>();
                final Set<Integer> gone = new HashSet<>();

                @Override boolean step(LivingEntity self) {
                    Location eye = self.getEyeLocation();
                    if (t < 14) {
                        hold(self);
                        Player player = Bukkit.getPlayer(aimed);
                        if (player != null && player.getWorld().equals(self.getWorld())) {
                            face(self, player.getLocation().toVector().subtract(self.getLocation().toVector()));
                        }
                        if (t == 0) sound(self, Sound.ITEM_CROSSBOW_LOADING_START, 1.5f, 0.6f);
                        dust(eye, WARN, 1.6f, 4, 0.5);
                        return true;
                    }
                    if (t == 14) {
                        Player player = Bukkit.getPlayer(aimed);
                        Vector way = player != null && player.getWorld().equals(self.getWorld())
                                ? player.getLocation().add(0, 1, 0).toVector().subtract(eye.toVector())
                                : self.getLocation().getDirection();
                        if (way.lengthSquared() < 0.01) way = new Vector(1, 0, 0);
                        way.normalize();
                        for (int i = -2; i <= 2; i++) {
                            at.add(eye.toVector());
                            step.add(way.clone().rotateAroundY(Math.toRadians(i * 13)).multiply(0.8));
                        }
                        sound(self, Sound.ITEM_CROSSBOW_SHOOT, 1.5f, 0.7f);
                    }
                    World world = self.getWorld();
                    List<Player> players = near(self, 48);
                    for (int i = 0; i < at.size(); i++) {
                        if (gone.contains(i)) continue;
                        Vector from = at.get(i);
                        Vector to = from.clone().add(step.get(i));
                        if (world.getBlockAt(to.getBlockX(), to.getBlockY(), to.getBlockZ()).getType().isSolid()) {
                            gone.add(i);
                            continue;
                        }
                        for (Player player : players) {
                            BoundingBox box = player.getBoundingBox().expand(0.2);
                            if (box.contains(to) || box.rayTrace(from, step.get(i).clone().normalize(), 0.8) != null) {
                                hurt(player, 0.5, "was struck by a bolt from");
                                gone.add(i);
                                break;
                            }
                        }
                        at.set(i, to);
                        world.spawnParticle(Particle.DUST, to.getX(), to.getY(), to.getZ(), 4, 0.08, 0.08, 0.08, 0,
                                new Particle.DustOptions(DANGER, 1.5f), true);
                        world.spawnParticle(Particle.CRIT, to.getX(), to.getY(), to.getZ(), 1, 0, 0, 0, 0, null, true);
                    }
                    return t < 46 && gone.size() < at.size();
                }
            };
        }

        private Cast hook(Player target) {
            return new Cast(MobAbility.HOOK) {
                final Set<UUID> hit = new HashSet<>();
                final Location aim = target.getLocation().add(0, 1, 0);
                Vector from;
                Vector way;

                @Override boolean step(LivingEntity self) {
                    if (from == null) {
                        from = self.getLocation().add(0, self.getHeight() * 0.7, 0).toVector();
                        way = aim.toVector().subtract(from);
                        if (way.lengthSquared() < 0.01) way = new Vector(1, 0, 0);
                        way.normalize();
                    }
                    World world = self.getWorld();
                    if (t < 18) {
                        hold(self);
                        face(self, way);
                        if (t == 0) sound(self, Sound.BLOCK_CHAIN_PLACE, 1.6f, 0.6f);
                        if (t % 3 == 0) {
                            line(from.toLocation(world), from.clone().add(way.clone().multiply(16)).toLocation(world),
                                    t < 12 ? WARN : DANGER, 0.9f, 0.7);
                        }
                        return true;
                    }
                    hold(self);
                    double length = Math.min(16, (t - 17) * 1.6);
                    double previous = Math.max(0, length - 1.6);
                    Vector a = from.clone().add(way.clone().multiply(previous));
                    Vector b = from.clone().add(way.clone().multiply(length));
                    var link = Material.IRON_CHAIN.createBlockData();
                    for (double d = 0; d <= length; d += 0.5) {
                        Vector p = from.clone().add(way.clone().multiply(d));
                        world.spawnParticle(Particle.BLOCK, p.getX(), p.getY(), p.getZ(), 1, 0, 0, 0, 0, link, true);
                    }
                    for (Player player : near(self, 24)) {
                        Vector body = player.getLocation().add(0, 0.9, 0).toVector();
                        if (AbilityMath.fromSegment(body.getX(), body.getY(), body.getZ(), a.getX(), a.getY(), a.getZ(),
                                b.getX(), b.getY(), b.getZ()) <= 0.95
                                && hit.add(player.getUniqueId()) && hurt(player, 0.6, "was hooked by")) {
                            Vector pull = self.getLocation().toVector().subtract(player.getLocation().toVector());
                            pull.setY(0);
                            if (pull.lengthSquared() > 0.01) pull.normalize().multiply(1.25);
                            player.setVelocity(pull.setY(0.35));
                            world.playSound(player.getLocation(), Sound.BLOCK_CHAIN_BREAK, 1.4f, 0.7f);
                        }
                    }
                    return length < 16;
                }
            };
        }

        private Cast summon() {
            return new Cast(MobAbility.SUMMON) {
                @Override boolean step(LivingEntity self) {
                    hold(self);
                    if (t == 0) sound(self, Sound.ENTITY_EVOKER_PREPARE_SUMMON, 1.3f, 0.9f);
                    if (t % 3 == 0) ring(self.getLocation().add(0, 0.2, 0), 1.8, Color.fromRGB(150, 80, 220), 1.3f, 20);
                    if (t < 24) return true;
                    CustomMob thrall = thrall(mob);
                    for (int side = -1; side <= 1 && helpers.size() < 4; side += 2) {
                        Location beside = self.getLocation().add(side * 1.5, 0, 0);
                        if (!beside.getBlock().isPassable()) beside = self.getLocation();
                        LivingEntity helper = spawner.spawn(thrall, beside);
                        if (helper == null) continue;
                        helpers.add(helper.getUniqueId());
                        owner.helper(id, helper, thrall.damage());
                        beside.getWorld().spawnParticle(Particle.LARGE_SMOKE, beside.clone().add(0, 0.5, 0), 12, 0.3, 0.5, 0.3, 0.02);
                    }
                    return false;
                }
            };
        }

        private Cast mend() {
            return new Cast(MobAbility.MEND) {
                @Override boolean step(LivingEntity self) {
                    hold(self);
                    AttributeInstance health = self.getAttribute(Attribute.MAX_HEALTH);
                    double max = health == null ? self.getHealth() : health.getValue();
                    if (t == 0) {
                        hurtTaken = 0;
                        sound(self, Sound.BLOCK_BEACON_ACTIVATE, 1.4f, 1.4f);
                    }
                    if (t % 2 == 0) {
                        self.getWorld().spawnParticle(Particle.HAPPY_VILLAGER, self.getLocation().add(0, self.getHeight() * 0.6, 0),
                                6, 0.5, 0.6, 0.5, 0.01);
                    }
                    if (hurtTaken >= max * 0.05) {
                        sound(self, Sound.BLOCK_BEACON_DEACTIVATE, 1.6f, 0.8f);
                        return false;
                    }
                    if (t < 40) return true;
                    self.setHealth(Math.min(max, self.getHealth() + max * 0.2));
                    self.getWorld().spawnParticle(Particle.HEART, self.getLocation().add(0, self.getHeight() + 0.3, 0), 8, 0.4, 0.2, 0.4);
                    return false;
                }
            };
        }

        private Cast shield() {
            return new Cast(MobAbility.SHIELD) {
                @Override boolean step(LivingEntity self) {
                    shieldUntil = now + 100;
                    shielded = true;
                    self.setGlowing(true);
                    sound(self, Sound.ITEM_ARMOR_EQUIP_NETHERITE, 1.6f, 0.6f);
                    return false;
                }
            };
        }

        private Cast blink(Player target) {
            Vector facing = target.getLocation().getDirection().setY(0);
            if (facing.lengthSquared() < 0.01) facing = new Vector(1, 0, 0);
            facing.normalize();
            Location spot = target.getLocation().clone().subtract(facing.clone().multiply(2.2));
            if (!spot.getBlock().isPassable() || !spot.clone().add(0, 1, 0).getBlock().isPassable()) {
                spot = target.getLocation().clone();
            }
            Location mark = spot.setDirection(facing);
            return new Cast(MobAbility.BLINK) {
                @Override boolean step(LivingEntity self) {
                    if (!mark.getWorld().equals(self.getWorld())) return false;
                    hold(self);
                    if (t == 0) sound(self, Sound.ENTITY_ENDERMAN_TELEPORT, 1.0f, 0.5f);
                    if (t % 2 == 0) {
                        ring(mark.clone().add(0, 0.15, 0), 2.2, t < 10 ? WARN : DANGER, 1.2f, 22);
                        mark.getWorld().spawnParticle(Particle.PORTAL, mark.clone().add(0, 1, 0), 14, 0.3, 0.7, 0.3, 0.1);
                    }
                    if (t < 18) return true;
                    self.teleport(mark);
                    self.swingMainHand();
                    mark.getWorld().playSound(mark, Sound.ENTITY_ENDERMAN_TELEPORT, 1.2f, 1.2f);
                    mark.getWorld().spawnParticle(Particle.SWEEP_ATTACK, mark.clone().add(0, 1, 0), 6, 1, 0.4, 1);
                    for (Player player : near(self, 8)) {
                        Location at = player.getLocation();
                        if (Math.hypot(at.getX() - mark.getX(), at.getZ() - mark.getZ()) <= 2.2
                                && Math.abs(at.getY() - mark.getY()) < 2) {
                            hurt(player, 0.8, "was ambushed by");
                        }
                    }
                    return false;
                }
            };
        }
    }

    // ── Helpers ──────────────────────────────────────────────────────

    /** The weaker copy a mob calls in: no abilities, no model, no chain. */
    private static CustomMob thrall(CustomMob of) {
        String name = "&7" + of.name().replaceAll("&[0-9a-fk-orA-FK-OR]", "") + "'s thrall";
        return new CustomMob(of.id(), name, of.creature(), Math.max(10, of.health() * 0.15), of.damage() * 0.5,
                of.speed(), Math.max(0.3, of.size() * 0.7), 0, false, of.equipment(), "",
                Set.of(), 0, new CustomMob.ChainGrab(false, "PULL", 12, 0, 30));
    }

    private static void hold(LivingEntity self) {
        if (!(self instanceof Mob mob)) return;
        mob.setAware(false);
        Vector velocity = mob.getVelocity();
        mob.setVelocity(new Vector(0, velocity.getY(), 0));
    }

    private static void face(LivingEntity self, Vector way) {
        if (way.lengthSquared() < 0.01) return;
        Location look = self.getLocation().setDirection(way);
        self.setRotation(look.getYaw(), look.getPitch());
    }

    private static void sound(LivingEntity self, Sound sound, float volume, float pitch) {
        self.getWorld().playSound(self.getLocation(), sound, volume, pitch);
    }

    private static void dust(Location at, Color color, float size, int count, double spread) {
        at.getWorld().spawnParticle(Particle.DUST, at.getX(), at.getY(), at.getZ(), count, spread, spread, spread, 0,
                new Particle.DustOptions(color, size), true);
    }

    private static void ring(Location centre, double radius, Color color, float size, int points) {
        int count = Math.max(8, Math.min(140, points));
        for (int i = 0; i < count; i++) {
            double angle = Math.PI * 2 * i / count;
            dust(centre.clone().add(Math.cos(angle) * radius, 0, Math.sin(angle) * radius), color, size, 1, 0);
        }
    }

    private static void line(Location from, Location to, Color color, float size, double spacing) {
        Vector way = to.toVector().subtract(from.toVector());
        double length = way.length();
        if (length < 0.01) return;
        way.multiply(1 / length);
        for (double d = 0; d <= length; d += spacing) {
            dust(from.clone().add(way.clone().multiply(d)), color, size, 1, 0);
        }
    }
}
