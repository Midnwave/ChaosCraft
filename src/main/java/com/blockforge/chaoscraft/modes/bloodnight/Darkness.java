package com.blockforge.chaoscraft.modes.bloodnight;

import org.bukkit.GameMode;
import org.bukkit.entity.Player;
import org.bukkit.event.entity.EntityPotionEffectEvent.Cause;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** Nobody sees in the dark from the first song on. What is left of their night vision is kept for them until the night is over. */
final class Darkness {
    /** What they would get in between is refused right away, so it only has to look at them every now and then, in ticks. */
    private static final int EVERY = 10;
    /** Something is used up for these, so that is kept for later as well. What gives it to them all the time does so again by itself. */
    private static final Set<Cause> USED_UP = EnumSet.of(Cause.POTION_DRINK, Cause.POTION_SPLASH, Cause.AREA_EFFECT_CLOUD, Cause.ARROW, Cause.FOOD);

    private record Kept(Player player, PotionEffect effect) {}

    private final BloodNightMode mode;
    private final Map<UUID, Kept> all = new HashMap<>();
    private int age;
    /** Somebody gets it back right now. */
    private boolean gives;

    Darkness(BloodNightMode mode) {
        this.mode = mode;
    }

    void tick() {
        if (age++ % EVERY != 0) return;
        Set<UUID> here = new HashSet<>();
        for (Player player : mode.players()) {
            if (!isFor(player)) continue;
            here.add(player.getUniqueId());
            PotionEffect effect = player.getPotionEffect(PotionEffectType.NIGHT_VISION);
            if (effect == null) continue;
            keep(player, effect);
            player.removePotionEffect(PotionEffectType.NIGHT_VISION);
        }
        // Whoever is somewhere else by now, and everybody when it was turned off on the panel
        for (Kept one : List.copyOf(all.values())) if (!here.contains(one.player.getUniqueId())) giveBack(one.player);
    }

    /** Staff who only look on may see whatever they like. */
    private boolean isFor(Player player) {
        return mode.isDark() && mode.config().on(BloodSetting.NO_NIGHT_VISION) && !mode.isExempt(player) && player.getGameMode() != GameMode.CREATIVE;
    }

    /** Somebody is about to get some. @return whether they do not */
    boolean refuses(Player player, PotionEffect effect, Cause cause) {
        if (gives || !isFor(player) || !mode.players().contains(player)) return false;
        if (USED_UP.contains(cause)) {
            keep(player, effect);
            mode.tip(player, "Nobody sees in the dark tonight. You get that when the night is over.");
        }
        return true;
    }

    /** Only the one that lasts the longest counts. */
    private void keep(Player player, PotionEffect effect) {
        all.merge(player.getUniqueId(), new Kept(player, effect), (before, now) -> before.effect.isShorterThan(now.effect) ? now : before);
    }

    /** They have died, and nobody keeps what they had when that happens. */
    void forget(Player player) {
        all.remove(player.getUniqueId());
    }

    /** The night is over for them. */
    void giveBack(Player player) {
        Kept kept = all.remove(player.getUniqueId());
        if (kept == null) return;
        gives = true;
        player.addPotionEffect(kept.effect);
        gives = false;
    }

    /** The night is over for everybody. */
    void clear() {
        for (Kept one : List.copyOf(all.values())) giveBack(one.player);
        age = 0;
    }
}
