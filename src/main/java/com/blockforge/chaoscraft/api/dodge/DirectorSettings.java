package com.blockforge.chaoscraft.api.dodge;

import com.blockforge.chaoscraft.api.mode.AbstractMode;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import java.util.logging.Level;
import java.util.logging.Logger;

/** A mode's settings for how its dodge attacks are sent, how hard they hit and how they look. */
public final class DirectorSettings {

    /** Defaults a mode may want different from the usual ones. */
    public record Defaults(int gapTicks, double threatsPerPlayer, int maxTier, int arenaIntervalTicks,
                           int bossIntervalTicks, double maxPercentPerHit) {
        public static final Defaults USUAL = new Defaults(25, 1.0, 3, 600, 1500, 35);
    }

    private final Supplier<FileConfiguration> source;
    private final File file;
    private final Defaults defaults;
    private FileConfiguration loaded;
    /** Settings something else (a mode's status mechanic) keeps in the same file. */
    private final List<Declared> declared = new ArrayList<>();

    private record Declared(String path, Object value, String comment) {}

    /** Settings that live in a configuration the mode already loads itself. */
    public DirectorSettings(Supplier<FileConfiguration> source) {
        this.source = source;
        this.file = null;
        this.defaults = Defaults.USUAL;
    }

    /** Settings kept in the mode's own YAML file; missing ones are written to it. */
    public DirectorSettings(File file, Defaults defaults) {
        this.source = null;
        this.file = file;
        this.defaults = defaults;
        reload();
    }

    /** Settings in a mode's main YAML file. */
    public static DirectorSettings forMode(AbstractMode mode, Defaults defaults) {
        return new DirectorSettings(new File(mode.getModeConfig().getModeFolder(), mode.getName() + ".yml"), defaults);
    }

    /** How long a round is, for building up over it. */
    public int roundSeconds(int otherwise) {
        return config().getInt("duration-seconds", otherwise);
    }

    /** Reads the file again and adds whatever it is missing. */
    public void reload() {
        if (file == null) return;
        YamlConfiguration yaml = YamlConfiguration.loadConfiguration(file);
        if (addMissing(yaml)) {
            try {
                yaml.save(file);
            } catch (IOException e) {
                Logger.getLogger("ChaosCraft").log(Level.WARNING, "Could not save " + file, e);
            }
        }
        loaded = yaml;
    }

    private boolean addMissing(FileConfiguration c) {
        boolean added = false;
        added |= add(c, "director.enabled", true, "Send dodge attacks at players.");
        added |= add(c, "director.warmup-ticks", 60, "Quiet time at the start of a round. 20 ticks = 1 second.");
        added |= add(c, "director.gap-ticks", defaults.gapTicks(), "Breathing room after a threat ends before the next one.");
        added |= add(c, "director.threats-per-player", defaults.threatsPerPlayer(),
                "Threats running at once per player. Above 1 they start to overlap.");
        added |= add(c, "director.ramp", true, "Start gently and build up over the round.");
        added |= add(c, "director.max-tier", defaults.maxTier(), "Hardest attacks allowed: 1 easy, 2 medium, 3 hard.");
        added |= add(c, "director.lead-targets", true, "Aim ahead of players who are running.");
        added |= add(c, "director.overlay-chance", 0.35, "Chance of a second small attack on top of one that leaves you room.");
        added |= add(c, "director.simple-per-dodge", Mix.SIMPLE_PER_DODGE,
                "Simple attacks (things that stay and hurt within a radius) sent for every dodge attack. 1 = as many, 0 = none.");
        added |= add(c, "simple.damage-multiplier", 1.0, "Scales the damage of every simple attack.");
        added |= add(c, "simple.radius-multiplier", 1.0, "Scales the damage radius of every simple attack.");
        added |= add(c, "simple.interval-multiplier", 1.0,
                "Scales the ticks between their hits: 2 = half as often, 0.5 = twice as often.");
        added |= add(c, "simple.duration-multiplier", 1.0, "Scales how long simple attacks stay.");
        added |= add(c, "simple.at-once", 4, "Most simple attacks standing around one player at the same time.");
        added |= add(c, "director.arena-events", true, "Big environmental set pieces.");
        added |= add(c, "director.arena-interval-ticks", defaults.arenaIntervalTicks(), "Time between those set pieces.");
        added |= add(c, "director.bosses", true, "Boss fights with ModelEngine models. Players can hit and kill them.");
        added |= add(c, "director.boss-interval-ticks", defaults.bossIntervalTicks(), "Time between boss fights.");
        added |= add(c, "director.max-blocks", 2500, "Most attack blocks shown at once. Lower it if the server lags.");
        added |= add(c, "dodge.warning-multiplier", 1.0, "Longer (above 1) or shorter warnings.");
        added |= add(c, "dodge.speed-multiplier", 1.0, "Faster (above 1) or slower attacks.");
        added |= add(c, "dodge.size-multiplier", 1.0, "Bigger or smaller attacks.");
        added |= add(c, "dodge.damage-multiplier", 1.0, "Scales every hit.");
        added |= add(c, "dodge.coaching", false, "Tell players how to dodge while it happens.");
        added |= add(c, "dodge.harmless", false, "No damage at all: for showing attacks off.");
        added |= add(c, "damage.armor-weight", 0.5,
                "In percent mode, how much armour counts: 1 = as normal, 0.5 = half, 0 = not at all.");
        added |= add(c, "damage.max-percent-per-hit", defaults.maxPercentPerHit(),
                "In percent mode, no single hit takes more than this share of max health.");
        added |= add(c, "effects.update-ticks", 1, "Ticks between movement updates: 1 is smoothest, 2 is lighter.");
        added |= add(c, "effects.particle-amount", 1.0, "Share of attack particles shown: 0 to 3.");
        for (Declared extra : declared) added |= add(c, extra.path(), extra.value(), extra.comment());
        return added;
    }

