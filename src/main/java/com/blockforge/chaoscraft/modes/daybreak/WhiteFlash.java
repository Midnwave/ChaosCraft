package com.blockforge.chaoscraft.modes.daybreak;

import com.blockforge.chaoscraft.api.attack.AbstractAttack;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.entity.Player;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.Vector;

/** A flash so bright that it goes through walls. It only gets who looks towards the sun: turn your back on it. */
final class WhiteFlash extends SunAttack {
    private int flashed;

    WhiteFlash(DaybreakMode mode) {
        super(mode, "white_flash", "It hums higher and higher, then it flashes through every wall. Turn your back on the sun.", 40);
        hurts(8, 18);
        config.defineOption("flashes", 2, 1, 10, "How many flashes");
        config.defineOption("warning-ticks", 70, 15, 300, "Ticks it hums before each one");
        config.defineOption("angle", 75, 10, 180, "Looking this near to the sun is looking at it (degrees)");
        config.defineOption("blind-seconds", 3, 0, 30, "How long it blinds (seconds)");
        config.defineOption("heat", 30, 0, 100, "Heat for who looked (full at 100)");
    }

    @Override
    public AbstractAttack newInstance() {
        return new WhiteFlash(mode);
    }

    @Override
    protected void onSpawn(Location center) {
        // The hum is the warning
    }

    @Override
    protected void onTick(int ticks) {
        Player target = target();
        if (target == null) return;
        int hum = Math.max(10, warning(get("warning-ticks"))), into = ticks % hum;
        double share = (double) into / hum;
        Vector way = way();
        for (Player player : near(target)) {
            if (into % 8 == 0) {
                player.playSound(player, Sound.BLOCK_NOTE_BLOCK_PLING, SoundCategory.HOSTILE, 0.5f, (float) (0.5 + 1.5 * share));
                player.playSound(player, Sound.BLOCK_BEACON_AMBIENT, SoundCategory.HOSTILE, 1f, (float) (0.6 + 1.4 * share));
            }
            if (into % 3 != 0) continue;
            // Light seeps in from where the sun is, so they know which way not to look
            Location from = player.getEyeLocation().add(way.clone().multiply(2.6))
                    .add(Math.random() - 0.5, Math.random() - 0.5, Math.random() - 0.5);
            player.spawnParticle(Particle.END_ROD, from, 0, -way.getX(), -way.getY(), -way.getZ(), 0.05 + 0.12 * share);
        }
        if (ticks == 0 || into != 0) return;
        flash(target, way);
        if (++flashed >= whole("flashes")) finish();
    }

    /** Is someone looking that near to the sun? */
    static boolean looks(Vector eyes, Vector sun, double degrees) {
        return Math.toDegrees(eyes.angle(sun)) < degrees;
    }

    private void flash(Player target, Vector way) {
        for (Player player : near(target)) {
            Location eyes = player.getEyeLocation();
            player.playSound(player, Sound.ENTITY_FIREWORK_ROCKET_LARGE_BLAST, SoundCategory.HOSTILE, 1f, 1.6f);
            if (!looks(eyes.getDirection(), way, get("angle"))) {
                player.spawnParticle(Particle.FLASH, eyes.clone().add(way.clone().multiply(6)), 1, 0, 0, 0, 0, WHITE);
                continue;
            }
            player.spawnParticle(Particle.FLASH, eyes.clone().add(eyes.getDirection().multiply(1.5)), 3, 0.3, 0.3, 0.3, 0, WHITE);
            int blind = (int) (get("blind-seconds") * 20);
            if (blind > 0 && !isExempt(player)) player.addPotionEffect(new PotionEffect(PotionEffectType.BLINDNESS, blind, 0, false, false, false));
            hurt(player, "looked straight into the sun");
            heat(player, get("heat"));
        }
    }
}
