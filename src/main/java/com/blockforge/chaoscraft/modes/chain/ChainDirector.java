package com.blockforge.chaoscraft.modes.chain;

import com.blockforge.chaoscraft.ChaosCraftPlugin;
import com.blockforge.chaoscraft.api.attack.AbstractAttack;
import com.blockforge.chaoscraft.api.attack.AttackRegistry;
import com.blockforge.chaoscraft.api.difficulty.Difficulty;
import com.blockforge.chaoscraft.api.difficulty.Knob;
import com.blockforge.chaoscraft.api.dodge.RigAttack;
import com.blockforge.chaoscraft.api.dodge.RigHost;
import com.blockforge.chaoscraft.api.rig.DodgeSpec;
import com.blockforge.chaoscraft.modes.chain.attacks.dodge.DodgeCatalog;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.title.Title;
import org.bukkit.*;
import org.bukkit.entity.Player;
import org.bukkit.util.Vector;

import java.time.Duration;
import java.util.*;
import java.util.function.Predicate;

/**
 * Decides which dodge attack comes next, for whom and from where. It never just drops things on
 * people: each player has one main threat at a time with room to breathe after it, the round builds
 * up, attacks that ask for opposite things are kept apart, and groups share big set pieces. Spears
 * are sometimes thrown in on top of a jumping or sneaking threat.
 */
public final class ChainDirector implements RigHost {

    /** Players this close to the chosen one share its attack. */
    private static final double SHARE = 12;
    /** Attacks closer than this must not ask for opposite things. */
    private static final double CLASH = 24;

    private final ChaosCraftPlugin plugin;
    private final ChainMode mode;
    private final ChainConfig config;
    private final AttackRegistry registry;
    private final ChainScheduler scheduler;
    private final ShackleSystem shackles;
    private final Random random = new Random();

    private final Map<UUID, State> states = new HashMap<>();
    private final List<Running> running = new ArrayList<>();
    private final Map<String, Integer> cooldownUntil = new HashMap<>();
    private final Map<String, Integer> knownBlocks = new HashMap<>();
    /** Threats that have already had their chance of an extra attack on top. */
    private final Set<RigAttack> offered = new HashSet<>();
    private Plan plan;
    private boolean active;
    private int tick;
    private int roundTicks = 1;
    private int nextArena;
    private int nextShrine;
    private int nextBoss;

    private static final class State {
        int freeAt;
        Location last;
        final Vector velocity = new Vector();
        String lastAttack = "";
    }

    private enum Role {
        THREAT, OVERLAY, ARENA, BOSS, SHRINE, ORRERY;

        /** Does it keep the people in it too busy for anything else? */
        boolean occupies() {
            return this == THREAT || this == ARENA || this == BOSS;
        }
    }

    private record Running(RigAttack attack, Role role, int startedAt) {}

    private record Plan(UUID target, RigAttack template, float heading, int at) {}

    public ChainDirector(ChaosCraftPlugin plugin, ChainMode mode, ChainConfig config, AttackRegistry registry,
                         ChainScheduler scheduler, ShackleSystem shackles) {
        this.plugin = plugin;
        this.mode = mode;
        this.config = config;
        this.registry = registry;
        this.scheduler = scheduler;
        this.shackles = shackles;
    }

    public void start() {
        stop();
        active = true;
        tick = 0;
        roundTicks = Math.max(200, config.getDurationSeconds() * 20);
        nextArena = arenaInterval();
        nextShrine = 200;
        // The first boss comes early enough that a short round still sees one
        nextBoss = config.getWarmupTicks() + bossInterval() / 3;
    }

    public void stop() {
        active = false;
        plan = null;
        states.clear();
        running.clear();
        offered.clear();
        cooldownUntil.clear();
    }

    // ---- Every tick ----

    public void tick() {
        if (!active) return;
        tick++;
        World world = mode.getChainWorld();
        if (world == null) return;
        track(world);
        finish();
        if (!config.isDirectorEnabled() || tick < config.getWarmupTicks()) return;

        if (plan != null && tick >= plan.at()) carryOut(plan);
        if (tick % 5 != 0) return;

        List<Player> players = world.getPlayers().stream().filter(this::canTarget).toList();
        if (players.isEmpty()) return;
        orrery(world);
        shrine(players);
        overlay();
        boolean bossDue = config.isBossesEnabled() && knob(Knob.MIX_MODELS) > 0
                && tick >= nextBoss && find(Role.BOSS) == null && find(Role.ARENA) == null;
        boolean arenaDue = config.isArenaEventsEnabled() && knob(Knob.MIX_ENVIRONMENT) > 0
                && tick >= nextArena && find(Role.ARENA) == null && find(Role.BOSS) == null;
        // While a boss or a big arena event is waiting its turn, no new personal threats are started
        if (bossDue) {
            boss(players);
        } else if (arenaDue) {
            arena(players);
        } else if (plan == null) {
            threat(players);
        }
    }