    /** Adds a setting to the file. It appears there on the next {@link #reload}. */
    public void declare(String path, Object value, String comment) {
        declared.add(new Declared(path, value, comment));
    }

    public boolean flag(String path, boolean otherwise) {
        return config().getBoolean(path, otherwise);
    }

    public double number(String path, double otherwise) {
        return config().getDouble(path, otherwise);
    }

    private static boolean add(FileConfiguration c, String path, Object value, String comment) {
        if (c.contains(path)) return false;
        c.set(path, value);
        c.setComments(path, List.of(comment));
        return true;
    }

    private FileConfiguration config() {
        return source != null ? source.get() : loaded;
    }

    public boolean enabled() { return config().getBoolean("director.enabled", true); }
    public int warmupTicks() { return config().getInt("director.warmup-ticks", 60); }
    public int gapTicks() { return config().getInt("director.gap-ticks", defaults.gapTicks()); }
    public double threatsPerPlayer() { return config().getDouble("director.threats-per-player", defaults.threatsPerPlayer()); }
    public boolean ramp() { return config().getBoolean("director.ramp", true); }
    public int maxTier() { return Math.min(3, config().getInt("director.max-tier", defaults.maxTier())); }
    public boolean leadTargets() { return config().getBoolean("director.lead-targets", true); }
    public int announceTicks() { return config().getInt("director.announce-ticks", 15); }
    public double overlayChance() { return config().getDouble("director.overlay-chance", 0.35); }
    public double simplePerDodge() {
        return Math.max(0, config().getDouble("director.simple-per-dodge", Mix.SIMPLE_PER_DODGE));
    }
    public double simpleDamage() { return Math.max(0, config().getDouble("simple.damage-multiplier", 1.0)); }
    public double simpleRadius() { return Math.max(0.1, config().getDouble("simple.radius-multiplier", 1.0)); }
    public double simpleInterval() { return Math.max(0.1, config().getDouble("simple.interval-multiplier", 1.0)); }
    public double simpleDuration() { return Math.max(0.1, config().getDouble("simple.duration-multiplier", 1.0)); }
    public int simpleAtOnce() { return Math.max(1, config().getInt("simple.at-once", 4)); }
    public boolean arenaEvents() { return config().getBoolean("director.arena-events", true); }
    public int arenaIntervalTicks() { return config().getInt("director.arena-interval-ticks", defaults.arenaIntervalTicks()); }
    public boolean bosses() { return config().getBoolean("director.bosses", true); }
    public int bossIntervalTicks() { return config().getInt("director.boss-interval-ticks", defaults.bossIntervalTicks()); }
    public int maxBlocks() { return config().getInt("director.max-blocks", 2500); }

    public double warningMultiplier() { return config().getDouble("dodge.warning-multiplier", 1.0); }
    public double speedMultiplier() { return config().getDouble("dodge.speed-multiplier", 1.0); }
    public double sizeMultiplier() { return config().getDouble("dodge.size-multiplier", 1.0); }
    public double damageMultiplier() { return config().getDouble("dodge.damage-multiplier", 1.0); }
    public boolean coaching() { return config().getBoolean("dodge.coaching", false); }
    public boolean harmless() { return config().getBoolean("dodge.harmless", false); }

    public double armorWeight() { return config().getDouble("damage.armor-weight", 0.5); }
    public double maxPercentPerHit() { return config().getDouble("damage.max-percent-per-hit", defaults.maxPercentPerHit()); }

    public int updateTicks() { return config().getInt("effects.update-ticks", 1); }
    public double particleAmount() { return config().getDouble("effects.particle-amount", 1.0); }
}
