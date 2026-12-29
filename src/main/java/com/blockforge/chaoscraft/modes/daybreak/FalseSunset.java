package com.blockforge.chaoscraft.modes.daybreak;

import com.blockforge.chaoscraft.api.attack.AbstractAttack;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.util.Vector;

/**
 * The sun goes down far too early, the night looks safe, and then it is back all at once. The little sun
 * on the timer does not go along with it.
 */
final class FalseSunset extends SunAttack {
    private int back;

    FalseSunset(DaybreakMode mode) {
        super(mode, "false_sunset", "Look at the timer: when its little sun has not moved, the night is not real. Stay in the shade.", 150);
        hurts(7, 15);
        config.defineOption("dark-seconds", 8, 2, 60, "How long the night lasts (seconds)");
        config.defineOption("heat", 45, 0, 100, "Heat for who is in the light when it comes back (full at 100)");
    }

    @Override
    public AbstractAttack newInstance() {
        return new FalseSunset(mode);
    }

    /** It is the same sky for everyone. */
    @Override
    boolean alone() {
        return true;
    }

    @Override
    boolean possible(Player target) {
        return mode.sunLeft() > get("dark-seconds") * 20 + 200;
    }

    @Override
    boolean findsCaves() {
        return true;
    }

    @Override
    protected void onSpawn(Location center) {
        back = DaybreakMode.FALLS + (int) (get("dark-seconds") * 20);
        mode.night(true);
        for (Player player : mode.players()) {
            play(player.getLocation(), Sound.BLOCK_BEACON_DEACTIVATE, 0.9, 0.5);
        }
    }

    @Override
    protected void onTick(int ticks) {
        if (ticks == back - 25) {
            // Something in the dark takes a breath
            for (Player player : players()) play(player.getLocation(), Sound.BLOCK_RESPAWN_ANCHOR_CHARGE, 1, 0.5);
        }
        if (ticks < back) return;
        mode.night(false);
        Vector way = way();
        for (Player player : mode.players()) {
            player.spawnParticle(Particle.FLASH, player.getEyeLocation().add(way.clone().multiply(10)), 4, 0, 1, 2, 0, WHITE);
            play(player.getLocation(), Sound.ENTITY_BLAZE_SHOOT, 1, 0.5);
            play(player.getLocation(), Sound.BLOCK_BEACON_ACTIVATE, 1.2, 0.6);
        }
        for (Player player : players()) {
            Location at = middle(player);
            if (mode.heat().light(at.getX(), at.getY(), at.getZ(), way, 0.6) <= 0) continue;
            hurt(player, "believed the sunset");
            heat(player, get("heat"));
        }
        finish();
    }

    @Override
    protected void onCleanup() {
        mode.night(false);
    }
}
