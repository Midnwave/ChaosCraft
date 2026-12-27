package com.blockforge.chaoscraft.packs;

import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.net.URI;
import java.util.*;
import java.util.regex.Pattern;

/** packs.yml: which packs there are, in what order, and how they are sent. */
final class PackBook {

    /** One pack: either {@code url} and {@code sha1}, or {@code file}. */
    record Entry(String name, String url, String sha1, String file, boolean enabled) {
        boolean hosted() {
            return !file.isEmpty();
        }

        Entry withEnabled(boolean on) {
            return new Entry(name, url, sha1, file, on);
        }
    }

    private static final Pattern NAME = Pattern.compile("[a-z0-9_-]{1,40}");
    private static final Pattern SHA1 = Pattern.compile("[0-9a-f]{40}");

    private final File source;
    boolean enabled;
    boolean required = true;
    String prompt = "";
    boolean resendOnChange = true;
    int delayTicks = 20;
    final List<Entry> entries = new ArrayList<>();
    /** What is wrong in the file, in words; those entries are left out. */
    final List<String> mistakes = new ArrayList<>();

    private PackBook(File source) {
        this.source = source;
    }

    static PackBook read(File file) throws IOException {
        YamlConfiguration config = load(file);
        PackBook book = new PackBook(file);
        book.enabled = config.getBoolean("enabled", false);
        book.required = config.getBoolean("required", true);
        book.prompt = config.getString("prompt", "");
        book.resendOnChange = config.getBoolean("resend-on-change", true);
        book.delayTicks = Math.max(0, Math.min(1200, config.getInt("delay-ticks", 20)));
        int number = 0;
        for (Map<?, ?> map : config.getMapList("packs")) {
            number++;
            Entry entry = new Entry(text(map, "name"), text(map, "url"), text(map, "sha1").toLowerCase(Locale.ROOT),
                    text(map, "file"), !Boolean.FALSE.equals(map.get("enabled")));
            String wrong = book.check(entry);
            if (wrong == null) book.entries.add(entry);
            else book.mistakes.add("pack " + number + " (" + entry.name() + "): " + wrong);
        }
        return book;
    }

    /** Why this entry cannot be added to the list as it is, or null if it can. */
    String check(Entry entry) {
        if (!NAME.matcher(entry.name()).matches()) return "a name is 1 to 40 of a-z, 0-9, - and _";
        if (find(entry.name()) >= 0) return "there is already a pack with that name";
        if (entry.hosted()) {
            if (!entry.url().isEmpty()) return "give a url or a file, not both";
            if (!entry.file().toLowerCase(Locale.ROOT).endsWith(".zip")) return "the file must be a .zip";
            return null;
        }
        if (!webAddress(entry.url())) return "the url must start with http:// or https://";
        if (!SHA1.matcher(entry.sha1()).matches()) return "a url needs its SHA-1 (40 letters and numbers)";
        return null;
    }

    int find(String name) {
        for (int i = 0; i < entries.size(); i++) {
            if (entries.get(i).name().equals(name)) return i;
        }
        return -1;
    }

    /** Writes the list and the options back, keeping the file's comments. */
    void save() throws IOException {
        YamlConfiguration config = load(source);
        config.set("enabled", enabled);
        config.set("required", required);
        config.set("prompt", prompt);
        config.set("resend-on-change", resendOnChange);
        List<Map<String, Object>> list = new ArrayList<>();
        for (Entry entry : entries) {
            Map<String, Object> map = new LinkedHashMap<>();
            map.put("name", entry.name());
            if (entry.hosted()) {
                map.put("file", entry.file());
            } else {
                map.put("url", entry.url());
                map.put("sha1", entry.sha1());
            }
            if (!entry.enabled()) map.put("enabled", false);
            list.add(map);
        }
        config.set("packs", list);
        config.save(source);
    }

    /** Refuses to go on if the file cannot be read, so a typo in it is never saved over. */
    private static YamlConfiguration load(File file) throws IOException {
        YamlConfiguration config = new YamlConfiguration();
        // Links are long; wrapping them over several lines only makes them harder to read
        config.options().width(1000);
        try {
            config.load(file);
        } catch (InvalidConfigurationException e) {
            throw new IOException(file.getName() + " has a mistake in it; fix it by hand first", e);
        }
        return config;
    }

    private static boolean webAddress(String url) {
        try {
            URI uri = URI.create(url);
            return uri.getHost() != null && ("http".equalsIgnoreCase(uri.getScheme())
                    || "https".equalsIgnoreCase(uri.getScheme()));
        } catch (IllegalArgumentException e) {
            return false;
        }
    }

    private static String text(Map<?, ?> map, String key) {
        Object value = map.get(key);
        return value == null ? "" : value.toString().trim();
    }
}
