package com.blockforge.chaoscraft.modes.daybreak;

import com.blockforge.chaoscraft.ChaosCraftPlugin;
import com.blockforge.chaoscraft.api.difficulty.Difficulty;
import com.blockforge.chaoscraft.api.terrain.StillLand;
import org.bukkit.entity.Enemy;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.entity.EntityDamageEvent;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Keeps the land still while Daybreak has its hands on it. The mode's lava and fire hurt players as the
 * settings say, and leave pets, villagers and animals alone.
 */
final class LandGuard extends StillLand {
    private static final int LAVA_EVERY = 10;

    private final ChaosCraftPlugin plugin;
    private final DaybreakConfig config;
    private final Map<UUID, Integer> hurt = new HashMap<>();

    LandGuard(ChaosCraftPlugin plugin, DaybreakConfig config, Land land) {
        super(plugin, land);
        this.plugin = plugin;
        this.config = config;
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onDamage(EntityDamageEvent event) {
        boolean lava = event.getCause() == EntityDamageEvent.DamageCause.LAVA;
        switch (event.getCause()) {
            case LAVA, FIRE, FIRE_TICK, HOT_FLOOR -> {
                if (!event.getEntity().getWorld().equals(world)) return;
            }
            // Fish and the like are left lying where their water was
            case DROWNING, DRYOUT -> {
                if (event.getEntity() instanceof Player || !event.getEntity().getWorld().equals(world)) return;
            }
            default -> {
                return;
            }
        }
        if (!(event.getEntity() instanceof Player player)) {
            if (event.getEntity() instanceof LivingEntity creature && !(creature instanceof Enemy)) {
                event.setCancelled(true);
                creature.setFireTicks(0);
            }
            return;
        }
        if (Difficulty.damage(DaybreakMode.NAME) <= 0) {
            event.setCancelled(true);
            player.setFireTicks(0);
            return;
        }
        if (!lava) return;
        event.setCancelled(true);
        int now = plugin.getServer().getCurrentTick();
        if (now - hurt.getOrDefault(player.getUniqueId(), now - LAVA_EVERY) < LAVA_EVERY) return;
        hurt.put(player.getUniqueId(), now);
        plugin.getChaosDamage().hurtFlat(player, config.number(SunSetting.LAVA_DAMAGE)
                * Difficulty.flatDamage(DaybreakMode.NAME), 1, "went under the ground, where it is hotter still");
    }
}
