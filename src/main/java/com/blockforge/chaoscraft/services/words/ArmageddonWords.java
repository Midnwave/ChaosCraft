package com.blockforge.chaoscraft.services.words;

import com.blockforge.chaoscraft.ChaosCraftPlugin;
import com.blockforge.chaoscraft.api.hud.Flicker;
import org.bukkit.Bukkit;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.scheduler.BukkitTask;

import java.io.File;
import java.util.List;
import java.util.Random;

/**
 * The words that flash on the screen in Armageddon and the number its health bar jumps to. They came from a plugin of
 * their own, ChaosCraftSpecialModes, and keep the names they had there: {@code %chaoscraft_hunter_spooky1%} to
 * {@code 7} and {@code %chaoscraft_hunter_rng%}. The mode's script starts and stops them with {@code /hunter placeholders}.
 */
public final class ArmageddonWords {
    static final String FILE = "armageddon.yml";
    private static final int PLACES = 5;

    private final ChaosCraftPlugin plugin;
    private final Random random = new Random();
    private volatile Flicker screen, teleport, bar;
    private volatile int number = 1;
    private String lastWord = "FOUND YOU";
    private int lastWordTicks = 45;
    private BukkitTask task;

    public ArmageddonWords(ChaosCraftPlugin plugin) {
        this.plugin = plugin;
        if (!new File(plugin.getDataFolder(), FILE).exists()) plugin.saveResource(FILE, false);
        load();
    }

    public void load() {
        YamlConfiguration yaml = plugin.yaml(FILE);
        if (yaml == null) yaml = new YamlConfiguration();
        screen = flicker(yaml, "screen", PLACES);
        teleport = flicker(yaml, "teleport", 1);
        bar = flicker(yaml, "health-bar", 1);
        lastWord = yaml.getString("teleport.last-word", "FOUND YOU");
        lastWordTicks = Math.max(1, yaml.getInt("teleport.last-word-ticks", 45));
    }

    private Flicker flicker(YamlConfiguration yaml, String part, int places) {
        List<String> words = yaml.getStringList(part + ".words");
        return new Flicker(words, yaml.getInt(part + ".every-ticks", 10), places, random);
    }

    /** The words begin to change. */
    public void start() {
        if (task == null) task = Bukkit.getScheduler().runTaskTimer(plugin, this::tick, 1L, 1L);
    }

    /** They stay as they are. */
    public void stop() {
        if (task != null) task.cancel();
        task = null;
        teleport.thaw();
        bar.thaw();
    }

    private void tick() {
        screen.tick();
        teleport.tick();
        bar.tick();
        number = 1 + random.nextInt(100);
    }

    /** The word at the end of a teleport, for as long as it is up. After that they change again by themselves. */
    public void freezeTeleport() {
        teleport.freeze(lastWord, lastWordTicks);
    }

    public void thawTeleport() {
        teleport.thaw();
    }

    /** @return what a placeholder shows, or null when it is not one of these. Any thread may ask. */
    public String placeholder(String name) {
        return switch (name) {
            case "spooky1", "spooky2", "spooky3", "spooky4", "spooky5" -> screen.at(name.charAt(6) - '1');
            case "spooky6" -> teleport.at(0);
            case "spooky7" -> bar.at(0);
            case "rng" -> String.valueOf(number);
            default -> null;
        };
    }
}