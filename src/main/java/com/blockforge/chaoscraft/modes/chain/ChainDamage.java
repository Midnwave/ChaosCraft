package com.blockforge.chaoscraft.modes.chain;

import com.blockforge.chaoscraft.ChaosCraftPlugin;
import com.blockforge.chaoscraft.api.difficulty.Difficulty;
import com.blockforge.chaoscraft.api.difficulty.Knob;
import com.blockforge.chaoscraft.api.difficulty.Profile;
import org.bukkit.entity.Player;

import java.util.Random;

/** What a hit does in Chain mode: its own settings with the chosen difficulty on top. */
final class ChainDamage {

    private ChainDamage() {}

    /**
     * One hit: a set number of half hearts that armour softens as usual, or a share of max health
     * with armour counting less and a limit on one hit. {@code value} already includes chain.yml's
     * multiplier.
     */
    static boolean hurt(ChaosCraftPlugin plugin, ChainConfig config, Player player, boolean asPercent,
                        double value, String death) {
        Profile knobs = Difficulty.of("chain");
        if (!asPercent) {
            return plugin.getChaosDamage().hurtFlat(player, value * Difficulty.flatDamage("chain"),
                    Math.min(1, knobs.get(Knob.ARMOR)), death);
        }
        double share = value * Difficulty.damage("chain");
        if (share <= 0) return false;
        return plugin.getChaosDamage().hurt(player, share,
                Math.min(1, config.getArmorWeight() * knobs.get(Knob.ARMOR)),
                Math.min(100, config.getMaxPercentPerHit() * knobs.get(Knob.HIT_CAP)), death);
    }

    /** How many shackles a hit adds. A half share means half the hits add one. */
    static int shackles(int base, Random random) {
        double wanted = base * Difficulty.of("chain").get(Knob.SHACKLES);
        int whole = (int) wanted;
        return random.nextDouble() < wanted - whole ? whole + 1 : whole;
    }

    static boolean harmless(ChainConfig config) {
        return config.isDodgeHarmless() || Difficulty.of("chain").on(Knob.HARMLESS);
    }
}
