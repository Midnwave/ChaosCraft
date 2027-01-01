package com.blockforge.chaoscraft.api.mode;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.function.UnaryOperator;
import java.util.logging.Logger;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * The comments above the keys of a yml file, which say what each of them does. The panel shows them as well.
 * A file that is there already gets the ones it lacks. No value changes, and what staff wrote themselves stays.
 */
public final class Notes {
    private Notes() {}

    /** Does this line of a comment tell something about the key under it? A heading like "=== Rewards ===" does not. */
    public static boolean tells(String line) {
        return line != null && !line.isBlank() && !line.startsWith("=") && !line.startsWith("---");
    }

    public static boolean has(ConfigurationSection file, String path) {
        return file.getComments(path).stream().anyMatch(Notes::tells);
    }

    /**
     * Writes a comment above every one of these keys that is in the file and has none.
     *
     * @return did that change anything?
     */
    public static boolean add(ConfigurationSection file, Map<String, String> notes) {
        boolean changed = false;
        for (Map.Entry<String, String> note : notes.entrySet()) changed |= add(file, note.getKey(), note.getValue());
        return changed;
    }

    /** The same for one key. A heading above it stays above the comment. */
    public static boolean add(ConfigurationSection file, String path, String note) {
        if (!file.contains(path, true) || has(file, path)) return false;
        List<String> lines = new ArrayList<>(file.getComments(path));
        lines.add(note);
        file.setComments(path, lines);
        return true;
    }

    /**
     * Puts a comment above a key that has none, or in the place of lines that an older version of the plugin
     * wrote. Every other line there is from staff, and stays.
     *
     * @param old how the older lines began
     * @return did that change anything?
     */
    public static boolean renew(ConfigurationSection file, String path, List<String> old, String note) {
        if (!file.contains(path, true)) return false;
        List<String> now = file.getComments(path);
        List<String> lines = new ArrayList<>(now);
        boolean outdated = lines.removeIf(line -> tells(line) && old.stream().anyMatch(line::startsWith));
        if (!outdated && has(file, path)) return false;
        int at = 0;
        while (at < lines.size() && !tells(lines.get(at))) at++;
        lines.add(at, note);
        if (lines.equals(now)) return false;
        file.setComments(path, lines);
        return true;
    }

    /** A key on a line of its own, and how far in it stands. One that is only a number is in quotes. */
    private static final Pattern KEY = Pattern.compile("( *)(['\"]?)([\\w.-]+)\\2:( .*)?");

    /**
     * Gives a file on the server the comments it comes with today, as {@link #describe} does.
     *
     * @param original the file as it is in the jar
     */
    public static void fill(File file, InputStream original, Logger log) {
        if (original == null) return;
        YamlConfiguration jar = YamlConfiguration.loadConfiguration(new InputStreamReader(original, StandardCharsets.UTF_8));
        change(file, text -> fill(text, jar), log);
    }

    /**
     * Puts a comment above every one of these keys that has none in this file, or in the place of lines that an
     * older version of the plugin wrote. It goes line by line: every other one stays as it is, also what staff
     * wrote between the entries of a list, which Bukkit loses when it saves. A file with a mistake in it is left alone.
     *
     * @param old how the older lines above a key began
     */
    public static void describe(File file, Map<String, String> notes, Function<String, List<String>> old, Logger log) {
        change(file, text -> fill(text, path -> notes.containsKey(path) ? List.of(notes.get(path)) : List.of(), old), log);
    }

    private static void change(File file, UnaryOperator<String> edit, Logger log) {
        if (!file.isFile()) return;
        try {
            String now = Files.readString(file.toPath());
            String then = edit.apply(now);
            if (!then.equals(now) && values(then).equals(values(now))) Files.writeString(file.toPath(), then);
        } catch (IOException | InvalidConfigurationException e) {
            log.warning("Could not add what the settings do to " + file.getName() + ": " + e.getMessage());
        }
    }

    /** The same for the text of a file. */
    static String fill(String text, ConfigurationSection from) {
        return fill(text, path -> from.getComments(path).stream().filter(Notes::tells).toList(), path -> List.of());
    }

    static String fill(String text, Function<String, List<String>> notes, Function<String, List<String>> old) {
        List<String> lines = new ArrayList<>();
        List<String> keys = new ArrayList<>();
        List<Integer> depths = new ArrayList<>();
        int comment = 0; // where the comment right above the next line begins
        for (String line : text.split("\n", -1)) {
            Matcher key = KEY.matcher(line.stripTrailing());
            if (key.matches()) {
                int depth = key.group(1).length();
                while (!depths.isEmpty() && depths.getLast() >= depth) {
                    depths.removeLast();
                    keys.removeLast();
                }
                depths.add(depth);
                keys.add(key.group(3));
                String path = String.join(".", keys);
                String start = key.group(1) + "# ", end = line.endsWith("\r") ? "\r" : "";
                renew(lines.subList(comment, lines.size()), old.apply(path),
                        notes.apply(path).stream().map(note -> start + note + end).toList());
            }
            lines.add(line);
            if (!line.strip().startsWith("#")) comment = lines.size();
        }
        return String.join("\n", lines);
    }

    /** Puts the note in the comment above one key, when that has none or only an outdated one. */
    private static void renew(List<String> comment, List<String> old, List<String> note) {
        if (note.isEmpty()) return;
        boolean outdated = comment.removeIf(line -> old.stream().anyMatch(words(line)::startsWith));
        if (!outdated && comment.stream().anyMatch(line -> tells(words(line)))) return;
        int at = 0;
        while (at < comment.size() && !tells(words(comment.get(at)))) at++;
        comment.addAll(at, note);
    }

    /** What a line of a comment says, without its #. */
    private static String words(String line) {
        return line.strip().substring(1).strip();
    }

    /** A file without its comments, to see that no value is another one than before. */
    private static String values(String text) throws InvalidConfigurationException {
        YamlConfiguration yaml = new YamlConfiguration();
        yaml.options().parseComments(false);
        yaml.loadFromString(text);
        return yaml.saveToString();
    }
}
