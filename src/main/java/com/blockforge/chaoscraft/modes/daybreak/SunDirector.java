package com.blockforge.chaoscraft.modes.daybreak;

import com.blockforge.chaoscraft.api.attack.AbstractAttack;
import com.blockforge.chaoscraft.api.attack.AttackRegistry;
import com.blockforge.chaoscraft.api.attack.AttackType;
import com.blockforge.chaoscraft.api.difficulty.Difficulty;
import org.bukkit.Location;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;
import java.util.logging.Level;

/**
 * Decides which attack the sun makes next and on whom. Players who are together share what comes at
 * them, so a group of ten has no more to deal with than one alone.
 */
final class SunDirector {
    /** Players this near to each other are one group. */
    private static final double GROUP = 40;
    private static final int LOOK_EVERY = 10;
    /** Those that get through walls and roofs best. They come more and more for who does not leave their shelter. */
    static final Set<String> BREAKERS = Set.of("drill_volley", "sun_spear", "ember_seeds", "sun_boulder", "dying_star", "clinging_charge",
            "burrowing_charge", "return_fire", "splitting_comet", "magma_rain", "strafing_run", "growing_ember", "sun_saw", "scorched_front",
            "living_bomb");

    private final DaybreakMode mode;
    private final AttackRegistry registry;
    private final List<SunAttack> active = new ArrayList<>();
    /** When each attack may come again. */
    private final Map<String, Integer> resting = new HashMap<>();
    /** When someone was last the target. */
    private final Map<UUID, Integer> chosen = new HashMap<>();
    /** When the next one may come for someone. */
    private final Map<UUID, Integer> ready = new HashMap<>();
    private int age;
    private int next;
    private int made;

    SunDirector(DaybreakMode mode, AttackRegistry registry) {
        this.mode = mode;
        this.registry = registry;
    }

    /** One of each kind. */
    static List<SunAttack> all(DaybreakMode mode) {
        return List.of(new SunRockets(mode), new DrillVolley(mode), new SearchingBeam(mode), new BouncingLight(mode),
                new SunSpear(mode), new EmberSeeds(mode), new SolarWind(mode), new FalseSunset(mode), new Mirage(mode),
                new SteamVents(mode),
                // Fire and magma that is thrown, falls, rolls or grows, and tears the land open
                new MagmaRain(mode), new StrafingRun(mode), new SunBoulder(mode), new SplittingComet(mode), new BouncingMagma(mode),
                new ReturnFire(mode), new BurrowingCharge(mode), new SunStrider(mode), new BuriedCharges(mode), new SunPour(mode),
                new RestlessEmbers(mode), new SunSaw(mode), new RunningBlasts(mode), new DyingStar(mode), new LeadingShot(mode),
                new ScorchedFront(mode), new SunVolcano(mode), new FireWhirl(mode), new ClingingCharge(mode), new EchoBlasts(mode),
                new SunSerpent(mode), new SunTurret(mode), new LivingBomb(mode), new SinkingGround(mode), new Starburst(mode),
                new GrowingEmber(mode), new BurntOffering(mode), new MagmaWave(mode), new Phoenix(mode), new CountedCharge(mode));
    }

    /** Nothing new comes for this long. */
    void rest(int ticks) {
        next = Math.max(next, age + ticks);
    }

    /**
     * One tick.
     *
     * @param sunny is the sun out; while it is not, nothing new begins
     * @param pause ticks between two attacks on the same group, less when the sun is angry with someone in it
     * @param most  so many at once on each group, more when it is angry
     */
    void tick(List<Player> targets, boolean sunny, int pause, int most) {
        age++;
        for (SunAttack attack : List.copyOf(active)) run(attack);
        active.removeIf(attack -> !attack.isActive());
        if (!sunny || targets.isEmpty() || age % LOOK_EVERY != 0 || age < next) return;
        if (active.stream().anyMatch(SunAttack::alone)) return;
        List<Player> free = new ArrayList<>(targets);
        Grudge grudge = mode.grudge();
        // The one it is angriest with, then the one it has not been after for the longest, and whoever is with them
        Comparator<Player> first = Comparator.<Player>comparingInt(p -> -(int) (grudge.mood(p) * 4))
                .thenComparingInt(p -> chosen.getOrDefault(p.getUniqueId(), -1));
        while (!free.isEmpty()) {
            Player target = free.stream().min(first).orElseThrow();
            Location at = target.getLocation();
            List<Player> group = free.stream().filter(player -> player.getLocation().distanceSquared(at) < GROUP * GROUP).toList();
            free.removeAll(group);
            if (ready.getOrDefault(target.getUniqueId(), 0) > age) continue;
            int again = age + (int) (Difficulty.interval(DaybreakMode.NAME, pause) * grudge.pause(target));
            group.forEach(player -> ready.put(player.getUniqueId(), again));
            long here = active.stream().filter(attack -> attack.getCenter().distanceSquared(at) < GROUP * GROUP).count();
            if (here >= Difficulty.atOnce(DaybreakMode.NAME, most) + grudge.more(target)) continue;
            SunAttack attack = pick(target, mode.getSunConfig().on(SunSetting.CAMP_BREAKERS) && Math.random() < mode.siege().share(target));
            if (attack == null) continue;
            begin(attack, target);
            if (attack.alone()) break;
        }
    }

