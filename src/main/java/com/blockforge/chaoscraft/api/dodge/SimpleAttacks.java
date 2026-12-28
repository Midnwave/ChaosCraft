package com.blockforge.chaoscraft.api.dodge;

import com.blockforge.chaoscraft.ChaosCraftPlugin;
import com.blockforge.chaoscraft.api.attack.AttackRegistry;
import com.blockforge.chaoscraft.api.mode.AbstractMode;
import com.blockforge.chaoscraft.api.rig.Aura;
import com.blockforge.chaoscraft.api.rig.DodgeSpec;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.util.*;
import java.util.logging.Level;

/** The simple attacks of a mode taken together. */
public final class SimpleAttacks {
    private SimpleAttacks() {}

    /** Multipliers a mode's file used to have on top of its attacks' own numbers, and what they scaled. */
    private static final Map<String, List<String>> MULTIPLIERS = Map.of(
            "simple.damage-multiplier", List.of("damage", "damage-percent"),
            "simple.radius-multiplier", List.of(Aura.RADIUS),
            "simple.interval-multiplier", List.of(Aura.EVERY),
            "simple.duration-multiplier", List.of(Aura.LASTS));

    /** Those are counted in whole ticks. */
    private static final Set<String> TICKS = Set.of(Aura.EVERY, Aura.LASTS);

    public static List<RigAttack> of(AttackRegistry registry) {
        if (registry == null) return List.of();
        return registry.getAll().stream()
                .filter(attack -> attack instanceof RigAttack rig && rig.simple())
                .map(attack -> (RigAttack) attack).toList();
    }

    /**
     * Puts the multipliers an older version left in a mode's file into the numbers of its simple attacks,
     * so those say what really happens.
     */
    public static void settle(ChaosCraftPlugin plugin, AbstractMode mode) {
        Map<File, List<DodgeSpec>> files = new LinkedHashMap<>();
        for (RigAttack attack : of(mode.getAttackRegistry())) {
            files.computeIfAbsent(attack.getConfig().getConfigFile(plugin), file -> new ArrayList<>()).add(attack.spec());
        }
        File file = new File(mode.getModeConfig().getModeFolder(), mode.getName() + ".yml");
        try {
            if (!settle(file, files)) return;
            plugin.reloadModeSettings(mode);
            mode.getAttackRegistry().reloadConfigs();
            plugin.getLogger().info("[" + mode.getName() + "] The multipliers of its simple attacks are now in each "
                    + "attack's own numbers");
        } catch (IOException e) {
            plugin.getLogger().log(Level.WARNING, "Could not move the multipliers in " + file.getName()
                    + " into its simple attacks", e);
        }
    }

    /** @return true if there was anything to move */
    static boolean settle(File modeFile, Map<File, List<DodgeSpec>> attacks) throws IOException {
        if (!modeFile.exists()) return false;
        YamlConfiguration mode = load(modeFile);
        if (MULTIPLIERS.keySet().stream().noneMatch(mode::contains)) return false;

        Map<String, Double> scales = new HashMap<>();
        MULTIPLIERS.forEach((path, options) -> {
            double scale = Math.max(0, mode.getDouble(path, 1));
            if (scale != 1) options.forEach(option -> scales.put(option, scale));
        });
        if (!scales.isEmpty()) {
            for (Map.Entry<File, List<DodgeSpec>> entry : attacks.entrySet()) {
                YamlConfiguration yaml = load(entry.getKey());
                for (DodgeSpec spec : entry.getValue()) {
                    for (DodgeSpec.Option option : spec.options()) {
                        Double scale = scales.get(option.name());
                        if (scale == null) continue;
                        String path = spec.id() + ".options." + option.name();
                        yaml.set(path, scaled(option, yaml.getDouble(path, option.value()) * scale));
                    }
                }
                yaml.save(entry.getKey());
            }
        }
        MULTIPLIERS.keySet().forEach(path -> mode.set(path, null));
        mode.save(modeFile);
        return true;
    }

    private static Object scaled(DodgeSpec.Option option, double wanted) {
        double value = Math.max(option.min(), Math.min(option.max(), wanted));
        value = TICKS.contains(option.name()) ? Math.rint(value) : Math.round(value * 100) / 100.0;
        return value == Math.rint(value) ? (Object) (int) value : (Object) value;
    }

    /** Refuses a file with a mistake in it, so that is never saved over. */
    private static YamlConfiguration load(File file) throws IOException {
        YamlConfiguration yaml = new YamlConfiguration();
        try {
            if (file.exists()) yaml.load(file);
        } catch (InvalidConfigurationException e) {
            throw new IOException(file.getName() + " has a mistake in it", e);
        }
        return yaml;
    }
}