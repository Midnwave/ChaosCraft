package com.blockforge.chaoscraft.api.dodge;

import com.blockforge.chaoscraft.ChaosCraftPlugin;
import com.blockforge.chaoscraft.api.attack.AbstractAttack;
import com.blockforge.chaoscraft.api.attack.AttackRegistry;
import com.blockforge.chaoscraft.api.difficulty.Difficulty;
import com.blockforge.chaoscraft.api.difficulty.Knob;
import com.blockforge.chaoscraft.api.dodge.mechanic.StatusMechanic;
import com.blockforge.chaoscraft.api.mode.AbstractMode;
import com.blockforge.chaoscraft.api.rig.Aura;
import com.blockforge.chaoscraft.api.rig.CleanseShrine;
import com.blockforge.chaoscraft.api.rig.DodgeSpec;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.*;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.util.Vector;

import java.util.*;
import java.util.function.Predicate;
import java.util.function.Supplier;

/**
 * Decides which dodge attack comes next, for whom and from where, and runs them. It never just drops
 * things on people: each player has one main threat at a time with room to breathe after it, the
 * round builds up, attacks that ask for opposite things are kept apart, and groups share big set
 * pieces and boss fights. Modes change what a hit does and add their own touches.
 */
public class DodgeDirector implements RigHost {

    /** Players this close to the chosen one share its attack. */
    private static final double SHARE = 12;
    /** Attacks closer than this must not ask for opposite things. */
    private static final double CLASH = 24;

    protected final ChaosCraftPlugin plugin;
    protected final AbstractMode mode;
    protected final AttackRegistry registry;
    protected final DirectorSettings settings;
    private final Supplier<World> world;
    protected final Random random = new Random();

    private final Map<UUID, State> states = new HashMap<>();
    private final List<Running> running = new ArrayList<>();
    /** Attacks a command or the panel started while no round was on. */
    private final List<RigAttack> loose = new ArrayList<>();
    private final Map<String, Integer> cooldownUntil = new HashMap<>();
    private final Map<String, Integer> knownBlocks = new HashMap<>();
    /** Threats that have already had their chance of an extra attack on top. */
    private final Set<RigAttack> offered = new HashSet<>();
    /** Attacks that are only still standing about, and have already let go of their players. */
    private final Set<RigAttack> settled = new HashSet<>();
    private Plan plan;
    private StatusMechanic mechanic;
    /** Who each running attack has touched, so the mechanic knows who got through it. */
    private final Map<RigAttack, Set<UUID>> struck = new HashMap<>();
    private boolean active;
    protected int tick;
    private int roundTicks = 1;
    private int nextArena;
    private int nextBoss;
    private Location arenaCenter;
    private int gapOverride = -1;

    private static final class State {
        int freeAt;
        Location last;
        final Vector velocity = new Vector();
        String lastAttack = "";
    }

    protected enum Role {
        THREAT, OVERLAY, ARENA, BOSS, EXTRA;

        /** Does it keep the people in it too busy for anything else? */
        boolean occupies() {
            return this == THREAT || this == ARENA || this == BOSS;
        }
    }

    private record Running(RigAttack attack, Role role, int startedAt) {}

    private record Plan(UUID target, RigAttack template, float heading, int at) {}

    public DodgeDirector(ChaosCraftPlugin plugin, AbstractMode mode, AttackRegistry registry,
                         DirectorSettings settings, Supplier<World> world) {
        this.plugin = plugin;
        this.mode = mode;
        this.registry = registry;
        this.settings = settings;
        this.world = world;
    }

    public final String modeName() {
        return mode.getName();
    }

    public World world() {
        return world.get();
    }

    public DirectorSettings settings() {
        return settings;
    }

    /** Ticks since the round started. */
    public int now() {
        return tick;
    }

    /** Whether attacks and their effects may be aimed at this player. */
    public boolean targetable(Player player) {
        return canTarget(player);
    }

