package com.blockforge.chaoscraft.modes.daybreak;

import com.blockforge.chaoscraft.ChaosCraftPlugin;
import com.blockforge.chaoscraft.api.difficulty.Difficulty;
import net.kyori.adventure.util.TriState;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.WorldBorder;
import org.bukkit.entity.Player;
import org.bukkit.util.Vector;

import java.util.Collection;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.ToDoubleFunction;
import java.util.stream.Collectors;

/**
 * How hot the sun has made each player, 0 to 100. It rises in the sun, more slowly in daylight, and falls
 * where neither gets in; the edges of the screen turn red with it, and at 100 the player burns.
 */
final class HeatMeter {
    private static final int EVERY = 5;
    /** Burning is seen and heard at most this often, however often it hurts. */
    private static final int SHOWN_EVERY = 10;
    /** Half the width of a world border nobody ever sees. */
    private static final double BORDER = 29_999_984;
    /** The edges are never fully red, so that players can still see where to run. */
    private static final double REDDEST = 0.85;

    private static final class Body {
        private double heat;
        private boolean sunny;
        private int burning;
        private int shown = -SHOWN_EVERY;
        private double red;
        private int safeUntil;
        private boolean onFire;
    }

    private final ChaosCraftPlugin plugin;
    private final DaybreakConfig config;
    private final SunHeat sun;
    private final Map<UUID, Body> bodies = new HashMap<>();
    private int age;

    HeatMeter(ChaosCraftPlugin plugin, DaybreakConfig config, SunHeat sun) {
        this.plugin = plugin;
        this.config = config;
        this.sun = sun;
    }

    /** Gives someone who has just come in a moment before the sun counts. */
    void spare(Player player, int ticks) {
        body(player).safeUntil = age + ticks;
    }

    double of(Player player) {
        Body body = player == null ? null : bodies.get(player.getUniqueId());
        return body == null ? 0 : body.heat;
    }

    /** Does the sun or the daylight make them hotter right now? */
    boolean inSun(Player player) {
        Body body = bodies.get(player.getUniqueId());
        return body != null && body.sunny;
    }

    /** Are they so hot that they are on fire? */
    boolean burning(Player player) {
        return of(player) >= 100;
    }

    private Body body(Player player) {
        return bodies.computeIfAbsent(player.getUniqueId(), id -> new Body());
    }

    /**
     * One tick for everyone.
     *
     * @param targets who can burn; whoever no longer can, or has gone somewhere else, is cool at once
     * @param warmth  what else warms someone, in points a second
     * @param harder  how much harder the sun is on someone than on others
     */
    void tick(Collection<Player> targets, Vector way, double strength, ToDoubleFunction<Player> warmth, ToDoubleFunction<Player> harder) {
        age++;
        if (age % EVERY == 0) {
            for (Player player : targets) warm(player, way, strength * harder.applyAsDouble(player), warmth.applyAsDouble(player));
            // By their ids, as the stand-in of the self-test is nobody the server knows
            Set<UUID> here = targets.stream().map(Player::getUniqueId).collect(Collectors.toSet());
            for (Iterator<Map.Entry<UUID, Body>> all = bodies.entrySet().iterator(); all.hasNext(); ) {
                var body = all.next();
                if (here.contains(body.getKey())) continue;
                all.remove();
                Player player = Bukkit.getPlayer(body.getKey());
                if (player != null) leave(player, body.getValue());
            }
        }
        for (Player player : targets) {
            Body body = bodies.get(player.getUniqueId());
            if (body != null && body.heat >= 100) burn(player, body, Math.max(1, Math.sqrt(strength)) * harder.applyAsDouble(player));
        }
    }

    private void warm(Player player, Vector way, double strength, double warmth) {
        Body body = body(player);
        boolean shines = strength > 0 && age >= body.safeUntil;
        double light = shines ? light(player, way) : 0, share = config.number(SunSetting.DAYLIGHT);
        // Straight in the sun the daylight adds nothing, so it need not be looked for
        double day = shines && share > 0 && light < 1 ? day(player, way) : 0;
        double change = Daylight.heat(light, day, 100 * strength / config.number(SunSetting.HEAT_SECONDS), share,
                100 / config.number(SunSetting.COOL_SECONDS));
        body.sunny = change > 0;
        if (config.on(SunSetting.PLAYERS_HEAT)) add(body, EVERY / 20.0 * (change + warmth));
        else body.heat = 0;
        if (body.heat < 100) body.burning = 0;
        show(player, body);
    }

