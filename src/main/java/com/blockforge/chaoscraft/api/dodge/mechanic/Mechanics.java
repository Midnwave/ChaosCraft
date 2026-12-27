package com.blockforge.chaoscraft.api.dodge.mechanic;

import com.blockforge.chaoscraft.ChaosCraftPlugin;
import com.blockforge.chaoscraft.api.dodge.DodgeDirector;
import com.blockforge.chaoscraft.api.dodge.ModeDamage;
import com.blockforge.chaoscraft.api.rig.CleanseShrine;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.*;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.entity.Player;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.Vector;

import java.util.*;

/** Each mode's status. Chain keeps its shackles and Freezing Ice its frostbite. */
public final class Mechanics {
    private Mechanics() {}

    /** Changes one attribute by a share of what it was, or puts it back when the share is 0. */
    private static void scale(Player player, Attribute attribute, NamespacedKey key, double share) {
        AttributeInstance instance = player.getAttribute(attribute);
        if (instance == null) return;
        instance.removeModifier(key);
        if (share != 0) {
            // Transient, so it is never saved onto the player
            instance.addTransientModifier(new AttributeModifier(key, share,
                    AttributeModifier.Operation.MULTIPLY_SCALAR_1));
        }
    }

    private static void dust(Player player, int rgb, int count) {
        player.getWorld().spawnParticle(Particle.DUST, player.getLocation().add(0, 1, 0), count, 0.35, 0.6, 0.35, 0,
                new Particle.DustOptions(Color.fromRGB(rgb), 1.1f));
    }

    /** Corruption: each stack of rot takes some of your health bar. */
    public static final class Infection extends StatusMechanic {
        private final NamespacedKey key;

        public Infection(ChaosCraftPlugin plugin, DodgeDirector director) {
            super(plugin, director, "infection", "Infection", NamedTextColor.DARK_PURPLE,
                    "each stack takes a share of your health bar; strength is % of max health.",
                    new Tuning(5, 30, 8, 25),
                    new CleanseShrine.Look("Purging Light", "smooth_quartz", "quartz_pillar", "sea_lantern",
                            "pearlescent_froglight", 0xF0F8FF, "END_ROD", "block.amethyst_block.chime"));
            this.key = new NamespacedKey(plugin, "infection");
        }

        @Override
        protected void apply(Player player, int stacks) {
            scale(player, Attribute.MAX_HEALTH, key, -Math.min(0.6, stacks * strength() / 100));
        }

        @Override
        protected void lift(Player player) {
            scale(player, Attribute.MAX_HEALTH, key, 0);
        }

        @Override
        protected void gained(Player player, int stacks) {
            player.playSound(player.getLocation(), Sound.ENTITY_ZOMBIE_INFECT, 0.7f, 1.2f);
            dust(player, 0x8A2BE2, 20);
        }

        @Override
        protected void burst(Player player) {
            announce(player, "The rot overruns you!");
            player.getWorld().playSound(player.getLocation(), Sound.ENTITY_WARDEN_SONIC_BOOM, 0.8f, 1.4f);
            dust(player, 0x4B0082, 80);
            hurt(player, "was overrun by the corruption");
        }

        @Override
        protected void pulse(Player player, int stacks, int now) {
            if (now % 20 == 0) dust(player, 0x8A2BE2, stacks * 2);
        }
    }

    /** Blue Moon: each stack lets go of you a little, until the moon takes you. */
    public static final class Moonsickness extends StatusMechanic {
        private final NamespacedKey key;

        public Moonsickness(ChaosCraftPlugin plugin, DodgeDirector director) {
            super(plugin, director, "moonsickness", "Moonsickness", NamedTextColor.AQUA,
                    "each stack weakens gravity on you; strength is % less per stack.",
                    new Tuning(4, 25, 12, 22),
                    new CleanseShrine.Look("Moonwell", "prismarine_bricks", "dark_prismarine", "sea_lantern",
                            "blue_ice", 0x66CCFF, "SPLASH", "block.conduit.ambient"));
            this.key = new NamespacedKey(plugin, "moonsickness");
        }

        @Override
        protected void apply(Player player, int stacks) {
            scale(player, Attribute.GRAVITY, key, -Math.min(0.6, stacks * strength() / 100));
        }

        @Override
        protected void lift(Player player) {
            scale(player, Attribute.GRAVITY, key, 0);
        }

        @Override
        protected void gained(Player player, int stacks) {
            player.playSound(player.getLocation(), Sound.BLOCK_BEACON_POWER_SELECT, 0.6f, 1.6f);
        }

