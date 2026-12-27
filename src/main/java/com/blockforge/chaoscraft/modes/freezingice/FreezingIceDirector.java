package com.blockforge.chaoscraft.modes.freezingice;

import com.blockforge.chaoscraft.ChaosCraftPlugin;
import com.blockforge.chaoscraft.api.attack.AttackRegistry;
import com.blockforge.chaoscraft.api.dodge.DirectorSettings;
import com.blockforge.chaoscraft.api.dodge.DodgeDirector;
import com.blockforge.chaoscraft.api.dodge.RigAttack;
import org.bukkit.entity.Player;

/** Freezing Ice attacks chill: hits and freezing effects build the player's frostbite. */
public final class FreezingIceDirector extends DodgeDirector {
    /** Percent of frostbite a hit adds. */
    private static final int PER_HIT = 8;

    private final FreezingIceMode ice;

    public FreezingIceDirector(ChaosCraftPlugin plugin, FreezingIceMode mode, AttackRegistry registry) {
        super(plugin, mode, registry, DirectorSettings.forMode(mode, DirectorSettings.Defaults.USUAL),
                mode::getIceWorld);
        this.ice = mode;
    }

    @Override
    protected void afterHit(Player player, RigAttack attack) {
        chill(player, PER_HIT);
    }

    /** Releasing a player, as other modes do with their status, thaws one hit's worth of frost. */
    @Override
    public void release(Player player) {
        chill(player, -PER_HIT);
    }

    @Override
    public void affect(Player player, String key, double value) {
        if (key.equals("frostbite")) chill(player, (int) Math.round(value));
    }

    /** For attacks that care how cold someone is: their frostbite percent. */
    @Override
    public int stacks(Player player) {
        FrostbiteTracker frostbite = ice.getFrostbiteTracker();
        return frostbite == null ? 0 : frostbite.getFrostbite(player);
    }

    private void chill(Player player, int percent) {
        FrostbiteTracker frostbite = ice.getFrostbiteTracker();
        if (frostbite != null) frostbite.setFrostbite(player, frostbite.getFrostbite(player) + percent);
    }
}