    /**
     * One more at once, on top of what already goes on, as the sun has had enough of someone.
     *
     * @param breaks something that breaks walls, if there is any
     * @return whether it came
     */
    boolean strike(Player target, boolean breaks) {
        if (!mode.getSunConfig().on(SunSetting.ATTACKS) || mode.strength() <= 0 || age < next || active.stream().anyMatch(SunAttack::alone)) return false;
        SunAttack attack = pick(target, breaks);
        if (attack == null) return false;
        begin(attack, target);
        return true;
    }

    private void run(SunAttack attack) {
        try {
            attack.tick();
        } catch (RuntimeException e) {
            mode.plugin().getLogger().log(Level.WARNING, "[Daybreak] " + attack.getId() + " went wrong and was stopped", e);
            attack.cleanup();
        }
    }

    private SunAttack pick(Player target, boolean breaks) {
        Location middle = SunAttack.middle(target);
        boolean deep = mode.heat().landOver(middle.getX(), middle.getY(), middle.getZ(), mode.way()) > HeatMap.THICK;
        SunAttack picked = breaks ? pick(target, deep, BREAKERS::contains) : null;
        return picked != null ? picked : pick(target, deep, id -> true);
    }

    private SunAttack pick(Player target, boolean deep, Predicate<String> wanted) {
        return (SunAttack) registry.selectRandom(1, AttackType.ENVIRONMENTAL, template -> {
            SunAttack attack = (SunAttack) template;
            return wanted.test(attack.getId()) && (!deep || attack.findsCaves()) && resting.getOrDefault(attack.getId(), 0) <= age && (!attack.alone() || active.isEmpty()) && attack.possible(target);
        });
    }

    private void begin(SunAttack attack, Player target) {
        chosen.put(target.getUniqueId(), age);
        resting.put(attack.getId(), age + Difficulty.interval(DaybreakMode.NAME, attack.getConfig().getCooldownTicks()));
        attack.spawn(target.getLocation(), target);
        active.add(attack);
        made++;
        mode.tip(target, attack.getConfig().getDesignType());
    }

    /**
     * Lets rockets come without a break on every group of players.
     *
     * @param gap  ticks between two of them
     * @param left for so many ticks
     */
    void rain(List<Player> targets, int gap, int left) {
        List<Player> free = new ArrayList<>(targets);
        while (!free.isEmpty()) {
            Player target = free.get((int) (Math.random() * free.size()));
            Location at = target.getLocation();
            free.removeIf(player -> player.getLocation().distanceSquared(at) < GROUP * GROUP);
            if (active.stream().anyMatch(attack -> attack instanceof SunRockets && attack.isActive()
                    && attack.getCenter().distanceSquared(at) < GROUP * GROUP * 2)) continue;
            SunRockets rockets = new SunRockets(mode);
            rockets.getConfig().copyFrom(registry.get(1, AttackType.ENVIRONMENTAL, rockets.getId()).getConfig());
            // One target for a few seconds, then somebody else has their turn
            rockets.getConfig().setOption("rockets", Math.clamp(Math.min(left, 100) / Math.max(1, gap), 1, 60));
            rockets.getConfig().setOption("gap-ticks", gap);
            rockets.getConfig().setOption("warning-ticks", 0);
            rockets.spawn(at, target);
            active.add(rockets);
            made++;
        }
    }

    /**
     * Makes an attack now, for trying it out.
     *
     * @return null when it worked, or why not
     */
    String start(String id, Player target) {
        AbstractAttack template = registry.get(1, AttackType.ENVIRONMENTAL, id);
        if (template == null) return "There is no attack called " + id;
        if (!((SunAttack) template).possible(target)) return id + " has nothing to work with where " + target.getName() + " is";
        SunAttack attack = (SunAttack) template.newInstance();
        attack.getConfig().copyFrom(template.getConfig());
        begin(attack, target);
        return null;
    }

    boolean touched(Player player, Entity entity) {
        for (SunAttack attack : List.copyOf(active)) {
            if (attack.touched(player, entity)) return true;
        }
        return false;
    }

    void struck(Player player, int x, int y, int z) {
        for (SunAttack attack : List.copyOf(active)) {
            if (attack.struck(player, x, y, z)) return;
        }
    }

    /** Those that go on now, by name. */
    List<String> names() {
        return active.stream().map(SunAttack::getId).toList();
    }

    int running() {
        return active.size();
    }

    int made() {
        return made;
    }

    void end() {
        for (SunAttack attack : List.copyOf(active)) attack.cleanup();
        active.clear();
    }
}
