package com.blockforge.chaoscraft.api.dodge;

import net.kyori.adventure.bossbar.BossBar;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.entity.Player;
import org.bukkit.entity.Zombie;

import java.util.*;

/**
 * The part of a boss that players fight: an unseen mob that wears the model and takes their hits,
 * with its own health and a boss bar. The attack script still decides where it goes and what it does.
 */
final class BossFight {
    /** Unseen mobs standing in for bosses, and the fight each belongs to. */
    private static final Map<UUID, BossFight> BY_BODY = new HashMap<>();

    static final String TAG = "chaoscraft_boss";

    private final Zombie body;
    private final double maxHealth;
    private final BossBar bar;
    private final Set<UUID> fighters = new LinkedHashSet<>();
    private final Set<UUID> watching = new HashSet<>();
    private final Runnable onDeath;
    private double health;
    private boolean dead;

    BossFight(Location at, String name, double health, double hitboxHeight, List<String> tags, Runnable onDeath) {
        this.maxHealth = Math.max(1, health);
        this.health = maxHealth;
        this.onDeath = onDeath;
        this.body = at.getWorld().spawn(at, Zombie.class, zombie -> {
            zombie.setInvisible(true);
            zombie.setSilent(true);
            zombie.setGravity(false);
            zombie.setAI(false);
            zombie.setPersistent(false);
            zombie.setRemoveWhenFarAway(false);
            zombie.setShouldBurnInDay(false);
            zombie.setAdult();
            zombie.setCollidable(false);
            zombie.setCanPickupItems(false);
            zombie.getEquipment().clear();
            AttributeInstance max = zombie.getAttribute(Attribute.MAX_HEALTH);
            if (max != null) max.setBaseValue(1000);
            zombie.setHealth(max != null ? max.getValue() : 20);
            AttributeInstance size = zombie.getAttribute(Attribute.SCALE);
            if (size != null) size.setBaseValue(Math.max(0.5, Math.min(8, hitboxHeight / 1.95)));
            zombie.addScoreboardTag(TAG);
            tags.forEach(zombie::addScoreboardTag);
        });
        this.bar = BossBar.bossBar(Component.text(name, NamedTextColor.RED), 1f, BossBar.Color.RED,
                BossBar.Overlay.NOTCHED_10);
        BY_BODY.put(body.getUniqueId(), this);
    }

    static BossFight of(UUID entity) {
        return BY_BODY.get(entity);
    }

    Zombie body() {
        return body;
    }

    boolean dead() {
        return dead;
    }

    Set<UUID> fighters() {
        return fighters;
    }

    /** Shows the health bar to these players. */
    void watch(Collection<UUID> players) {
        for (UUID id : players) {
            Player player = Bukkit.getPlayer(id);
            if (player != null && watching.add(id)) player.showBossBar(bar);
        }
    }

    void damage(Player by, double amount) {
        if (dead || amount <= 0) return;
        fighters.add(by.getUniqueId());
        watch(List.of(by.getUniqueId()));
        health -= amount;
        bar.progress((float) Math.max(0, Math.min(1, health / maxHealth)));
        World world = body.getWorld();
        world.playSound(body.getLocation(), Sound.ENTITY_IRON_GOLEM_HURT, 0.8f, 0.8f);
        if (health <= 0) {
            dead = true;
            body.setInvulnerable(true);
            onDeath.run();
        }
    }

    void end() {
        BY_BODY.remove(body.getUniqueId());
        for (UUID id : watching) {
            Player player = Bukkit.getPlayer(id);
            if (player != null) player.hideBossBar(bar);
        }
        watching.clear();
        if (body.isValid()) body.remove();
    }
}
