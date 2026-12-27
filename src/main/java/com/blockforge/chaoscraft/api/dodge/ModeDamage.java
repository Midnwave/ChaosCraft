package com.blockforge.chaoscraft.api.dodge;

import com.blockforge.chaoscraft.ChaosCraftPlugin;
import com.blockforge.chaoscraft.api.difficulty.Difficulty;
import com.blockforge.chaoscraft.api.difficulty.Knob;
import com.blockforge.chaoscraft.api.difficulty.Profile;
import org.bukkit.entity.Player;

/** What a hit does: the mode's own settings with the chosen difficulty on top. */
public final class ModeDamage {
    private ModeDamage() {}

    /**
     * One hit: a set number of half hearts that armour softens as usual, or a share of max health
     * with armour counting less and a limit on one hit. {@code value} already includes the mode's
     * own damage multiplier.
     */
    public static boolean hurt(ChaosCraftPlugin plugin, String mode, DirectorSettings settings, Player player,
                               boolean asPercent, double value, String death) {
        Profile knobs = Difficulty.of(mode);
        if (!asPercent) {
            return plugin.getChaosDamage().hurtFlat(player, value * Difficulty.flatDamage(mode),
                    Math.min(1, knobs.get(Knob.ARMOR)), death);
        }
        double share = value * Difficulty.damage(mode);
        if (share <= 0) return false;
        return plugin.getChaosDamage().hurt(player, share,
                Math.min(1, settings.armorWeight() * knobs.get(Knob.ARMOR)),
                Math.min(100, settings.maxPercentPerHit() * knobs.get(Knob.HIT_CAP)), death);
    }

    /** No damage at all, by the mode's settings or the chosen difficulty. */
    public static boolean harmless(String mode, DirectorSettings settings) {
        return settings.harmless() || Difficulty.of(mode).on(Knob.HARMLESS);
    }
}