    private static void add(Body body, double heat) {
        body.heat = Math.max(0, Math.min(100, body.heat + heat));
    }

    /** Warms or cools someone from outside the sun, such as by an attack. */
    void add(Player player, double heat) {
        add(body(player), heat);
    }

    /** How much of the sun is on them: on their feet, middle and head, so half a wall is half a shade. */
    private double light(Player player, Vector way) {
        Location feet = player.getLocation();
        double glass = config.number(SunSetting.GLASS_SHARE), height = player.getHeight(), light = 0;
        for (double share : new double[]{0.1, 0.5, 0.92}) {
            light += sun.light(feet.getX(), feet.getY() + height * share, feet.getZ(), way, glass);
        }
        return light / 3;
    }

    /** How much of the sky they can see from where they look. */
    private double day(Player player, Vector way) {
        Location feet = player.getLocation();
        return sun.daylight(feet.getX(), feet.getY() + player.getHeight() * 0.9, feet.getZ(), way, config.number(SunSetting.GLASS_SHARE));
    }

    private void burn(Player player, Body body, double more) {
        if (body.burning++ % Math.max(1, config.whole(SunSetting.BURN_EVERY)) != 0) return;
        String death = "was burned away by the sun";
        if (config.on(SunSetting.BURN_AS_SHARE)) {
            plugin.getChaosDamage().hurt(player, 100 * config.number(SunSetting.BURN_SHARE) * Difficulty.damage(DaybreakMode.NAME)
                    * more, config.number(SunSetting.BURN_ARMOR), death);
        } else {
            plugin.getChaosDamage().hurtFlat(player, config.number(SunSetting.BURN_DAMAGE) * Difficulty.flatDamage(DaybreakMode.NAME)
                    * more, 1, death);
        }
        if (age - body.shown < SHOWN_EVERY) return;
        body.shown = age;
        Location middle = player.getLocation().add(0, 1, 0);
        player.getWorld().spawnParticle(Particle.FLAME, middle, 14, 0.3, 0.6, 0.3, 0.02);
        player.getWorld().spawnParticle(Particle.LARGE_SMOKE, middle, 6, 0.3, 0.6, 0.3, 0.02);
        player.getWorld().playSound(middle, Sound.ENTITY_PLAYER_HURT_ON_FIRE, SoundCategory.PLAYERS, 0.8f, 0.8f);
    }

    // ---- What it looks like ----

    private void show(Player player, Body body) {
        boolean fire = body.heat >= 100;
        if (fire != body.onFire) {
            body.onFire = fire;
            player.setVisualFire(fire ? TriState.TRUE : TriState.NOT_SET);
        }
        // Skin begins to smoke before it burns
        if (body.sunny && body.heat > 50) {
            player.getWorld().spawnParticle(Particle.SMOKE, player.getLocation().add(0, 1.2, 0), 2, 0.25, 0.5, 0.25, 0.01);
        }
        double red = config.on(SunSetting.RED_EDGES) ? Math.round(body.heat / 4) * 4 / 100.0 * REDDEST : 0;
        if (red == body.red) return;
        body.red = red;
        if (red == 0) {
            player.setWorldBorder(null);
            return;
        }
        // The game turns the edges red near a world border: this far off, with a warning this long
        Location at = player.getLocation();
        double off = BORDER - Math.max(Math.abs(at.getX()), Math.abs(at.getZ()));
        WorldBorder border = player.getWorldBorder();
        if (border == null) border = Bukkit.createWorldBorder();
        border.setWarningDistance((int) Math.min(Integer.MAX_VALUE, off / (1 - red)));
        player.setWorldBorder(border);
    }

    private static void leave(Player player, Body body) {
        if (body == null) return;
        if (body.red > 0) player.setWorldBorder(null);
        if (body.onFire) player.setVisualFire(TriState.NOT_SET);
    }

    /** They died, so they begin cold again. */
    void reset(Player player) {
        leave(player, bodies.remove(player.getUniqueId()));
    }

    void end() {
        for (var body : bodies.entrySet()) {
            Player player = Bukkit.getPlayer(body.getKey());
            if (player != null) leave(player, body.getValue());
        }
        bodies.clear();
    }
}