    /** Gives the mode a status of its own, with the shrine that takes it off. */
    public void setMechanic(StatusMechanic mechanic, String path) {
        this.mechanic = mechanic;
        CleanseShrine.Look shrine = mechanic.shrineLook();
        if (shrine != null) {
            register(List.of(CleanseShrine.spec(shrine,
                    "Stand in it to shake off one stack of " + mechanic.name().toLowerCase(Locale.ROOT) + ".")), path);
        }
    }

    public StatusMechanic mechanic() {
        return mechanic;
    }

    // ---- Hooks for modes ----

    /** Adds a mode's attacks, with their settings files under the given folder. */
    public void register(List<DodgeSpec> specs, String path) {
        for (DodgeSpec spec : specs) registry.register(new RigAttack(plugin, spec, path, this));
    }

    /** Where set pieces that stay put are placed. */
    public Location arenaCenter() {
        return arenaCenter;
    }

    /** Length of a round, for building up over it. */
    protected int roundSeconds() {
        return settings.roundSeconds((int) mode.getModeConfig().getDefaultTimerSeconds());
    }

    /** Small attacks that may be thrown in on top of a threat. */
    protected Set<String> overlays() {
        return Set.of();
    }

    /** How much more (above 1) or less often this attack is picked for this player. */
    protected double weight(DodgeSpec spec, Player target) {
        // Harmless set pieces are placed on purpose, never picked
        return spec.harmless() ? 0 : 1;
    }

    /** A moment for the mode's own additions, every 5 ticks while attacks are being sent. */
    protected void extras(List<Player> players) {
    }

    /** An attack that ran has ended. */
    protected void finished(RigAttack attack) {
    }

    /** Something extra after a hit landed, beyond the damage. */
    protected void afterHit(Player player, RigAttack attack) {
    }

    // ---- Lifecycle ----

    public void start() {
        stop();
        settings.reload();
        active = true;
        tick = 0;
        gapOverride = -1;
        roundTicks = Math.max(200, roundSeconds() * 20);
        nextArena = arenaInterval();
        // The first boss comes early enough that a short round still sees one
        nextBoss = settings.warmupTicks() + bossInterval() / 3;
        World here = world();
        if (here != null) {
            arenaCenter = here.getPlayers().isEmpty() ? here.getSpawnLocation().clone()
                    : here.getPlayers().get(0).getLocation().clone();
        }
    }

    public void stop() {
        active = false;
        plan = null;
        states.clear();
        clear();
        offered.clear();
        settled.clear();
        cooldownUntil.clear();
        struck.clear();
        if (mechanic != null) mechanic.clear();
    }

    /** Ends every running attack. */
    public void clear() {
        for (Running run : new ArrayList<>(running)) run.attack().cleanup();
        running.clear();
        // Test runs started outside a round
        for (RigAttack attack : new ArrayList<>(loose)) attack.cleanup();
        loose.clear();
    }

    public boolean isActive() {
        return active;
    }

    public int activeCount() {
        return running.size();
    }

    public List<AbstractAttack> activeAttacks() {
        return running.stream().map(r -> (AbstractAttack) r.attack()).toList();
    }

    /** What every attack on its way right now is and does, a line each. */
    public List<String> describeRunning() {
        return running.stream().map(run -> run.attack().describe()).toList();
    }

    public void setGapTicks(int ticks) {
        gapOverride = Math.max(0, ticks);
    }

    /** All the dodge attacks this mode has. */
    public List<RigAttack> attacks() {
        List<RigAttack> all = new ArrayList<>();
        for (AbstractAttack attack : registry.getAll()) {
            if (attack instanceof RigAttack rig) all.add(rig);
        }
        return all;
    }

    // ---- Every tick ----

