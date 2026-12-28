package com.blockforge.chaoscraft.modes.daybreak;

import com.blockforge.chaoscraft.api.attack.AbstractAttack;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;

/** A storm on the sun that makes metal glow. Every piece you wear or hold burns you, so put it away for a while. */
final class MagneticStorm extends SunAttack {

    MagneticStorm(DaybreakMode mode) {
        super(mode, "magnetic_storm", "Metal glows. Take off iron, gold, copper, chain and netherite, and do not hold any, until it is over.", 60);
        hurts(1.5, 3);
        config.defineOption("seconds", 10, 2, 110, "How long it lasts (seconds)");
        config.defineOption("warning-ticks", 70, 0, 300, "Ticks metal crackles before it burns");
        config.defineOption("every-ticks", 20, 1, 200, "It burns every so many ticks");
        config.defineOption("heat", 5, 0, 100, "Heat for each piece of metal, each time (full at 100)");
    }

    @Override
    public AbstractAttack newInstance() {
        return new MagneticStorm(mode);
    }

    /** Is something made of a metal that a magnet storm heats? */
    static boolean isMetal(Material what) {
        String name = what.name();
        // Golden food is still food
        if (name.endsWith("APPLE") || name.endsWith("CARROT")) return false;
        return name.startsWith("IRON_") || name.startsWith("GOLD") || name.startsWith("CHAINMAIL_") || name.startsWith("NETHERITE_")
                || name.contains("COPPER") || name.endsWith("BUCKET") || name.equals("SHEARS") || name.equals("MACE")
                || name.equals("SHIELD") || name.equals("ANVIL");
    }

    private static int count(ItemStack item) {
        return item != null && !item.isEmpty() && isMetal(item.getType()) ? 1 : 0;
    }

    /** How many pieces of metal someone wears and holds. */
    private static int pieces(Player player) {
        PlayerInventory bag = player.getInventory();
        // The self-test has nobody with an inventory
        if (bag == null) return 1;
        int pieces = count(bag.getItemInMainHand()) + count(bag.getItemInOffHand());
        for (ItemStack worn : bag.getArmorContents()) pieces += count(worn);
        return pieces;
    }

    @Override
    boolean possible(Player target) {
        return near(target).stream().anyMatch(player -> pieces(player) > 0);
    }

    @Override
    protected void onSpawn(Location center) {
        Player target = getTargetPlayer();
        if (target == null) return;
        play(target.getLocation(), Sound.BLOCK_TRIAL_SPAWNER_ABOUT_TO_SPAWN_ITEM, 1.4, 0.6);
        play(target.getLocation(), Sound.BLOCK_CONDUIT_AMBIENT, 2, 0.5);
    }

    @Override
    protected void onTick(int ticks) {
        Player target = target();
        if (target == null) return;
        int from = warning(get("warning-ticks"));
        if (ticks >= from + get("seconds") * 20) {
            play(target.getLocation(), Sound.BLOCK_CONDUIT_DEACTIVATE, 1.4, 0.8);
            finish();
            return;
        }
        boolean burns = ticks >= from && (ticks - from) % Math.max(1, whole("every-ticks")) == 0;
        for (Player player : near(target)) {
            int pieces = burns || ticks % 5 == 0 ? pieces(player) : 0;
            if (pieces == 0) continue;
            Location at = middle(player);
            world().spawnParticle(Particle.ELECTRIC_SPARK, at, 2 + 2 * pieces, 0.35, 0.6, 0.35, 0.1);
            if (ticks % 20 == 0) play(at, Sound.BLOCK_ANVIL_HIT, 0.3, ticks < from ? 1.8 : 1.2);
            if (!burns) continue;
            world().spawnParticle(Particle.LAVA, at, pieces, 0.3, 0.4, 0.3, 0);
            hurt(player, pieces, "wore metal in a magnetic storm");
            heat(player, get("heat") * pieces);
        }
    }
}
