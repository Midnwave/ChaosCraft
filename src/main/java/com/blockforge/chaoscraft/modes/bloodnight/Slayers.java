package com.blockforge.chaoscraft.modes.bloodnight;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Who has killed the giant and who has helped with that, over all nights. The plugin ChaosCraftSpecialModes counted that for
 * its own hunter, so what it knew is kept, and the placeholders still have the names they had there:
 * {@code %chaoscraft_hunter_kill_count%} and the others.
 */
final class Slayers {
    static final String FILE = "slayers.yml";
    private static final String PLAYERS = "players";
    /** Whoever has hit it so many ticks before it died has helped. */
    static final int HELPED = 240;

    /** What is known about somebody. @param name what they were called when they killed it, and when and in which night that was */
    private record Deeds(int kills, int helped, String name, long at, String night) {
        private static final Deeds NONE = new Deeds(0, 0, "", 0, "");
    }

    private final File file;
    private final Logger log;
    /** Placeholders are asked for from other threads. */
    private final Map<UUID, Deeds> all = new ConcurrentHashMap<>();
    /** When somebody has hit it last this night, who was the very last one, and what they are called. */
    private final Map<UUID, Integer> hits = new HashMap<>();
    private UUID last;
    private String name = "";

    /** @param before where the other plugin has kept it. It is only read when there is nothing of our own yet */
    Slayers(File file, File before, Logger log) {
        this.file = file;
        this.log = log;
        File from = file.exists() ? file : before;
        if (!from.isFile()) return;
        YamlConfiguration yaml = new YamlConfiguration();
        try {
            yaml.load(from);
        } catch (IOException | InvalidConfigurationException e) {
            log.log(Level.WARNING, "[Blood Night] Who has killed the giant before cannot be read from " + from, e);
        }
        ConfigurationSection players = yaml.getConfigurationSection(PLAYERS);
        if (players != null) players.getKeys(false).forEach(id -> read(id, players.getConfigurationSection(id)));
    }

    private void read(String id, ConfigurationSection of) {
        if (of == null) return;
        try {
            all.put(UUID.fromString(id), new Deeds(of.getInt("kills"), of.getInt("assists"), of.getString("lastKiller", ""), of.getLong("lastKillTime"), of.getString("lastSession", "")));
        } catch (IllegalArgumentException e) {
            log.warning("[Blood Night] There is no player with the id " + id + " in " + file.getName());
        }
    }

    /** A night begins. */
    void begin() {
        hits.clear();
        last = null;
    }

    /** Somebody has hit it. @param age ticks since the night began */
    void hit(UUID who, String name, int age) {
        hits.put(who, age);
        last = who;
        this.name = name;
    }

    /** It is dead, and whoever has hit it last has done that. */
    void killed(int age, long now, String night) {
        if (last == null) return;
        hits.forEach((who, at) -> {
            Deeds before = all.getOrDefault(who, Deeds.NONE);
            if (who.equals(last)) all.put(who, new Deeds(before.kills + 1, before.helped, name, now, night));
            else if (age - at <= HELPED) all.put(who, new Deeds(before.kills, before.helped + 1, before.name, before.at, before.night));
        });
        save();
    }

    private void save() {
        YamlConfiguration yaml = new YamlConfiguration();
        yaml.options().setHeader(List.of("Who has killed the giant of Blood Night, and who has helped with that."));
        all.forEach((who, deeds) -> {
            ConfigurationSection to = yaml.createSection(PLAYERS + "." + who);
            to.set("kills", deeds.kills);
            to.set("assists", deeds.helped);
            to.set("lastKillTime", deeds.at);
            to.set("lastSession", deeds.night);
            to.set("lastKiller", deeds.name);
        });
        try {
            yaml.save(file);
        } catch (IOException e) {
            log.log(Level.SEVERE, "[Blood Night] Who has killed the giant cannot be written down", e);
        }
    }

    /** @param who the one who asks, or null @return what a placeholder shows, or null when it is not one of these */
    String placeholder(UUID who, String what) {
        Deeds deeds = who == null ? Deeds.NONE : all.getOrDefault(who, Deeds.NONE);
        return switch (what) {
            case "killed" -> String.valueOf(deeds.kills > 0);
            case "assisted" -> String.valueOf(deeds.helped > 0);
            case "kill_count" -> String.valueOf(deeds.kills);
            case "assist_count" -> String.valueOf(deeds.helped);
            case "last_killer" -> deeds.name;
            case "last_kill_time" -> deeds.at == 0 ? "" : String.valueOf(deeds.at);
            case "last_session" -> deeds.night;
            default -> null;
        };
    }
}
