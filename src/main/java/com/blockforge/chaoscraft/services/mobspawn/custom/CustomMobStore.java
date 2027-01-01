package com.blockforge.chaoscraft.services.mobspawn.custom;

import com.blockforge.chaoscraft.ChaosCraftPlugin;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.*;

/** The plugin's own mobs, kept in {@code mobs.yml}. */
public final class CustomMobStore {

    /** What the settings of a mob mean. */
    private static final List<String> HEADER = List.of(
            "Your own mobs. Easiest to change on the web panel: /cc panel, then the Mobs tab.",
            "Add one to a mode by putting it in that mode's mob-spawning.mobs list with type: custom.",
            "name: shown over its head. creature: the Minecraft mob it is made of.",
            "health, damage and ability-damage are in half hearts; armour softens the damage.",
            "speed and size are times the creature's own.",
            "knockback-resistance: 0 = hits push it back as usual, 1 = never.",
            "glowing: players see its outline through walls. equipment: what it wears and holds.",
            "model: the ModelEngine model it looks like. Empty = like the creature.",
            "abilities: " + String.join(", ", Arrays.stream(MobAbility.values()).map(MobAbility::id).toList()),
            "chain-attack: whether it grabs players with a chain in Chain mode, from how far and what that does.");

    private final ChaosCraftPlugin plugin;
    private final File file;
    private final Map<String, CustomMob> mobs = new LinkedHashMap<>();
    /** Entries that could not be read, kept so that saving does not lose them. */
    private final Map<String, Object> unread = new LinkedHashMap<>();
    /** Set when the file is not valid YAML; writing then would wipe what is in it. */
    private boolean broken;

    public CustomMobStore(ChaosCraftPlugin plugin) {
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), "mobs.yml");
        load();
    }

    /** Puts today's header on a file that still has the one of an older version. One that staff wrote in stays. */
    private void renewHeader(List<String> header) {
        boolean ours = !header.isEmpty() && header.stream().allMatch(line -> line != null
                && (HEADER.contains(line) || line.startsWith("abilities: ")));
        if (!ours || header.equals(HEADER)) return;
        try {
            List<String> lines = new ArrayList<>(Files.readAllLines(file.toPath()));
            while (!lines.isEmpty() && lines.getFirst().startsWith("#")) lines.removeFirst();
            lines.addAll(0, HEADER.stream().map(line -> "# " + line).toList());
            Files.write(file.toPath(), lines);
        } catch (IOException e) {
            plugin.getLogger().warning("[Mobs] Could not save mobs.yml: " + e.getMessage());
        }
    }

    public void load() {
        mobs.clear();
        unread.clear();
        broken = false;
        if (!file.exists()) return;

        YamlConfiguration yaml = new YamlConfiguration();
        try {
            yaml.load(file);
        } catch (IOException | InvalidConfigurationException e) {
            broken = true;
            plugin.getLogger().severe("[Mobs] mobs.yml could not be read, so none of your mobs will spawn and it "
                    + "will not be written to: " + e.getMessage());
            return;
        }
        renewHeader(yaml.options().getHeader());
        ConfigurationSection section = yaml.getConfigurationSection("mobs");
        if (section == null) return;
        for (String id : section.getKeys(false)) {
            Object raw = plain(section.get(id));
            try {
                if (!(raw instanceof Map<?, ?> values)) throw new IllegalArgumentException("It is not a list of settings");
                mobs.put(id, CustomMob.parse(id, values));
            } catch (IllegalArgumentException e) {
                unread.put(id, raw);
                plugin.getLogger().warning("[Mobs] Skipped '" + id + "' in mobs.yml: " + e.getMessage());
            }
        }
    }

    public CustomMob get(String id) {
        return mobs.get(id);
    }

    public Collection<CustomMob> all() {
        return Collections.unmodifiableCollection(mobs.values());
    }

    /** Adds or replaces a mob. Returns what went wrong, or null. */
    public String save(CustomMob mob) {
        if (broken) return "mobs.yml has a mistake in it. Fix or delete the file first.";
        CustomMob before = mobs.put(mob.id(), mob);
        Object skipped = unread.remove(mob.id());
        String problem = write();
        if (problem != null) {
            if (before == null) mobs.remove(mob.id());
            else mobs.put(mob.id(), before);
            if (skipped != null) unread.put(mob.id(), skipped);
        }
        return problem;
    }

    public String delete(String id) {
        if (broken) return "mobs.yml has a mistake in it. Fix or delete the file first.";
        CustomMob before = mobs.remove(id);
        if (before == null) return "There is no mob called that";
        String problem = write();
        if (problem != null) mobs.put(id, before);
        return problem;
    }

    private String write() {
        YamlConfiguration yaml = new YamlConfiguration();
        yaml.options().setHeader(HEADER);
        ConfigurationSection section = yaml.createSection("mobs");
        unread.forEach(section::set);
        mobs.forEach((id, mob) -> section.createSection(id, mob.toMap()));
        try {
            yaml.save(file);
            return null;
        } catch (IOException e) {
            plugin.getLogger().severe("[Mobs] Could not save mobs.yml: " + e.getMessage());
            return "Could not save mobs.yml";
        }
    }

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
