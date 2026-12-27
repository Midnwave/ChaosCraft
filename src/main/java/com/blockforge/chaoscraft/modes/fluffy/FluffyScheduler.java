package com.blockforge.chaoscraft.modes.fluffy;

import com.blockforge.chaoscraft.ChaosCraftPlugin;
import com.blockforge.chaoscraft.api.dodge.DodgeDirector;
import com.blockforge.chaoscraft.api.dodge.DodgeScheduler;
import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Fluffy's attack scheduler. On top of the dodge attacks it drives the herd pulse: every so often
 * all the mode's creatures freeze for a moment, then carry on.
 */
public final class FluffyScheduler extends DodgeScheduler {

    private final ChaosCraftPlugin plugin;
    private final FluffyMode mode;
    private final FluffyConfig config;
    private int herdPulseTicks;

    public FluffyScheduler(ChaosCraftPlugin plugin, FluffyMode mode, FluffyConfig config, DodgeDirector director) {
        super(director);
        this.plugin = plugin;
        this.mode = mode;
        this.config = config;
    }

    @Override
    public void start() {
        herdPulseTicks = 0;
        super.start();
    }

    @Override
    public void tick() {
        if (!isActive()) return;
        super.tick();
        tickHerdPulse();
    }

    private void tickHerdPulse() {
        if (!config.isHerdPulseEnabled()) return;
        herdPulseTicks++;
        if (herdPulseTicks < config.getHerdPulseInterval()) return;
        herdPulseTicks = 0;

        World world = mode.getFluffyWorld();
        if (world == null) return;

        final List<UUID> frozen = new ArrayList<>();
        for (Entity e : world.getEntities()) {
            if (e instanceof LivingEntity le && e.getScoreboardTags().contains("fluffy:managed") && le.hasAI()) {
                le.setAI(false);
                frozen.add(le.getUniqueId());
            }
        }
        if (frozen.isEmpty()) return;

        plugin.debug("[FluffyScheduler] Herd pulse — froze " + frozen.size() + " managed mob(s).");

        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            for (UUID id : frozen) {
                if (Bukkit.getEntity(id) instanceof LivingEntity le) le.setAI(true);
            }
        }, config.getHerdPulseDuration());
    }
}
