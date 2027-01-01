package com.blockforge.chaoscraft.modes.oblivion;

import com.blockforge.chaoscraft.ChaosCraftPlugin;
import com.blockforge.chaoscraft.modes.oblivion.OblivionConfig.Text;
import org.bukkit.SoundCategory;
import org.bukkit.entity.Player;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

/** Everyone's {@link OblivionScreen}, with the white noise that belongs to it. */
final class OblivionHud {
    private final ChaosCraftPlugin plugin;
    private final OblivionConfig config;
    private final Random random = new Random();
    private final Map<UUID, OblivionScreen> screens = new HashMap<>();
    /** What each of them says. BetterHud asks from threads of its own, so it is only ever swapped as a whole. */
    private final Map<UUID, Map<String, String>> up = new ConcurrentHashMap<>();
    private OblivionLook look;

    OblivionHud(ChaosCraftPlugin plugin, OblivionConfig config) {
        this.plugin = plugin;
        this.config = config;
    }

    /** Picks up what the settings say now. */
    void load() {
        look = OblivionLook.of(config);
        screens.values().forEach(screen -> screen.look(look));
    }

    /** One tick for all of them. Whoever is not one of them has it no longer. */
    void tick(List<Player> here, OblivionScreen.Moment now) {
        if (look == null) load();
        for (Player player : here) {
            OblivionScreen screen = screens.computeIfAbsent(player.getUniqueId(), id -> new OblivionScreen(look, random));
            up.put(player.getUniqueId(), screen.tick(now, plugin.getFlashing().isOff(player), player.getName()));
            if (screen.healed()) stop(player, Text.STATIC);
            if (screen.cracked()) play(player, Text.STATIC, (float) config.number(OblivionSetting.NOISE));
        }
        Set<UUID> those = here.stream().map(Player::getUniqueId).collect(Collectors.toSet());
        screens.keySet().retainAll(those);
        up.keySet().retainAll(those);
    }

    /** The song begins. */
    void begin() {
        screens.values().forEach(OblivionScreen::begin);
    }

    /** It laughs, for so many ticks. */
    void laugh(int ticks) {
        screens.values().forEach(screen -> screen.laugh(ticks));
    }

    void clear() {
        screens.clear();
        up.clear();
    }

    void play(Player player, Text sound, float loud) {
        String id = config.text(sound);
        if (!id.isBlank() && loud > 0) player.playSound(player, id, SoundCategory.MASTER, loud, 1f);
    }

    void stop(Player player, Text sound) {
        String id = config.text(sound);
        if (!id.isBlank()) player.stopSound(id, SoundCategory.MASTER);
    }

    /** What %chaoscraft_oblivion_...% says about somebody's screen, or null when there is no such thing on it. Any thread may ask. */
    String value(UUID id, String what) {
        return (id == null ? OblivionScreen.NOTHING : up.getOrDefault(id, OblivionScreen.NOTHING)).get(what);
    }
}
