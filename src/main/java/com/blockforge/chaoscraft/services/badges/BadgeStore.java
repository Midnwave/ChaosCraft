package com.blockforge.chaoscraft.services.badges;

import com.blockforge.chaoscraft.api.mode.Notes;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.time.ZoneId;
import java.util.*;
import java.util.logging.Logger;

/** The badges there are and how they are shown, kept in {@code badges.yml}. */
public final class BadgeStore {

    private static final int VERSION = 2;

    /**
     * @param sound        played to whoever earns a badge, or empty
     * @param announceFrom everyone hears about badges of at least this rarity, or null for never
     * @param showByName   players can wear a badge next to their name
     * @param countStopped modes that staff end early count too
     */
    public record Options(String sound, Rarity announceFrom, boolean showByName, boolean countStopped) {

        /** @throws IllegalArgumentException with a message a person can act on */
        public static Options parse(Map<?, ?> map) {
            Object sound = map.get("sound");
            String name = sound == null ? "" : sound.toString().strip().toLowerCase(Locale.ROOT);
            if (!name.matches("|([a-z0-9_.-]+:)?[a-z0-9_./-]{1,200}")) {
                throw new IllegalArgumentException("A sound is written like minecraft:entity.player.levelup");
            }
            Object from = map.get("announce-from");
            Rarity rarity = from == null ? Rarity.RARE : Rarity.byId(from.toString());
            if (rarity == null && !from.toString().equals("never")) {
                throw new IllegalArgumentException("There is no rarity called " + from);
            }
            return new Options(name, rarity, !Boolean.FALSE.equals(map.get("show-by-name")),
                    Boolean.TRUE.equals(map.get("count-stopped-rounds")));
        }

        Map<String, Object> toMap() {
            Map<String, Object> map = new LinkedHashMap<>();
            map.put("sound", sound);
            map.put("announce-from", announceFrom == null ? "never" : announceFrom.id());
            map.put("show-by-name", showByName);
            map.put("count-stopped-rounds", countStopped);
            return map;
        }
    }

    private final File file;
    private final Logger log;
    private final BadgeIcons icons;
    private final ZoneId zone;
    /** Replaced as a whole on every change, so the chat thread can read it. */
    private volatile Map<String, Badge> badges = Map.of();
    private volatile Options options = Options.parse(Map.of());
    /** Entries that could not be read, kept so that saving does not lose them. */
    private final Map<String, Object> unread = new LinkedHashMap<>();
    /** Set when the file is not valid YAML; writing then would wipe what is in it. */
    private boolean broken;

    public BadgeStore(File folder, Logger log, BadgeIcons icons, ZoneId zone) {
        this.file = new File(folder, "badges.yml");
        this.log = log;
        this.icons = icons;
        this.zone = zone;
    }

    /**
     * Reads the file, or makes it if there is none or it is from before badges were redone. That one is
     * kept as badges-old.yml.
     *
     * @return true if it made a new file
     */
    public boolean load() {
        broken = false;
        String sound = null;
        if (file.exists()) {
            YamlConfiguration yaml = new YamlConfiguration();
            try {
                yaml.load(file);
                if (yaml.getInt("version") >= VERSION) {
                    Notes.describe(file, NOTES, path -> List.of(), log);
                    take(yaml);
                    return false;
                }
                File old = new File(file.getParentFile(), "badges-old.yml");
                if (!old.exists()) Files.copy(file.toPath(), old.toPath());
                sound = yaml.getString("sound-on-grant");
                log.info("[Badges] Made a new badges.yml. The old one is now badges-old.yml");
            } catch (IOException | InvalidConfigurationException e) {
                broken = true;
                log.severe("[Badges] badges.yml could not be read, so it keeps the badges it had and the file will "
                        + "not be written to: " + e.getMessage());
                return false;
            }
        }
        try (InputStream in = getClass().getResourceAsStream("/badges/badges.yml")) {
            if (in == null) throw new IOException("badges/badges.yml is not in the jar");
            try (Reader reader = new InputStreamReader(in, StandardCharsets.UTF_8)) {
                YamlConfiguration yaml = YamlConfiguration.loadConfiguration(reader);
                if (sound != null) yaml.set("options.sound", sound);
                take(yaml);
            }
        } catch (IOException e) {
            log.severe("[Badges] The badges to start with could not be read: " + e.getMessage());
            return false;
        }
        return write() == null;
    }

