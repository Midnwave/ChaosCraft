package com.blockforge.chaoscraft.api.mode;

import com.blockforge.chaoscraft.ChaosCraftPlugin;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.craftbukkit.CraftWorld;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.scheduler.BukkitTask;

import java.util.Arrays;
import java.util.EnumMap;
import java.util.Map;

/**
 * Colors the light for everyone while a mode runs. The dials of {@link ModeTint} are clocks in the
 * biome datapack that never tick by themselves, and the game turns where they stand into color. So a
 * color can fade in, change or go at any moment, without a restart.
 */
final class ModeColors {
    private static final int FADE_TICKS = 40;
    private static final int STEP_TICKS = 2;

    private final ChaosCraftPlugin plugin;
    private final Map<ModeTint, int[]> shown = new EnumMap<>(ModeTint.class);
    private BukkitTask fade;
    private boolean warned;

    ModeColors(ChaosCraftPlugin plugin) {
        this.plugin = plugin;
        for (ModeTint tint : ModeTint.values()) shown.put(tint, ModeTint.dials(null));
    }

    void show(ModeConfig config) {
        Map<ModeTint, int[]> wanted = new EnumMap<>(ModeTint.class);
        for (ModeTint tint : ModeTint.values()) wanted.put(tint, ModeTint.dials(config.getColor(tint)));
        fadeTo(wanted);
    }

    /** Everything back to its usual color. */
    void reset() {
        Map<ModeTint, int[]> none = new EnumMap<>(ModeTint.class);
        for (ModeTint tint : ModeTint.values()) none.put(tint, ModeTint.dials(null));
        fadeTo(none);
    }

    /** Stops a world's dials from ticking, and clears what a crash in the middle of a mode left behind. */
    void settle(World world) {
        for (ModeTint tint : ModeTint.values()) turn(world, tint, shown.get(tint), true);
    }

    private void fadeTo(Map<ModeTint, int[]> wanted) {
        if (fade != null) fade.cancel();
        fade = null;
        if (!plugin.isEnabled()) {
            // The server is stopping: nothing can be scheduled any more
            wanted.forEach(this::set);
            return;
        }
        Map<ModeTint, int[]> from = new EnumMap<>(shown);
        if (Arrays.stream(ModeTint.values()).allMatch(t -> Arrays.equals(from.get(t), wanted.get(t)))) return;
        fade = new BukkitRunnable() {
            private int age;

            @Override
            public void run() {
                age += STEP_TICKS;
                float done = Math.min(1f, (float) age / FADE_TICKS);
                wanted.forEach((tint, to) -> set(tint, ModeTint.between(from.get(tint), to, done)));
                if (done >= 1) cancel();
            }
        }.runTaskTimer(plugin, STEP_TICKS, STEP_TICKS);
    }

    private void set(ModeTint tint, int[] dials) {
        if (Arrays.equals(shown.get(tint), dials)) return;
        shown.put(tint, dials);
        for (World world : Bukkit.getWorlds()) turn(world, tint, dials, false);
    }

    private void turn(World world, ModeTint tint, int[] dials, boolean stop) {
        ServerLevel level = ((CraftWorld) world).getHandle();
        var clocks = level.registryAccess().lookupOrThrow(Registries.WORLD_CLOCK);
        for (int i = 0; i < dials.length; i++) {
            var clock = clocks.get(ResourceKey.create(Registries.WORLD_CLOCK,
                    Identifier.fromNamespaceAndPath("chaoscraft", tint.clock(ModeTint.DIALS.get(i)))));
            if (clock.isEmpty()) {
                if (!warned) plugin.getLogger().warning("Light colors are off: the biome datapack is missing or too old.");
                warned = true;
                return;
            }
            if (stop) level.clockManager().setPaused(clock.get(), true);
            level.clockManager().setTotalTicks(clock.get(), dials[i]);
        }
    }
}