package com.blockforge.chaoscraft.modes.bloodnight;

import com.blockforge.chaoscraft.ChaosCraftPlugin;
import com.blockforge.chaoscraft.modes.bloodnight.BloodConfig.Text;
import org.bukkit.Bukkit;
import org.bukkit.SoundCategory;
import org.bukkit.entity.Player;

import java.util.HashMap;
import java.util.Map;
import java.util.Random;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Predicate;

/** Everyone's {@link NightScreen}, with the sounds that belong to it. */
final class BloodHud {
    private final ChaosCraftPlugin plugin;
    private final BloodConfig config;
    private final Random random = new Random();
    private final Map<UUID, NightScreen> screens = new HashMap<>();
    /** What each of them says. BetterHud asks from threads of its own, so it is only ever swapped as a whole. */
    private final Map<UUID, Map<String, String>> up = new ConcurrentHashMap<>();
    private ScreenLook look;

    BloodHud(ChaosCraftPlugin plugin, BloodConfig config) {
        this.plugin = plugin;
        this.config = config;
    }

    /** Picks up what the settings say now, and how long the sounds are. */
    void load() {
        look = ScreenLook.of(config);
        screens.values().forEach(screen -> screen.look(look));
    }

    private NightScreen screen(Player player) {
        if (look == null) load();
        return screens.computeIfAbsent(player.getUniqueId(), id -> new NightScreen(look, random));
    }

    /** One tick for one player. @param strength how strong the static is for them, 0 to 3 @param close how close the giant is to them, from 1 when it is far away to 3 */
    void tick(Player player, NightScreen.Moment now, int strength, int close) {
        NightScreen screen = screen(player);
        up.put(player.getUniqueId(), screen.tick(now, strength, close, plugin.getFlashing().isOff(player), player.getName()));
        if (!screen.arrives()) return;
        // When the pictures are up for a shorter time than it lasts
        stop(player, Text.TELEPORT);
        play(player, Text.LAUGH, config.whole(BloodSetting.LAUGH_LOUD));
    }

    /** Somebody who watches another player sees what that one sees, but only if it may flash for them. */
    void share(Player watcher, Player watched) {
        Map<String, String> theirs = up.get(watched.getUniqueId());
        if (theirs != null && !plugin.getFlashing().isOff(watcher)) up.put(watcher.getUniqueId(), theirs);
    }

    /** Takes it off the screens of everyone else. */
    void keep(Predicate<UUID> those) {
        screens.keySet().removeIf(those.negate());
        up.keySet().removeIf(those.negate());
    }

    void clear() {
        screens.forEach((id, screen) -> {
            Player player = screen.isTeleporting() ? Bukkit.getPlayer(id) : null;
            if (player != null) stop(player, Text.TELEPORT);
        });
        keep(id -> false);
    }

    /** It is on its way to them: the pictures, their sound, and in the end the laugh. @return for how many ticks they are up */
    int teleport(Player player) {
        play(player, Text.TELEPORT, config.whole(BloodSetting.TELEPORT_LOUD));
        return screen(player).teleport();
    }

    /** Stronger static for a moment. */
    void burst(Player player, int strength, int ticks) {
        screen(player).burst(strength, ticks);
    }

    /** One very big word in the middle of the screen. */
    void shout(Player player, String text, int ticks) {
        screen(player).shout(text, ticks);
    }

    /** Everything is black for a moment. */
    void blink(Player player, int ticks) {
        screen(player).blink(ticks);
    }

    void play(Player player, Text sound) {
        play(player, sound, 1);
    }

    /** The game makes no sound louder than its file, only several of them together are. */
    private void play(Player player, Text sound, int times) {
        String id = config.text(sound);
        for (int i = 0; i < times && !id.isBlank(); i++) player.playSound(player, id, SoundCategory.MASTER, 1f, 1f);
    }

    private void stop(Player player, Text sound) {
        String id = config.text(sound);
        if (!id.isBlank()) player.stopSound(id, SoundCategory.MASTER);
    }

    /** What %chaoscraft_blood_...% says about somebody's screen, or null when there is no such thing on it. Any thread may ask. */
    String value(UUID id, String what) {
        return (id == null ? NightScreen.NOTHING : up.getOrDefault(id, NightScreen.NOTHING)).get(what);
    }
}