    public void tick() {
        if (!active) return;
        tick++;
        World here = world();
        if (here == null) return;
        advance();
        track(here);
        finish();
        if (!settings.enabled() || tick < settings.warmupTicks()) return;

        if (plan != null && tick >= plan.at()) carryOut(plan);
        if (tick % 5 != 0) return;

        List<Player> players = here.getPlayers().stream().filter(this::canTarget).toList();
        if (players.isEmpty()) return;
        extras(players);
        if (mechanic != null) mechanic.seek(players);
        overlay();
        boolean bossDue = settings.bosses() && knob(Knob.MIX_MODELS) > 0
                && tick >= nextBoss && find(Role.BOSS) == null && find(Role.ARENA) == null;
        boolean arenaDue = settings.arenaEvents() && knob(Knob.MIX_ENVIRONMENT) > 0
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

    private void advance() {
        for (Running run : running) {
            if (!run.attack().isActive()) continue;
            try {
                run.attack().tick();
            } catch (RuntimeException e) {
                // One broken attack must not take the whole round down with it
                plugin.getLogger().log(java.util.logging.Level.SEVERE, "Attack failed: " + run.attack().getId(), e);
                run.attack().cleanup();
            }
        }
    }

    private void track(World here) {
        for (Player player : here.getPlayers()) {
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
        List<RigAttack> ended = new ArrayList<>();
        while (it.hasNext()) {
            Running run = it.next();
            if (run.role().occupies() && !run.attack().engaged() && settled.add(run.attack())) {
                for (UUID id : run.attack().involved()) {
                    states.computeIfAbsent(id, key -> new State()).freeAt = tick + breathingGap();
                }
            }
            if (run.attack().isActive()) continue;
            it.remove();
            ended.add(run.attack());
            offered.remove(run.attack());
            settled.remove(run.attack());
            if (run.role() == Role.ARENA) nextArena = tick + arenaInterval();
            if (run.role() == Role.BOSS) nextBoss = tick + bossInterval();
        }
        for (RigAttack attack : ended) {
            report(attack);
            finished(attack);
        }
    }

    /** Tells the mechanic and the badges who got through an attack untouched, then forgets the attack. */
    private void report(RigAttack attack) {
        Set<UUID> touched = struck.remove(attack);
        if (mechanic != null) mechanic.ended(attack);
        if (attack.spec().harmless()) return;
        var badges = plugin.getBadgeService();
        for (UUID id : attack.involved()) {
            Player player = Bukkit.getPlayer(id);
            if (player == null || touched != null && touched.contains(id)) continue;
            if (mechanic != null) mechanic.survived(player);
            if (badges != null) badges.dodged(player);
        }
    }

    @Override
    public void slain(RigAttack boss, Set<UUID> fighters) {
        if (active && plugin.getBadgeService() != null) plugin.getBadgeService().creatureBeaten(fighters);
    }

    private int breathingGap() {
        float pace = ramping() ? 1.3f - 0.6f * intensity() : 1f;
        int gap = Difficulty.interval(modeName(), gapOverride >= 0 ? gapOverride : settings.gapTicks());
        return Math.round(gap * pace * (0.8f + 0.4f * random.nextFloat()));
    }

    // ---- The mode's settings with the chosen difficulty on top ----

    protected double knob(Knob knob) {
        return Difficulty.of(modeName()).get(knob);
    }

    private boolean ramping() {
        return settings.ramp() && Difficulty.of(modeName()).on(Knob.RAMP);
    }

    private int arenaInterval() {
        double share = knob(Knob.MIX_ENVIRONMENT);
        int ticks = Difficulty.interval(modeName(), settings.arenaIntervalTicks());
        return share <= 0 ? ticks : (int) Math.max(1, Math.round(ticks / share));
    }

    private int bossInterval() {
        double share = knob(Knob.MIX_MODELS);
        int ticks = Difficulty.interval(modeName(), settings.bossIntervalTicks());
        return share <= 0 ? ticks : (int) Math.max(1, Math.round(ticks / share));
    }

    // ---- Layers ----

    /** Now and then, something more on top of a threat that leaves your feet free to deal with it. */
    private void overlay() {
        if (find(Role.OVERLAY) != null) return;
        for (Running run : running) {
            if (run.role() != Role.THREAT || !busy(run) || tick - run.startedAt() < 40
                    || !leavesRoom(run.attack().spec())) {
                continue;
            }
            if (!offered.add(run.attack())) continue;
            if (random.nextDouble() >= settings.overlayChance() * knob(Knob.AT_ONCE)) continue;
            Player target = run.attack().involved().stream().map(Bukkit::getPlayer)
                    .filter(p -> p != null && canTarget(p)).findFirst().orElse(null);
            if (target == null) continue;
            Set<String> small = overlays();
            RigAttack template = pick(spec -> (small.isEmpty()
                    ? spec.kind() == DodgeSpec.Kind.BLOCK && spec.moves().contains(DodgeSpec.Move.AREA)
                    : small.contains(spec.id()))
                    && !spec.id().equals(run.attack().getId()) && spec.tier() <= allowedTier(), target, "");
            if (template == null) return;
            float heading = RigAttack.lookHeading(target) + (random.nextFloat() - 0.5f) * 1.2f;
            launch(template, target.getLocation(), target, List.of(target), heading, Role.OVERLAY);
            return;
        }
    }

    /** Moves that leave your feet free to deal with something else at the same time. */
    private static final Set<DodgeSpec.Move> FREE_FEET = EnumSet.of(DodgeSpec.Move.JUMP, DodgeSpec.Move.SNEAK,
            DodgeSpec.Move.KEEP_MOVING, DodgeSpec.Move.TEAM, DodgeSpec.Move.AREA);

    /** Can something be thrown in on top? Not when it asks you to be in a place, look a way or do a job. */
    private static boolean leavesRoom(DodgeSpec spec) {
        return !spec.harmless() && FREE_FEET.containsAll(spec.moves());
    }

    private void arena(List<Player> players) {
        Player center = crowdCenter(players);
        List<Player> group = near(players, center, CLASH);
        // Wait until everyone who would be caught in it has finished their own threat
        if (group.stream().anyMatch(this::isBusy)) return;
        RigAttack template = pick(spec -> spec.kind() == DodgeSpec.Kind.ARENA && !spec.harmless()
                && spec.tier() <= allowedTier(), center, "");
        if (template == null) {
            nextArena = tick + 100;
            return;
        }
        launch(template, center.getLocation(), center, group, Float.NaN, Role.ARENA);
    }

    private void boss(List<Player> players) {
        Player center = crowdCenter(players);
        List<Player> group = near(players, center, CLASH);
        if (group.stream().anyMatch(this::isBusy)) return;
        // Only a boss that ModelEngine can actually show
        RigAttack template = pick(spec -> spec.kind() == DodgeSpec.Kind.MODEL && spec.tier() <= allowedTier(),
                center, "");
        if (template == null || !template.ready()) {
            // Early in the round, or nothing to show: look again shortly
            nextBoss = tick + 200;
            return;
        }
        launch(template, center.getLocation(), center, group, Float.NaN, Role.BOSS);
    }

    private void threat(List<Player> players) {
        int wanted = Math.max(1, (int) Math.ceil(players.size() * settings.threatsPerPlayer() * knob(Knob.AT_ONCE)));
        long threats = running.stream().filter(r -> r.role() == Role.THREAT && busy(r)).count();
        if (threats >= wanted) return;

        // Whoever has been waiting longest goes next
        Player target = players.stream()
                .filter(p -> !isBusy(p) && state(p).freeAt <= tick)
                .min(Comparator.comparingInt((Player p) -> state(p).freeAt))
                .orElse(null);
        if (target == null) return;

        RigAttack template = pick(spec -> spec.kind() == DodgeSpec.Kind.BLOCK && spec.tier() <= allowedTier()
                && !clashes(spec, target), target, state(target).lastAttack);
        if (template == null) return;

        // Comes from roughly where they are looking, so it can be seen coming
        float entry = template.spec().script().get().entry();
        float heading = RigAttack.lookHeading(target) - entry + (random.nextFloat() - 0.5f) * 1.2f;
        int announce = announceTicks();
        if (announce <= 0) {
            carryOut(new Plan(target.getUniqueId(), template, heading, tick));
        } else {
            plan = new Plan(target.getUniqueId(), template, heading, tick + announce);
        }
    }

    /** How long a coming threat is pointed out before it starts; 0 to start at once. */
    protected int announceTicks() {
        return 0;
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
        if (!settings.leadTargets()) return at;
        double warning = tune("warning-ticks", template.getConfig().getOption("warning-ticks"));
        Vector lead = state(target).velocity.clone().multiply(warning * 0.5);
        if (lead.lengthSquared() > 4) lead.normalize().multiply(2);
        return at.add(lead);
    }

    private RigAttack launch(RigAttack template, Location at, Player target, List<Player> group, float heading,
                             Role role) {
        RigAttack attack = instance(template);
        attack.aim(group, heading);
        try {
            attack.spawn(at, target);
        } catch (RuntimeException e) {
            plugin.getLogger().log(java.util.logging.Level.SEVERE, "Attack failed to spawn: " + template.getId(), e);
            attack.cleanup();
            return null;
        }
        if (role.occupies() && !attack.simple()) clearTheWay(attack);
        plugin.debug("[Attack] " + attack.describe());
        running.add(new Running(attack, role, tick));
        knownBlocks.put(attack.getId(), attack.blockCount());
        cooldownUntil.put(attack.getId(), tick + attack.getConfig().getCooldownTicks());

        if (role != Role.EXTRA) {
            for (UUID id : attack.involved()) {
                Player player = Bukkit.getPlayer(id);
                if (player != null) announce(player, attack.spec());
            }
        }
        return attack;
    }

    /** Whatever is still standing about its players goes, so it cannot be in the only safe spot. */
    private void clearTheWay(RigAttack attack) {
        for (Running run : running) {
            if (run.attack().simple() && !Collections.disjoint(run.attack().involved(), attack.involved())) {
                run.attack().leave();
            }
        }
    }

    private static RigAttack instance(RigAttack template) {
        RigAttack attack = (RigAttack) template.newInstance();
        attack.getConfig().copyFrom(template.getConfig());
        return attack;
    }

    /** Starts an attack by id as one of the mode's own moves, on a player or at a spot. */
    public RigAttack special(String id, Player target, Location at) {
        RigAttack template = rig(id);
        if (template == null || !template.getConfig().isEnabled() || !template.ready()) return null;
        Location here = at != null ? at : target.getLocation();
        List<Player> group = target == null ? here.getWorld().getPlayers()
                : near(here.getWorld().getPlayers().stream().filter(this::canTarget).toList(), target, SHARE);
        return launch(template, here, target, group, Float.NaN, Role.EXTRA);
    }

    /** One of the mode's boss moves (tier 4), picked at random and aimed at a player who is free. */
    public RigAttack specialRandom(Player target, Location at) {
        if (!active || !canTarget(target) || isBusy(target)) return null;
        RigAttack template = pick(spec -> spec.tier() == 4 && !spec.harmless(), target, state(target).lastAttack);
        if (template == null) return null;
        List<Player> group = near(target.getWorld().getPlayers().stream()
                .filter(p -> canTarget(p) && (p.equals(target) || !isBusy(p))).toList(), target, SHARE);
        state(target).lastAttack = template.getId();
        return launch(template, at != null ? at : ahead(target, template), target, group,
                RigAttack.lookHeading(target) - template.spec().script().get().entry(), Role.THREAT);
    }

    /** A test run of one attack at a player, for commands and the panel. Works outside a round too. */
    public void force(RigAttack template, Player player) {
        RigAttack attack = instance(template);
        // Anyone standing close joins in, so two-player attacks can be tried
        attack.aim(player.getWorld().getPlayers().stream()
                .filter(p -> p.getLocation().distanceSquared(player.getLocation()) <= 144)
                .toList(), Float.NaN);
        attack.spawn(player.getLocation(), player);
        if (active) {
            running.add(new Running(attack, Role.EXTRA, tick));
            return;
        }
        loose.add(attack);
        new BukkitRunnable() {
            @Override
            public void run() {
                if (!attack.isActive()) {
                    loose.remove(attack);
                    cancel();
                    return;
                }
                attack.tick();
            }
        }.runTaskTimer(plugin, 1L, 1L);
    }

    private void announce(Player player, DodgeSpec spec) {
        player.playSound(player.getLocation(), Sound.BLOCK_BELL_RESONATE, 0.7f, 1.4f);
        Component name = Component.text(spec.name(), NamedTextColor.GOLD);
        // The name alone says what is coming without saying how to beat it
        if (coaching()) name = name.append(Component.text(": " + spec.howTo(), NamedTextColor.GRAY));
        player.sendActionBar(name);
    }

    // ---- Choosing ----

    private RigAttack pick(Predicate<DodgeSpec> wanted, Player target, String justHad) {
        int budget = (int) (knob(Knob.BLOCK_LIMIT) * Math.min(settings.maxBlocks(),
                700 + 350 * Math.max(1, states.size())));
        int used = running.stream().mapToInt(r -> r.attack().blockCount()).sum();
        boolean enoughSimple = running.stream().filter(r -> r.attack().simple()
                && r.attack().involved().contains(target.getUniqueId())).count() >= settings.simpleAtOnce();

        List<RigAttack> options = new ArrayList<>();
        List<Double> weights = new ArrayList<>();
        double simple = 0;
        double others = 0;
        for (RigAttack rig : attacks()) {
            if (!wanted.test(rig.spec())) continue;
            if (!rig.getConfig().isEnabled() || rig.getConfig().getChance() <= 0) continue;
            if (enoughSimple && rig.simple()) continue;
            if (cooldownUntil.getOrDefault(rig.getId(), 0) > tick) continue;
            if (used + knownBlocks.getOrDefault(rig.getId(), 250) > budget && used > 0) continue;
            if (rig.spec().kind() == DodgeSpec.Kind.MODEL && !rig.ready()) continue;
            double weight = rig.getConfig().getChance() * (rig.getId().equals(justHad) ? 0.2 : 1)
                    * mix(rig.spec()) * Math.max(0, weight(rig.spec(), target));
            if (weight <= 0) continue;
            options.add(rig);
            weights.add(weight);
            if (rig.simple()) simple += weight;
            else others += weight;
        }
        double scale = Mix.simpleScale(simple, others, settings.simplePerDodge() * knob(Knob.MIX_CLASSIC));
        double roll = random.nextDouble() * (others + simple * scale);
        for (int i = 0; i < options.size(); i++) {
            double weight = weights.get(i) * (options.get(i).simple() ? scale : 1);
            roll -= weight;
            if (weight > 0 && roll <= 0) return options.get(i);
        }
        return null;
    }


    /** The difficulty's mix: more or less of one set of attacks among the others. */
    private double mix(DodgeSpec spec) {
        return switch (spec.category()) {
            case BLOCK_DISPLAY -> knob(Knob.MIX_DISPLAY);
            case ENVIRONMENTAL -> knob(Knob.MIX_ENVIRONMENT);
            case MODEL_ENGINE -> knob(Knob.MIX_MODELS);
            case CLASSIC -> knob(Knob.MIX_CLASSIC);
            case DODGE, UNIQUE -> 1;
        };
    }

    private int allowedTier() {
        int max = Math.min(settings.maxTier(), (int) knob(Knob.MAX_TIER));
        if (!ramping()) return max;
        float now = intensity();
        return Math.min(max, now >= 0.25f ? 3 : 2);
    }

    private boolean clashes(DodgeSpec spec, Player target) {
        Location here = target.getLocation();
        for (Running run : running) {
            if (!busy(run)) continue;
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
                || a.moves().contains(DodgeSpec.Move.STAND_STILL) && b.moves().contains(DodgeSpec.Move.KEEP_MOVING)
                || a.moves().contains(DodgeSpec.Move.LOOK_AWAY) && b.moves().contains(DodgeSpec.Move.WATCH);
    }

    // ---- Players ----

    private State state(Player player) {
        return states.computeIfAbsent(player.getUniqueId(), key -> new State());
    }

    protected boolean canTarget(Player player) {
        return (player.getGameMode() == GameMode.SURVIVAL || player.getGameMode() == GameMode.ADVENTURE)
                && !player.isDead() && !player.isInvulnerable() && !player.isGliding() && !player.isFlying()
                && !mode.isExempt(player);
    }

    /** Does it take up its players' attention right now? */
    private static boolean busy(Running run) {
        return run.role().occupies() && run.attack().engaged();
    }

    private boolean isBusy(Player player) {
        return running.stream().anyMatch(r -> busy(r) && r.attack().involved().contains(player.getUniqueId()));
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

    public RigAttack rig(String id) {
        for (RigAttack attack : attacks()) {
            if (attack.getId().equals(id)) return attack;
        }
        return null;
    }

    // ---- What attacks ask for ----

    @Override
    public double tune(String option, double value) {
        return switch (option) {
            case "warning-ticks" -> value * settings.warningMultiplier() * knob(Knob.WARNING);
            case "speed" -> value * settings.speedMultiplier() * knob(Knob.SPEED);
            case "size" -> value * settings.sizeMultiplier() * knob(Knob.SIZE);
            case "keep-up" -> value * knob(Knob.FOLLOW);
            case Aura.RADIUS -> value * settings.simpleRadius();
            case Aura.EVERY -> value * settings.simpleInterval();
            case Aura.LASTS -> value * settings.simpleDuration();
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

    /** One hit with the mode's own settings on it, but not yet the difficulty's. */
    private double damage(RigAttack attack) {
        return (attack.getConfig().isPercentDamage() ? attack.damagePercent() : attack.damageAmount())
                * settings.damageMultiplier() * (attack.simple() ? settings.simpleDamage() : 1);
    }

    @Override
    public double damageOf(RigAttack attack) {
        if (ModeDamage.harmless(modeName(), settings)) return 0;
        return damage(attack) * (attack.getConfig().isPercentDamage() ? Difficulty.damage(modeName())
                : Difficulty.flatDamage(modeName()));
    }

    @Override
    public void hit(Player player, RigAttack attack) {
        DodgeSpec spec = attack.spec();
        struck.computeIfAbsent(attack, key -> new HashSet<>()).add(player.getUniqueId());
        player.getWorld().spawnParticle(Particle.DUST, player.getLocation().add(0, 1, 0), 14, 0.3, 0.5, 0.3, 0,
                new Particle.DustOptions(Color.fromRGB(200, 40, 30), 1.3f));
        if (ModeDamage.harmless(modeName(), settings)) {
            player.sendActionBar(Component.text("The " + spec.name() + " would have hit you", NamedTextColor.GOLD));
            return;
        }
        boolean percent = attack.getConfig().isPercentDamage();
        double worse = mechanic == null ? 1 : mechanic.damageTaken(player);
        boolean landed = ModeDamage.hurt(plugin, modeName(), settings, player, percent,
                damage(attack) * worse,
                "was caught by the " + spec.name());
        if (!landed || player.isDead()) return;
        String tip = coaching() ? ". " + spec.howTo() : "";
        player.sendActionBar(Component.text("Hit by the " + spec.name() + tip, NamedTextColor.RED));
        afterHit(player, attack);
        if (mechanic != null) mechanic.onHit(player, mechanic.perHit(attack.shacklesPerHit()));
    }

    @Override
    public void release(Player player) {
        if (mechanic != null) mechanic.cleanse(player);
    }

    /** An attack gives the mode's status by name, or takes it off with a negative amount. */
    @Override
    public void affect(Player player, String key, double value) {
        if (mechanic == null || !key.equals(mechanic.id())) return;
        if (value < 0) mechanic.cleanse(player);
        else mechanic.add(player, mechanic.perHit((int) Math.round(value)));
    }

    @Override
    public int stacks(Player player) {
        return mechanic == null ? 0 : mechanic.stacks(player);
    }

    @Override
    public boolean coaching() {
        return settings.coaching() || Difficulty.of(modeName()).on(Knob.COACHING);
    }

    @Override
    public int updateTicks() {
        return Math.max(1, Math.min(4, Math.max(settings.updateTicks(), (int) knob(Knob.UPDATE_TICKS))));
    }

    @Override
    public double particleAmount() {
        return Math.max(0, Math.min(3, settings.particleAmount() * knob(Knob.PARTICLES)));
    }
}
