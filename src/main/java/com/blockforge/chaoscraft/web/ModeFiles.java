package com.blockforge.chaoscraft.web;

import com.blockforge.chaoscraft.api.combat.Limit;
import com.blockforge.chaoscraft.api.mode.ModeConfig;
import com.blockforge.chaoscraft.api.mode.ModeTint;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Reads and changes single values in a mode's YAML files for the panel. Comments are kept.
 * Anything that runs commands can be read here but never written.
 */
public final class ModeFiles {
    private ModeFiles() {}

    /** One value in a settings file. */
    public record Setting(String path, String type, Object value, boolean editable, String help) {}

    private static final int MOST_TEXT = 200;
    private static final double MOST_NUMBER = 1e12;
    private static final double MOST_WHOLE = 1e9;

    /** The lowest and highest a number may be. */
    public record Limits(double least, double most) {}

    /** Numbers that only make sense inside a range. */
    private static final Map<String, Limits> LIMITS = Map.ofEntries(
            Map.entry("view-distance", new Limits(0, ModeConfig.MOST_VIEW)),
            Map.entry("fog.distance", new Limits(ModeConfig.NEAREST_FOG, ModeConfig.FURTHEST_FOG)),
            Map.entry("fog.closest", new Limits(ModeConfig.NEAREST_FOG, ModeConfig.FURTHEST_FOG)),
            Map.entry("stars.brightness", new Limits(0, 100)),
            Map.entry("sky-light.level", new Limits(0, 15)),
            Map.entry("director.simple-per-dodge", new Limits(0, 10)),
            Map.entry("simple.at-once", new Limits(1, 12)));

    /** Text that has to be one of a few words. */
    private static final Map<String, List<String>> CHOICES = Map.of("fog.movement", ModeConfig.FOG_MOVEMENTS);

    /** Text that has to be a color. */
    private static final Set<String> COLORS = Arrays.stream(ModeTint.values())
            .map(ModeTint::colorPath).collect(Collectors.toUnmodifiableSet());

    /** The range a setting must stay in, or null when it has none of its own. */
    public static Limits limits(String path) {
        return LIMITS.get(path);
    }

    /** What a setting can be when it is one of a few words, otherwise null. */
    public static List<String> choices(String path) {
        return CHOICES.get(path);
    }

    public static List<Setting> settings(File file) throws IOException {
        YamlConfiguration config = load(file);
        List<Setting> list = new ArrayList<>();
        for (String path : config.getKeys(true)) {
            if (config.isConfigurationSection(path) || path.equals("config-version")) continue;
            Object value = config.get(path);
            String type = typeOf(path, value);
            if (type == null) continue;
            Object shown = value;
            if (value instanceof List<?> items) shown = describe(items);
            list.add(new Setting(path, type, shown, !type.equals("list") && !runsCommands(path), help(config, path)));
        }
        return list;
    }

