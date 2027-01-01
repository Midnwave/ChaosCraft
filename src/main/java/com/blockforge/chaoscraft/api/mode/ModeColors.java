package com.blockforge.chaoscraft.api.mode;

import com.blockforge.chaoscraft.ChaosCraftPlugin;
import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.scheduler.BukkitTask;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Function;

/**
 * Colors the light, the fog and the sky for everyone while a mode runs. The dials are clocks in the
 * biome datapack that never tick by themselves, and the game turns where they stand into color. So a
 * color can fade in, change or go at any moment, without a restart.
 */
final class ModeColors {
    static final String STARS_BASE = "stars_base";
    static final String STARS_LEVEL = "stars_level";
    static final String SKY_LIGHT_BASE = "sky_light_base";
    static final String SKY_LIGHT_LEVEL = "sky_light_level";
    /** The tint makes dark places lighter than they usually are, and this takes that away again. */
    static final String DARK_PLACES = "dark_places";
    /** Where a dial stands when it is all the way up. */
    private static final int FULL = 255;
    private static final int FADE_TICKS = 40;
    private static final int STEP_TICKS = 2;

    private final ChaosCraftPlugin plugin;
    private final Map<String, Integer> shown = usual();
    private BukkitTask fade;
    private boolean warned;

    ModeColors(ChaosCraftPlugin plugin) {
        this.plugin = plugin;
    }

    void show(AbstractMode mode) {
        if (mode.hasColors()) fadeTo(dials(mode::color, mode.getModeConfig().getStars(), mode.getModeConfig().getSkyLight()));
        else reset();
    }

    /** Everything back to its usual color. */
    void reset() {
        fadeTo(usual());
    }

    /** Stops a world's dials from ticking, and clears what a crash in the middle of a mode left behind. */
    void settle(World world) {
        shown.forEach((dial, at) -> turn(world, dial, at, true));
        turn(world, ModeFog.CLOCK, 0, true);
    }

    /** Where every dial stands while no mode runs. */
    static Map<String, Integer> usual() {
        return dials(tint -> null, ModeConfig.USUAL_STARS, ModeConfig.USUAL_SKY);
    }

    /**
     * Where every dial stands.
     *
     * @param color the color of each tint, null where there is none
     * @param stars percent, or {@link ModeConfig#USUAL_STARS}
     * @param sky   the light level that the open sky looks like, or {@link ModeConfig#USUAL_SKY}
     */
    static Map<String, Integer> dials(Function<ModeTint, String> color, int stars, int sky) {
        Map<String, Integer> dials = new LinkedHashMap<>();
        for (ModeTint tint : ModeTint.values()) {
            int[] at = ModeTint.dials(color.apply(tint));
            for (int i = 0; i < at.length; i++) dials.put(tint.clock(ModeTint.DIALS.get(i)), at[i]);
        }
        dials.put(STARS_BASE, stars == ModeConfig.USUAL_STARS ? 0 : FULL);
        dials.put(STARS_LEVEL, stars == ModeConfig.USUAL_STARS ? 0 : Math.round(stars * FULL / 100f));
        boolean own = sky != ModeConfig.USUAL_SKY;
        dials.put(SKY_LIGHT_BASE, own ? FULL : 0);
        dials.put(SKY_LIGHT_LEVEL, own ? sky * FULL / ModeConfig.FULL_LIGHT : 0);
        dials.put(DARK_PLACES, own && ModeTint.isColor(color.apply(ModeTint.WORLD)) ? FULL : 0);
        return dials;
    }

    private void fadeTo(Map<String, Integer> wanted) {
        if (fade != null) fade.cancel();
        fade = null;
        if (!plugin.isEnabled()) {
            // The server is stopping: nothing can be scheduled any more
            wanted.forEach(this::set);
            return;
        }
        Map<String, Integer> from = new LinkedHashMap<>(shown);
        if (from.equals(wanted)) return;
        fade = new BukkitRunnable() {
            private int age;

            @Override
            public void run() {
                age += STEP_TICKS;
                float done = Math.min(1f, (float) age / FADE_TICKS);
                wanted.forEach((dial, to) -> set(dial, between(from.get(dial), to, done)));
                if (done >= 1) cancel();
            }
        }.runTaskTimer(plugin, STEP_TICKS, STEP_TICKS);
    }

    /** @param done 0 is still {@code from}, 1 is {@code to} */
    static int between(int from, int to, float done) {
        return Math.round(from + (to - from) * done);
    }

    private void set(String dial, int at) {
        if (shown.put(dial, at) == at) return;
        for (World world : Bukkit.getWorlds()) turn(world, dial, at, false);
    }

    private void turn(World world, String dial, int at, boolean stop) {
        var level = WorldClocks.level(world);
        var clock = WorldClocks.find(level, dial);
        if (clock == null) {
            if (!warned) plugin.getLogger().warning("Mode colors are off: the biome datapack is missing or too old.");
            warned = true;
            return;
        }
        if (stop) level.clockManager().setPaused(clock, true);
        level.clockManager().setTotalTicks(clock, at);
    }
}