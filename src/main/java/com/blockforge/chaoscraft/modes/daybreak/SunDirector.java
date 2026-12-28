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
import java.util.logging.Level;

/**
 * Decides which attack the sun makes next and on whom. Players who are together share what comes at
 * them, so a group of ten has no more to deal with than one alone.
 */
final class SunDirector {
    /** Players this near to each other are one group. */
    private static final double GROUP = 40;
    private static final int LOOK_EVERY = 10;
    /** These do something to a roof, a wall or what is in the open. Nobody deep in a mountain would notice them. */
    static final Set<String> OUTSIDE = Set.of("sun_rockets", "drill_volley", "searching_beam", "bouncing_light", "sun_spear",
            "ember_seeds", "solar_wind", "burning_lens", "heat_lightning", "second_sun", "glass_curse", "fallen_spark");

    private final DaybreakMode mode;
    private final AttackRegistry registry;
    private final List<SunAttack> active = new ArrayList<>();
    /** When each attack may come again. */
    private final Map<String, Integer> resting = new HashMap<>();
    /** When someone was last the target. */
    private final Map<UUID, Integer> chosen = new HashMap<>();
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
                new ShadowThief(mode), new BurningLens(mode), new SteamVents(mode), new WhiteFlash(mode), new HeatLightning(mode),
                new SecondSun(mode), new SunMark(mode), new MagneticStorm(mode), new HotAir(mode), new GlassCurse(mode),
                new FallenSpark(mode));
    }

    /** Nothing new comes for this long. */
    void rest(int ticks) {
        next = Math.max(next, age + ticks);
    }

    /**
     * One tick.
     *
     * @param sunny is the sun out; while it is not, nothing new begins
     * @param pause ticks between two attacks on the same group
     * @param most  so many at once on each group
     */
    void tick(List<Player> targets, boolean sunny, int pause, int most) {
        age++;
        for (SunAttack attack : List.copyOf(active)) run(attack);
        active.removeIf(attack -> !attack.isActive());
        if (!sunny || targets.isEmpty() || age % LOOK_EVERY != 0 || age < next) return;
        if (active.stream().anyMatch(SunAttack::alone)) return;
        List<Player> free = new ArrayList<>(targets);
        while (!free.isEmpty()) {
            // The one it has not been after for the longest, and whoever is with them
            Player target = free.stream().min(Comparator.comparingInt(p -> chosen.getOrDefault(p.getUniqueId(), -1))).orElseThrow();
            Location at = target.getLocation();
            free.removeIf(player -> player.getLocation().distanceSquared(at) < GROUP * GROUP);
            long here = active.stream().filter(attack -> attack.getCenter().distanceSquared(at) < GROUP * GROUP).count();
            if (here >= Difficulty.atOnce(DaybreakMode.NAME, most)) continue;
            SunAttack attack = pick(target);
            if (attack == null) continue;
            begin(attack, target);
            if (attack.alone()) break;
        }
        next = age + Difficulty.interval(DaybreakMode.NAME, pause);
    }

    private void run(SunAttack attack) {
        try {
            attack.tick();
        } catch (RuntimeException e) {
            mode.plugin().getLogger().log(Level.WARNING, "[Daybreak] " + attack.getId() + " went wrong and was stopped", e);
            attack.cleanup();
        }
    }

    private SunAttack pick(Player target) {
        Location middle = SunAttack.middle(target);
        boolean deep = mode.heat().landOver(middle.getX(), middle.getY(), middle.getZ(), mode.way()) > HeatMap.THICK;
        return (SunAttack) registry.selectRandom(1, AttackType.ENVIRONMENTAL, template -> {
            SunAttack attack = (SunAttack) template;
            return !(deep && OUTSIDE.contains(attack.getId())) && resting.getOrDefault(attack.getId(), 0) <= age && (!attack.alone() || active.isEmpty()) && attack.possible(target);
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
