package com.blockforge.chaoscraft.api.dodge;

import net.kyori.adventure.bossbar.BossBar;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.entity.Zombie;

import java.util.*;

/**
 * The part of a boss that players fight: an unseen mob that wears the model and takes their hits,
 * with its own health and a boss bar. The attack script still decides where it goes and what it does.
 */
final class BossFight {
    private final HitBody body;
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
        this.body = new HitBody(at, hitboxHeight, tags, this::damage);
        this.bar = BossBar.bossBar(Component.text(name, NamedTextColor.RED), 1f, BossBar.Color.RED,
                BossBar.Overlay.NOTCHED_10);
    }

    Zombie body() {
        return body.mob();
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
        World world = body().getWorld();
        world.playSound(body().getLocation(), Sound.ENTITY_IRON_GOLEM_HURT, 0.8f, 0.8f);
        if (health <= 0) {
            dead = true;
            body().setInvulnerable(true);
            onDeath.run();
        }
    }

    void end() {
        for (UUID id : watching) {
            Player player = Bukkit.getPlayer(id);
            if (player != null) player.hideBossBar(bar);
        }
        watching.clear();
        body.remove();
    }
}