    private void track(World world) {
        for (Player player : world.getPlayers()) {
            State state = state(player);
            Location now = player.getLocation();
            if (state.last != null && state.last.getWorld() == now.getWorld()
                    && state.last.distanceSquared(now) < 4) {
                Vector step = now.toVector().subtract(state.last.toVector()).setY(0);
                state.velocity.multiply(0.8).add(step.multiply(0.2));
            } else {
                state.velocity.zero();
            }
            state.last = now;
        }
    }

    private void finish() {
        Iterator<Running> it = running.iterator();
        while (it.hasNext()) {
            Running run = it.next();
            if (run.attack().isActive()) continue;
            it.remove();
            offered.remove(run.attack());
            if (run.role().occupies()) {
                for (UUID id : run.attack().involved()) {
                    states.computeIfAbsent(id, key -> new State()).freeAt = tick + breathingGap();
                }
            }
            if (run.role() == Role.ARENA) nextArena = tick + arenaInterval();
            if (run.role() == Role.BOSS) nextBoss = tick + bossInterval();
            if (run.role() == Role.SHRINE) nextShrine = tick + 400;
        }
    }

    private int breathingGap() {
        float pace = ramping() ? 1.3f - 0.6f * intensity() : 1f;
        int gap = Difficulty.interval("chain", config.getGapTicks());
        return Math.round(gap * pace * (0.8f + 0.4f * random.nextFloat()));
    }

    // ---- The mode's settings with the chosen difficulty on top ----

    private static double knob(Knob knob) {
        return Difficulty.of("chain").get(knob);
    }

    private boolean ramping() {
        return config.isRampEnabled() && Difficulty.of("chain").on(Knob.RAMP);
    }

    private int arenaInterval() {
        double share = knob(Knob.MIX_ENVIRONMENT);
        int ticks = Difficulty.interval("chain", config.getArenaIntervalTicks());
        return share <= 0 ? ticks : (int) Math.max(1, Math.round(ticks / share));
    }

    private int bossInterval() {
        double share = knob(Knob.MIX_MODELS);
        int ticks = Difficulty.interval("chain", config.getBossIntervalTicks());
        return share <= 0 ? ticks : (int) Math.max(1, Math.round(ticks / share));
    }

    // ---- Layers ----

    private void orrery(World world) {
        if (!config.isSkyOrreryEnabled() || find(Role.ORRERY) != null) return;
        RigAttack template = rig("sky_orrery");
        if (template == null || !template.getConfig().isEnabled() || mode.getArenaCenter() == null) return;
        Location center = mode.getArenaCenter().clone();
        if (center.getWorld() != world) return;
        launch(template, center, null, List.of(), 0, Role.ORRERY);
    }

    private void shrine(List<Player> players) {
        if (!config.isKeyShrinesEnabled() || tick < nextShrine || find(Role.SHRINE) != null) return;
        List<Player> chained = players.stream().filter(p -> shackles.count(p) > 0).toList();
        if (chained.isEmpty()) return;
        RigAttack template = rig("key_shrine");
        if (template == null || !template.getConfig().isEnabled()) return;
        Player who = chained.get(random.nextInt(chained.size()));
        double angle = random.nextDouble() * Math.PI * 2;
        double distance = 8 + random.nextDouble() * 4;
        Location spot = who.getLocation().add(Math.sin(angle) * distance, 0, Math.cos(angle) * distance);
        launch(template, spot, null, players, 0, Role.SHRINE);
        who.sendActionBar(Component.text("A key shrine appeared nearby", NamedTextColor.GOLD));
    }