    /**
     * Changes one value that is already in the file.
     *
     * @return null when saved, otherwise why it was refused
     */
    public static String set(File file, String path, Object wanted) throws IOException {
        YamlConfiguration config = load(file);
        if (path == null || !config.contains(path) || config.isConfigurationSection(path)
                || path.equals("config-version")) {
            return "There is no setting called " + path;
        }
        if (runsCommands(path)) return "Settings that run commands can only be changed in the file";

        Object current = config.get(path);
        String type = typeOf(path, current);
        if (type == null || type.equals("list")) return "That setting can only be changed in the file";

        Object value;
        switch (type) {
            case "boolean" -> {
                if (!(wanted instanceof Boolean)) return "That needs on or off";
                value = wanted;
            }
            case "whole", "number" -> {
                if (!(wanted instanceof Number number)) return "That needs a number";
                double d = number.doubleValue();
                if (!Double.isFinite(d) || Math.abs(d) > MOST_NUMBER) return "That number is out of range";
                if (d < 0 && ((Number) current).doubleValue() >= 0) return "That cannot be below zero";
                Limits limits = limits(path);
                if (limits != null && (d < limits.least() || d > limits.most())) {
                    return "That needs to be " + Limit.range(limits.least(), limits.most());
                }
                if (type.equals("whole")) {
                    if (Math.abs(d) > MOST_WHOLE) return "That number is out of range";
                    if (d != Math.rint(d)) return "That needs a whole number";
                    value = current instanceof Long ? (Object) (long) d : (Object) (int) d;
                } else {
                    value = d;
                }
            }
            case "color" -> {
                if (!(wanted instanceof String text) || !ModeTint.isColor(text)) return "That needs a color like #3366FF";
                value = text.toUpperCase(Locale.ROOT);
            }
            case "choice" -> {
                List<String> choices = choices(path);
                if (!(wanted instanceof String) || !choices.contains(wanted)) {
                    return "That needs to be one of: " + String.join(", ", choices);
                }
                value = wanted;
            }
            default -> {
                if (!(wanted instanceof String text)) return "That needs text";
                if (text.length() > MOST_TEXT) return "That is too long";
                if (text.chars().anyMatch(Character::isISOControl)) return "Line breaks are not allowed";
                value = text;
            }
        }
        config.set(path, value);
        config.save(file);
        return null;
    }

    /**
     * Writes values whose names and ranges the caller has already checked, adding any the file
     * does not have yet.
     */
    public static void put(File file, Map<String, Object> changes) throws IOException {
        YamlConfiguration config = load(file);
        changes.forEach(config::set);
        config.save(file);
    }

    /** Changes one value of one attack in a shared attack file. The caller checks the value. */
    public static void setAttack(File file, String attackId, String field, Object value) throws IOException {
        setAttacks(file, Map.of(attackId, Map.of(field, value)));
    }

    /** Changes values of several attacks in a shared attack file, by attack and then by name. */
    public static void setAttacks(File file, Map<String, Map<String, Object>> changes) throws IOException {
        YamlConfiguration config = load(file);
        changes.forEach((attackId, values) -> {
            ConfigurationSection section = config.getConfigurationSection(attackId);
            if (section == null) section = config.createSection(attackId);
            values.forEach(section::set);
        });
        config.save(file);
    }

    /** Refuses to go on if the file cannot be read, so a typo in it is never saved over. */
    static YamlConfiguration load(File file) throws IOException {
        YamlConfiguration config = new YamlConfiguration();
        try {
            config.load(file);
        } catch (org.bukkit.configuration.InvalidConfigurationException e) {
            throw new IOException(file.getName() + " has a mistake in it; fix it by hand first", e);
        }
        return config;
    }

    private static boolean runsCommands(String path) {
        String lower = path.toLowerCase(Locale.ROOT);
        return lower.contains("command") || lower.contains("script") || lower.contains("actions");
    }

    private static String typeOf(String path, Object value) {
        if (value instanceof String text && (COLORS.contains(path) || path.endsWith("-color") && ModeTint.isColor(text))) return "color";
        if (CHOICES.containsKey(path) && value instanceof String) return "choice";
        if (value instanceof Boolean) return "boolean";
        if (value instanceof Integer || value instanceof Long) return "whole";
        if (value instanceof Number) return "number";
        if (value instanceof String) return "text";
        if (value instanceof List<?>) return "list";
        return null;
    }

    private static String describe(List<?> items) {
        if (items.isEmpty()) return "(empty)";
        if (items.stream().allMatch(item -> item instanceof String || item instanceof Number)) {
            return items.stream().map(String::valueOf).collect(Collectors.joining("\n"));
        }
        return items.size() + " entries";
    }

    private static String help(YamlConfiguration config, String path) {
        return config.getComments(path).stream()
                .filter(line -> line != null && !line.isBlank() && !line.startsWith("=") && !line.startsWith("---"))
                .collect(Collectors.joining(" "));
    }
}
