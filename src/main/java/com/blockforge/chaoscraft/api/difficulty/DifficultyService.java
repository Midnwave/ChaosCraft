package com.blockforge.chaoscraft.api.difficulty;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.util.*;
import java.util.logging.Level;
import java.util.logging.Logger;

/** Keeps each mode's chosen difficulty and your own presets in difficulty.yml. */
public final class DifficultyService {
    public static final String NORMAL = "normal";
    /** Shown for a mode whose knobs were changed by hand after picking a preset. */
    public static final String CUSTOM = "custom";

    private final File file;
    private final Logger logger;
    private final Map<String, String> chosen = new HashMap<>();
    private final Map<String, Preset> presets = new LinkedHashMap<>();

    public DifficultyService(File dataFolder, Logger logger) {
        this.file = new File(dataFolder, "difficulty.yml");
        this.logger = logger;
        load();
    }

    public void load() {
        presets.clear();
        chosen.clear();
        Difficulty.clear();
        for (Preset preset : Preset.builtIns()) presets.put(preset.id(), preset);
        if (!file.exists()) {
            save();
            return;
        }

        YamlConfiguration config = new YamlConfiguration();
        try {
            config.load(file);
        } catch (Exception e) {
            // Kept aside so a typo can be fixed by hand without a later save wiping it
            File aside = new File(file.getParentFile(), "difficulty.yml.broken");
            if (!aside.exists() && !file.renameTo(aside)) logger.warning("Could not set difficulty.yml aside");
            logger.log(Level.SEVERE, "difficulty.yml could not be read, so every mode is on its own settings. "
                    + "The old file is " + aside.getName(), e);
            return;
        }

        ConfigurationSection own = config.getConfigurationSection("presets");
        if (own != null) {
            for (String id : own.getKeys(false)) {
                ConfigurationSection section = own.getConfigurationSection(id);
                if (section == null) continue;
                Preset replaced = presets.get(id);
                presets.put(id, new Preset(id,
                        section.getString("name", replaced == null ? id : replaced.name()),
                        section.getString("description", replaced == null ? "" : replaced.description()),
                        Profile.of(values(section.getConfigurationSection("settings"))), false));
            }
        }

        ConfigurationSection modes = config.getConfigurationSection("modes");
        if (modes != null) {
            for (String mode : modes.getKeys(false)) {
                ConfigurationSection section = modes.getConfigurationSection(mode);
                if (section == null) continue;
                chosen.put(mode, section.getString("preset", CUSTOM));
                Difficulty.put(mode, Profile.of(values(section.getConfigurationSection("settings"))));
            }
        }
    }

    /** Every preset: the ready-made ones, then your own. */
    public Collection<Preset> presets() {
        return Collections.unmodifiableCollection(presets.values());
    }

    public Preset preset(String id) {
        return id == null ? null : presets.get(id.toLowerCase(Locale.ROOT));
    }

    /** The preset a mode is on, or {@link #CUSTOM}. */
    public String active(String mode) {
        return chosen.getOrDefault(mode, NORMAL);
    }

    public boolean apply(String mode, String presetId) {
        Preset preset = preset(presetId);
        if (preset == null) return false;
        chosen.put(mode, preset.id());
        Difficulty.put(mode, preset.profile());
        save();
        return true;
    }

    /** Changes one knob for a mode. */
    public void set(String mode, Knob knob, double value) {
        Profile profile = new Profile(Difficulty.of(mode)).set(knob, value);
        Difficulty.put(mode, profile);
        Preset preset = preset(active(mode));
        if (preset == null || !preset.profile().equals(profile)) chosen.put(mode, CUSTOM);
        save();
    }

    /**
     * Stores a mode's current knobs as your own preset. Returns its id, or null if the name has
     * no usable letters or belongs to a ready-made preset.
     */
    public String saveAs(String mode, String name, String description) {
        String id = name == null ? "" : name.trim().toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9]+", "_").replaceAll("^_+|_+$", "");
        if (id.isEmpty() || id.length() > 40 || id.equals(CUSTOM)) return null;
        Preset existing = presets.get(id);
        if (existing != null && existing.builtIn()) return null;
        presets.put(id, new Preset(id, name.trim(), description == null ? "" : description.trim(),
                new Profile(Difficulty.of(mode)), false));
        chosen.put(mode, id);
        save();
        return id;
    }

    /** Removes one of your own presets. */
    public boolean delete(String presetId) {
        Preset preset = preset(presetId);
        if (preset == null || preset.builtIn()) return false;
        presets.remove(preset.id());
        chosen.replaceAll((mode, id) -> id.equals(preset.id()) ? CUSTOM : id);
        // A replaced ready-made preset comes back
        for (Preset original : Preset.builtIns()) {
            if (original.id().equals(preset.id())) presets.put(original.id(), original);
        }
        save();
        return true;
    }

    private static Map<String, Object> values(ConfigurationSection section) {
        return section == null ? Map.of() : section.getValues(false);
    }

    private void save() {
        YamlConfiguration config = new YamlConfiguration();
        config.options().setHeader(List.of(
                "Difficulty for each mode. Easiest to change with /cc difficulty or the web panel.",
                "These sit on top of each mode's own settings: 1.0 means exactly what the mode's files say.",
                "Under \"presets\" you can add your own, or give a ready-made preset's id to change it:",
                "  presets:",
                "    my_round:",
                "      name: My round",
                "      description: What it feels like",
                "      settings: {damage: 0.8, pace: 1.2}"));
        chosen.forEach((mode, preset) -> {
            config.set("modes." + mode + ".preset", preset);
            config.createSection("modes." + mode + ".settings", Difficulty.of(mode).changes());
        });
        for (Preset preset : presets.values()) {
            if (preset.builtIn()) continue;
            String path = "presets." + preset.id();
            config.set(path + ".name", preset.name());
            config.set(path + ".description", preset.description());
            config.createSection(path + ".settings", preset.profile().changes());
        }
        try {
            config.save(file);
        } catch (IOException e) {
            logger.log(Level.SEVERE, "Could not save difficulty.yml", e);
        }
    }
}