    /** Now and then, something more on top of a threat that leaves your feet free to deal with it. */
    private void overlay() {
        if (knob(Knob.MIX_DISPLAY) <= 0 || find(Role.OVERLAY) != null) return;
        for (Running run : running) {
            if (run.role() != Role.THREAT || tick - run.startedAt() < 40 || !leavesRoom(run.attack().spec())) continue;
            if (!offered.add(run.attack())) continue;
            if (random.nextDouble() >= config.getOverlayChance() * knob(Knob.AT_ONCE)) continue;
            Player target = run.attack().involved().stream().map(Bukkit::getPlayer)
                    .filter(p -> p != null && canTarget(p)).findFirst().orElse(null);
            if (target == null) continue;
            RigAttack template = pick(spec -> DodgeCatalog.OVERLAYS.contains(spec.id())
                    && !spec.id().equals(run.attack().getId()) && spec.tier() <= allowedTier(), "");
            if (template == null) return;
            float heading = RigAttack.lookHeading(target) + (random.nextFloat() - 0.5f) * 1.2f;
            launch(template, target.getLocation(), target, List.of(target), heading, Role.OVERLAY);
            return;
        }
    }

    /** Can something be thrown in on top? Not when it asks you to stand in one place or behind one thing. */
    private static boolean leavesRoom(DodgeSpec spec) {
        return !spec.harmless() && !spec.moves().contains(DodgeSpec.Move.REPOSITION)
                && !spec.moves().contains(DodgeSpec.Move.COVER)
                && !spec.moves().contains(DodgeSpec.Move.STAND_STILL);
    }

    private void arena(List<Player> players) {
        Player center = crowdCenter(players);
        List<Player> group = near(players, center, CLASH);
        // Wait until everyone who would be caught in it has finished their own threat
        if (group.stream().anyMatch(this::isBusy)) return;
        RigAttack template = pick(spec -> spec.kind() == DodgeSpec.Kind.ARENA && !spec.harmless(), "");
        if (template == null) {
            nextArena = tick + arenaInterval();
            return;
        }
        launch(template, center.getLocation(), center, group, Float.NaN, Role.ARENA);
    }

    private void boss(List<Player> players) {
        Player center = crowdCenter(players);
        List<Player> group = near(players, center, CLASH);
        if (group.stream().anyMatch(this::isBusy)) return;
        // Only a boss that ModelEngine can actually show
        RigAttack template = pick(spec -> spec.kind() == DodgeSpec.Kind.MODEL && spec.tier() <= allowedTier(), "");
        if (template == null || !template.ready()) {
            // Early in the round, or nothing to show: look again shortly
            nextBoss = tick + 200;
            return;
        }
        launch(template, center.getLocation(), center, group, Float.NaN, Role.BOSS);
    }

    private void threat(List<Player> players) {
        if (knob(Knob.MIX_DISPLAY) <= 0) return;
        int wanted = Math.max(1, (int) Math.ceil(players.size() * config.getThreatsPerPlayer() * knob(Knob.AT_ONCE)));
        long threats = running.stream().filter(r -> r.role() == Role.THREAT).count();
        if (threats >= wanted) return;

        // Whoever has been waiting longest goes next
        Player target = players.stream()
                .filter(p -> !isBusy(p) && state(p).freeAt <= tick)
                .min(Comparator.comparingInt((Player p) -> state(p).freeAt))
                .orElse(null);
        if (target == null) return;

        RigAttack template = pick(spec -> spec.kind() == DodgeSpec.Kind.BLOCK && spec.tier() <= allowedTier()
                && !clashes(spec, target), state(target).lastAttack);
        if (template == null) return;

        // Comes from roughly where they are looking, so it can be seen coming
        float entry = template.spec().script().get().entry();
        float heading = RigAttack.lookHeading(target) - entry + (random.nextFloat() - 0.5f) * 1.2f;
        int announce = find(Role.ORRERY) == null ? 0 : config.getAnnounceTicks();
        if (announce <= 0) {
            carryOut(new Plan(target.getUniqueId(), template, heading, tick));
        } else {
            plan = new Plan(target.getUniqueId(), template, heading, tick + announce);
        }
    }

    private void carryOut(Plan next) {
        plan = null;
        Player target = Bukkit.getPlayer(next.target());
        if (target == null || !canTarget(target) || isBusy(target)) return;

        List<Player> group = near(target.getWorld().getPlayers().stream()
                .filter(p -> canTarget(p) && (p.equals(target) || !isBusy(p))).toList(), target, SHARE);
        launch(next.template(), ahead(target, next.template()), target, group, next.heading(), Role.THREAT);
        state(target).lastAttack = next.template().getId();
    }