        @Override
        protected void burst(Player player) {
            announce(player, "The moon takes you!");
            player.getWorld().playSound(player.getLocation(), Sound.ITEM_TRIDENT_RIPTIDE_3, 1f, 0.6f);
            hurt(player, "was taken by the blue moon");
            if (player.isDead()) return;
            // Up, then a soft landing: the throw is the scare, not the fall
            player.addPotionEffect(new PotionEffect(PotionEffectType.SLOW_FALLING, 100, 0, false, false));
            player.setVelocity(new Vector(0, 1.1, 0));
        }

        @Override
        protected void pulse(Player player, int stacks, int now) {
            if (now % 10 == 0) {
                player.getWorld().spawnParticle(Particle.END_ROD, player.getLocation().add(0, 0.2, 0), stacks,
                        0.4, 0.1, 0.4, 0.02);
            }
        }
    }

    /** Doom: each brand makes everything after it hurt more. */
    public static final class Scorch extends StatusMechanic {
        public Scorch(ChaosCraftPlugin plugin, DodgeDirector director) {
            super(plugin, director, "scorch", "Scorch brands", NamedTextColor.GOLD,
                    "each brand makes hits hurt more; strength is % more per brand.",
                    new Tuning(4, 30, 12, 22),
                    new CleanseShrine.Look("Quenching Basin", "deepslate_tiles", "polished_deepslate", "soul_lantern",
                            "light_blue_stained_glass", 0x40C0FF, "SPLASH", "block.fire.extinguish"));
        }

        @Override
        public double damageTaken(Player player) {
            return 1 + stacks(player) * strength() / 100;
        }

        @Override
        protected void apply(Player player, int stacks) {
        }

        @Override
        protected void lift(Player player) {
        }

        @Override
        protected void gained(Player player, int stacks) {
            player.playSound(player.getLocation(), Sound.ITEM_FIRECHARGE_USE, 0.8f, 0.7f);
        }

        @Override
        protected void burst(Player player) {
            announce(player, "You go up in flames!");
            player.getWorld().playSound(player.getLocation(), Sound.ENTITY_BLAZE_SHOOT, 1.2f, 0.6f);
            player.getWorld().spawnParticle(Particle.FLAME, player.getLocation().add(0, 1, 0), 60, 0.4, 0.8, 0.4, 0.08);
            if (!ModeDamage.harmless(director.modeName(), director.settings())) {
                player.setFireTicks(Math.max(player.getFireTicks(), 60));
            }
            hurt(player, "burned up in the doom");
        }

        @Override
        protected void pulse(Player player, int stacks, int now) {
            player.getWorld().spawnParticle(Particle.SMALL_FLAME, player.getLocation().add(0, 0.3, 0), stacks,
                    0.3, 0.2, 0.3, 0.01);
        }
    }

    /** Devil's Dream: the more dread, the more often the lights go out. */
    public static final class Dread extends StatusMechanic {
        private final Map<UUID, Integer> nextFright = new HashMap<>();

        public Dread(ChaosCraftPlugin plugin, DodgeDirector director) {
            super(plugin, director, "dread", "Dread", NamedTextColor.DARK_RED,
                    "a heartbeat and short darkness, more often with more; strength is ticks of darkness.",
                    new Tuning(5, 30, 40, 28),
                    new CleanseShrine.Look("Night Light", "spruce_planks", "stripped_spruce_log", "lantern",
                            "shroomlight", 0xFFD27F, "WAX_ON", "block.note_block.chime"));
        }

        @Override
        protected void apply(Player player, int stacks) {
        }

        @Override
        protected void lift(Player player) {
            player.removePotionEffect(PotionEffectType.DARKNESS);
        }

        @Override
        protected void gained(Player player, int stacks) {
            player.playSound(player.getLocation(), Sound.ENTITY_WARDEN_HEARTBEAT, 1f, 0.8f + stacks * 0.1f);
        }

        @Override
        protected void burst(Player player) {
            announce(player, "The nightmare catches you!");
            player.playSound(player.getLocation(), Sound.ENTITY_PHANTOM_BITE, 1.4f, 0.5f);
            dust(player, 0x660000, 60);
            hurt(player, "was caught by the nightmare");
        }

        @Override
        protected void pulse(Player player, int stacks, int now) {
            int due = nextFright.computeIfAbsent(player.getUniqueId(), id -> now + 100);
            if (now < due) return;
            nextFright.put(player.getUniqueId(), now + Math.max(80, 260 - stacks * 40));
            player.playSound(player.getLocation(), Sound.ENTITY_WARDEN_HEARTBEAT, 1.2f, 0.7f);
            // One stack is only the sound
            if (stacks > 1) {
                player.addPotionEffect(new PotionEffect(PotionEffectType.DARKNESS, (int) strength(), 0, false, false));
            }
        }

