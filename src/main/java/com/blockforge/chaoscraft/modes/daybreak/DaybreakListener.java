package com.blockforge.chaoscraft.modes.daybreak;

import org.bukkit.entity.Enemy;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.CreatureSpawnEvent;

/** What is different in the world while Daybreak runs. Only registered for as long as it does. */
final class DaybreakListener implements Listener {
    private final DaybreakMode mode;

    DaybreakListener(DaybreakMode mode) {
        this.mode = mode;
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onSpawn(CreatureSpawnEvent event) {
        if (event.getSpawnReason() != CreatureSpawnEvent.SpawnReason.NATURAL) return;
        if (!(event.getEntity() instanceof Enemy) || !event.getLocation().getWorld().equals(mode.getSunWorld())) return;
        if (mode.getSunConfig().on(SunSetting.NO_MONSTERS)) event.setCancelled(true);
    }
}