    /** Where a running player will be by the time the warning ends. */
    private Location ahead(Player target, RigAttack template) {
        Location at = target.getLocation();
        if (!config.isLeadTargets()) return at;
        double warning = tune("warning-ticks", template.getConfig().getOption("warning-ticks"));
        Vector lead = state(target).velocity.clone().multiply(warning * 0.5);
        if (lead.lengthSquared() > 4) lead.normalize().multiply(2);
        return at.add(lead);
    }

    private void launch(RigAttack template, Location at, Player target, List<Player> group, float heading,
                        Role role) {
        RigAttack attack = (RigAttack) template.newInstance();
        attack.getConfig().copyFrom(template.getConfig());
        attack.aim(group, heading);
        try {
            attack.spawn(at, target);
        } catch (RuntimeException e) {
            plugin.getLogger().log(java.util.logging.Level.SEVERE, "Attack failed to spawn: " + template.getId(), e);
            attack.cleanup();
            return;
        }
        scheduler.add(attack);
        running.add(new Running(attack, role, tick));
        knownBlocks.put(attack.getId(), attack.blockCount());
        cooldownUntil.put(attack.getId(), tick + attack.getConfig().getCooldownTicks());

        if (role.occupies() || role == Role.OVERLAY) {
            for (UUID id : attack.involved()) {
                Player player = Bukkit.getPlayer(id);
                if (player != null) announce(player, attack.spec());
            }
        }
    }

    private void announce(Player player, DodgeSpec spec) {
        player.playSound(player.getLocation(), Sound.BLOCK_BELL_RESONATE, 0.7f, 1.4f);
        Component name = Component.text(spec.name(), NamedTextColor.GOLD);
        if (coaching()) {
            player.showTitle(Title.title(name, Component.text(spec.howTo(), NamedTextColor.GRAY),
                    Title.Times.times(Duration.ofMillis(100), Duration.ofSeconds(2), Duration.ofMillis(300))));
        } else {
            player.sendActionBar(name);
        }
    }

    // ---- Choosing ----

    private RigAttack pick(Predicate<DodgeSpec> wanted, String justHad) {
        int budget = (int) (knob(Knob.BLOCK_LIMIT) * Math.min(config.getMaxBlocks(),
                700 + 350 * Math.max(1, states.size())));
        int used = running.stream().mapToInt(r -> r.attack().blockCount()).sum();

        List<RigAttack> options = new ArrayList<>();
        List<Double> weights = new ArrayList<>();
        double total = 0;
        for (AbstractAttack attack : registry.getAll()) {
            if (!(attack instanceof RigAttack rig) || !wanted.test(rig.spec())) continue;
            if (!rig.getConfig().isEnabled() || rig.getConfig().getChance() <= 0) continue;
            if (cooldownUntil.getOrDefault(rig.getId(), 0) > tick) continue;
            if (used + knownBlocks.getOrDefault(rig.getId(), 250) > budget && used > 0) continue;
            double weight = rig.getConfig().getChance() * (rig.getId().equals(justHad) ? 0.2 : 1);
            options.add(rig);
            weights.add(weight);
            total += weight;
        }
        double roll = random.nextDouble() * total;
        for (int i = 0; i < options.size(); i++) {
            roll -= weights.get(i);
            if (roll <= 0) return options.get(i);
        }
        return null;
    }

    private int allowedTier() {
        int max = Math.min(config.getMaxTier(), (int) knob(Knob.MAX_TIER));
        if (!ramping()) return max;
        float now = intensity();
        return Math.min(max, now >= 0.25f ? 3 : 2);
    }

    private boolean clashes(DodgeSpec spec, Player target) {
        Location here = target.getLocation();
        for (Running run : running) {
            if (!run.role().occupies()) continue;
            Location there = run.attack().origin();
            if (there == null || there.getWorld() != here.getWorld() || there.distanceSquared(here) > CLASH * CLASH) {
                continue;
            }
            if (opposed(spec, run.attack().spec()) || opposed(run.attack().spec(), spec)) return true;
        }
        return false;
    }

    private static boolean opposed(DodgeSpec a, DodgeSpec b) {
        return a.moves().contains(DodgeSpec.Move.JUMP) && b.moves().contains(DodgeSpec.Move.SNEAK)
                || a.moves().contains(DodgeSpec.Move.COVER) && b.moves().contains(DodgeSpec.Move.KEEP_MOVING)
                || a.moves().contains(DodgeSpec.Move.STAND_STILL) && b.moves().contains(DodgeSpec.Move.KEEP_MOVING);
    }