        @Override
        protected void forgotten(UUID uuid) {
            nextFright.remove(uuid);
        }
    }

    /** Fluffy: hiccups that hop you off the floor, warned by the "hic". */
    public static final class Hiccups extends StatusMechanic {
        private final Map<UUID, Integer> nextHop = new HashMap<>();

        public Hiccups(ChaosCraftPlugin plugin, DodgeDirector director) {
            super(plugin, director, "hiccups", "Hiccups", NamedTextColor.LIGHT_PURPLE,
                    "a little hop now and then, more often with more; strength is hop height, 100 = a jump.",
                    new Tuning(4, 25, 100, 20),
                    new CleanseShrine.Look("Water Bowl", "pink_concrete", "stripped_cherry_log", "pearlescent_froglight",
                            "light_blue_stained_glass", 0x80E0FF, "SPLASH", "entity.generic.drink"));
        }

        @Override
        protected void apply(Player player, int stacks) {
        }

        @Override
        protected void lift(Player player) {
        }

        @Override
        protected void gained(Player player, int stacks) {
            player.playSound(player.getLocation(), Sound.ENTITY_FOX_SNIFF, 1f, 1.8f);
        }

        @Override
        protected void burst(Player player) {
            announce(player, "You swell up like a balloon!");
            player.getWorld().playSound(player.getLocation(), Sound.ENTITY_PUFFER_FISH_BLOW_UP, 1.2f, 1.2f);
            player.addPotionEffect(new PotionEffect(PotionEffectType.LEVITATION, 30, 3, false, false));
            player.addPotionEffect(new PotionEffect(PotionEffectType.SLOW_FALLING, 100, 0, false, false));
            hurt(player, "popped");
        }

        @Override
        protected void pulse(Player player, int stacks, int now) {
            int due = nextHop.computeIfAbsent(player.getUniqueId(), id -> now + 100);
            if (now < due) return;
            nextHop.put(player.getUniqueId(), now + Math.max(60, 220 - stacks * 40));
            // The sound comes first, so the hop can be planned around
            player.playSound(player.getLocation(), Sound.ENTITY_FOX_SNIFF, 1.2f, 2f);
            UUID uuid = player.getUniqueId();
            Bukkit.getScheduler().runTaskLater(plugin, () -> {
                Player still = Bukkit.getPlayer(uuid);
                if (still == null || stacks(still) == 0 || !still.isOnGround() || still.isSneaking()) return;
                still.setVelocity(still.getVelocity().setY(0.42 * strength() / 100));
                still.playSound(still.getLocation(), Sound.BLOCK_SLIME_BLOCK_PLACE, 0.8f, 1.7f);
            }, 15);
        }

        @Override
        protected void forgotten(UUID uuid) {
            nextHop.remove(uuid);
        }
    }

    /** Tutorial: the friendly one. A star for each attack you get through, and a treat when they fill up. */
    public static final class GoldStars extends StatusMechanic {
        private final NamespacedKey key;

        public GoldStars(ChaosCraftPlugin plugin, DodgeDirector director) {
            super(plugin, director, "stars", "Gold stars", NamedTextColor.YELLOW,
                    "one per attack got through without a hit; strength is % faster per star.",
                    new Tuning(5, 0, 3, 0), null);
            this.key = new NamespacedKey(plugin, "stars");
        }

        @Override
        public void onHit(Player player, int amount) {
            forget(player.getUniqueId());
        }

        @Override
        public void survived(Player player) {
            add(player, 1);
        }

        @Override
        protected void apply(Player player, int stacks) {
            scale(player, Attribute.MOVEMENT_SPEED, key, stacks * strength() / 100);
        }

        @Override
        protected void lift(Player player) {
            scale(player, Attribute.MOVEMENT_SPEED, key, 0);
        }

        @Override
        protected void gained(Player player, int stacks) {
            player.playSound(player.getLocation(), Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 1f, 0.8f + stacks * 0.2f);
        }

        @Override
        protected void burst(Player player) {
            announce(player, "Full marks!");
            player.playSound(player.getLocation(), Sound.UI_TOAST_CHALLENGE_COMPLETE, 0.8f, 1.2f);
            player.getWorld().spawnParticle(Particle.TOTEM_OF_UNDYING, player.getLocation().add(0, 1, 0), 40,
                    0.3, 0.5, 0.3, 0.2);
            player.addPotionEffect(new PotionEffect(PotionEffectType.ABSORPTION, 600, 1));
            player.addPotionEffect(new PotionEffect(PotionEffectType.REGENERATION, 100, 0));
        }
    }
}
