package com.blockforge.chaoscraft.api.combat;

/** The maths behind "a hit takes a share of your health". Plain numbers, so it can be tested. */
public final class PercentDamage {
    private PercentDamage() {}

    /** Damage before armour: a share of max health. */
    public static double raw(double maxHealth, double percent) {
        return maxHealth * Math.max(0, percent) / 100.0;
    }

    /**
     * What actually lands.
     *
     * @param raw         damage before armour
     * @param through     the fraction the game would let past armour, enchantments and potions
     *                    (1 = unprotected, 0.1 = only a tenth gets in)
     * @param armorWeight how much of that protection counts: 1 = all of it, 0.5 = half, 0 = none
     * @param maxHealth   the player's max health
     * @param capPercent  no single hit takes more than this share of max health
     */
    public static double after(double raw, double through, double armorWeight, double maxHealth, double capPercent) {
        double weight = Math.max(0, Math.min(1, armorWeight));
        double past = Math.max(0, through);
        // Something that makes the player weaker than unprotected still counts in full
        double amount = past >= 1 ? raw * past : raw * (1 - (1 - past) * weight);
        return Math.min(amount, maxHealth * Math.max(0, capPercent) / 100.0);
    }
}