    // ---- Players ----

    private State state(Player player) {
        return states.computeIfAbsent(player.getUniqueId(), key -> new State());
    }

    private boolean canTarget(Player player) {
        return (player.getGameMode() == GameMode.SURVIVAL || player.getGameMode() == GameMode.ADVENTURE)
                && !player.isDead() && !player.isInvulnerable() && !player.isGliding() && !player.isFlying()
                && !mode.isExempt(player);
    }

    private boolean isBusy(Player player) {
        return running.stream().anyMatch(r -> r.role().occupies()
                && r.attack().involved().contains(player.getUniqueId()));
    }

    private static List<Player> near(List<Player> players, Player center, double range) {
        List<Player> result = new ArrayList<>();
        result.add(center);
        for (Player player : players) {
            if (!player.equals(center) && player.getWorld() == center.getWorld()
                    && player.getLocation().distanceSquared(center.getLocation()) <= range * range) {
                result.add(player);
            }
        }
        return result;
    }

    private Player crowdCenter(List<Player> players) {
        return players.stream()
                .max(Comparator.comparingInt((Player p) -> near(players, p, 16).size()))
                .orElseThrow();
    }

    private Running find(Role role) {
        for (Running run : running) {
            if (run.role() == role) return run;
        }
        return null;
    }

    private RigAttack rig(String id) {
        for (AbstractAttack attack : registry.getAll()) {
            if (attack instanceof RigAttack rig && rig.getId().equals(id)) return rig;
        }
        return null;
    }

    // ---- What attacks ask for ----

    @Override
    public double tune(String option, double value) {
        return switch (option) {
            case "warning-ticks" -> value * config.getWarningMultiplier() * knob(Knob.WARNING);
            case "speed" -> value * config.getSpeedMultiplier() * knob(Knob.SPEED);
            case "size" -> value * config.getSizeMultiplier() * knob(Knob.SIZE);
            default -> value;
        };
    }

    @Override
    public float intensity() {
        return active ? Math.min(1f, tick / (float) roundTicks) : 0.3f;
    }

    @Override
    public float nextThreat(Location from) {
        Location toward = null;
        if (plan != null) {
            Player target = Bukkit.getPlayer(plan.target());
            if (target != null) toward = target.getLocation();
        }
        if (toward == null) {
            Running arena = find(Role.ARENA);
            if (arena == null) arena = find(Role.BOSS);
            if (arena != null && tick - arena.startedAt() < 80) return arena.attack().approach();
            for (Running run : running) {
                if (run.role() == Role.THREAT && tick - run.startedAt() < 50) toward = run.attack().origin();
            }
        }
        if (toward == null || toward.getWorld() != from.getWorld()) return Float.NaN;
        return (float) Math.atan2(toward.getX() - from.getX(), toward.getZ() - from.getZ());
    }

    @Override
    public void hit(Player player, RigAttack attack) {
        DodgeSpec spec = attack.spec();
        player.getWorld().spawnParticle(Particle.DUST, player.getLocation().add(0, 1, 0), 14, 0.3, 0.5, 0.3, 0,
                new Particle.DustOptions(Color.fromRGB(200, 40, 30), 1.3f));
        if (ChainDamage.harmless(config)) {
            player.sendActionBar(Component.text("The " + spec.name() + " would have hit you", NamedTextColor.GOLD));
            return;
        }
        boolean percent = attack.getConfig().isPercentDamage();
        boolean landed = ChainDamage.hurt(plugin, config, player, percent,
                (percent ? attack.damagePercent() : attack.damageAmount()) * config.getDamageMultiplier(),
                "was caught by the " + spec.name());
        if (!landed || player.isDead()) return;
        player.sendActionBar(Component.text("Hit by the " + spec.name() + ". " + spec.howTo(), NamedTextColor.RED));
        shackles.add(player, ChainDamage.shackles(attack.shacklesPerHit(), random));
    }

    @Override
    public void release(Player player) {
        shackles.release(player);
    }

    @Override
    public boolean coaching() {
        return config.isCoaching() || Difficulty.of("chain").on(Knob.COACHING);
    }

    @Override
    public int updateTicks() {
        return Math.max(1, Math.min(4, Math.max(config.getUpdateTicks(), (int) knob(Knob.UPDATE_TICKS))));
    }

    @Override
    public double particleAmount() {
        return Math.max(0, Math.min(3, config.getParticleAmount() * knob(Knob.PARTICLES)));
    }
}