    private void take(YamlConfiguration yaml) {
        unread.clear();
        Map<String, Badge> found = new LinkedHashMap<>();
        if (plain(yaml.get("badges")) instanceof Map<?, ?> all) {
            all.forEach((key, raw) -> {
                String id = String.valueOf(key);
                try {
                    if (!(raw instanceof Map<?, ?> values)) throw new IllegalArgumentException("It is not a list of settings");
                    found.put(id, Badge.parse(id, values, zone, icons.ids()));
                } catch (IllegalArgumentException e) {
                    unread.put(id, raw);
                    log.warning("[Badges] Skipped '" + id + "' in badges.yml: " + e.getMessage());
                }
            });
        }
        badges = Collections.unmodifiableMap(found);
        try {
            options = Options.parse(plain(yaml.get("options")) instanceof Map<?, ?> values ? values : Map.of());
        } catch (IllegalArgumentException e) {
            options = Options.parse(Map.of());
            log.warning("[Badges] The options in badges.yml are not used: " + e.getMessage());
        }
    }

    public Badge get(String id) {
        return id == null ? null : badges.get(id);
    }

    /** Every badge, in the order they are shown. */
    public Collection<Badge> all() {
        return badges.values();
    }

    public Options options() {
        return options;
    }

    // ---- Changing: each returns what went wrong, or null ----

    /** Adds a badge, or replaces the one with its id. */
    public String save(Badge badge) {
        Map<String, Badge> changed = new LinkedHashMap<>(badges);
        changed.put(badge.id(), badge);
        return change(changed, options, badge.id());
    }

    public String delete(String id) {
        if (!badges.containsKey(id)) return "There is no badge called that";
        Map<String, Badge> changed = new LinkedHashMap<>(badges);
        changed.remove(id);
        return change(changed, options, null);
    }

    public String options(Options wanted) {
        return change(badges, wanted, null);
    }

    private String change(Map<String, Badge> wanted, Options options, String replaces) {
        if (broken) return "badges.yml has a mistake in it. Fix or delete the file first.";
        Map<String, Badge> before = badges;
        Options optionsBefore = this.options;
        Object skipped = replaces == null ? null : unread.remove(replaces);
        badges = Collections.unmodifiableMap(wanted);
        this.options = options;
        String problem = write();
        if (problem != null) {
            badges = before;
            this.options = optionsBefore;
            if (skipped != null) unread.put(replaces, skipped);
        }
        return problem;
    }

    private String write() {
        YamlConfiguration yaml = new YamlConfiguration();
        yaml.options().setHeader(List.of(
                "Your badges. Easiest to change on the web panel: /cc panel, then Badges.",
                "how: " + String.join(", ", Arrays.stream(How.values()).map(How::id).toList()),
                "rarity: " + String.join(", ", Arrays.stream(Rarity.values()).map(Rarity::id).toList()),
                "mode: one mode's name, or any. amount: how many it takes.",
                "from and until: when it can be earned, like '2026-12-31 18:00' (the server's own time).",
                "closed: nobody can earn it any more. secret: players see what it is only once they have it.",
                "icon: one of the drawn pictures. item: a normal item to show instead."));
        yaml.set("version", VERSION);
        yaml.createSection("options", options.toMap());
        ConfigurationSection section = yaml.createSection("badges");
        unread.forEach(section::set);
        badges.forEach((id, badge) -> section.createSection(id, badge.toMap()));
        Notes.add(yaml, NOTES);
        try {
            yaml.save(file);
            return null;
        } catch (IOException e) {
            log.severe("[Badges] Could not save badges.yml: " + e.getMessage());
            return "Could not save badges.yml";
        }
    }

    /** What each setting does. What those of a badge are is in the header. */
    private static final Map<String, String> NOTES = Map.of(
            "version", "Counts the versions of this file. The plugin changes it by itself, so leave it as it is.",
            "options.sound", "Sound for whoever earns a badge. Empty = none.",
            "options.announce-from", "Everyone hears about badges of this rarity and up. never = nobody does.",
            "options.show-by-name", "Players can pick one of their badges to wear next to their name.",
            "options.count-stopped-rounds", "true = a mode that staff end early counts as well.",
            "badges", "Every badge, by a short name of its own. What its settings mean is at the top of this file.");

    /** Turns YAML sections back into ordinary maps, all the way down. */
    private static Object plain(Object value) {
        if (value instanceof ConfigurationSection section) {
            Map<String, Object> map = new LinkedHashMap<>();
            for (String key : section.getKeys(false)) map.put(key, plain(section.get(key)));
            return map;
        }
        return value;
    }
}
